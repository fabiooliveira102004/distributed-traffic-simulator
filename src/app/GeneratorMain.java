package app;

import messaging.TcpVehicleMessageSender;
import messaging.VehicleMessage;
import messaging.VehicleMessageADT;
import model.enums.NodeId;
import model.enums.TrafficLoad;
import model.Vehicle;
import service.VehicleConfigLoader;
import simulation.DistributedLogger;
import simulation.NetworkConfig;
import simulation.TrafficScenarioConfig;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Comparator;
import java.util.List;

/**
 * Vehicle generator process (using JSON via VehicleConfigLoader).
 *
 * Responsibilities:
 *  - Load vehicle configuration from JSON (via VehicleConfigLoader + Gson)
 *  - Respect per-vehicle arrivalTime to simulate chronological arrivals
 *  - For each Vehicle, send ONLY the first hop (entry -> first intersection)
 *    e.g.: E1 -> Cr1, E2 -> Cr2, E3 -> Cr3
 *  - From that point on, intersection processes are responsible for
 *    forwarding the vehicle to subsequent nodes.
 */
public class GeneratorMain {

    /**
     * Real-time scale factor:
     *  - how many milliseconds in real time correspond to 1 unit of simulation arrival time.
     *
     * Example:
     *   ARRIVAL_REALTIME_SCALE_MILLIS = 2000.0  ->  1.0 unit of arrivalTime = 2 seconds in real-time.
     *
     * This value is loaded from the TrafficScenarioConfig at startup.
     */
    private static double ARRIVAL_REALTIME_SCALE_MILLIS = 2000.0;
    private static final String DASHBOARD_HOST = NetworkConfig.DASHBOARD_HOST;
    private static final int DASHBOARD_PORT = NetworkConfig.DASHBOARD_PORT;
    private static final String DASHBOARD_STOP_TOKEN = NetworkConfig.DASHBOARD_STOP_TOKEN;

    public static void main(String[] args) throws IOException {
        TrafficScenarioConfig scenario = TrafficScenarioConfig.fromSystemProperties();

        VehicleConfigLoader vehicleConfigLoader = new VehicleConfigLoader(scenario);
        List<Vehicle> vehicles = vehicleConfigLoader.loadFromJson(scenario.getVehiclesConfigPath());

        String vehiclesConfigPath = scenario.getVehiclesConfigPath();
        ARRIVAL_REALTIME_SCALE_MILLIS = scenario.getArrivalRealtimeScaleMs();

        printScenarioHeader(scenario, vehiclesConfigPath);

        System.out.printf(
                "[GEN] ARRIVAL_REALTIME_SCALE_MILLIS = %.0f ms per simulation arrival time unit%n",
                ARRIVAL_REALTIME_SCALE_MILLIS
        );

        try {
            vehicles.sort(Comparator.comparingDouble(Vehicle::getArrivalTime));

            System.out.println("==================================================================================================================");
            System.out.printf("[GEN] Loaded %d vehicles from JSON%n", vehicles.size());
            System.out.println("==================================================================================================================");

            processVehicles(vehicles);

            /*
            sendStopToAllNodes();
            sendStopToDashboard();
            */

            System.out.println("[GEN] Finished sending all vehicles.");

        } catch (Exception e) {
            System.err.println("[GEN] ERROR: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void printScenarioHeader(TrafficScenarioConfig scenario, String vehiclesConfigPath) {

        TrafficLoad load = scenario.getLoad();

        System.out.println("==================================================================================================================");
        System.out.printf("[GEN] Traffic load: %s%n", load);
        System.out.printf("[GEN] Vehicles configuration file: %s%n", vehiclesConfigPath);
        System.out.println("==================================================================================================================");
    }

    /**
     * Handles the life cycle of all vehicles in this generator:
     *  - Respects arrival intervals (arrivalTime) using Thread.sleep
     *  - Logs creation and full path via DistributedLogger
     *  - Sends only the FIRST hop (entry -> first intersection)
     */
    private static void processVehicles(List<Vehicle> vehicles) {
        double lastArrivalTime = 0.0;

        for (Vehicle vehicle : vehicles) {
            double currentArrivalTime = vehicle.getArrivalTime();
            double deltaArrival = currentArrivalTime - lastArrivalTime;

            if (deltaArrival > 0) {
                long sleepMillis = (long) (deltaArrival * ARRIVAL_REALTIME_SCALE_MILLIS);
                double realSeconds = sleepMillis / 1000.0;

                System.out.printf(
                        "[GEN] Waiting %.2fs (real time) [deltaSim=%.1fs] before dispatching vehicle %d%n",
                        realSeconds,
                        deltaArrival,
                        vehicle.getId()
                );

                try {
                    Thread.sleep(sleepMillis);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            lastArrivalTime = currentArrivalTime;

            System.out.println();

            DistributedLogger.logVehicleCreated(vehicle);
            var path = vehicle.getPathEToS();
            System.out.printf("[GEN] Vehicle %d path=%s%n", vehicle.getId(), path);

            sendVehicleFirstHop(vehicle);

            System.out.println();
        }
    }

    /**
     * Sends only the first movement message for each vehicle:
     *   fromNode = path[0]  (entry E1/E2/E3)
     *   toNode   = path[1]  (first intersection Cr1/Cr2/Cr3)
     *
     * The complete path and hopIndex travel inside the VehicleMessage,
     * so that intersection processes can continue the route later.
     */
    private static void sendVehicleFirstHop(Vehicle vehicle) {
        double arrivalSystemTimeSeconds = System.currentTimeMillis() / 1000.0;  // seconds since epoch

        VehicleMessage message = VehicleMessage.firstHop(vehicle, arrivalSystemTimeSeconds);

        NodeId fromNode = message.getFromNode();
        NodeId toNode = message.getToNode();

        if (fromNode == null || toNode == null) {
            System.out.printf("[GEN]   [SKIP] Vehicle %d has invalid path (from/to is null)%n", vehicle.getId());
            return;
        }

        int destinationPort = NetworkConfig.portOf(toNode);

        if (destinationPort == -1) {
            System.out.printf("[GEN]   [SKIP] %s -> %s (no mapped port)%n", fromNode, toNode);
            return;
        }

        VehicleMessageADT sender = new TcpVehicleMessageSender("localhost", destinationPort);

        DistributedLogger.logGeneratorSendFirstHop(vehicle, fromNode, toNode);

        sender.send(message);
        System.out.printf(
                "[GEN]   Sent vehicle %d: %s -> %s (port %d)%n",
                vehicle.getId(),
                fromNode,
                toNode,
                destinationPort
        );
    }

    /**
     * Sends a STOP VehicleMessage to all intersections and to the exit node S.
     */
    private static void sendStopToAllNodes() {
        for (int port : NetworkConfig.allNodePorts()) {
            try {
                VehicleMessageADT sender = new TcpVehicleMessageSender("localhost", port);

                VehicleMessage stopMessage = VehicleMessage.forStop();

                sender.send(stopMessage);
                System.out.printf("[GEN]   Sent STOP to port %d%n", port);

            } catch (Exception e) {
                System.err.printf(
                        "[GEN] ERROR sending STOP to port %d: %s%n",
                        port,
                        e.getMessage()
                );
            }
        }
    }

    /**
     * Sends the STOP token line to the DashboardMain process,
     * causing it to gracefully end its print loop.
     */
    private static void sendStopToDashboard() {
        try (Socket socket = new Socket(DASHBOARD_HOST, DASHBOARD_PORT);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            out.println(DASHBOARD_STOP_TOKEN);
            System.out.println("[GEN] STOP sent to Dashboard.");

        } catch (Exception e) {
            System.err.printf(
                    "[GEN] ERROR sending STOP to Dashboard: %s%n",
                    e.getMessage()
            );
        }
    }
}
package app;

import messaging.TcpVehicleMessageSender;
import messaging.VehicleMessage;
import messaging.VehicleMessageADT;
import model.enums.MessageType;
import model.enums.NodeId;
import model.enums.VehicleType;
import model.Vehicle;
import service.VehicleConfigLoader;
import simulation.DistributedLogger;
import simulation.NetworkConfig;
import simulation.TrafficScenarioConfig;
import stats.DwellStats;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.Map;

/**
 * Exit node process (S).
 *
 * Responsibilities:
 *  - Receive the final messages from the last intersections (e.g. Cr3 -> S, Cr5 -> S)
 *  - Log that the vehicle has left the system
 *  - Compute dwell time (time in system) per vehicle and per vehicle type
 *  - When all expected vehicles have exited:
 *      - Print dwell statistics
 *      - Send dwell stats and total simulation time to Dashboard
 *      - Broadcast STOP to all nodes and Dashboard
 */
public class SMain {

    /** TCP port used by the S (exit) node to listen for incoming messages. */
    private static final int EXIT_NODE_PORT = NetworkConfig.portOf(NodeId.S);
    /** Dashboard connection details (used for stats and STOP token). */
    private static final String DASHBOARD_HOST = NetworkConfig.DASHBOARD_HOST;

    private static final int DASHBOARD_PORT = NetworkConfig.DASHBOARD_PORT;

    private static final String DASHBOARD_STOP_TOKEN = NetworkConfig.DASHBOARD_STOP_TOKEN;

    /** Global flag that controls the main accept loop. */
    private static volatile boolean isRunning = true;

    /** Total number of vehicles expected in this scenario (read from JSON). */
    private static int totalVehiclesExpectedCount = 0;

    /** Number of vehicles that have already exited the system. */
    private static int vehiclesExitedCount = 0;

    /** Per-type counters for vehicles that left the system. */
    private static int exitedMotorbikesCount = 0;
    private static int exitedCarsCount = 0;
    private static int exitedTrucksCount = 0;

    /**
     * First arrival time to the system (in "system seconds" used by GeneratorMain),
     * and last exit time at S. Used to compute total simulation time.
     */
    private static double firstArrivalSystemTime = Double.POSITIVE_INFINITY;
    private static double lastExitSystemTime = 0.0;

    /**
     * Dwell statistics per vehicle type (MOTORBIKE, CAR, TRUCK).
     */
    private static final Map<VehicleType, DwellStats> dwellByType = new EnumMap<>(VehicleType.class);

    static {
        initializeDwellStatsMap();
        initializeExpectedVehicleCountFromScenario();
    }

    /**
     * Initializes the dwell statistics map with an empty DwellStats for each vehicle type.
     */
    private static void initializeDwellStatsMap() {
        for (VehicleType type : VehicleType.values()) {
            dwellByType.put(type, new DwellStats());
        }
    }

    /**
     * Reads the scenario configuration, loads the vehicle JSON, and sets the
     * expected number of vehicles for this run.
     *
     * If something fails, falls back to Integer.MAX_VALUE so the exit node
     * never prematurely decides that “all vehicles have exited”.
     */
    private static void initializeExpectedVehicleCountFromScenario() {
        TrafficScenarioConfig scenario = TrafficScenarioConfig.fromSystemProperties();
        String configPath = scenario.getVehiclesConfigPath();

        try {
            VehicleConfigLoader configLoader = new VehicleConfigLoader(scenario);
            totalVehiclesExpectedCount = configLoader.loadFromJson(configPath).size();
            System.out.printf(
                    "[S] Expected total number of vehicles: %d (file=%s)%n",
                    totalVehiclesExpectedCount,
                    configPath
            );
        } catch (Exception e) {
            System.err.println("[S] ERROR loading vehicle config: " + e.getMessage());
            totalVehiclesExpectedCount = Integer.MAX_VALUE;
        }
    }

    public static void main(String[] args) {
        try (ServerSocket serverSocket = new ServerSocket(EXIT_NODE_PORT)) {
            System.out.printf("[S] Listening on port %d...%n", EXIT_NODE_PORT);

            while (isRunning) {
                Socket clientSocket = serverSocket.accept();
                new Thread(
                        () -> handleClientConnection(clientSocket),
                        "S-ClientHandler"
                ).start();
            }

            System.out.println("[S] STOP received. Shutting down S node.");

        } catch (Exception e) {
            System.err.println("[S] ERROR in main: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void handleClientConnection(Socket clientSocket) {
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(clientSocket.getInputStream()))) {

            String line;
            while ((line = in.readLine()) != null) {
                VehicleMessage message = VehicleMessage.fromJson(line);

                if (message.getType() == MessageType.STOP) {
                    System.out.println("[S] STOP message received. Terminating S node.");
                    isRunning = false;
                    return;
                }
                handleVehicleExit(message);
            }

        } catch (Exception e) {
            System.err.println("[S] ERROR handling connection: " + e.getMessage());
        } finally {
            try {
                clientSocket.close();
            } catch (Exception ignored) {}
        }
    }

    /**
     * Handles the logic of a single vehicle exiting the system through node S:
     *  - compute dwell time
     *  - update per-type stats
     *  - log exit
     *  - update global counters
     *  - when all vehicles have exited, send final stats and STOP.
     */
    private static void handleVehicleExit(VehicleMessage message) {

        NodeId fromNode = message.getFromNode();
        VehicleType vehicleType = message.getVehicleType();

        double exitSystemTime = System.currentTimeMillis() / 1000.0;

        double arrivalSystemTime = message.getArrivalSystemTime();

        double dwellSeconds = exitSystemTime - arrivalSystemTime;

        if (dwellSeconds < 0) {
            dwellSeconds = 0.0;
        }

        long arrivalMillis = (long) (arrivalSystemTime * 1000);
        long exitMillis = (long) (exitSystemTime * 1000);

        updateFirstAndLastTimes(arrivalSystemTime, exitSystemTime);

        LocalTime entryTime = Instant.ofEpochMilli(arrivalMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalTime()
                .truncatedTo(ChronoUnit.SECONDS);

        LocalTime exitTime = Instant.ofEpochMilli(exitMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalTime()
                .truncatedTo(ChronoUnit.SECONDS);

        System.out.printf(
                "[S] Vehicle %d (%s): entry=%s, exit=%s, time in system=%.2fs%n",
                message.getVehicleId(),
                vehicleType,
                entryTime,
                exitTime,
                dwellSeconds
        );

        sendVehicleDwellToDashboard(message.getVehicleId(), vehicleType, entryTime, exitTime, dwellSeconds);

        DwellStats vehicleTypeDwellStats = dwellByType.get(vehicleType);
        if (vehicleTypeDwellStats != null) {
            vehicleTypeDwellStats.addSample(dwellSeconds);
        }

        Vehicle vehicleForLogger = new Vehicle(message.getVehicleId(), message.getVehicleType(), fromNode, 0.0);

        incrementExitCountersByType(vehicleType);

        DistributedLogger.logVehicleExit(vehicleForLogger, fromNode != null ? fromNode.name() : "UNKNOWN");

        vehiclesExitedCount++;
        System.out.printf("[S] Vehicle %d exited. Total exited = %d / %d%n", vehicleForLogger.getId(), vehiclesExitedCount, totalVehiclesExpectedCount);
        System.out.println();

        sendExitStatsToDashboard(vehiclesExitedCount);

        if (vehiclesExitedCount >= totalVehiclesExpectedCount) {
            System.out.println("[S] All vehicles have exited the system.");
            printDwellSummaryByVehicleType();
            sendGlobalDwellStatsToDashboard();
            sendSimulationTimeToDashboard();
            System.out.println("[S] Broadcasting STOP to all nodes and dashboard...");
            broadcastStopToAllNodesAndDashboard();
            isRunning = false;
        }
    }

    private static void updateFirstAndLastTimes(double arrivalTime, double exitTime) {
        if (arrivalTime < firstArrivalSystemTime) {
            firstArrivalSystemTime = arrivalTime;
        }
        if (exitTime > lastExitSystemTime) {
            lastExitSystemTime = exitTime;
        }
    }

    private static void incrementExitCountersByType(VehicleType type) {
        if (type == VehicleType.MOTORBIKE) {
            exitedMotorbikesCount++;
        } else if (type == VehicleType.CAR) {
            exitedCarsCount++;
        } else if (type == VehicleType.TRUCK) {
            exitedTrucksCount++;
        }
    }

    /**
     * Sends current EXIT node stats to the dashboard so that EXIT appears as a node
     * with its own "PASSED" count and per-type counts.
     */
    private static void sendExitStatsToDashboard(int currentVehiclesExitedCount) {
        try (Socket socket = new Socket(DASHBOARD_HOST, DASHBOARD_PORT);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            String statsLine =
                    "NODE=EXIT;TL=Exit,QUEUE=0,MAX=0,AVG=0" +
                            ",PASSED=" + currentVehiclesExitedCount +
                            ",MOTO=" + exitedMotorbikesCount +
                            ",CAR=" + exitedCarsCount +
                            ",TRUCK=" + exitedTrucksCount;

            out.println(statsLine);

        } catch (Exception e) {
            System.err.println("[S] ERROR sending EXIT stats to dashboard: " + e.getMessage());
        }
    }

    /**
     * Prints a summary of dwell time per vehicle type to the console.
     */
    private static void printDwellSummaryByVehicleType() {
        System.out.println();
        System.out.println("[S] Dwell time statistics by vehicle type:");

        for (VehicleType type : VehicleType.values()) {
            DwellStats stats = dwellByType.get(type);
            if (stats == null || stats.count == 0) {
                System.out.printf("  - %s: no vehicles%n", type);
            } else {
                System.out.printf(
                        "  - %s: min = %.2fs, avg = %.2fs, max = %.2fs (n = %d)%n",
                        type.name(),
                        stats.min,
                        stats.getAvg(),
                        stats.max,
                        stats.count
                );
            }
        }
        System.out.println();
    }

    /**
     * Sends per-vehicle dwell info to the dashboard.
     *
     * Expected format at dashboard side:
     *   NODE=EXIT;VEHICLE=...,TYPE=...,IN=...,OUT=...,DWELL=...
     */
    private static void sendVehicleDwellToDashboard(int vehicleId, VehicleType type, LocalTime entryTime, LocalTime exitTime, double dwellSeconds) {

        try (Socket socket = new Socket(DASHBOARD_HOST, DASHBOARD_PORT);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            String line = String.format(
                    "NODE=EXIT;VEHICLE=%d,TYPE=%s,IN=%s,OUT=%s,DWELL=%.2f",
                    vehicleId,
                    type,
                    entryTime,
                    exitTime,
                    dwellSeconds
            );
            out.println(line);

        } catch (Exception e) {
            System.err.printf("[S] ERROR sending per-vehicle dwell to dashboard: %s%n", e.getMessage());
        }
    }

    /**
     * Sends aggregated dwell statistics (min, avg, max, count) per vehicle type
     * to the dashboard.
     *
     * Expected format:
     *   NODE=EXIT;GLOBAL_DWELL;TYPE=CAR,MIN=13.16,AVG=170.50,MAX=269.72,COUNT=88
     */
    private static void sendGlobalDwellStatsToDashboard() {
        try (Socket socket = new Socket(DASHBOARD_HOST, DASHBOARD_PORT);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            for (VehicleType type : VehicleType.values()) {
                DwellStats stats = dwellByType.get(type);
                if (stats == null || stats.count == 0) {
                    continue;
                }

                String line = String.format(
                        "NODE=EXIT;GLOBAL_DWELL;TYPE=%s,MIN=%.2f,AVG=%.2f,MAX=%.2f,COUNT=%d",
                        type.name(),
                        stats.min,
                        stats.getAvg(),
                        stats.max,
                        stats.count
                );
                out.println(line);
            }

        } catch (Exception e) {
            System.err.printf("[S] ERROR sending global dwell stats to dashboard: %s%n", e.getMessage());
        }
    }

    /**
     * Sends total simulation time to the dashboard.
     *
     * Expected format:
     *   NODE=EXIT;SIMTIME=469.82
     */
    private static void sendSimulationTimeToDashboard() {
        if (firstArrivalSystemTime == Double.POSITIVE_INFINITY || lastExitSystemTime == 0.0) {
            return;
        }

        double simulationSeconds = lastExitSystemTime - firstArrivalSystemTime;

        System.out.printf("[S] Total simulation time (1st IN to last OUT) = %.2fs%n", simulationSeconds
        );

        try (Socket socket = new Socket(DASHBOARD_HOST, DASHBOARD_PORT);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            String line = String.format("NODE=EXIT;SIMTIME=%.2f", simulationSeconds);
            out.println(line);

        } catch (Exception e) {
            System.err.printf("[S] ERROR sending simulation time to dashboard: %s%n", e.getMessage());
        }
    }

    /**
     * Sends a STOP VehicleMessage to all node processes (Cr1..Cr5, S, etc.)
     * and sends the STOP token to the dashboard.
     */
    private static void broadcastStopToAllNodesAndDashboard() {
        for (int port : NetworkConfig.allNodePorts()) {
            try {
                VehicleMessageADT sender =
                        new TcpVehicleMessageSender("localhost", port);

                VehicleMessage stopMessage = VehicleMessage.forStop();
                sender.send(stopMessage);

                System.out.printf("[S]   STOP sent to node port %d%n", port);

            } catch (Exception e) {
                System.err.printf(
                        "[S] ERROR sending STOP to node port %d: %s%n",
                        port,
                        e.getMessage()
                );
            }
        }

        try (Socket socket = new Socket(DASHBOARD_HOST, DASHBOARD_PORT);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            out.println(DASHBOARD_STOP_TOKEN);
            System.out.println("[S] STOP sent to Dashboard.");

        } catch (Exception e) {
            System.err.printf(
                    "[S] ERROR sending STOP to Dashboard: %s%n",
                    e.getMessage()
            );
        }
    }
}
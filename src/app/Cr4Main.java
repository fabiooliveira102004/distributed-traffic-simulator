package app;

import messaging.ConsoleVehicleMessageSender;
import messaging.IntersectionTrafficCoordinator;
import messaging.TrafficLightWorker;
import messaging.VehicleMessage;
import messaging.VehicleMessageADT;
import model.enums.*;
import model.PedestrianTrafficLight;
import model.TrafficLight;
import simulation.NetworkConfig;
import simulation.SimulationConfig;
import stats.IntersectionStatsReporter;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

import static simulation.SimulationConfig.GREEN_DURATION;
import static simulation.SimulationConfig.RED_DURATION;

/**
 * Main process for intersection Cr4.
 *
 * Handles:
 *  - Vehicle approach: Cr1 -> Cr4
 *  - One TrafficLightWorker for Cr1->Cr4
 *  - A PedestrianTrafficLight controlling pedestrian crossing at Cr4
 *  - Receiving VehicleMessage via TCP and routing them to the correct worker
 *  - Handling STOP messages to terminate workers and the pedestrian controller
 *  - Periodic stats reporting to the Dashboard via IntersectionStatsReporter
 */
public class Cr4Main {

    /** Global flag used to stop the server loop and worker threads. */
    private static volatile boolean isRunning = true;

    /** Pedestrian traffic light controller for Cr4. */
    private static PedestrianTrafficLight pedestrianTrafficLight;

    public static void main(String[] args) {
        try {
            TrafficLight trafficLightCr1ToCr4 = new TrafficLight(
                    TrafficLightId.Cr1_Cr4.asString(),
                    TrafficLightState.RED,
                    GREEN_DURATION,
                    RED_DURATION
            );

            VehicleMessageADT debugSender = new ConsoleVehicleMessageSender();

            List<TrafficLightWorker> trafficLightWorkers = new ArrayList<>();
            IntersectionTrafficCoordinator coordinator =
                    new IntersectionTrafficCoordinator(trafficLightWorkers);

            TrafficLightWorker workerFromCr1 = new TrafficLightWorker(
                    trafficLightCr1ToCr4,
                    NodeId.Cr1,
                    NodeId.Cr4,
                    debugSender,
                    coordinator
            );

            trafficLightWorkers.add(workerFromCr1);

            Thread trafficLightThreadCr1 = new Thread(
                    workerFromCr1,
                    WorkerThreadId.TL_Cr1_Cr4.threadName()
            );
            trafficLightThreadCr1.start();

            IntersectionStatsReporter.startStatsSenderThread(
                    NodeId.Cr4,
                    () -> isRunning,
                    trafficLightCr1ToCr4
            );

            pedestrianTrafficLight = new PedestrianTrafficLight(
                    SimulationConfig.PED_WAIT_BEFORE_GREEN,
                    SimulationConfig.PED_GREEN_DURATION,
                    trafficLightCr1ToCr4
            );

            Thread pedestrianThread = new Thread(
                    pedestrianTrafficLight,
                    WorkerThreadId.PED_Cr4.threadName()
            );
            pedestrianThread.setDaemon(true);
            pedestrianThread.start();

            int listenPort = NetworkConfig.portOf(NodeId.Cr4);

            try (ServerSocket serverSocket = new ServerSocket(listenPort)) {
                System.out.printf("[Cr4] Listening on port %d...%n", listenPort);

                while (isRunning) {
                    Socket clientSocket = serverSocket.accept();
                    new Thread(
                            () -> handleClientConnection(clientSocket, workerFromCr1),
                            "Cr4-ClientHandler"
                    ).start();
                }

                System.out.println("[Cr4] STOP received. Shutting down process.");
            }

        } catch (Exception e) {
            System.err.println("[Cr4] ERROR: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Handles a single TCP client connection for Cr4:
     *  - Parses VehicleMessage from JSON
     *  - Reacts to STOP messages (stops vehicle worker + pedestrian controller)
     *  - Routes normal vehicle messages to the Cr1->Cr4 TrafficLightWorker
     */
    private static void handleClientConnection(Socket clientSocket, TrafficLightWorker workerFromCr1) {

        try (BufferedReader inputReader = new BufferedReader(
                new InputStreamReader(clientSocket.getInputStream()))) {

            String rawLine;
            while ((rawLine = inputReader.readLine()) != null) {
                VehicleMessage message = VehicleMessage.fromJson(rawLine);

                if (message.getType() == MessageType.STOP) {
                    System.out.println("[Cr4] STOP received. Stopping traffic lights and pedestrian controller...");

                    if (workerFromCr1 != null) {
                        workerFromCr1.stopWorker();
                    }

                    if (pedestrianTrafficLight != null) {
                        pedestrianTrafficLight.stop();
                    }

                    isRunning = false;
                    return;
                }

                // Normal vehicle movement message
                NodeId fromNode = message.getFromNode();

                if (fromNode == null) {
                    System.out.println("[Cr4] Message with null fromNode. Ignored.");
                    continue;
                }

                switch (fromNode) {
                    case Cr1 -> workerFromCr1.enqueue(message);
                    default -> System.out.printf("[Cr4] Unexpected origin node: %s%n", fromNode);
                }
            }

        } catch (Exception e) {
            System.err.println("[Cr4] Connection error: " + e.getMessage());
        } finally {
            try {
                clientSocket.close();
            } catch (Exception ignored) {}
        }
    }
}
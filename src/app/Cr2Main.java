package app;

import model.enums.*;
import messaging.ConsoleVehicleMessageSender;
import messaging.IntersectionTrafficCoordinator;
import messaging.TrafficLightWorker;
import messaging.VehicleMessage;
import messaging.VehicleMessageADT;
import model.TrafficLight;
import simulation.NetworkConfig;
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
 * Main process for intersection Cr2.
 *
 * Handles:
 *  - Three incoming approaches:
 *      * E2  -> Cr2
 *      * Cr1 -> Cr2
 *      * Cr3 -> Cr2
 *  - One TrafficLightWorker per incoming approach
 *  - Receiving VehicleMessage via TCP and routing them to the correct worker
 *  - Handling STOP messages to terminate workers and the process
 *  - Periodic stats reporting to the Dashboard via IntersectionStatsReporter
 */
public class Cr2Main {

    /** Global flag used to stop the server and worker threads. */
    private static volatile boolean isRunning = true;

    public static void main(String[] args) {
        try {
            TrafficLight trafficLightE2ToCr2 = new TrafficLight(
                    TrafficLightId.E2_Cr2.asString(),
                    TrafficLightState.RED,
                    GREEN_DURATION,
                    RED_DURATION
            );
            TrafficLight trafficLightCr1ToCr2 = new TrafficLight(
                    TrafficLightId.Cr1_Cr2.asString(),
                    TrafficLightState.RED,
                    GREEN_DURATION,
                    RED_DURATION
            );
            TrafficLight trafficLightCr3ToCr2 = new TrafficLight(
                    TrafficLightId.Cr3_Cr2.asString(),
                    TrafficLightState.RED,
                    GREEN_DURATION,
                    RED_DURATION
            );

            VehicleMessageADT debugSender = new ConsoleVehicleMessageSender();

            List<TrafficLightWorker> trafficLightWorkers = new ArrayList<>();
            IntersectionTrafficCoordinator coordinator =
                    new IntersectionTrafficCoordinator(trafficLightWorkers);

            TrafficLightWorker workerFromE2 = new TrafficLightWorker(
                    trafficLightE2ToCr2,
                    NodeId.E2,
                    NodeId.Cr2,
                    debugSender,
                    coordinator
            );
            TrafficLightWorker workerFromCr1 = new TrafficLightWorker(
                    trafficLightCr1ToCr2,
                    NodeId.Cr1,
                    NodeId.Cr2,
                    debugSender,
                    coordinator
            );
            TrafficLightWorker workerFromCr3 = new TrafficLightWorker(
                    trafficLightCr3ToCr2,
                    NodeId.Cr3,
                    NodeId.Cr2,
                    debugSender,
                    coordinator
            );

            trafficLightWorkers.add(workerFromE2);
            trafficLightWorkers.add(workerFromCr1);
            trafficLightWorkers.add(workerFromCr3);

            Thread trafficLightThreadE2 = new Thread(
                    workerFromE2,
                    WorkerThreadId.TL_E2_Cr2.threadName()
            );
            trafficLightThreadE2.start();

            Thread trafficLightThreadCr1 = new Thread(
                    workerFromCr1,
                    WorkerThreadId.TL_Cr1_Cr2.threadName()
            );
            trafficLightThreadCr1.start();

            Thread trafficLightThreadCr3 = new Thread(
                    workerFromCr3,
                    WorkerThreadId.TL_Cr3_Cr2.threadName()
            );
            trafficLightThreadCr3.start();

            IntersectionStatsReporter.startStatsSenderThread(
                    NodeId.Cr2,
                    () -> isRunning,
                    trafficLightE2ToCr2,
                    trafficLightCr1ToCr2,
                    trafficLightCr3ToCr2
            );

            int listenPort = NetworkConfig.portOf(NodeId.Cr2);

            try (ServerSocket serverSocket = new ServerSocket(listenPort)) {
                System.out.printf("[Cr2] Listening on port %d...%n", listenPort);

                while (isRunning) {
                    Socket clientSocket = serverSocket.accept();
                    new Thread(
                            () -> handleClientConnection(clientSocket, workerFromE2, workerFromCr1, workerFromCr3),
                            "Cr2-ClientHandler"
                    ).start();
                }

                System.out.println("[Cr2] STOP received. Shutting down process.");
            }

        } catch (Exception e) {
            System.err.println("[Cr2] ERROR: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Handles a single TCP client connection for Cr2:
     *  - Parses VehicleMessage from JSON
     *  - Reacts to STOP messages
     *  - Routes normal vehicle messages to the correct TrafficLightWorker
     */
    private static void handleClientConnection(Socket clientSocket, TrafficLightWorker workerFromE2, TrafficLightWorker workerFromCr1, TrafficLightWorker workerFromCr3) {
        try (BufferedReader inputReader = new BufferedReader(
                new InputStreamReader(clientSocket.getInputStream()))) {

            String rawLine;
            while ((rawLine = inputReader.readLine()) != null) {
                VehicleMessage message = VehicleMessage.fromJson(rawLine);

                if (message.getType() == MessageType.STOP) {
                    System.out.println("[Cr2] STOP received. Stopping traffic light workers...");

                    if (workerFromE2 != null) {
                        workerFromE2.stopWorker();
                    }
                    if (workerFromCr1 != null) {
                        workerFromCr1.stopWorker();
                    }
                    if (workerFromCr3 != null) {
                        workerFromCr3.stopWorker();
                    }

                    isRunning = false;
                    return;
                }

                // Normal vehicle movement message.
                // The message already contains:
                //  - full path
                //  - hopIndex
                //  - fromNode = path[hopIndex]
                //  - toNode   = path[hopIndex + 1] = Cr2 (this process)
                NodeId fromNode = message.getFromNode();

                if (fromNode == null) {
                    System.out.println("[Cr2] Message with null fromNode. Ignored.");
                    continue;
                }

                switch (fromNode) {
                    case E2 -> workerFromE2.enqueue(message);
                    case Cr1 -> workerFromCr1.enqueue(message);
                    case Cr3 -> workerFromCr3.enqueue(message);
                    default -> System.out.printf("[Cr2] Unexpected origin node: %s%n", fromNode);
                }
            }

        } catch (Exception e) {
            System.err.println("[Cr2] Connection error: " + e.getMessage());
        } finally {
            try {
                clientSocket.close();
            } catch (Exception ignored) {}
        }
    }
}
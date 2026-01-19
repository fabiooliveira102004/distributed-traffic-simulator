package app;

import messaging.ConsoleVehicleMessageSender;
import messaging.IntersectionTrafficCoordinator;
import messaging.TrafficLightWorker;
import messaging.VehicleMessage;
import messaging.VehicleMessageADT;
import model.enums.*;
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
 * Main process for intersection Cr1.
 *
 * Handles:
 *  - Two incoming approaches:
 *      * E1 -> Cr1
 *      * Cr2 -> Cr1
 *  - One TrafficLightWorker per incoming approach
 *  - Receiving VehicleMessage via TCP and routing them to the correct worker
 *  - Handling STOP messages to terminate workers and the process
 *  - Periodic stats reporting to the Dashboard via IntersectionStatsReporter
 */
public class Cr1Main {

    /** Global flag used to stop the server and worker threads. */
    private static volatile boolean isRunning = true;

    public static void main(String[] args) {
        try {
            TrafficLight trafficLightE1ToCr1 = new TrafficLight(
                    TrafficLightId.E1_Cr1.asString(),
                    TrafficLightState.RED,
                    GREEN_DURATION,
                    RED_DURATION
            );
            TrafficLight trafficLightCr2ToCr1 = new TrafficLight(
                    TrafficLightId.Cr2_Cr1.asString(),
                    TrafficLightState.RED,
                    GREEN_DURATION,
                    RED_DURATION
            );

            VehicleMessageADT debugSender = new ConsoleVehicleMessageSender();

            List<TrafficLightWorker> trafficLightWorkers = new ArrayList<>();
            IntersectionTrafficCoordinator coordinator =
                    new IntersectionTrafficCoordinator(trafficLightWorkers);

            TrafficLightWorker workerFromE1 = new TrafficLightWorker(
                    trafficLightE1ToCr1,
                    NodeId.E1,
                    NodeId.Cr1,
                    debugSender,
                    coordinator
            );
            TrafficLightWorker workerFromCr2 = new TrafficLightWorker(
                    trafficLightCr2ToCr1,
                    NodeId.Cr2,
                    NodeId.Cr1,
                    debugSender,
                    coordinator
            );

            trafficLightWorkers.add(workerFromE1);
            trafficLightWorkers.add(workerFromCr2);

            Thread trafficLightThreadE1 = new Thread(
                    workerFromE1,
                    WorkerThreadId.TL_E1_Cr1.threadName()
            );
            trafficLightThreadE1.start();

            Thread trafficLightThreadCr2 = new Thread(
                    workerFromCr2,
                    WorkerThreadId.TL_Cr2_Cr1.threadName()
            );
            trafficLightThreadCr2.start();

            IntersectionStatsReporter.startStatsSenderThread(
                    NodeId.Cr1,
                    () -> isRunning,
                    trafficLightE1ToCr1,
                    trafficLightCr2ToCr1
            );

            int listenPort = NetworkConfig.portOf(NodeId.Cr1);

            try (ServerSocket serverSocket = new ServerSocket(listenPort)) {
                System.out.printf("[Cr1] Listening on port %d...%n", listenPort);

                while (isRunning) {
                    Socket clientSocket = serverSocket.accept();
                    new Thread(
                            () -> handleClientConnection(clientSocket, workerFromE1, workerFromCr2),
                            "Cr1-ClientHandler"
                    ).start();
                }

                System.out.println("[Cr1] STOP received. Shutting down process.");
            }
        } catch (Exception e) {
            System.err.println("[Cr1] ERROR: " + e.getMessage());
            e.printStackTrace();
            // isRunning = false;  // intentionally not forcing here
        }
    }

    /**
     * Handles a single TCP client connection:
     *  - Parses VehicleMessage from JSON
     *  - Reacts to STOP messages
     *  - Routes normal vehicle messages to the correct TrafficLightWorker
     */
    private static void handleClientConnection(Socket clientSocket,
                                               TrafficLightWorker workerFromE1,
                                               TrafficLightWorker workerFromCr2) {

        try (BufferedReader inputReader = new BufferedReader(
                new InputStreamReader(clientSocket.getInputStream()))) {

            String rawLine;
            while ((rawLine = inputReader.readLine()) != null) {
                // System.out.println("[Cr1] RAW RECEIVED: " + rawLine);
                VehicleMessage message = VehicleMessage.fromJson(rawLine);

                // Special STOP message
                if (message.getType() == MessageType.STOP) {
                    System.out.println("[Cr1] STOP received. Stopping traffic light workers...");

                    if (workerFromE1 != null) {
                        workerFromE1.stopWorker();
                    }
                    if (workerFromCr2 != null) {
                        workerFromCr2.stopWorker();
                    }

                    isRunning = false;
                    return;
                }

                // Normal vehicle movement message:
                // the message already contains:
                //  - full path
                //  - hopIndex
                //  - fromNode = path[hopIndex]
                //  - toNode   = path[hopIndex + 1] = Cr1 (this process)
                NodeId fromNode = message.getFromNode();

                if (fromNode == null) {
                    System.out.println("[Cr1] Message with null fromNode. Ignoring.");
                    continue;
                }

                switch (fromNode) {
                    case E1 -> workerFromE1.enqueue(message);
                    case Cr2 -> workerFromCr2.enqueue(message);
                    default -> System.out.printf("[Cr1] Unexpected origin node: %s%n", fromNode);
                }
            }

        } catch (Exception e) {
            System.err.println("[Cr1] Connection error: " + e.getMessage());
        } finally {
            try {
                clientSocket.close();
            } catch (Exception ignored) {}
        }
    }
}
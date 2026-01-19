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
 * Main process for intersection Cr3.
 *
 * Handles:
 *  - Incoming approaches:
 *      * E3 -> Cr3
 *      * Cr2 -> Cr3
 *  - One TrafficLightWorker per approach
 *  - Receiving VehicleMessage via TCP and routing them to the correct worker
 *  - Handling STOP messages to terminate workers and this process
 *  - Periodic stats reporting to the Dashboard via IntersectionStatsReporter
 */
public class Cr3Main {

    /** Global flag used to stop the server loop and worker threads. */
    private static volatile boolean isRunning = true;

    public static void main(String[] args) {
        try {
            TrafficLight trafficLightE3ToCr3 = new TrafficLight(
                    TrafficLightId.E3_Cr3.asString(),
                    TrafficLightState.RED,
                    GREEN_DURATION,
                    RED_DURATION
            );
            TrafficLight trafficLightCr2ToCr3 = new TrafficLight(
                    TrafficLightId.Cr2_Cr3.asString(),
                    TrafficLightState.RED,
                    GREEN_DURATION,
                    RED_DURATION
            );

            VehicleMessageADT debugSender = new ConsoleVehicleMessageSender();

            List<TrafficLightWorker> trafficLightWorkers = new ArrayList<>();
            IntersectionTrafficCoordinator coordinator =
                    new IntersectionTrafficCoordinator(trafficLightWorkers);

            TrafficLightWorker workerFromE3 = new TrafficLightWorker(
                    trafficLightE3ToCr3,
                    NodeId.E3,
                    NodeId.Cr3,
                    debugSender,
                    coordinator
            );
            TrafficLightWorker workerFromCr2 = new TrafficLightWorker(
                    trafficLightCr2ToCr3,
                    NodeId.Cr2,
                    NodeId.Cr3,
                    debugSender,
                    coordinator
            );

            trafficLightWorkers.add(workerFromE3);
            trafficLightWorkers.add(workerFromCr2);

            Thread trafficLightThreadE3 = new Thread(
                    workerFromE3,
                    WorkerThreadId.TL_E3_Cr3.threadName()
            );
            trafficLightThreadE3.start();

            Thread trafficLightThreadCr2 = new Thread(
                    workerFromCr2,
                    WorkerThreadId.TL_Cr2_Cr3.threadName()
            );
            trafficLightThreadCr2.start();

            IntersectionStatsReporter.startStatsSenderThread(
                    NodeId.Cr3,
                    () -> isRunning,
                    trafficLightE3ToCr3,
                    trafficLightCr2ToCr3
            );

            int listenPort = NetworkConfig.portOf(NodeId.Cr3);

            try (ServerSocket serverSocket = new ServerSocket(listenPort)) {
                System.out.printf("[Cr3] Listening on port %d...%n", listenPort);

                while (isRunning) {
                    Socket clientSocket = serverSocket.accept();
                    new Thread(
                            () -> handleClientConnection(clientSocket, workerFromE3, workerFromCr2),
                            "Cr3-ClientHandler"
                    ).start();
                }

                System.out.println("[Cr3] STOP received. Shutting down process.");
            }

        } catch (Exception e) {
            System.err.println("[Cr3] ERROR: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Handles a single TCP client connection for Cr3:
     *  - Parses VehicleMessage from JSON
     *  - Reacts to STOP messages
     *  - Routes normal vehicle messages to the correct TrafficLightWorker
     */
    private static void handleClientConnection(Socket clientSocket, TrafficLightWorker workerFromE3, TrafficLightWorker workerFromCr2) {

        try (BufferedReader inputReader = new BufferedReader(
                new InputStreamReader(clientSocket.getInputStream()))) {

            String rawLine;
            while ((rawLine = inputReader.readLine()) != null) {
                // System.out.println("[Cr3] RAW RECEIVED: " + rawLine);
                VehicleMessage message = VehicleMessage.fromJson(rawLine);

                // Special STOP message
                if (message.getType() == MessageType.STOP) {
                    System.out.println("[Cr3] STOP received. Stopping traffic light workers...");

                    if (workerFromE3 != null) {
                        workerFromE3.stopWorker();
                    }
                    if (workerFromCr2 != null) {
                        workerFromCr2.stopWorker();
                    }

                    isRunning = false;   // stops main while(isRunning) loop
                    return;              // exit this handler
                }

                // Normal vehicle movement message
                NodeId fromNode = message.getFromNode();

                if (fromNode == null) {
                    System.out.println("[Cr3] Message with null fromNode. Ignored.");
                    continue;
                }

                switch (fromNode) {
                    case E3 -> workerFromE3.enqueue(message);
                    case Cr2 -> workerFromCr2.enqueue(message);
                    default -> System.out.printf("[Cr3] Unexpected origin node: %s%n", fromNode);
                }
            }

        } catch (Exception e) {
            System.err.println("[Cr3] Connection error: " + e.getMessage());
        } finally {
            try {
                clientSocket.close();
            } catch (Exception ignored) {}
        }
    }
}
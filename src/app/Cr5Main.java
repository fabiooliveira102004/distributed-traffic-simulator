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
 * Main process for intersection Cr5.
 *
 * Handles:
 *  - Vehicle approaches: Cr2 -> Cr5 and Cr4 -> Cr5
 *  - One TrafficLightWorker per incoming road
 *  - Receiving VehicleMessage via TCP and routing them to the correct worker
 *  - Handling STOP messages to terminate workers and stop the process
 *  - Periodic stats reporting to the Dashboard via IntersectionStatsReporter
 */
public class Cr5Main {

    /** Global flag used to control the main server loop and workers. */
    private static volatile boolean isRunning = true;

    public static void main(String[] args) {
        try {
            TrafficLight trafficLightCr2ToCr5 = new TrafficLight(
                    TrafficLightId.Cr2_Cr5.asString(),
                    TrafficLightState.RED,
                    GREEN_DURATION,
                    RED_DURATION
            );

            TrafficLight trafficLightCr4ToCr5 = new TrafficLight(
                    TrafficLightId.Cr4_Cr5.asString(),
                    TrafficLightState.RED,
                    GREEN_DURATION,
                    RED_DURATION
            );

            VehicleMessageADT debugSender = new ConsoleVehicleMessageSender();

            List<TrafficLightWorker> trafficLightWorkers = new ArrayList<>();
            IntersectionTrafficCoordinator coordinator =
                    new IntersectionTrafficCoordinator(trafficLightWorkers);

            TrafficLightWorker workerFromCr2 = new TrafficLightWorker(
                    trafficLightCr2ToCr5,
                    NodeId.Cr2,
                    NodeId.Cr5,
                    debugSender,
                    coordinator
            );

            TrafficLightWorker workerFromCr4 = new TrafficLightWorker(
                    trafficLightCr4ToCr5,
                    NodeId.Cr4,
                    NodeId.Cr5,
                    debugSender,
                    coordinator
            );

            trafficLightWorkers.add(workerFromCr2);
            trafficLightWorkers.add(workerFromCr4);

            Thread trafficLightThreadCr2 = new Thread(
                    workerFromCr2,
                    WorkerThreadId.TL_Cr2_Cr5.threadName()
            );
            trafficLightThreadCr2.start();

            Thread trafficLightThreadCr4 = new Thread(
                    workerFromCr4,
                    WorkerThreadId.TL_Cr4_Cr5.threadName()
            );
            trafficLightThreadCr4.start();

            IntersectionStatsReporter.startStatsSenderThread(
                    NodeId.Cr5,
                    () -> isRunning,
                    trafficLightCr2ToCr5,
                    trafficLightCr4ToCr5
            );

            int listenPort = NetworkConfig.portOf(NodeId.Cr5);

            try (ServerSocket serverSocket = new ServerSocket(listenPort)) {
                System.out.printf("[Cr5] Listening on port %d...%n", listenPort);

                while (isRunning) {
                    Socket clientSocket = serverSocket.accept();
                    new Thread(
                            () -> handleClientConnection(clientSocket, workerFromCr2, workerFromCr4),
                            "Cr5-ClientHandler"
                    ).start();
                }

                System.out.println("[Cr5] STOP received. Shutting down process.");
            }

        } catch (Exception e) {
            System.err.println("[Cr5] ERROR: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Handles a single TCP client connection for Cr5:
     *  - Parses VehicleMessage from JSON
     *  - Reacts to STOP messages (stops both workers and terminates loop)
     *  - Routes normal vehicle messages to the correct TrafficLightWorker
     */
    private static void handleClientConnection(Socket clientSocket, TrafficLightWorker workerFromCr2, TrafficLightWorker workerFromCr4) {

        try (BufferedReader inputReader = new BufferedReader(
                new InputStreamReader(clientSocket.getInputStream()))) {

            String rawLine;
            while ((rawLine = inputReader.readLine()) != null) {

                VehicleMessage message = VehicleMessage.fromJson(rawLine);

                if (message.getType() == MessageType.STOP) {
                    System.out.println("[Cr5] STOP received. Stopping traffic lights...");

                    if (workerFromCr2 != null) {
                        workerFromCr2.stopWorker();
                    }
                    if (workerFromCr4 != null) {
                        workerFromCr4.stopWorker();
                    }

                    isRunning = false;
                    return;
                }

                NodeId fromNode = message.getFromNode();

                if (fromNode == null) {
                    System.out.println("[Cr5] Message with null fromNode. Ignored.");
                    continue;
                }

                switch (fromNode) {
                    case Cr2 -> workerFromCr2.enqueue(message);
                    case Cr4 -> workerFromCr4.enqueue(message);
                    default -> System.out.printf("[Cr5] Unexpected origin node: %s%n", fromNode);
                }
            }

        } catch (Exception e) {
            System.err.println("[Cr5] Connection error: " + e.getMessage());
        } finally {
            try {
                clientSocket.close();
            } catch (Exception ignored) {}
        }
    }
}
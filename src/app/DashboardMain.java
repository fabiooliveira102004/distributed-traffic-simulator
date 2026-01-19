package app;

import simulation.NetworkConfig;
import stats.GlobalDwellStats;
import stats.NodeGlobalStats;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central dashboard process.
 *
 * Responsibilities:
 *  - Listen on the dashboard port for stats lines from all nodes (Cr1..Cr5, EXIT/S)
 *  - Maintain the latest snapshot of:
 *      - Per-node traffic light statistics
 *      - Per-vehicle dwell times
 *      - Global dwell statistics by vehicle type
 *      - Overall simulation duration
 *  - Periodically print a formatted summary to the console.
 */
public class DashboardMain {

    /** TCP port used by all intersections to send stats to the dashboard. */
    private static final int DASHBOARD_PORT = NetworkConfig.DASHBOARD_PORT;

    /** Special line that tells the dashboard to stop. */
    private static final String DASHBOARD_STOP_TOKEN = NetworkConfig.DASHBOARD_STOP_TOKEN;

    /** Global flag that controls the main accept loop and the printer loop. */
    private static volatile boolean isRunning = true;

    /**
     * Last stats line received per node.
     *
     * Key: node id string (e.g. "Cr1", "Cr2", "Cr3", "Cr4", "Cr5", "EXIT")
     * Value: last raw stats line sent by that node.
     *
     * Example line:
     *   NODE=Cr1;TL=TrafficLight_E1_Cr1,QUEUE=3,MAX=7,AVG=1.40,PASSED=10,MOTO=...,CAR=...,TRUCK=...
     */
    private static final Map<String, String> lastStatsByNode = new ConcurrentHashMap<>();

    /**
     * Dwell statistics aggregated per vehicle type ("MOTORBIKE", "CAR", "TRUCK").
     */
    private static final Map<String, GlobalDwellStats> globalDwellByType = new java.util.HashMap<>();

    /**
     * Per-vehicle dwell lines to show in the dashboard.
     * Key: vehicle id
     * Value: formatted line describing entry, exit and dwell time.
     */
    private static final Map<Integer, String> vehicleDwellLines = new ConcurrentHashMap<>();

    /**
     * Total simulation time (from first IN to last OUT), in seconds.
     */
    private static double simulationTimeSeconds = 0.0;

    public static void main(String[] args) {
        // Background thread that periodically prints a snapshot of the current stats
        Thread printerThread = new Thread(DashboardMain::printLoop, "Dashboard-Printer");
        printerThread.setDaemon(true);
        printerThread.start();

        try (ServerSocket serverSocket = new ServerSocket(DASHBOARD_PORT)) {
            System.out.printf("[DASH] Listening on port %d...%n", DASHBOARD_PORT);

            while (isRunning) {
                Socket clientSocket = serverSocket.accept();
                new Thread(
                        () -> handleClientConnection(clientSocket),
                        "Dashboard-Client"
                ).start();
            }

            System.out.println("[DASH] Stopping dashboard...");

        } catch (Exception e) {
            System.err.println("[DASH][ERROR] " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void handleClientConnection(Socket clientSocket) {
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(clientSocket.getInputStream()))) {

            String line;
            while ((line = in.readLine()) != null) {

                // STOP command for dashboard
                if (DASHBOARD_STOP_TOKEN.equals(line.trim())) {
                    System.out.println("[DASH] STOP received. Finishing dashboard...");
                    isRunning = false;
                    return;
                }

                if (line.contains("GLOBAL_DWELL")) {
                    handleGlobalDwellLine(line);
                    continue;
                }

                if (line.contains("SIMTIME=")) {
                    handleSimulationTimeLine(line);
                    continue;
                }

                if (line.contains("VEHICLE=")) {
                    handleVehicleDwellLine(line);
                    continue;
                }

                // NODE=Cr1;TL=TrafficLight_E1_Cr1,QUEUE=3,MAX=7,AVG=1.40,PASSED=10,MOTO=..,CAR=..,TRUCK=..
                String nodeId = extractNodeId(line);
                if (nodeId == null) {
                    System.out.printf("[DASH] Unknown stats line: %s%n", line);
                } else {
                    lastStatsByNode.put(nodeId, line);
                }
            }

        } catch (Exception e) {
            System.err.println("[DASH][CLIENT][ERROR] " + e.getMessage());
        } finally {
            try {
                clientSocket.close();
            } catch (Exception ignored) {}
        }
    }

    /**
     * Extracts the node id from a stats line.
     *
     * Example:
     *  Input:  "NODE=Cr1;TL=TrafficLight_E1_Cr1,QUEUE=3,MAX=7,AVG=1.40,PASSED=10"
     *  Output: "Cr1"
     */
    private static String extractNodeId(String statsLine) {
        String[] parts = statsLine.split(";");
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.startsWith("NODE=")) {
                return trimmed.substring("NODE=".length());
            }
        }
        return null;
    }

    private static void printLoop() {
        try {
            while (isRunning) {
                Thread.sleep(3000);
                System.out.flush();
                String now = java.time.LocalTime.now()
                        .truncatedTo(java.time.temporal.ChronoUnit.SECONDS)
                        .toString();

                System.out.println("====================================================================================================================");
                System.out.printf("                                     DASHBOARD SNAPSHOT  [%s]%n", now);
                System.out.println("====================================================================================================================");
                System.out.println();

                if (lastStatsByNode.isEmpty()) {
                    System.out.println("No intersection statistics received yet.");
                    System.out.println();
                    continue;
                }

                int totalQueueNow = 0; int totalPassedAtLights = 0; int totalVehiclesExited = 0;

                var sortedNodeIds = lastStatsByNode.keySet().stream().sorted().toList();

                for (String nodeId : sortedNodeIds) {
                    String line = lastStatsByNode.get(nodeId);
                    NodeGlobalStats nodeStats = computeNodeGlobalStats(line);

                    if ("EXIT".equalsIgnoreCase(nodeId) || "S".equalsIgnoreCase(nodeId)) {
                        totalVehiclesExited = nodeStats.getPassed();
                    } else {
                        totalQueueNow += nodeStats.getQueueNow();
                        totalPassedAtLights += nodeStats.getPassed();
                    }
                }

                System.out.printf(
                        "GLOBAL SUMMARY  |  In queue: %-4d   |   TL passages: %-4d   |   Vehicles exited: %-4d%n",
                        totalQueueNow,
                        totalPassedAtLights,
                        totalVehiclesExited
                );
                System.out.println("---------------------------------------------------------------------------------------------------------------------");
                System.out.println();

                for (String nodeId : sortedNodeIds) {
                    String line = lastStatsByNode.get(nodeId);
                    printNodeStats(nodeId, line);
                    System.out.println();
                }




                if (!vehicleDwellLines.isEmpty()) {
                    System.out.println("PER-VEHICLE DWELL DETAIL (entry / exit):");
                    vehicleDwellLines.keySet().stream()
                            .sorted()
                            .forEach(id ->
                                    System.out.println("  " + vehicleDwellLines.get(id))
                            );
                    System.out.println();
                }

                if (!globalDwellByType.isEmpty()) {
                    System.out.println("GLOBAL DWELL STATISTICS BY VEHICLE TYPE:");
                    for (var entry : globalDwellByType.entrySet()) {
                        String type = entry.getKey();
                        GlobalDwellStats stats = entry.getValue();
                        System.out.printf(
                                "  - %s: min = %.2fs, avg = %.2fs, max = %.2fs (n = %d)%n",
                                type, stats.min, stats.avg, stats.max, stats.count
                        );
                    }
                    System.out.println();
                }

                if (simulationTimeSeconds > 0.0) {
                    System.out.printf(
                            "Total simulation time (1st IN to last OUT) = %.2fs%n",
                            simulationTimeSeconds
                    );
                    System.out.println();
                }

                System.out.println("============================================================================================");
                System.out.println();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Computes node-level aggregated stats from a single line.
     *
     * It sums:
     *  - current queue sizes (QUEUE=)
     *  - total vehicles passed at lights (PASSED=)
     */
    private static NodeGlobalStats computeNodeGlobalStats(String statsLine) {NodeGlobalStats aggregatedStats = new NodeGlobalStats();

        String[] parts = statsLine.split(";");
        for (int i = 1; i < parts.length; i++) {
            String tlPart = parts[i].trim();
            if (!tlPart.startsWith("TL=")) {
                continue;
            }

            String[] fields = tlPart.split(",");
            for (String field : fields) {
                String trimmedField = field.trim();

                if (trimmedField.startsWith("QUEUE=")) {
                    try {
                        int queueValue = Integer.parseInt(
                                trimmedField.substring("QUEUE=".length())
                        );
                        aggregatedStats.addQueueSize(queueValue);
                    } catch (NumberFormatException ignored) {}
                } else if (trimmedField.startsWith("PASSED=")) {
                    try {
                        int passedValue = Integer.parseInt(
                                trimmedField.substring("PASSED=".length())
                        );
                        aggregatedStats.addPassedCount(passedValue);
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        return aggregatedStats;
    }

    private static void printNodeStats(String nodeId, String statsLine) {
        String[] parts = statsLine.split(";");
        if (parts.length == 0) {
            return;
        }

        System.out.printf("%s%n", nodeId.toUpperCase());

        System.out.printf(
                "  %-26s %-15s %-15s %-15s %-15s %-18s %-15s %-15s%n",
                "Traffic Light",
                "Current Queue",
                "Max Queue",
                "Avg Queue",
                "Total Passed",
                "Motorbikes",
                "Cars",
                "Trucks"
        );

        System.out.println(
                "  -----------------------------------------------------------------------------------------------" +
                        "----------------------------------------"
        );

        // For each traffic light reported in this node
        for (int i = 1; i < parts.length; i++) {
            String tlPart = parts[i].trim(); // TL=...,QUEUE=...,MAX=...,AVG=...,PASSED=...,MOTO=..,CAR=..,TRUCK=..

            if (!tlPart.startsWith("TL=")) {
                continue;
            }

            String[] fields = tlPart.split(",");

            String trafficLightId = null;
            String currentQueue = "0";
            String maxQueue = "0";
            String avgQueue = "0";
            String totalPassed = "0";
            String motorbikes = "0";
            String cars = "0";
            String trucks = "0";

            for (String field : fields) {
                String trimmed = field.trim();

                if (trimmed.startsWith("TL=")) {
                    trafficLightId = trimmed.substring("TL=".length());
                } else if (trimmed.startsWith("QUEUE=")) {
                    currentQueue = trimmed.substring("QUEUE=".length());
                } else if (trimmed.startsWith("MAX=")) {
                    maxQueue = trimmed.substring("MAX=".length());
                } else if (trimmed.startsWith("AVG=")) {
                    avgQueue = trimmed.substring("AVG=".length());
                } else if (trimmed.startsWith("PASSED=")) {
                    totalPassed = trimmed.substring("PASSED=".length());
                } else if (trimmed.startsWith("MOTO=")) {
                    motorbikes = trimmed.substring("MOTO=".length());
                } else if (trimmed.startsWith("CAR=")) {
                    cars = trimmed.substring("CAR=".length());
                } else if (trimmed.startsWith("TRUCK=")) {
                    trucks = trimmed.substring("TRUCK=".length());
                }
            }

            System.out.printf(
                    "  %-26s %-15s %-15s %-15s %-15s %-18s %-15s %-15s%n",
                    trafficLightId,
                    currentQueue,
                    maxQueue,
                    avgQueue,
                    totalPassed,
                    motorbikes,
                    cars,
                    trucks
            );
        }
    }

    /**
     * Handles lines with per-vehicle dwell information.
     *
     * Expected format:
     *   NODE=EXIT;VEHICLE=...,TYPE=...,IN=...,OUT=...,DWELL=...
     */
    private static void handleVehicleDwellLine(String line) {
        String[] parts = line.split(";");
        if (parts.length < 2) {
            return;
        }

        String fieldsPart = parts[1].trim(); // "VEHICLE=...,TYPE=...,IN=...,OUT=...,DWELL=..."
        String[] fields = fieldsPart.split(",");

        int vehicleId = -1;
        String type = "";
        String timeIn = "";
        String timeOut = "";
        String dwellSeconds = "";

        for (String field : fields) {
            String trimmed = field.trim();

            if (trimmed.startsWith("VEHICLE=")) {
                try {
                    vehicleId = Integer.parseInt(trimmed.substring("VEHICLE=".length()));
                } catch (NumberFormatException ignored) {}
            } else if (trimmed.startsWith("TYPE=")) {
                type = trimmed.substring("TYPE=".length());
            } else if (trimmed.startsWith("IN=")) {
                timeIn = trimmed.substring("IN=".length());
            } else if (trimmed.startsWith("OUT=")) {
                timeOut = trimmed.substring("OUT=".length());
            } else if (trimmed.startsWith("DWELL=")) {
                dwellSeconds = trimmed.substring("DWELL=".length());
            }
        }

        if (vehicleId >= 0) {
            String formatted = String.format(
                    "V%-3d %-10s entry=%s exit=%s dwell=%ss",
                    vehicleId,
                    type,
                    timeIn,
                    timeOut,
                    dwellSeconds
            );
            vehicleDwellLines.put(vehicleId, formatted);
        }
    }

    /**
     * Handles lines with global dwell statistics per vehicle type.
     *
     * Expected format:
     *   NODE=EXIT;GLOBAL_DWELL;TYPE=CAR,MIN=13.16,AVG=170.50,MAX=269.72,COUNT=88
     */
    private static void handleGlobalDwellLine(String line) {
        try {
            String[] parts = line.split(";");
            if (parts.length < 3) {
                return;
            }

            String metricsPart = parts[2]; // TYPE=...,MIN=...,AVG=...,MAX=...,COUNT=...

            String[] metrics = metricsPart.split(",");
            String type = null;
            double min = 0;
            double avg = 0;
            double max = 0;
            int count = 0;

            for (String metric : metrics) {
                String[] pair = metric.split("=");
                if (pair.length != 2) {
                    continue;
                }

                String key = pair[0].trim();
                String value = pair[1].trim();

                switch (key) {
                    case "TYPE" -> type = value;
                    case "MIN"  -> min = Double.parseDouble(value);
                    case "AVG"  -> avg = Double.parseDouble(value);
                    case "MAX"  -> max = Double.parseDouble(value);
                    case "COUNT"-> count = Integer.parseInt(value);
                }
            }

            if (type != null) {
                globalDwellByType.put(
                        type,
                        new GlobalDwellStats(min, avg, max, count)
                );
            }
        } catch (Exception e) {
            System.err.println("[DASH] Error processing GLOBAL_DWELL line: " + e.getMessage());
        }
    }

    /**
     * Handles lines with total simulation time.
     *
     * Expected format:
     *   NODE=EXIT;SIMTIME=469.82
     */
    private static void handleSimulationTimeLine(String line) {
        try {
            String[] parts = line.split(";");
            for (String part : parts) {
                String trimmed = part.trim();
                if (trimmed.startsWith("SIMTIME=")) {
                    String value = trimmed.substring("SIMTIME=".length());
                    value = value.replace(',', '.');
                    simulationTimeSeconds = Double.parseDouble(value);
                }
            }
        } catch (Exception e) {
            System.err.println("[DASH] Error processing SIMTIME line: " + e.getMessage());
        }
    }
}
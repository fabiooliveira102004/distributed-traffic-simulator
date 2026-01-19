package stats;

import model.enums.NodeId;
import model.TrafficLight;
import simulation.NetworkConfig;

import java.io.PrintWriter;
import java.net.Socket;
import java.util.function.BooleanSupplier;

/**
 * Periodically sends intersection statistics to the DashboardMain process.
 *
 * Each intersection process (Cr1..Cr5, S) can start one stats sender thread
 * that:
 *  - builds a single line with stats for all its traffic lights;
 *  - sends that line via TCP to the dashboard;
 *  - repeats every fixed interval while the node is running.
 */
public final class IntersectionStatsReporter {

    private static final String DASHBOARD_HOST = NetworkConfig.DASHBOARD_HOST;
    private static final int DASHBOARD_PORT = NetworkConfig.DASHBOARD_PORT;

    /** Interval between stats sends (in milliseconds). */
    private static final long STATS_SEND_INTERVAL_MS = 2000L;

    private IntersectionStatsReporter() {}

    /**
     * Starts a background thread that periodically sends stats about this
     * intersection's traffic lights to the DashboardMain process.
     *
     * @param nodeId logical id of the node (e.g. NodeId.Cr1, NodeId.Cr2, ...)
     * @param isNodeRunning function that tells if the main process is still running
     * @param trafficLights traffic lights of this intersection
     */
    public static void startStatsSenderThread(NodeId nodeId,
                                              BooleanSupplier isNodeRunning,
                                              TrafficLight... trafficLights) {

        Thread statsSenderThread = new Thread(
                () -> runStatsSenderLoop(nodeId, isNodeRunning, trafficLights),
                nodeId.name() + "-StatsSender"
        );

        statsSenderThread.setDaemon(true);
        statsSenderThread.start();
    }

    /**
     * Main loop of the stats sender thread.
     */
    private static void runStatsSenderLoop(NodeId nodeId, BooleanSupplier isNodeRunning, TrafficLight... trafficLights) {
        String nodeName = nodeId.name(); // e.g. "Cr1"

        while (isNodeRunning.getAsBoolean()) {
            try {
                String statsLine = buildStatsLine(nodeName, trafficLights);
                sendStatsLineToDashboard(nodeName, statsLine);

                Thread.sleep(STATS_SEND_INTERVAL_MS); // send stats periodically

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    /**
     * Builds one stats line for a given node, including all its traffic lights.
     *
     * Format (unchanged):
     *   NODE=Cr1;TL=TrafficLight_E1_Cr1,QUEUE=3,MAX=7,AVG=1.40,PASSED=10,MOTO=...,CAR=...,TRUCK=...
     */
    private static String buildStatsLine(String nodeName, TrafficLight... trafficLights) {

        StringBuilder lineBuilder = new StringBuilder();
        lineBuilder.append("NODE=").append(nodeName);

        for (TrafficLight trafficLight : trafficLights) {
            var stats = trafficLight.getStatistics();

            lineBuilder.append(";");
            lineBuilder.append("TL=").append(trafficLight.getId());
            lineBuilder.append(",QUEUE=").append(trafficLight.getQueueSize());
            lineBuilder.append(",MAX=").append(stats.getMaxQueueLength());

            String avgStr = String.format(java.util.Locale.US, "%.2f", stats.getAverageQueueLength());

            lineBuilder.append(",AVG=").append(avgStr);
            lineBuilder.append(",PASSED=").append(stats.getTotalVehiclesPassed());
            lineBuilder.append(",MOTO=").append(stats.getPassedMotorbike());
            lineBuilder.append(",CAR=").append(stats.getPassedCar());
            lineBuilder.append(",TRUCK=").append(stats.getPassedTruck());
        }
        return lineBuilder.toString();
    }

    /**
     * Sends a single stats line to the dashboard via TCP.
     */
    private static void sendStatsLineToDashboard(String nodeName,
                                                 String statsLine) {
        try (Socket socket = new Socket(DASHBOARD_HOST, DASHBOARD_PORT);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            out.println(statsLine);

        } catch (Exception e) {
            System.err.printf(
                    "[%s][STATS] Failed to send stats: %s%n",
                    nodeName,
                    e.getMessage()
            );
        }
    }
}
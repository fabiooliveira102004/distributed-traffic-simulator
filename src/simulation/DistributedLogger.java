package simulation;

import model.enums.NodeId;
import model.enums.TrafficLightState;
import model.TrafficLight;
import model.Vehicle;

import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Logger for the DISTRIBUTED system.
 *
 * Uses the local process clock (t = seconds since process start).
 * Message formats are inspired by the SimulationLogger of the monolithic simulation.
 */
public final class DistributedLogger {

    /**
     * Nano timestamp at process start, used to compute elapsed seconds.
     */
    private static final long PROCESS_START_NANO = System.nanoTime();

    /**
     * Formatter for wall-clock timestamps in log lines.
     */
    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    /**
     * Formatter for timestamps used in log file names.
     */
    private static final DateTimeFormatter FILE_TIMESTAMP_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    /**
     * Path of the event log file used by this process.
     */
    private static final String EVENT_LOG_FILE_PATH = initializeEventLogFilePath();

    /**
     * Private constructor – utility class only.
     */
    private DistributedLogger() { }

    /**
     * Initializes the log file path:
     *  - Ensures the Logs folder exists.
     *  - Tries to read a custom file name from -Dsd.logFile.
     *  - Falls back to Logs/events_yyyyMMdd_HHmmss.log if none is provided.
     */
    private static String initializeEventLogFilePath() {
        String logsFolder = "Logs";

        try {
            java.nio.file.Files.createDirectories(
                    java.nio.file.Path.of(logsFolder)
            );
        } catch (Exception e) {
            System.err.println("[LOGGER] Error creating Logs folder: " + e.getMessage());
        }

        String logFileFromProperty = System.getProperty("sd.logFile");

        String chosenLogFilePath;
        if (logFileFromProperty != null && !logFileFromProperty.isBlank()) {
            chosenLogFilePath = logFileFromProperty;
        } else {
            String timestampSuffix = LocalDateTime.now().format(FILE_TIMESTAMP_FORMATTER);
            chosenLogFilePath = logsFolder + "/events_" + timestampSuffix + ".log";
        }

        System.out.println("[LOGGER] Using events file: " + chosenLogFilePath);
        return chosenLogFilePath;
    }

    /**
     * Current wall-clock time formatted as HH:mm:ss.SSS.
     */
    private static String currentFormattedTime() {
        return LocalTime.now().format(TIME_FORMATTER);
    }

    /**
     * Current time in seconds since the process started.
     */
    public static double now() {
        long deltaNano = System.nanoTime() - PROCESS_START_NANO;
        return deltaNano / 1_000_000_000.0;
    }

    /**
     * Appends a single event line to:
     *  - System.out (console)
     *  - the events log file
     */
    private static synchronized void appendEventLineToLog(String line) {
        System.out.println(line);
        try {
            java.nio.file.Files.writeString(
                    java.nio.file.Path.of(EVENT_LOG_FILE_PATH),
                    line + System.lineSeparator(),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        } catch (Exception e) {
            System.err.println("[LOGGER] Error writing to events file: " + e.getMessage());
        }
    }

    /**
     * Logs when a vehicle is created and shows its path through the network.
     */
    public static void logVehicleCreated(Vehicle vehicle) {
        String timestamp = currentFormattedTime();

        // Header in console + file
        appendEventLineToLog("");
        appendEventLineToLog("==================================================================================================================");
        appendEventLineToLog(String.format(
                "VEHICLE %d (%s) - entry=%s, arrivalTime=%.1f",
                vehicle.getId(), vehicle.getType(), vehicle.getEntryId(), vehicle.getArrivalTime()
        ));
        appendEventLineToLog("==================================================================================================================");

        appendEventLineToLog(String.format(
                "[%s][CREATE][id=%d][type=%s][entry=%s]",
                timestamp,
                vehicle.getId(),
                vehicle.getType(),
                vehicle.getEntryId()
        ));
        appendEventLineToLog("");

        List<NodeId> path = vehicle.getPathEToS();
        if (path != null && !path.isEmpty()) {
            String pathString = path.stream()
                    .map(NodeId::name)
                    .collect(Collectors.joining(" -> "));
            appendEventLineToLog("    path: " + pathString);
            appendEventLineToLog("");
        }
    }

    /**
     * Logs when a vehicle is enqueued at a traffic light.
     */
    public static void logVehicleQueuedAtLight(Vehicle vehicle,
                                               String trafficLightId,
                                               int queueSize) {
        String timestamp = currentFormattedTime();

        appendEventLineToLog(String.format(
                "[%s] QUEUE_IN  V%-3d (%s) | queue size: %d",
                timestamp, vehicle.getId(), trafficLightId, queueSize
        ));
        appendEventLineToLog("");
    }

    /**
     * Logs when a vehicle leaves the queue and enters an intersection
     * through a specific traffic light.
     */
    public static void logVehicleLeaveLight(Vehicle vehicle,
                                            String fromNodeName,
                                            String toNodeName,
                                            TrafficLight trafficLight) {
        String timestamp = currentFormattedTime();

        appendEventLineToLog(String.format(
                "[%s] ENTER_INTERSECTION      V%-3d crossed %s -> %s (%s)",
                timestamp, vehicle.getId(), fromNodeName, toNodeName, trafficLight.getId()
        ));
        appendEventLineToLog("");
    }

    /**
     * Logs the movement of a vehicle between nodes (socket send).
     */
    public static void logVehicleMove(Vehicle vehicle, NodeId fromNode, NodeId toNode) {
        String timestamp = currentFormattedTime();
        appendEventLineToLog(String.format(
                "[%s] ARRIVE_TO_NEXT_INTERSECTION  V%-3d %s -> %s (socket)",
                timestamp, vehicle.getId(), fromNode.name(), toNode.name()
        ));
        appendEventLineToLog("");
    }

    /**
     * Logs when a vehicle leaves the system at the exit node.
     */
    public static void logVehicleExit(Vehicle vehicle, String fromNodeName) {
        String timestamp = currentFormattedTime();

        appendEventLineToLog(String.format(
                "[%s] EXIT      V%-3d left the system from %s",
                timestamp, vehicle.getId(), fromNodeName
        ));
        appendEventLineToLog("");
    }

    /**
     * Logs the current state of a single traffic light (to console only).
     */
    public static void logTrafficLightState(TrafficLight trafficLight) {
        String timestamp = currentFormattedTime();
        TrafficLightState state = trafficLight.getState();
        System.out.printf(
                "[%s] TL %-16s -> %s%n",
                timestamp, trafficLight.getId(), state
        );
    }

    /**
     * Logs the current queue size for a traffic light (to console only).
     */
    public static void logQueueSize(TrafficLight trafficLight, int queueSize) {
        String timestamp = currentFormattedTime();
        System.out.printf(
                "[%s] QUEUE %-16s | %d vehicles%n",
                timestamp, trafficLight.getId(), queueSize
        );
        System.out.println();
    }

    /**
     * Logs a snapshot of all traffic lights in an intersection.
     */
    public static void logTrafficLightSnapshot(List<TrafficLight> trafficLights) {
        String timestamp = currentFormattedTime();

        appendEventLineToLog("==========================================");
        appendEventLineToLog(String.format("[%s] Traffic Lights: ", timestamp));

        StringBuilder snapshotBuilder = new StringBuilder();
        for (TrafficLight trafficLight : trafficLights) {
            snapshotBuilder.append(String.format("[%s=%s] ",
                    trafficLight.getId(), trafficLight.getState()));
        }
        appendEventLineToLog(snapshotBuilder.toString());

        appendEventLineToLog("==========================================");
        appendEventLineToLog("");
    }

    /**
     * Logs the first hop of a vehicle sent by the Generator process
     * (entry node to first intersection).
     */
    public static void logGeneratorSendFirstHop(Vehicle vehicle, NodeId fromNode, NodeId toNode) {
        String timestamp = currentFormattedTime();

        appendEventLineToLog(String.format(
                "[%s][GEN][FIRST_HOP] V%-3d (%s) %s -> %s path=%s",
                timestamp,
                vehicle.getId(),
                vehicle.getType(),
                fromNode.name(),
                toNode.name(),
                vehicle.getPathEToS()
        ));
        appendEventLineToLog("");
    }
}
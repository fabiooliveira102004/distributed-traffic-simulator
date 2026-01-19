package simulation;

import model.enums.TrafficLightTimingPolicy;
import model.enums.VehicleType;

/**
 * Global simulation configuration parameters.
 *
 * - Base travel times between nodes for each vehicle type.
 * - Traffic light cycle durations (GREEN/RED).
 * - Adaptive green time parameters.
 * - Pedestrian crossing timings.
 * - Global traffic light timing policy (FIXED vs ADAPTIVE),
 *   read from the system property "sd.tlTiming".
 */
public final class SimulationConfig {

    // Travel times between nodes (in seconds)

    /** Base travel time for a car between two nodes. */
    public static final double T_CAR = 2.0;

    /** Base travel time for a motorbike between two nodes. */
    public static final double T_MOTO = 0.5 * T_CAR;

    /** Base travel time for a truck between two nodes. */
    public static final double T_TRUCK = 4.0 * T_MOTO;

    /** Time a vehicle spends crossing the intersection at a green light. */
    public static final double T_SEM = 1.0;

    // Traffic light durations (in seconds)

    /** Default green duration for a traffic light (fixed mode baseline). */
    public static final double GREEN_DURATION = 10.0;

    /** Default red duration for a traffic light. */
    public static final double RED_DURATION = 10.0;

    // Adaptive green time

    /** Extra seconds of green per vehicle in the queue. */
    public static final double EXTRA_GREEN_PER_VEHICLE = 1.0;

    /** Maximum allowed green duration (safety cap). */
    public static final double MAX_GREEN_DURATION = 30.0;

    // Pedestrian crossing timings (in seconds)

    /** Time pedestrians wait before getting green. */
    public static final double PED_WAIT_BEFORE_GREEN = 20.0;

    /** Time pedestrians have to cross (cars are red during this). */
    public static final double PED_GREEN_DURATION = 5.0;

    // Global traffic light timing policy (FIXED / ADAPTIVE)

    /**
     * Global timing policy for all traffic lights.
     * Loaded once from system property "sd.tlTiming".
     */
    private static final TrafficLightTimingPolicy TRAFFIC_LIGHT_TIMING_POLICY =
            initializeTrafficLightTimingPolicy();

    private SimulationConfig() {}

    /**
     * Reads the global traffic light timing policy from the system property
     * "sd.tlTiming" and logs the chosen value.
     */
    private static TrafficLightTimingPolicy initializeTrafficLightTimingPolicy() {
        String rawPolicyValue = System.getProperty("sd.tlTiming");
        TrafficLightTimingPolicy policy = TrafficLightTimingPolicy.fromString(rawPolicyValue);

        System.out.printf(
                "[SIM] Traffic light timing policy: %s%n",
                policy
        );

        return policy;
    }

    /**
     * Adaptive green duration:
     *  - Never less than GREEN_DURATION.
     *  - Increases by EXTRA_GREEN_PER_VEHICLE seconds per vehicle in the queue.
     *  - Capped by MAX_GREEN_DURATION.
     *
     * @param queueSize current queue size at the traffic light
     * @return adaptive green time in seconds
     */
    public static double adaptiveGreenDuration(int queueSize) {
        int nonNegativeQueueSize = Math.max(queueSize, 0);

        double dynamicGreenSeconds =
                GREEN_DURATION + nonNegativeQueueSize * EXTRA_GREEN_PER_VEHICLE;

        if (dynamicGreenSeconds > MAX_GREEN_DURATION) {
            dynamicGreenSeconds = MAX_GREEN_DURATION;
        }

        return dynamicGreenSeconds;
    }

    /**
     * Returns the base travel time between nodes for a given vehicle type.
     *
     * @param type vehicle type
     * @return travel time in seconds
     */
    public static double travelTimeFor(VehicleType type) {
        return switch (type) {
            case CAR -> SimulationConfig.T_CAR;
            case MOTORBIKE -> SimulationConfig.T_MOTO;
            case TRUCK -> SimulationConfig.T_TRUCK;
        };
    }

    /**
     * Returns the green duration for a given queue size, based on the global traffic light timing policy:
     *
     *  - FIXED -> always GREEN_DURATION (ignores queue size).
     *  - ADAPTIVE -> uses adaptiveGreenDuration(queueSize).
     *
     * @param queueSize current queue size
     * @return green time in seconds
     */
    public static double greenDurationFor(int queueSize) {
        return (TRAFFIC_LIGHT_TIMING_POLICY == TrafficLightTimingPolicy.FIXED)
                ? GREEN_DURATION
                : adaptiveGreenDuration(queueSize);
    }

    /**
     * Indicates whether the current global traffic light timing policy is ADAPTIVE.
     */
    public static boolean isAdaptiveTiming() {
        return TRAFFIC_LIGHT_TIMING_POLICY == TrafficLightTimingPolicy.ADAPTIVE;
    }
}
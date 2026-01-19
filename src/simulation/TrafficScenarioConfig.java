package simulation;

import model.enums.ArrivalModel;
import model.enums.TrafficLoad;

/**
 * Configuration of the traffic scenario used by the distributed simulation.
 * <p>
 * This class encapsulates:
 * <ul>
 *   <li>the desired traffic load ({@link TrafficLoad});</li>
 *   <li>the JSON file to load vehicles from;</li>
 *   <li>the real-time scaling factor for vehicle arrivals;</li>
 *   <li>the simulation delta time used by the {@code VehicleConfigLoader}.</li>
 * </ul>
 * <p>
 * Instances are immutable and typically created via
 * {@link #fromSystemProperties()} based on JVM system properties.
 */
public final class TrafficScenarioConfig {

    /**
     * Logical traffic load for this scenario (LOW, MEDIUM, HIGH).
     */
    private final TrafficLoad load;

    /**
     * Path to the JSON configuration file that contains the vehicles
     * for this scenario (e.g. {@code src/Config/vehicles_medium.json}).
     */
    private final String vehiclesConfigPath;

    /**
     * Real-time scaling factor (in milliseconds) for the arrival times.
     * <p>
     * Example: if {@code arrivalRealtimeScaleMs = 2000.0}, then
     * 1 unit of simulation arrival time corresponds to 2000 ms in real time.
     */
    private final double arrivalRealtimeScaleMs;

    /**
     * Simulation time step ({@code deltaT}) used by {@code VehicleConfigLoader}
     * when generating or adjusting arrival times.
     */
    private final double deltaTSimulation;

    private final ArrivalModel arrivalModel;

    private final double lambdaVehiclesPerSecond;

    /**
     * Creates a new {@code TrafficScenarioConfig} with all parameters explicitly set.
     *
     * @param load                   logical traffic load (LOW, MEDIUM, HIGH)
     * @param vehiclesConfigPath     path to the JSON file containing vehicles
     * @param arrivalRealtimeScaleMs real-time scaling factor for arrivals (ms per 1s of simulation)
     * @param deltaTSimulation       simulation delta T used by the loader
     */
    private TrafficScenarioConfig(
            TrafficLoad load,
            String vehiclesConfigPath,
            double arrivalRealtimeScaleMs,
            double deltaTSimulation,
            ArrivalModel arrivalModel,
            double lambdaVehiclesPerSecond
    ) {
        this.load = load;
        this.vehiclesConfigPath = vehiclesConfigPath;
        this.arrivalRealtimeScaleMs = arrivalRealtimeScaleMs;
        this.deltaTSimulation = deltaTSimulation;
        this.arrivalModel = arrivalModel;
        this.lambdaVehiclesPerSecond = lambdaVehiclesPerSecond;
    }

    /**
     * Builds a {@code TrafficScenarioConfig} based on JVM system properties.
     * <p>
     * It reads the property {@code sd.load} to determine the traffic load:
     * <ul>
     *   <li>{@code sd.load=LOW}</li>
     *   <li>{@code sd.load=MEDIUM}</li>
     *   <li>{@code sd.load=HIGH}</li>
     * </ul>
     * If the value is missing or invalid, {@link TrafficLoad#MEDIUM} is used.
     * <p>
     * For each load it also selects:
     * <ul>
     *   <li>a JSON file with vehicles (e.g. {@code vehicles_low.json});</li>
     *   <li>a real-time arrival scale (ms per 1s sim);</li>
     *   <li>a simulation {@code deltaT}.</li>
     *
     * @return a {@code TrafficScenarioConfig} consistent with system properties
     */
    public static TrafficScenarioConfig fromSystemProperties() {
        String raw = System.getProperty("sd.load", "MEDIUM").toUpperCase();

        TrafficLoad load;
        try {
            load = TrafficLoad.valueOf(raw);
        } catch (IllegalArgumentException ex) {
            System.out.printf("[SCENARIO] Invalid sd.load value '%s'. Using MEDIUM.%n", raw);
            load = TrafficLoad.MEDIUM;
        }

        String vehiclesConfigPath = switch (load) {
            case LOW -> "src/Config/vehicles_low.json";
            case MEDIUM -> "src/Config/vehicles_medium.json";
            case HIGH -> "src/Config/vehicles_high.json";
        };

        double arrivalRealtimeScaleMs = switch (load) {
            case LOW -> 4000.0;  // 4s real per 1s simulation
            case MEDIUM -> 2000.0;  // 2s real per 1s simulation
            case HIGH -> 1000.0;  // 1s real per 1s simulation
        };

        double deltaTSimulation = switch (load) {
            case LOW -> 3.0;
            case MEDIUM -> 2.0;
            case HIGH -> 1.0;
        };

        String rawArrival = System.getProperty("sd.arrivalModel", "FIXED_INTERVAL");

        ArrivalModel arrivalModel = ArrivalModel.fromString(rawArrival);

        double lambdaVehiclesPerSecond = switch (load) {
            case LOW -> 0.3;
            case MEDIUM -> 0.5;
            case HIGH -> 1.0;
        };

        System.out.printf(
                "[SCENARIO] load=%s, arrivalModel=%s, lambda=%.2f veh/s%n",
                load, arrivalModel, lambdaVehiclesPerSecond
        );

        return new TrafficScenarioConfig(
                load,
                vehiclesConfigPath,
                arrivalRealtimeScaleMs,
                deltaTSimulation,
                arrivalModel,
                lambdaVehiclesPerSecond
        );
    }

    /**
     * Returns the configured traffic load (LOW, MEDIUM, HIGH).
     */
    public TrafficLoad getLoad() {
        return load;
    }

    /**
     * Returns the path to the JSON file containing the vehicles
     * for this scenario.
     */
    public String getVehiclesConfigPath() {
        return vehiclesConfigPath;
    }

    /**
     * Returns the real-time scaling factor for arrivals, in milliseconds
     * per 1 unit of simulation arrival time.
     */
    public double getArrivalRealtimeScaleMs() {
        return arrivalRealtimeScaleMs;
    }

    /**
     * Returns the simulation delta T used by the {@code VehicleConfigLoader}.
     */
    public double getDeltaTSimulation() {
        return deltaTSimulation;
    }

    /**
     * Returns the arrival model configured for this scenario
     * (e.g. {@link ArrivalModel#FIXED_INTERVAL} or {@link ArrivalModel#POISSON}).
     */
    public ArrivalModel getArrivalModel() {
        return arrivalModel;
    }

    /**
     * Returns the average arrival rate λ in vehicles per second.
     * <p>
     * This value is only used when the arrival model is
     * {@link ArrivalModel#POISSON}. For deterministic arrivals it is
     * ignored by the current implementation.
     */
    public double getLambdaVehiclesPerSecond() {
        return lambdaVehiclesPerSecond;
    }
}
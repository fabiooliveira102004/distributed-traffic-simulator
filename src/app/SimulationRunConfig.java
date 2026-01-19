package app;

import model.enums.ArrivalModel;

/**
 * Holds the configuration selected by the user for a simulation run:
 * route policy, traffic load and traffic light timing policy.
 */
public class SimulationRunConfig {

    private final String routePolicy;
    private final String trafficLoad;
    private final String trafficLightTiming;
    private final String arrivalModel;

    /**
     * Creates a new immutable simulation configuration.
     *
     * @param routePolicy the chosen route policy (e.g. "JSON_FIXED")
     * @param trafficLoad the chosen traffic load (e.g. "LOW", "MEDIUM", "HIGH")
     * @param trafficLightTiming the chosen traffic light timing policy (e.g. "FIXED", "ADAPTIVE")
     */
    public SimulationRunConfig(String routePolicy, String trafficLoad, String trafficLightTiming, String arrivalModel) {
        this.routePolicy = routePolicy;
        this.trafficLoad = trafficLoad;
        this.trafficLightTiming = trafficLightTiming;
        this.arrivalModel = arrivalModel;
    }

    /**
     * @return the chosen route policy
     */
    public String getRoutePolicy() {
        return routePolicy;
    }

    /**
     * @return the chosen traffic load
     */
    public String getTrafficLoad() {
        return trafficLoad;
    }

    /**
     * @return the chosen traffic light timing policy
     */
    public String getTrafficLightTiming() {
        return trafficLightTiming;
    }

    public String getArrivalModel() {
        return arrivalModel;
    }

    @Override
    public String toString() {
        return "SimulationRunConfig{" +
                "routePolicy='" + routePolicy + '\'' +
                ", trafficLoad='" + trafficLoad + '\'' +
                ", trafficLightTiming='" + trafficLightTiming + '\'' +
                ", arrivalModel='" + arrivalModel + '\'' +
                '}';
    }
}
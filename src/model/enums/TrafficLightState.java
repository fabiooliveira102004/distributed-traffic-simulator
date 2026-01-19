package model.enums;

/**
 * Logical state of a vehicle traffic light.
 *
 * <p>In this model, a traffic light alternates between two states:</p>
 * <ul>
 *   <li>{@link #GREEN} – vehicles are allowed to cross the intersection;</li>
 *   <li>{@link #RED}   – vehicles must stop and wait in the queue.</li>
 * </ul>
 *
 * <p>These values are used by {@code TrafficLight} and
 * {@code TrafficLightWorker} to control vehicle flow in each intersection.</p>
 */
public enum TrafficLightState {

    /**
     * Vehicles are allowed to pass through the intersection.
     */
    GREEN,

    /**
     * Vehicles must stop and wait in the queue.
     */
    RED
}
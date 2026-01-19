package model.enums;

/**
 * Logical state of the pedestrian traffic light.
 *
 * <p>This enum is used to represent whether pedestrians are allowed
 * to cross or must wait:</p>
 * <ul>
 *   <li>{@link #RED}   – pedestrians must wait, cars may have GREEN.</li>
 *   <li>{@link #GREEN} – pedestrians are allowed to cross, cars are stopped.</li>
 * </ul>
 */
public enum PedestrianTrafficLightState {

    /**
     * Pedestrians must wait (no crossing allowed).
     */
    RED,

    /**
     * Pedestrians are allowed to cross the road.
     */
    GREEN;

    /**
     * @return {@code true} if pedestrians must wait (RED).
     */
    public boolean isRed() {
        return this == RED;
    }

    /**
     * @return {@code true} if pedestrians are allowed to cross (GREEN).
     */
    public boolean isGreen() {
        return this == GREEN;
    }
}
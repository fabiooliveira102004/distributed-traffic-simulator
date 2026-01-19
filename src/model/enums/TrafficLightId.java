package model.enums;

/**
 * Logical identifiers for all traffic lights in the network.
 *
 * <p>Each constant represents a directed traffic light between
 * a specific origin node and a destination node:</p>
 *
 * <ul>
 *   <li>{@link #E1_Cr1}  – entry node E1 to intersection Cr1</li>
 *   <li>{@link #Cr2_Cr1} – intersection Cr2 to intersection Cr1</li>
 *   <li>{@link #E2_Cr2}  – entry node E2 to intersection Cr2</li>
 *   <li>{@link #Cr1_Cr2} – intersection Cr1 to intersection Cr2</li>
 *   <li>{@link #Cr3_Cr2} – intersection Cr3 to intersection Cr2</li>
 *   <li>{@link #E3_Cr3}  – entry node E3 to intersection Cr3</li>
 *   <li>{@link #Cr2_Cr3} – intersection Cr2 to intersection Cr3</li>
 *   <li>{@link #Cr1_Cr4} – intersection Cr1 to intersection Cr4</li>
 *   <li>{@link #Cr2_Cr5} – intersection Cr2 to intersection Cr5</li>
 *   <li>{@link #Cr4_Cr5} – intersection Cr4 to intersection Cr5</li>
 * </ul>
 *
 * <p>The {@link #asString()} method is used to build the external
 * traffic light identifier, exactly in the format expected by
 * the rest of the simulation (e.g. {@code "TrafficLight_E1_Cr1"}).</p>
 */
public enum TrafficLightId {

    E1_Cr1,
    Cr2_Cr1,
    E2_Cr2,
    Cr1_Cr2,
    Cr3_Cr2,
    E3_Cr3,
    Cr2_Cr3,
    Cr1_Cr4,
    Cr2_Cr5,
    Cr4_Cr5;

    /**
     * Returns the traffic light identifier in the external format used
     * in logs and in the {@link model.TrafficLight} instances.
     *
     * <p>Example:
     * <ul>
     *   <li>{@code E1_Cr1.asString()} → {@code "TrafficLight_E1_Cr1"}</li>
     * </ul>
     *
     * @return a string like {@code "TrafficLight_" + enumName}
     */
    public String asString() {
        return "TrafficLight_" + this.name();
    }
}
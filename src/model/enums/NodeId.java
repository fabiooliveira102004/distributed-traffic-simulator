package model.enums;

/**
 * Logical identifier of a node in the traffic network.
 *
 * The network is composed of:
 * <ul>
 *   <li>Entry nodes: {@link #E1}, {@link #E2}, {@link #E3}</li>
 *   <li>Intersection nodes: {@link #Cr1}, {@link #Cr2}, {@link #Cr3}, {@link #Cr4}, {@link #Cr5}</li>
 *   <li>Exit node: {@link #S}</li>
 * </ul>
 *
 * This enum is used throughout the distributed simulation to:
 * <ul>
 *   <li>Identify the origin and destination of {@code VehicleMessage}s</li>
 *   <li>Map each node to a TCP port (see {@code NetworkConfig.portOf(NodeId)})</li>
 *   <li>Define allowed paths E→Cr→...→S for vehicles</li>
 * </ul>
 */
public enum NodeId {

    /**
     * Entry node E1 – vehicles enter the system here (e.g. from an external road).
     */
    E1,

    /**
     * Entry node E2 – second entry point of the network.
     */
    E2,

    /**
     * Entry node E3 – third entry point of the network.
     */
    E3,

    /**
     * Intersection Cr1 – crossroads connecting E1 and other intersections.
     */
    Cr1,

    /**
     * Intersection Cr2 – central crossroads connecting E2 and other intersections.
     */
    Cr2,

    /**
     * Intersection Cr3 – crossroads connected to E3 and Cr2.
     */
    Cr3,

    /**
     * Intersection Cr4 – crossroads with pedestrian crossing (pedestrian traffic light).
     */
    Cr4,

    /**
     * Intersection Cr5 – final crossroads before the exit node S.
     */
    Cr5,

    /**
     * Exit node S – vehicles leave the system here.
     */
    S;

    /**
     * @return {@code true} if this node is an entry node (E1, E2, E3).
     */
    public boolean isEntryNode() {
        return this == E1 || this == E2 || this == E3;
    }

    /**
     * @return {@code true} if this node is an intersection node (Cr1..Cr5).
     */
    public boolean isIntersectionNode() {
        return this == Cr1 || this == Cr2 || this == Cr3 || this == Cr4 || this == Cr5;
    }

    /**
     * @return {@code true} if this node is the system exit node (S).
     */
    public boolean isExitNode() {
        return this == S;
    }
}
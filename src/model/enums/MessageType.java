package model.enums;

/**
 * Type of messages exchanged between distributed processes
 * (generator, intersections, exit node, dashboard, etc.).
 *
 * <ul>
 *   <li>{@link #VEHICLE_MOVED} – regular message carrying a vehicle movement
 *       along its path (from one node to the next).</li>
 *   <li>{@link #STOP} – control message used to gracefully stop
 *       processes in the distributed simulation.</li>
 * </ul>
 */
public enum MessageType {

    /**
     * Regular message that represents a vehicle moving
     * from one node to the next in the network.
     *
     * Used for the normal simulation flow.
     */
    VEHICLE_MOVED,

    /**
     * Control message used to signal that a process
     * (or the whole simulation) should stop.
     *
     * When a process receives this, it typically:
     *  - sets its "running" flag to false
     *  - stops traffic light workers
     *  - closes sockets and terminates gracefully.
     */
    STOP
}
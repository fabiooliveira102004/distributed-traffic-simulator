package messaging;

import com.google.gson.Gson;
import model.enums.MessageType;
import model.enums.NodeId;
import model.enums.VehicleType;
import model.Vehicle;

import java.util.List;
import java.util.Objects;

/**
 * Message exchanged between distributed intersection processes.
 *
 * It carries:
 *  - the message type (VEHICLE_MOVED, STOP, ...)
 *  - the vehicle id and type
 *  - the full path from entry to exit (pathEToS) as a list of {@link NodeId}
 *  - the index of the current “hop” in that path (hopIndex)
 *
 * Semantics:
 *   fromNode = path[hopIndex]
 *   toNode   = path[hopIndex + 1]
 *
 * For STOP messages, {@code path} is {@code null} and {@code hopIndex} is -1.
 *
 * The message is serialized to JSON via Gson in order to be sent over sockets.
 */
public class VehicleMessage {

    private static final Gson GSON = new Gson();

    /** Type of the message (VEHICLE_MOVED, STOP, ...). */
    private MessageType type;

    /** Identifier of the vehicle this message refers to. */
    private int vehicleId;

    /** Type of the vehicle (MOTORBIKE, CAR, TRUCK). */
    private VehicleType vehicleType;

    /**
     * Full path of the vehicle from entry to exit, for example:
     * [E1, Cr1, Cr2, Cr3, S]
     *
     * May be {@code null} for STOP messages.
     */
    private List<NodeId> path;

    /**
     * Index of the current hop in {@link #path}:
     *
     *   fromNode = path[hopIndex]
     *   toNode   = path[hopIndex + 1]
     *
     * For STOP messages this is -1.
     */
    private int hopIndex;

    /**
     * Wall-clock time (in seconds since epoch) when the vehicle entered the system.
     * Used to compute dwell time at the exit node.
     */
    private double arrivalSystemTime;

    /**
     * No-arg constructor required by Gson.
     * <p>
     * Do not use directly; prefer the static factory methods.
     */
    @SuppressWarnings("unused")
    private VehicleMessage() {
        // for Gson
    }

    private VehicleMessage(MessageType messageType, int vehicleId, VehicleType vehicleType, List<NodeId> path, int hopIndex, double arrivalSystemTime) {
        this.type = Objects.requireNonNull(messageType, "type must not be null");
        this.vehicleId = vehicleId;
        this.vehicleType = vehicleType;
        this.path = path;
        this.hopIndex = hopIndex;
        this.arrivalSystemTime = arrivalSystemTime;
    }

    /**
     * Builds the first movement message for a vehicle, using its own pathEToS.
     *
     * By convention:
     *   fromNode = path[0] (entry, e.g. E1)
     *   toNode   = path[1] (first intersection after entry, e.g. Cr1)
     */
    public static VehicleMessage firstHop(Vehicle vehicle, double arrivalSystemTime) {
        Objects.requireNonNull(vehicle, "vehicle must not be null");

        List<NodeId> path = vehicle.getPathEToS();
        if (path == null || path.size() < 2) {
            throw new IllegalStateException("Vehicle path must have at least 2 nodes");
        }

        return new VehicleMessage(
                MessageType.VEHICLE_MOVED,
                vehicle.getId(),
                vehicle.getType(),
                List.copyOf(path),
                0,
                arrivalSystemTime
        );
    }

    /**
     * Convenience overload for movement messages with no arrivalSystemTime.
     */
    public static VehicleMessage forMovement(int vehicleId, VehicleType vehicleType, List<NodeId> path, int hopIndex) {
        return forMovement(vehicleId, vehicleType, path, hopIndex, 0.0);
    }

    /**
     * Builds a generic movement message from:
     *  - vehicle id and type
     *  - full path from entry to exit
     *  - current hop index within that path
     */
    public static VehicleMessage forMovement(int vehicleId, VehicleType vehicleType, List<NodeId> path, int hopIndex, double arrivalSystemTime) {
        Objects.requireNonNull(vehicleType, "vehicleType must not be null");
        Objects.requireNonNull(path, "path must not be null");

        if (path.size() < 2) {
            throw new IllegalArgumentException("path must have at least 2 nodes");
        }
        if (hopIndex < 0 || hopIndex >= path.size() - 1) {
            throw new IllegalArgumentException("hopIndex must be between 0 and path.size()-2");
        }

        return new VehicleMessage(
                MessageType.VEHICLE_MOVED,
                vehicleId,
                vehicleType,
                List.copyOf(path),
                hopIndex,
                arrivalSystemTime
        );
    }

    /**
     * Builds a STOP control message (no path, hopIndex = -1).
     */
    public static VehicleMessage forStop() {
        return new VehicleMessage(
                MessageType.STOP,
                -1,
                null,
                null,
                -1,
                -1.0
        );
    }

    /**
     * Creates the message for the next hop in the same path.
     * <p>
     * Example: if {@code hopIndex = 0}, the returned message has {@code hopIndex = 1}.
     */
    public VehicleMessage nextHop() {
        if (!hasNextHop()) {
            throw new IllegalStateException("No next hop available for this message");
        }

        return new VehicleMessage(
                this.type,
                this.vehicleId,
                this.vehicleType,
                this.path == null ? null : List.copyOf(this.path),
                this.hopIndex + 1,
                this.arrivalSystemTime
        );
    }

    /**
     * @return {@code true} if there is another node after the current one in the path.
     */
    public boolean hasNextHop() {
        return path != null && hopIndex >= 0 && hopIndex < path.size() - 1;
    }

    public MessageType getType() {
        return type;
    }

    public int getVehicleId() {
        return vehicleId;
    }

    public double getArrivalSystemTime() {
        return arrivalSystemTime;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public List<NodeId> getPath() {
        return path;
    }

    public int getHopIndex() {
        return hopIndex;
    }

    /**
     * Node where the vehicle is coming from in this hop.
     * <p>
     * For STOP or messages without a valid path, returns {@code null}.
     */
    public NodeId getFromNode() {
        if (path == null || hopIndex < 0 || hopIndex >= path.size()) {
            return null;
        }
        return path.get(hopIndex);
    }

    /**
     * Next node where the vehicle is going to in this hop.
     * <p>
     * For STOP or if already at the last node of the path, returns {@code null}.
     */
    public NodeId getToNode() {
        if (path == null || hopIndex < 0 || hopIndex >= path.size() - 1) {
            return null;
        }
        return path.get(hopIndex + 1);
    }

    /**
     * Serializes this message to a single-line JSON string.
     */
    public String toJson() {
        return GSON.toJson(this);
    }

    /**
     * Parses a JSON string produced by {@link #toJson()}.
     */
    public static VehicleMessage fromJson(String json) {
        return GSON.fromJson(json, VehicleMessage.class);
    }

    @Override
    public String toString() {
        return toJson();
    }
}
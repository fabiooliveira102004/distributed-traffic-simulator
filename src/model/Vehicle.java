package model;

import model.enums.NodeId;
import model.enums.VehicleType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a single vehicle travelling through the traffic network.
 */
public class Vehicle {

    /** Unique identifier of the vehicle in the simulation. */
    private final int id;

    /** Type of this vehicle (MOTORBIKE, CAR, TRUCK). */
    private final VehicleType vehicleType;

    /** Id of the entry node (E1, E2, E3) where the vehicle entered the system. */
    private final NodeId entryNodeId;

    /** Simulation time at which the vehicle was created / entered the system. */
    private final double arrivalTime;

    /**
     * Simulation time at which the vehicle left the system (exit S).
     * While the vehicle is still inside the network, this is {@code Double.NaN}.
     */
    private double departureTime;

    /**
     * Path followed by the vehicle from its entry node to the exit node S,
     * expressed as a sequence of node ids (e.g. [E1, Cr1, Cr2, Cr5, S]).
     */
    private final List<NodeId> pathEntryToExit;

    /**
     * Creates a new {@code Vehicle} whose path starts at the entry node
     * and is initially just [entryNodeId]. Additional nodes are added later
     * via {@link #addNodeToPath(NodeId)}.
     */
    public Vehicle(int id, VehicleType type, NodeId entryId, double arrivalTime) {
        if (type == null) {
            throw new NullPointerException("vehicleType must not be null");
        }
        if (entryId == null) {
            throw new IllegalArgumentException("entryNodeId must not be null");
        }

        this.id = id;
        this.vehicleType = type;
        this.entryNodeId = entryId;
        this.arrivalTime = arrivalTime;
        this.departureTime = Double.NaN;

        // initialize the path starting at the entry node
        this.pathEntryToExit = new ArrayList<>();
        this.pathEntryToExit.add(entryId);
    }

    public int getId() {
        return id;
    }

    public VehicleType getType() {
        return vehicleType;
    }

    public NodeId getEntryId() {
        return entryNodeId;
    }

    public double getArrivalTime() {
        return arrivalTime;
    }

    public void setDepartureTime(double departureTime) {
        this.departureTime = departureTime;
    }

    public double getDepartureTime() {
        return departureTime;
    }

    /**
     * @return {@code true} if the vehicle has already left the system (S).
     */
    public boolean hasLeftSystem() {
        return !Double.isNaN(departureTime);
    }

    /**
     * Appends a new node to the vehicle's path from entry to exit.
     *
     * @param nodeId node to be appended (must not be {@code null})
     */
    public void addNodeToPath(NodeId nodeId) {
        if (nodeId == null) {
            throw new IllegalArgumentException("nodeId must not be null");
        }
        pathEntryToExit.add(nodeId);
    }

    /**
     * Returns an unmodifiable view of the path from entry node to exit node.
     */
    public List<NodeId> getPathEToS() {
        return Collections.unmodifiableList(pathEntryToExit);
    }

    /**
     * Returns the total time the vehicle spent in the system.
     *
     * @return departureTime - arrivalTime
     * @throws IllegalStateException if the vehicle has not left the system yet
     */
    public double getTotalTravelTime() {
        if (!hasLeftSystem()) {
            throw new IllegalStateException("Vehicle has not left the system yet");
        }
        return departureTime - arrivalTime;
    }

    @Override
    public String toString() {
        return "Vehicle{" +
                "id=" + id +
                ", type=" + vehicleType +
                ", entryId=" + entryNodeId +
                ", arrivalTime=" + arrivalTime +
                ", departureTime=" + departureTime +
                ", pathEToS=" + pathEntryToExit +
                '}';
    }
}
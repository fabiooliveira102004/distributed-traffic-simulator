package model;

import messaging.VehicleMessage;
import model.enums.TrafficLightState;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.Queue;

/**
 * Represents a single traffic light at an intersection.
 * <p>
 * A {@code TrafficLight} controls a queue of {@link Vehicle} instances and
 * alternates between {@link TrafficLightState#GREEN} and
 * {@link TrafficLightState#RED}. The durations of the GREEN and RED phases
 * are given in simulation time units.
 * <p>
 * This class does <b>not</b> implement threading or timing directly; it only
 * models the state and queue. In the full system, a separate thread or process
 * will control when to call the {@link #switchToGreen()} and
 * {@link #switchToRed()} methods.
 */
public class TrafficLight {

    /**
     * Logical identifier of this traffic light.
     * <p>
     * Example: "Cr1_E1_IN" (entry from E1 into intersection Cr1).
     */
    private final String id;

    /**
     * Current state of the traffic light (GREEN or RED).
     */
    private TrafficLightState state;

    /**
     * Duration of the GREEN phase in simulation time units.
     */
    private final double greenDuration;

    /**
     * Duration of the RED phase in simulation time units.
     */
    private final double redDuration;

    /**
     * Queue of vehicles waiting at this traffic light.
     */
    private final Queue<VehicleMessage> queue;

    /**
     * Statistics associated with this traffic light (queue length, vehicles passed, etc.).
     */
    private final Statistics statistics;

    private double totalWaitTime = 0.0;

    private int waitSamples = 0;


    /**
     * Creates a new {@code TrafficLight}.
     *
     * @param id            unique identifier of the traffic light (must not be null or blank)
     * @param initialState  initial state (GREEN or RED, must not be null)
     * @param greenDuration duration of the GREEN phase (&gt; 0)
     * @param redDuration   duration of the RED phase (&gt; 0)
     * @throws IllegalArgumentException if {@code id} is null/blank or a duration is not positive
     * @throws NullPointerException     if {@code initialState} is null
     */
    public TrafficLight(String id, TrafficLightState initialState, double greenDuration, double redDuration) {

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id must not be null or blank");
        }

        if (greenDuration <= 0.0) {
            throw new IllegalArgumentException("greenDuration must be > 0");
        }

        if (redDuration <= 0.0) {
            throw new IllegalArgumentException("redDuration must be > 0");
        }

        this.id = id;
        this.state = Objects.requireNonNull(initialState, "initialState must not be null");
        this.greenDuration = greenDuration;
        this.redDuration = redDuration;
        this.queue = new ArrayDeque<>();
        this.statistics = new Statistics();
    }

    /**
     * Returns the identifier of this traffic light.
     *
     * @return traffic light id
     */
    public String getId() {
        return id;
    }

    /**
     * Returns the current state of this traffic light.
     *
     * @return current state (GREEN or RED)
     */
    public TrafficLightState getState() {
        return state;
    }

    /**
     * Returns {@code true} if the light is currently GREEN.
     *
     * @return {@code true} if GREEN, {@code false} otherwise
     */
    public boolean isGreen() {
        return state == TrafficLightState.GREEN;
    }

    /**
     * Returns {@code true} if the light is currently RED.
     *
     * @return {@code true} if RED, {@code false} otherwise
     */
    public boolean isRed() {
        return state == TrafficLightState.RED;
    }

    /**
     * Switches the traffic light state to GREEN.
     * <p>
     * This method does not handle time directly; it is expected to be called
     * by the simulation logic when a GREEN phase should start.
     */
    public void switchToGreen() {
        this.state = TrafficLightState.GREEN;
    }

    /**
     * Switches the traffic light state to RED.
     * <p>
     * This method does not handle time directly; it is expected to be called
     * by the simulation logic when a RED phase should start.
     */
    public void switchToRed() {
        this.state = TrafficLightState.RED;
    }

    /**
     * Returns the configured duration of the GREEN phase.
     *
     * @return GREEN phase duration (simulation time units)
     */
    public double getGreenDuration() {
        return greenDuration;
    }

    /**
     * Returns the configured duration of the RED phase.
     *
     * @return RED phase duration (simulation time units)
     */
    public double getRedDuration() {
        return redDuration;
    }

    public Queue<VehicleMessage> getQueue() {
        return queue;
    }

    /**
     * Returns the statistics associated with this traffic light.
     *
     * @return {@link Statistics} instance
     */
    public Statistics getStatistics() {
        return statistics;
    }

    /**
     * Adds a message (vehicle) to the end of the queue and updates the queue length statistics.
     *
     * @param message message to enqueue (must not be null)
     * @throws NullPointerException if {@code message} is null
     */
    public void enqueue(VehicleMessage message) {
        Objects.requireNonNull(message, "message must not be null");
        queue.add(message);
        statistics.updateQueueLength(queue.size());
    }

    /**
     * Returns the next message in the queue without removing it.
     *
     * @return next message, or {@code null} if the queue is empty
     */
    public synchronized VehicleMessage peekNextMessage() {
        return queue.peek();
    }

    public synchronized VehicleMessage releaseNextMessage() {
        if (!isGreen()) {
            return null;
        }

        VehicleMessage msg = queue.poll();

        if (msg != null) {
            statistics.incrementVehiclesPassed(msg.getVehicleType());
            statistics.updateQueueLength(queue.size());
        }

        return msg;
    }

    /**
     * Returns the current size of the queue.
     *
     * @return number of vehicles waiting at this traffic light
     */
    public synchronized int getQueueSize() {
        return queue.size();
    }

    @Override
    public String toString() {
        return "TrafficLight{" +
                "id='" + id + '\'' +
                ", state=" + state +
                ", greenDuration=" + greenDuration +
                ", redDuration=" + redDuration +
                ", queueSize=" + queue.size() +
                ", statistics=" + statistics +
                '}';
    }
}
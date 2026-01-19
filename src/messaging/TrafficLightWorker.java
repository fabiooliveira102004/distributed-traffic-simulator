package messaging;

import model.enums.NodeId;
import model.TrafficLight;
import model.Vehicle;
import simulation.DistributedLogger;
import simulation.NetworkConfig;
import simulation.SimulationConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Thread responsible for a specific traffic light in an intersection.
 *
 * - Uses IntersectionTrafficCoordinator to decide when this light is GREEN (round-robin).
 * - During the GREEN phase:
 *      - switches the traffic light to GREEN
 *      - releases messages (vehicles) from the TrafficLight queue
 *      - for each message:
 *          - logs the PASS (vehicle entering the intersection)
 *          - waits T_SEM (time to cross the intersection)
 *          - if there is still a next hop:
 *              - advances the message (nextHop)
 *              - waits travelTimeFor(type) (road travel time to next node)
 *              - logs the MOVE
 *              - sends the message via socket
 *      - switches back to RED and returns the turn to the coordinator.
 */
public class TrafficLightWorker implements Runnable {

    private final TrafficLight trafficLight;
    private final NodeId fromNodeId;              // source node for this worker (e.g. E1 or Cr2)
    private final NodeId toNodeId;                // node of this process (e.g. Cr1)
    private final VehicleMessageADT debugSender; // optional, can be used for extra logging
    private final IntersectionTrafficCoordinator coordinator;

    private volatile boolean running = true;

    public TrafficLightWorker(TrafficLight trafficLight, NodeId fromNodeId, NodeId toNodeId, VehicleMessageADT sender, IntersectionTrafficCoordinator coordinator) {

        this.trafficLight = trafficLight;
        this.fromNodeId = fromNodeId;
        this.toNodeId = toNodeId;
        this.debugSender = sender;
        this.coordinator = coordinator;
    }

    /**
     * Enqueues a VehicleMessage in the traffic light queue.
     */
    public void enqueue(VehicleMessage msg) {
        trafficLight.enqueue(msg);
        int newSize = trafficLight.getQueueSize();

        NodeId from = msg.getFromNode() != null ? msg.getFromNode() : fromNodeId;
        Vehicle v = new Vehicle(
                msg.getVehicleId(),
                msg.getVehicleType(),
                from,
                0.0
        );

        DistributedLogger.logVehicleQueuedAtLight(v, trafficLight.getId(), newSize);
    }

    /** Asks this worker thread to stop on the next cycle. */
    public void stopWorker() {
        running = false;
    }

    @Override
    public void run() {
        System.out.printf("[TL %s] thread started (%s -> %s)%n",
                trafficLight.getId(), fromNodeId, toNodeId);

        initializeRedState();

        try {
            while (running) {
                waitForTurnInCoordinator();
                if (!running) {
                    break;
                }

                executeGreenPhase();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        System.out.printf("[TL %s] thread finished.%n", trafficLight.getId());
    }

    public TrafficLight getTrafficLight() {
        return trafficLight;
    }

    /** Sets the traffic light initially to RED. */
    private void initializeRedState() {
        trafficLight.switchToRed();
        System.out.printf("[TL %s] initial state RED%n", trafficLight.getId());
    }

    /** Blocks until the coordinator signals that it is this worker's turn. */
    private void waitForTurnInCoordinator() throws InterruptedException {
        coordinator.waitForTurn(this);
    }

    /**
     * Executes a full GREEN phase:
     *  - switches to GREEN
     *  - processes vehicles while GREEN duration has not elapsed
     *  - switches to RED and applies RED delay (if applicable)
     *  - notifies the coordinator that this phase is finished
     */
    private void executeGreenPhase() throws InterruptedException {
        trafficLight.switchToGreen();
        logIntersectionSnapshot();

        int initialQueueSize = trafficLight.getQueueSize();
        double greenSeconds = SimulationConfig.greenDurationFor(initialQueueSize);
        long greenMillis = (long) (greenSeconds * 1000);

        logGreenPhaseStart(initialQueueSize, greenSeconds);

        long endGreenMillis = calculateGreenEndMillis(greenMillis);

        processVehiclesDuringGreen(endGreenMillis);

        trafficLight.switchToRed();
        applyRedDelayIfSingleTrafficLight();

        coordinator.finishGreenPhase();
    }

    /** Logs a snapshot of all traffic lights in this intersection. */
    private void logIntersectionSnapshot() {
        List<TrafficLightWorker> allWorkers = coordinator.getWorkers();
        List<TrafficLight> lights = new ArrayList<>();

        for (TrafficLightWorker w : allWorkers) {
            lights.add(w.getTrafficLight());
        }

        DistributedLogger.logTrafficLightSnapshot(lights);
    }

    /** Logs the configuration of the GREEN phase (fixed vs adaptive). */
    private void logGreenPhaseStart(int initialQueueSize, double greenSeconds) {
        String modeLabel = SimulationConfig.isAdaptiveTiming()
                ? "adaptive"
                : "fixed";

        System.out.printf(
                "[TL %s] GREEN %s: initialQueue=%d -> green=%.1fs%n",
                trafficLight.getId(), modeLabel, initialQueueSize, greenSeconds
        );
    }

    /** Calculates the timestamp (in millis) when the GREEN phase ends. */
    private long calculateGreenEndMillis(long greenMillis) {
        return System.currentTimeMillis() + greenMillis;
    }

    /**
     * Processes vehicles while the traffic light is GREEN and the time has not expired.
     */
    private void processVehiclesDuringGreen(long endGreenMillis) throws InterruptedException {
        while (running && System.currentTimeMillis() < endGreenMillis) {
            VehicleMessage msg = trafficLight.releaseNextMessage();

            if (msg != null) {
                processVehicleThroughTrafficLight(msg);
            } else {
                Thread.sleep(5);
            }
        }
    }

    /**
     * Processes a vehicle passing the traffic light:
     *  - logs the exit from the traffic light (ENTER_INTERSECTION)
     *  - waits T_SEM to simulate crossing the intersection
     *  - if there is a next hop, forwards the message to the next node
     */
    private void processVehicleThroughTrafficLight(VehicleMessage msg) throws InterruptedException {
        NodeId from = msg.getFromNode();
        NodeId to = msg.getToNode();

        Vehicle v = buildVehicleForLogging(msg, from);

        logVehiclePassingLight(v, from, to);

        waitToCrossIntersection();

        if (msg.hasNextHop()) {
            forwardMessageToNextNode(msg, v);
        }
    }

    /** Builds a Vehicle object only for logging purposes. */
    private Vehicle buildVehicleForLogging(VehicleMessage msg, NodeId from) {
        NodeId originForLogging = (from != null ? from : fromNodeId);

        return new Vehicle(
                msg.getVehicleId(),
                msg.getVehicleType(),
                originForLogging,
                0.0
        );
    }

    /** Logs the moment when the vehicle enters the intersection. */
    private void logVehiclePassingLight(Vehicle v, NodeId from, NodeId to) {
        String fromLabel = (from != null ? from.name() : "UNKNOWN");
        String toLabel = (to != null ? to.name() : "UNKNOWN");

        DistributedLogger.logVehicleLeaveLight(
                v,
                fromLabel,
                toLabel,
                trafficLight
        );
    }

    /** Waits the time needed to cross the intersection (T_SEM). */
    private void waitToCrossIntersection() throws InterruptedException {
        Thread.sleep((long) (SimulationConfig.T_SEM * 1000));
    }

    /**
     * Forwards the message to the next node:
     *  - obtains nextHop()
     *  - waits travelTimeFor(type)
     *  - logs the movement between nodes
     *  - sends the message via TCP to the process of the destination node
     */
    private void forwardMessageToNextNode(VehicleMessage msg, Vehicle v) throws InterruptedException {
        VehicleMessage next = msg.nextHop();
        NodeId nextFrom = next.getFromNode();
        NodeId nextTo = next.getToNode();

        int port = NetworkConfig.portOf(nextTo);
        if (port == -1) {
            System.out.printf("[TL %s] No port mapped for %s%n",
                    trafficLight.getId(), nextTo);
            return;
        }

        VehicleMessageADT sender =
                new TcpVehicleMessageSender("localhost", port);

        waitTravelTimeOnRoad(msg);

        DistributedLogger.logVehicleMove(
                v,
                nextFrom,
                nextTo
        );
        sender.send(next);
    }

    /** Waits the road travel time between nodes, depending on the vehicle type. */
    private void waitTravelTimeOnRoad(VehicleMessage msg) throws InterruptedException {
        double travelTime = SimulationConfig.travelTimeFor(msg.getVehicleType());
        Thread.sleep((long) (travelTime * 1000));
    }

    /**
     * If there is only one traffic light in this intersection (e.g. Cr4),
     * applies a full RED duration before giving up the turn.
     */
    private void applyRedDelayIfSingleTrafficLight() throws InterruptedException {
        if (coordinator.getWorkersCount() == 1) {
            long redMillis = (long) (SimulationConfig.RED_DURATION * 1000);
            Thread.sleep(redMillis);
        }
    }
}
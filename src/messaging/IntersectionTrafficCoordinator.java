package messaging;

import java.util.List;

/**
 * Coordinates the traffic lights of a single intersection.
 *
 * Ensures that, at any moment, only ONE {@link TrafficLightWorker} is allowed
 * to stay GREEN, using a round-robin policy:
 *
 *   workers[0] -> GREEN
 *   workers[1] -> GREEN
 *   workers[2] -> GREEN
 *   workers[0] -> ...
 */
public class IntersectionTrafficCoordinator {

    /**
     * All traffic light workers registered at this intersection.
     */
    private final List<TrafficLightWorker> registeredWorkers;

    /**
     * Index of the worker that currently owns the GREEN phase.
     */
    private int currentWorkerIndex = 0;

    /**
     * Creates a coordinator for the given list of workers.
     *
     * @param registeredWorkers list of {@link TrafficLightWorker} belonging to this intersection
     */
    public IntersectionTrafficCoordinator(List<TrafficLightWorker> registeredWorkers) {
        this.registeredWorkers = registeredWorkers;
    }

    /**
     * Blocks the calling worker until it becomes its turn to have GREEN.
     *
     * <p>The caller is typically a {@link TrafficLightWorker} that, before
     * entering its GREEN phase, asks the coordinator for permission. Only the
     * worker currently indexed by {@code currentWorkerIndex} is allowed to proceed.</p>
     *
     * @param worker the worker that is requesting permission to run its GREEN phase
     * @throws InterruptedException if the waiting thread is interrupted
     */
    public synchronized void waitForTurn(TrafficLightWorker worker) throws InterruptedException {
        while (registeredWorkers.get(currentWorkerIndex) != worker) {
            wait();
        }
    }

    /**
     * Called by a worker when it finishes its GREEN phase.
     *
     * <p>Advances the round-robin index to the next worker and wakes up all
     * waiting threads so that the next one can acquire the GREEN phase.</p>
     */
    public synchronized void finishGreenPhase() {
        currentWorkerIndex = (currentWorkerIndex + 1) % registeredWorkers.size();
        notifyAll();
    }

    /**
     * @return number of traffic light workers registered for this intersection
     */
    public synchronized int getWorkersCount() {
        return registeredWorkers.size();
    }

    /**
     * @return the list of all registered workers for this intersection
     */
    public synchronized List<TrafficLightWorker> getWorkers() {
        return registeredWorkers;
    }
}
package stats;

/**
 * Aggregated statistics for a single node (intersection or exit) at a given snapshot.
 *
 * <ul>
 *   <li>{@code queueNow}  – total number of vehicles currently queued
 *       across all traffic lights of this node.</li>
 *   <li>{@code passed}    – total number of vehicles that have passed
 *       through all traffic lights of this node (in this run).</li>
 * </ul>
 *
 * This class is intentionally simple and mutable because it is used as a
 * small aggregation helper inside the dashboard logic.
 */
public class NodeGlobalStats {

    /** Sum of current queue sizes for all traffic lights of the node. */
    public int queueNow;

    /** Total number of vehicles that have passed at this node. */
    public int passed;

    public int getPassed() {
        return passed;
    }

    public void setPassed(int passed) {
        this.passed = passed;
    }

    public int getQueueNow() {
        return queueNow;
    }

    public void setQueueNow(int queueNow) {
        this.queueNow = queueNow;
    }

    public NodeGlobalStats() {
        this.queueNow = 0;
        this.passed = 0;
    }

    /**
     * Adds a queue size contribution from a single traffic light.
     */
    public void addQueueSize(int queueSize) {
        this.queueNow += queueSize;
    }

    /**
     * Adds a "vehicles passed" contribution from a single traffic light.
     */
    public void addPassedCount(int passedCount) {
        this.passed += passedCount;
    }
}
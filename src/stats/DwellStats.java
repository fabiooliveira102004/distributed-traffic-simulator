package stats;

/**
 * Holds basic statistics for dwell time (time a vehicle spends in the system).
 *
 * Tracks:
 * - minimum dwell time
 * - maximum dwell time
 * - sum of all samples
 * - number of samples
 *
 * The main metric is the average dwell time: sum / count.
 */
public class DwellStats {

    /** Smallest dwell time observed (in seconds). */
    public double min = Double.POSITIVE_INFINITY;

    /** Largest dwell time observed (in seconds). */
    public double max = 0.0;

    /** Sum of all dwell time samples (in seconds). */
    public double sum = 0.0;

    /** Number of dwell time samples recorded. */
    public int count = 0;

    /**
     * Records a new dwell time sample (in seconds).
     * This updates min, max, sum and count.
     *
     * @param value dwell time in seconds
     */
    public void addSample(double value) {
        if (value < min) {
            min = value;
        }
        if (value > max) {
            max = value;
        }
        sum += value;
        count++;
    }

    /**
     * More descriptive alias for {@link #addSample(double)}.
     * Kept for readability at call sites like SMain.
     *
     * @param dwellTimeSeconds dwell time in seconds
     */
    public void recordDwellTimeSample(double dwellTimeSeconds) {
        addSample(dwellTimeSeconds);
    }

    /**
     * Returns the average dwell time in seconds.
     * If no samples were recorded, returns 0.0.
     */
    public double getAvg() {
        return count == 0 ? 0.0 : sum / count;
    }

    /**
     * More descriptive alias for {@link #getAvg()}.
     *
     * @return average dwell time in seconds
     */
    public double getAverageDwellTimeSeconds() {
        return getAvg();
    }
}
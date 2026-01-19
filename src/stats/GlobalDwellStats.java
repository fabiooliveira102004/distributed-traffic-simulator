package stats;

/**
 * Aggregated dwell-time statistics for a given category
 * (for example, per vehicle type across the whole system).
 *
 * Stores:
 *  - minimum dwell time (seconds)
 *  - average dwell time (seconds)
 *  - maximum dwell time (seconds)
 *  - number of samples used to compute these metrics
 */
public class GlobalDwellStats {

    /** Minimum dwell time observed (in seconds). */
    public double min;

    /** Average dwell time observed (in seconds). */
    public double avg;

    /** Maximum dwell time observed (in seconds). */
    public double max;

    /** Number of dwell-time samples aggregated. */
    public int count;

    public GlobalDwellStats(double min, double avg, double max, int count) {
        this.min = min;
        this.avg = avg;
        this.max = max;
        this.count = count;
    }

    public double getMinDwellTimeSeconds() {
        return min;
    }

    public double getAverageDwellTimeSeconds() {
        return avg;
    }

    public double getMaxDwellTimeSeconds() {
        return max;
    }

    public int getSampleCount() {
        return count;
    }
}
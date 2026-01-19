package model;

import model.enums.VehicleType;

/**
 * Aggregated statistics for a traffic light queue.
 * <p>
 * A {@code Statistics} instance is typically associated with a single
 * traffic light and keeps track of:
 * <ul>
 *   <li>the maximum queue length observed;</li>
 *   <li>the average queue length over time (approximation based on samples);</li>
 *   <li>the total number of vehicles that have passed this traffic light;</li>
 *   <li>how many vehicles passed by type (motorbike / car / truck).</li>
 * </ul>
 */
public class Statistics {

    /**
     * Maximum queue length observed so far.
     */
    private int maxQueueLength;

    /**
     * Running average of the queue length.
     */
    private double averageQueueLength;

    /**
     * Total number of vehicles that have passed this traffic light.
     */
    private int totalVehiclesPassed;

    /**
     * Number of queue length samples used to compute the running average.
     */
    private long queueSamplesCount;

    /**
     * Number of motorbikes that have passed this traffic light.
     */
    private int motorbikesPassedCount;

    /**
     * Number of cars that have passed this traffic light.
     */
    private int carsPassedCount;

    /**
     * Number of trucks that have passed this traffic light.
     */
    private int trucksPassedCount;

    /**
     * Creates a new {@code Statistics} instance with all counters set to zero.
     */
    public Statistics() {
        this.maxQueueLength = 0;
        this.averageQueueLength = 0.0;
        this.totalVehiclesPassed = 0;
        this.queueSamplesCount = 0L;
        this.motorbikesPassedCount = 0;
        this.carsPassedCount = 0;
        this.trucksPassedCount = 0;
    }

    /**
     * Updates the statistics with a new observation of the current queue length.
     * <p>
     * This method:
     * <ul>
     *   <li>updates the maximum queue length if needed;</li>
     *   <li>updates the running average of the queue length.</li>
     * </ul>
     *
     * @param currentQueueLength current size of the queue (must be &gt;= 0)
     * @throws IllegalArgumentException if {@code currentQueueLength} is negative
     */
    public void updateQueueLength(int currentQueueLength) {
        if (currentQueueLength < 0) {
            throw new IllegalArgumentException("currentQueueLength must be >= 0");
        }

        if (currentQueueLength > maxQueueLength) {
            maxQueueLength = currentQueueLength;
        }

        queueSamplesCount++;
        averageQueueLength =
                averageQueueLength +
                        (currentQueueLength - averageQueueLength) / queueSamplesCount;
    }

    /**
     * Increments the number of vehicles that have passed this traffic light,
     * without distinguishing the vehicle type.
     * <p>
     * Typically called whenever a vehicle leaves the queue and is allowed to cross.
     */
    public void incrementVehiclesPassed() {
        totalVehiclesPassed++;
    }

    /**
     * Increments the number of vehicles that have passed this traffic light,
     * and also updates type-specific counters (motorbike / car / truck).
     *
     * @param type the type of vehicle that has just passed (may be {@code null})
     */
    public void incrementVehiclesPassed(VehicleType type) {
        totalVehiclesPassed++;

        if (type == null) {
            return;
        }

        switch (type) {
            case MOTORBIKE -> motorbikesPassedCount++;
            case CAR       -> carsPassedCount++;
            case TRUCK     -> trucksPassedCount++;
        }
    }

    /**
     * Returns the maximum queue length observed so far.
     *
     * @return maximum queue length
     */
    public int getMaxQueueLength() {
        return maxQueueLength;
    }

    /**
     * Returns the running average of the queue length.
     *
     * @return average queue length
     */
    public double getAverageQueueLength() {
        return averageQueueLength;
    }

    /**
     * Returns how many motorbikes have passed this traffic light.
     */
    public int getPassedMotorbike() {
        return motorbikesPassedCount;
    }

    /**
     * Returns how many cars have passed this traffic light.
     */
    public int getPassedCar() {
        return carsPassedCount;
    }

    /**
     * Returns how many trucks have passed this traffic light.
     */
    public int getPassedTruck() {
        return trucksPassedCount;
    }

    /**
     * Returns the total number of vehicles that have passed this traffic light.
     *
     * @return total vehicles passed
     */
    public int getTotalVehiclesPassed() {
        return totalVehiclesPassed;
    }

    /**
     * Returns the number of queue length samples used to compute the average.
     *
     * @return number of samples
     */
    public long getSamplesCount() {
        return queueSamplesCount;
    }

    @Override
    public String toString() {
        return "Statistics{" +
                "maxQueueLength=" + maxQueueLength +
                ", averageQueueLength=" + averageQueueLength +
                ", totalVehiclesPassed=" + totalVehiclesPassed +
                ", queueSamplesCount=" + queueSamplesCount +
                ", motorbikesPassedCount=" + motorbikesPassedCount +
                ", carsPassedCount=" + carsPassedCount +
                ", trucksPassedCount=" + trucksPassedCount +
                '}';
    }
}
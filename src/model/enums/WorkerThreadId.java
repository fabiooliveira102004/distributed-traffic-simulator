package model.enums;

/**
 * Identifiers for worker threads in the distributed traffic simulation.
 *
 * <p>Each value represents a specific worker running in a process:
 * a traffic light worker (vehicle flow) or a pedestrian traffic light
 * worker (pedestrian crossing at Cr4).</p>
 *
 * <p>These identifiers are mainly used to give meaningful names to
 * the Java {@link Thread} instances, which makes logs and debugging
 * much easier (e.g. "TL_E1_Cr1" instead of "Thread-1").</p>
 */
public enum WorkerThreadId {

    /**
     * Traffic light worker for the movement E1 -> Cr1.
     */
    TL_E1_Cr1,

    /**
     * Traffic light worker for the movement Cr2 -> Cr1.
     */
    TL_Cr2_Cr1,

    /**
     * Traffic light worker for the movement E2 -> Cr2.
     */
    TL_E2_Cr2,

    /**
     * Traffic light worker for the movement Cr1 -> Cr2.
     */
    TL_Cr1_Cr2,

    /**
     * Traffic light worker for the movement Cr3 -> Cr2.
     */
    TL_Cr3_Cr2,

    /**
     * Traffic light worker for the movement E3 -> Cr3.
     */
    TL_E3_Cr3,

    /**
     * Traffic light worker for the movement Cr2 -> Cr3.
     */
    TL_Cr2_Cr3,

    /**
     * Traffic light worker for the movement Cr1 -> Cr4.
     */
    TL_Cr1_Cr4,

    /**
     * Pedestrian traffic light worker at intersection Cr4.
     */
    PED_Cr4,

    /**
     * Traffic light worker for the movement Cr2 -> Cr5.
     */
    TL_Cr2_Cr5,

    /**
     * Traffic light worker for the movement Cr4 -> Cr5.
     */
    TL_Cr4_Cr5;

    /**
     * Returns a human-readable thread name to be used when creating
     * the corresponding worker thread.
     *
     * <p>Example:</p>
     * <pre>
     *   Thread t = new Thread(worker, WorkerThreadId.TL_E1_Cr1.threadName());
     * </pre>
     *
     * @return the thread name associated with this identifier
     */
    public String threadName() {
        return name();
    }
}
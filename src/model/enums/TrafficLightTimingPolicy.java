package model.enums;

/**
 * Global timing policy for traffic lights in the simulation.
 *
 * <ul>
 *   <li>{@link #FIXED} –
 *       every traffic light uses a constant green duration
 *       (ignores the current queue size);</li>
 *   <li>{@link #ADAPTIVE} –
 *       the green duration is computed dynamically
 *       based on the queue length (longer queues → longer green time).</li>
 * </ul>
 *
 * <p>The active policy is typically read from the system property
 * {@code sd.tlTiming} and interpreted via {@link #fromString(String)}.</p>
 */
public enum TrafficLightTimingPolicy {

    /** Use a fixed green duration for all traffic lights. */
    FIXED,

    /** Use an adaptive green duration based on queue size. */
    ADAPTIVE;

    /**
     * Parses a string value into a {@link TrafficLightTimingPolicy}.
     *
     * <ul>
     *   <li>If {@code raw} is {@code null} or blank, {@link #ADAPTIVE} is used.</li>
     *   <li>If {@code raw} does not match any known value, a warning is printed
     *       and {@link #ADAPTIVE} is used as a fallback.</li>
     * </ul>
     *
     * @param raw raw string value (typically from {@code System.getProperty("sd.tlTiming")})
     * @return the corresponding {@link TrafficLightTimingPolicy}, or {@link #ADAPTIVE} as default
     */
    public static TrafficLightTimingPolicy fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return ADAPTIVE;
        }
        try {
            return TrafficLightTimingPolicy.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            System.out.printf(
                    "[TL_TIMING] Invalid value '%s', falling back to ADAPTIVE%n",
                    raw
            );
            return ADAPTIVE;
        }
    }
}
package model.enums;

/**
 * Traffic load scenario for the simulation.
 *
 * <ul>
 *   <li>{@link #LOW}    – few vehicles, longer gaps between arrivals;</li>
 *   <li>{@link #MEDIUM} – moderate number of vehicles (default scenario);</li>
 *   <li>{@link #HIGH}   – heavy traffic, short gaps between arrivals.</li>
 * </ul>
 *
 * <p>This enum is typically used by {@code TrafficScenarioConfig} to
 * decide how many vehicles to load and how close their arrival times
 * should be.</p>
 */
public enum TrafficLoad {

    /** Light traffic: small number of vehicles and long intervals between them. */
    LOW,

    /** Medium traffic: balanced / “normal” scenario used as default. */
    MEDIUM,

    /** Heavy traffic: many vehicles and short arrival intervals. */
    HIGH;

    /**
     * Parses a string into a {@link TrafficLoad} value.
     *
     * <ul>
     *   <li>If {@code raw} is {@code null} or blank, {@link #MEDIUM} is used.</li>
     *   <li>If {@code raw} does not match any known value, a warning is printed
     *       and {@link #MEDIUM} is used as a fallback.</li>
     * </ul>
     *
     * @param raw raw string value (typically from a system property or config file)
     * @return the corresponding {@link TrafficLoad}, or {@link #MEDIUM} as default
     */
    public static TrafficLoad fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return MEDIUM;
        }
        try {
            return TrafficLoad.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            System.out.printf(
                    "[TrafficLoad] Invalid value '%s', falling back to MEDIUM%n",
                    raw
            );
            return MEDIUM;
        }
    }
}
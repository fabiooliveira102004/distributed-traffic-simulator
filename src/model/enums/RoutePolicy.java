package model.enums;

/**
 * Routing policy used to build the path (E→...→S) for each vehicle.
 *
 * <ul>
 *   <li>{@link #JSON_FIXED} –
 *       use exactly the path defined in the JSON file (no changes).</li>
 *
 *   <li>{@link #TYPE_BASED} –
 *       may adjust the path depending on the vehicle type
 *       (e.g. trucks avoid certain intersections).</li>
 *
 *   <li>{@link #RANDOM_ALTERNATIVE} –
 *       for each entry node, randomly decide between the JSON path
 *       and an alternative route.</li>
 *
 *   <li>{@link #PROBABILISTIC} –
 *       chooses one of three predefined routes with probabilities
 *       34% / 33% / 33% (as defined in the assignment).</li>
 *
 *   <li>{@link #SHORTEST_PATH} –
 *       selects the path with the smallest number of edges
 *       among the valid routes for that entry node.</li>
 *
 *   <li>{@link #FASTEST_PATH} –
 *       currently mapped to the same logic as {@link #SHORTEST_PATH},
 *       but kept separate to clearly match the assignment wording and
 *       allow future differentiation.</li>
 * </ul>
 */
public enum RoutePolicy {

    /** Use exactly the path specified in the JSON file. */
    JSON_FIXED,

    /** Adjust the path depending on the vehicle type. */
    TYPE_BASED,

    /** Randomly choose between the JSON path and an alternative route. */
    RANDOM_ALTERNATIVE,

    /** Choose between three routes with fixed probabilities (34% / 33% / 33%). */
    PROBABILISTIC,

    /** Choose the route with the smallest number of edges. */
    SHORTEST_PATH,

    /** Conceptually “fastest” route (currently same as {@code SHORTEST_PATH}). */
    FASTEST_PATH;

    /**
     * Parses a routing policy from a string (e.g. system property {@code sd.routePolicy}).
     *
     * <p>Examples of valid values:</p>
     * <ul>
     *   <li>{@code "JSON_FIXED"}</li>
     *   <li>{@code "type_based"}</li>
     *   <li>{@code "Random_Alternative"}</li>
     * </ul>
     *
     * <p>The comparison is case-insensitive. If the value is {@code null},
     * blank, or invalid, {@link #JSON_FIXED} is used as a safe default.</p>
     *
     * @param policyText raw text for the policy (may come from system properties)
     * @return the corresponding {@link RoutePolicy}, or {@link #JSON_FIXED} on error
     */
    public static RoutePolicy fromString(String policyText) {
        if (policyText == null || policyText.isBlank()) {
            return JSON_FIXED;
        }

        try {
            return RoutePolicy.valueOf(policyText.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            System.out.printf(
                    "[RoutePolicy] Invalid value '%s', falling back to JSON_FIXED%n",
                    policyText
            );
            return JSON_FIXED;
        }
    }
}
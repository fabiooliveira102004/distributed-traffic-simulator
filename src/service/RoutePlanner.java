package service;

import model.enums.NodeId;
import model.enums.RoutePolicy;
import model.enums.VehicleType;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Applies different route-selection policies for vehicles,
 * starting from a base path (typically loaded from JSON).
 */
public final class RoutePlanner {

    private final RoutePolicy policy;
    private final Random random = new Random();

    private RoutePlanner(RoutePolicy policy) {
        this.policy = policy;
        System.out.printf("[RoutePlanner] Active policy: %s%n", policy);
    }

    /**
     * Factory method that reads the route policy from the
     * system property "sd.routePolicy".
     *
     * Examples:
     *   -Dsd.routePolicy=JSON_FIXED
     *   -Dsd.routePolicy=TYPE_BASED
     *   -Dsd.routePolicy=RANDOM_ALTERNATIVE
     *   -Dsd.routePolicy=PROBABILISTIC
     *   -Dsd.routePolicy=SHORTEST_PATH
     *   -Dsd.routePolicy=FASTEST_PATH
     */
    public static RoutePlanner fromSystemProperty() {
        String raw = System.getProperty("sd.routePolicy");
        RoutePolicy policy = RoutePolicy.fromString(raw);
        return new RoutePlanner(policy);
    }

    /**
     * Returns the final path to be used, given:
     *  - entry node (E1/E2/E3),
     *  - vehicle type,
     *  - base path (already converted to NodeId) loaded from JSON.
     */
    public List<NodeId> buildPath(NodeId entry,
                                  VehicleType type,
                                  List<NodeId> basePath) {

        if (basePath == null || basePath.size() < 2) {
            throw new IllegalArgumentException(
                    "basePath must contain at least 2 nodes (E.. -> S)");
        }

        // Always work on a copy to avoid mutating the caller's list
        List<NodeId> pathCopy = new ArrayList<>(basePath);

        return switch (policy) {
            case JSON_FIXED       -> pathCopy;
            case TYPE_BASED       -> applyTypeBasedRouting(entry, type, pathCopy);
            case RANDOM_ALTERNATIVE -> applyRandomAlternativeRouting(entry, type, pathCopy);
            case PROBABILISTIC    -> applyProbabilisticRouting(entry, type, pathCopy);
            case SHORTEST_PATH    -> applyShortestPathRouting(entry, type, pathCopy);
            case FASTEST_PATH     -> applyShortestPathRouting(entry, type, pathCopy); // same in this model
        };
    }

    /**
     * Shortest-path routing:
     *   - For each entry node, we choose the candidate path
     *     with the smallest number of edges (nodes - 1).
     *   - In the current model all edges have the same base travel time t,
     *     so "shortest path" is also "fastest path" (ignoring queues).
     */
    private List<NodeId> applyShortestPathRouting(NodeId entry,
                                                  VehicleType type,
                                                  List<NodeId> base) {

        if (entry == null) {
            return new ArrayList<>(base);
        }

        List<List<NodeId>> candidates = new ArrayList<>();

        switch (entry) {
            case E1 -> {
                candidates.add(List.of(NodeId.E1, NodeId.Cr1, NodeId.Cr4, NodeId.Cr5, NodeId.S));
                candidates.add(List.of(NodeId.E1, NodeId.Cr1, NodeId.Cr2, NodeId.Cr5, NodeId.S));
                candidates.add(List.of(NodeId.E1, NodeId.Cr1, NodeId.Cr2, NodeId.Cr3, NodeId.S));
            }
            case E2 -> {
                candidates.add(List.of(NodeId.E2, NodeId.Cr2, NodeId.Cr5, NodeId.S));
                candidates.add(List.of(NodeId.E2, NodeId.Cr2, NodeId.Cr3, NodeId.S));
                candidates.add(List.of(NodeId.E2, NodeId.Cr2, NodeId.Cr1, NodeId.Cr4, NodeId.Cr5, NodeId.S));
            }
            case E3 -> {
                candidates.add(List.of(NodeId.E3, NodeId.Cr3, NodeId.S));
                candidates.add(List.of(NodeId.E3, NodeId.Cr3, NodeId.Cr2, NodeId.Cr5, NodeId.S));
                candidates.add(List.of(NodeId.E3, NodeId.Cr3, NodeId.Cr2, NodeId.Cr1, NodeId.Cr4, NodeId.Cr5, NodeId.S));
            }
            default -> {
                return new ArrayList<>(base);
            }
        }

        List<NodeId> best = candidates.get(0);
        int bestCost = best.size() - 1;

        for (List<NodeId> candidate : candidates) {
            int cost = candidate.size() - 1;
            if (cost < bestCost) {
                bestCost = cost;
                best = candidate;
            }
        }

        return best;
    }

    /**
     * Type-based routing:
     *  - Overrides the base path according to the vehicle type and entry node.
     */
    private List<NodeId> applyTypeBasedRouting(NodeId entry,
                                               VehicleType type,
                                               List<NodeId> base) {

        List<NodeId> path = new ArrayList<>(base);

        if (entry == NodeId.E2 && type == VehicleType.TRUCK) {
            path.clear();
            path.add(NodeId.E2);
            path.add(NodeId.Cr2);
            path.add(NodeId.Cr1);
            path.add(NodeId.Cr4);
            path.add(NodeId.Cr5);
            path.add(NodeId.S);
        }

        if (entry == NodeId.E1 && type == VehicleType.MOTORBIKE) {
            path.clear();
            path.add(NodeId.E1);
            path.add(NodeId.Cr1);
            path.add(NodeId.Cr2);
            path.add(NodeId.Cr5);
            path.add(NodeId.S);
        }

        if (entry == NodeId.E1 && type == VehicleType.CAR) {
            path.clear();
            path.add(NodeId.E1);
            path.add(NodeId.Cr1);
            path.add(NodeId.Cr2);
            path.add(NodeId.Cr5);
            path.add(NodeId.S);
        }

        return path;
    }

    /**
     * Random-alternative routing:
     *  - With 50% probability keeps the JSON base path;
     *  - With 50% probability applies a hardcoded alternative route
     *    for each entry node.
     */
    private List<NodeId> applyRandomAlternativeRouting(NodeId entry,
                                                       VehicleType type,
                                                       List<NodeId> base) {

        List<NodeId> path = new ArrayList<>(base);

        switch (entry) {
            case E1 -> {
                boolean useAlternative = random.nextBoolean();
                if (useAlternative) {
                    path.clear();
                    path.add(NodeId.E1);
                    path.add(NodeId.Cr1);
                    path.add(NodeId.Cr2);
                    path.add(NodeId.Cr5);
                    path.add(NodeId.S);
                }
            }
            case E2 -> {
                boolean useAlternative = random.nextBoolean();
                if (useAlternative) {
                    path.clear();
                    path.add(NodeId.E2);
                    path.add(NodeId.Cr2);
                    path.add(NodeId.Cr3);
                    path.add(NodeId.S);
                }
            }
            case E3 -> {
                boolean useAlternative = random.nextBoolean();
                if (useAlternative) {
                    path.clear();
                    path.add(NodeId.E3);
                    path.add(NodeId.Cr3);
                    path.add(NodeId.Cr2);
                    path.add(NodeId.Cr5);
                    path.add(NodeId.S);
                }
            }
            default -> {
                // keep base path as-is
            }
        }

        return path;
    }

    /**
     * Probabilistic routing:
     *  - Implements exactly the 34% / 33% / 33% distributions
     *    specified in the assignment for each entry node.
     */
    private List<NodeId> applyProbabilisticRouting(NodeId entry,
                                                   VehicleType type,
                                                   List<NodeId> base) {

        double p = random.nextDouble();
        List<NodeId> path = new ArrayList<>();

        switch (entry) {
            case E1 -> {
                if (p < 0.34) {
                    path.add(NodeId.E1);
                    path.add(NodeId.Cr1);
                    path.add(NodeId.Cr4);
                    path.add(NodeId.Cr5);
                    path.add(NodeId.S);
                } else if (p < 0.67) {
                    path.add(NodeId.E1);
                    path.add(NodeId.Cr1);
                    path.add(NodeId.Cr2);
                    path.add(NodeId.Cr5);
                    path.add(NodeId.S);
                } else {
                    path.add(NodeId.E1);
                    path.add(NodeId.Cr1);
                    path.add(NodeId.Cr2);
                    path.add(NodeId.Cr3);
                    path.add(NodeId.S);
                }
            }
            case E2 -> {
                if (p < 0.34) {
                    path.add(NodeId.E2);
                    path.add(NodeId.Cr2);
                    path.add(NodeId.Cr5);
                    path.add(NodeId.S);
                } else if (p < 0.67) {
                    path.add(NodeId.E2);
                    path.add(NodeId.Cr2);
                    path.add(NodeId.Cr3);
                    path.add(NodeId.S);
                } else {
                    path.add(NodeId.E2);
                    path.add(NodeId.Cr2);
                    path.add(NodeId.Cr1);
                    path.add(NodeId.Cr4);
                    path.add(NodeId.Cr5);
                    path.add(NodeId.S);
                }
            }
            case E3 -> {
                if (p < 0.34) {
                    path.add(NodeId.E3);
                    path.add(NodeId.Cr3);
                    path.add(NodeId.S);
                } else if (p < 0.67) {
                    path.add(NodeId.E3);
                    path.add(NodeId.Cr3);
                    path.add(NodeId.Cr2);
                    path.add(NodeId.Cr5);
                    path.add(NodeId.S);
                } else {
                    path.add(NodeId.E3);
                    path.add(NodeId.Cr3);
                    path.add(NodeId.Cr2);
                    path.add(NodeId.Cr1);
                    path.add(NodeId.Cr4);
                    path.add(NodeId.Cr5);
                    path.add(NodeId.S);
                }
            }
            default -> {
                path = new ArrayList<>(base);
            }
        }

        return path;
    }
}

//comparar cenários?
//
//A parte de “comparar cenários” não é mais código, é como vais usar isto no relatório.
//Com o que já tens, consegues:
//	•	Correr 3 vezes:
//	•	sd.routePolicy=JSON_FIXED
//	•	sd.routePolicy=TYPE_BASED
//	•	sd.routePolicy=RANDOM_ALTERNATIVE
//	•	Em cada run:
//	•	Guardas o ficheiro Logs/events_YYYYMMDD_HHMMSS.log.
//	•	Lês no SMain as estatísticas:
//	•	MOTORBIKE: min/média/max
//	•	CAR: min/média/max
//	•	TRUCK: min/média/max
//	•	No relatório metes uma tabelinha com esses números por cenário e comentas:
//	•	p.ex. “com TYPE_BASED os camiões demoram menos porque evitam Cr4”, etc.
package simulation;

import model.enums.NodeId;

import java.util.Map;

/**
 * Central configuration for the distributed traffic network.
 * <p>
 * This class defines:
 * <ul>
 *   <li>the host and port used by the dashboard process;</li>
 *   <li>the stop token used to shut down the dashboard cleanly;</li>
 *   <li>the TCP port mapping for each node in the network (Cr1..Cr5, S).</li>
 * </ul>
 * <p>
 * All members are static and the class is not meant to be instantiated.
 */
public final class NetworkConfig {

    /**
     * Hostname (or IP) where the dashboard process is listening.
     */
    public static final String DASHBOARD_HOST = "localhost";

    /**
     * TCP port used by the dashboard process to receive statistics.
     */
    public static final int DASHBOARD_PORT = 6000;

    /**
     * Special token sent to the dashboard to signal that it should stop.
     */
    public static final String DASHBOARD_STOP_TOKEN = "STOP_DASHBOARD";

    /**
     * Mapping between logical node identifiers and their TCP listening ports.
     * <p>
     * Nodes:
     * <ul>
     *   <li>Cr1..Cr5 – intersection processes;</li>
     *   <li>S – exit process.</li>
     * </ul>
     */
    private static final Map<NodeId, Integer> NODE_PORTS = Map.of(
            NodeId.Cr1, 5001,
            NodeId.Cr2, 5002,
            NodeId.Cr3, 5003,
            NodeId.Cr4, 5004,
            NodeId.Cr5, 5005,
            NodeId.S,   5006
    );

    /**
     * Private constructor to prevent instantiation of this utility class.
     */
    private NetworkConfig() { }

    /**
     * Returns the TCP port associated with the given node.
     *
     * @param nodeId logical id of the node (e.g. {@link NodeId#Cr1}, {@link NodeId#S})
     * @return the TCP port for that node, or {@code -1} if the node is not mapped
     */
    public static int portOf(NodeId nodeId) {
        return NODE_PORTS.getOrDefault(nodeId, -1);
    }

    /**
     * Returns an array with all node ports defined in {@link #NODE_PORTS}.
     * <p>
     * This is typically used when broadcasting STOP messages
     * to every node in the network.
     *
     * @return array of all configured node ports
     */
    public static int[] allNodePorts() {
        return NODE_PORTS.values()
                .stream()
                .mapToInt(Integer::intValue)
                .toArray();
    }
}
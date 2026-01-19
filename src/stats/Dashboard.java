package stats;

import simulation.NetworkConfig;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * Console-based dashboard for the distributed traffic simulation.
 *
 * Listens on the dashboard port (configured in {@link NetworkConfig})
 * and prints one raw stats line per message received from intersections.
 *
 * This is intentionally simple and low-level: it just dumps lines like:
 *
 *   NODE=Cr1;TL=TrafficLight_E1_Cr1,QUEUE=3,MAX=7,AVG=1.40,PASSED=10
 *
 * The "pretty" aggregated dashboard is handled by {@code DashboardMain}.
 */
public class Dashboard {

    /** TCP port where the dashboard listens for stats messages. */
    private static final int LISTEN_PORT = NetworkConfig.DASHBOARD_PORT;

    public static void main(String[] args) {
        startDashboardServer();
    }

    /**
     * Starts the TCP server that accepts connections from intersections
     * and prints every received stats line to the console.
     */
    private static void startDashboardServer() {
        try (ServerSocket serverSocket = new ServerSocket(LISTEN_PORT)) {
            System.out.printf("[DASHBOARD] Listening on port %d...%n", LISTEN_PORT);

            while (true) {
                Socket clientSocket = serverSocket.accept();
                startClientHandlerThread(clientSocket);
            }

        } catch (Exception e) {
            System.err.println("[DASHBOARD] ERROR: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Starts a dedicated thread to handle a single client connection.
     *
     * @param clientSocket the socket connected to one intersection node
     */
    private static void startClientHandlerThread(Socket clientSocket) {
        Thread clientThread = new Thread(
                () -> handleClientConnection(clientSocket),
                "DashboardClient-" + clientSocket.getRemoteSocketAddress()
        );
        clientThread.setDaemon(true);
        clientThread.start();
    }

    /**
     * Reads all lines from the given client connection and prints them
     * to the console, prefixing each one with "[DASHBOARD]".
     *
     * @param clientSocket the connected client socket
     */
    private static void handleClientConnection(Socket clientSocket) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(clientSocket.getInputStream()))) {

            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println("[DASHBOARD] " + line);
            }

        } catch (Exception e) {
            System.err.println("[DASHBOARD] Connection error: " + e.getMessage());
        } finally {
            try {
                clientSocket.close();
            } catch (Exception ignored) {
                // nothing to do
            }
        }
    }
}
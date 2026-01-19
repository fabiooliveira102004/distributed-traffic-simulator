package messaging;

import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * TCP-based implementation of {@link VehicleMessageADT}.
 *
 * Opens a TCP socket to the given host:port, sends a single line of JSON
 * (the serialized {@link VehicleMessage}) and then closes the connection.
 * This follows the classic "connect → send → close" pattern.
 */
public class TcpVehicleMessageSender implements VehicleMessageADT {

    /** Remote host (IP or hostname) of the target process. */
    private final String remoteHost;

    /** Remote TCP port of the target process. */
    private final int remotePort;

    /**
     * Creates a new sender that connects to the given host and port.
     *
     * @param remoteHost remote host name or IP address
     * @param remotePort remote TCP port
     */
    public TcpVehicleMessageSender(String remoteHost, int remotePort) {
        this.remoteHost = remoteHost;
        this.remotePort = remotePort;
    }

    /**
     * Sends a {@link VehicleMessage} as a single JSON line over TCP.
     *
     * <p>Steps:
     * <ol>
     *   <li>Open a TCP socket to {@code remoteHost:remotePort};</li>
     *   <li>Serialize the message to JSON using {@link VehicleMessage#toJson()};</li>
     *   <li>Send the JSON line (terminated with newline);</li>
     *   <li>Close the socket.</li>
     * </ol>
     */
    @Override
    public void send(VehicleMessage message) {
        try (Socket socket = new Socket(remoteHost, remotePort);
             PrintWriter writer = new PrintWriter(
                     new OutputStreamWriter(socket.getOutputStream()), true)) {

            String messageJson = message.toJson();
            writer.println(messageJson);

            System.out.printf("[TCP-SEND] %s:%d -> %s%n", remoteHost, remotePort, messageJson);

        } catch (Exception e) {
            System.err.printf("[TCP-SEND][ERROR] %s%n", e.getMessage());
            e.printStackTrace();
        }
    }
}
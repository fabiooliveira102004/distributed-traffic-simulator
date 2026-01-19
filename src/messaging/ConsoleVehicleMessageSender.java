package messaging;

/**
 * Simple {@link VehicleMessageADT} implementation that logs messages
 * to the console instead of sending them over the network.
 *
 * <p>Useful for debugging, testing or running the simulation
 * in a “local only / no sockets” mode.</p>
 */
public class ConsoleVehicleMessageSender implements VehicleMessageADT {

    /**
     * Logs the given vehicle message to Standard Out in JSON format.
     *
     * @param vehicleMessage message to be logged
     */
    @Override
    public void send(VehicleMessage vehicleMessage) {
        System.out.println("[SEND] " + vehicleMessage.toJson());
    }
}
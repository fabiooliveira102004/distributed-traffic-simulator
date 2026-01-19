package messaging;

/**
 * Abstraction for sending {@link VehicleMessage} instances between
 * distributed simulation processes (intersections, generator, exit, dashboard, etc.).
 *
 * <p>Concrete implementations may use different transport mechanisms,
 * such as TCP sockets, in-memory logging, or other protocols.</p>
 */
public interface VehicleMessageADT {

    /**
     * Sends a single vehicle-related message to its destination.
     *
     * @param vehicleMessage message to be sent (must not be {@code null})
     */
    void send(VehicleMessage vehicleMessage);
}
package model.enums;

/**
 * Type of vehicle circulating in the traffic network.
 *
 * <p>The vehicle type directly influences the travel time on each road segment
 * (see {@code SimulationConfig.travelTimeFor(VehicleType)}):</p>
 *
 * <ul>
 *   <li>{@link #MOTORBIKE} – fastest vehicle;</li>
 *   <li>{@link #CAR}       – standard vehicle;</li>
 *   <li>{@link #TRUCK}     – slowest vehicle.</li>
 * </ul>
 */
public enum VehicleType {

    /**
     * Motorbike (fastest vehicle in the model).
     */
    MOTORBIKE,

    /**
     * Standard car.
     */
    CAR,

    /**
     * Truck (slowest vehicle in the model).
     */
    TRUCK;

    /**
     * Parses a string into a {@link VehicleType}.
     *
     * <ul>
     *   <li>If {@code raw} is {@code null} or blank, {@link #CAR} is used.</li>
     *   <li>If {@code raw} does not match any known value,
     *       a warning is printed and {@link #CAR} is used as fallback.</li>
     * </ul>
     *
     * This is useful when reading vehicle types from JSON or system properties.
     *
     * @param raw raw string value (e.g. "car", "MOTORBIKE", "truck")
     * @return the corresponding {@link VehicleType}, or {@link #CAR} as default
     */
    /*public static VehicleType fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return CAR;
        }
        try {
            return VehicleType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            System.out.printf(
                    "[VehicleType] Invalid value '%s', falling back to CAR%n",
                    raw
            );
            return CAR;
        }
    }*/
}
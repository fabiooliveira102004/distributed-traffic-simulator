package dto;

import java.util.List;

/**
 * Data Transfer Object (DTO) representing a vehicle entry as defined
 * in the JSON configuration file (vehicles.json).
 *
 * <p>This class is intentionally simple and with public fields so that
 * Gson can populate it directly without setters.</p>
 */
public class VehicleJsonDTO {

    /**
     * Unique identifier of the vehicle in the JSON configuration.
     */
    public int id;

    /**
     * Vehicle type as an uppercase string matching {@code VehicleType}
     * (e.g. "MOTORBIKE", "CAR", "TRUCK").
     */
    public String type;

    /**
     * Identifier of the entry node (e.g. "E1", "E2", "E3").
     * Maps to {@code NodeId}.
     */
    public String entryId;

    /**
     * Simulation arrival time as a string (may be empty or null).
     * Parsed later into a {@code double}. If empty, the code
     * generates arrival times automatically.
     */
    public String arrivalTime;

    /**
     * Simulation departure time as a string (optional / currently unused
     * in the distributed prototype).
     */
    public String departureTime;

    /**
     * Path from entry to exit as a list of node ids in string form,
     * e.g. ["E1", "Cr1", "Cr4", "Cr5", "S"].
     *
     * If null or empty, a minimal fallback path is generated
     * (entry node -> S) by the loader.
     */
    public List<String> pathEToS;
}
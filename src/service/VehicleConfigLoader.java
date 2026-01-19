package service;

import dto.VehicleJsonDTO;
import model.enums.ArrivalModel;
import model.enums.NodeId;
import simulation.TrafficScenarioConfig;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import model.Vehicle;
import model.enums.VehicleType;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Loads vehicle configuration from a JSON file and builds complete
 * {@link Vehicle} objects, including their path from entry node to exit (pathEToS).
 *
 * Expected JSON format: list of objects, e.g.:
 *
 * [
 *   {
 *     "id": 1,
 *     "type": "MOTORBIKE",
 *     "entryId": "E1",
 *     "arrivalTime": "0.0",
 *     "departureTime": "",
 *     "pathEToS": ["E1", "Cr1", "Cr4", "Cr5", "S"]
 *   },
 *   ...
 * ]
 */
public class VehicleConfigLoader {

    /** Global route planner, configured via system property sd.routePolicy. */
    private static final RoutePlanner ROUTE_PLANNER = RoutePlanner.fromSystemProperty();

    /** Scenario configuration (traffic load, deltaT, config path, etc.). */
    private final TrafficScenarioConfig scenario;

    private final Random random = new Random();   // NOVO

    public VehicleConfigLoader(TrafficScenarioConfig scenario) {
        this.scenario = scenario;
    }

    /**
     * Loads vehicles from the given JSON file path and builds the corresponding
     * {@link Vehicle} objects with:
     *  - computed or explicit arrival time,
     *  - entry node,
     *  - full pathEToS according to the active route policy.
     */
    public List<Vehicle> loadFromJson(String path) throws IOException {
        String json = Files.readString(Paths.get(path));

        Gson gson = new Gson();
        Type listType = new TypeToken<List<VehicleJsonDTO>>() {}.getType();
        List<VehicleJsonDTO> dtoList = gson.fromJson(json, listType);

        List<Vehicle> vehicles = new ArrayList<>();
        if (dtoList == null) {
            return vehicles;
        }

        double currentArrivalTime = 0.0;
        final double arrivalTimeStep = scenario.getDeltaTSimulation();
        final ArrivalModel arrivalModel = scenario.getArrivalModel();
        final double lambda = scenario.getLambdaVehiclesPerSecond();

        for (VehicleJsonDTO dto : dtoList) {

            double arrivalTime;
            if (dto.arrivalTime != null && !dto.arrivalTime.isBlank()) {
                arrivalTime = parseDoubleOrDefault(dto.arrivalTime, 0.0);
            } else {
                if (arrivalModel == ArrivalModel.FIXED_INTERVAL) {
                    arrivalTime = currentArrivalTime;
                    currentArrivalTime += arrivalTimeStep;

                } else {
                    double deltaT = sampleExponential(lambda);
                    currentArrivalTime += deltaT;
                    arrivalTime = currentArrivalTime;
                }
            }

            VehicleType vehicleType = VehicleType.valueOf(dto.type);
            NodeId entryNode = NodeId.valueOf(dto.entryId);

            List<NodeId> basePath = buildBasePathFromDto(dto, entryNode);

            List<NodeId> finalPath = ROUTE_PLANNER.buildPath(entryNode, vehicleType, basePath);

            Vehicle vehicle = new Vehicle(
                    dto.id,
                    vehicleType,
                    entryNode,
                    arrivalTime
            );

            for (int i = 1; i < finalPath.size(); i++) {
                vehicle.addNodeToPath(finalPath.get(i));
            }

            vehicles.add(vehicle);
        }

        return vehicles;
    }

    private double sampleExponential(double lambda) {
        if (lambda <= 0.0) {
            throw new IllegalArgumentException("lambda must be > 0");
        }
        double u = random.nextDouble();
        return -Math.log(1.0 - u) / lambda;
    }

    /**
     * Builds the base path (list of NodeId) from the DTO:
     *  - If pathEToS is present in JSON, it is converted to NodeId.
     *  - Otherwise, a minimal fallback path [entryNode, S] is used.
     *  - Ensures that the first node is always the entry node.
     */
    private List<NodeId> buildBasePathFromDto(VehicleJsonDTO dto, NodeId entryNode) {
        List<NodeId> basePath = new ArrayList<>();

        if (dto.pathEToS != null && !dto.pathEToS.isEmpty()) {
            for (String nodeStr : dto.pathEToS) {
                basePath.add(NodeId.valueOf(nodeStr));
            }
        } else {
            basePath.add(entryNode);
            basePath.add(NodeId.S);
        }

        if (basePath.get(0) != entryNode) {
            basePath.add(0, entryNode);
        }

        return basePath;
    }

    /**
     * Converts a string to double, returning defaultValue if null/empty
     * or if parsing fails.
     */
    private static double parseDoubleOrDefault(String value, double defaultValue) {
        if (value == null || value.isEmpty()) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            System.out.printf(
                    "[VehicleConfigLoader] Warning: invalid value '%s', using %.2f instead%n",
                    value, defaultValue
            );
            return defaultValue;
        }
    }
}
package app;

import java.util.Scanner;

/**
 * Console-based menu for choosing the simulation configuration.
 * <p>
 * This class is responsible for:
 * <ul>
 *     <li>Asking the user which route policy to use.</li>
 *     <li>Asking the user which traffic load to simulate.</li>
 *     <li>Asking the user which traffic light timing policy to apply.</li>
 * </ul>
 * It then returns a {@link SimulationRunConfig} with all those choices.
 */
public final class Menu {

    private Menu() {}

    /**
     * Displays the menu, reads user input from {@link System#in} and
     * returns a {@link SimulationRunConfig} representing the chosen options.
     *
     * @return the configuration chosen by the user in the interactive menu
     */
    public static SimulationRunConfig showInteractiveMenu() {
        Scanner sc = new Scanner(System.in);

        System.out.println("============================================");
        System.out.println("            TRAFFIC SYSTEM");
        System.out.println("============================================");
        System.out.println("Choose the route policy:");
        System.out.println("1 - JSON_FIXED");
        System.out.println("2 - RANDOM_ALTERNATIVE");
        System.out.println("3 - TYPE_BASED");
        System.out.println("4 - PROBABILISTIC");
        System.out.println("5 - SHORTEST_PATH");
        System.out.println("6 - FASTEST_PATH");
        System.out.print("Option: ");
        int routeOpt = sc.nextInt();

        String chosenRoute = switch (routeOpt) {
            case 1 -> "JSON_FIXED";
            case 2 -> "RANDOM_ALTERNATIVE";
            case 3 -> "TYPE_BASED";
            case 4 -> "PROBABILISTIC";
            case 5 -> "SHORTEST_PATH";
            case 6 -> "FASTEST_PATH";
            default -> "JSON_FIXED";
        };

        System.out.println("\nChoose the traffic load:");
        System.out.println("1 - LOW");
        System.out.println("2 - MEDIUM");
        System.out.println("3 - HIGH");
        System.out.print("Option: ");
        int loadOpt = sc.nextInt();

        String chosenLoad = switch (loadOpt) {
            case 1 -> "LOW";
            case 2 -> "MEDIUM";
            case 3 -> "HIGH";
            default -> "MEDIUM";
        };

        System.out.println("\nTraffic light timing policy:");
        System.out.println("1 - FIXED");
        System.out.println("2 - ADAPTIVE");
        System.out.print("Option: ");
        int timingOpt = sc.nextInt();

        String chosenTiming = (timingOpt == 1 ? "FIXED" : "ADAPTIVE");

        System.out.println("\nArrival model:");
        System.out.println("1 - FIXED_INTERVAL (fixed intervals)");
        System.out.println("2 - POISSON (random inter-arrivals)");
        System.out.print("Option: ");
        int arrivalOpt = sc.nextInt();

        String chosenArrivalModel = (arrivalOpt == 2 ? "POISSON" : "FIXED_INTERVAL");


        System.out.println("\n============================================");
        System.out.printf("Final configuration:%n");
        System.out.printf(" - Route Policy: %s%n", chosenRoute);
        System.out.printf(" - Traffic Load: %s%n", chosenLoad);
        System.out.printf(" - Traffic Light Timing: %s%n", chosenTiming);
        System.out.printf(" - Arrival Model: %s%n", chosenArrivalModel);
        System.out.println("============================================\n");

        return new SimulationRunConfig(chosenRoute, chosenLoad, chosenTiming, chosenArrivalModel);
    }
}
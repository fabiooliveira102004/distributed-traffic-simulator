package app;

import model.enums.ProcessMain;
import service.Window;
import service.Monitor;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Scanner;


/**
 * Entry point of the traffic simulation application.
 * <p>
 * This class:
 * <ul>
 *     <li>Displays a console menu to choose the route policy, traffic load and traffic light timing policy.</li>
 *     <li>Stores those choices in system properties (sd.routePolicy, sd.load, sd.tlTiming).</li>
 *     <li>Launches a set of child Java processes (one per main class) in separate Swing windows,
 *         piping each process's output to its own window.</li>
 * </ul>
 */
public class Main {

    /** Folder where log files will be stored. */
    private static final String LOGS_FOLDER_NAME = "Logs";

    /** Prefix used for log file names. */
    private static final String LOG_FILE_PREFIX = "events_";

    /** File extension used for log files. */
    private static final String LOG_FILE_EXTENSION = ".log";

    /** Date/time pattern used to generate unique log file names. */
    private static final String LOG_TIMESTAMP_PATTERN = "yyyyMMdd_HHmmss";


    /**
     * Main entry point of the application.
     * <p>
     * It calls the interactive {@link Menu}, sets system properties according
     * to the chosen configuration and then launches the simulation processes.
     *
     * @param args command-line arguments (not used in the current version)
     * @throws InterruptedException if the thread is interrupted while launching windows
     */
    public static void main(String[] args) throws InterruptedException {
        SimulationRunConfig config = Menu.showInteractiveMenu();

        System.setProperty("sd.routePolicy", config.getRoutePolicy());
        System.setProperty("sd.load", config.getTrafficLoad());
        System.setProperty("sd.tlTiming", config.getTrafficLightTiming());
        System.setProperty("sd.arrivalModel", config.getArrivalModel());

        inicializeApp(config);
    }

    /**
     * Initializes and launches the distributed traffic simulation.
     * <p>
     * It builds the classpath, log file path and starts one {@link Window}
     * per main process defined in {@link ProcessMain}.
     *
     * @param config the simulation run configuration chosen by the user
     * @throws InterruptedException if the current thread is interrupted while sleeping between launches
     */
    private static void inicializeApp(SimulationRunConfig config) throws InterruptedException {

        String routePolicy = config.getRoutePolicy();
        String arrivalModel  = config.getArrivalModel();

        Monitor monitor = new Monitor();

        String pathSeparator = System.getProperty("path.separator");
        String fileSeparator = System.getProperty("file.separator");

        String classpath = buildClasspath(pathSeparator, fileSeparator);
        String logFilePath = buildLogFilePath(fileSeparator);

        ProcessMain[] processesToLaunch = {
                ProcessMain.CR1_MAIN,
                ProcessMain.CR2_MAIN,
                ProcessMain.CR3_MAIN,
                ProcessMain.CR4_MAIN,
                ProcessMain.CR5_MAIN,
                ProcessMain.S_MAIN,
                ProcessMain.DASHBOARD_MAIN,
                ProcessMain.GENERATOR_MAIN
        };

        Thread[] launcherThreads = new Thread[processesToLaunch.length];

        for (int i = 0; i < processesToLaunch.length; i++) {
            String mainClassName = processesToLaunch[i].className();

            launcherThreads[i] = new Thread(
                    new Window(monitor, i, classpath, mainClassName, logFilePath, routePolicy, arrivalModel
                    ),
                    "Launcher-" + mainClassName
            );
            launcherThreads[i].start();
            Thread.sleep(1000);
        }
        System.out.println("[MAIN] All launcher threads created. Windows will appear shortly.");
    }

        /**
         * Builds the classpath string for the child Java processes:
         *   - compiled classes under "bin"
         *   - Gson library under "lib/gson-2.10.1.jar"
         */
    private static String buildClasspath(String pathSeparator, String fileSeparator) {
        return "bin" + pathSeparator + "lib" + fileSeparator + "gson-2.10.1.jar";
    }

    /**
     * Builds a log file path of the form:
     *   Logs/events_YYYYMMDD_HHmmss.log
     */
    private static String buildLogFilePath(String fileSeparator) {
        String runTimestamp = new SimpleDateFormat(LOG_TIMESTAMP_PATTERN).format(new Date());
        return LOGS_FOLDER_NAME + fileSeparator + LOG_FILE_PREFIX + runTimestamp + LOG_FILE_EXTENSION;
    }
}
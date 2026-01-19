package model.enums;

/**
 * Identifies each {@code main} process of the distributed traffic simulation.
 * <p>
 * Each enum constant corresponds to a Java class with a {@code public static void main}
 * method (e.g. {@code Cr1Main}, {@code Cr2Main}, {@code SMain}, etc.).
 * The {@link #className()} method returns the simple class name to be launched.
 */
public enum ProcessMain {

    /** Main process for intersection Cr1 (class {@code Cr1Main}). */
    CR1_MAIN("app.Cr1Main"),

    /** Main process for intersection Cr2 (class {@code Cr2Main}). */
    CR2_MAIN("app.Cr2Main"),

    /** Main process for intersection Cr3 (class {@code Cr3Main}). */
    CR3_MAIN("app.Cr3Main"),

    /** Main process for intersection Cr4 (class {@code Cr4Main}). */
    CR4_MAIN("app.Cr4Main"),

    /** Main process for intersection Cr5 (class {@code Cr5Main}). */
    CR5_MAIN("app.Cr5Main"),

    /** Main process for the system exit node S (class {@code SMain}). */
    S_MAIN("app.SMain"),

    /** Main process for the console dashboard (class {@code DashboardMain}). */
    DASHBOARD_MAIN("app.DashboardMain"),

    /** Main process for the vehicle generator (class {@code GeneratorMain}). */
    GENERATOR_MAIN("app.GeneratorMain");

    /** Simple Java class name that contains the {@code main} method. */
    private final String mainClassName;

    ProcessMain(String mainClassName) {
        this.mainClassName = mainClassName;
    }

    /**
     * @return the simple class name of the Java process to launch
     *         (e.g. {@code "Cr1Main"}, {@code "SMain"}).
     */
    public String className() {
        return mainClassName;
    }
}
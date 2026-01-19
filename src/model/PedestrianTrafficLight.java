package model;

import model.enums.PedestrianTrafficLightState;

/**
 * Pedestrian traffic light controller for intersection Cr4.
 *
 * This runnable:
 *  - Keeps pedestrians on RED for a given waiting time;
 *  - Waits until the car traffic light is not GREEN (i.e. cars are stopped);
 *  - Turns pedestrians to GREEN for a fixed crossing time;
 *  - Switches back to RED and repeats while {@code running} is true.
 */
public class PedestrianTrafficLight implements Runnable {

    /** Time (in seconds) pedestrians must wait on RED before getting a GREEN phase. */
    private final double pedestrianRedWaitSeconds;

    /** Time (in seconds) pedestrians are allowed to cross (GREEN). */
    private final double pedestrianGreenSeconds;

    /** Flag to stop the pedestrian traffic light loop. */
    private volatile boolean running = true;

    /** Associated car traffic light at Cr4 (e.g. Cr1 -> Cr4). */
    private final TrafficLight carTrafficLight;

    /** Current logical state of the pedestrian traffic light. */
    private PedestrianTrafficLightState state = PedestrianTrafficLightState.RED;

    /**
     * Creates a pedestrian traffic light controller.
     *
     * @param pedestrianRedWaitSeconds   time during which pedestrians wait on RED
     * @param pedestrianGreenSeconds     time during which pedestrians may cross on GREEN
     * @param carTrafficLight            associated car traffic light (Cr1 -> Cr4)
     */
    public PedestrianTrafficLight(double pedestrianRedWaitSeconds, double pedestrianGreenSeconds, TrafficLight carTrafficLight) {
        this.pedestrianRedWaitSeconds = pedestrianRedWaitSeconds;
        this.pedestrianGreenSeconds = pedestrianGreenSeconds;
        this.carTrafficLight = carTrafficLight;
    }

    /**
     * Requests this pedestrian traffic light controller to stop
     * at the next safe opportunity in the loop.
     */
    public void stop() {
        running = false;
    }

    /**
     * Returns the current state of the pedestrian traffic light.
     *
     * @return current {@link PedestrianTrafficLightState}
     */
    public synchronized PedestrianTrafficLightState getState() {
        return state;
    }

    /**
     * Sets the current state of the pedestrian traffic light.
     *
     * @param newState the new state to apply
     */
    private synchronized void setState(PedestrianTrafficLightState newState) {
        this.state = newState;
    }

    @Override
    public void run() {
        System.out.println("[Cr4-PED] Pedestrian traffic light thread started.");
        setState(PedestrianTrafficLightState.RED);

        while (running) {
            try {
                Thread.sleep((long) (pedestrianRedWaitSeconds * 1000));
                if (!running) {
                    break;
                }

                while (running && carTrafficLight.isGreen()) {
                    Thread.sleep(200);
                }
                if (!running) {
                    break;
                }

                setState(PedestrianTrafficLightState.GREEN);
                System.out.printf(
                        "[Cr4-PED] PEDESTRIAN GREEN for %.1fs (cars RED)%n",
                        pedestrianGreenSeconds
                );

                Thread.sleep((long) (pedestrianGreenSeconds * 1000));
                if (!running) {
                    break;
                }

                setState(PedestrianTrafficLightState.RED);
                System.out.println("[Cr4-PED] PEDESTRIAN RED (cars back to GREEN)");

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        System.out.println("[Cr4-PED] Pedestrian traffic light thread stopped.");
    }
}
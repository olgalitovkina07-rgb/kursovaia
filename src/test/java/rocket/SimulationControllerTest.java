package rocket;

import org.junit.jupiter.api.Test;
import rocket.controller.SimulationController;
import rocket.model.Rocket;
import rocket.model.RocketStage;
import rocket.model.SimulationParameters;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulationControllerTest {

    private static Rocket rocket() {
        return new Rocket(List.of(
                new RocketStage("S1", 100, 500, 20000),
                new RocketStage("S2", 100, 500, 20000),
                new RocketStage("S3", 100, 500, 20000)), 50);
    }

    private static SimulationParameters parameters() {
        return new SimulationParameters(9.80665, 0.05, 600, 3000);
    }

    private static void awaitTime(SimulationController controller, double minTime) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 3000;
        while (controller.getLatestState().getTime() <= minTime && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
    }

    @Test
    void resetProvidesInitialState() {
        SimulationController controller = new SimulationController();
        controller.reset(rocket(), parameters());

        assertNotNull(controller.getLatestState());
        assertEquals(0, controller.getLatestState().getTime(), 1e-9);
        assertEquals(50 + 3 * 600, controller.getLatestState().getTotalMass(), 1e-9);
        assertFalse(controller.isRunning());
    }

    @Test
    void startAdvancesSimulation() throws InterruptedException {
        SimulationController controller = new SimulationController();
        controller.reset(rocket(), parameters());
        try {
            controller.start();
            awaitTime(controller, 0);
            assertTrue(controller.getLatestState().getTime() > 0);
        } finally {
            controller.shutdown();
        }
    }

    @Test
    void pauseStopsAndResumeContinuesSimulation() throws InterruptedException {
        SimulationController controller = new SimulationController();
        controller.reset(rocket(), parameters());
        try {
            controller.start();
            awaitTime(controller, 0);

            controller.pause();
            Thread.sleep(150);
            double pausedTime = controller.getLatestState().getTime();
            Thread.sleep(250);
            assertEquals(pausedTime, controller.getLatestState().getTime(), 1e-9);

            controller.resume();
            awaitTime(controller, pausedTime);
            assertTrue(controller.getLatestState().getTime() > pausedTime);
        } finally {
            controller.shutdown();
        }
    }

    @Test
    void shutdownStopsSimulationThread() throws InterruptedException {
        SimulationController controller = new SimulationController();
        controller.reset(rocket(), parameters());
        controller.start();
        awaitTime(controller, 0);

        controller.shutdown();
        assertFalse(controller.isRunning());
        double stoppedTime = controller.getLatestState().getTime();
        Thread.sleep(200);
        assertEquals(stoppedTime, controller.getLatestState().getTime(), 1e-9);
    }
}

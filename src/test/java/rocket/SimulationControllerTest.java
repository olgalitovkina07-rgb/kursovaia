package rocket;

import org.junit.jupiter.api.Test;
import rocket.controller.SimulationController;
import rocket.controller.SimulationListener;
import rocket.events.StageSeparationEvent;
import rocket.model.Rocket;
import rocket.model.RocketStage;
import rocket.model.RocketState;
import rocket.model.SimulationParameters;
import rocket.physics.PhysicsModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class SimulationControllerTest {

    private static Rocket rocket() {
        return new Rocket(List.of(
                new RocketStage("S1", 100, 50, 25000),
                new RocketStage("S2", 100, 50, 20000),
                new RocketStage("S3", 100, 50, 15000)), 50);
    }

    private static SimulationParameters parameters() {
        return new SimulationParameters(9.80665, 0.05, 600, 3000);
    }

    @Test
    void controllerNotifiesListenerAndGeneratesSeparationCallbacks() throws Exception {
        SimulationController controller = new SimulationController();
        controller.setTimeScale(200);
        List<Double> times = Collections.synchronizedList(new ArrayList<>());
        List<Integer> separated = Collections.synchronizedList(new ArrayList<>());
        AtomicInteger finished = new AtomicInteger();

        controller.addListener(new SimulationListener() {
            @Override public void onStateUpdated(RocketState state) { times.add(state.getTime()); }
            @Override public void onStageSeparated(StageSeparationEvent event) { separated.add(event.getStageIndex()); }
            @Override public void onSimulationFinished(RocketState finalState) { finished.incrementAndGet(); }
            @Override public void onSimulationMessage(String message) { }
        });

        controller.reset(rocket(), parameters());
        controller.start();

        long deadline = System.currentTimeMillis() + 5000;
        while (finished.get() == 0 && System.currentTimeMillis() < deadline) {
            Thread.sleep(20);
        }
        controller.shutdown();

        assertFalse(times.isEmpty(), "Должны приходить периодические обновления состояния");
        assertEquals(List.of(1, 2, 3), separated, "Callback отделения должен сработать для каждой ступени по порядку");
        assertEquals(1, finished.get(), "Завершение должно прийти один раз");
        RocketState last = controller.getLatestState();
        assertNotNull(last);
        assertTrue(last.isFinished());
        assertEquals(0, last.getStagesLeft());
    }

    @Test
    void pauseAndResumeControlSimulationTime() throws Exception {
        SimulationController controller = new SimulationController();
        controller.setTimeScale(100);
        controller.reset(rocket(), parameters());
        controller.start();
        long deadline = System.currentTimeMillis() + 2000;
        while (controller.getLatestState().getTime() <= 0 && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        controller.pause();
        double pausedAt = controller.getLatestState().getTime();
        Thread.sleep(200);
        assertEquals(pausedAt, controller.getLatestState().getTime(), 1e-6);
        controller.resume();
        deadline = System.currentTimeMillis() + 2000;
        while (controller.getLatestState().getTime() <= pausedAt && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        controller.shutdown();
        assertTrue(controller.getLatestState().getTime() > pausedAt);
    }

    @Test
    void fullFlightScenarioProducesConsistentTelemetry() {
        Rocket rocket = new Rocket(List.of(
                new RocketStage("S1", 100, 40, 30000),
                new RocketStage("S2", 80, 30, 20000),
                new RocketStage("S3", 60, 20, 12000)), 100);
        SimulationParameters params = new SimulationParameters(9.80665, 0.05, 600, 3000);
        PhysicsModel model = new PhysicsModel(rocket, params);

        List<RocketState> states = new ArrayList<>();
        Set<Integer> separated = new HashSet<>();
        states.add(model.snapshot("start"));
        int guard = 0;
        while (!rocket.isFinished() && guard++ < 20000) {
            for (StageSeparationEvent event : model.step()) {
                assertTrue(separated.add(event.getStageIndex()), "Повторный callback отделения");
            }
            states.add(model.snapshot(null));
        }

        assertTrue(rocket.isFinished());
        assertEquals(Set.of(1, 2, 3), separated);
        RocketState last = states.get(states.size() - 1);
        assertTrue(last.getAltitude() > 0);
        assertTrue(last.getTime() > 0);
        assertEquals(0, last.getStagesLeft());
        assertTrue(last.getTotalMass() < states.get(0).getTotalMass());
        System.out.println("=== Телеметрия полного полёта ===");
        for (int i = 0; i < states.size(); i += Math.max(1, states.size() / 10)) {
            RocketState s = states.get(i);
            System.out.printf("t=%.2f h=%.2f v=%.2f a=%.2f m=%.2f stage=%d left=%d%n",
                    s.getTime(), s.getAltitude(), s.getVelocity(), s.getAcceleration(), s.getTotalMass(), s.getActiveStageIndex(), s.getStagesLeft());
        }
        RocketState end = states.get(states.size() - 1);
        System.out.printf("FINAL t=%.2f h=%.2f v=%.2f m=%.2f left=%d%n",
                end.getTime(), end.getAltitude(), end.getVelocity(), end.getTotalMass(), end.getStagesLeft());
        assertTrue(end.getAltitude() > 100, "Ракета должна набрать высоту при заданных параметрах");
    }
}

package rocket;

import org.junit.jupiter.api.Test;
import rocket.model.Rocket;
import rocket.model.RocketStage;
import rocket.model.SimulationParameters;
import rocket.physics.PhysicsModel;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StageSeparationTest {

    @Test
    void separatesStageWhenFuelDepletedAndContinues() {
        RocketStage s1 = new RocketStage("S1", 1000, 10, 100000);
        RocketStage s2 = new RocketStage("S2", 800, 2000, 80000);
        RocketStage s3 = new RocketStage("S3", 500, 2000, 60000);
        Rocket rocket = new Rocket(List.of(s1, s2, s3));
        SimulationParameters params = new SimulationParameters(9.80665, 1.0, 600);
        PhysicsModel model = new PhysicsModel(rocket, params);

        boolean separated = false;
        for (int i = 0; i < 50; i++) {
            var events = model.step();
            if (!events.isEmpty()) {
                separated = true;
                assertEquals(1, events.get(0).getStageIndex());
                assertEquals("S1", events.get(0).getStageName());
                break;
            }
        }

        assertTrue(separated);
        assertTrue(s1.isSeparated());
        assertEquals(2, rocket.getStagesLeft());
        assertEquals(1, rocket.getActiveStageIndex());
        assertTrue(rocket.getTotalMass() < (1000 + 800 + 2000 + 500 + 2000));
    }

    @Test
    void allThreeStagesWorkSequentially() {
        RocketStage s1 = new RocketStage("S1", 100, 1, 20000);
        RocketStage s2 = new RocketStage("S2", 100, 1, 20000);
        RocketStage s3 = new RocketStage("S3", 100, 1, 20000);
        Rocket rocket = new Rocket(List.of(s1, s2, s3));
        SimulationParameters params = new SimulationParameters(9.80665, 0.1, 600);
        PhysicsModel model = new PhysicsModel(rocket, params);

        int separations = 0;
        for (int i = 0; i < 2000 && !rocket.isFinished(); i++) {
            separations += model.step().size();
        }

        assertEquals(3, separations);
        assertTrue(rocket.isFinished());
        assertEquals(0, rocket.getStagesLeft());
    }

    @Test
    void eachStageSeparatesExactlyOnce() {
        RocketStage s1 = new RocketStage("S1", 100, 1, 20000);
        RocketStage s2 = new RocketStage("S2", 100, 1, 20000);
        RocketStage s3 = new RocketStage("S3", 100, 1, 20000);
        Rocket rocket = new Rocket(List.of(s1, s2, s3));
        SimulationParameters params = new SimulationParameters(9.80665, 0.1, 600);
        PhysicsModel model = new PhysicsModel(rocket, params);

        Set<Integer> separatedStages = new HashSet<>();
        for (int i = 0; i < 2000 && !rocket.isFinished(); i++) {
            for (var event : model.step()) {
                assertTrue(separatedStages.add(event.getStageIndex()),
                        "Ступень " + event.getStageIndex() + " отделилась повторно");
            }
        }

        assertEquals(Set.of(1, 2, 3), separatedStages);
    }
}

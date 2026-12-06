package rocket;

import org.junit.jupiter.api.Test;
import rocket.model.Rocket;
import rocket.model.RocketStage;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RocketModelTest {

    private static List<RocketStage> stages(double thrust) {
        return List.of(
                new RocketStage("S1", 100, 50, thrust),
                new RocketStage("S2", 100, 50, thrust),
                new RocketStage("S3", 100, 50, thrust));
    }

    @Test
    void initialMassIncludesPayload() {
        Rocket rocket = new Rocket(stages(20000), 40);
        assertEquals(3 * 150 + 40, rocket.getTotalMass(), 1e-9);
        assertEquals(40, rocket.getPayloadMass(), 1e-9);
    }

    @Test
    void separatedStageIsExcludedFromTotalMass() {
        Rocket rocket = new Rocket(stages(20000), 40);
        double before = rocket.getTotalMass();
        RocketStage first = rocket.getActiveStage();
        first.separate();
        assertEquals(before - 150, rocket.getTotalMass(), 1e-9);
        assertEquals(2, rocket.getStagesLeft());
    }

    @Test
    void thrustMustExceedRemainingWeight() {
        Rocket tooWeak = new Rocket(stages(100), 0);
        assertThrows(IllegalArgumentException.class,
                () -> tooWeak.validateThrustExceedsWeight(9.80665));

        Rocket valid = new Rocket(stages(20000), 0);
        valid.validateThrustExceedsWeight(9.80665);
    }

    @Test
    void negativePayloadIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Rocket(stages(20000), -1));
    }

    @Test
    void rocketRequiresExactlyThreeStages() {
        assertThrows(IllegalArgumentException.class,
                () -> new Rocket(List.of(new RocketStage("S1", 100, 50, 20000))));
    }
}

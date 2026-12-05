package rocket;

import org.junit.jupiter.api.Test;
import rocket.model.RocketStage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhysicsModelTest {

    @Test
    void stageConsumesFuelAndKeepsMassConsistent() {
        RocketStage stage = new RocketStage("S1", 1000, 500, 10000);
        double before = stage.getTotalMass();
        double consumed = stage.consumeFuel(100);
        assertEquals(100, consumed, 1e-6);
        assertEquals(400, stage.getCurrentFuelMass(), 1e-6);
        assertEquals(before - 100, stage.getTotalMass(), 1e-6);
    }

    @Test
    void invalidStageParametersAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RocketStage("S", 0, 10, 10));
        assertThrows(IllegalArgumentException.class, () -> new RocketStage("S", 10, -1, 10));
        assertThrows(IllegalArgumentException.class, () -> new RocketStage("S", 10, 10, 0));
    }

    @Test
    void fuelDoesNotGoBelowZero() {
        RocketStage stage = new RocketStage("S1", 1000, 50, 10000);
        double consumed = stage.consumeFuel(100);
        assertEquals(50, consumed, 1e-6);
        assertEquals(0, stage.getCurrentFuelMass(), 1e-6);
        assertTrue(!stage.hasFuel());
    }
}

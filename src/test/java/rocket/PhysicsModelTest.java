package rocket;

import org.junit.jupiter.api.Test;
import rocket.model.Rocket;
import rocket.model.RocketStage;
import rocket.model.SimulationParameters;
import rocket.physics.PhysicsModel;

import java.util.List;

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

    @Test
    void altitudeAndVelocityIncreaseWhileThrustActs() {
        RocketStage s1 = new RocketStage("S1", 100, 500, 20000);
        RocketStage s2 = new RocketStage("S2", 100, 500, 20000);
        RocketStage s3 = new RocketStage("S3", 100, 500, 20000);
        Rocket rocket = new Rocket(List.of(s1, s2, s3), 50);
        SimulationParameters params = new SimulationParameters(9.80665, 0.1, 600);
        PhysicsModel model = new PhysicsModel(rocket, params);

        model.step();

        assertTrue(rocket.getVelocity() > 0, "Скорость должна расти при работающей тяге");
        assertTrue(rocket.getAltitude() > 0, "Высота должна расти при работающей тяге");
    }

    @Test
    void fuelConsumptionReducesTotalMass() {
        RocketStage s1 = new RocketStage("S1", 100, 500, 20000);
        RocketStage s2 = new RocketStage("S2", 100, 500, 20000);
        RocketStage s3 = new RocketStage("S3", 100, 500, 20000);
        Rocket rocket = new Rocket(List.of(s1, s2, s3), 25);
        SimulationParameters params = new SimulationParameters(9.80665, 0.1, 600);
        PhysicsModel model = new PhysicsModel(rocket, params);

        double before = rocket.getTotalMass();
        model.step();
        double after = rocket.getTotalMass();

        assertTrue(after < before, "Масса должна уменьшаться из-за расхода топлива");
        assertEquals(500 - params.fuelMassFlowRate(s1.getThrust()) * params.getTimeStep(),
                s1.getCurrentFuelMass(), 1e-6);
    }
}

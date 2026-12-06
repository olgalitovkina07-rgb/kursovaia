package rocket.physics;

import rocket.events.StageSeparationEvent;
import rocket.model.Rocket;
import rocket.model.RocketStage;
import rocket.model.RocketState;
import rocket.model.SimulationParameters;

import java.util.ArrayList;
import java.util.List;

public class PhysicsModel {
    private final Rocket rocket;
    private final SimulationParameters parameters;

    public PhysicsModel(Rocket rocket, SimulationParameters parameters) {
        this.rocket = rocket;
        this.parameters = parameters;
        rocket.validateThrustExceedsWeight(parameters.getGravity());
    }

    public List<StageSeparationEvent> step() {
        List<StageSeparationEvent> events = new ArrayList<>();
        if (rocket.isFinished()) {
            return events;
        }

        RocketStage active = rocket.getActiveStage();
        if (active == null || !rocket.hasActiveStage()) {
            rocket.setAcceleration(-parameters.getGravity());
            rocket.setFinished(true);
            return events;
        }

        double dt = parameters.getTimeStep();
        double mass = rocket.getTotalMass();
        double thrust = active.hasFuel() ? active.getThrust() : 0;
        double acceleration = RocketNative.acceleration(thrust, mass, parameters.getGravity());
        if (rocket.getAltitude() <= 0 && acceleration < 0) {
            acceleration = 0;
        }

        rocket.setAcceleration(acceleration);
        rocket.setVelocity(rocket.getVelocity() + acceleration * dt);
        rocket.setAltitude(rocket.getAltitude() + rocket.getVelocity() * dt);
        if (rocket.getAltitude() < 0) {
            rocket.setAltitude(0);
            rocket.setVelocity(0);
        }
        rocket.setTime(rocket.getTime() + dt);

        if (active.hasFuel()) {
            double flow = parameters.fuelMassFlowRate(active.getThrust());
            active.consumeFuel(flow * dt);
        }

        while (active != null && !active.hasFuel() && !active.isSeparated()) {
            String name = active.getName();
            int separatedIndex = rocket.getActiveStageIndex() + 1;
            active.separate();
            StageSeparationEvent event = new StageSeparationEvent(
                    separatedIndex,
                    name,
                    rocket.getTime(),
                    rocket.getAltitude(),
                    rocket.getVelocity()
            );
            events.add(event);
            rocket.advanceToNextStage();
            if (!rocket.hasActiveStage()) {
                rocket.setFinished(true);
                active = null;
            } else {
                active = rocket.getActiveStage();
            }
        }

        if (rocket.getTime() >= parameters.getMaxTime()) {
            rocket.setFinished(true);
        }
        if (rocket.isFinished() && rocket.getAltitude() <= 0 && rocket.getVelocity() < 0) {
            rocket.setVelocity(0);
        }
        return events;
    }

    public RocketState snapshot(String lastEvent) {
        return rocket.snapshot(lastEvent);
    }

    public Rocket getRocket() {
        return rocket;
    }
}

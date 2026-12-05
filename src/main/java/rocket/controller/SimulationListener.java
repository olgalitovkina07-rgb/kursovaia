package rocket.controller;

import rocket.events.StageSeparationEvent;
import rocket.model.RocketState;

public interface SimulationListener {
    void onStateUpdated(RocketState state);
    void onStageSeparated(StageSeparationEvent event);
    void onSimulationFinished(RocketState finalState);
    void onSimulationMessage(String message);
}

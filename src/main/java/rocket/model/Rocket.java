package rocket.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Rocket {
    private final List<RocketStage> stages;
    private double time;
    private double altitude;
    private double velocity;
    private double acceleration;
    private int activeStageIndex;
    private boolean finished;

    public Rocket(List<RocketStage> stages) {
        if (stages == null || stages.size() != 3) {
            throw new IllegalArgumentException("Ракета должна содержать ровно 3 ступени");
        }
        this.stages = new ArrayList<>(stages);
        reset();
    }

    public void reset() {
        for (RocketStage stage : stages) {
            stage.reset();
        }
        time = 0;
        altitude = 0;
        velocity = 0;
        acceleration = 0;
        activeStageIndex = 0;
        finished = false;
    }

    public List<RocketStage> getStages() {
        return Collections.unmodifiableList(stages);
    }

    public RocketStage getActiveStage() {
        if (activeStageIndex < 0 || activeStageIndex >= stages.size()) {
            return null;
        }
        return stages.get(activeStageIndex);
    }

    public int getActiveStageIndex() {
        return activeStageIndex;
    }

    public int getStagesLeft() {
        int count = 0;
        for (RocketStage stage : stages) {
            if (!stage.isSeparated()) {
                count++;
            }
        }
        return count;
    }

    public double getTotalMass() {
        double total = 0;
        for (RocketStage stage : stages) {
            if (!stage.isSeparated()) {
                total += stage.getTotalMass();
            }
        }
        return total;
    }

    public double getTime() { return time; }
    public double getAltitude() { return altitude; }
    public double getVelocity() { return velocity; }
    public double getAcceleration() { return acceleration; }
    public boolean isFinished() { return finished; }

    public void setTime(double time) { this.time = time; }
    public void setAltitude(double altitude) { this.altitude = altitude; }
    public void setVelocity(double velocity) { this.velocity = velocity; }
    public void setAcceleration(double acceleration) { this.acceleration = acceleration; }
    public void setFinished(boolean finished) { this.finished = finished; }

    public void advanceToNextStage() {
        activeStageIndex++;
        if (activeStageIndex >= stages.size()) {
            activeStageIndex = stages.size();
        }
    }

    public boolean hasActiveStage() {
        return activeStageIndex >= 0 && activeStageIndex < stages.size() && !stages.get(activeStageIndex).isSeparated();
    }

    public RocketState snapshot(String lastEvent) {
        RocketStage active = getActiveStage();
        double fuel = active != null ? active.getCurrentFuelMass() : 0;
        int stageNumber = hasActiveStage() ? (activeStageIndex + 1) : -1;
        return new RocketState(time, altitude, velocity, acceleration, getTotalMass(), fuel, stageNumber, getStagesLeft(), finished, lastEvent);
    }
}

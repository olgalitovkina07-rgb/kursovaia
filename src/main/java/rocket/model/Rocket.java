package rocket.model;

import java.util.ArrayList;
import java.util.List;

public class Rocket {
    private final List<RocketStage> stages;
    private final double payloadMass;
    private double time;
    private double altitude;
    private double velocity;
    private double acceleration;
    private int activeStageIndex;
    private boolean finished;

    public Rocket(List<RocketStage> stages) {
        this(stages, 0.0);
    }

    public Rocket(List<RocketStage> stages, double payloadMass) {
        if (stages == null || stages.size() != 3) {
            throw new IllegalArgumentException("Ракета должна содержать ровно 3 ступени");
        }
        if (Double.isNaN(payloadMass) || Double.isInfinite(payloadMass) || payloadMass < 0) {
            throw new IllegalArgumentException("Масса полезной нагрузки должна быть >= 0 кг (сейчас: " + payloadMass + ")");
        }
        this.stages = new ArrayList<>(stages);
        this.payloadMass = payloadMass;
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

    public double getPayloadMass() {
        return payloadMass;
    }

    public double getTotalMass() {
        double total = payloadMass;
        for (RocketStage stage : stages) {
            if (!stage.isSeparated()) {
                total += stage.getTotalMass();
            }
        }
        return total;
    }

    public void validateThrustExceedsWeight(double gravity) {
        double remainingMass = payloadMass;
        for (RocketStage stage : stages) {
            remainingMass += stage.getInitialTotalMass();
        }
        for (RocketStage stage : stages) {
            double weight = remainingMass * gravity;
            if (stage.getThrust() <= weight) {
                throw new IllegalArgumentException(stage.getName()
                        + ": тяга должна быть больше веса оставшейся ракеты. "
                        + "Тяга=" + format(stage.getThrust()) + " Н, вес=" + format(weight)
                        + " Н (оставшаяся масса=" + format(remainingMass) + " кг, g=" + format(gravity) + ")");
            }
            remainingMass -= stage.getInitialTotalMass();
        }
    }

    private static String format(double value) {
        if (Math.abs(value - Math.rint(value)) < 1e-6) {
            return String.format(java.util.Locale.US, "%.0f", value);
        }
        return String.format(java.util.Locale.US, "%.3f", value);
    }

    public double getTime() { return time; }
    public double getAltitude() { return altitude; }
    public double getVelocity() { return velocity; }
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

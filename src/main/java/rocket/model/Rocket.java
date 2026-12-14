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
            throw new IllegalArgumentException("\u0420\u0430\u043a\u0435\u0442\u0430 \u0434\u043e\u043b\u0436\u043d\u0430 \u0441\u043e\u0434\u0435\u0440\u0436\u0430\u0442\u044c \u0440\u043e\u0432\u043d\u043e 3 \u0441\u0442\u0443\u043f\u0435\u043d\u0438");
        }
        if (Double.isNaN(payloadMass) || Double.isInfinite(payloadMass) || payloadMass < 0) {
            throw new IllegalArgumentException("\u041c\u0430\u0441\u0441\u0430 \u043f\u043e\u043b\u0435\u0437\u043d\u043e\u0439 \u043d\u0430\u0433\u0440\u0443\u0437\u043a\u0438 \u0434\u043e\u043b\u0436\u043d\u0430 \u0431\u044b\u0442\u044c >= 0 \u043a\u0433 (\u0441\u0435\u0439\u0447\u0430\u0441: " + payloadMass + ")");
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
        for (int i = 0; i < stages.size(); i++) {
            RocketStage stage = stages.get(i);
            double weight = remainingMass * gravity;
            if (stage.getThrust() <= weight) {
                throw new IllegalArgumentException(stage.getName()
                        + ": \u0442\u044f\u0433\u0430 \u0434\u043e\u043b\u0436\u043d\u0430 \u0431\u044b\u0442\u044c \u0431\u043e\u043b\u044c\u0448\u0435 \u0432\u0435\u0441\u0430 \u043e\u0441\u0442\u0430\u0432\u0448\u0435\u0439\u0441\u044f \u0440\u0430\u043a\u0435\u0442\u044b. "
                        + "\u0422\u044f\u0433\u0430=" + format(stage.getThrust()) + " \u041d, \u0432\u0435\u0441=" + format(weight)
                        + " \u041d (\u043e\u0441\u0442\u0430\u0432\u0448\u0430\u044f\u0441\u044f \u043c\u0430\u0441\u0441\u0430=" + format(remainingMass) + " \u043a\u0433, g=" + format(gravity) + ")");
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

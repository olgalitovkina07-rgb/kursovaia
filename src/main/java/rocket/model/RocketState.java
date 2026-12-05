package rocket.model;

public class RocketState {
    private final double time;
    private final double altitude;
    private final double velocity;
    private final double acceleration;
    private final double totalMass;
    private final double currentStageFuel;
    private final int activeStageIndex;
    private final int stagesLeft;
    private final boolean finished;
    private final String lastEvent;

    public RocketState(double time, double altitude, double velocity, double acceleration,
                       double totalMass, double currentStageFuel, int activeStageIndex,
                       int stagesLeft, boolean finished, String lastEvent) {
        this.time = time;
        this.altitude = altitude;
        this.velocity = velocity;
        this.acceleration = acceleration;
        this.totalMass = totalMass;
        this.currentStageFuel = currentStageFuel;
        this.activeStageIndex = activeStageIndex;
        this.stagesLeft = stagesLeft;
        this.finished = finished;
        this.lastEvent = lastEvent;
    }

    public double getTime() { return time; }
    public double getAltitude() { return altitude; }
    public double getVelocity() { return velocity; }
    public double getAcceleration() { return acceleration; }
    public double getTotalMass() { return totalMass; }
    public double getCurrentStageFuel() { return currentStageFuel; }
    public int getActiveStageIndex() { return activeStageIndex; }
    public int getStagesLeft() { return stagesLeft; }
    public boolean isFinished() { return finished; }
    public String getLastEvent() { return lastEvent; }
}

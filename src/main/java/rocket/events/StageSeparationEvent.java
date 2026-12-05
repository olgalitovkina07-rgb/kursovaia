package rocket.events;

public class StageSeparationEvent {
    private final int stageIndex;
    private final String stageName;
    private final double time;
    private final double altitude;
    private final double velocity;

    public StageSeparationEvent(int stageIndex, String stageName, double time, double altitude, double velocity) {
        this.stageIndex = stageIndex;
        this.stageName = stageName;
        this.time = time;
        this.altitude = altitude;
        this.velocity = velocity;
    }

    public int getStageIndex() { return stageIndex; }
    public String getStageName() { return stageName; }
    public double getTime() { return time; }
    public double getAltitude() { return altitude; }
    public double getVelocity() { return velocity; }
}

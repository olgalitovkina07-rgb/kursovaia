package rocket.model;

public class SimulationParameters {
    public static final double DEFAULT_G = 9.80665;
    public static final double DEFAULT_DT = 0.05;
    public static final double DEFAULT_MAX_TIME = 600.0;
    public static final double DEFAULT_SPECIFIC_IMPULSE = 3000.0;

    private final double gravity;
    private final double timeStep;
    private final double maxTime;
    private final double specificImpulse;

    public SimulationParameters(double gravity, double timeStep, double maxTime) {
        this(gravity, timeStep, maxTime, DEFAULT_SPECIFIC_IMPULSE);
    }

    public SimulationParameters(double gravity, double timeStep, double maxTime, double specificImpulse) {
        if (gravity <= 0 || timeStep <= 0 || maxTime <= 0 || specificImpulse <= 0) {
            throw new IllegalArgumentException("Параметры симуляции должны быть > 0");
        }
        this.gravity = gravity;
        this.timeStep = timeStep;
        this.maxTime = maxTime;
        this.specificImpulse = specificImpulse;
    }

    public static SimulationParameters defaults() {
        return new SimulationParameters(DEFAULT_G, DEFAULT_DT, DEFAULT_MAX_TIME, DEFAULT_SPECIFIC_IMPULSE);
    }

    public double getGravity() {
        return gravity;
    }

    public double getTimeStep() {
        return timeStep;
    }

    public double getMaxTime() {
        return maxTime;
    }

    public double getSpecificImpulse() {
        return specificImpulse;
    }

    /**
     * Расход топлива (кг/с) = тяга (Н) / удельная тяга (Н на 1 кг/с).
     */
    public double fuelMassFlowRate(double thrustNewtons) {
        return thrustNewtons / specificImpulse;
    }
}

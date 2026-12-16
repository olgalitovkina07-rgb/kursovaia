package rocket.model;

public class SimulationParameters {
    public static final double DEFAULT_G = 9.80665;
    public static final double DEFAULT_DT = 0.05;
    public static final double DEFAULT_MAX_TIME = 1000.0;
    public static final double DEFAULT_SPECIFIC_IMPULSE = 3000.0;

    private final double gravity;
    private final double timeStep;
    private final double maxTime;
    private final double specificImpulse;

    public SimulationParameters(double gravity, double timeStep, double maxTime) {
        this(gravity, timeStep, maxTime, DEFAULT_SPECIFIC_IMPULSE);
    }

    public SimulationParameters(double gravity, double timeStep, double maxTime, double specificImpulse) {
        if (gravity <= 0) {
            throw new IllegalArgumentException("g должно быть > 0 м/с² (сейчас: " + gravity + ")");
        }
        if (timeStep <= 0) {
            throw new IllegalArgumentException("Шаг времени dt должен быть > 0 с (сейчас: " + timeStep + ")");
        }
        if (maxTime <= 0) {
            throw new IllegalArgumentException("Максимальное время должно быть > 0 с (сейчас: " + maxTime + ")");
        }
        if (specificImpulse <= 0) {
            throw new IllegalArgumentException("Isp (тяга на 1 кг/с) должен быть > 0 Н (сейчас: " + specificImpulse + ")");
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

    /**
     * Расход топлива (кг/с) = тяга (Н) / показатель тяги (Н на 1 кг/с).
     */
    public double fuelMassFlowRate(double thrustNewtons) {
        return thrustNewtons / specificImpulse;
    }
}


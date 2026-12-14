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
        if (gravity <= 0) {
            throw new IllegalArgumentException("g \u0434\u043e\u043b\u0436\u043d\u0430 \u0431\u044b\u0442\u044c > 0 \u043c/\u0441\u00b2 (\u0441\u0435\u0439\u0447\u0430\u0441: " + gravity + ")");
        }
        if (timeStep <= 0) {
            throw new IllegalArgumentException("\u0428\u0430\u0433 \u0432\u0440\u0435\u043c\u0435\u043d\u0438 dt \u0434\u043e\u043b\u0436\u0435\u043d \u0431\u044b\u0442\u044c > 0 \u0441 (\u0441\u0435\u0439\u0447\u0430\u0441: " + timeStep + ")");
        }
        if (maxTime <= 0) {
            throw new IllegalArgumentException("\u041c\u0430\u043a\u0441\u0438\u043c\u0430\u043b\u044c\u043d\u043e\u0435 \u0432\u0440\u0435\u043c\u044f \u0434\u043e\u043b\u0436\u043d\u043e \u0431\u044b\u0442\u044c > 0 \u0441 (\u0441\u0435\u0439\u0447\u0430\u0441: " + maxTime + ")");
        }
        if (specificImpulse <= 0) {
            throw new IllegalArgumentException("Isp (\u0442\u044f\u0433\u0430 \u043d\u0430 1 \u043a\u0433/\u0441) \u0434\u043e\u043b\u0436\u0435\u043d \u0431\u044b\u0442\u044c > 0 \u041d (\u0441\u0435\u0439\u0447\u0430\u0441: " + specificImpulse + ")");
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
     * \u0420\u0430\u0441\u0445\u043e\u0434 \u0442\u043e\u043f\u043b\u0438\u0432\u0430 (\u043a\u0433/\u0441) = \u0442\u044f\u0433\u0430 (\u041d) / \u043f\u043e\u043a\u0430\u0437\u0430\u0442\u0435\u043b\u044c \u0442\u044f\u0433\u0438 (\u041d \u043d\u0430 1 \u043a\u0433/\u0441).
     */
    public double fuelMassFlowRate(double thrustNewtons) {
        return thrustNewtons / specificImpulse;
    }
}

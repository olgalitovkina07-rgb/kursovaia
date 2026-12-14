package rocket.model;

public class RocketStage {
    private final String name;
    private final double dryMass;
    private final double initialFuelMass;
    private final double thrust;
    private double currentFuelMass;
    private boolean separated;

    public RocketStage(String name, double dryMass, double initialFuelMass, double thrust) {
        if (dryMass <= 0) {
            throw new IllegalArgumentException(name + ": \u0441\u0443\u0445\u0430\u044f \u043c\u0430\u0441\u0441\u0430 \u0434\u043e\u043b\u0436\u043d\u0430 \u0431\u044b\u0442\u044c > 0 \u043a\u0433 (\u0441\u0435\u0439\u0447\u0430\u0441: " + dryMass + ")");
        }
        if (initialFuelMass <= 0) {
            throw new IllegalArgumentException(name + ": \u043c\u0430\u0441\u0441\u0430 \u0442\u043e\u043f\u043b\u0438\u0432\u0430 \u0434\u043e\u043b\u0436\u043d\u0430 \u0431\u044b\u0442\u044c > 0 \u043a\u0433 (\u0441\u0435\u0439\u0447\u0430\u0441: " + initialFuelMass + ")");
        }
        if (thrust <= 0) {
            throw new IllegalArgumentException(name + ": \u0442\u044f\u0433\u0430 \u0434\u043e\u043b\u0436\u043d\u0430 \u0431\u044b\u0442\u044c > 0 \u041d (\u0441\u0435\u0439\u0447\u0430\u0441: " + thrust + ")");
        }
        this.name = name;
        this.dryMass = dryMass;
        this.initialFuelMass = initialFuelMass;
        this.thrust = thrust;
        this.currentFuelMass = initialFuelMass;
        this.separated = false;
    }

    public String getName() {
        return name;
    }

    public double getThrust() {
        return thrust;
    }

    public double getDryMass() {
        return dryMass;
    }

    public double getInitialFuelMass() {
        return initialFuelMass;
    }

    public double getInitialTotalMass() {
        return dryMass + initialFuelMass;
    }

    public double getCurrentFuelMass() {
        return currentFuelMass;
    }

    public boolean isSeparated() {
        return separated;
    }

    public boolean hasFuel() {
        return currentFuelMass > 0;
    }

    public double getTotalMass() {
        return dryMass + currentFuelMass;
    }

    public double consumeFuel(double amountKg) {
        double consumed = Math.min(amountKg, currentFuelMass);
        currentFuelMass -= consumed;
        if (currentFuelMass < 1e-9) {
            currentFuelMass = 0;
        }
        return consumed;
    }

    public void separate() {
        this.separated = true;
        this.currentFuelMass = 0;
    }

    public void reset() {
        this.currentFuelMass = initialFuelMass;
        this.separated = false;
    }
}

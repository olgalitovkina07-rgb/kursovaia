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
            throw new IllegalArgumentException(name + ": сухая масса должна быть > 0 кг (сейчас: " + dryMass + ")");
        }
        if (initialFuelMass <= 0) {
            throw new IllegalArgumentException(name + ": масса топлива должна быть > 0 кг (сейчас: " + initialFuelMass + ")");
        }
        if (thrust <= 0) {
            throw new IllegalArgumentException(name + ": тяга должна быть > 0 Н (сейчас: " + thrust + ")");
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

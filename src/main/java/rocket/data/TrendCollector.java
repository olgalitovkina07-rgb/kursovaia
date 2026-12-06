package rocket.data;

import rocket.model.RocketState;

import java.util.ArrayList;
import java.util.List;

public class TrendCollector {
    public static final int MAX_POINTS = 2000;

    public static class Point {
        public final double t;
        public final double value;
        public Point(double t, double value) {
            this.t = t;
            this.value = value;
        }
    }

    private final List<Point> altitude = new ArrayList<>();
    private final List<Point> velocity = new ArrayList<>();
    private final List<Point> mass = new ArrayList<>();

    public synchronized void add(RocketState state) {
        addSample(state.getTime(), state.getAltitude(), state.getVelocity(), state.getTotalMass());
    }

    public synchronized void addSample(double t, double altitudeValue, double velocityValue, double massValue) {
        addPoint(altitude, t, altitudeValue);
        addPoint(velocity, t, velocityValue);
        addPoint(mass, t, massValue);
    }

    private void addPoint(List<Point> list, double t, double v) {
        list.add(new Point(t, v));
        if (list.size() > MAX_POINTS) {
            int removeCount = list.size() - MAX_POINTS;
            list.subList(0, removeCount).clear();
        }
    }

    public synchronized void clear() {
        altitude.clear();
        velocity.clear();
        mass.clear();
    }

    public synchronized List<Point> getAltitude() { return new ArrayList<>(altitude); }
    public synchronized List<Point> getVelocity() { return new ArrayList<>(velocity); }
    public synchronized List<Point> getMass() { return new ArrayList<>(mass); }
}

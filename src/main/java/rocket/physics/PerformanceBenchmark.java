package rocket.physics;

public final class PerformanceBenchmark {
    private static final int WARMUP = 200_000;
    private static final int ITERATIONS = 5_000_000;

    private PerformanceBenchmark() {
    }

    public static String compareAcceleration() {
        double thrust = 1_500_000;
        double mass = 120_000;
        double gravity = 9.80665;
        double sink = 0;

        for (int i = 0; i < WARMUP; i++) {
            sink += javaAcceleration(thrust, mass, gravity);
            sink += RocketNative.acceleration(thrust, mass, gravity);
        }

        long javaStart = System.nanoTime();
        for (int i = 0; i < ITERATIONS; i++) {
            sink += javaAcceleration(thrust, mass + (i & 7), gravity);
        }
        long javaNs = System.nanoTime() - javaStart;

        long nativeStart = System.nanoTime();
        for (int i = 0; i < ITERATIONS; i++) {
            sink += RocketNative.acceleration(thrust, mass + (i & 7), gravity);
        }
        long nativeNs = System.nanoTime() - nativeStart;

        if (sink == Double.NEGATIVE_INFINITY) {
            return "";
        }

        String mode = RocketNative.isLoaded()
                ? "JNI-\u0431\u0438\u0431\u043b\u0438\u043e\u0442\u0435\u043a\u0430 \u0437\u0430\u0433\u0440\u0443\u0436\u0435\u043d\u0430 (\u043d\u0430\u0442\u0438\u0432\u043d\u044b\u0439 \u0440\u0430\u0441\u0447\u0451\u0442)"
                : "JNI-\u0431\u0438\u0431\u043b\u0438\u043e\u0442\u0435\u043a\u0430 \u043d\u0435 \u0437\u0430\u0433\u0440\u0443\u0436\u0435\u043d\u0430 (\u0438\u0441\u043f\u043e\u043b\u044c\u0437\u043e\u0432\u0430\u043d Java-fallback)";
        return String.format(
                "\u0421\u0440\u0430\u0432\u043d\u0435\u043d\u0438\u0435 \u0443\u0441\u043a\u043e\u0440\u0435\u043d\u0438\u044f (%d \u0438\u0442\u0435\u0440\u0430\u0446\u0438\u0439): Java = %.2f \u043c\u0441, JNI/fallback = %.2f \u043c\u0441. %s",
                ITERATIONS, javaNs / 1_000_000.0, nativeNs / 1_000_000.0, mode);
    }

    private static double javaAcceleration(double thrust, double mass, double gravity) {
        return (thrust - mass * gravity) / mass;
    }
}

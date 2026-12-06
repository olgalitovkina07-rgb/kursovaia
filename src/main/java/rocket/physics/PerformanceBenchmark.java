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
                ? "JNI-библиотека загружена (реальный вызов native)"
                : "JNI-библиотека не найдена (в RocketNative используется Java-fallback)";
        return String.format(
                "Сравнение производительности (%d итераций): Java = %.2f мс, JNI/fallback = %.2f мс. %s",
                ITERATIONS, javaNs / 1_000_000.0, nativeNs / 1_000_000.0, mode);
    }

    private static double javaAcceleration(double thrust, double mass, double gravity) {
        return (thrust - mass * gravity) / mass;
    }
}

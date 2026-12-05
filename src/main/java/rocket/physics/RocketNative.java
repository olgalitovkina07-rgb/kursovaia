package rocket.physics;

public final class RocketNative {
    private static final boolean LOADED;

    static {
        boolean loaded;
        try {
            System.loadLibrary("rocketnative");
            loaded = true;
        } catch (Throwable t) {
            loaded = false;
        }
        LOADED = loaded;
    }

    private RocketNative() {
    }

    public static boolean isLoaded() {
        return LOADED;
    }

    public static double acceleration(double thrust, double mass, double gravity) {
        if (LOADED) {
            try {
                return nativeAcceleration(thrust, mass, gravity);
            } catch (Throwable t) {
                return (thrust - mass * gravity) / mass;
            }
        }
        return (thrust - mass * gravity) / mass;
    }

    private static native double nativeAcceleration(double thrust, double mass, double gravity);
}

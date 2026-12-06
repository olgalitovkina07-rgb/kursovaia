package rocket.physics;

import java.nio.file.Files;
import java.nio.file.Path;

public final class RocketNative {
    private static final boolean LOADED;
    private static final String LOAD_ERROR;

    static {
        boolean loaded = false;
        String error = null;
        try {
            System.loadLibrary("rocketnative");
            loaded = true;
        } catch (Throwable t) {
            error = t.getClass().getSimpleName() + ": " + t.getMessage();
            Path local = Path.of("native", "win-x64", "rocketnative.dll").toAbsolutePath().normalize();
            if (Files.exists(local)) {
                try {
                    System.load(local.toString());
                    loaded = true;
                    error = null;
                } catch (Throwable t2) {
                    error = t2.getClass().getSimpleName() + ": " + t2.getMessage();
                }
            }
        }
        LOADED = loaded;
        LOAD_ERROR = error;
    }

    private RocketNative() {
    }

    public static boolean isLoaded() {
        return LOADED;
    }

    public static String getLoadError() {
        return LOAD_ERROR;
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

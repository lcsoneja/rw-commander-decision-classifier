package rwcommander;

import io.github.rwx.mod.api.Api;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Reflection bridge from the Java mod core to the Kotlin/Compose HUD
 * (rwcommander.CommanderHud). Keeping this reflective means the mod still builds and
 * runs if the Compose-compiled HUD classes are absent.
 */
final class HudBridge {
    private static final String HUD_CLASS = "rwcommander.CommanderHud";
    private static Method registerMethod;
    private static Method unregisterMethod;
    private static Method updateMethod;
    private static Method toggleMethod;
    private static Method zoomInMethod;
    private static Method zoomOutMethod;
    private static Method resetMethod;
    private static Method setAllowedMethod;
    private static boolean resolved = false;

    private HudBridge() {
    }

    private static synchronized boolean resolve() {
        if (resolved) return registerMethod != null;
        resolved = true;
        try {
            Class<?> c = Class.forName(HUD_CLASS);
            registerMethod = c.getMethod("registerHud", Api.class);
            unregisterMethod = c.getMethod("unregisterHud", Api.class);
            updateMethod = c.getMethod("updateLines", String.class, List.class);
            toggleMethod = c.getMethod("toggleVisible");
            zoomInMethod = c.getMethod("zoomIn");
            zoomOutMethod = c.getMethod("zoomOut");
            resetMethod = c.getMethod("resetPosition");
            setAllowedMethod = c.getMethod("setAllowed", Boolean.TYPE);
        } catch (Throwable t) {
            registerMethod = null;
        }
        return registerMethod != null;
    }

    static boolean available() {
        return resolve();
    }

    static boolean register(Api api) {
        try {
            if (!resolve()) return false;
            registerMethod.invoke(null, api);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    static void unregister(Api api) {
        try {
            if (resolve() && unregisterMethod != null) unregisterMethod.invoke(null, api);
        } catch (Throwable ignored) {
        }
    }

    static void update(String title, List<String> lines) {
        try {
            if (resolve() && updateMethod != null) updateMethod.invoke(null, title, lines);
        } catch (Throwable ignored) {
        }
    }

    static void toggleVisible() {
        try {
            if (resolve() && toggleMethod != null) toggleMethod.invoke(null);
        } catch (Throwable ignored) {
        }
    }

    static void zoomIn() {
        try {
            if (resolve() && zoomInMethod != null) zoomInMethod.invoke(null);
        } catch (Throwable ignored) {
        }
    }

    static void zoomOut() {
        try {
            if (resolve() && zoomOutMethod != null) zoomOutMethod.invoke(null);
        } catch (Throwable ignored) {
        }
    }

    static void resetPosition() {
        try {
            if (resolve() && resetMethod != null) resetMethod.invoke(null);
        } catch (Throwable ignored) {
        }
    }

    static void setAllowed(boolean allowed) {
        try {
            if (resolve() && setAllowedMethod != null) setAllowedMethod.invoke(null, allowed);
        } catch (Throwable ignored) {
        }
    }
}

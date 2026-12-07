package org.betterx.betterend.client.compat;

import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.function.BooleanSupplier;

public final class IrisCompat {
    private static final boolean IRIS_LOADED = ModList.get().isLoaded("oculus") || ModList.get().isLoaded("iris");

    /**
     * Resolved on first use, then reused every frame. Looking the API up by reflection each frame
     * (and throwing when a class is missing) was a measurable per-frame cost with shaders installed.
     */
    private static BooleanSupplier packInUseCheck;

    private IrisCompat() {
    }

    /**
     * Returns true when Iris/Oculus should render sky itself.
     * This avoids conflicts with custom End sky rendering while shader packs are active.
     */
    public static boolean shouldUseShaderSky() {
        if (!IRIS_LOADED) {
            return false;
        }
        BooleanSupplier check = packInUseCheck;
        if (check == null) {
            check = resolvePackInUseCheck();
            packInUseCheck = check;
        }
        return check.getAsBoolean();
    }

    private static BooleanSupplier resolvePackInUseCheck() {
        try {
            Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            Method packInUse = apiClass.getMethod("isShaderPackInUse");
            packInUse.invoke(api); // fall through to the next variant if this one does not work
            return () -> invokeBoolean(packInUse, api);
        } catch (ReflectiveOperationException | LinkageError ignored) {
        }

        try {
            Class<?> irisClass = Class.forName("net.irisshaders.iris.Iris");
            Method quickCheck = irisClass.getMethod("isPackInUseQuick");
            quickCheck.invoke(null);
            return () -> invokeBoolean(quickCheck, null);
        } catch (ReflectiveOperationException | LinkageError ignored) {
        }

        return () -> false;
    }

    private static boolean invokeBoolean(Method method, Object target) {
        try {
            return (boolean) method.invoke(target);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }
}

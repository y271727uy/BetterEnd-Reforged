package org.betterx.betterend.client.compat;

/**
 * Lives outside the mixin package so mixins can use it without carrying inner classes themselves.
 */
public final class DistantHorizonsCompat {
    // Tint getter classes never change, so decide once per class instead of building the name each call.
    private static final ClassValue<Boolean> TINT_GETTER = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return type.getName().contains("distanthorizons");
        }
    };

    private DistantHorizonsCompat() {
    }

    /** Whether this block/tint getter belongs to Distant Horizons' LOD rendering. */
    public static boolean isDistantHorizonsGetter(Object getter) {
        return getter != null && TINT_GETTER.get(getter.getClass());
    }
}

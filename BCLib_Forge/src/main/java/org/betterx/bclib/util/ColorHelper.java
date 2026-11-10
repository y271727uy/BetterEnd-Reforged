package org.betterx.bclib.util;

import net.minecraft.ChatFormatting;
import net.minecraft.util.FastColor;

/**
 * Shared ARGB color operations owned by BCLib.
 *
 * <p>The float array returned here is in ARGB order. The rendering buffer in
 * {@code org.betterx.bclib.util.ColorUtil} deliberately retains its RGBA order.</p>
 */
public class ColorHelper {
    public static final int BLACK = ChatFormatting.BLACK.getColor() | 0xFF000000;
    public static final int DARK_BLUE = ChatFormatting.DARK_BLUE.getColor() | 0xFF000000;
    public static final int DARK_GREEN = ChatFormatting.DARK_GREEN.getColor() | 0xFF000000;
    public static final int DARK_AQUA = ChatFormatting.DARK_AQUA.getColor() | 0xFF000000;
    public static final int DARK_RED = ChatFormatting.DARK_RED.getColor() | 0xFF000000;
    public static final int DARK_PURPLE = ChatFormatting.DARK_PURPLE.getColor() | 0xFF000000;
    public static final int GOLD = ChatFormatting.GOLD.getColor() | 0xFF000000;
    public static final int GRAY = ChatFormatting.GRAY.getColor() | 0xFF000000;
    public static final int DARK_GRAY = ChatFormatting.DARK_GRAY.getColor() | 0xFF000000;
    public static final int BLUE = ChatFormatting.BLUE.getColor() | 0xFF000000;
    public static final int GREEN = ChatFormatting.GREEN.getColor() | 0xFF000000;
    public static final int AQUA = ChatFormatting.AQUA.getColor() | 0xFF000000;
    public static final int RED = ChatFormatting.RED.getColor() | 0xFF000000;
    public static final int LIGHT_PURPLE = ChatFormatting.LIGHT_PURPLE.getColor() | 0xFF000000;
    public static final int YELLOW = ChatFormatting.YELLOW.getColor() | 0xFF000000;
    public static final int WHITE = ChatFormatting.WHITE.getColor() | 0xFF000000;
    public static final int DEFAULT_TEXT = WHITE;

    public static final int SCREEN_BACKGROUND = 0xFF343444;
    public static final int CONTAINER_BACKGROUND = 0x77000000;

    public static int color(int r, int g, int b) {
        return FastColor.ARGB32.color(0xff, r, g, b);
    }

    public static int color(String hex) {
        int r = Integer.parseInt(hex.substring(0, 2), 16);
        int g = Integer.parseInt(hex.substring(2, 4), 16);
        int b = Integer.parseInt(hex.substring(4, 6), 16);
        return color(r, g, b);
    }

    public static int[] toIntARGB(int color) {
        return new int[]{
                FastColor.ARGB32.alpha(color),
                FastColor.ARGB32.red(color),
                FastColor.ARGB32.green(color),
                FastColor.ARGB32.blue(color)
        };
    }

    public static float[] toFloatArray(int color) {
        return new float[]{
                ((float) FastColor.ARGB32.alpha(color) / 0xFF),
                ((float) FastColor.ARGB32.red(color) / 0xFF),
                ((float) FastColor.ARGB32.green(color) / 0xFF),
                ((float) FastColor.ARGB32.blue(color) / 0xFF)
        };
    }

    public static String toRGBHex(int color) {
        return "#"
                + Integer.toHexString(FastColor.ARGB32.red(color))
                + Integer.toHexString(FastColor.ARGB32.green(color))
                + Integer.toHexString(FastColor.ARGB32.blue(color));
    }

    public static boolean validHexColor(String hexColor) {
        return decodeHex(hexColor) >= 0;
    }

    /**
     * Parses RGB, ARGB, RRGGBB or AARRGGBB, optionally prefixed with # or 0x.
     * Returns -1 for invalid input; opaque white also has the int value -1,
     * so use {@link #validHexColor(String)} when validity must be distinguished.
     */
    public static int parseHex(String hexColor) {
        return (int) decodeHex(hexColor);
    }

    // A long keeps all unsigned ARGB values distinct from the invalid sentinel.
    // Read directly from the input to avoid regex, substrings and short-form expansion.
    private static long decodeHex(String hexColor) {
        if (hexColor == null) return -1L;

        int start = hexColor.startsWith("#") ? 1 : 0;
        if (hexColor.startsWith("0x", start)) start += 2;
        int length = hexColor.length() - start;
        boolean shortForm = length == 3 || length == 4;
        if (!shortForm && length != 6 && length != 8) return -1L;

        long color = 0L;
        int shift = shortForm ? 8 : 4;
        for (int i = start; i < hexColor.length(); i++) {
            int digit = Character.digit(hexColor.charAt(i), 16);
            if (digit < 0) return -1L;
            color = (color << shift) | (shortForm ? digit * 0x11 : digit);
        }
        return length == 3 || length == 6 ? color | 0xFF000000L : color;
    }

    public static int blendColors(float t, int c1, int c2) {
        int r = (int) (t * FastColor.ARGB32.red(c2) + (1 - t) * FastColor.ARGB32.red(c1));
        int g = (int) (t * FastColor.ARGB32.green(c2) + (1 - t) * FastColor.ARGB32.green(c1));
        int b = (int) (t * FastColor.ARGB32.blue(c2) + (1 - t) * FastColor.ARGB32.blue(c1));
        int a = (int) (t * FastColor.ARGB32.alpha(c2) + (1 - t) * FastColor.ARGB32.alpha(c1));
        return FastColor.ARGB32.color(a, r, g, b);
    }
}

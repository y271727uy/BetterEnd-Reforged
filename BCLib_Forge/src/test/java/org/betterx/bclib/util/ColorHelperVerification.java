package org.betterx.bclib.util;

/** Dependency-free regression checks, run by the verifyColorHelper Gradle task. */
public final class ColorHelperVerification {
    private static int checked;

    public static void main(String[] args) {
        verify("000", 0xFF000000);
        verify("fff", 0xFFFFFFFF);
        verify("123", 0xFF112233);
        verify("8123", 0x88112233);
        verify("0000", 0x00000000);
        verify("112233", 0xFF112233);
        verify("80112233", 0x80112233);
        verify("FFFFFFFF", 0xFFFFFFFF);
        verify("00ABCDEF", 0x00ABCDEF);

        // Exhaust the shorthand input space, comparing to the expanded form.
        for (int value = 0; value <= 0xFFFF; value++) {
            String shortHex = Integer.toHexString(0x10000 | value).substring(1);
            StringBuilder expanded = new StringBuilder(8);
            for (int i = 0; i < shortHex.length(); i++) {
                expanded.append(shortHex.charAt(i)).append(shortHex.charAt(i));
            }
            verify(shortHex, (int) Long.parseLong(expanded.toString(), 16));
            if (value <= 0xFFF) {
                verify(shortHex.substring(1), 0xFF000000 | Integer.parseInt(expanded.substring(2), 16));
            }
        }

        String[] invalid = {null, "", " ", "#", "0x", "12", "12345", "1234567", "123456789",
                "xyz", "gggggg", "12345z", "1234567z", "-ff", "+ff", "ff ff", "##fff", "0x#fff"};
        for (String input : invalid) {
            if (ColorHelper.validHexColor(input)
                    || ColorUtil.validHexColor(input)) {
                throw new AssertionError("Accepted invalid color: " + input);
            }
            if (ColorHelper.parseHex(input) != -1
                    || ColorUtil.parseHex(input) != -1) {
                throw new AssertionError("Changed invalid-color sentinel: " + input);
            }
        }

        int color = 0x80112233;
        int[] argb = ColorHelper.toIntARGB(color);
        if (argb[0] != 0x80 || argb[1] != 0x11 || argb[2] != 0x22 || argb[3] != 0x33) {
            throw new AssertionError("Changed ARGB integer array order");
        }
        float[] argbFloats = ColorHelper.toFloatArray(color);
        float[] rgba = ColorUtil.toFloatArray(color);
        for (int i = 0; i < 4; i++) {
            if (argbFloats[i] != argb[i] / 255.0F
                    || rgba[i] != argbFloats[(i + 1) % 4]) {
                throw new AssertionError("Changed float array order at " + i);
            }
        }
        System.out.println("ColorHelper verification passed: " + checked
                + " valid inputs, " + invalid.length + " invalid inputs and array order.");
    }

    private static void verify(String hex, int expected) {
        String[] variants = {hex, "#" + hex, "0x" + hex};
        for (String input : variants) {
            if (!ColorHelper.validHexColor(input)
                    || !ColorUtil.validHexColor(input)) {
                throw new AssertionError("Rejected valid color: " + input);
            }
            if (ColorHelper.parseHex(input) != expected
                    || ColorUtil.parseHex(input) != expected) {
                throw new AssertionError("Unexpected ARGB result for " + input);
            }
            checked++;
        }
    }
}

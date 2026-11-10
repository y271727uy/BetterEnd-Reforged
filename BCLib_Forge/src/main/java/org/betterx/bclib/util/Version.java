package org.betterx.bclib.util;

import org.betterx.bclib.BCLib;
import org.betterx.bclib.worlds.together.util.Logger;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Immutable version text with a lazily cached numeric representation.
 *
 * <p>The permissive matching and packed RGB representation intentionally retain
 * the former WunderLib behavior. This is not a full semantic-version comparator.</p>
 */
public class Version {
    private static final Logger LOGGER = new Logger(BCLib.MOD_ID);
    private static final Pattern VERSION_PATTERN = Pattern.compile("(\\d+)\\.(\\d+)(\\.(\\d+))?\\D*");

    public interface ModVersionProvider {
        Version getModVersion();

        String getModID();

        default ResourceLocation mk(String key) {
            return new ResourceLocation(getModID(), key);
        }
    }

    public final String version;
    private volatile boolean parsed;
    private int parsedVersion;

    public Version(String version) {
        this.version = "${version}".equals(version) ? "0.0.0" : version;
    }

    public Version(int major, int minor, int patch) {
        this(major + "." + minor + "." + patch);
    }

    private static int toInt(String version) {
        if (version == null || version.isEmpty()) return 0;

        try {
            Matcher matcher = VERSION_PATTERN.matcher(version);
            int major = 0;
            int minor = 0;
            int patch = 0;
            if (matcher.find()) {
                major = Integer.parseInt(matcher.group(1));
                minor = Integer.parseInt(matcher.group(2));
                if (matcher.group(4) != null) patch = Integer.parseInt(matcher.group(4));
            }
            return FastColor.ARGB32.color(0, major, minor, patch);
        } catch (NumberFormatException ex) {
            LOGGER.error("Failed to parse Version '{}'.", version);
            return 0;
        }
    }

    public static int major(int version) {
        return FastColor.ARGB32.red(version);
    }

    public static int minor(int version) {
        return FastColor.ARGB32.green(version);
    }

    public static int patch(int version) {
        return FastColor.ARGB32.blue(version);
    }

    public static Version fromInt(int version) {
        return new Version(major(version), minor(version), patch(version));
    }

    public int toInt() {
        if (!parsed) {
            synchronized (this) {
                if (!parsed) {
                    parsedVersion = toInt(version);
                    parsed = true;
                }
            }
        }
        return parsedVersion;
    }

    public boolean isLargerThan(Version v2) {
        return toInt() > v2.toInt();
    }

    public boolean isLargerOrEqualVersion(Version v2) {
        return toInt() >= v2.toInt();
    }

    public boolean isLargerThan(String v2) {
        return toInt() > toInt(v2);
    }

    public boolean isLargerOrEqualVersion(String v2) {
        return toInt() >= toInt(v2);
    }

    public boolean isLessThan(Version v2) {
        return toInt() < v2.toInt();
    }

    public boolean isLessOrEqualVersion(Version v2) {
        return toInt() <= v2.toInt();
    }

    public boolean isLessThan(String v2) {
        return toInt() < toInt(v2);
    }

    public boolean isLessOrEqualVersion(String v2) {
        return toInt() <= toInt(v2);
    }

    @Override
    public String toString() {
        return version;
    }
}

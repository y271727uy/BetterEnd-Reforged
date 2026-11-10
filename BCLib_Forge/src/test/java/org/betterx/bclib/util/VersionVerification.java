package org.betterx.bclib.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Dependency-free checks for the version format and comparison rules. */
public final class VersionVerification {
    private record Sample(String text, int numeric) {
    }

    public static void main(String[] args) throws Exception {
        Sample[] samples = {
                new Sample(null, 0),
                new Sample("", 0),
                new Sample("${version}", 0),
                new Sample("n/a", 0),
                new Sample("1", 0),
                new Sample("0.0.0", 0),
                new Sample("1.2", 0x010200),
                new Sample("1.2.3", 0x010203),
                new Sample("01.02.03", 0x010203),
                new Sample("v1.2.3-beta+build.4", 0x010203),
                new Sample("1.2-beta", 0x010200),
                new Sample("1.2.3.4", 0x010203),
                new Sample("2.0.0-rc1", 0x020000),
                new Sample("12.34.56", 0x0C2238),
                new Sample("255.255.255", 0xFFFFFF),
                // Preserve the existing packed encoding, including overflowing components.
                new Sample("256.1.2", 0x01000102),
                new Sample("1.256.0", 0x010000)
        };
        int comparisons = 0;
        for (Sample sample : samples) {
            Version current = new Version(sample.text());
            String expectedText = "${version}".equals(sample.text()) ? "0.0.0" : sample.text();
            require(Objects.equals(current.version, expectedText), "current version text");
            require(Objects.equals(current.toString(), expectedText), "current toString");
            for (int repeat = 0; repeat < 10; repeat++) {
                require(current.toInt() == sample.numeric(), "current parse: " + sample.text());
            }
            for (Sample other : samples) {
                Version rhs = new Version(other.text());
                boolean larger = sample.numeric() > other.numeric();
                boolean largerOrEqual = sample.numeric() >= other.numeric();
                boolean less = sample.numeric() < other.numeric();
                boolean lessOrEqual = sample.numeric() <= other.numeric();
                require(current.isLargerThan(rhs) == larger && current.isLargerThan(other.text()) == larger,
                        "current larger comparison");
                require(current.isLargerOrEqualVersion(rhs) == largerOrEqual
                        && current.isLargerOrEqualVersion(other.text()) == largerOrEqual, "current >= comparison");
                require(current.isLessThan(rhs) == less && current.isLessThan(other.text()) == less,
                        "current less comparison");
                require(current.isLessOrEqualVersion(rhs) == lessOrEqual
                        && current.isLessOrEqualVersion(other.text()) == lessOrEqual, "current <= comparison");
                comparisons += 8;
            }
        }

        for (int component = 0; component <= 255; component++) {
            for (int shift = 0; shift <= 16; shift += 8) {
                int packed = component << shift;
                require(Version.fromInt(packed).toInt() == packed, "current integer round trip");
            }
        }
        require(Version.fromInt(0x80ABCDEF).toInt() == 0xABCDEF, "ignored high byte");
        require(new Version(1, 2, 3).toString().equals("1.2.3"), "numeric constructor");
        require(new Version("999999999999.1.2").toInt() == 0, "overflow fallback");

        Version concurrent = new Version("12.34.56");
        ExecutorService executor = Executors.newFixedThreadPool(4);
        try {
            List<Callable<Boolean>> reads = new ArrayList<>();
            for (int task = 0; task < 32; task++) {
                reads.add(() -> {
                    for (int repeat = 0; repeat < 1000; repeat++) {
                        if (concurrent.toInt() != 0x0C2238) return false;
                    }
                    return true;
                });
            }
            for (Future<Boolean> result : executor.invokeAll(reads)) {
                require(result.get(), "concurrent numeric reads");
            }
        } finally {
            executor.shutdownNow();
        }

        Version overridden = new Version("0.0.0") {
            @Override
            public int toInt() {
                return 0x010000;
            }
        };
        require(overridden.isLargerThan(new Version("0.9.0")), "subclass comparison dispatch");
        Version.ModVersionProvider provider = new Version.ModVersionProvider() {
            @Override
            public Version getModVersion() {
                return new Version("1.2.3");
            }

            @Override
            public String getModID() {
                return "bclib";
            }
        };
        require(provider.getModVersion().toInt() == 0x010203, "provider version");
        require(provider.mk("test").toString().equals("bclib:test"), "provider default method");
        System.out.println("Version verification passed: " + samples.length + " formats, " + comparisons
                + " comparisons, integer round trips and 32000 concurrent reads.");
    }

    private static void require(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}

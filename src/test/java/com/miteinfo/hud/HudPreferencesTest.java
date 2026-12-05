package com.miteinfo.hud;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;

public final class HudPreferencesTest {
    public static void main(String[] args) throws Exception {
        assert HudValues.axisKey(0).equals("z_positive");
        assert HudValues.axisKey(1).equals("x_negative");
        assert HudValues.axisKey(2).equals("z_negative");
        assert HudValues.axisKey(3).equals("x_positive");
        assert HudValues.axisKey(4).equals("z_positive");
        testLargestSampleSelection();

        Path directory = Files.createTempDirectory("mite-hud-test-");
        Path file = directory.resolve("hud.properties");
        try {
            EnumSet<HudPreferences.Option> options = EnumSet.of(
                    HudPreferences.Option.ENABLED, HudPreferences.Option.FPS, HudPreferences.Option.BACKGROUND);
            HudPreferences.save(file, options, 175, HudPreferences.Language.ENGLISH);
            assert HudPreferences.load(file).equals(options);
            assert HudPreferences.loadFontPercent(file) == 175;
            assert HudPreferences.loadLanguage(file) == HudPreferences.Language.ENGLISH;
            assert HudPreferences.normalizeFontPercent(0) == 75;
            assert HudPreferences.normalizeFontPercent(188) == 200;
            assert HudPreferences.normalizeFontPercent(112) == 100;
            Files.writeString(file, "font_percent=999\nlanguage=unknown\n");
            assert HudPreferences.loadFontPercent(file) == 200;
            assert HudPreferences.loadLanguage(file) == HudPreferences.Language.CHINESE;
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(directory);
        }
    }

    private static void testLargestSampleSelection() {
        assertAllAmounts(new long[] {9, 2, 9, 1, 9, 3, 3, 8, 1, 8});
        assertAllAmounts(new long[] {1});
        assertAllAmounts(new long[] {7, 7, 7, 7, 7, 7, 7, 7});

        long[] ascending = new long[100];
        long[] descending = new long[100];
        for (int i = 0; i < ascending.length; i++) {
            ascending[i] = i + 1;
            descending[i] = ascending.length - i;
        }
        assertAllAmounts(ascending);
        assertAllAmounts(descending);

        java.util.Random random = new java.util.Random(0x51A7C0DEL);
        for (int size : new int[] {10, 37, 100, 8192}) {
            long[] sample = new long[size];
            for (int i = 0; i < size; i++) sample[i] = random.nextInt(2500) + 1;
            if (size <= 100) {
                assertAllAmounts(sample);
            } else {
                for (int amount : new int[] {1, (size + 99) / 100, size / 2, size - 1, size}) {
                    assertLargestMatches(sample, amount);
                }
            }
        }
    }

    private static void assertAllAmounts(long[] values) {
        for (int amount = 1; amount <= values.length; amount++) assertLargestMatches(values, amount);
    }

    private static void assertLargestMatches(long[] values, int amount) {
        long[] sorted = values.clone();
        java.util.Arrays.sort(sorted);
        long expected = 0;
        for (int i = sorted.length - amount; i < sorted.length; i++) expected += sorted[i];
        long actual = HudValues.Frames.sumLargest(values.clone(), values.length, amount);
        assert actual == expected : "amount=" + amount + ", expected=" + expected + ", actual=" + actual;
    }
}

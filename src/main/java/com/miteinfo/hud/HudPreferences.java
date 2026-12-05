package com.miteinfo.hud;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Properties;

final class HudPreferences {
    enum Option {
        ENABLED, FPS, LOW, TIME, POSITION, DIRECTION, WEATHER, WEATHER_WINDOW, BIOME, BACKGROUND;

        String key() { return name().toLowerCase(Locale.ROOT); }
    }

    enum Language {
        CHINESE("zh"), ENGLISH("en");

        private final String key;
        Language(String key) { this.key = key; }
        String key() { return key; }
        Language next() { return this == CHINESE ? ENGLISH : CHINESE; }
    }

    static EnumSet<Option> defaults() { return EnumSet.allOf(Option.class); }
    static int defaultFontPercent() { return 100; }
    static Language defaultLanguage() { return Language.CHINESE; }
    static final java.util.List<Integer> FONT_SIZES = java.util.List.of(75, 100, 125, 150, 175, 200);

    static EnumSet<Option> load(Path path) throws IOException {
        EnumSet<Option> result = defaults();
        Properties data = read(path);
        for (Option option : Option.values()) {
            if ("false".equalsIgnoreCase(data.getProperty(option.key()))) result.remove(option);
        }
        return result;
    }

    static int loadFontPercent(Path path) throws IOException {
        String value = read(path).getProperty("font_percent", Integer.toString(defaultFontPercent()));
        try {
            return normalizeFontPercent(Integer.parseInt(value));
        } catch (NumberFormatException malformed) {
            return defaultFontPercent();
        }
    }

    static Language loadLanguage(Path path) throws IOException {
        String value = read(path).getProperty("language", defaultLanguage().key());
        return "en".equalsIgnoreCase(value) ? Language.ENGLISH : Language.CHINESE;
    }

    static int normalizeFontPercent(int value) {
        int clamped = Math.clamp(value, FONT_SIZES.getFirst(), FONT_SIZES.getLast());
        int nearest = FONT_SIZES.getFirst();
        for (int size : FONT_SIZES) if (Math.abs(size - clamped) < Math.abs(nearest - clamped)) nearest = size;
        return nearest;
    }

    private static Properties read(Path path) throws IOException {
        Properties data = new Properties();
        if (Files.notExists(path)) return data;
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            data.load(reader);
        } catch (IllegalArgumentException malformed) {
            throw new IOException("Invalid HUD preferences", malformed);
        }
        return data;
    }

    static void save(Path path, EnumSet<Option> values, int fontPercent, Language language) throws IOException {
        Files.createDirectories(path.getParent());
        Path temp = Files.createTempFile(path.getParent(), "mite-info-hud-", ".tmp");
        try {
            Properties data = new Properties();
            for (Option option : Option.values()) data.setProperty(option.key(), Boolean.toString(values.contains(option)));
            data.setProperty("font_percent", Integer.toString(normalizeFontPercent(fontPercent)));
            data.setProperty("language", language.key());
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                data.store(writer, "MITE Info HUD");
            }
            try {
                Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unavailable) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}

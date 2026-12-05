package com.miteinfo.hud;

import com.mite.content.MiteWeather;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

public final class HudClient implements ClientModInitializer {
    static final Path CONFIG_PATH = Path.of("config", "mite-info-hud.properties");
    private static final String[] DIRECTIONS = {"s", "w", "n", "e"};
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT);
    private static final HudValues.Frames FRAMES = new HudValues.Frames();
    private static final MiteForecast FORECAST = new MiteForecast();
    private static EnumSet<HudPreferences.Option> options = HudPreferences.defaults();
    private static HudPreferences.Language language = HudPreferences.defaultLanguage();
    private static int fontPercent = HudPreferences.defaultFontPercent();
    private static java.util.Map<String, String> strings = java.util.Map.of();
    private static int lastDay = Integer.MIN_VALUE;

    @Override
    public void onInitializeClient() {
        try {
            options = HudPreferences.load(CONFIG_PATH);
            fontPercent = HudPreferences.loadFontPercent(CONFIG_PATH);
            language = HudPreferences.loadLanguage(CONFIG_PATH);
        } catch (IOException failure) {
            System.getLogger(HudClient.class.getName()).log(System.Logger.Level.WARNING,
                    "Could not read HUD preferences; using defaults", failure);
        }
        loadStrings();
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("mite_info_hud", "overlay"), HudClient::render);
    }

    static void setOptions(EnumSet<HudPreferences.Option> updated) {
        options = EnumSet.copyOf(updated);
        if (!options.contains(HudPreferences.Option.ENABLED)) FRAMES.reset();
    }

    static void setPresentation(int updatedFontPercent, HudPreferences.Language updatedLanguage) {
        fontPercent = HudPreferences.normalizeFontPercent(updatedFontPercent);
        language = updatedLanguage;
        loadStrings();
    }

    private static void loadStrings() {
        String file = language == HudPreferences.Language.CHINESE ? "zh_cn" : "en_us";
        String resource = "/assets/mite_info_hud/lang/" + file + ".json";
        try (var input = HudClient.class.getResourceAsStream(resource)) {
            if (input == null) throw new IOException("Missing HUD language resource " + resource);
            java.util.Map<String, String> loaded = new java.util.HashMap<>();
            net.minecraft.locale.Language.loadFromJson(input, loaded::put);
            strings = java.util.Map.copyOf(loaded);
        } catch (IOException failure) {
            System.getLogger(HudClient.class.getName()).log(System.Logger.Level.WARNING,
                    "Could not load HUD language " + file, failure);
            strings = java.util.Map.of();
        }
    }

    private static String tr(String key) { return strings.getOrDefault("mite_info_hud.hud." + key, key); }

    private static void render(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        if (!options.contains(HudPreferences.Option.ENABLED)) return;
        Minecraft client = Minecraft.getInstance();
        ClientLevel level = client.level;
        var player = client.player;
        if (level == null || player == null || client.debugEntries.isOverlayVisible()) {
            FRAMES.reset();
            return;
        }
        long now = System.nanoTime();
        int fps = client.getFps();
        double low = FRAMES.sample(now);
        long worldTicks = level.getOverworldClockTime();
        int day = MiteWeather.dayOfWorld(worldTicks);
        if (day != lastDay || level.dimension() != Level.OVERWORLD) {
            FORECAST.reset();
            lastDay = day;
        }

        java.util.ArrayList<String> lines = new java.util.ArrayList<>();
        if (options.contains(HudPreferences.Option.FPS)) {
            String value = tr("fps").formatted(fps);
            if (options.contains(HudPreferences.Option.LOW) && Double.isFinite(low))
                value += "  " + tr("low").formatted((long) low);
            lines.add(value);
        } else if (options.contains(HudPreferences.Option.LOW) && Double.isFinite(low)) {
            lines.add(tr("low").formatted((long) low));
        }
        if (options.contains(HudPreferences.Option.TIME)) {
            HudValues.Time time = HudValues.Time.fromTicks(worldTicks);
            String clock = CLOCK.format(LocalTime.of(time.hour(), time.minute(), time.second()));
            lines.add(tr("time").formatted(time.day(), clock));
        }
        if (options.contains(HudPreferences.Option.POSITION)) {
            var pos = player.blockPosition();
            lines.add(tr("position").formatted(pos.getX(), pos.getY(), pos.getZ()));
        }
        if (options.contains(HudPreferences.Option.DIRECTION)) {
            int direction = HudValues.direction(player.getYRot());
            lines.add(tr("direction").formatted(tr("direction." + DIRECTIONS[direction]),
                    tr("axis." + HudValues.axisKey(direction))));
        }
        String weather = options.contains(HudPreferences.Option.WEATHER)
                ? tr("weather." + weatherKey(level)) : "";
        if (options.contains(HudPreferences.Option.WEATHER_WINDOW) && level.isRaining()
                && level.dimension() == Level.OVERWORLD) {
            MiteForecast.Window window = FORECAST.current(level, worldTicks);
            if (window != null) {
                String storm = period(window.storm(), "storm");
                String rain = period(window.rain(), "rain");
                if (!storm.isEmpty()) weather += (weather.isEmpty() ? "" : "  ") + storm;
                if (!rain.isEmpty()) weather += (weather.isEmpty() ? "" : "  ") + rain;
            }
        }
        if (!weather.isEmpty()) lines.add(tr("weather.line").formatted(weather));
        if (options.contains(HudPreferences.Option.BIOME)) {
            String biome = level.getBiome(player.blockPosition()).unwrapKey()
                    .map(key -> key.identifier().toString()).orElse("unknown");
            lines.add(tr("biome").formatted(tr("biome." + biome.replace(':', '.'))));
        }

        float scale = fontPercent / 100.0f;
        float line = 10.0f;
        graphics.pose().pushMatrix();
        graphics.pose().scale(scale, scale);
        try {
            for (int index = 0; index < lines.size(); index++) {
                draw(graphics, client, lines.get(index), 3, 3 + index * line, options);
            }
        } finally {
            graphics.pose().popMatrix();
        }
    }

    private static void draw(GuiGraphicsExtractor graphics, Minecraft client, String text, int x, float y,
                             EnumSet<HudPreferences.Option> selected) {
        int drawY = (int) y;
        if (selected.contains(HudPreferences.Option.BACKGROUND)) {
            graphics.fill(x - 1, drawY - 1, x + client.font.width(text) + 2, drawY + 9, 0x70000000);
        }
        graphics.text(client.font, text, x, drawY, 0xFFE6E6E6, true);
    }

    private static String weatherKey(ClientLevel level) {
        if (!level.isRaining()) return "clear";
        return level.isThundering() ? "storm" : "rain";
    }

    private static String period(MiteForecast.Period period, String kind) {
        if (period == null) return "";
        return tr("window." + period.prefix().trim().toLowerCase(Locale.ROOT).replace(' ', '_'))
                .formatted(tr(kind), format(period.start()), format(period.end()));
    }

    private static String format(long tick) {
        HudValues.Time time = HudValues.Time.fromTicks(tick);
        return tr("clock").formatted(time.day(), String.format(Locale.ROOT, "%02d:%02d", time.hour(), time.minute()));
    }
}

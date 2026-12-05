package com.miteinfo.hud;

import com.mite.content.MiteWeather;
import net.minecraft.client.multiplayer.ClientLevel;

import java.util.List;

final class MiteForecast {
    private ClientLevel cachedLevel;
    private long seed;
    private int day;
    private List<MiteWeather.Event> events = List.of();

    void reset() {
        cachedLevel = null;
        events = List.of();
    }

    Window current(ClientLevel level, long ticks) {
        long currentSeed = MiteWeather.getClientWorldCreationTime();
        if (currentSeed == 0) return null;
        int currentDay = MiteWeather.dayOfWorld(ticks);
        if (level != cachedLevel || currentSeed != seed || currentDay != day) {
            // Keep this cache separate from MITE's server/client weather cache.
            events = MiteWeather.addRandomWindAndStorms(MiteWeather.mergeWeatherEvents(
                    MiteWeather.generateWeatherEvents(level, currentDay - 1, currentDay)));
            cachedLevel = level;
            seed = currentSeed;
            day = currentDay;
        }
        return fromEvents(events, ticks);
    }

    static Window fromEvents(List<MiteWeather.Event> events, long ticks) {
        MiteWeather.Event currentRain = null, nextRain = null;
        MiteWeather.Event currentStorm = null, nextStorm = null;
        for (var event : events) {
            if (event.isOccurringAt(ticks)) currentRain = event;
            else if (event.start() > ticks && (nextRain == null || event.start() < nextRain.start())) nextRain = event;
            if (event.hasStorm()) {
                if (event.isStormingAt(ticks)) currentStorm = event;
                else if (event.stormStart() > ticks && (nextStorm == null || event.stormStart() < nextStorm.stormStart())) nextStorm = event;
            }
        }
        return new Window(select(currentRain, nextRain, false),
                select(currentStorm, nextStorm, true));
    }

    private static Period select(MiteWeather.Event current, MiteWeather.Event next,
                                 boolean storm) {
        MiteWeather.Event event = current != null ? current : next;
        if (event == null) return null;
        String prefix = current != null ? "Current " : "Next ";
        return new Period(prefix, storm ? event.stormStart() : event.start(),
                storm ? event.stormEnd() : event.end(), current != null);
    }

    record Period(String prefix, long start, long end, boolean active) {}
    record Window(Period rain, Period storm) {}
}

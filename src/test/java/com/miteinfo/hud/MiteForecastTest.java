package com.miteinfo.hud;

import com.mite.content.MiteWeather;
import java.util.List;

public final class MiteForecastTest {
    public static void main(String[] args) throws Exception {
        var constructor = MiteWeather.Event.class.getDeclaredConstructor(long.class, int.class);
        constructor.setAccessible(true);
        var first = constructor.newInstance(100L, 100);
        first.setStorm(120, 160);
        var next = constructor.newInstance(300L, 100);
        next.setStorm(320, 360);
        var events = List.of(next, first);

        var before = MiteForecast.fromEvents(events, 99);
        assert before.rain().start() == 100 && !before.rain().active();
        assert before.storm().start() == 120 && !before.storm().active();
        var during = MiteForecast.fromEvents(events, 120);
        assert during.rain().active() && during.storm().active();
        var stormEnded = MiteForecast.fromEvents(List.of(first), 160);
        assert stormEnded.rain().active() && stormEnded.storm() == null;
        var between = MiteForecast.fromEvents(events, 200);
        assert between.rain().start() == 300 && !between.rain().active();
        assert between.storm().start() == 320 && !between.storm().active();
        var ended = MiteForecast.fromEvents(events, 400);
        assert ended.rain() == null && ended.storm() == null;
        var empty = MiteForecast.fromEvents(List.of(), 400);
        assert empty.rain() == null && empty.storm() == null;
        System.out.println("MiteForecastTest PASS: current/next/end boundaries, no previous rain or storm");
    }
}

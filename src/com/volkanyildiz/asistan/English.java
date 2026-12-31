package com.volkanyildiz.asistan;

import java.util.Locale;

/** İngilizce temel komutlar. Tanınmayanlar yapay zekâya gider. */
public final class English {
    public enum Type { TIME, DATE, BATTERY, TORCH_ON, TORCH_OFF, CAMERA, WEATHER, LOCATION, STOP, HELP, AI }

    public static Type match(String input) {
        String c = input.toLowerCase(Locale.US).replaceAll("[?!.,]", " ").replaceAll("\\s+", " ").trim();
        if (c.matches("(what time is it|what is the time|what's the time|time)( now)?")) return Type.TIME;
        if (c.matches("(what is|what's) (the |today's )?date( today)?|what day is it( today)?|date")) return Type.DATE;
        if (c.matches(".*\\bbattery( level)?")) return Type.BATTERY;
        if (c.matches("(turn |switch )?(on )?(the )?(flashlight|torch)( on)?")) return Type.TORCH_ON;
        if (c.matches("(turn |switch )?off (the )?(flashlight|torch)|(turn |switch )?(the )?(flashlight|torch) off")) return Type.TORCH_OFF;
        if (c.matches("(open |start )?(the )?camera|take a (photo|picture)")) return Type.CAMERA;
        if (c.matches("((what is|what's|how is|how's) the )?weather( like)?( today)?")) return Type.WEATHER;
        if (c.matches("where am i|my location")) return Type.LOCATION;
        if (c.matches("stop|be quiet")) return Type.STOP;
        if (c.matches("help|what can you do")) return Type.HELP;
        return Type.AI;
    }
}

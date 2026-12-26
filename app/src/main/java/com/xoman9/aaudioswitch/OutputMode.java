package com.xoman9.aaudioswitch;

/** Conservative routing policy. Does not change global Android audio device preferences. */
final class OutputMode {
    static final String PREFS = "output_mode";
    static final String KEY = "mode";
    static final String CAR = "car", BLUETOOTH = "bluetooth", SPEAKER = "speaker", AUTO = "auto", KARAOKE = "karaoke";
    static final String[] MODES = {CAR, BLUETOOTH, SPEAKER, AUTO, KARAOKE};

    static boolean valid(String m) {
        for (String s : MODES) if (s.equals(m)) return true;
        return false;
    }

    /** Returns whether to apply the verified v1.0 media UID gate. */
    static boolean shouldGate(String m, boolean a2dp, boolean speaker, boolean otherOutput) {
        if (BLUETOOTH.equals(m) || AUTO.equals(m) || KARAOKE.equals(m)) return a2dp;
        if (SPEAKER.equals(m)) return speaker && !a2dp && !otherOutput;
        return false; // car, missing or invalid preferences => original AA routing
    }

    static String reason(String m, boolean a2dp, boolean speaker, boolean otherOutput) {
        if (!valid(m)) return "missing/invalid settings";
        if (CAR.equals(m)) return "car mode";
        if (shouldGate(m,a2dp,speaker,otherOutput)) return "media UID gate";
        if (SPEAKER.equals(m)) return "speaker not available or external output connected";
        return "no A2DP output";
    }
}

package com.xoman9.aaudioswitch;

/** Classification is independent of obfuscated classes and testable without Android. */
final class KaraokeFocus {
    static boolean shouldFilter(int uid, int gearheadUid, int usage, int content, int gain) {
        // Only ordinary third-party media/game permanent focus. Speech, Gearhead,
        // notifications, calls and transient requests must continue normally.
        return uid >= 10000 && uid != gearheadUid && (usage == 1 || usage == 14)
                && content != 1 && gain == 1;
    }
}

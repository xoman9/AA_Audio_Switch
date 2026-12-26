package com.xoman9.aaudioswitch;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Pure matching logic. Any unknown or extra rule rejects the mix. */
final class MixRules {
    static final int OTHER = 0, MEDIA = 1, NAV = 2;
    static int classify(int flags, int type, List<Integer> rules, List<Integer> usages) {
        if (flags != 2 || type != 0 || rules.size() != 2 || usages.size() != 2)
            return OTHER;
        if (rules.get(0) != 1 || rules.get(1) != 1) return OTHER;
        Set<Integer> set = new HashSet<>(usages);
        if (set.size() != 2) return OTHER;
        if (set.contains(1) && set.contains(14)) return MEDIA;
        if (set.contains(12) && set.contains(16)) return NAV;
        return OTHER;
    }
}

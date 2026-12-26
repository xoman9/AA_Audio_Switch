package com.xoman9.aaudioswitch;

/** No focus messages are forged; only real HU states that exclude permanent media are considered. */
final class FmCoexistence {
    static boolean huMediaUnavailable(String state) {
        return "AUDIO_FOCUS_STATE_LOSS".equals(state)
                || "AUDIO_FOCUS_STATE_GAIN_TRANSIENT_GUIDANCE_ONLY".equals(state);
    }
    static boolean inboundLoss(String state, boolean unsolicited, boolean forced) {
        return huMediaUnavailable(state) && unsolicited && !forced;
    }
    static boolean outboundGain(String state, int gain) {
        return huMediaUnavailable(state) && gain == 1;
    }
    static boolean recentGrant(long at,long now) {
        return at >= 0 && now >= at && now-at <= 2000;
    }
    static boolean protectedUsage(int usage,int content) {
        return usage==2 || usage==3 || usage==6 || usage==12 || usage==16
                || usage==11 || content==1;
    }
}

package com.xoman9.aaudioswitch;

import android.app.AndroidAppHelper;
import android.app.Application;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.os.SystemClock;
import android.os.Build;
import android.os.Process;
import android.util.Log;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class AAHook implements IXposedHookLoadPackage {
    private static final String TARGET = "com.google.android.projection.gearhead";
    private static final String VERSION = "17.9.664074-release";
    private static final String TAG = "AAAudioSwitch";
    private static final String EXTRA = "com.xoman9.aaudioswitch.change";
    // Weak keys: do not keep a session alive after Gearhead discards it.
    private final WeakHashMap<Object, Change> previous = new WeakHashMap<>();
    private volatile WeakReference<Object> karaokePolicy = new WeakReference<>(null);
    private volatile long lastExternalMediaGrant = -1L;
    private final ThreadLocal<Boolean> fmLossScope = new ThreadLocal<>();

    private static void log(String s) {
        Log.i(TAG, s);
        XposedBridge.log(TAG + ": " + s);
    }

    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) {
        if (!TARGET.equals(p.packageName) || Build.VERSION.SDK_INT != 34) return;
        try {
            Class<?> policy = XposedHelpers.findClass("android.media.audiopolicy.AudioPolicy", null);
            XposedHelpers.findAndHookMethod(AudioManager.class, "registerAudioPolicyStatic",
                    policy, new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam param) {
                    try { prepare(param); }
                    catch (Throwable e) { log("FAIL_OPEN inspect: " + e); }
                }
                @Override protected void afterHookedMethod(MethodHookParam param) {
                    Change c = (Change) param.getObjectExtra(EXTRA);
                    if (c == null) return;
                    if (param.hasThrowable() || !(param.getResult() instanceof Integer)
                            || ((Integer) param.getResult()) != 0) {
                        c.undo();
                        synchronized (previous) { previous.remove(param.args[0]); }
                        if (karaokePolicy.get() == param.args[0]) karaokePolicy = new WeakReference<>(null);
                        log("REGISTER_FAILED restored local criteria");
                    } else {
                        if (c.karaoke) { lastExternalMediaGrant = -1L; karaokePolicy = new WeakReference<>(param.args[0]); log("KARAOKE_GATE_ACTIVE"); }
                        log("REGISTER_OK MEDIA/GAME UID gate=" + Process.myUid());
                    }
                }
            });
            log("HOOK_READY process=" + p.processName);
            installKaraokeHooks(p.classLoader);
        } catch (Throwable e) { log("FAIL_OPEN hook unavailable: " + e); }
    }

    private void prepare(XC_MethodHook.MethodHookParam param) throws Throwable {
        Object policy = param.args[0];
        if (policy == null) return;
        Application app = AndroidAppHelper.currentApplication();
        if (app == null || !TARGET.equals(app.getPackageName())) {
            log("SKIP no Gearhead Application"); return;
        }
        PackageInfo pi = app.getPackageManager().getPackageInfo(TARGET, 0);
        if (!VERSION.equals(pi.versionName)) {
            log("SKIP unsupported Gearhead version=" + pi.versionName); return;
        }
        // A repeated registration of the same object must not retain a stale gate.
        synchronized (previous) {
            if (karaokePolicy.get() == policy) karaokePolicy = new WeakReference<>(null);
            Change old = previous.remove(policy);
            if (old != null) old.undo();
        }
        // Read the module's LSPosed-provided, read-only preference file each time
        // a new policy is registered. No credentials or device identifiers are stored.
        String mode = null;
        try {
            XSharedPreferences prefs = new XSharedPreferences("com.xoman9.aaudioswitch", OutputMode.PREFS);
            prefs.reload();
            mode = prefs.getString(OutputMode.KEY, null);
        } catch (Throwable e) {
            log("PREFS_UNAVAILABLE original AA routing: " + e);
        }
        AudioManager am = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
        boolean a2dp = false, speaker = false, other = false;
        if (am != null) {
            for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                int t = d.getType();
                if (t == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP) a2dp = true;
                else if (t == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER || t == 24) speaker = true;
                // 24: safe built-in speaker. Ignore earpiece, telephony and AA
                // remote submix; all other devices conservatively block speaker mode.
                else if (t != AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
                        && t != AudioDeviceInfo.TYPE_TELEPHONY && t != 25) other = true;
            }
        }
        log("MODE=" + mode + " a2dp=" + a2dp + " speaker=" + speaker + " external=" + other);
        if (!OutputMode.shouldGate(mode,a2dp,speaker,other)) {
            log("SKIP " + OutputMode.reason(mode,a2dp,speaker,other)); return;
        }
        Object config = XposedHelpers.callMethod(policy, "getConfig");
        List<?> mixes = (List<?>) XposedHelpers.callMethod(config, "getMixes");
        if (mixes.size() != 2) { log("SKIP mix count=" + mixes.size()); return; }

        List<Object> media = null;
        int mediaCount = 0, navCount = 0;
        for (Object mix : mixes) {
            int flags = (Integer) XposedHelpers.callMethod(mix, "getRouteFlags");
            int type = (Integer) XposedHelpers.callMethod(mix, "getMixType");
            Object rule = XposedHelpers.callMethod(mix, "getRule");
            @SuppressWarnings("unchecked")
            List<Object> criteria = (List<Object>) XposedHelpers.callMethod(rule, "getCriteria");
            List<Integer> rules = new ArrayList<>(), usages = new ArrayList<>();
            for (Object item : criteria) {
                int code = (Integer) XposedHelpers.callMethod(item, "getRule");
                AudioAttributes attr = (AudioAttributes) XposedHelpers.callMethod(item, "getAudioAttributes");
                rules.add(code);
                usages.add(attr == null ? -1 : attr.getUsage());
            }
            int kind = MixRules.classify(flags, type, rules, usages);
            log("MIX flags=" + flags + " type=" + type + " rules=" + rules + " usages=" + usages);
            if (kind == MixRules.MEDIA) { mediaCount++; media = criteria; }
            if (kind == MixRules.NAV) navCount++;
        }
        if (mediaCount != 1 || navCount != 1 || media == null) {
            log("SKIP policy signature differs"); return;
        }
        // Build a valid framework criterion rather than forge a private class constructor.
        Class<?> builderClass = XposedHelpers.findClass(
                "android.media.audiopolicy.AudioMixingRule$Builder", null);
        Object builder = XposedHelpers.newInstance(builderClass);
        XposedHelpers.callMethod(builder, "addMixRule", 4, Integer.valueOf(Process.myUid()));
        Object gateRule = XposedHelpers.callMethod(builder, "build");
        List<?> gate = (List<?>) XposedHelpers.callMethod(gateRule, "getCriteria");
        if (gate.size() != 1 || (Integer) XposedHelpers.callMethod(gate.get(0), "getRule") != 4
                || (Integer) XposedHelpers.callMethod(gate.get(0), "getIntProp") != Process.myUid()) {
            log("SKIP invalid UID criterion"); return;
        }
        Change change = new Change(media, gate.get(0), OutputMode.KARAOKE.equals(mode));
        // Store rollback information before mutation; never modify another mix.
        param.setObjectExtra(EXTRA, change);
        synchronized (previous) { previous.put(policy, change); }
        try {
            media.add(change.criterion);
            log("PATCH MEDIA/GAME loopback now requires Gearhead UID=" + Process.myUid());
        } catch (Throwable e) {
            change.undo();
            synchronized (previous) { previous.remove(policy); }
            param.setObjectExtra(EXTRA, null);
            throw e;
        }
    }

    /** The APK's two AFM variants contain the same semantic boolean filter.
     *  Filter only an otherwise accepted, external long-duration media event.
     *  Do not alter the wire request or manufacture a focus response. */
    private void installKaraokeHooks(ClassLoader loader) {
        try {
            Class<?> info = XposedHelpers.findClass("com.google.android.gms.car.AudioFocusInfo", loader);
            installFmCoexistenceHooks(loader, info);
            for (String[] spec : new String[][]{{"izc", "e"}, {"roj", "g"}}) {
                try {
                    XposedHelpers.findAndHookMethod(XposedHelpers.findClass(spec[0], loader),
                            spec[1], info, new XC_MethodHook() {
                        @Override protected void afterHookedMethod(MethodHookParam param) {
                            try {
                                if (karaokePolicy.get() == null || param.hasThrowable()
                                        || !Boolean.TRUE.equals(param.getResult())) return;
                                Object event = param.args[0];
                                if (event == null) return;
                                AudioAttributes attr = (AudioAttributes) XposedHelpers.getObjectField(event, "a");
                                if (attr == null) return;
                                int uid = XposedHelpers.getIntField(event, "b");
                                int gain = XposedHelpers.getIntField(event, "e");
                                if (!KaraokeFocus.shouldFilter(uid, Process.myUid(), attr.getUsage(),
                                        attr.getContentType(), gain)) return;
                                Application app = AndroidAppHelper.currentApplication();
                                if (app == null) return;
                                AudioManager am = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
                                if (am == null || am.getMode() != AudioManager.MODE_NORMAL) return;
                                boolean a2dp = false;
                                for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                                    if (d.getType() == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP) a2dp = true;
                                }
                                if (!a2dp) return;
                                param.setResult(false);
                                log("KARAOKE_FILTER external media focus uid=" + uid + " usage=" + attr.getUsage());
                            } catch (Throwable e) { log("KARAOKE_FAIL_OPEN " + e); }
                        }
                    });
                    log("KARAOKE_FOCUS_HOOK_READY " + spec[0] + "." + spec[1]);
                } catch (Throwable e) { log("KARAOKE_HOOK_MISSING " + spec[0] + ": " + e); }
            }
            // Clear our session marker on policy removal. Existing v1.1.0
            // criteria restoration remains handled at the next registration.
            for (String method : new String[]{"unregisterAudioPolicy", "unregisterAudioPolicyAsync",
                    "unregisterAudioPolicyAsyncStatic"}) {
                XposedBridge.hookAllMethods(AudioManager.class, method, new XC_MethodHook() {
                    @Override protected void afterHookedMethod(MethodHookParam p) {
                        if (!p.hasThrowable() && p.args.length > 0 && karaokePolicy.get() == p.args[0])
                            karaokePolicy = new WeakReference<>(null);
                    }
                });
            }
            // Log only real outbound focus request type; never intercept wire messages.
            Class<?> focus = XposedHelpers.findClass("xou", loader);
            for (String[] spec : new String[][]{{"ixf", "l"}, {"qzj", "h"}}) {
                try {
                    XposedHelpers.findAndHookMethod(XposedHelpers.findClass(spec[0], loader),
                            spec[1], focus, int.class, new XC_MethodHook() {
                        @Override protected void beforeHookedMethod(MethodHookParam p) {
                            if (karaokePolicy.get() != null) {
                                Object v = p.args[0];
                                log("KARAOKE_HU_REQUEST " + (v instanceof Enum ? ((Enum<?>)v).name() : "unknown"));
                            }
                        }
                    });
                } catch (Throwable e) { log("KARAOKE_TRACE_UNAVAILABLE " + spec[0]); }
            }
        } catch (Throwable e) { log("KARAOKE_SETUP_FAIL_OPEN " + e); }
    }

    /** Read-only check for a confirmed external media session. Fail open on errors. */
    private boolean localMediaReady() {
        if (karaokePolicy.get() == null) return false;
        Application app = AndroidAppHelper.currentApplication();
        if (app == null) return false;
        AudioManager am = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
        if (am == null || am.getMode() != AudioManager.MODE_NORMAL) return false;
        boolean a2dp = false;
        for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS))
            if (d.getType() == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP) a2dp = true;
        if (!a2dp) return false;
        boolean media = false;
        for (AudioPlaybackConfiguration c : am.getActivePlaybackConfigurations()) {
            AudioAttributes a = c.getAudioAttributes();
            if (a == null) continue;
            int usage = a.getUsage();
            if (FmCoexistence.protectedUsage(usage, a.getContentType())) return false;
            if (usage != AudioAttributes.USAGE_MEDIA && usage != AudioAttributes.USAGE_GAME) continue;
            try {
                int uid = (Integer) XposedHelpers.callMethod(c, "getClientUid");
                if (KaraokeFocus.shouldFilter(uid, Process.myUid(), usage, a.getContentType(), 1))
                    media = true;
            } catch (Throwable ignored) { /* anonymized playback list: use confirmed recent grant */ }
        }
        return media || FmCoexistence.recentGrant(lastExternalMediaGrant, SystemClock.elapsedRealtime());
    }

    // Use the controller's own call-state predicate in addition to AudioManager.
    // ixf exposes a separate voice-session flag. Fail open if reflection fails.
    private boolean controllerProtected(Object controller, String name) {
        Object calls = XposedHelpers.getObjectField(controller, "ixf".equals(name) ? "f" : "e");
        if (Boolean.TRUE.equals(XposedHelpers.callMethod(calls, "b"))) return true;
        return "ixf".equals(name) && XposedHelpers.getBooleanField(controller, "E");
    }

    private static String enumName(Object v) {
        return v instanceof Enum ? ((Enum<?>)v).name() : "";
    }

    private void installFmCoexistenceHooks(ClassLoader loader, Class<?> info) {
        // Record only real successful external media grants. The short-lived marker
        // covers the time between requestAudioFocus and creation of the audio track.
        for (String[] spec : new String[][]{{"izc","c"},{"roj","d"}}) {
            try {
                XposedHelpers.findAndHookMethod(XposedHelpers.findClass(spec[0],loader),
                        spec[1],info,int.class,new XC_MethodHook(){
                    @Override protected void beforeHookedMethod(MethodHookParam p) {
                        try {
                            if (karaokePolicy.get()==null || !Integer.valueOf(1).equals(p.args[1])) return;
                            Object event=p.args[0];
                            AudioAttributes a=(AudioAttributes) XposedHelpers.getObjectField(event,"a");
                            if (a==null) return;
                            if (FmCoexistence.protectedUsage(a.getUsage(),a.getContentType())) {
                                lastExternalMediaGrant=-1L;
                                return;
                            }
                            if(KaraokeFocus.shouldFilter(XposedHelpers.getIntField(event,"b"),Process.myUid(),
                                    a.getUsage(),a.getContentType(),XposedHelpers.getIntField(event,"e")))
                                lastExternalMediaGrant=SystemClock.elapsedRealtime();
                        } catch(Throwable e){log("FM_GRANT_TRACE_FAIL_OPEN "+e);}
                    }
                });
            } catch(Throwable e){log("FM_GRANT_HOOK_MISSING "+spec[0]);}
        }
        // Scope precisely to the synchronous handling of an unsolicited permanent
        // HU LOSS or GUIDANCE_ONLY. Let Gearhead process the real car state and bookkeeping.
        try {
            Class<?> state=XposedHelpers.findClass("xov",loader);
            for(String[] spec:new String[][]{{"ixf","i"},{"qzj","b"}}) {
                try {
                    XposedHelpers.findAndHookMethod(XposedHelpers.findClass(spec[0],loader),spec[1],
                            state,boolean.class,boolean.class,new XC_MethodHook(){
                        @Override protected void beforeHookedMethod(MethodHookParam p) {
                            Boolean old=fmLossScope.get();
                            p.setObjectExtra("fm-loss-old",old);
                            fmLossScope.remove();
                            try {
                                if(karaokePolicy.get()==null)return;
                                String name=enumName(p.args[0]);
                                log("FM_HU_STATE "+name+" unsolicited="+p.args[1]+" forced="+p.args[2]);
                                if(FmCoexistence.inboundLoss(name,Boolean.TRUE.equals(p.args[1]),Boolean.TRUE.equals(p.args[2]))) {
                                    boolean ready = !controllerProtected(p.thisObject,spec[0]) && localMediaReady();
                                    log("FM_INBOUND_GUARD ready="+ready);
                                    if(ready)fmLossScope.set(Boolean.TRUE);
                                }
                            }catch(Throwable e){log("FM_LOSS_TRACE_FAIL_OPEN "+e);}
                        }
                        @Override protected void afterHookedMethod(MethodHookParam p) {
                            Boolean old=(Boolean)p.getObjectExtra("fm-loss-old");
                            if(old==null)fmLossScope.remove();else fmLossScope.set(old);
                        }
                    });
                }catch(Throwable e){log("FM_HU_STATE_HOOK_MISSING "+spec[0]);}
            }
        }catch(Throwable e){log("FM_STATE_HOOK_FAIL_OPEN "+e);}
        // These void methods request Android focus with UNKNOWN attributes; skip
        // ONLY their permanent-focus call arising from the scoped HU LOSS above.
        for(String name:new String[]{"iyz","roi"}) {
            try{
                XposedHelpers.findAndHookMethod(XposedHelpers.findClass(name,loader),"b",int.class,
                        new XC_MethodHook(){
                    @Override protected void beforeHookedMethod(MethodHookParam p){
                        try{
                            if(Boolean.TRUE.equals(fmLossScope.get())&&Integer.valueOf(1).equals(p.args[0])
                                    && localMediaReady()){
                                p.setResult(null);
                                log("FM_KEEP_PHONE_FOCUS "+name);
                            }
                        }catch(Throwable e){log("FM_PHONE_FOCUS_FAIL_OPEN "+e);}
                    }
                });
            }catch(Throwable e){log("FM_PHONE_HOOK_MISSING "+name);}
        }
        // Before the controller queues or sends a new focus request, prevent only
        // permanent focus regain from external media while the HU really has LOSS
        // or GUIDANCE_ONLY. Genuine transient guidance requests remain untouched.
        for(String[] spec:new String[][]{{"ixf","m","h"},{"qzj","i","g"}}) {
            try{
                XposedHelpers.findAndHookMethod(XposedHelpers.findClass(spec[0],loader),spec[1],int.class,
                        new XC_MethodHook(){
                    @Override protected void beforeHookedMethod(MethodHookParam p){
                        try{
                            if(!Integer.valueOf(1).equals(p.args[0])||karaokePolicy.get()==null)return;
                            String carState=enumName(XposedHelpers.getObjectField(p.thisObject,spec[2]));
                            if(FmCoexistence.outboundGain(carState,1)){
                                boolean ready = !controllerProtected(p.thisObject,spec[0]) && localMediaReady();
                                log("FM_OUTBOUND_GUARD state="+carState+" ready="+ready);
                                if(!ready)return;
                                p.setResult(null);
                                log("FM_KEEP_HU_SOURCE "+spec[0]);
                            }
                        }catch(Throwable e){log("FM_GAIN_FAIL_OPEN "+e);}
                    }
                });
            }catch(Throwable e){log("FM_GAIN_HOOK_MISSING "+spec[0]);}
        }
        log("FM_COEXISTENCE_HOOKS_INSTALLED");
    }

    private static final class Change {
        final List<Object> criteria;
        final Object criterion;
        final boolean karaoke;
        Change(List<Object> criteria, Object criterion, boolean karaoke) {
            this.criteria = criteria; this.criterion = criterion; this.karaoke = karaoke;
        }
        void undo() {
            // Match by identity so an unrelated equal rule is never removed.
            for (int i = criteria.size() - 1; i >= 0; i--)
                if (criteria.get(i) == criterion) { criteria.remove(i); break; }
        }
    }
}

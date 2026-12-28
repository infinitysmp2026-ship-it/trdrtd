package dev.pixy.dualclash.client;

import dev.pixy.dualclash.config.DualClashConfig;
import dev.pixy.dualclash.network.DualClashNetworking.State;
import dev.pixy.dualclash.timeline.Choreography;
import dev.pixy.dualclash.timeline.Timeline;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** One shared clock drives both fighters, the camera and effects, so they cannot drift apart. */
public final class ClientFight {
    private static State state;
    public static DualClashConfig config;
    private static Timeline timeline;
    private static int elapsed;
    private static double lastScript;
    private static CameraType previousCamera;
    private static final int HOLD_TICKS = 60;

    static void receive(State s) {
        if (s.elapsed() < 0) { clear(); return; }
        if (state == null || state.attackerId() != s.attackerId() || s.elapsed() == 0) {
            clear();
            config = DualClashConfig.fromJson(s.config());
            timeline = config.timeline();
            elapsed = s.elapsed();
            lastScript = timeline.scriptAt(elapsed);
        } else if (Math.abs(elapsed - s.elapsed()) > 3) {
            elapsed = s.elapsed();
        }
        state = s;
    }

    static void clear() {
        state = null;
        releaseCamera();
        EffectsDirector.clear();
    }

    private static void releaseCamera() {
        if (previousCamera != null) Minecraft.getInstance().options.setCameraType(previousCamera);
        previousCamera = null;
    }

    static void tick(Minecraft mc) {
        if (state == null || mc.level == null || mc.isPaused()) return;
        elapsed++;
        double now = script(0);
        if (cameraActive()) {
            if (previousCamera == null) previousCamera = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else {
            releaseCamera();
        }
        EffectsDirector.tick(mc, lastScript, now);
        lastScript = now;
    }

    public static boolean active() { return state != null; }

    public static boolean cameraActive() {
        return state != null && state.camera() && elapsed < timeline.realLength() + HOLD_TICKS;
    }

    public static double script(float partial) { return timeline.scriptAt(elapsed + partial); }
    public static double seconds(float partial) { return (elapsed + partial) / 20.0; }

    public static boolean isFighter(int id) {
        return state != null && (id == state.attackerId() || id == state.defenderId());
    }

    public static boolean localPlayerLocked() {
        var p = Minecraft.getInstance().player;
        return p != null && isFighter(p.getId());
    }

    public static boolean isAttacker(int id) { return state.attackerId() == id; }
    public static float yaw(boolean attacker) { return attacker ? state.yaw() : state.yaw() + 180; }

    public static float[] pose(boolean attacker, double t) {
        float[] out = new float[Choreography.CHANNELS];
        Choreography.sample(attacker, t, config.knockbackDistance, config.finalKickStrength, out);
        return out;
    }

    /** Arena coordinates (along axis, height, sideways) to world space. */
    public static Vec3 world(double u, double v, double w) {
        double r = Math.toRadians(state.yaw());
        double fx = -Math.sin(r), fz = Math.cos(r);
        return new Vec3(state.x() + fx * u - fz * w, state.y() + v, state.z() + fz * u + fx * w);
    }

    public static Vec3 position(boolean attacker, double t) {
        float[] p = pose(attacker, t);
        return world(p[Choreography.U], p[Choreography.V], attacker ? p[Choreography.S] : -p[Choreography.S]);
    }
}

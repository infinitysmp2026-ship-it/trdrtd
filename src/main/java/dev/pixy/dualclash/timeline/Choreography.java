package dev.pixy.dualclash.timeline;

import java.util.ArrayList;
import java.util.List;

/**
 * All animation data. u = blocks along the fight axis (attacker starts negative),
 * v = height, s = sideways toward the fighter's own right. Angles are degrees.
 */
public final class Choreography {
    public static final int U = 0, V = 1, S = 2, PITCH = 3, SPIN = 4, CROUCH = 5, TWIST = 6, HEAD = 7,
            RAX = 8, RAY = 9, RAZ = 10, LAX = 11, LAY = 12, LAZ = 13, RLX = 14, RLZ = 15, LLX = 16, LLZ = 17;
    public static final int CHANNELS = 18;
    public static final float IMPACT_U = 0.9f;

    private record Key(int t, float[] v, int ease) {}
    private static final int SMOOTH = 0, STRIKE = 1, LINEAR = 2;

    // Reusable body poses: {channel, value, ...}
    private static final float[] IDLE = {RAX, -10, RAZ, 6, LAX, -10, LAZ, -6};
    private static final float[] STANCE = {CROUCH, .45f, PITCH, 6, RAX, -55, RAY, -15, LAX, -70, LAY, 25, RLX, 20, RLZ, 8, LLX, -22, LLZ, -8};
    private static final float[] DASH = {CROUCH, .3f, PITCH, 28, HEAD, -20, RAX, 40, RAZ, 15, LAX, 30, LAZ, -15, RLX, 45, LLX, -45};
    private static final float[] WINDUP = {PITCH, 14, TWIST, 35, RAX, 30, RAZ, 25, LAX, -80, LAY, 20, RLX, 35, LLX, -35};
    private static final float[] PUNCH = {PITCH, 18, TWIST, -28, RAX, -90, RAY, -5, LAX, 25, LAZ, -20, RLX, 38, LLX, -32};
    private static final float[] KICK = {PITCH, -28, HEAD, 20, RAX, 25, RAZ, 45, LAX, -20, LAZ, -55, RLX, -105, LLX, 8};
    private static final float[] BLOCK = {CROUCH, .35f, PITCH, -6, RAX, -100, RAY, -38, LAX, -100, LAY, 38, RLX, 25, RLZ, 8, LLX, -18, LLZ, -8};
    private static final float[] UPPER = {PITCH, -10, TWIST, -30, HEAD, -20, RAX, -150, RAY, -8, LAX, 30, LAZ, -25, RLX, 20, LLX, -15};
    private static final float[] TUCK = {PITCH, -10, RAX, -40, RAZ, 40, LAX, -40, LAZ, -40, RLX, -60, LLX, -35};
    private static final float[] FLYKICK = {PITCH, -42, HEAD, 35, RAX, 30, RAZ, 60, LAX, -30, LAZ, -60, RLX, -88, LLX, 30};
    private static final float[] AIRBORNE = {HEAD, -15, RAX, -150, RAZ, 45, LAX, -140, LAZ, -45, RLX, -40, RLZ, 14, LLX, -15, LLZ, -14};
    private static final float[] DOWN = {PITCH, -90, V, -.63f, RAX, -8, RAZ, 75, LAX, -4, LAZ, -55, RLX, 0, RLZ, 10, LLX, 0, LLZ, -16};
    private static final float[] VICTORY = {PITCH, -4, HEAD, 18, RAX, -172, RAZ, 8, LAX, -8, LAZ, -18, RLZ, 7, LLZ, -7};

    private static final class Track {
        final List<Key> keys = new ArrayList<>();

        Track k(int t, float u, float[] pose, float... extra) { return add(t, u, SMOOTH, pose, extra); }
        Track hit(int t, float u, float[] pose, float... extra) { return add(t, u, STRIKE, pose, extra); }
        Track lin(int t, float u, float[] pose, float... extra) { return add(t, u, LINEAR, pose, extra); }

        private Track add(int t, float u, int ease, float[] pose, float[] extra) {
            float[] v = new float[CHANNELS];
            v[U] = u;
            for (int i = 0; i < pose.length; i += 2) v[(int) pose[i]] = pose[i + 1];
            for (int i = 0; i < extra.length; i += 2) v[(int) extra[i]] = extra[i + 1];
            keys.add(new Key(t, v, ease));
            return this;
        }
    }

    private static final Track ATTACKER = new Track()
        // Scene 1
        .k(0, -1.75f, IDLE).k(18, -1.75f, STANCE).k(38, -1.75f, STANCE, CROUCH, .8f, PITCH, 18)
        .k(48, -1.2f, DASH).k(55, -.85f, WINDUP, S, -.3f).hit(62, -.7f, PUNCH, S, -.3f)
        .k(82, -.7f, PUNCH, S, -.3f).k(100, -1.6f, STANCE).k(120, -1.6f, STANCE)
        // Scene 2: front kick
        .k(138, -1.1f, STANCE).k(152, -.75f, STANCE, RLX, -60, PITCH, -12).hit(162, -.55f, KICK)
        .k(188, -.55f, KICK).k(204, -.9f, STANCE).k(230, -1.2f, STANCE)
        // Scene 3: blocks the uppercut
        .k(280, -1.2f, STANCE).k(298, -1.2f, STANCE, HEAD, 35).k(312, -1.0f, STANCE)
        .hit(322, -.9f, BLOCK).k(345, -1.15f, BLOCK).k(370, -1.3f, STANCE)
        // Scene 4: flying kick
        .k(390, -2.4f, STANCE).k(408, -2.4f, STANCE, CROUCH, 1f)
        .k(420, -1.6f, TUCK, V, 1.2f, SPIN, -15).hit(434, -.75f, FLYKICK, V, 1.5f, S, -.12f, SPIN, 12)
        .k(450, -.75f, FLYKICK, V, 1.5f, S, -.12f, SPIN, 12).k(465, -1.8f, TUCK, V, 0f)
        .k(478, -2.0f, STANCE, CROUCH, 1f).k(510, -2.0f, STANCE)
        // Scene 5: finisher
        .k(530, -2.0f, IDLE).k(540, -1.7f, IDLE, RLX, -25, LLX, 25).k(550, -1.4f, IDLE, RLX, 25, LLX, -25)
        .k(570, -1.3f, STANCE, CROUCH, .9f, TWIST, 25).k(585, -1.3f, STANCE, CROUCH, .9f, TWIST, 25)
        .k(595, -.3f, DASH, SPIN, -25).hit(602, .1f, KICK, V, .35f, PITCH, -40, RLX, -118, SPIN, 15)
        .k(625, .1f, KICK, PITCH, -36, RLX, -112).k(645, .2f, STANCE).k(668, .2f, STANCE)
        .k(690, .2f, VICTORY).k(710, .2f, VICTORY);

    private static final Track DEFENDER = new Track()
        .k(0, 1.75f, IDLE).k(18, 1.75f, STANCE).k(38, 1.75f, STANCE, CROUCH, .8f, PITCH, 18)
        .k(48, 1.2f, DASH).k(55, .85f, WINDUP, S, -.3f).hit(62, .7f, PUNCH, S, -.3f)
        .k(82, .7f, PUNCH, S, -.3f).k(100, 1.6f, STANCE).k(120, 1.6f, STANCE)
        .k(148, 1.0f, STANCE).hit(160, .65f, BLOCK).k(175, .95f, BLOCK, PITCH, -16)
        .k(195, 1.0f, BLOCK).k(210, 1.0f, STANCE).k(230, 1.1f, STANCE)
        // Scene 3: sinks, travels unseen, bursts up
        .k(248, .9f, STANCE, S, .8f).k(262, .9f, STANCE, S, .8f, CROUCH, 1f, PITCH, 30)
        .k(278, .9f, TUCK, V, -2.3f, S, .8f).k(298, .15f, TUCK, V, -2.3f)
        .hit(312, .1f, WINDUP, V, -.1f, CROUCH, .9f).hit(322, .05f, UPPER, V, .35f)
        .k(340, .5f, UPPER, V, .1f).k(352, .9f, STANCE).k(370, 1.3f, STANCE)
        .k(390, 2.4f, STANCE).k(408, 2.4f, STANCE, CROUCH, 1f)
        .k(420, 1.6f, TUCK, V, 1.2f, SPIN, -15).hit(434, .75f, FLYKICK, V, 1.5f, S, -.12f, SPIN, 12)
        .k(450, .75f, FLYKICK, V, 1.5f, S, -.12f, SPIN, 12).k(465, 1.8f, TUCK, V, 0f)
        .k(478, 2.0f, STANCE, CROUCH, 1f).k(510, 2.0f, STANCE)
        .k(560, 1.3f, STANCE).k(590, IMPACT_U, STANCE).k(602, IMPACT_U, STANCE, RAX, -70, LAX, -80)
        // launch, backward flip, land on back, skid
        .lin(610, 2.9f, AIRBORNE, V, 1.5f, PITCH, -90).lin(620, 5.4f, AIRBORNE, V, 2.0f, PITCH, -230)
        .lin(630, 7.7f, AIRBORNE, V, 1.2f, PITCH, -370).hit(640, 9.3f, DOWN, PITCH, -450)
        .k(656, 9.9f, DOWN, PITCH, -450, RLX, -18).k(672, 9.9f, DOWN, PITCH, -450).k(710, 9.9f, DOWN, PITCH, -450);

    /** Fills out[] with the pose at script tick t. knockback is in blocks, strength scales air height. */
    public static void sample(boolean attacker, double t, float knockback, float strength, float[] out) {
        List<Key> keys = (attacker ? ATTACKER : DEFENDER).keys;
        int i = 1;
        while (i < keys.size() - 1 && keys.get(i).t < t) i++;
        Key a = keys.get(i - 1), b = keys.get(i);
        float x = (float) Math.max(0, Math.min(1, (t - a.t) / (double) (b.t - a.t)));
        float e = b.ease == LINEAR ? x : b.ease == STRIKE ? x * x * x : x * x * (3 - 2 * x);
        for (int c = 0; c < CHANNELS; c++) out[c] = a.v[c] + (b.v[c] - a.v[c]) * e;
        if (!attacker && t > 602) {
            out[U] = IMPACT_U + (out[U] - IMPACT_U) * knockback / 9f;
            if (out[V] > 0) out[V] *= strength;
        }
    }

    private Choreography() {}
}

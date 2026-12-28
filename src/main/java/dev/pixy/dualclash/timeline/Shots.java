package dev.pixy.dualclash.timeline;

/** Camera script: {tick, camU, camSide, camHeight, targetU, targetSide, targetHeight, fov}. */
public final class Shots {
    private static final float[][] K = {
        {0, 0, 6.5f, 2.0f, 0, 0, 1.0f, 70},      // wide: facing each other
        {26, 0, 6.0f, 1.8f, 0, 0, 1.0f, 68},
        {44, 2.6f, 1.8f, 1.6f, -1.2f, 0, 1.2f, 62}, // front: attacker winds up
        {60, .2f, 2.6f, 1.45f, 0, 0, 1.3f, 48},    // close-up: fists
        {92, .2f, 2.9f, 1.5f, 0, 0, 1.3f, 50},
        {135, 0, 4.6f, 1.4f, 0, 0, 1.0f, 65},      // side: block
        {200, .4f, 4.2f, 1.3f, .2f, 0, 1.0f, 60},
        {250, -1.2f, 3.6f, 1.2f, .8f, 0, .6f, 66},
        {298, .4f, 3.0f, .35f, -.3f, 0, 1.2f, 70}, // low angle: counter
        {345, .2f, 3.2f, .4f, -.3f, 0, 1.4f, 65},
        {395, 0, 7.0f, 1.3f, 0, 0, 1.3f, 70},
        {430, 0, 4.6f, 1.6f, 0, 0, 2.0f, 58},      // midair: double kick
        {458, .5f, 4.4f, 1.9f, 0, 0, 1.9f, 55},
        {515, -.5f, 6.0f, 1.9f, 0, 0, 1.0f, 68},
        {565, -2.6f, 2.6f, 1.3f, .4f, 0, 1.1f, 60},
        {598, -.2f, 2.7f, 1.2f, .5f, 0, 1.2f, 45}, // close-up: finisher
        {610, 1.0f, 4.5f, 1.8f, 2.0f, 0, 1.4f, 60},
        {635, 4.0f, 9.5f, 2.8f, 5.5f, 0, 1.0f, 70}, // wide: defender flying
        {662, 3.0f, 9.0f, 2.8f, 6.0f, 0, .6f, 70},
        {710, -4.2f, 3.8f, 3.0f, 4.0f, 0, .5f, 66}, // final: victor and defeated
    };

    public static float[] sample(double t) {
        int i = 1;
        while (i < K.length - 1 && K[i][0] < t) i++;
        float[] a = K[i - 1], b = K[i];
        float x = (float) Math.max(0, Math.min(1, (t - a[0]) / (b[0] - a[0])));
        float e = x * x * (3 - 2 * x);
        float[] out = new float[8];
        for (int c = 0; c < 8; c++) out[c] = a[c] + (b[c] - a[c]) * e;
        return out;
    }

    private Shots() {}
}

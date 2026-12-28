package dev.pixy.dualclash.timeline;

/** Maps real ticks to "script ticks". Scene lengths, speed and slow motion all live here. */
public final class Timeline {
    public static final int[] SCENE_START = {0, 120, 230, 370, 510, 710};
    public static final int END = 710;
    public static final int[] SLOW_AT = {62, 162, 322, 434, 602};
    private final double[] real = new double[END + 1];

    public Timeline(double[] sceneSeconds, double speed, double slowFactor, int slowTicks) {
        for (int s = 0; s < 5; s++) {
            int a = SCENE_START[s], b = SCENE_START[s + 1];
            double sum = 0;
            for (int t = a; t < b; t++) sum += weight(t, slowFactor, slowTicks);
            double scale = sceneSeconds[s] * 20.0 / Math.max(0.1, speed) / sum;
            for (int t = a; t < b; t++) real[t + 1] = real[t] + weight(t, slowFactor, slowTicks) * scale;
        }
    }

    private static double weight(int t, double factor, int ticks) {
        for (int s : SLOW_AT) if (t >= s && t < s + ticks) return Math.max(1.0, factor);
        return 1.0;
    }

    public double realLength() { return real[END]; }

    public double scriptAt(double r) {
        if (r <= 0) return 0;
        if (r >= real[END]) return END;
        int lo = 0, hi = END;
        while (hi - lo > 1) {
            int mid = (lo + hi) / 2;
            if (real[mid] <= r) lo = mid; else hi = mid;
        }
        return lo + (r - real[lo]) / (real[hi] - real[lo]);
    }

    public static int sceneAt(double t) {
        int s = 0;
        while (s < 4 && t >= SCENE_START[s + 1]) s++;
        return s + 1;
    }
}

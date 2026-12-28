package dev.pixy.dualclash.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.pixy.dualclash.PixyDualClash;
import dev.pixy.dualclash.timeline.Timeline;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class DualClashConfig {
    public double animationSpeed = 1.0;
    public double[] sceneSeconds = {6, 5.5, 7, 7, 10};
    public double slowMotionFactor = 2.5;
    public int slowMotionTicks = 14;
    public float cameraDistance = 1.0f;
    public float cameraShake = 1.0f;
    public boolean cameraForFighters = true;
    public float shockwaveRadius = 5.0f;
    public float particleIntensity = 1.0f;
    public float knockbackDistance = 9.0f;
    public float finalKickStrength = 1.0f;
    public boolean sounds = true;
    public boolean groundCracks = true;
    public boolean destructiveMode = false;
    public int destructionRadius = 3;
    public boolean autoRestore = true;
    public int restoreDelaySeconds = 30;
    /** Each box: {minX, minY, minZ, maxX, maxY, maxZ}. Never destroyed. */
    public List<int[]> protectedBoxes = new ArrayList<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static DualClashConfig load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("pixydualclash.json");
        try {
            if (Files.exists(path)) {
                DualClashConfig c = GSON.fromJson(Files.readString(path), DualClashConfig.class);
                if (c != null) return c.clamp();
            }
            DualClashConfig c = new DualClashConfig();
            Files.writeString(path, GSON.toJson(c));
            return c;
        } catch (Exception e) {
            PixyDualClash.LOG.error("Bad config, using defaults", e);
            return new DualClashConfig();
        }
    }

    private DualClashConfig clamp() {
        if (sceneSeconds == null || sceneSeconds.length != 5) sceneSeconds = new DualClashConfig().sceneSeconds;
        for (int i = 0; i < 5; i++) sceneSeconds[i] = Math.max(2, Math.min(60, sceneSeconds[i]));
        animationSpeed = Math.max(0.25, Math.min(4, animationSpeed));
        knockbackDistance = Math.max(3, Math.min(20, knockbackDistance));
        finalKickStrength = Math.max(0.3f, Math.min(2, finalKickStrength));
        particleIntensity = Math.max(0, Math.min(3, particleIntensity));
        destructionRadius = Math.max(1, Math.min(6, destructionRadius));
        if (protectedBoxes == null) protectedBoxes = new ArrayList<>();
        return this;
    }

    public Timeline timeline() { return new Timeline(sceneSeconds, animationSpeed, slowMotionFactor, slowMotionTicks); }
    public String toJson() { return GSON.toJson(this); }
    public static DualClashConfig fromJson(String s) { return GSON.fromJson(s, DualClashConfig.class).clamp(); }
}

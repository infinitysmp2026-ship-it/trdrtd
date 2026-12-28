package dev.pixy.dualclash.combat;

import dev.pixy.dualclash.config.DualClashConfig;
import dev.pixy.dualclash.network.DualClashNetworking.State;
import dev.pixy.dualclash.timeline.Choreography;
import dev.pixy.dualclash.timeline.Timeline;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Owns the single active fight. All methods run on the server thread. */
public final class DualClashManager {
    private record Spot(ServerLevel level, Vec3 pos, float yaw, float pitch) {
        static Spot of(ServerPlayer p) { return new Spot(p.level(), p.position(), p.getYRot(), p.getXRot()); }
        void send(ServerPlayer p) {
            p.teleportTo(level, pos.x, pos.y, pos.z, Set.of(), yaw, pitch, true);
            p.setDeltaMovement(Vec3.ZERO);
            p.resetFallDistance();
        }
    }

    private static final class Fight {
        UUID attacker, defender;
        Spot attackerHome, defenderHome, attackerHold, defenderHold;
        Vec3 anchor, axis;
        float yaw;
        int attackerId, defenderId, elapsed;
        boolean impacted, finished;
        Timeline timeline;
        final Set<UUID> audience = new HashSet<>();
    }

    public static DualClashConfig config = new DualClashConfig();
    public static String attackerName, defenderName;
    public static final Set<String> viewers = new HashSet<>();
    private static final EnvironmentEffects environment = new EnvironmentEffects();
    private static Fight fight;
    private static int restoreIn = -1;

    public static boolean isLocked(Player p) {
        return fight != null && (p.getUUID().equals(fight.attacker) || p.getUUID().equals(fight.defender));
    }

    /** Returns null on success, otherwise the reason it could not start. */
    public static String start(MinecraftServer server) {
        if (fight != null) return "A fight is already active. Use /dualclash stop first.";
        if (environment.hasRemovedBlocks()) return "Blocks are still removed. Use /dualclash restore first.";
        if (attackerName == null || defenderName == null) return "Set both an attacker and a defender first.";
        ServerPlayer a = server.getPlayerList().getPlayerByName(attackerName);
        ServerPlayer d = server.getPlayerList().getPlayerByName(defenderName);
        if (a == null) return "Attacker " + attackerName + " is not online.";
        if (d == null) return "Defender " + defenderName + " is not online.";
        if (a == d) return "Attacker and defender must be different players.";
        for (ServerPlayer p : new ServerPlayer[]{a, d}) {
            String n = p.getScoreboardName();
            if (!p.isAlive() || p.isSpectator()) return n + " is dead or in spectator mode.";
            if (!p.onGround() || p.isPassenger() || p.isSleeping()) return n + " must be standing on the ground.";
            if (!ServerPlayNetworking.canSend(p, State.TYPE)) return n + " does not have the mod installed.";
        }
        if (a.level() != d.level()) return "Players are in different dimensions.";
        Vec3 delta = d.position().subtract(a.position());
        if (Math.abs(delta.y) > 0.6) return "Players must be at the same height.";
        double dist = delta.horizontalDistance();
        if (dist < 1 || dist > 16) return "Players must be 1 to 16 blocks apart (face to face).";

        Fight f = new Fight();
        f.axis = new Vec3(delta.x, 0, delta.z).normalize();
        f.anchor = a.position().add(f.axis.scale(1.75));
        String problem = ArenaValidator.check(a.level(), f.anchor, f.axis, config.knockbackDistance);
        if (problem != null) return problem;

        f.yaw = (float) Math.toDegrees(Math.atan2(-f.axis.x, f.axis.z));
        f.attacker = a.getUUID();
        f.defender = d.getUUID();
        f.attackerId = a.getId();
        f.defenderId = d.getId();
        f.attackerHome = Spot.of(a);
        f.defenderHome = Spot.of(d);
        f.attackerHold = new Spot(a.level(), f.anchor.add(f.axis.scale(-1.75)), f.yaw, 0);
        f.defenderHold = new Spot(a.level(), f.anchor.add(f.axis.scale(1.75)), f.yaw + 180, 0);
        f.timeline = config.timeline();
        a.stopUsingItem();
        d.stopUsingItem();
        f.attackerHold.send(a);
        f.defenderHold.send(d);
        fight = f;
        broadcast(server);
        return null;
    }

    private static void broadcast(MinecraftServer server) {
        Fight f = fight;
        String json = config.toJson();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            boolean fighter = isLocked(p);
            boolean viewer = viewers.contains(p.getScoreboardName());
            if (p.level() != f.attackerHold.level || !ServerPlayNetworking.canSend(p, State.TYPE)) continue;
            if (!fighter && !viewer && p.position().distanceTo(f.anchor) > 64) continue;
            f.audience.add(p.getUUID());
            ServerPlayNetworking.send(p, new State(f.attackerId, f.defenderId, f.anchor.x, f.anchor.y, f.anchor.z,
                    f.yaw, f.elapsed, viewer || (fighter && config.cameraForFighters), json));
        }
    }

    public static void tick(MinecraftServer server) {
        if (restoreIn > 0 && --restoreIn == 0) environment.restore();
        Fight f = fight;
        if (f == null) return;
        ServerPlayer a = server.getPlayerList().getPlayer(f.attacker);
        ServerPlayer d = server.getPlayerList().getPlayer(f.defender);
        if (a == null || d == null || !a.isAlive() || !d.isAlive()
                || a.level() != f.attackerHold.level || d.level() != f.attackerHold.level) {
            stop(server);
            return;
        }
        f.elapsed++;
        hold(a, f.attackerHold);
        hold(d, f.defenderHold);
        double t = f.timeline.scriptAt(f.elapsed);
        if (!f.impacted && t >= 602) {
            f.impacted = true;
            Vec3 victor = f.anchor.add(f.axis.scale(0.2));
            Vec3 landing = f.anchor.add(f.axis.scale(Choreography.IMPACT_U + config.knockbackDistance));
            environment.impact(a.level(), f.anchor.add(f.axis.scale(Choreography.IMPACT_U)), config, victor, landing);
        }
        if (!f.finished && f.elapsed >= f.timeline.realLength()) {
            // Move the real players to where they were last drawn, and keep them posed until stop
            f.finished = true;
            float[] pose = new float[Choreography.CHANNELS];
            Choreography.sample(false, Timeline.END, config.knockbackDistance, config.finalKickStrength, pose);
            f.attackerHold = new Spot(a.level(), f.anchor.add(f.axis.scale(0.2)), f.yaw, 0);
            f.defenderHold = new Spot(d.level(), f.anchor.add(f.axis.scale(pose[Choreography.U])), f.yaw + 180, 0);
            f.attackerHold.send(a);
            f.defenderHold.send(d);
        }
        if (f.elapsed % 20 == 0) broadcast(server);
        if (f.impacted && f.elapsed % 100 == 0) environment.refreshCracks();
    }

    private static void hold(ServerPlayer p, Spot spot) {
        if (p.position().distanceToSqr(spot.pos) > 0.04) spot.send(p);
        p.resetFallDistance();
    }

    public static boolean stop(MinecraftServer server) {
        Fight f = fight;
        if (f == null) return false;
        fight = null;
        ServerPlayer a = server.getPlayerList().getPlayer(f.attacker);
        ServerPlayer d = server.getPlayerList().getPlayer(f.defender);
        if (a != null && a.isAlive()) f.attackerHome.send(a);
        if (d != null && d.isAlive()) f.defenderHome.send(d);
        for (UUID id : f.audience) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) ServerPlayNetworking.send(p, State.stop());
        }
        environment.clearCracks();
        if (config.autoRestore && environment.hasRemovedBlocks()) restoreIn = Math.max(1, config.restoreDelaySeconds * 20);
        return true;
    }

    public static void restore() { restoreIn = -1; environment.restore(); }

    public static void shutdown(MinecraftServer server) {
        stop(server);
        restore();
        attackerName = defenderName = null;
        viewers.clear();
    }

    public static String status() {
        String s = "Attacker: " + attackerName + " | Defender: " + defenderName + " | Viewers: " + viewers;
        if (fight == null) return s + " | Idle";
        if (fight.finished) return s + " | Finished (holding final pose)";
        return s + " | Scene " + Timeline.sceneAt(fight.timeline.scriptAt(fight.elapsed)) + " of 5";
    }
}

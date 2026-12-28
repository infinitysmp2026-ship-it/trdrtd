package dev.pixy.dualclash.client;

import dev.pixy.dualclash.timeline.Choreography;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class EffectsDirector {
    private static final class Ring {
        Vec3 centre; boolean ground; float size; int age;
        Ring(Vec3 c, boolean g, float s) { centre = c; ground = g; size = s; }
    }

    private static final List<Ring> RINGS = new ArrayList<>();
    private static final Random RANDOM = new Random();
    public static float flash, shake;

    static void clear() { RINGS.clear(); flash = shake = 0; }

    static void tick(Minecraft mc, double from, double to) {
        ClientLevel level = mc.level;
        flash *= 0.6f;
        shake *= 0.82f;
        if (crossed(from, to, 38)) sound(level, at(0, 1), "entity.player.attack.sweep", 1, 0.7f);
        if (crossed(from, to, 62)) clash(level, at(0, 1.35), 0.8f, "entity.generic.explode");
        if (crossed(from, to, 162)) { clash(level, at(.2, 1.1), 0.5f, "item.shield.block"); dust(level, at(.8, 0), 20); }
        if (crossed(from, to, 262)) { dust(level, at(.9, 0), 60); sound(level, at(.9, 0), "block.gravel.break", 2, 0.6f); }
        if (crossed(from, to, 300)) dust(level, at(.1, 0), 60);
        if (crossed(from, to, 322)) { clash(level, at(-.4, 1.5), 0.6f, "item.shield.block"); RINGS.add(new Ring(at(0, .1), true, .5f)); }
        if (crossed(from, to, 412)) dust(level, at(0, 0), 25);
        if (crossed(from, to, 434)) { clash(level, at(0, 2.2), 1f, "entity.generic.explode"); dust(level, at(0, 0), 50); }
        if (crossed(from, to, 465)) { dust(level, at(-1.8, 0), 15); dust(level, at(1.8, 0), 15); }
        if (crossed(from, to, 602)) {
            clash(level, at(Choreography.IMPACT_U - .2, 1.4), ClientFight.config.finalKickStrength, "entity.warden.sonic_boom");
            sound(level, at(Choreography.IMPACT_U, 0), "item.mace.smash_ground_heavy", 3, 0.6f);
            RINGS.add(new Ring(at(Choreography.IMPACT_U, .1), true, 1.8f));
            dust(level, at(Choreography.IMPACT_U, 0), 150);
            shake = 2.5f;
        }
        if (crossed(from, to, 640)) {
            Vec3 land = ClientFight.position(false, 640);
            dust(level, land, 60);
            sound(level, land, "entity.generic.big_fall", 2, 0.7f);
            shake = 1f;
        }

        // Trails during dashes, jumps and the knockback flight
        if (within(to, 40, 60) || within(to, 412, 434) || within(to, 586, 640)) {
            for (int i = 0; i < 2; i++) {
                boolean attacker = i == 0;
                if (to > 602 && attacker) continue;
                Vec3 p = ClientFight.position(attacker, to).add(0, 0.9, 0);
                spawn(level, ParticleTypes.POOF, p, Vec3.ZERO);
            }
        }

        float maxRadius = ClientFight.config.shockwaveRadius;
        RINGS.removeIf(r -> {
            r.age++;
            double radius = maxRadius * r.size * (1 - Math.pow(1 - r.age / 10.0, 2));
            int n = Math.round((24 + r.age * 3) * ClientFight.config.particleIntensity);
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n, c = Math.cos(a), s = Math.sin(a);
                // Vertical rings stand across the fight axis
                Vec3 dir = r.ground ? new Vec3(c, 0, s)
                        : ClientFight.world(0, s, c).subtract(ClientFight.world(0, 0, 0));
                spawn(level, r.ground ? ParticleTypes.CLOUD : ParticleTypes.END_ROD,
                        r.centre.add(dir.scale(radius)), dir.scale(0.06));
            }
            return r.age >= 10;
        });
    }

    private static boolean crossed(double from, double to, int t) { return from < t && to >= t; }
    private static boolean within(double t, int a, int b) { return t >= a && t <= b; }
    private static Vec3 at(double u, double v) { return ClientFight.world(u, v, 0); }

    private static void clash(ClientLevel level, Vec3 p, float size, String sound) {
        RINGS.add(new Ring(p, false, 0.6f * size));
        flash = Math.min(1, 0.55f * size + 0.2f);
        shake = size;
        spawn(level, ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFFFFFF), p, Vec3.ZERO);
        spawn(level, ParticleTypes.EXPLOSION, p, Vec3.ZERO);
        for (int i = 0; i < 30 * ClientFight.config.particleIntensity; i++)
            spawn(level, ParticleTypes.CRIT, p, random(0.9));
        sound(level, p, sound, 2, 1.0f);
        sound(level, p, "entity.player.attack.crit", 2, 0.6f);
    }

    /** Dust and flying debris using whatever block is underfoot. */
    private static void dust(ClientLevel level, Vec3 p, int count) {
        BlockState ground = level.getBlockState(BlockPos.containing(p.x, p.y - 0.5, p.z));
        for (int i = 0; i < count * ClientFight.config.particleIntensity; i++) {
            Vec3 pos = p.add((RANDOM.nextDouble() - .5) * 1.8, 0.15, (RANDOM.nextDouble() - .5) * 1.8);
            if (!ground.isAir())
                spawn(level, new BlockParticleOption(ParticleTypes.BLOCK, ground), pos, random(0.5).add(0, 0.5, 0));
            if (i % 4 == 0) spawn(level, ParticleTypes.POOF, pos, random(0.15));
        }
    }

    private static Vec3 random(double s) {
        return new Vec3((RANDOM.nextDouble() - .5) * s, (RANDOM.nextDouble() - .5) * s, (RANDOM.nextDouble() - .5) * s);
    }

    private static void spawn(ClientLevel level, ParticleOptions type, Vec3 p, Vec3 v) {
        if (ClientFight.config.particleIntensity > 0) level.addParticle(type, p.x, p.y, p.z, v.x, v.y, v.z);
    }

    private static void sound(ClientLevel level, Vec3 p, String id, float volume, float pitch) {
        if (!ClientFight.config.sounds) return;
        level.playLocalSound(p.x, p.y, p.z, SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(id)),
                SoundSource.PLAYERS, volume, pitch, false);
    }
}

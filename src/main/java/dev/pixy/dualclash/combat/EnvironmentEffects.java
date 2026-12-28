package dev.pixy.dualclash.combat;

import dev.pixy.dualclash.config.DualClashConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/** Server-side ground damage: vanilla crack overlays (visual) plus optional restorable removal. */
final class EnvironmentEffects {
    private final Map<BlockPos, Integer> cracks = new LinkedHashMap<>();
    private final Map<BlockPos, BlockState> removed = new LinkedHashMap<>();
    private ServerLevel level;

    void impact(ServerLevel world, Vec3 at, DualClashConfig cfg, Vec3... keepClear) {
        level = world;
        Random random = new Random(7);
        BlockPos centre = BlockPos.containing(at.x, at.y - 0.5, at.z);
        if (cfg.groundCracks) {
            // Six jagged lines radiating from the impact
            for (int ray = 0; ray < 6; ray++) {
                double angle = ray * Math.PI / 3 + random.nextDouble() * 0.5;
                for (int r = 0; r <= 5; r++) {
                    BlockPos p = centre.offset((int) Math.round(Math.cos(angle) * r), 0,
                            (int) Math.round(Math.sin(angle) * r));
                    if (!level.getBlockState(p).isAir()) cracks.putIfAbsent(p, Math.max(1, 9 - r));
                }
            }
            refreshCracks();
        }
        if (cfg.destructiveMode) {
            int rad = cfg.destructionRadius;
            for (BlockPos m : BlockPos.betweenClosed(centre.offset(-rad, 0, -rad), centre.offset(rad, 0, rad))) {
                BlockPos p = m.immutable();
                BlockState state = level.getBlockState(p);
                if (p.distSqr(centre) > rad * rad || random.nextFloat() > 0.7f) continue;
                if (state.isAir() || state.hasBlockEntity() || state.getDestroySpeed(level, p) < 0
                        || state.is(Blocks.OBSIDIAN) || isProtected(p, cfg)) continue;
                boolean occupied = false;
                for (Vec3 v : keepClear)
                    if (Math.abs(p.getX() + .5 - v.x) < 1.5 && Math.abs(p.getZ() + .5 - v.z) < 1.5) occupied = true;
                if (occupied) continue;
                removed.put(p, state);
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    private static boolean isProtected(BlockPos p, DualClashConfig cfg) {
        for (int[] b : cfg.protectedBoxes) {
            if (b != null && b.length == 6 && p.getX() >= b[0] && p.getY() >= b[1] && p.getZ() >= b[2]
                    && p.getX() <= b[3] && p.getY() <= b[4] && p.getZ() <= b[5]) return true;
        }
        return false;
    }

    /** Vanilla expires crack overlays, so this is called periodically. */
    void refreshCracks() {
        int id = -9000;
        for (var e : cracks.entrySet()) level.destroyBlockProgress(id--, e.getKey(), e.getValue());
    }

    void clearCracks() {
        int id = -9000;
        for (BlockPos p : cracks.keySet()) level.destroyBlockProgress(id--, p, -1);
        cracks.clear();
    }

    boolean hasRemovedBlocks() { return !removed.isEmpty(); }

    void restore() {
        removed.forEach((p, s) -> level.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        removed.clear();
    }
}

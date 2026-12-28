package dev.pixy.dualclash.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

final class ArenaValidator {
    /** Returns null when the lane is flat and clear, otherwise a message for the admin. */
    static String check(ServerLevel level, Vec3 anchor, Vec3 axis, double knockback) {
        Vec3 right = new Vec3(-axis.z, 0, axis.x);
        for (double u = -3.5; u <= knockback + 3; u += 0.5) {
            for (double w = -1; w <= 1; w += 0.5) {
                BlockPos feet = BlockPos.containing(anchor.add(axis.scale(u)).add(right.scale(w)).add(0, 0.1, 0));
                if (!level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP))
                    return "Arena floor is uneven or missing at " + feet.below().toShortString();
                for (int h = 0; h < 4; h++) {
                    BlockPos p = feet.above(h);
                    if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                            || !level.getFluidState(p).isEmpty())
                        return "Not enough space: something is in the way at " + p.toShortString();
                }
            }
        }
        return null;
    }
}

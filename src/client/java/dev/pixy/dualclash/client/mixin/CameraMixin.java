package dev.pixy.dualclash.client.mixin;

import dev.pixy.dualclash.client.ClientFight;
import dev.pixy.dualclash.client.EffectsDirector;
import dev.pixy.dualclash.timeline.Choreography;
import dev.pixy.dualclash.timeline.Shots;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Shadow protected abstract void setPosition(Vec3 pos);

    @Inject(method = "setup", at = @At("TAIL"))
    private void dualclash$cinematic(Level level, Entity entity, boolean detached, boolean mirrored, float partial,
                                     CallbackInfo ci) {
        if (!ClientFight.cameraActive()) return;
        double t = ClientFight.script(partial);
        float[] k = Shots.sample(t);
        float kb = ClientFight.config.knockbackDistance / 9f;
        // Shots that follow the launched defender stretch with the knockback distance
        double camU = k[1] > Choreography.IMPACT_U && t > 602 ? k[1] * kb : k[1];
        double tgtU = k[4] > Choreography.IMPACT_U && t > 602 ? k[4] * kb : k[4];
        Vec3 target = ClientFight.world(tgtU, k[6], k[5]);
        Vec3 pos = ClientFight.world(camU, k[3], k[2]);
        pos = target.add(pos.subtract(target).scale(ClientFight.config.cameraDistance));
        HitResult hit = level.clip(new ClipContext(target, pos, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
        if (hit.getType() != HitResult.Type.MISS)
            pos = hit.getLocation().add(target.subtract(hit.getLocation()).normalize().scale(0.25));
        Vec3 d = target.subtract(pos);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
        float s = EffectsDirector.shake * ClientFight.config.cameraShake * 1.6f;
        float time = (float) ClientFight.seconds(partial);
        setRotation(yaw + Mth.sin(time * 71) * s, pitch + Mth.sin(time * 93) * s);
        setPosition(pos);
    }
}

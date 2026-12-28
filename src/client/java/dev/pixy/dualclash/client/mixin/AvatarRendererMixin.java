package dev.pixy.dualclash.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.pixy.dualclash.client.ClientFight;
import dev.pixy.dualclash.timeline.Choreography;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
    /** Draws the fighter where the script says, independent of network position updates. */
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL"))
    private void dualclash$place(Avatar entity, AvatarRenderState state, float partial, CallbackInfo ci) {
        if (!ClientFight.active() || !ClientFight.isFighter(entity.getId())) return;
        boolean attacker = ClientFight.isAttacker(entity.getId());
        Vec3 pos = ClientFight.position(attacker, ClientFight.script(partial));
        state.x = pos.x;
        state.y = pos.y;
        state.z = pos.z;
        state.bodyRot = ClientFight.yaw(attacker);
        state.yRot = 0;
        state.xRot = 0;
        state.walkAnimationSpeed = 0;
        state.isCrouching = false;
    }

    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("TAIL"))
    private void dualclash$rotate(AvatarRenderState state, PoseStack stack, float bodyRot, float scale, CallbackInfo ci) {
        if (!ClientFight.active() || !ClientFight.isFighter(state.id)) return;
        float partial = state.ageInTicks - (float) Math.floor(state.ageInTicks);
        float[] p = ClientFight.pose(ClientFight.isAttacker(state.id), ClientFight.script(partial));
        stack.translate(0.0, 0.75, 0.0);
        stack.mulPose(Axis.YP.rotationDegrees(p[Choreography.SPIN]));
        stack.mulPose(Axis.XP.rotationDegrees(-p[Choreography.PITCH]));
        stack.translate(0.0, -0.75, 0.0);
    }
}

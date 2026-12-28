package dev.pixy.dualclash.client.mixin;

import dev.pixy.dualclash.client.ClientFight;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static dev.pixy.dualclash.timeline.Choreography.*;

/** Poses the player model and its armor. Sleeves, jacket, pants and hat are child parts and follow. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void dualclash$pose(HumanoidRenderState state, CallbackInfo ci) {
        if (!(state instanceof AvatarRenderState avatar) || !ClientFight.active() || !ClientFight.isFighter(avatar.id))
            return;
        boolean attacker = ClientFight.isAttacker(avatar.id);
        // ageInTicks has the frame's partial tick as its fraction
        float partial = state.ageInTicks - (float) Math.floor(state.ageInTicks);
        double t = ClientFight.script(partial);
        float[] p = ClientFight.pose(attacker, t);
        float blend = (float) Math.min(1, t / 8.0);
        float breathe = Mth.sin(state.ageInTicks * 0.12f) * 1.5f;
        float c = p[CROUCH], twist = p[TWIST] * Mth.DEG_TO_RAD;

        // Same offsets vanilla uses for sneaking, scaled
        body.xRot = lerp(body.xRot, 28.6f * c, blend);
        body.yRot = lerp(body.yRot, p[TWIST], blend);
        head.y += 4.2f * c;
        body.y += 3.2f * c;
        rightArm.y += 3.2f * c;
        leftArm.y += 3.2f * c;
        rightLeg.z += 4f * c;
        leftLeg.z += 4f * c;
        rightArm.z = Mth.sin(twist) * 5;
        rightArm.x = -Mth.cos(twist) * 5;
        leftArm.z = -Mth.sin(twist) * 5;
        leftArm.x = Mth.cos(twist) * 5;

        head.xRot = lerp(head.xRot, p[HEAD], blend);
        head.yRot *= 1 - blend;
        set(rightArm, p[RAX] + breathe, p[RAY] + p[TWIST], p[RAZ] + breathe, blend);
        set(leftArm, p[LAX] - breathe, p[LAY] + p[TWIST], p[LAZ] - breathe, blend);
        set(rightLeg, p[RLX], 0, p[RLZ], blend);
        set(leftLeg, p[LLX], 0, p[LLZ], blend);
    }

    @org.spongepowered.asm.mixin.Unique
    private static float lerp(float from, float degrees, float a) {
        return Mth.lerp(a, from, degrees * Mth.DEG_TO_RAD);
    }

    @org.spongepowered.asm.mixin.Unique
    private static void set(ModelPart part, float x, float y, float z, float a) {
        part.xRot = lerp(part.xRot, x, a);
        part.yRot = lerp(part.yRot, y, a);
        part.zRot = lerp(part.zRot, z, a);
    }
}

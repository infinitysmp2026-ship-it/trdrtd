package dev.pixy.dualclash.client.mixin;

import dev.pixy.dualclash.client.ClientFight;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fighters are drawn away from their hitbox, so never frustum-cull them. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Inject(method = "shouldRender(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;DDD)Z",
            at = @At("HEAD"), cancellable = true)
    private void dualclash$noCull(Entity e, Frustum f, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (ClientFight.active() && ClientFight.isFighter(e.getId())) cir.setReturnValue(true);
    }
}

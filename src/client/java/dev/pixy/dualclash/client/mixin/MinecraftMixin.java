package dev.pixy.dualclash.client.mixin;

import dev.pixy.dualclash.client.ClientFight;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Swallows action keys for fighters. Chat stays usable so /dualclash stop can be typed. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow @Final public Options options;

    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void dualclash$block(CallbackInfo ci) {
        if (!ClientFight.localPlayerLocked()) return;
        KeyMapping[] blocked = {options.keyAttack, options.keyUse, options.keyDrop, options.keyInventory,
                options.keySwapOffhand, options.keyPickItem, options.keyTogglePerspective};
        for (KeyMapping key : blocked) {
            while (key.consumeClick()) {}
            key.setDown(false);
        }
        for (KeyMapping key : options.keyHotbarSlots) while (key.consumeClick()) {}
    }
}

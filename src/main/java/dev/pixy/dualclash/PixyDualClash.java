package dev.pixy.dualclash;

import dev.pixy.dualclash.combat.DualClashManager;
import dev.pixy.dualclash.command.DualClashCommand;
import dev.pixy.dualclash.config.DualClashConfig;
import dev.pixy.dualclash.network.DualClashNetworking;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PixyDualClash implements ModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("pixydualclash");

    @Override
    public void onInitialize() {
        DualClashManager.config = DualClashConfig.load();
        DualClashNetworking.register();
        DualClashCommand.register();
        ServerTickEvents.END_SERVER_TICK.register(DualClashManager::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(DualClashManager::shutdown);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> server.execute(() -> {
            if (DualClashManager.isLocked(handler.player)) DualClashManager.stop(server);
        }));
        // No damage, attacks or item use involving fighters
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof Player p && DualClashManager.isLocked(p)));
        AttackEntityCallback.EVENT.register((p, w, hand, target, hit) -> guard(p));
        AttackBlockCallback.EVENT.register((p, w, hand, pos, dir) -> guard(p));
        UseItemCallback.EVENT.register((p, w, hand) -> guard(p));
        UseBlockCallback.EVENT.register((p, w, hand, hit) -> guard(p));
        UseEntityCallback.EVENT.register((p, w, hand, target, hit) -> guard(p));
        PlayerBlockBreakEvents.BEFORE.register((w, p, pos, state, be) -> !DualClashManager.isLocked(p));
    }

    private static InteractionResult guard(Player p) {
        return !p.level().isClientSide() && DualClashManager.isLocked(p) ? InteractionResult.FAIL : InteractionResult.PASS;
    }
}

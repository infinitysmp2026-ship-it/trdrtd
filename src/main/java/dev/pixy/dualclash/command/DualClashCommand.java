package dev.pixy.dualclash.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import dev.pixy.dualclash.combat.DualClashManager;
import dev.pixy.dualclash.config.DualClashConfig;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

public final class DualClashCommand {
    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(
            Commands.literal("dualclash")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(name("attacker", n -> DualClashManager.attackerName = n))
                .then(name("defender", n -> DualClashManager.defenderName = n))
                .then(name("viewer", n -> {
                    if (!DualClashManager.viewers.remove(n)) DualClashManager.viewers.add(n);
                }))
                .then(Commands.literal("start").executes(c -> {
                    String error = DualClashManager.start(c.getSource().getServer());
                    return error == null ? reply(c, "Fight started.") : fail(c, error);
                }))
                .then(Commands.literal("stop").executes(c ->
                    DualClashManager.stop(c.getSource().getServer()) ? reply(c, "Stopped and players restored.")
                            : fail(c, "No fight is active.")))
                .then(Commands.literal("restore").executes(c -> {
                    DualClashManager.restore();
                    return reply(c, "Blocks restored.");
                }))
                .then(Commands.literal("reload").executes(c -> {
                    DualClashManager.config = DualClashConfig.load();
                    return reply(c, "Config reloaded (applies to the next fight).");
                }))
                .then(Commands.literal("status").executes(c -> reply(c, DualClashManager.status())))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> name(String key, Consumer<String> setter) {
        return Commands.literal(key).then(Commands.argument("player", StringArgumentType.word())
            .suggests((c, b) -> SharedSuggestionProvider.suggest(c.getSource().getOnlinePlayerNames(), b))
            .executes(c -> {
                String n = StringArgumentType.getString(c, "player");
                if (c.getSource().getServer().getPlayerList().getPlayerByName(n) == null)
                    return fail(c, n + " is not online.");
                setter.accept(n);
                return reply(c, key + ": " + n);
            }));
    }

    private static int reply(CommandContext<CommandSourceStack> c, String msg) {
        c.getSource().sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> c, String msg) {
        c.getSource().sendFailure(Component.literal(msg));
        return 0;
    }
}

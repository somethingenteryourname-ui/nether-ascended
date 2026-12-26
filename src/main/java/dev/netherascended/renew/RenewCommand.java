package dev.netherascended.renew;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.netherascended.NetherAscended;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.io.IOException;
import java.util.function.Predicate;

/** /netherascended rebuild, undo and cancel. */
public final class RenewCommand {
    private RenewCommand() {}

    private static final Predicate<ServerCommandSource> OPERATOR = CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK);

    /** Operators, and the owner of a single player world even with cheats off. */
    static boolean allowed(ServerCommandSource source) {
        if (OPERATOR.test(source)) return true;
        ServerPlayerEntity p = source.getPlayer();
        return p != null && source.getServer().isSingleplayer() && source.getServer().isHost(p.getPlayerConfigEntry());
    }

    private static LiteralArgumentBuilder<ServerCommandSource> word(String s) {
        return CommandManager.literal(s);
    }

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(word("netherascended")
                .then(word("rebuild").requires(RenewCommand::allowed)
                        .executes(c -> say(c.getSource(),
                                "This makes every part of the Nether you have been to new.",
                                "What you built stays: about 8 blocks around every placed block, with chests and everything in them. Tunnels and holes you only dug are gone.",
                                "A backup of the old Nether is saved in your world folder first.",
                                "To go ahead: /netherascended rebuild confirm",
                                "To start over with nothing kept: /netherascended rebuild everything confirm"))
                        .then(word("confirm").executes(c -> plan(c.getSource(), Renewal.REBUILD)))
                        .then(word("everything")
                                .executes(c -> say(c.getSource(), "This also removes everything you built in the Nether.", "To go ahead: /netherascended rebuild everything confirm"))
                                .then(word("confirm").executes(c -> plan(c.getSource(), Renewal.EVERYTHING)))))
                .then(word("undo").requires(RenewCommand::allowed)
                        .executes(c -> say(c.getSource(), "This brings back the Nether from before the rebuild. Anything you did in the Nether since then is lost.", "To go ahead: /netherascended undo confirm"))
                        .then(word("confirm").executes(c -> {
                            if (!Renewal.canUndo()) {
                                c.getSource().sendError(Text.literal("There is no rebuild to undo."));
                                return 0;
                            }
                            return plan(c.getSource(), Renewal.UNDO);
                        })))
                .then(word("cancel").requires(RenewCommand::allowed).executes(c -> {
                    if (Renewal.pending().isEmpty()) {
                        c.getSource().sendError(Text.literal("Nothing is planned."));
                        return 0;
                    }
                    return write(c.getSource(), "") ? say(c.getSource(), "Cancelled. The Nether stays as it is.") : 0;
                }))));
    }

    private static int say(ServerCommandSource source, String... lines) {
        for (int i = 0; i < lines.length; i++) {
            Text t = Text.literal(lines[i]).formatted(i == 0 ? Formatting.GOLD : Formatting.GRAY);
            source.sendFeedback(() -> t, false);
        }
        return Command.SINGLE_SUCCESS;
    }

    private static boolean write(ServerCommandSource source, String what) {
        try {
            Renewal.plan(source.getServer(), what);
            return true;
        } catch (IOException e) {
            NetherAscended.LOGGER.error("Nether Ascended: could not write state.json", e);
            source.sendError(Text.literal("Could not save that: " + e.getMessage()));
            return false;
        }
    }

    private static int plan(ServerCommandSource source, String what) {
        if (!write(source, what)) return 0;
        return say(source, source.getServer().isSingleplayer() ? "Ready. Now save and quit to the title screen, then open this world again." : "Ready. Now restart the server.",
                "It happens while the world opens, so the first loading takes longer. Changed your mind? /netherascended cancel");
    }
}

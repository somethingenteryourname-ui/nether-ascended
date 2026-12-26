package dev.netherascended.world;

import com.mojang.brigadier.Command;
import dev.netherascended.design.Mega;
import dev.netherascended.design.Sites;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** /netherascended lists the nearest mega island of every kind. */
public final class FindCommand {
    private FindCommand() {}

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) ->
                dispatcher.register(CommandManager.literal("netherascended").executes(c -> find(c.getSource()))));
    }

    /** The nearest island of each kind, closest first. */
    public static List<Sites.Site> nearest(double x, double z) {
        Sites.Site[] best = new Sites.Site[Mega.KINDS];
        int ci = Math.floorDiv((int) x, Sites.CELL), cj = Math.floorDiv((int) z, Sites.CELL);
        for (int i = -4; i <= 4; i++) for (int j = -4; j <= 4; j++) {
            Sites.Site s = Sites.cell(ci + i, cj + j);
            Sites.Site o = best[s.type()];
            if (o == null || Math.hypot(s.x() - x, s.z() - z) < Math.hypot(o.x() - x, o.z() - z)) best[s.type()] = s;
        }
        List<Sites.Site> all = new ArrayList<>();
        for (Sites.Site s : best) if (s != null) all.add(s);
        all.sort(Comparator.comparingDouble(s -> Math.hypot(s.x() - x, s.z() - z)));
        return all;
    }

    private static int find(ServerCommandSource source) {
        Vec3d at = source.getPosition();
        double k = source.getWorld().getRegistryKey() == World.NETHER ? 1 : 0.125;
        source.sendFeedback(() -> Text.literal("Nearest mega islands in the Nether:").formatted(Formatting.GOLD), false);
        for (Sites.Site s : nearest(at.x * k, at.z * k)) {
            int far = (int) Math.hypot(s.x() - at.x * k, s.z() - at.z * k);
            source.sendFeedback(() -> Text.literal(Mega.NAMES[s.type()]).formatted(Formatting.RED)
                    .append(Text.literal("  x " + s.x() + ", z " + s.z() + "  (" + far + " blocks)").formatted(Formatting.GRAY)), false);
        }
        return Command.SINGLE_SUCCESS;
    }
}

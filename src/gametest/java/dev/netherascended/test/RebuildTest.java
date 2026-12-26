package dev.netherascended.test;

import dev.netherascended.design.Sites;
import dev.netherascended.world.FindCommand;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.passive.StriderEntity;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestTypes;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static dev.netherascended.test.NetherAscendedClientTest.*;

/** Takes a Nether made by the plain game, with builds in it, and rebuilds it with the command. */
final class RebuildTest {
    private RebuildTest() {}

    static void run(ClientGameTestContext ctx) throws Exception {
        Path vanilla = Path.of(System.getenv("VANILLA_NETHER"));
        check("the plain server made a Nether", Files.isDirectory(vanilla.resolve("region")), vanilla.toString());
        TestWorldSave save;
        try (TestSingleplayerContext sp = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(c -> c.setSeed("20261226")).create()) {
            save = sp.getWorldSave();
        }
        Path world = save.getSaveDirectory(), nether = world.resolve("DIM-1");
        for (String f : new String[]{"region", "entities", "poi"}) {
            wipe(nether.resolve(f));
            Files.createDirectories(nether.resolve(f));
            try (Stream<Path> all = Files.list(vanilla.resolve(f))) {
                for (Path p : all.toList()) Files.copy(p, nether.resolve(f).resolve(p.getFileName().toString()));
            }
        }
        Vec3d eye = new Vec3d(75, 88, 80), base = new Vec3d(45, 73, 45);
        try (TestSingleplayerContext sp = save.open()) {
            sp.getServer().runCommand("gamemode spectator @a");
            view(ctx, sp, "6_before", eye, base);
            state(ctx, sp, "before", false);
            sp.getServer().runCommand("netherascended rebuild");
            sp.getServer().runCommand("netherascended rebuild confirm");
            waitServer(ctx, sp, 20);
        }
        try (TestSingleplayerContext sp = save.open()) {
            waitServer(ctx, sp, 40);
            String where = sp.getServer().computeOnServer(s -> player(s).getEntityWorld().getRegistryKey().getValue().toString());
            check("a player who stood in the old Nether is moved out", where.equals("minecraft:overworld"), where);
            state(ctx, sp, "after", true);
            view(ctx, sp, "6_after", eye, base);
            String odd = ctx.computeOnClient(mc -> {
                int n = 0;
                StringBuilder what = new StringBuilder();
                BlockPos c = mc.player.getBlockPos();
                for (BlockPos p : BlockPos.iterate(c.getX() - 90, 1, c.getZ() - 90, c.getX() + 90, 254, c.getZ() + 90)) {
                    var b = mc.world.getBlockState(p);
                    if (!b.isIn(BlockTags.LEAVES) && !b.isOf(Blocks.WATER) && !b.isOf(Blocks.GRASS_BLOCK) && !b.isOf(Blocks.STONE)) continue;
                    if (n++ < 5) what.append(b).append(" at ").append(p.toShortString()).append("; ");
                }
                return n + " " + what;
            });
            check("nothing from the overworld in the Nether", odd.startsWith("0 "), odd);
            String worlds = sp.getServer().computeOnServer(s -> {
                int n = 0;
                for (ServerWorld w : s.getWorlds()) n += w.getPlayers().size();
                return n + "";
            });
            check("the player is in one world only", worlds.equals("1"), worlds);
            view(ctx, sp, "6_after_inside", new Vec3d(48.5, 73, 42), new Vec3d(43, 72, 47));
            view(ctx, sp, "6_after_roof_build", new Vec3d(120, 140, -30), new Vec3d(95, 128, -55));
            Sites.Site site = FindCommand.nearest(0, 0).get(0);
            mega(ctx, sp, site);
            waitServer(ctx, sp, 100);
            state(ctx, sp, "later", true);
        }
        try (TestSingleplayerContext sp = save.open()) {
            waitServer(ctx, sp, 40);
            state(ctx, sp, "after saving and loading", true);
            sp.getServer().runCommand("netherascended undo confirm");
            waitServer(ctx, sp, 20);
        }
        try (TestSingleplayerContext sp = save.open()) {
            waitServer(ctx, sp, 40);
            state(ctx, sp, "after undo", false);
            view(ctx, sp, "6_undone", eye, base);
        }
    }

    private static void state(ClientGameTestContext ctx, TestSingleplayerContext sp, String when, boolean rebuilt) {
        String r = sp.getServer().computeOnServer(s -> {
            ServerWorld w = nether(s);
            for (int x = 1; x <= 4; x++) for (int z = 1; z <= 4; z++) w.getChunk(x, z);
            int wood = 0, portal = 0, cobble = 0, lone = 0, fresh = 0, all = 0;
            for (BlockPos p : BlockPos.iterate(40, 70, 40, 50, 76, 50)) {
                if (w.getBlockState(p).isOf(Blocks.OAK_PLANKS)) wood++;
                if (w.getBlockState(p).isOf(Blocks.NETHER_PORTAL)) portal++;
            }
            for (BlockPos p : BlockPos.iterate(90, 128, -60, 100, 128, -50)) if (w.getBlockState(p).isOf(Blocks.COBBLESTONE)) cobble++;
            for (BlockPos p : BlockPos.iterate(-101, 71, -100, -98, 75, -100)) if (w.getBlockState(p).isOf(Blocks.NETHER_PORTAL)) lone++;
            for (int x = -250; x < 250; x += 48) for (int z = -250; z < 250; z += 48) {
                all++;
                if (w.getBlockState(new BlockPos(x, 255, z)).isOf(Blocks.BEDROCK)) fresh++;
            }
            int diamonds = 0, ingots = 0;
            if (w.getBlockEntity(new BlockPos(43, 71, 43)) instanceof ChestBlockEntity c) {
                diamonds = c.getStack(0).isOf(Items.DIAMOND) ? c.getStack(0).getCount() : 0;
                ingots = c.getStack(5).isOf(Items.NETHERITE_INGOT) ? c.getStack(5).getCount() : 0;
            }
            PointOfInterestStorage poi = w.getPointOfInterestStorage();
            long known = poi.getInCircle(t -> t.matchesKey(PointOfInterestTypes.NETHER_PORTAL), new BlockPos(47, 72, 47), 24, PointOfInterestStorage.OccupationStatus.ANY).count();
            return "wood=" + wood + " portal=" + portal + " known=" + known + " diamonds=" + diamonds + " ingots=" + ingots + " roof=" + cobble + " lone=" + lone + " new=" + fresh + "/" + all;
        });
        log(when + ": " + r);
        boolean builds = r.contains("portal=6 known=6 diamonds=7 ingots=3 roof=121 ") && !r.startsWith("wood=0 ");
        check("builds are there " + when, builds, r);
        check("the land is " + (rebuilt ? "new " : "old ") + when, rebuilt ? r.contains("lone=0 new=121/121") : r.contains("lone=6 new=0/"), r);
        // entities load a moment after their chunk
        sp.getServer().runCommand("execute in minecraft:the_nether run forceload add 40 40 50 50");
        String e = "";
        for (int i = 0; i < 100; i++) {
            ctx.waitTicks(20);
            e = sp.getServer().computeOnServer(s -> {
                Box b = new Box(30, 60, 30, 60, 90, 60);
                return nether(s).getEntitiesByClass(ItemFrameEntity.class, b, f -> f.getHeldItemStack().isOf(Items.CLOCK)).size() + " item frames, "
                        + nether(s).getEntitiesByClass(StriderEntity.class, b, f -> f.hasCustomName()).size() + " named striders";
            });
            if (e.equals("1 item frames, 1 named striders")) break;
        }
        check("item frame and named animal " + when, e.equals("1 item frames, 1 named striders"), e);
        sp.getServer().runCommand("execute in minecraft:the_nether run forceload remove all");
    }

    private static void wipe(Path dir) throws Exception {
        if (!Files.exists(dir)) return;
        try (Stream<Path> all = Files.walk(dir)) {
            List<Path> list = all.sorted(Comparator.reverseOrder()).toList();
            for (Path p : list) Files.delete(p);
        }
    }
}

package dev.netherascended.test;

import com.mojang.datafixers.util.Pair;
import dev.netherascended.design.B;
import dev.netherascended.design.Mega;
import dev.netherascended.design.Sites;
import dev.netherascended.design.Store;
import dev.netherascended.design.Strongholds;
import dev.netherascended.world.FindCommand;
import dev.netherascended.world.MegaFeature;
import dev.netherascended.world.Palette;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureKeys;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Runs in CI: checks the new Nether in the real game and takes screenshots. */
public class NetherAscendedClientTest implements FabricClientGameTest {
    private static final List<String> RESULTS = new ArrayList<>();

    /** One part per test machine, or everything when run by hand. */
    private static final String PART = System.getenv("NETHER_PART");

    private static boolean part(String name) {
        return PART == null || PART.isEmpty() || PART.equals(name);
    }

    interface Step {
        void run() throws Throwable;
    }

    static void log(String s) {
        System.out.println("NETHERTEST " + s);
    }

    static void check(String name, boolean ok, String details) {
        String line = (ok ? "CHECK PASS " : "CHECK FAIL ") + name + " :: " + details;
        RESULTS.add(line);
        log(line);
    }

    static void section(String name, Step step) {
        long t = System.nanoTime();
        log("---- " + name);
        try {
            step.run();
        } catch (Throwable e) {
            RESULTS.add("CHECK FAIL section " + name + " threw " + e);
            log("SECTION ERROR in " + name + ": " + e);
            e.printStackTrace(System.out);
        }
        log("---- " + name + " took " + (System.nanoTime() - t) / 1_000_000_000L + " s");
    }

    static ServerPlayerEntity player(MinecraftServer server) {
        return server.getPlayerManager().getPlayerList().get(0);
    }

    static ServerWorld nether(MinecraftServer server) {
        return server.getWorld(World.NETHER);
    }

    static void waitServer(ClientGameTestContext ctx, TestSingleplayerContext sp, int n) {
        int start = sp.getServer().computeOnServer(MinecraftServer::getTicks);
        for (int i = 0; i < 400; i++) {
            ctx.waitTicks(10);
            if (sp.getServer().computeOnServer(MinecraftServer::getTicks) - start >= n) return;
        }
    }

    static void view(ClientGameTestContext ctx, TestSingleplayerContext sp, String name, Vec3d from, Vec3d to) {
        double dx = to.x - from.x, dy = to.y - from.y, dz = to.z - from.z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        long t = System.nanoTime();
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            p.teleport(nether(server), from.x, from.y - 1.62, from.z, Set.of(), yaw, pitch, false);
            p.getAbilities().allowFlying = true;
            p.getAbilities().flying = true;
            p.sendAbilitiesUpdate();
        });
        ctx.waitTicks(40);
        try {
            sp.getClientWorld().waitForChunksRender(1200);
        } catch (Throwable e) {
            log("chunks still drawing for " + name);
        }
        ctx.waitTicks(10);
        ctx.takeScreenshot(name);
        log("screenshot " + name + " after " + (System.nanoTime() - t) / 1_000_000 + " ms");
    }

    /** From the drawing's own coordinates to the world. */
    private static Vec3d at(Sites.Site s, double x, double y, double z) {
        return switch (s.turn()) {
            case 1 -> new Vec3d(s.x() - z, y, s.z() + x);
            case 2 -> new Vec3d(s.x() - x, y, s.z() - z);
            case 3 -> new Vec3d(s.x() + z, y, s.z() - x);
            default -> new Vec3d(s.x() + x, y, s.z() + z);
        };
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        ctx.runOnClient(mc -> {
            mc.options.getViewDistance().setValue(10);
            mc.options.getSimulationDistance().setValue(5);
            mc.options.getMaxFps().setValue(30);
        });
        if (part("rebuild")) section("rebuild an old Nether", () -> RebuildTest.run(ctx));
        if (!"rebuild".equals(PART)) try (TestSingleplayerContext sp = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(c -> {
            c.setSeed("20261226");
            c.setCheatsEnabled(true);
        }).create()) {
            sp.getServer().runCommand("gamemode spectator @a");
            sp.getServer().runCommand("gamerule minecraft:spawn_mobs false");
            ctx.runOnClient(mc -> mc.options.hudHidden = true);
            section("command", () -> sp.getServer().runCommand("netherascended"));
            if (part("portal")) section("first look", () -> {
                view(ctx, sp, "01_near_origin", new Vec3d(8, 120, 8), new Vec3d(200, 100, 200));
                String t = sp.getServer().computeOnServer(s -> {
                    long t0 = System.nanoTime();
                    for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) nether(s).getChunk(-90 + x, 60 + z);
                    return (System.nanoTime() - t0) / 64_000_000 + "";
                });
                check("chunk speed", Integer.parseInt(t) < 400, t + " ms per chunk");
            });
            List<Sites.Site> sites = FindCommand.nearest(0, 0);
            for (Sites.Site s : sites) if (part("mega" + s.type())) section(Mega.NAMES[s.type()], () -> mega(ctx, sp, s));
            if (part("fortress")) section("fortress", () -> structure(ctx, sp, "fortress", StructureKeys.FORTRESS));
            if (part("bastion")) section("bastion", () -> structure(ctx, sp, "bastion", StructureKeys.BASTION_REMNANT));
            if (part("biomes")) section("biomes", () -> {
                biome(ctx, sp, "crimson", BiomeKeys.CRIMSON_FOREST);
                biome(ctx, sp, "warped", BiomeKeys.WARPED_FOREST);
                biome(ctx, sp, "soul", BiomeKeys.SOUL_SAND_VALLEY);
                biome(ctx, sp, "basalt", BiomeKeys.BASALT_DELTAS);
                biome(ctx, sp, "wastes", BiomeKeys.NETHER_WASTES);
            });
            if (part("portal")) section("portal", () -> portal(ctx, sp));
            if (part("portal")) section("smooth", () -> smooth(ctx, sp));
        }
        log("==== SUMMARY");
        for (String s : RESULTS) log(s);
    }

    private static final double[][][] LOOKS = {
            {{55, 130, 135, 0, 145, -20}, {0, 99, 100, 0, 150, -20}, {0, 88, 54, 0, 84, 38}},
            {{62, 135, 150, 0, 150, 0}, {0, 110, 40, 0, 120, -60}, {-125, 165, -20, 0, 140, -10}},
            {{60, 130, 170, 0, 150, 0}, {45, 150, 45, 0, 145, 0}, {0, 84, 20, 0, 90, 0}},
            {{30, 160, 75, 0, 150, 0}, {-60, 110, 90, 0, 140, 0}, {0, 104, 40, 62, 125, 62}},
            {{90, 150, 150, 0, 130, 20}, {0, 102, 138, 0, 118, 60}, {0, 105, 16, 0, 98, -16}}};

    static void mega(ClientGameTestContext ctx, TestSingleplayerContext sp, Sites.Site s) {
        String base = "1" + s.type() + "_" + Mega.NAMES[s.type()].toLowerCase().replace(' ', '_');
        double[][] looks = LOOKS[s.type()];
        for (int i = 0; i < looks.length; i++) {
            double[] l = looks[i];
            view(ctx, sp, base + "_" + (i + 1), at(s, l[0], l[1], l[2]), at(s, l[3], l[4], l[5]));
        }
        String r = sp.getServer().computeOnServer(server -> {
            ServerWorld w = nether(server);
            Store store = Mega.get(s.type());
            long same = 0, wrong = 0;
            int chests = 0, looted = 0, spawners = 0;
            StringBuilder examples = new StringBuilder();
            BlockPos.Mutable p = new BlockPos.Mutable();
            for (int cx = -9; cx <= 8; cx++) for (int cz = -9; cz <= 8; cz++) {
                if (Math.floorMod(cx + cz * 2, 3) != 0) continue;
                for (int y = 6; y < 250; y++) for (int dz = 0; dz < 16; dz++) for (int dx = 0; dx < 16; dx++) {
                    int x = s.x() + cx * 16 + dx, z = s.z() + cz * 16 + dz;
                    int v = MegaFeature.wanted(s, store, x, y, z);
                    if (v == 0) continue;
                    BlockState now = w.getBlockState(p.set(x, y, z));
                    if (now == Palette.state(v, s.turn())) same++;
                    else {
                        wrong++;
                        if (wrong < 8) examples.append(x).append(',').append(y).append(',').append(z).append(" want ").append(B.ALL[v]).append(" got ").append(now).append(" | ");
                    }
                    if (B.ALL[v].chest()) {
                        chests++;
                        if (w.getBlockEntity(p) instanceof LootableContainerBlockEntity c && c.getLootTable() != null) looted++;
                    }
                    if (w.getBlockEntity(p) instanceof MobSpawnerBlockEntity) spawners++;
                }
            }
            return same + " " + wrong + " chests " + looted + "/" + chests + " spawners " + spawners + " " + examples;
        });
        long same = Long.parseLong(r.split(" ")[0]), wrong = Long.parseLong(r.split(" ")[1]);
        check(Mega.NAMES[s.type()] + " matches the drawing", same > 200_000 && wrong < same / 500, r);
    }

    private static void structure(ClientGameTestContext ctx, TestSingleplayerContext sp, String name, RegistryKey<Structure> key) {
        for (int n = 0; n < 2; n++) {
            BlockPos from = new BlockPos(n * 1500 - 300, 64, n * 900 + 200);
            int[] b = sp.getServer().computeOnServer(server -> {
                ServerWorld w = nether(server);
                RegistryEntry<Structure> entry = w.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).getOrThrow(key);
                Pair<BlockPos, RegistryEntry<Structure>> found = w.getChunkManager().getChunkGenerator().locateStructure(w, RegistryEntryList.of(entry), from, 100, false);
                if (found == null) return null;
                StructureStart start = w.getChunk(new ChunkPos(found.getFirst()).x, new ChunkPos(found.getFirst()).z).getStructureStart(entry.value());
                if (start == null) return null;
                BlockBox q = start.getBoundingBox();
                return new int[]{q.getMinX(), q.getMinY(), q.getMinZ(), q.getMaxX(), q.getMaxY(), q.getMaxZ(), start.getPos().getStartX() + 8, start.getPos().getStartZ() + 8, start.getChildren().size()};
            });
            check(name + " " + n + " found", b != null, b == null ? "none" : java.util.Arrays.toString(b));
            if (b == null) continue;
            Vec3d mid = new Vec3d((b[0] + b[3]) / 2.0, b[1] + 22, (b[2] + b[5]) / 2.0);
            double r = Math.max(b[3] - b[0], b[5] - b[2]) / 2.0;
            view(ctx, sp, "2_" + name + "_" + n + "_a", mid.add(r + 32, 38, r * 0.4 + 14), mid);
            view(ctx, sp, "2_" + name + "_" + n + "_b", mid.add(-r - 14, 14, -r - 14), mid);
            if (name.equals("fortress")) view(ctx, sp, "2_" + name + "_" + n + "_c", new Vec3d(b[6], b[1] + 30, b[7] + 30), new Vec3d(b[6], b[1] + 22, b[7]));
            String has = sp.getServer().computeOnServer(server -> {
                ServerWorld w = nether(server);
                int spawners = 0, glass = 0, chests = 0;
                BlockPos.Mutable p = new BlockPos.Mutable();
                for (int x = b[0] - 14; x <= b[3] + 14; x++) for (int z = b[2] - 14; z <= b[5] + 14; z++) for (int y = b[1] - 5; y < Math.min(200, b[4] + 60); y++) {
                    BlockState s = w.getBlockState(p.set(x, y, z));
                    if (s.isOf(Blocks.SPAWNER)) spawners++;
                    if (s.isOf(Blocks.CHEST)) chests++;
                    if (s.isOf(Blocks.ORANGE_STAINED_GLASS)) glass++;
                }
                return glass + " window blocks, " + spawners + " spawners, " + chests + " chests";
            });
            check(name + " " + n + " got its towers", !has.startsWith("0 "), has);
            if (name.equals("fortress")) {
                String dark = sp.getServer().computeOnServer(server -> {
                    ServerWorld w = nether(server);
                    int all = 0, ok = 0;
                    StructureStart start = w.getChunk(b[6] >> 4, b[7] >> 4).getStructureStart(w.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).get(key));
                    for (net.minecraft.structure.StructurePiece q : start.getChildren()) {
                        BlockBox o = q.getBoundingBox();
                        for (int x = o.getMinX(); x <= o.getMaxX(); x++) for (int z = o.getMinZ(); z <= o.getMaxZ(); z++) for (int y = o.getMinY() + 2; y < o.getMaxY() - 1; y++) {
                            BlockPos p = new BlockPos(x, y, z);
                            if (!w.getBlockState(p).isAir() || !w.getBlockState(p.up()).isAir() || !w.getBlockState(p.down()).isOf(Blocks.NETHER_BRICKS)) continue;
                            all++;
                            if (w.getLightLevel(net.minecraft.world.LightType.BLOCK, p) <= 7) ok++;
                        }
                    }
                    return ok * 100 / Math.max(1, all) + "% of " + all + " floor blocks";
                });
                check(name + " " + n + " is dark enough for wither skeletons", Integer.parseInt(dark.split("%")[0]) >= 60, dark);
            }
        }
    }

    private static void biome(ClientGameTestContext ctx, TestSingleplayerContext sp, String name, RegistryKey<Biome> key) {
        BlockPos at = sp.getServer().computeOnServer(server -> {
            Pair<BlockPos, RegistryEntry<Biome>> found = nether(server).locateBiome(e -> e.matchesKey(key), new BlockPos(-600, 90, 500), 6400, 64, 64);
            return found == null ? null : found.getFirst();
        });
        check("biome " + name, at != null, "" + at);
        if (at == null) return;
        // a free spot to look from
        BlockPos eye = sp.getServer().computeOnServer(server -> {
            ServerWorld w = nether(server);
            for (int y = 150; y > 60; y -= 3) for (int d = 0; d < 48; d += 8) {
                BlockPos p = new BlockPos(at.getX() + d, y, at.getZ() + d);
                boolean free = true;
                for (BlockPos q : BlockPos.iterate(p.add(-6, -6, -6), p.add(6, 6, 6))) free &= w.getBlockState(q).isAir();
                if (free) return p;
            }
            return at.withY(120);
        });
        Vec3d e = Vec3d.ofCenter(eye);
        view(ctx, sp, "3_" + name + "_a", e, e.add(100, -22, 30));
        view(ctx, sp, "3_" + name + "_b", e, e.add(-60, -10, -90));
    }

    /** Stands still with mobs on: does the picture ever finish, does the server keep up, do lava falls hold? */
    private static void smooth(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        ctx.runOnClient(mc -> mc.options.getViewDistance().setValue(8));
        sp.getServer().runCommand("gamerule minecraft:spawn_mobs true");
        int calm = -1;
        for (int i = 0; i <= 60 && calm < 0; i++) {
            String line = ctx.computeOnClient(mc -> mc.worldRenderer.getChunksDebugString() + " complete=" + mc.worldRenderer.isTerrainRenderComplete());
            if (i % 5 == 0) log("drawing after " + i * 100 + " ticks: " + line);
            if (line.endsWith("true")) calm = i * 100;
            else ctx.waitTicks(100);
        }
        check("the picture finishes drawing", calm >= 0, calm + " ticks");
        waitServer(ctx, sp, 300);
        double ms = sp.getServer().computeOnServer(MinecraftServer::getAverageNanosPerTick) / 1e6;
        check("server tick time", ms < 25, String.format("%.1f ms", ms));
        String lava = sp.getServer().computeOnServer(server -> {
            ServerWorld w = nether(server);
            int falls = 0, cut = 0;
            BlockPos.Mutable p = new BlockPos.Mutable();
            for (int x = -112; x < 112; x++) for (int z = -112; z < 112; z++) for (int y = 33; y < 240; y++) {
                if (!w.getBlockState(p.set(x, y, z)).isOf(Blocks.LAVA)) continue;
                falls++;
                if (w.getBlockState(p.set(x, y - 1, z)).isAir()) cut++;
            }
            return cut + " open ends in " + falls + " blocks of lava above the ocean";
        });
        check("lava falls reach the ground", Integer.parseInt(lava.split(" ")[0]) < 60, lava);
        int mobs = sp.getServer().computeOnServer(server -> {
            int m = 0;
            for (var e : nether(server).iterateEntities()) if (e instanceof net.minecraft.entity.mob.MobEntity) m++;
            return m;
        });
        check("mobs spawn", mobs > 0, mobs + " mobs");
        view(ctx, sp, "5_same_view_later", new Vec3d(8, 120, 8), new Vec3d(200, 100, 200));
    }

    /** Goes through a real portal and checks where it puts you. */
    private static void portal(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        sp.getServer().runCommand("gamemode creative @a");
        sp.getServer().runCommand("execute in minecraft:overworld run tp @p 0 200 0");
        waitServer(ctx, sp, 40);
        sp.getServer().runCommand("execute in minecraft:overworld run fill -2 199 0 3 199 0 minecraft:obsidian");
        sp.getServer().runCommand("execute in minecraft:overworld run fill -1 199 0 2 203 0 minecraft:obsidian");
        sp.getServer().runCommand("execute in minecraft:overworld run fill 0 200 0 1 202 0 minecraft:nether_portal[axis=x]");
        sp.getServer().runCommand("execute in minecraft:overworld run tp @p 0.5 200 0.5");
        for (int i = 0; i < 120; i++) {
            ctx.waitTicks(10);
            if (sp.getServer().computeOnServer(s -> player(s).getEntityWorld().getRegistryKey() == World.NETHER)) break;
        }
        waitServer(ctx, sp, 60);
        String at = sp.getServer().computeOnServer(s -> player(s).getEntityWorld().getRegistryKey().getValue() + " " + player(s).getBlockPos().toShortString()
                + " health " + player(s).getHealth());
        check("portal arrival", at.contains("the_nether"), at);
        ctx.waitTicks(100);
        ctx.takeScreenshot("4_portal_arrival");
    }
}

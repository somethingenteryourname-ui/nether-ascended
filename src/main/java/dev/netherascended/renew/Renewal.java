package dev.netherascended.renew;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.netherascended.NetherAscended;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.World;
import net.minecraft.world.dimension.DimensionType;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Makes the explored part of the Nether new, the next time the world is opened. */
public final class Renewal {
    private Renewal() {}

    public static final String REBUILD = "rebuild", EVERYTHING = "everything", UNDO = "undo";

    /** Written to nether-ascended/state.json in the world folder. */
    private static final class State {
        /** what to do when the world opens next */
        String pending = "";
        /** the newest backup, 0 for none */
        int backup;
        /** a rebuild was cut off after its backup was made */
        boolean started;
        /** people who joined since the last rebuild */
        Set<String> seen = new HashSet<>();
        String news = "";
        boolean changed;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static State state = new State();
    private static LongSet warmUp = new LongOpenHashSet();
    private static boolean hinted;
    /** Players to bring out of the changed Nether, and the tick to do it at. */
    private static final Map<UUID, Integer> MOVE = new HashMap<>();

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTING.register(Renewal::beforeWorldsOpen);
        ServerLifecycleEvents.SERVER_STARTED.register(Renewal::warmUp);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            Kept.clear();
            state = new State();
            hinted = false;
            MOVE.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(Renewal::moveOut);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> joined(server, handler.player));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> hint(player));
    }

    private static Path home(MinecraftServer server) {
        return server.getSavePath(WorldSavePath.ROOT).toAbsolutePath().normalize().resolve("nether-ascended");
    }

    private static Path nether(MinecraftServer server) {
        return DimensionType.getSaveDirectory(World.NETHER, server.getSavePath(WorldSavePath.ROOT)).toAbsolutePath().normalize();
    }

    private static void save(MinecraftServer server) throws IOException {
        Files.createDirectories(home(server));
        Path file = home(server).resolve("state.json"), next = home(server).resolve("state.json.new");
        Files.writeString(next, GSON.toJson(state));
        Files.move(next, file, StandardCopyOption.REPLACE_EXISTING);
    }

    // ------------------------------------------------------------ for the command

    public static String pending() {
        return state.pending;
    }

    public static boolean canUndo() {
        return state.changed && state.backup > 0;
    }

    public static void plan(MinecraftServer server, String what) throws IOException {
        state.pending = what;
        save(server);
    }

    // --------------------------------------------------------------- the real work

    private static void beforeWorldsOpen(MinecraftServer server) {
        state = new State();
        warmUp = new LongOpenHashSet();
        try {
            Path file = home(server).resolve("state.json");
            if (Files.exists(file)) {
                State s = GSON.fromJson(Files.readString(file), State.class);
                if (s != null) state = s;
            }
            if (!state.pending.isEmpty()) {
                long t = System.nanoTime();
                try {
                    if (state.pending.equals(UNDO)) undo(server);
                    else rebuild(server, !state.pending.equals(EVERYTHING));
                    NetherAscended.LOGGER.info("Nether Ascended: {} ({} ms)", state.news, (System.nanoTime() - t) / 1_000_000);
                } catch (Exception e) {
                    NetherAscended.LOGGER.error("Nether Ascended: the Nether could not be rebuilt", e);
                    state.news = "The Nether could not be rebuilt: " + e.getMessage() + (state.started ? ". It will try again the next time the world opens." : ". Nothing was changed.");
                    if (!state.started) state.pending = "";
                }
                save(server);
            }
            Kept.load(home(server).resolve("kept"));
        } catch (Exception e) {
            NetherAscended.LOGGER.error("Nether Ascended: could not read the world's nether-ascended folder", e);
        }
    }

    private static void rebuild(MinecraftServer server, boolean keepBuilds) throws IOException {
        Path nether = nether(server);
        if (!Files.isDirectory(nether.resolve("region"))) {
            state.pending = "";
            state.news = "Nobody has been to the Nether in this world yet, so it is new already.";
            return;
        }
        NetherAscended.LOGGER.info("Nether Ascended: looking through the old Nether");
        OldNether old = new OldNether(server, nether);
        old.scan(keepBuilds);
        if (old.old.isEmpty() && !state.started) {
            state.pending = "";
            state.news = "Every part of the Nether you have been to is new already.";
            return;
        }
        if (!state.started) {
            int n = state.backup + 1;
            Path to = home(server).resolve("old-nether-" + n), part = home(server).resolve("old-nether-" + n + ".part");
            delete(part);
            Files.createDirectories(home(server));
            long size = size(nether), free = Files.getFileStore(home(server)).getUsableSpace();
            if (free < size * 1.3 + 200_000_000L) throw new IOException("there is not enough free disk space for a backup (it needs " + (size * 13 / 10 >> 20) + " MB)");
            copy(nether, part);
            Files.move(part, to);
            state.backup = n;
            state.started = true;
            save(server);
        }
        Path folder = home(server).resolve("kept");
        LongSet kept = old.kept();
        int builds = old.store(folder, kept);
        // builds from an earlier or interrupted rebuild stay on the list
        Kept.load(folder);
        LongSet all = new LongOpenHashSet(Kept.cells());
        all.addAll(kept);
        Kept.save(folder, all);
        old.remove(kept);
        warmUp = old.portalChunks;
        state.started = false;
        state.changed = true;
        state.pending = "";
        state.seen.clear();
        state.news = "The Nether has been rebuilt: " + old.old.size() + " old chunks are new now"
                + (builds > 0 ? ", and your builds in " + builds + " chunks were kept." : ".")
                + (old.unreadable > 0 ? " " + old.unreadable + " damaged chunks were left alone." : "");
    }

    private static void undo(MinecraftServer server) throws IOException {
        Path nether = nether(server), old = home(server).resolve("old-nether-" + state.backup);
        if (!Files.isDirectory(old)) throw new IOException("the backup is gone");
        Path aside = home(server).resolve("undone-nether-" + state.backup);
        delete(aside);
        if (Files.isDirectory(nether)) Files.move(nether, aside);
        try {
            copy(old, nether);
        } catch (IOException e) {
            delete(nether);
            if (Files.isDirectory(aside)) Files.move(aside, nether);
            throw e;
        }
        delete(home(server).resolve("kept"));
        state.pending = "";
        state.changed = false;
        state.seen.clear();
        state.news = "Your old Nether is back.";
    }

    /** Portals in kept bases have to be there before somebody walks through the other side, or the game makes a second one. */
    private static void warmUp(MinecraftServer server) {
        ServerWorld nether = server.getWorld(World.NETHER);
        if (nether == null || warmUp.isEmpty()) return;
        int n = 0;
        for (long c : warmUp) {
            if (++n > 150) break;
            nether.getChunk(ChunkPos.getPackedX(c), ChunkPos.getPackedZ(c));
        }
        NetherAscended.LOGGER.info("Nether Ascended: {} kept portals are ready", Math.min(n, 150));
        warmUp = new LongOpenHashSet();
    }

    private static void joined(MinecraftServer server, ServerPlayerEntity player) {
        if (!state.news.isEmpty() && RenewCommand.allowed(player.getCommandSource())) {
            player.sendMessage(Text.literal(state.news).formatted(Formatting.GOLD), false);
            if (state.changed) player.sendMessage(Text.literal("If you want the old one back: /netherascended undo").formatted(Formatting.GRAY), false);
            state.news = "";
        }
        if (state.backup > 0 && state.seen.add(player.getUuidAsString())) {
            // not right now: the game is still busy putting the player into the world
            if (player.getEntityWorld().getRegistryKey() == World.NETHER && !Kept.has(player.getBlockPos())) MOVE.put(player.getUuid(), server.getTicks() + 5);
        }
        if (state.backup > 0) try {
            save(server);
        } catch (IOException e) {
            NetherAscended.LOGGER.error("Nether Ascended: could not write state.json", e);
        }
        hint(player);
    }

    private static void moveOut(MinecraftServer server) {
        if (MOVE.isEmpty()) return;
        MOVE.entrySet().removeIf(e -> {
            if (server.getTicks() < e.getValue()) return false;
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(e.getKey());
            if (player != null && player.getEntityWorld().getRegistryKey() == World.NETHER) {
                player.teleportTo(player.getRespawnTarget(true, TeleportTarget.NO_OP));
                player.sendMessage(Text.literal("The Nether changed around you, so you are back at your spawn point.").formatted(Formatting.GOLD), false);
            }
            return true;
        });
    }

    /** Tells people whose Nether is still the old one about the command. Once per session. */
    private static void hint(ServerPlayerEntity player) {
        if (hinted || !state.pending.isEmpty() || player.getEntityWorld().getRegistryKey() != World.NETHER || !RenewCommand.allowed(player.getCommandSource())) return;
        BlockPos p = player.getBlockPos();
        if (player.getEntityWorld().getBlockState(new BlockPos(p.getX(), 255, p.getZ())).isOf(Blocks.BEDROCK)) return;
        hinted = true;
        player.sendMessage(Text.literal("This part of the Nether was made before Nether Ascended. Type /netherascended rebuild to make it new and keep your builds.").formatted(Formatting.GOLD), false);
    }

    // ---------------------------------------------------------------------- files

    private static long size(Path dir) throws IOException {
        long[] n = {0};
        Files.walkFileTree(dir, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path f, BasicFileAttributes a) {
                n[0] += a.size();
                return FileVisitResult.CONTINUE;
            }
        });
        return n[0];
    }

    private static void copy(Path from, Path to) throws IOException {
        Files.walkFileTree(from, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path d, BasicFileAttributes a) throws IOException {
                Files.createDirectories(to.resolve(from.relativize(d).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path f, BasicFileAttributes a) throws IOException {
                Files.copy(f, to.resolve(from.relativize(f).toString()), StandardCopyOption.COPY_ATTRIBUTES);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static void delete(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        Files.walkFileTree(dir, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path f, BasicFileAttributes a) throws IOException {
                Files.delete(f);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path d, IOException e) throws IOException {
                Files.delete(d);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}

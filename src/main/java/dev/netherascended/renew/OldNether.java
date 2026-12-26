package dev.netherascended.renew;

import dev.netherascended.NetherAscended;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.SharedConstants;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.RegionFile;
import net.minecraft.world.storage.StorageKey;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Works on the save files of the Nether while the world is closed: finds what
 * players built, stores it, and removes the old chunks so the game makes new
 * ones. Chunks that already have the new terrain are left alone.
 */
final class OldNether {
    private static final Pattern NAME = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.mca");

    private final MinecraftServer server;
    private final Path dimension;
    private final int version = SharedConstants.getGameVersion().dataVersion().id();

    /** Old chunks that will be made new. */
    final LongSet old = new LongOpenHashSet();
    private final LongSet marks = new LongOpenHashSet(), portals = new LongOpenHashSet();
    /** Kept chunks with a portal: they have to exist before somebody uses the other side. */
    final LongSet portalChunks = new LongOpenHashSet();
    int unreadable;

    OldNether(MinecraftServer server, Path dimension) {
        this.server = server;
        this.dimension = dimension;
    }

    private interface Work {
        void on(RegionFile file, ChunkPos pos) throws IOException;
    }

    private void each(String folder, Work work) throws IOException {
        Path dir = dimension.resolve(folder);
        if (!Files.isDirectory(dir)) return;
        List<Path> files = new ArrayList<>();
        try (Stream<Path> all = Files.list(dir)) {
            all.forEach(files::add);
        }
        StorageKey key = new StorageKey("nether-ascended", World.NETHER, folder);
        for (Path f : files) {
            Matcher m = NAME.matcher(f.getFileName().toString());
            if (!m.matches() || Files.size(f) == 0) continue;
            int rx = Integer.parseInt(m.group(1)), rz = Integer.parseInt(m.group(2));
            try (RegionFile r = new RegionFile(key, f, dir, false)) {
                for (int i = 0; i < 1024; i++) {
                    ChunkPos p = new ChunkPos(rx * 32 + (i & 31), rz * 32 + (i >> 5));
                    if (r.hasChunk(p)) work.on(r, p);
                }
            }
        }
    }

    private static NbtCompound read(RegionFile file, ChunkPos pos) throws IOException {
        try (DataInputStream in = file.getChunkInputStream(pos)) {
            return in == null ? null : NbtIo.readCompound(in, NbtSizeTracker.ofUnlimitedBytes());
        }
    }

    private NbtCompound chunk(RegionFile file, ChunkPos pos) throws IOException {
        NbtCompound c = read(file, pos);
        if (c == null) return null;
        int v = c.getInt("DataVersion", version);
        return v < version ? DataFixTypes.CHUNK.update(server.getDataFixer(), c, v) : c;
    }

    /** The new Nether has its bedrock roof at 255, the old one ends at 127. */
    private static boolean isNew(NbtCompound chunk) {
        NbtList sections = chunk.getListOrEmpty("sections");
        for (int i = 0; i < sections.size(); i++) {
            NbtCompound s = sections.getCompoundOrEmpty(i);
            if (s.getByte("Y", (byte) 0) != 15) continue;
            OldSection o = OldSection.read(s);
            if (o != null) for (int k = 0; k < o.palette.size(); k++) if (o.name(k).equals("minecraft:bedrock")) return true;
        }
        return false;
    }

    /** First pass: which chunks are old, and where did people build? */
    void scan(boolean keepBuilds) throws IOException {
        each("region", (file, pos) -> {
            NbtCompound c;
            try {
                c = chunk(file, pos);
            } catch (Exception e) {
                unreadable++;
                NetherAscended.LOGGER.warn("Nether Ascended: leaving chunk {} alone, it can not be read", pos, e);
                return;
            }
            if (c == null || isNew(c)) return;
            old.add(pos.toLong());
            if (keepBuilds) look(c, pos);
        });
        if (keepBuilds) each("entities", (file, pos) -> {
            if (!old.contains(pos.toLong())) return;
            NbtList list = entities(file, pos);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound e = list.getCompoundOrEmpty(i);
                if (!Natural.owned(e.getString("id", ""), e.contains("CustomName") || e.contains("Owner"))) continue;
                marks.add(cellOf(e));
            }
        });
        // a lone portal is better made again by the game, on solid ground; one that belongs to a base stays
        LongSet lived = new LongOpenHashSet();
        for (long v : marks) lived.add(ChunkPos.toLong(BlockPos.unpackLongX(v) >> 2, BlockPos.unpackLongZ(v) >> 2));
        for (long v : portals) {
            int cx = BlockPos.unpackLongX(v) >> 2, cz = BlockPos.unpackLongZ(v) >> 2;
            boolean near = false;
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) near |= lived.contains(ChunkPos.toLong(cx + a, cz + b));
            if (!near) continue;
            marks.add(v);
            portalChunks.add(ChunkPos.toLong(cx, cz));
        }
    }

    private static NbtList entities(RegionFile file, ChunkPos pos) throws IOException {
        NbtCompound c = read(file, pos);
        return c == null ? new NbtList() : c.getListOrEmpty("Entities");
    }

    private static long cellOf(NbtCompound entity) {
        NbtList at = entity.getListOrEmpty("Pos");
        return Kept.cell((int) Math.floor(at.getDouble(0, 0)), (int) Math.floor(at.getDouble(1, 0)), (int) Math.floor(at.getDouble(2, 0)));
    }

    private void look(NbtCompound chunk, ChunkPos pos) {
        boolean fossil = false, building = false;
        NbtCompound refs = chunk.getCompoundOrEmpty("structures").getCompoundOrEmpty("References");
        for (String id : refs.getKeys()) {
            if (refs.getLongArray(id).orElse(new long[0]).length == 0) continue;
            if (id.endsWith("nether_fossil")) fossil = true;
            else building = true;
        }
        NbtList sections = chunk.getListOrEmpty("sections");
        for (int i = 0; i < sections.size(); i++) {
            OldSection s = OldSection.read(sections.getCompoundOrEmpty(i));
            if (s == null) continue;
            int[] kind = new int[s.palette.size()];
            boolean any = false;
            for (int k = 0; k < kind.length; k++) {
                String id = s.name(k);
                if (Natural.block(id, fossil, building)) continue;
                kind[k] = Natural.portal(id) ? 1 : 2;
                any = true;
            }
            if (!any) continue;
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                int k = kind[s.index(x, y, z)];
                if (k != 0) (k == 1 ? portals : marks).add(Kept.cell(pos.getStartX() + x, s.y * 16 + y, pos.getStartZ() + z));
            }
        }
        // anything with items in it that is not untouched loot
        NbtList things = chunk.getListOrEmpty("block_entities");
        for (int i = 0; i < things.size(); i++) {
            NbtCompound e = things.getCompoundOrEmpty(i);
            if (e.contains("LootTable") || e.getListOrEmpty("Items").isEmpty()) continue;
            marks.add(Kept.cell(e.getInt("x", 0), e.getInt("y", 0), e.getInt("z", 0)));
        }
    }

    /** Everything within about 8 blocks of something a player placed. */
    LongSet kept() {
        LongSet out = new LongOpenHashSet();
        for (long v : marks) {
            int x = BlockPos.unpackLongX(v), y = BlockPos.unpackLongY(v), z = BlockPos.unpackLongZ(v);
            for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) for (int c = -2; c <= 2; c++) {
                if (a * a + b * b * 1.5 + c * c > 5.1) continue;
                if (old.contains(ChunkPos.toLong(x + a >> 2, z + c >> 2))) out.add(BlockPos.asLong(x + a, y + b, z + c));
            }
        }
        return out;
    }

    /** Second pass: write down the chunks that hold kept cells. */
    int store(Path folder, LongSet kept) throws IOException {
        LongSet chunks = new LongOpenHashSet();
        for (long v : kept) chunks.add(ChunkPos.toLong(BlockPos.unpackLongX(v) >> 2, BlockPos.unpackLongZ(v) >> 2));
        if (chunks.isEmpty()) return 0;
        Files.createDirectories(folder);
        each("region", (file, pos) -> {
            if (!chunks.contains(pos.toLong())) return;
            NbtCompound c = chunk(file, pos), out = new NbtCompound();
            out.put("sections", c.getListOrEmpty("sections"));
            out.put("block_entities", c.getListOrEmpty("block_entities"));
            NbtIo.writeCompressed(out, Kept.chunkFile(folder, pos.x, pos.z));
        });
        return chunks.size();
    }

    /** Last pass: take the old chunks out of the save. The chunks themselves go last, so a crash half way can be repeated. */
    void remove(LongSet kept) throws IOException {
        each("entities", (file, pos) -> {
            if (!old.contains(pos.toLong())) return;
            NbtCompound c = read(file, pos);
            NbtList stay = new NbtList(), all = c == null ? stay : c.getListOrEmpty("Entities");
            for (int i = 0; i < all.size(); i++) if (kept.contains(cellOf(all.getCompoundOrEmpty(i)))) stay.add(all.getCompoundOrEmpty(i));
            if (stay.isEmpty()) {
                file.delete(pos);
                return;
            }
            c.put("Entities", stay);
            try (DataOutputStream o = file.getChunkOutputStream(pos)) {
                NbtIo.writeCompound(c, o);
            }
        });
        for (String folder : new String[]{"poi", "region"}) each(folder, (file, pos) -> {
            if (old.contains(pos.toLong())) file.delete(pos);
        });
    }
}

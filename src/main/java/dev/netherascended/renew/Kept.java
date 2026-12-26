package dev.netherascended.renew;

import dev.netherascended.NetherAscended;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.chunk.Chunk;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The parts of the old Nether that players built, waiting to be put back. The
 * world is cut into cells of 4 x 4 x 4 blocks; a kept cell comes back exactly
 * as it was, everything else is new.
 */
public final class Kept {
    private Kept() {}

    private static volatile LongSet cells = new LongOpenHashSet();
    private static volatile LongSet chunks = new LongOpenHashSet();
    private static volatile Path folder;

    static long cell(int x, int y, int z) {
        return BlockPos.asLong(x >> 2, y >> 2, z >> 2);
    }

    static Path chunkFile(Path folder, int cx, int cz) {
        return folder.resolve(cx + "." + cz + ".nbt");
    }

    static void clear() {
        cells = new LongOpenHashSet();
        chunks = new LongOpenHashSet();
        folder = null;
    }

    static void load(Path from) throws IOException {
        clear();
        Path file = from.resolve("cells.bin");
        if (!Files.exists(file)) return;
        LongOpenHashSet c = new LongOpenHashSet(), k = new LongOpenHashSet();
        ByteBuffer b = ByteBuffer.wrap(Files.readAllBytes(file));
        while (b.remaining() >= 8) {
            long v = b.getLong();
            c.add(v);
            k.add(ChunkPos.toLong(BlockPos.unpackLongX(v) >> 2, BlockPos.unpackLongZ(v) >> 2));
        }
        folder = from;
        cells = c;
        chunks = k;
    }

    static void save(Path to, LongSet all) throws IOException {
        ByteBuffer b = ByteBuffer.allocate(all.size() * 8);
        for (long v : all) b.putLong(v);
        Files.createDirectories(to);
        Files.write(to.resolve("cells.bin"), b.array());
    }

    static LongSet cells() {
        return cells;
    }

    public static boolean has(BlockPos p) {
        return cells.contains(cell(p.getX(), p.getY(), p.getZ()));
    }

    /** True within about 8 blocks of something kept. */
    public static boolean near(BlockPos p) {
        if (chunks.isEmpty()) return false;
        int cx = p.getX() >> 4, cz = p.getZ() >> 4;
        boolean any = false;
        for (int a = -1; a <= 1 && !any; a++) for (int b = -1; b <= 1 && !any; b++) any = chunks.contains(ChunkPos.toLong(cx + a, cz + b));
        if (!any) return false;
        int x = p.getX() >> 2, y = p.getY() >> 2, z = p.getZ() >> 2;
        for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) for (int c = -2; c <= 2; c++) if (cells.contains(BlockPos.asLong(x + a, y + b, z + c))) return true;
        return false;
    }

    /** Puts the kept cells of one chunk back while it is generated. */
    public static boolean paste(StructureWorldAccess world, ChunkPos cp) {
        Path from = folder;
        if (from == null || !chunks.contains(cp.toLong())) return false;
        Path file = chunkFile(from, cp.x, cp.z);
        if (!Files.exists(file)) return false;
        NbtCompound nbt;
        try {
            nbt = NbtIo.readCompressed(file, NbtSizeTracker.ofUnlimitedBytes());
        } catch (IOException e) {
            NetherAscended.LOGGER.error("Nether Ascended: could not read the saved builds of chunk {}", cp, e);
            return false;
        }
        Chunk chunk = world.getChunk(cp.x, cp.z);
        BlockPos.Mutable pos = new BlockPos.Mutable();
        NbtList sections = nbt.getListOrEmpty("sections");
        for (int i = 0; i < sections.size(); i++) {
            OldSection s = OldSection.read(sections.getCompoundOrEmpty(i));
            if (s == null || s.y < 0 || s.y > 15) continue;
            BlockState[] states = null;
            for (int q = 0; q < 64; q++) {
                int x0 = cp.getStartX() + (q & 3) * 4, y0 = s.y * 16 + (q >> 4) * 4, z0 = cp.getStartZ() + (q >> 2 & 3) * 4;
                if (!cells.contains(cell(x0, y0, z0))) continue;
                if (states == null) {
                    states = new BlockState[s.palette.size()];
                    for (int k = 0; k < states.length; k++) states[k] = NbtHelper.toBlockState(Registries.BLOCK, s.palette.getCompoundOrEmpty(k));
                }
                for (int y = y0; y < y0 + 4; y++) for (int z = z0; z < z0 + 4; z++) for (int x = x0; x < x0 + 4; x++) {
                    if (y < 5 || y > 249) continue;
                    BlockState state = states[s.index(x & 15, y & 15, z & 15)];
                    if (state.isOf(Blocks.BEDROCK)) continue;            // the old floor and roof do not belong here any more
                    pos.set(x, y, z);
                    chunk.removeBlockEntity(pos);
                    world.setBlockState(pos, state, 2);
                }
            }
        }
        NbtList entities = nbt.getListOrEmpty("block_entities");
        for (int i = 0; i < entities.size(); i++) {
            NbtCompound e = entities.getCompoundOrEmpty(i);
            pos.set(e.getInt("x", 0), e.getInt("y", 0), e.getInt("z", 0));
            if (!has(pos) || !world.getBlockState(pos).hasBlockEntity()) continue;
            chunk.removeBlockEntity(pos);
            chunk.addPendingBlockEntityNbt(e);
        }
        return true;
    }
}

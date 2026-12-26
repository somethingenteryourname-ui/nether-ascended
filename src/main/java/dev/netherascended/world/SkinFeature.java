package dev.netherascended.world;

import com.mojang.serialization.Codec;
import dev.netherascended.design.B;
import dev.netherascended.design.Skin;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

import java.util.Arrays;
import java.util.Set;

/** Paints walls, cracks, hanging lights and lava falls on fresh Nether rock. */
public final class SkinFeature extends Feature<DefaultFeatureConfig> {
    private static final Set<Block> NATURAL = Set.of(Blocks.NETHERRACK, Blocks.BASALT, Blocks.BLACKSTONE, Blocks.SOUL_SAND, Blocks.SOUL_SOIL,
            Blocks.CRIMSON_NYLIUM, Blocks.WARPED_NYLIUM, Blocks.NETHER_WART_BLOCK, Blocks.WARPED_WART_BLOCK);
    private static final int H = 256;
    private static final ThreadLocal<byte[]> BUFFER = ThreadLocal.withInitial(() -> new byte[18 * 18 * H]);

    public SkinFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    private static byte kind(BlockState s) {
        if (s.isAir()) return Skin.EMPTY;
        if (s.isOf(Blocks.LAVA)) return Skin.LAVA;
        return (byte) (NATURAL.contains(s.getBlock()) ? Skin.ROCK : Skin.OTHER);
    }

    private static int biome(Chunk chunk, int x, int z) {
        ChunkSection[] sections = chunk.getSectionArray();
        RegistryEntry<Biome> b = sections[Math.min(4, sections.length - 1)].getBiome(x >> 2 & 3, 0, z >> 2 & 3);
        if (b.matchesKey(BiomeKeys.CRIMSON_FOREST)) return Skin.CRIMSON;
        if (b.matchesKey(BiomeKeys.WARPED_FOREST)) return Skin.WARPED;
        if (b.matchesKey(BiomeKeys.SOUL_SAND_VALLEY)) return Skin.SOUL;
        if (b.matchesKey(BiomeKeys.BASALT_DELTAS)) return Skin.BASALT;
        return Skin.WASTES;
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        if (world.toServerWorld().getRegistryKey() != World.NETHER || world.getBottomY() != 0) return false;
        ChunkPos cp = new ChunkPos(context.getOrigin());
        byte[] k = BUFFER.get();
        Arrays.fill(k, (byte) Skin.OTHER);
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            if (a != 0 && b != 0) continue;
            ChunkSection[] sections = world.getChunk(cp.x + a, cp.z + b).getSectionArray();
            int x0 = a > 0 ? 0 : a < 0 ? 15 : 0, x1 = a > 0 ? 0 : 15, z0 = b < 0 ? 15 : 0, z1 = b > 0 ? 0 : 15;
            for (int i = 0; i < Math.min(16, sections.length); i++) {
                ChunkSection s = sections[i];
                boolean empty = s.isEmpty();
                for (int y = 0; y < 16; y++) for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++)
                    k[at(x + a * 16, i * 16 + y, z + b * 16)] = empty ? Skin.EMPTY : kind(s.getBlockState(x, y, z));
            }
        }
        Chunk own = world.getChunk(cp.x, cp.z);
        int[] biomes = new int[16];
        for (int i = 0; i < 16; i++) biomes[i] = biome(own, (i & 3) << 2, i >> 2 << 2);
        int sx = cp.getStartX(), sz = cp.getStartZ();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        Skin.chunk(cp.x, cp.z, new Skin.Grid() {
            @Override
            public int kind(int x, int y, int z) {
                return y < 0 || y >= H ? Skin.OTHER : k[at(x - sx, y, z - sz)];
            }

            @Override
            public void set(int x, int y, int z, B b) {
                world.setBlockState(pos.set(x, y, z), Palette.state(b), 2);
                k[at(x - sx, y, z - sz)] = Skin.OTHER;
            }

            @Override
            public int biome(int x, int z) {
                return biomes[(z - sz >> 2) * 4 + (x - sx >> 2)];
            }
        });
        return true;
    }

    private static int at(int x, int y, int z) {
        return (y * 18 + z + 1) * 18 + x + 1;
    }
}

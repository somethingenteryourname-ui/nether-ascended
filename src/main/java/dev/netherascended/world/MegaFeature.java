package dev.netherascended.world;

import com.mojang.serialization.Codec;
import dev.netherascended.design.B;
import dev.netherascended.design.Mega;
import dev.netherascended.design.Sites;
import dev.netherascended.design.Store;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/** Copies a mega island into the world, one chunk at a time. */
public final class MegaFeature extends Feature<DefaultFeatureConfig> {
    public MegaFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    /** What the drawing wants at a world position (block ordinal), 0 where it wants nothing. */
    public static int wanted(Sites.Site site, Store store, int x, int y, int z) {
        int wx = x - site.x(), wz = z - site.z();
        int lx = switch (site.turn()) {
            case 1 -> wz;
            case 2 -> -wx - 1;
            case 3 -> -wz - 1;
            default -> wx;
        };
        int lz = switch (site.turn()) {
            case 1 -> -wx - 1;
            case 2 -> -wz - 1;
            case 3 -> wx;
            default -> wz;
        };
        byte[][] sections = store.chunk(lx >> 4, lz >> 4);
        if (sections == null || sections[y >> 4] == null) return 0;
        return sections[y >> 4][(y & 15) << 8 | (lz & 15) << 4 | lx & 15];
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        if (world.toServerWorld().getRegistryKey() != World.NETHER || world.getBottomY() != 0) return false;
        ChunkPos cp = new ChunkPos(context.getOrigin());
        int x0 = cp.getStartX(), z0 = cp.getStartZ();
        Sites.Site site = Sites.nearest(x0 + 8, z0 + 8);
        if (Math.abs(x0 + 8 - site.x()) > Sites.REACH + 8 || Math.abs(z0 + 8 - site.z()) > Sites.REACH + 8) return false;
        Store store = Mega.get(site.type());
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int y = 5; y < 250; y++) for (int z = z0; z < z0 + 16; z++) for (int x = x0; x < x0 + 16; x++) {
            int v = wanted(site, store, x, y, z);
            if (v == 0) continue;
            BlockState s = Palette.state(v, site.turn());
            pos.set(x, y, z);
            if (world.getBlockState(pos) != s) world.setBlockState(pos, s, 2);
            B b = B.ALL[v];
            if (Palette.special(b)) Palette.fill(world, pos.toImmutable(), b);
        }
        return true;
    }
}

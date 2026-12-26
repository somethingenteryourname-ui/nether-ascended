package dev.netherascended.world;

import com.mojang.serialization.Codec;
import dev.netherascended.design.B;
import dev.netherascended.design.Strongholds;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;
import net.minecraft.world.gen.structure.NetherFortressStructure;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureKeys;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Builds towers, roofs and arches onto the game's fortresses and bastions, after the game has placed them. */
public final class StrongholdFeature extends Feature<DefaultFeatureConfig> {
    private static final Map<StructureStart, Strongholds> DRAWN = new WeakHashMap<>();
    /** The additions reach this far out of the original building. */
    private static final int MARGIN = 14;

    public StrongholdFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    private static int kind(StructurePieceType t) {
        if (t == StructurePieceType.NETHER_FORTRESS_BRIDGE) return Strongholds.BRIDGE;
        if (t == StructurePieceType.NETHER_FORTRESS_BRIDGE_CROSSING || t == StructurePieceType.NETHER_FORTRESS_START) return Strongholds.CROSSING;
        if (t == StructurePieceType.NETHER_FORTRESS_CORRIDOR_EXIT || t == StructurePieceType.NETHER_FORTRESS_CORRIDOR_NETHER_WARTS_ROOM) return Strongholds.HALL;
        if (t == StructurePieceType.NETHER_FORTRESS_SMALL_CORRIDOR) return Strongholds.CORRIDOR;
        if (t == StructurePieceType.NETHER_FORTRESS_CORRIDOR_LEFT_TURN || t == StructurePieceType.NETHER_FORTRESS_CORRIDOR_RIGHT_TURN
                || t == StructurePieceType.NETHER_FORTRESS_CORRIDOR_CROSSING) return Strongholds.CORNER;
        if (t == StructurePieceType.NETHER_FORTRESS_CORRIDOR_BALCONY) return Strongholds.BALCONY;
        if (t == StructurePieceType.NETHER_FORTRESS_BRIDGE_PLATFORM) return Strongholds.BLAZE;
        if (t == StructurePieceType.NETHER_FORTRESS_BRIDGE_SMALL_CROSSING || t == StructurePieceType.NETHER_FORTRESS_BRIDGE_STAIRS) return Strongholds.TURRET;
        if (t == StructurePieceType.NETHER_FORTRESS_BRIDGE_END) return Strongholds.END;
        return Strongholds.OTHER;
    }

    private static Strongholds draw(StructureStart start, boolean fortress) {
        synchronized (DRAWN) {
            Strongholds s = DRAWN.get(start);
            if (s != null) return s;
            List<Strongholds.Room> rooms = new ArrayList<>();
            for (StructurePiece p : start.getChildren()) {
                BlockBox b = p.getBoundingBox();
                rooms.add(new Strongholds.Room(fortress ? kind(p.getType()) : Strongholds.OTHER, b.getMinX(), b.getMinY(), b.getMinZ(), b.getMaxX(), b.getMaxY(), b.getMaxZ()));
            }
            ChunkPos at = start.getPos();
            int seed = at.x * 341873128 + at.z * 132897987;
            s = fortress ? Strongholds.fortress(rooms, seed) : Strongholds.bastion(rooms, seed, at.getStartX() + 8, at.getStartZ() + 8);
            DRAWN.put(start, s);
            return s;
        }
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        if (world.toServerWorld().getRegistryKey() != World.NETHER || world.getBottomY() != 0) return false;
        Structure bastion = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).get(StructureKeys.BASTION_REMNANT);
        ChunkPos cp = new ChunkPos(context.getOrigin());
        boolean any = false;
        for (int a = -8; a <= 8; a++) for (int b = -8; b <= 8; b++) {
            for (Map.Entry<Structure, StructureStart> e : world.getChunk(cp.x + a, cp.z + b, ChunkStatus.STRUCTURE_STARTS).getStructureStarts().entrySet()) {
                boolean fortress = e.getKey() instanceof NetherFortressStructure;
                if (!fortress && e.getKey() != bastion || !e.getValue().hasChildren()) continue;
                if (!e.getValue().getBoundingBox().expand(MARGIN).intersectsXZ(cp.getStartX(), cp.getStartZ(), cp.getEndX(), cp.getEndZ())) continue;
                Strongholds s = draw(e.getValue(), fortress);
                if (fortress) wear(world, cp, s);
                build(world, cp, s);
                any = true;
            }
        }
        return any;
    }

    private static void build(StructureWorldAccess world, ChunkPos cp, Strongholds s) {
        BlockPos.Mutable pos = new BlockPos.Mutable();
        int x0 = cp.getStartX(), z0 = cp.getStartZ();
        byte[][] sections = s.store.chunk(cp.x, cp.z);
        if (sections != null) for (int i = 0; i < 16; i++) {
            byte[] sec = sections[i];
            if (sec == null) continue;
            for (int k = 0; k < 4096; k++) {
                if (sec[k] == 0) continue;
                int x = x0 + (k & 15), y = i * 16 + (k >> 8), z = z0 + (k >> 4 & 15);
                if (y < 6 || y > 248) continue;
                int guard = s.guard(x, y, z);
                pos.set(x, y, z);
                if (guard == 2 || guard == 1 && !open(world.getBlockState(pos))) continue;
                world.setBlockState(pos, Palette.state(sec[k], 0), 2);
            }
        }
        for (Strongholds.Down d : s.downs) {
            if (d.x() >> 4 != cp.x || d.z() >> 4 != cp.z) continue;
            BlockState state = Palette.state(d.block());
            for (int y = d.y(); y > 5; y--) {
                pos.set(d.x(), y, d.z());
                if (!open(world.getBlockState(pos))) break;
                if (s.guard(d.x(), y, d.z()) != 2) world.setBlockState(pos, state, 2);
            }
        }
    }

    private static boolean open(BlockState s) {
        return s.isAir() || !s.getFluidState().isEmpty() || s.isReplaceable();
    }

    /** Old, cracked and red bricks between the plain ones of the original walls. */
    private static void wear(StructureWorldAccess world, ChunkPos cp, Strongholds s) {
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (Strongholds.Room r : s.rooms) {
            int x0 = Math.max(r.x0(), cp.getStartX()), x1 = Math.min(r.x1(), cp.getEndX()), z0 = Math.max(r.z0(), cp.getStartZ()), z1 = Math.min(r.z1(), cp.getEndZ());
            for (int y = r.y0() + 5; y <= r.y1(); y++) for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) {
                if (!world.getBlockState(pos.set(x, y, z)).isOf(Blocks.NETHER_BRICKS)) continue;
                B b = dev.netherascended.design.Arch.brick(x, y, z);
                if (b != B.NBRICK) world.setBlockState(pos, Palette.state(b), 2);
            }
        }
    }
}

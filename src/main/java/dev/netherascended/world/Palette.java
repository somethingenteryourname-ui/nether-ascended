package dev.netherascended.world;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.netherascended.design.B;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.command.argument.BlockArgumentParser;
import net.minecraft.entity.EntityType;
import net.minecraft.inventory.LootableInventory;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;

/** Turns the design's block list into real block states, in all four directions. */
public final class Palette {
    private Palette() {}

    private static final BlockRotation[] TURNS = {BlockRotation.NONE, BlockRotation.CLOCKWISE_90, BlockRotation.CLOCKWISE_180, BlockRotation.COUNTERCLOCKWISE_90};
    private static final BlockState[][] STATES = new BlockState[4][B.ALL.length];

    private static final RegistryKey<LootTable> TREASURE = loot("chests/bastion_treasure"), COMMON = loot("chests/bastion_other"), FORTRESS = loot("chests/nether_bridge");

    private static RegistryKey<LootTable> loot(String path) {
        return RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.ofVanilla(path));
    }

    static {
        for (B b : B.ALL) {
            BlockState s = Blocks.AIR.getDefaultState();
            if (b != B.NONE && b != B.AIR) {
                try {
                    s = BlockArgumentParser.block(Registries.BLOCK, "minecraft:" + b.id, false).blockState();
                } catch (CommandSyntaxException e) {
                    throw new IllegalStateException("Nether Ascended: unknown block " + b.id, e);
                }
            }
            for (int t = 0; t < 4; t++) STATES[t][b.ordinal()] = s.rotate(TURNS[t]);
        }
    }

    public static BlockState state(int v, int turn) {
        return STATES[turn][v];
    }

    public static BlockState state(B b) {
        return STATES[0][b.ordinal()];
    }

    static boolean special(B b) {
        return b.chest() || b == B.SPAWN_BLAZE || b == B.SPAWN_WITHER;
    }

    /** Loot for chests and a mob for spawners. */
    static void fill(StructureWorldAccess world, BlockPos pos, B b) {
        Random random = Random.create(pos.asLong() * 0x9E3779B97F4A7C15L ^ world.getSeed());
        if (b.chest()) {
            int k = random.nextInt(5);
            LootableInventory.setLootTable(world, random, pos, k == 0 ? TREASURE : k < 3 ? COMMON : FORTRESS);
        } else if (world.getBlockEntity(pos) instanceof MobSpawnerBlockEntity spawner) {
            spawner.setEntityType(b == B.SPAWN_BLAZE ? EntityType.BLAZE : EntityType.WITHER_SKELETON, random);
        }
    }
}

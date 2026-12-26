package dev.netherascended.renew;

import java.util.Set;

/** Which blocks the game itself puts in the Nether. Everything else was built by somebody. */
final class Natural {
    private Natural() {}

    private static final Set<String> LAND = Set.of("air", "cave_air", "void_air", "bedrock", "netherrack", "lava", "soul_sand", "soul_soil", "basalt", "blackstone", "magma_block",
            "gravel", "glowstone", "nether_gold_ore", "nether_quartz_ore", "ancient_debris", "crimson_nylium", "warped_nylium", "crimson_stem", "warped_stem",
            "nether_wart_block", "warped_wart_block", "shroomlight", "weeping_vines", "weeping_vines_plant", "twisting_vines", "twisting_vines_plant",
            "crimson_roots", "warped_roots", "crimson_fungus", "warped_fungus", "nether_sprouts", "red_mushroom", "brown_mushroom", "fire", "soul_fire");

    private static final Set<String> FOSSIL = Set.of("bone_block", "dried_ghast");

    /** Only natural where a fortress, bastion or ruined portal stands. */
    private static final Set<String> BUILDINGS = Set.of("nether_bricks", "nether_brick_fence", "nether_brick_stairs", "nether_wart", "chest", "spawner",
            "blackstone_slab", "blackstone_stairs", "blackstone_wall", "chiseled_polished_blackstone", "polished_blackstone", "polished_blackstone_bricks",
            "cracked_polished_blackstone_bricks", "polished_blackstone_brick_stairs", "polished_blackstone_brick_slab", "polished_blackstone_brick_wall",
            "polished_blackstone_stairs", "polished_blackstone_slab", "polished_blackstone_wall", "gilded_blackstone", "polished_basalt", "quartz_block",
            "smooth_quartz", "smooth_quartz_slab", "smooth_quartz_stairs", "gold_block", "iron_chain", "chain", "lantern", "obsidian", "crying_obsidian", "iron_bars",
            "stone", "stone_slab", "stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "chiseled_stone_bricks", "stone_brick_stairs",
            "stone_brick_slab", "stone_brick_wall", "smooth_stone_slab");

    static boolean block(String id, boolean fossil, boolean building) {
        if (!id.startsWith("minecraft:")) return false;
        String n = id.substring(10);
        return LAND.contains(n) || fossil && FOSSIL.contains(n) || building && BUILDINGS.contains(n);
    }

    static boolean portal(String id) {
        return id.equals("minecraft:nether_portal") || id.equals("minecraft:obsidian");
    }

    private static final Set<String> THINGS = Set.of("item_frame", "glow_item_frame", "painting", "armor_stand", "leash_knot", "happy_ghast", "mannequin", "end_crystal");

    /** Entities that belong to somebody, whatever they are called. */
    static boolean owned(String id, boolean named) {
        if (named) return true;
        String n = id.startsWith("minecraft:") ? id.substring(10) : id;
        return THINGS.contains(n) || n.endsWith("minecart") || n.endsWith("_boat") || n.endsWith("_raft") || n.endsWith("_display");
    }
}

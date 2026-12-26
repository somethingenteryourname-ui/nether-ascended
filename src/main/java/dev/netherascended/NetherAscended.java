package dev.netherascended;

import dev.netherascended.design.Mega;
import dev.netherascended.design.Sites;
import dev.netherascended.renew.RenewCommand;
import dev.netherascended.renew.Renewal;
import dev.netherascended.world.FindCommand;
import dev.netherascended.world.KeptFeature;
import dev.netherascended.world.MegaFeature;
import dev.netherascended.world.RockDensity;
import dev.netherascended.world.SkinFeature;
import dev.netherascended.world.StrongholdFeature;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NetherAscended implements ModInitializer {
    public static final String MOD_ID = "netherascended";
    public static final Logger LOGGER = LoggerFactory.getLogger("Nether Ascended");

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    private static void feature(String name, Feature<DefaultFeatureConfig> feature, GenerationStep.Feature step) {
        Registry.register(Registries.FEATURE, id(name), feature);
        BiomeModifications.addFeature(BiomeSelectors.foundInTheNether(), step, RegistryKey.of(RegistryKeys.PLACED_FEATURE, id(name)));
    }

    @Override
    public void onInitialize() {
        Registry.register(Registries.DENSITY_FUNCTION_TYPE, id("rock"), RockDensity.MAP_CODEC);
        // colours go on first, so ores, plants and the game's structures come on top of them
        feature("skin", new SkinFeature(DefaultFeatureConfig.CODEC), GenerationStep.Feature.RAW_GENERATION);
        // towers and mega islands go on last
        feature("strongholds", new StrongholdFeature(DefaultFeatureConfig.CODEC), GenerationStep.Feature.TOP_LAYER_MODIFICATION);
        feature("mega", new MegaFeature(DefaultFeatureConfig.CODEC), GenerationStep.Feature.TOP_LAYER_MODIFICATION);
        // named so that it sorts last: bases from the old Nether win over everything
        feature("zz_kept", new KeptFeature(DefaultFeatureConfig.CODEC), GenerationStep.Feature.TOP_LAYER_MODIFICATION);
        FindCommand.init();
        RenewCommand.init();
        Renewal.init();
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            Sites.useSeed(server.getSaveProperties().getGeneratorOptions().getSeed());
            Thread t = new Thread(() -> {
                long t0 = System.nanoTime();
                for (int k = 0; k < Mega.KINDS; k++) Mega.get(k);
                LOGGER.info("Nether Ascended: the mega islands are drawn ({} ms)", (System.nanoTime() - t0) / 1_000_000);
            }, "nether-ascended-design");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            t.start();
        });
    }
}

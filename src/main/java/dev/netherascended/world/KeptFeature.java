package dev.netherascended.world;

import com.mojang.serialization.Codec;
import dev.netherascended.renew.Kept;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/** Puts bases from the old Nether back, after everything else has been built. */
public final class KeptFeature extends Feature<DefaultFeatureConfig> {
    public KeptFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        if (context.getWorld().toServerWorld().getRegistryKey() != World.NETHER) return false;
        return Kept.paste(context.getWorld(), new ChunkPos(context.getOrigin()));
    }
}

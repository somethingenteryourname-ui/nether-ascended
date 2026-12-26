package dev.netherascended.world;

import com.mojang.serialization.MapCodec;
import dev.netherascended.design.Caverns;
import net.minecraft.util.dynamic.CodecHolder;
import net.minecraft.world.gen.densityfunction.DensityFunction;

/** Hands the shape of the new Nether to the game's terrain engine. */
public enum RockDensity implements DensityFunction.Base {
    INSTANCE;

    public static final MapCodec<RockDensity> MAP_CODEC = MapCodec.unit(INSTANCE);
    private static final CodecHolder<RockDensity> CODEC_HOLDER = CodecHolder.of(MAP_CODEC);

    @Override
    public double sample(NoisePos pos) {
        return Caverns.density(pos.blockX(), pos.blockY(), pos.blockZ());
    }

    @Override
    public double minValue() {
        return -1;
    }

    @Override
    public double maxValue() {
        return 1;
    }

    @Override
    public CodecHolder<? extends DensityFunction> getCodecHolder() {
        return CODEC_HOLDER;
    }
}

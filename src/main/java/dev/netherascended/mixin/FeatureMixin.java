package dev.netherascended.mixin;

import dev.netherascended.design.Sites;
import dev.netherascended.renew.Kept;
import dev.netherascended.world.KeptFeature;
import dev.netherascended.world.MegaFeature;
import dev.netherascended.world.SkinFeature;
import dev.netherascended.world.StrongholdFeature;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.FeatureConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps basalt columns, lava pools, trees and the like off the mega islands and out of kept bases, so nothing grows through them. */
@Mixin(Feature.class)
public abstract class FeatureMixin {
    @Inject(method = "generateIfValid", at = @At("HEAD"), cancellable = true)
    private void netherascended$keepClear(FeatureConfig config, StructureWorldAccess world, ChunkGenerator generator, Random random, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (world.toServerWorld().getRegistryKey() != World.NETHER) return;
        Object self = this;
        if (self instanceof MegaFeature || self instanceof SkinFeature || self instanceof StrongholdFeature || self instanceof KeptFeature) return;
        if (Kept.near(pos) || pos.getY() >= 36 && Sites.distance(pos.getX(), pos.getZ()) < Sites.REACH) cir.setReturnValue(false);
    }
}

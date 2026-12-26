package dev.netherascended.mixin;

import dev.netherascended.design.Sites;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.minecraft.world.gen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

/** Fortresses, bastions and fossils that would run into a mega island are not started. */
@Mixin(Structure.class)
public abstract class StructureMixin {
    @Inject(method = "createStructureStart", at = @At("RETURN"), cancellable = true)
    private void netherascended$keepClear(RegistryEntry<Structure> structure, RegistryKey<World> dimension, DynamicRegistryManager registries, ChunkGenerator generator,
                                          BiomeSource biomes, NoiseConfig noise, StructureTemplateManager templates, long seed, ChunkPos pos, int references,
                                          HeightLimitView view, Predicate<RegistryEntry<Biome>> valid, CallbackInfoReturnable<StructureStart> cir) {
        if (dimension != World.NETHER || !cir.getReturnValue().hasChildren()) return;
        BlockBox b = cir.getReturnValue().getBoundingBox();
        Sites.Site s = Sites.nearest((b.getMinX() + b.getMaxX()) / 2.0, (b.getMinZ() + b.getMaxZ()) / 2.0);
        double dx = Math.max(0, Math.max(b.getMinX() - s.x(), s.x() - b.getMaxX())), dz = Math.max(0, Math.max(b.getMinZ() - s.z(), s.z() - b.getMaxZ()));
        if (Math.hypot(dx, dz) < Sites.REACH) cir.setReturnValue(StructureStart.DEFAULT);
    }
}

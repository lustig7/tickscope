package com.lustig7.tickscope.mixin;

import com.lustig7.tickscope.profiler.ProfilerSession;
import com.lustig7.tickscope.profiler.WorldgenStats;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;

/** Times surface building and carvers of noise based generators (overworld, nether, end). */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseChunkGeneratorMixin {
    @WrapMethod(method = "buildSurface(Lnet/minecraft/server/level/WorldGenRegion;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/chunk/ChunkAccess;)V")
    private void tickscope$surface(WorldGenRegion region, StructureManager structures, RandomState random,
                                   ChunkAccess chunk, Operation<Void> original) {
        if (!ProfilerSession.active) {
            original.call(region, structures, random, chunk);
            return;
        }
        long start = System.nanoTime();
        try {
            original.call(region, structures, random, chunk);
        } finally {
            WorldgenStats.record("surface", System.nanoTime() - start);
        }
    }

    @WrapMethod(method = "applyCarvers")
    private void tickscope$carvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes,
                                   StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step,
                                   Operation<Void> original) {
        if (!ProfilerSession.active) {
            original.call(region, seed, random, biomes, structures, chunk, step);
            return;
        }
        long start = System.nanoTime();
        try {
            original.call(region, seed, random, biomes, structures, chunk, step);
        } finally {
            WorldgenStats.record("carvers", System.nanoTime() - start);
        }
    }
}

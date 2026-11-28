package com.lustig7.tickscope.mixin;

import com.lustig7.tickscope.profiler.ProfilerSession;
import com.lustig7.tickscope.profiler.WorldgenStats;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;

/** Times the synchronous world generation steps. These run on worker threads. */
@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorMixin {
    @WrapMethod(method = "applyBiomeDecoration")
    private void tickscope$features(WorldGenLevel level, ChunkAccess chunk, StructureManager structures,
                                    Operation<Void> original) {
        if (!ProfilerSession.active) {
            original.call(level, chunk, structures);
            return;
        }
        long start = System.nanoTime();
        try {
            original.call(level, chunk, structures);
        } finally {
            WorldgenStats.record("features", System.nanoTime() - start);
        }
    }

    @WrapMethod(method = "createStructures")
    private void tickscope$structures(RegistryAccess access, ChunkGeneratorStructureState state, StructureManager structures,
                                      ChunkAccess chunk, StructureTemplateManager templates, Operation<Void> original) {
        if (!ProfilerSession.active) {
            original.call(access, state, structures, chunk, templates);
            return;
        }
        long start = System.nanoTime();
        try {
            original.call(access, state, structures, chunk, templates);
        } finally {
            WorldgenStats.record("structures", System.nanoTime() - start);
        }
    }
}

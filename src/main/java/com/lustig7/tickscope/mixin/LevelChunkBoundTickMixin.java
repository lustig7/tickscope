package com.lustig7.tickscope.mixin;

import com.lustig7.tickscope.profiler.ProfilerSession;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Times every block entity tick. Hooked on the bound ticker only; the rebindable wrapper just
 * delegates to it, so hooking both would count twice.
 */
@Mixin(targets = "net.minecraft.world.level.chunk.LevelChunk$BoundTickingBlockEntity")
public abstract class LevelChunkBoundTickMixin {
    @SuppressWarnings({"rawtypes", "unchecked"})
    @WrapOperation(
            method = "tick",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/entity/BlockEntityTicker;tick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;)V"))
    private void tickscope$time(BlockEntityTicker ticker, Level level, BlockPos pos, BlockState state,
                                BlockEntity blockEntity, Operation<Void> original) {
        if (!ProfilerSession.active || level.isClientSide) {
            original.call(ticker, level, pos, state, blockEntity);
            return;
        }
        long start = System.nanoTime();
        try {
            original.call(ticker, level, pos, state, blockEntity);
        } finally {
            ProfilerSession.record(level, pos, blockEntity, System.nanoTime() - start);
        }
    }
}

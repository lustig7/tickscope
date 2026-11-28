package com.lustig7.tickscope.mixin;

import com.lustig7.tickscope.profiler.ProfilerSession;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/** Times every entity tick. Passengers are ticked inside their vehicle, so they count towards it. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelEntityTickMixin {
    @WrapMethod(method = "tickNonPassenger")
    private void tickscope$time(Entity entity, Operation<Void> original) {
        if (!ProfilerSession.active) {
            original.call(entity);
            return;
        }
        long start = System.nanoTime();
        try {
            original.call(entity);
        } finally {
            ProfilerSession.recordEntity((ServerLevel) (Object) this, entity, System.nanoTime() - start);
        }
    }
}

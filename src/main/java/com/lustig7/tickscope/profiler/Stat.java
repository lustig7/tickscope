package com.lustig7.tickscope.profiler;

import net.minecraft.resources.ResourceLocation;

/** Accumulated tick time for one key (block entity type, chunk or position). */
public final class Stat {
    public long nanos;
    public int ticks;
    /** Block entity type, only set for position stats. */
    public ResourceLocation type;

    public void add(long n) {
        nanos += n;
        ticks++;
    }

    public double millis() {
        return nanos / 1_000_000.0;
    }
}

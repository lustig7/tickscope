package com.lustig7.tickscope.profiler;

import net.minecraft.resources.ResourceLocation;

/** Accumulated tick time for one key (block entity type, chunk or position). */
public final class Stat {
    public long nanos;
    public int ticks;
    /** Block entity type, only set for position stats. */
    public ResourceLocation type;

    private long tickNanos;
    private int tickIndex = -1;
    private long worstTickNanos;

    /** @param tick index of the current server tick, so time is summed per tick for the worst-tick figure */
    public void add(long n, int tick) {
        nanos += n;
        ticks++;
        if (tick != tickIndex) {
            worstTickNanos = Math.max(worstTickNanos, tickNanos);
            tickNanos = 0;
            tickIndex = tick;
        }
        tickNanos += n;
    }

    /** Most time this key used up within one single server tick. 0 if not tracked. */
    public long worstTickNanos() {
        return Math.max(worstTickNanos, tickNanos);
    }

    public double worstTickMillis() {
        return worstTickNanos() / 1_000_000.0;
    }

    public double millis() {
        return nanos / 1_000_000.0;
    }
}

package com.lustig7.tickscope.profiler;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * Time spent in world generation steps. Generation runs on worker threads, so this is thread safe
 * and kept apart from the tick time numbers: it does not block the server tick directly.
 */
public final class WorldgenStats {
    public static final class Phase {
        public final LongAdder nanos = new LongAdder();
        public final LongAdder calls = new LongAdder();
    }

    private static final Map<String, Phase> PHASES = new ConcurrentHashMap<>();

    private WorldgenStats() {}

    public static void record(String phase, long nanos) {
        if (!ProfilerSession.active) return;
        Phase p = PHASES.computeIfAbsent(phase, k -> new Phase());
        p.nanos.add(nanos);
        p.calls.increment();
    }

    public static Map<String, Phase> phases() {
        return PHASES;
    }

    public static long totalNanos() {
        long sum = 0;
        for (Phase p : PHASES.values()) sum += p.nanos.sum();
        return sum;
    }

    public static void clear() {
        PHASES.clear();
    }
}

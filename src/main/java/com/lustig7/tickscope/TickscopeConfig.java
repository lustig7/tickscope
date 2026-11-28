package com.lustig7.tickscope;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config: {@code serverconfig/tickscope-server.toml}. */
public final class TickscopeConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue DEFAULT_SECONDS;
    public static final ModConfigSpec.IntValue MAX_SECONDS;
    public static final ModConfigSpec.IntValue MAX_ENTRIES;
    public static final ModConfigSpec.DoubleValue WARN_MS_PER_TICK;
    public static final ModConfigSpec.BooleanValue EXPORT_JSON;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        DEFAULT_SECONDS = b.comment("Session length used by '/tickscope start' without an argument.")
                .defineInRange("session.defaultSeconds", 30, 1, 3600);
        MAX_SECONDS = b.comment("Longest session a command may request.")
                .defineInRange("session.maxSeconds", 600, 1, 3600);
        MAX_ENTRIES = b.comment("Rows shown per ranking in chat.")
                .defineInRange("report.maxEntries", 10, 1, 50);
        WARN_MS_PER_TICK = b.comment("A block entity type (or mod) costing more than this many ms per server tick is flagged in the report.")
                .defineInRange("report.warnMsPerTick", 5.0, 0.01, 50.0);
        EXPORT_JSON = b.comment("Write a JSON report to <game dir>/tickscope/ when a session ends.")
                .define("report.exportJson", true);
        SPEC = b.build();
    }

    private TickscopeConfig() {}
}

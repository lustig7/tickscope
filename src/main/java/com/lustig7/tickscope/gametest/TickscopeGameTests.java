package com.lustig7.tickscope.gametest;

import com.lustig7.tickscope.Tickscope;
import com.lustig7.tickscope.profiler.ProfilerSession;
import com.lustig7.tickscope.profiler.Report;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Run with: ./gradlew runGameTestServer */
@GameTestHolder(Tickscope.MODID)
@PrefixGameTestTemplate(false)
public class TickscopeGameTests {
    private static final String EMPTY = "empty";
    private static final ResourceLocation FURNACE = ResourceLocation.withDefaultNamespace("furnace");

    /** A running session counts furnace ticks, ends on its own and produces a report. */
    @GameTest(template = EMPTY, batch = "session", timeoutTicks = 200)
    public static void sessionMeasuresFurnace(GameTestHelper h) {
        ProfilerSession.reset();
        h.setBlock(new BlockPos(2, 1, 2), Blocks.FURNACE);
        check(h, ProfilerSession.start(null, 1), "session should start");
        check(h, !ProfilerSession.start(null, 1), "a second start must be refused");

        h.runAfterDelay(30, () -> {
            check(h, !ProfilerSession.active, "session should have ended after 20 ticks");
            check(h, ProfilerSession.hasResult(), "session should have a result");
            check(h, ProfilerSession.elapsedTicks() == 20, "elapsed ticks = " + ProfilerSession.elapsedTicks());
            var stat = ProfilerSession.types().get(FURNACE);
            check(h, stat != null, "furnace type should be recorded, got " + ProfilerSession.types().keySet());
            check(h, stat.ticks > 0 && stat.nanos > 0, "furnace should have ticks and time");
            // Other tests may place furnaces too, so check per position: one tick per server tick at most.
            int max = ProfilerSession.positions().values().stream().mapToInt(x -> x.ticks).max().orElse(0);
            check(h, max > 0 && max <= ProfilerSession.elapsedTicks(),
                    "no double counting: busiest position ticked " + max + "x in " + ProfilerSession.elapsedTicks() + " server ticks");
            var lines = Report.summary(h.getLevel().getServer());
            check(h, lines.size() > 3, "report should have lines, got " + lines.size());
            ProfilerSession.reset();
            h.succeed();
        });
    }

    /** With no session running, nothing is recorded. */
    @GameTest(template = EMPTY, batch = "idle", timeoutTicks = 100)
    public static void idleRecordsNothing(GameTestHelper h) {
        ProfilerSession.reset();
        h.setBlock(new BlockPos(2, 1, 2), Blocks.FURNACE);
        h.runAfterDelay(10, () -> {
            check(h, ProfilerSession.types().isEmpty(), "idle profiler must record nothing");
            check(h, ProfilerSession.totalNanos() == 0, "idle total must be 0");
            h.succeed();
        });
    }

    private static void check(GameTestHelper h, boolean condition, String message) {
        if (!condition) h.fail(message);
    }
}

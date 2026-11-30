package com.lustig7.tickscope.profiler;

import com.lustig7.tickscope.Tickscope;
import com.lustig7.tickscope.TickscopeConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Collects block entity tick timings while a session is running. All state is touched from the
 * server thread only; {@link #active} is the only field the hot path reads when idle.
 */
public final class ProfilerSession {
    public record ChunkKey(ResourceKey<Level> dimension, long chunk) {}
    public record PosKey(ResourceKey<Level> dimension, long pos) {}

    /** Tick budget of one server tick in nanoseconds. */
    public static final long TICK_BUDGET_NANOS = 50_000_000L;

    /** Read on the hot path by the mixin. */
    public static volatile boolean active;

    private static final Map<ResourceLocation, Stat> TYPES = new HashMap<>();
    private static final Map<ResourceLocation, Stat> ENTITY_TYPES = new HashMap<>();
    private static final Map<ChunkKey, Stat> CHUNKS = new HashMap<>();
    private static final Map<PosKey, Stat> POSITIONS = new HashMap<>();
    private static final Map<BlockEntityType<?>, ResourceLocation> TYPE_IDS = new IdentityHashMap<>();

    private static int elapsedTicks;
    private static int targetTicks;
    private static long totalNanos;
    private static boolean hasResult;
    private static CommandSourceStack starter;

    private ProfilerSession() {}

    public static boolean hasResult() {
        return hasResult;
    }

    public static int elapsedTicks() {
        return elapsedTicks;
    }

    public static int targetTicks() {
        return targetTicks;
    }

    public static long totalNanos() {
        return totalNanos;
    }

    public static Map<ResourceLocation, Stat> types() {
        return TYPES;
    }

    public static Map<ResourceLocation, Stat> entityTypes() {
        return ENTITY_TYPES;
    }

    public static Map<ChunkKey, Stat> chunks() {
        return CHUNKS;
    }

    public static Map<PosKey, Stat> positions() {
        return POSITIONS;
    }

    /** @return false if a session is already running */
    public static boolean start(CommandSourceStack source, int seconds) {
        if (active) return false;
        clearData();
        targetTicks = Math.max(1, seconds) * 20;
        starter = source;
        hasResult = false;
        active = true;
        return true;
    }

    /** Ends a running session early. @return false if none is running */
    public static boolean stop(MinecraftServer server) {
        if (!active) return false;
        finish(server);
        return true;
    }

    public static void reset() {
        active = false;
        clearData();
        hasResult = false;
        starter = null;
        TYPE_IDS.clear();
    }

    public static void onServerTick(MinecraftServer server) {
        if (!active) return;
        elapsedTicks++;
        if (elapsedTicks >= targetTicks) finish(server);
    }

    /** Called from the mixin on the server thread. */
    public static void record(Level level, BlockPos pos, BlockEntity be, long nanos) {
        ResourceLocation id = TYPE_IDS.computeIfAbsent(be.getType(), ProfilerSession::idOf);
        totalNanos += nanos;
        TYPES.computeIfAbsent(id, k -> new Stat()).add(nanos, elapsedTicks);
        long chunk = ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
        CHUNKS.computeIfAbsent(new ChunkKey(level.dimension(), chunk), k -> new Stat()).add(nanos, elapsedTicks);
        Stat p = POSITIONS.computeIfAbsent(new PosKey(level.dimension(), pos.asLong()), k -> new Stat());
        p.type = id;
        p.add(nanos, elapsedTicks);
    }

    /** Called from the mixin on the server thread. */
    public static void recordEntity(Level level, Entity entity, long nanos) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        totalNanos += nanos;
        ENTITY_TYPES.computeIfAbsent(id, k -> new Stat()).add(nanos, elapsedTicks);
        long chunk = ChunkPos.asLong(entity.blockPosition().getX() >> 4, entity.blockPosition().getZ() >> 4);
        CHUNKS.computeIfAbsent(new ChunkKey(level.dimension(), chunk), k -> new Stat()).add(nanos, elapsedTicks);
    }

    private static ResourceLocation idOf(BlockEntityType<?> type) {
        ResourceLocation key = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
        return key != null ? key : ResourceLocation.fromNamespaceAndPath("unknown", "unknown");
    }

    private static void finish(MinecraftServer server) {
        active = false;
        hasResult = true;
        Tickscope.LOGGER.info("Tickscope session finished after {} ticks: {} ms of block entity and entity time",
                elapsedTicks, String.format(java.util.Locale.ROOT, "%.1f", totalNanos / 1_000_000.0));
        CommandSourceStack src = starter;
        starter = null;
        if (src != null) {
            for (Component line : Report.summary(server)) src.sendSystemMessage(line);
        }
        if (TickscopeConfig.EXPORT_JSON.get()) {
            try {
                java.nio.file.Path file = Report.exportJson(server);
                if (src != null) src.sendSystemMessage(Component.literal("JSON report: " + file));
            } catch (Exception e) {
                Tickscope.LOGGER.error("Could not write Tickscope JSON report", e);
            }
        }
    }

    private static void clearData() {
        TYPES.clear();
        ENTITY_TYPES.clear();
        WorldgenStats.clear();
        CHUNKS.clear();
        POSITIONS.clear();
        elapsedTicks = 0;
        targetTicks = 0;
        totalNanos = 0;
    }
}

package com.lustig7.tickscope.profiler;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.lustig7.tickscope.TickscopeConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Turns the collected stats into chat lines, hints and a JSON file. */
public final class Report {
    public enum Kind { MODS, BLOCKS, ENTITIES, CHUNKS, POSITIONS, WORLDGEN }

    private record Row(String label, Stat stat, Component action) {}

    private Report() {}

    // ---- chat ----

    public static List<Component> summary(MinecraftServer server) {
        List<Component> out = new ArrayList<>();
        int n = TickscopeConfig.MAX_ENTRIES.get();
        out.add(header(server));
        if (ProfilerSession.totalNanos() == 0) {
            out.add(Component.literal("No block entity or entity ticked during the session.").withStyle(ChatFormatting.GRAY));
            out.addAll(worldgenSection());
            return out;
        }
        out.add(section("Top mods"));
        out.addAll(render(rows(server, Kind.MODS), n));
        out.add(section("Top block entities"));
        out.addAll(render(rows(server, Kind.BLOCKS), n));
        out.add(section("Top entities"));
        out.addAll(render(rows(server, Kind.ENTITIES), n));
        out.add(section("Top chunks (click to teleport)"));
        out.addAll(render(rows(server, Kind.CHUNKS), Math.min(n, 5)));
        out.addAll(worldgenSection());
        List<Component> hints = hints(server);
        if (!hints.isEmpty()) {
            out.add(section("Hints"));
            out.addAll(hints);
        }
        out.add(Component.literal("More: /tickscope top <mods|blocks|entities|chunks|positions|worldgen> [n]").withStyle(ChatFormatting.DARK_GRAY));
        return out;
    }

    public static List<Component> top(MinecraftServer server, Kind kind, int n) {
        List<Component> out = new ArrayList<>();
        out.add(header(server));
        if (kind == Kind.WORLDGEN) out.addAll(worldgenLines());
        else out.addAll(render(rows(server, kind), n));
        return out;
    }

    /** World generation runs on worker threads, so it is shown as CPU time per phase, not per tick. */
    private static List<Component> worldgenSection() {
        List<Component> out = new ArrayList<>();
        if (WorldgenStats.phases().isEmpty()) return out;
        out.add(section("World generation (worker threads, CPU time)"));
        out.addAll(worldgenLines());
        return out;
    }

    private static List<Component> worldgenLines() {
        List<Component> out = new ArrayList<>();
        long total = Math.max(1, WorldgenStats.totalNanos());
        WorldgenStats.phases().entrySet().stream()
                .sorted(Comparator.comparingLong((Map.Entry<String, WorldgenStats.Phase> e) -> e.getValue().nanos.sum()).reversed())
                .forEach(e -> out.add(Component.literal(String.format(Locale.ROOT, "  %-12s %9.1f ms total  %5.1f%%  (%d calls)",
                        e.getKey(), e.getValue().nanos.sum() / 1_000_000.0, e.getValue().nanos.sum() * 100.0 / total,
                        e.getValue().calls.sum())).withStyle(ChatFormatting.WHITE)));
        if (out.isEmpty()) out.add(Component.literal(" (no data)").withStyle(ChatFormatting.GRAY));
        return out;
    }

    private static Component header(MinecraftServer server) {
        int ticks = Math.max(1, ProfilerSession.elapsedTicks());
        double msPerTick = ProfilerSession.totalNanos() / 1_000_000.0 / ticks;
        return Component.literal(String.format(Locale.ROOT,
                "=== Tickscope: %.1f s, %d ticks, %.2f ms/tick (%.1f%% of the 50 ms budget) ===",
                ProfilerSession.elapsedTicks() / 20.0, ProfilerSession.elapsedTicks(), msPerTick, msPerTick / 50.0 * 100.0))
                .withStyle(ChatFormatting.GOLD);
    }

    private static Component section(String title) {
        return Component.literal(title).withStyle(ChatFormatting.YELLOW);
    }

    private static List<Component> render(List<Row> rows, int n) {
        List<Component> out = new ArrayList<>();
        int ticks = Math.max(1, ProfilerSession.elapsedTicks());
        long total = Math.max(1, ProfilerSession.totalNanos());
        int i = 1;
        for (Row r : rows) {
            if (i > n) break;
            double ms = r.stat.nanos / 1_000_000.0 / ticks;
            double share = r.stat.nanos * 100.0 / total;
            MutableComponent line = Component.literal(String.format(Locale.ROOT, " %2d. %-30s %6.3f ms/t %5.1f%%",
                    i, shorten(r.label, 30), ms, share)).withStyle(ChatFormatting.WHITE);
            if (r.stat.worstTickNanos() > 0) {
                line.append(Component.literal(String.format(Locale.ROOT, "  max %.1f ms", r.stat.worstTickMillis()))
                        .withStyle(ChatFormatting.GRAY));
            }
            if (r.action != null) line.append(Component.literal("  ")).append(r.action);
            out.add(line);
            i++;
        }
        if (out.isEmpty()) out.add(Component.literal(" (no data)").withStyle(ChatFormatting.GRAY));
        return out;
    }

    private static String shorten(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    private static List<Row> rows(MinecraftServer server, Kind kind) {
        List<Row> rows = new ArrayList<>();
        switch (kind) {
            case MODS -> mods().forEach((ns, st) -> rows.add(new Row(ns, st, null)));
            case BLOCKS -> ProfilerSession.types().forEach((id, st) -> rows.add(new Row(id.toString(), st, null)));
            case ENTITIES -> ProfilerSession.entityTypes().forEach((id, st) -> rows.add(new Row(id.toString(), st, null)));
            case WORLDGEN -> { }
            case CHUNKS -> ProfilerSession.chunks().forEach((k, st) -> {
                int cx = (int) k.chunk(), cz = (int) (k.chunk() >> 32);
                int x = cx * 16 + 8, z = cz * 16 + 8;
                int y = surfaceY(server, k.dimension(), x, z);
                rows.add(new Row(String.format(Locale.ROOT, "%s [%d, %d]", dimName(k.dimension()), cx, cz), st,
                        tpButton(k.dimension(), x, y, z)));
            });
            case POSITIONS -> ProfilerSession.positions().forEach((k, st) -> {
                BlockPos p = BlockPos.of(k.pos());
                rows.add(new Row(String.format(Locale.ROOT, "%s %s @ %d %d %d", dimName(k.dimension()), shortId(st.type), p.getX(), p.getY(), p.getZ()),
                        st, tpButton(k.dimension(), p.getX(), p.getY() + 1, p.getZ())));
            });
        }
        rows.sort(Comparator.comparingLong((Row r) -> r.stat.nanos).reversed());
        return rows;
    }

    private static Map<String, Stat> mods() {
        Map<String, Stat> mods = new HashMap<>();
        java.util.function.BiConsumer<ResourceLocation, Stat> add = (id, st) -> {
            Stat m = mods.computeIfAbsent(id.getNamespace(), k -> new Stat());
            m.nanos += st.nanos;
            m.ticks += st.ticks;
        };
        ProfilerSession.types().forEach(add);
        ProfilerSession.entityTypes().forEach(add);
        return mods;
    }

    private static int surfaceY(MinecraftServer server, ResourceKey<Level> dim, int x, int z) {
        ServerLevel level = server.getLevel(dim);
        if (level == null) return 100;
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 1;
    }

    private static String dimName(ResourceKey<Level> dim) {
        return shortId(dim.location());
    }

    /** Drops the "minecraft:" prefix to keep chat lines short. */
    private static String shortId(ResourceLocation id) {
        return id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
    }

    private static Component tpButton(ResourceKey<Level> dim, int x, int y, int z) {
        String cmd = String.format(Locale.ROOT, "/tickscope tp %s %d %d %d", dim.location(), x, y, z);
        return Component.literal("[tp]").withStyle(Style.EMPTY
                .withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Teleport here"))));
    }

    // ---- hints ----

    public static List<Component> hints(MinecraftServer server) {
        List<Component> out = new ArrayList<>();
        int ticks = Math.max(1, ProfilerSession.elapsedTicks());
        long total = ProfilerSession.totalNanos();
        if (total == 0) return out;
        double warn = TickscopeConfig.WARN_MS_PER_TICK.get();

        List<Row> mods = rows(server, Kind.MODS);
        Row topMod = mods.get(0);
        double modMs = topMod.stat.nanos / 1_000_000.0 / ticks;
        double modShare = topMod.stat.nanos * 100.0 / total;
        if (modShare >= 30 && mods.size() > 1) {
            String worstType = java.util.stream.Stream.concat(ProfilerSession.types().entrySet().stream(), ProfilerSession.entityTypes().entrySet().stream())
                    .filter(e -> e.getKey().getNamespace().equals(topMod.label))
                    .max(Comparator.comparingLong(e -> e.getValue().nanos))
                    .map(e -> e.getKey().toString()).orElse("?");
            out.add(hint(String.format(Locale.ROOT, "Mod '%s' causes %.0f%% of measured block entity time, mostly '%s'. Reduce how many of those you run or check the mod's config.",
                    topMod.label, modShare, worstType)));
        }
        if (modMs > warn) {
            out.add(hint(String.format(Locale.ROOT, "'%s' costs %.2f ms per tick, above the warning threshold of %.2f ms.", topMod.label, modMs, warn)));
        }
        List<Row> chunks = rows(server, Kind.CHUNKS);
        if (!chunks.isEmpty()) {
            Row c = chunks.get(0);
            double share = c.stat.nanos * 100.0 / total;
            if (share >= 25 && chunks.size() > 1) {
                out.add(hint(String.format(Locale.ROOT, "Chunk %s alone causes %.0f%% of all measured time. ", c.label, share)));
            }
        }
        return out;
    }

    private static Component hint(String text) {
        return Component.literal(" - " + text).withStyle(ChatFormatting.RED);
    }

    // ---- json ----

    public static Path exportJson(MinecraftServer server) throws IOException {
        JsonObject root = new JsonObject();
        int ticks = Math.max(1, ProfilerSession.elapsedTicks());
        JsonObject meta = new JsonObject();
        meta.addProperty("ticks", ProfilerSession.elapsedTicks());
        meta.addProperty("seconds", ProfilerSession.elapsedTicks() / 20.0);
        meta.addProperty("totalMs", ProfilerSession.totalNanos() / 1_000_000.0);
        meta.addProperty("msPerTick", ProfilerSession.totalNanos() / 1_000_000.0 / ticks);
        root.add("meta", meta);
        root.add("mods", array(rows(server, Kind.MODS), ticks, Integer.MAX_VALUE));
        root.add("blockEntities", array(rows(server, Kind.BLOCKS), ticks, Integer.MAX_VALUE));
        root.add("entities", array(rows(server, Kind.ENTITIES), ticks, Integer.MAX_VALUE));
        JsonArray gen = new JsonArray();
        WorldgenStats.phases().forEach((name, p) -> {
            JsonObject o = new JsonObject();
            o.addProperty("name", name);
            o.addProperty("totalMs", p.nanos.sum() / 1_000_000.0);
            o.addProperty("calls", p.calls.sum());
            gen.add(o);
        });
        root.add("worldgen", gen);
        root.add("chunks", array(rows(server, Kind.CHUNKS), ticks, 100));
        root.add("positions", array(rows(server, Kind.POSITIONS), ticks, 100));

        Path dir = FMLPaths.GAMEDIR.get().resolve("tickscope");
        Files.createDirectories(dir);
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path file = dir.resolve("tickscope-report-" + stamp + ".json");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Files.writeString(file, gson.toJson(root), StandardCharsets.UTF_8);
        return file;
    }

    private static JsonArray array(List<Row> rows, int ticks, int limit) {
        JsonArray arr = new JsonArray();
        int i = 0;
        for (Row r : rows) {
            if (i++ >= limit) break;
            JsonObject o = new JsonObject();
            o.addProperty("name", r.label);
            o.addProperty("msPerTick", r.stat.nanos / 1_000_000.0 / ticks);
            o.addProperty("totalMs", r.stat.nanos / 1_000_000.0);
            o.addProperty("ticks", r.stat.ticks);
            if (r.stat.worstTickNanos() > 0) o.addProperty("worstTickMs", r.stat.worstTickMillis());
            arr.add(o);
        }
        return arr;
    }

    /** Parses a report kind name; null if unknown. */
    public static Kind kindOf(String s) {
        try {
            return Kind.valueOf(s.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @SuppressWarnings("unused")
    private static ResourceLocation unused() {
        return null;
    }
}

package com.lustig7.tickscope.command;

import com.lustig7.tickscope.TickscopeConfig;
import com.lustig7.tickscope.profiler.ProfilerSession;
import com.lustig7.tickscope.profiler.Report;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Set;

public final class TickscopeCommand {
    private TickscopeCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("tickscope")
                .requires(s -> s.hasPermission(2));

        root.then(Commands.literal("start")
                .executes(c -> start(c, TickscopeConfig.DEFAULT_SECONDS.get()))
                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                        .executes(c -> start(c, IntegerArgumentType.getInteger(c, "seconds")))));

        root.then(Commands.literal("stop").executes(c -> {
            if (!ProfilerSession.stop(c.getSource().getServer())) {
                c.getSource().sendFailure(Component.literal("No Tickscope session is running."));
                return 0;
            }
            return 1;
        }));

        root.then(Commands.literal("report").executes(c -> {
            if (!ensureResult(c.getSource())) return 0;
            Report.summary(c.getSource().getServer()).forEach(l -> c.getSource().sendSystemMessage(l));
            return 1;
        }));

        var top = Commands.literal("top");
        for (Report.Kind kind : Report.Kind.values()) {
            String name = kind.name().toLowerCase(java.util.Locale.ROOT);
            top.then(Commands.literal(name)
                    .executes(c -> top(c, kind, TickscopeConfig.MAX_ENTRIES.get()))
                    .then(Commands.argument("n", IntegerArgumentType.integer(1, 100))
                            .executes(c -> top(c, kind, IntegerArgumentType.getInteger(c, "n")))));
        }
        root.then(top);

        root.then(Commands.literal("tp")
                .then(Commands.argument("dimension", ResourceLocationArgument.id())
                        .then(Commands.argument("x", IntegerArgumentType.integer())
                                .then(Commands.argument("y", IntegerArgumentType.integer())
                                        .then(Commands.argument("z", IntegerArgumentType.integer())
                                                .executes(TickscopeCommand::teleport))))));

        d.register(root);
    }

    private static int start(CommandContext<CommandSourceStack> c, int seconds) {
        int capped = Math.min(seconds, TickscopeConfig.MAX_SECONDS.get());
        if (!ProfilerSession.start(c.getSource(), capped)) {
            c.getSource().sendFailure(Component.literal("A Tickscope session is already running. Use /tickscope stop."));
            return 0;
        }
        c.getSource().sendSuccess(() -> Component.literal("Tickscope is measuring block entities, entities and world generation for " + capped
                + " s. The report appears here when it ends.").withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int top(CommandContext<CommandSourceStack> c, Report.Kind kind, int n) {
        if (!ensureResult(c.getSource())) return 0;
        Report.top(c.getSource().getServer(), kind, n).forEach(l -> c.getSource().sendSystemMessage(l));
        return 1;
    }

    private static boolean ensureResult(CommandSourceStack src) {
        if (ProfilerSession.active) {
            src.sendFailure(Component.literal("Session still running. Wait for it to end or use /tickscope stop."));
            return false;
        }
        if (!ProfilerSession.hasResult()) {
            src.sendFailure(Component.literal("No data yet. Run /tickscope start first."));
            return false;
        }
        return true;
    }

    private static int teleport(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        ResourceLocation id = ResourceLocationArgument.getId(c, "dimension");
        ServerLevel level = c.getSource().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (level == null) {
            c.getSource().sendFailure(Component.literal("Unknown dimension " + id));
            return 0;
        }
        int x = IntegerArgumentType.getInteger(c, "x");
        int y = IntegerArgumentType.getInteger(c, "y");
        int z = IntegerArgumentType.getInteger(c, "z");
        player.teleportTo(level, x + 0.5, y, z + 0.5, Set.of(), player.getYRot(), player.getXRot());
        return 1;
    }
}

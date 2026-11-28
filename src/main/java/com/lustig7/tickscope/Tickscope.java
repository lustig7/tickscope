package com.lustig7.tickscope;

import com.lustig7.tickscope.command.TickscopeCommand;
import com.lustig7.tickscope.profiler.ProfilerSession;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

@Mod(Tickscope.MODID)
public class Tickscope {
    public static final String MODID = "tickscope";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Tickscope(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, TickscopeConfig.SPEC);

        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> TickscopeCommand.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> ProfilerSession.onServerTick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> ProfilerSession.reset());
    }
}

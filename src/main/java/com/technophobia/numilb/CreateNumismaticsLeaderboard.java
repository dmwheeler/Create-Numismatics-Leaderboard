package com.technophobia.numilb;

import com.mojang.logging.LogUtils;
import com.technophobia.numilb.command.LeaderboardCommands;
import com.technophobia.numilb.service.LeaderboardService;
import org.slf4j.Logger;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

@Mod(CreateNumismaticsLeaderboard.MODID)
public class CreateNumismaticsLeaderboard {
    public static final String MODID = "numilb";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CreateNumismaticsLeaderboard(IEventBus modEventBus, ModContainer modContainer) {
        NeoForge.EVENT_BUS.register(this);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        if (!Config.enabled()) {
            return;
        }
        LeaderboardService.get(event.getServer()).initialize();
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        if (Config.enabled()) {
            LeaderboardCommands.register(event.getDispatcher());
        }
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        if (Config.enabled()) {
            LeaderboardService.get(event.getServer()).onServerTick();
        }
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (Config.enabled() && !event.getEntity().level().isClientSide()) {
            LeaderboardService.get(event.getEntity().getServer()).refreshPlayerAsync(event.getEntity().getUUID());
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (Config.enabled() && !event.getEntity().level().isClientSide()) {
            LeaderboardService.get(event.getEntity().getServer()).refreshPlayerAsync(event.getEntity().getUUID());
        }
    }
}

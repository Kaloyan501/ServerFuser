package com.kaloyandonev.serverfuser;


import com.kaloyandonev.serverfuser.Interconnect.InterconnectClient;
import com.kaloyandonev.serverfuser.Presence.PresenceCache;
import com.kaloyandonev.serverfuser.config.ConfigNeo;
import com.kaloyandonev.serverfuser.helpers.presence.PresenceHelper;
import com.kaloyandonev.serverfuser.helpers.presence.SleepAnnouncer;
import com.kaloyandonev.serverfuser.helpers.transfer.TransferHandlers.EntityTransfer;
import com.kaloyandonev.serverfuser.helpers.transfer.TransferHandlers.PlayerTransfer;
import com.mojang.brigadier.Command;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

@Mod(value = Constants.MOD_ID, dist = Dist.DEDICATED_SERVER)
@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.DEDICATED_SERVER)
public class ServerFuser {
    static volatile boolean fatal = false;

    public static volatile InterconnectClient interconnectClient;


    public ServerFuser(@NotNull IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, ConfigNeo.SPEC);
        modEventBus.addListener(this::onCommonSetup);
        PresenceCache.onChange(() -> {
            MinecraftServer s = ServerLifecycleHooks.getCurrentServer();
            if (s != null) s.execute(() -> SleepAnnouncer.update(s));
        });
    }

    private void onCommonSetup(FMLCommonSetupEvent event){
        try {
            interconnectClient =
                    new InterconnectClient(ConfigNeo.HOST.get(), ConfigNeo.PORT.get(), ConfigNeo.PROXY_LOSS_TIMEOUT.get(), () -> {
                        MinecraftServer s = ServerLifecycleHooks.getCurrentServer();
                        if (s != null) s.halt(false);
                        else fatal = true;
                    });
            byte[] modSetHash = ModSetHash.compute(FMLPaths.MODSDIR.get());
            interconnectClient.start(modSetHash, ServerLifecycleHooks::getCurrentServer);
        } catch (Exception e) {
            Constants.LOG.error(e.toString());
            fatal = true;
        }
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("serverfuser")
                        .requires(src -> src.hasPermission(4))
                        .then(Commands.literal("sendPlayerFile")
                                .then(Commands.argument("receiverUuid", UuidArgument.uuid())
                                    .then(Commands.argument("playerUuid", UuidArgument.uuid())
                                        .executes(ctx -> {
                                            UUID playerUuid = UuidArgument.getUuid(ctx, "playerUuid");
                                            UUID recieverUuid = UuidArgument.getUuid(ctx, "receiverUuid");
                                            if (!PlayerTransfer.sendSaveFile(playerUuid, recieverUuid)) {
                                                ctx.getSource().sendFailure(Component.literal("Transfer not started, see the server log"));
                                                return 0;
                                            }
                                            return Command.SINGLE_SUCCESS;
                                        }))))
                        .then(Commands.literal("sendMob")
                                .then(Commands.argument("receiverUuid", UuidArgument.uuid())
                                    .then(Commands.argument("entity", EntityArgument.entity())
                                        .executes(ctx -> {
                                            UUID entityUuid = EntityArgument.getEntity(ctx, "entity").getUUID();
                                            UUID recieverUuid = UuidArgument.getUuid(ctx, "receiverUuid");
                                            if (!EntityTransfer.sendEntity(entityUuid, recieverUuid)) {
                                                ctx.getSource().sendFailure(Component.literal("Transfer not started, see the server log"));
                                                return 0;
                                            }
                                            return Command.SINGLE_SUCCESS;
                                        }))))
        );
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        if (fatal) throw new IllegalStateException("ServerFuser: rejected by the interconnect, refusing to start");
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        PlayerTransfer.onLogout(e.getEntity().getUUID());
    }
}
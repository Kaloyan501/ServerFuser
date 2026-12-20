package com.kaloyandonev.serverFuserVelocity;

import com.google.inject.Inject;
import com.kaloyandonev.serverFuserVelocity.Commands.Admin;
import com.kaloyandonev.serverFuserVelocity.Interconnect.TCP;
import com.kaloyandonev.serverFuserVelocity.PacketHandler.PresenceHandler;
import com.kaloyandonev.serverFuserVelocity.Presence.PresenceListener;
import com.velocitypowered.api.command.BrigadierCommand;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Dependency;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.configurate.ConfigurationNode;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Plugin(id = "serverfuservelocity", name = "ServerFuserVelocity", version = "1.0-SNAPSHOT", dependencies = {@Dependency(id = "velocity-scoreboard-api", optional = true)})
public class ServerFuserVelocity {

    public static Logger logger;
    public static ProxyServer proxy;
    private final Path dataDir;
    public static ConfigurationNode config;

    private static volatile long interconnectStartedAtNanos;
    private static volatile Thread interconnectThread;

    public static @Nullable UUID authorityShard;
    public static Boolean syncGamerules;

    @Inject
    public ServerFuserVelocity(ProxyServer server, Logger logger, @DataDirectory Path dataDir) {
        ServerFuserVelocity.proxy = server;
        ServerFuserVelocity.logger = logger;
        this.dataDir = dataDir;
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        try {
            config = Config.loadConfig(dataDir);
        }catch (IOException e) {
            ServerFuserVelocity.logger.error(e.toString());
        }

        String s = config.node("serverfuser-proxy", "authorityShard").getString();
        if (s != null && !s.isBlank()) {
            try {authorityShard = UUID.fromString(s.trim());}
            catch (IllegalArgumentException e) { logger.warn("authorityShard is not a valid UUID: {}", s);}
        }

        syncGamerules = config.node("serverfuser-proxy", "syncGameRules").getBoolean();


        Thread t = new Thread(() -> {
            interconnectStartedAtNanos = System.nanoTime();

            try {
                TransferRouter.startSweeper();
                TCP.createInterconnectSocket(
                        config.node("serverfuser-proxy", "port").getInt()
                );
            } catch (Exception e) {
                logger.error("Interconnect has blown up.", e);
            }
        }, "ServerFuser-Interconnect-Listener");

        t.setDaemon(true);
        interconnectThread = t;
        t.start();


        CommandManager commandManager = proxy.getCommandManager();
        BrigadierCommand commandToRegister = Admin.createAdminCommand(proxy, this);
        CommandMeta commandMeta = commandManager.metaBuilder(commandToRegister)
                .aliases("serverfuserinterconnect")
                .plugin(this)
                .build();
        commandManager.register(commandMeta, commandToRegister);

        proxy.getEventManager().register(this, new PresenceListener());
    }

    public static Optional<RegisteredServer> serverFor(UUID shardId) {
        String name = config.node("serverfuser-proxy", "shards", shardId.toString()).getString();
        if (name == null) {
            logger.warn("No Velocity server mapped for shard {} (serverfuser-proxy.shards)", shardId);
            return Optional.empty();
        }
        Optional<RegisteredServer> rs = proxy.getServer(name);
        if (rs.isEmpty()) logger.warn("Shard {} maps to '{}', which isn't registered in velocity.toml", shardId, name);
        return rs;
    }


    public static String getInterconnectUptime() {
        if (interconnectStartedAtNanos == 0 || !interconnectThread.isAlive()) {
            return "00:00:00";
        }

        long seconds = (System.nanoTime() - interconnectStartedAtNanos)
                / 1_000_000_000L;

        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long remainingSeconds = seconds % 60;

        return String.format(
                "%02d:%02d:%02d",
                hours, minutes, remainingSeconds
        );
    }
}

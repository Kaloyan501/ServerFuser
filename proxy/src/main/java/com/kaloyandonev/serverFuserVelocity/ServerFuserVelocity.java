package com.kaloyandonev.serverFuserVelocity;

import com.google.inject.Inject;
import com.kaloyandonev.serverFuserVelocity.Interconnect.TCP;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.slf4j.Logger;
import org.spongepowered.configurate.ConfigurationNode;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

@Plugin(id = "serverfuservelocity", name = "ServerFuserVelocity", version = "1.0-SNAPSHOT")
public class ServerFuserVelocity {

    public static Logger logger;
    public static ProxyServer proxy;
    private final Path dataDir;
    public static ConfigurationNode config;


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
        Thread t = new Thread(() -> {
            try {
                TransferRouter.startSweeper();
                TCP.createInterconnectSocket(config.node("serverfuser-proxy", "port").getInt());
            } catch (Exception e) {
                logger.error("Interconnect has blown up.", e);
            }
        }, "ServerFuser-Interconnect-Listener");
        t.setDaemon(true);
        t.start();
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

}

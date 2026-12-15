package com.kaloyandonev.serverFuserVelocity;

import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;

public class Config {
    public static ConfigurationNode loadConfig(Path dataDir) throws IOException {
        Files.createDirectories(dataDir);
        Path configFile = dataDir.resolve("serverfuser-proxy-config.yml");

        YamlConfigurationLoader loader = YamlConfigurationLoader.builder()
                .path(configFile)
                .build();

        CommentedConfigurationNode config = Files.exists(configFile) ? loader.load() : loader.createNode();
        boolean dirty = false;

        ConfigurationNode port = config.node("serverfuser-proxy", "port");
        if (port.virtual()) {
            port.set(6666);
            dirty = true;
        }

        CommentedConfigurationNode shards = config.node("serverfuser-proxy", "shards");
        if (shards.virtual()) {
            shards.comment("""
                    Shard UUID -> Velocity server name (the name from velocity.toml [servers]).
                    The UUID is in the shard's config/serverfuser-shard-id.txt. Keep it lowercase.
                    Example:
                      05872346-6c55-46d7-b1d4-9de64da1ae96: survival""");
            shards.raw(new LinkedHashMap<>());   // empty map, so the key and the comment get written
            dirty = true;
        }

        CommentedConfigurationNode authorityShard = config.node("serverfuser-proxy", "authorityShard");
        if (authorityShard.virtual()) {
            authorityShard.comment("""
                    Shard UUID of the authoritative shard, by which all other shards sync time,
                    weather, gamerules (if sync is enabled), sleeping and others.
                    
                    Set the UUID to a shard you are confident will always be online when the network starts up.
                    """);
            authorityShard.set("!!!CHANGE-ME!!!");
            dirty = true;
        }
        CommentedConfigurationNode syncGameRules = config.node("serverfuser-proxy", "syncGameRules");
        if (syncGameRules.virtual()) {
            syncGameRules.set(true);
            dirty = true;
        }

        if (dirty) loader.save(config);
        return config;
    }
}
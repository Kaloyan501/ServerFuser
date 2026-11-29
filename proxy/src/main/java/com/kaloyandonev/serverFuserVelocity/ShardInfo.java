package com.kaloyandonev.serverFuserVelocity;

import org.jetbrains.annotations.Nullable;

import java.util.*;

import static com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants.CONNECTIONS;
import static com.kaloyandonev.serverFuserVelocity.ServerFuserVelocity.*;

public class ShardInfo {
    public record ShardInfoRecord(UUID uuid, @Nullable String name, boolean connected, boolean registered) {}

    public static List<ShardInfoRecord> shardInfos() {
        Map<UUID, ShardInfoRecord> out = new LinkedHashMap<>();

        // 1. Everything in serverfuser-proxy.shards (uuid -> velocity server name)
        config.node("serverfuser-proxy", "shards").childrenMap().forEach((key, node) -> {
            UUID uuid;
            try { uuid = UUID.fromString(key.toString()); }
            catch (IllegalArgumentException e) { logger.warn("Bad shard UUID in config: {}", key); return; }
            String name = node.getString();
            out.put(uuid, new ShardInfoRecord(uuid, name,
                    CONNECTIONS.containsKey(uuid),
                    name != null && proxy.getServer(name).isPresent()));
        });

        // 2. Connected shards that aren't in the config map
        for (UUID uuid : CONNECTIONS.keySet())
            out.putIfAbsent(uuid, new ShardInfoRecord(uuid, null, true, false));

        return new ArrayList<>(out.values());
    }
}

package com.kaloyandonev.serverFuserVelocity.PacketHandler;

import com.kaloyandonev.serverFuserVelocity.Interconnect.ShardConnection;
import com.kaloyandonev.serverFuserVelocity.ServerFuserVelocity;

import java.io.IOException;

import static com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants.CONNECTIONS;

public class ChatHandler {
    /** Relays the raw CHAT frame to every connected shard except the one it came from. */
    public static void handle(byte[] body, ShardConnection from) {
        for (ShardConnection sc : CONNECTIONS.values()) {
            if (sc == from) continue;
            try {
                sc.send(body);
            } catch (IOException e) {
                ServerFuserVelocity.logger.warn("Chat relay to shard {} failed: {}", sc.shardId(), e.toString());
            }
        }
    }
}
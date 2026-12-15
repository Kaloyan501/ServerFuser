package com.kaloyandonev.serverFuserVelocity.PacketHandler;

import com.kaloyandonev.serverFuserVelocity.Interconnect.ShardConnection;
import com.kaloyandonev.serverFuserVelocity.ServerFuserVelocity;
import com.kaloyandonev.serverfuser.Interconnect.InterconnectClient;
import com.kaloyandonev.serverfuser.MessageTypes;

import java.io.IOException;

import static com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants.CONNECTIONS;

public final class SyncRelay {
    private static volatile byte[] lastTime, lastWeather, lastGameRules;

    public static void handle(ShardConnection from, byte[] body) {
        if (!from.shardId().equals(ServerFuserVelocity.authorityShard)) return;   // only the authority may set these
        switch (body[0]) {
            case MessageTypes.TIME -> lastTime = body;
            case MessageTypes.WEATHER -> lastWeather = body;
            case MessageTypes.GAME_RULES -> {
                if (!InterconnectClient.isSyncGamerules()){
                    return;
                }
                lastGameRules = body;
            }
            default -> throw new IllegalStateException("SyncRelay not wired for packet id " + body[0]);
        }
        for (ShardConnection c : CONNECTIONS.values())
            if (c != from) try { c.send(body); } catch (IOException ignored) { }
    }

    /** Call right after the HS_OK reply, so a joining shard doesn't wait for the next publish. */
    public static void sendCached(ShardConnection c) throws IOException {
        byte[] t = lastTime, w = lastWeather, g = lastGameRules;
        if (t != null) c.send(t);
        if (w != null) c.send(w);
        if (g != null) c.send(g);
    }
}

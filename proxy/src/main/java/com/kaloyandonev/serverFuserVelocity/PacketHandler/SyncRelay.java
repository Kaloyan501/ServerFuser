package com.kaloyandonev.serverFuserVelocity.PacketHandler;

import com.kaloyandonev.serverFuserVelocity.Interconnect.ShardConnection;
import com.kaloyandonev.serverFuserVelocity.ServerFuserVelocity;
import com.kaloyandonev.serverfuser.MessageTypes;

import java.io.IOException;

import static com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants.CONNECTIONS;

public final class SyncRelay {
    private static volatile byte[] lastTime, lastWeather;

    public static void handle(ShardConnection from, byte[] body) {
        if (!from.shardId().equals(ServerFuserVelocity.authorityShard)) return;   // only the authority may set these
        if (body[0] == MessageTypes.TIME) lastTime = body; else lastWeather = body;
        for (ShardConnection c : CONNECTIONS.values())
            if (c != from) try { c.send(body); } catch (IOException ignored) { }
    }

    /** Call right after the HS_OK reply, so a joining shard doesn't wait for the next publish. */
    public static void sendCached(ShardConnection c) throws IOException {
        byte[] t = lastTime, w = lastWeather;
        if (t != null) c.send(t);
        if (w != null) c.send(w);
    }
}

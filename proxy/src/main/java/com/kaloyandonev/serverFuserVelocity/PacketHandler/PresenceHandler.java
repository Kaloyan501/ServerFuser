package com.kaloyandonev.serverFuserVelocity.PacketHandler;

import com.kaloyandonev.serverFuserVelocity.Interconnect.ShardConnection;
import com.kaloyandonev.serverFuserVelocity.Presence.PresenceRegistry;
import com.kaloyandonev.serverFuserVelocity.ServerFuserVelocity;
import com.kaloyandonev.serverfuser.Messages.Helpers.Packets;
import com.kaloyandonev.serverfuser.Messages.PresenceSync;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants.CONNECTIONS;

public final class PresenceHandler {
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ServerFuser-Presence");
        t.setDaemon(true);
        return t;
    });

    /** Call after every PresenceRegistry put/remove. */
    public static void changed() { EXEC.execute(PresenceHandler::broadcast); }

    /** Call right after the HS_OK reply (next to SyncRelay.sendCached), so a new shard gets the roster at once. */
    public static void sendTo(ShardConnection c) {
        EXEC.execute(() -> {
            byte[] body = encode();
            if (body != null) send(c, body);
        });
    }

    private static void broadcast() {
        byte[] body = encode();
        if (body == null) return;
        for (ShardConnection c : CONNECTIONS.values()) send(c, body);
    }

    private static byte[] encode() {
        try {
            return Packets.encode(new PresenceSync(PresenceRegistry.snapshot()));
        } catch (IOException e) {
            ServerFuserVelocity.logger.error("Presence encode failed: {}", e.toString());
            return null;
        }
    }

    private static void send(ShardConnection c, byte[] body) {
        try { c.send(body); }
        catch (IOException e) { ServerFuserVelocity.logger.warn("Presence send to shard {} failed: {}", c.shardId(), e.toString()); }
    }
}
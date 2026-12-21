package com.kaloyandonev.serverFuserVelocity.Presence;

import com.kaloyandonev.serverFuserVelocity.PacketHandler.PresenceHandler;
import com.kaloyandonev.serverFuserVelocity.ServerFuserVelocity;
import com.kaloyandonev.serverfuser.Presence.Presence;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.velocitypowered.api.proxy.Player;

import java.util.UUID;

public final class PresenceListener {
    @Subscribe
    public void onConnected(ServerPostConnectEvent e) {
        Player p = e.getPlayer();
        p.getCurrentServer().ifPresent(sc -> {
            String server = sc.getServerInfo().getName();
            PresenceRegistry.put(new Presence(p.getUniqueId(), shardForServer(server), p.getUsername(), server, true, false, false));
            PresenceHandler.changed();
        });
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent e) {
        PresenceRegistry.remove(e.getPlayer().getUniqueId());
        PresenceHandler.changed();
    }

    /** Inverse of the config's shards map (shard UUID -> server name). */
    private static UUID shardForServer(String serverName) {
        for (var e : ServerFuserVelocity.config.node("serverfuser-proxy", "shards").childrenMap().entrySet()) {
            if (serverName.equals(e.getValue().getString())) {
                try { return UUID.fromString(String.valueOf(e.getKey())); }
                catch (IllegalArgumentException ignored) { }
            }
        }
        return Presence.NO_SHARD;
    }
}

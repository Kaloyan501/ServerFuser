package com.kaloyandonev.serverfuser.Interconnect;

import com.kaloyandonev.serverfuser.*;
import com.kaloyandonev.serverfuser.Messages.*;
import com.kaloyandonev.serverfuser.Messages.Helpers.Packets;
import com.kaloyandonev.serverfuser.Presence.PresenceCache;
import com.kaloyandonev.serverfuser.helpers.sleep.SleepSkip;
import com.kaloyandonev.serverfuser.helpers.sync.GameRuleIO;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.ServerLevelData;

import java.io.IOException;
import java.util.UUID;
import java.util.function.Supplier;

import static com.kaloyandonev.serverfuser.helpers.sync.GameRuleIO.readServerGamerules;
import static com.kaloyandonev.serverfuser.helpers.sync.GameRuleIO.writeServerGamerules;

/** What to do with each packet the shard receives. Stateless; the connection lifecycle stays in InterconnectClient. */
final class PacketDispatcher {
    private PacketDispatcher() {}

    static void dispatch(Packet p, Supplier<MinecraftServer> server) {
        switch (p) {      // no default: adding a Packet record is a compile error until it's handled here
            case EntityData e -> AfterTransferHandler.spawnEntity(e.nbt(), e.dimId(), status -> {
                AppliedTx.record(e.senderUUID(), e.txID(), status);   // before the ack: a query can never miss an applied tx
                sendAck(e.senderUUID(), e.txID(), status);
            }, server.get());
            case PlayerData pd -> AfterTransferHandler.spawnPlayer(pd.playerUUID(), pd.nbt(), pd.playerAdvancements(), pd.playerStats(),
                    status -> sendAck(pd.senderUUID(), pd.txID(), status), server.get());
            case TransferQuery q -> {
                MinecraftServer s = server.get();
                // Server thread: queued after any pending apply of this tx, so the answer is final
                if (s != null) s.execute(() -> sendAck(q.senderUUID(), q.txId(), AppliedTx.lookup(q.senderUUID(), q.txId())));
            }
            case TransferAck a -> Transfers.complete(a.txId(), a.status());
            case Chat c -> {
                MinecraftServer s = server.get();
                if (s != null) s.execute(() -> {
                    Component msg = Component.Serializer.fromJson(c.chatComponentJSON(), s.registryAccess());
                    if (msg != null) ChatDelivery.deliver(s, msg);
                });
            }
            case Ping ignored -> { }                      // liveness is handled by the read itself
            case HandshakeResponse ignored -> { }         // handled by InterconnectClient
            case Time t -> {
                MinecraftServer s = server.get();

                if (s != null) s.execute(() -> {
                    ServerLevelData d = (ServerLevelData) s.overworld().getLevelData();
                    d.setGameTime(t.gameTime());
                    d.setDayTime(t.dayTime());
                });
            }
            case Weather w -> {
                MinecraftServer s = server.get();

                if (s != null) s.execute(() -> {
                    ServerLevelData d = (ServerLevelData) s.overworld().getLevelData();
                    d.setRaining(w.raining());
                    d.setThundering(w.thundering());
                    d.setRainTime(w.rainTime());
                    d.setThunderTime(w.thunderTime());
                    d.setClearWeatherTime(w.clearWeatherTime());
                });
            }
            case Handshake h -> Constants.LOG.warn("[ServerFuser] unexpected Handshake from proxy");
            case GameRuleData g -> {
                MinecraftServer s = server.get();
                if (s != null) s.execute(() -> GameRuleIO.apply(s, g));
            }
            case PresenceSync ps -> PresenceCache.set(ps.players());
            case SkipNight sn -> SleepSkip.request();
            case PresenceUpdate ignored -> Constants.LOG.warn("[ServerFuser] unexpected PresenceUpdate from proxy");
        }
    }

    private static void sendAck(UUID sender, long txId, byte status) {
        try {
            InterconnectClient.send(Packets.encode(new TransferAck(sender, txId, status)));
        } catch (IOException ex) {
            Constants.LOG.error(ex.toString());
        }
    }
}
package com.kaloyandonev.serverFuserVelocity.Interconnect;

import com.kaloyandonev.serverFuserVelocity.PacketHandler.*;
import com.kaloyandonev.serverFuserVelocity.Presence.PresenceRegistry;
import com.kaloyandonev.serverFuserVelocity.ServerFuserVelocity;
import com.kaloyandonev.serverFuserVelocity.TransferRouter;
import com.kaloyandonev.serverfuser.Frames;
import com.kaloyandonev.serverfuser.MessageTypes;
import com.kaloyandonev.serverfuser.Messages.*;
import com.kaloyandonev.serverfuser.Messages.Helpers.Packets;
import com.kaloyandonev.serverfuser.Presence.Presence;
import com.velocitypowered.api.proxy.server.RegisteredServer;

import java.io.*;
import java.net.*;
import java.util.UUID;

import static com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants.CONNECTIONS;
import static com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants.PENDING;
import static com.kaloyandonev.serverFuserVelocity.ServerFuserVelocity.logger;
import static com.kaloyandonev.serverFuserVelocity.ServerFuserVelocity.proxy;
import static com.kaloyandonev.serverFuserVelocity.TransferRouter.failToSender;

public class InterconnectServer {

    static boolean isKnownBackend(InetAddress remote) {
        for (RegisteredServer rs : proxy.getAllServers()) {
            InetSocketAddress addr = rs.getServerInfo().getAddress();
            try {
                for (InetAddress known : InetAddress.getAllByName(addr.getHostString())) {
                    if (known.equals(remote)) return true;
                }
            } catch (UnknownHostException ignored) { }
        }
        return false;
    }

    public static void createInterconnectSocket(int port) throws IOException{
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("[ServerFuser Interconnect] Listening on port " + port + " ...");
            while (true) {
                Socket socket = serverSocket.accept();

                InetAddress remote = ((InetSocketAddress) socket.getRemoteSocketAddress()).getAddress();
                if (!isKnownBackend(remote)) {
                    ServerFuserVelocity.logger.info("Rejected interconnect connection from {}", remote);
                    socket.close();
                    continue;
                }

                Thread.ofVirtual().start(() -> handle(socket));
            }
        }
    }

    static void handle(Socket socket) {

        SocketAddress remote = socket.getRemoteSocketAddress();
        ShardConnection conn = null;

        try (socket; var input = new DataInputStream(new BufferedInputStream(socket.getInputStream()))) {
            socket.setSoTimeout(15_000);
            socket.setTcpNoDelay(true);
            System.out.println("Client connected: " + socket.getRemoteSocketAddress());
            while (true) {
                byte[] body = Frames.read(input);

                var d = new DataInputStream(new ByteArrayInputStream(body));
                Packet p = Packets.read(d);
                if (!(p instanceof Handshake) && conn == null) {
                    ServerFuserVelocity.logger.info("Packet {} before handshake from {}, dropping", p.id(), remote);
                    return;
                }

                switch (p) {
                    case Handshake h -> conn = HandshakeHandler.handle(h, socket);
                    case Chat c -> ChatHandler.handle(body, conn);
                    case EntityData e -> EntityHandler.handle(e, conn, body);
                    case PlayerData pd -> PlayerHandler.handle(pd, conn, body);
                    case TransferAck a -> TransferAckHandler.handle(a, conn);
                    case TransferQuery q -> TransferRouter.forward(conn, q.receiverUUID(), q.txId(), body, null);
                    case Ping ignored -> conn.send(body);
                    case Time t -> SyncRelay.handle(conn, body);
                    case Weather w -> SyncRelay.handle(conn, body);
                    case GameRuleData g -> SyncRelay.handle(conn, body);
                    case PresenceUpdate pu -> {
                        Presence cur = PresenceRegistry.byUuid(pu.presence().playerUUID());

                        if (cur == null) {
                            logger.warn("[Sleep] Rejected PresenceUpdate: unknown player {}",
                                    pu.presence().playerUUID());
                        } else if (!cur.shardUUID().equals(conn.shardId())) {
                            logger.warn("[Sleep] Rejected PresenceUpdate from shard {} for player {} (registered shard: {})",
                                    conn.shardId(), pu.presence().playerUUID(), cur.shardUUID());
                        } else {
                            Presence merged = cur.mergeReport(pu.presence());
                            if (!merged.equals(cur)) {
                                PresenceRegistry.put(merged);
                                PresenceHandler.changed();
                            }
                        }
                    }
                    default -> {}
                }
            }
        } catch (EOFException e) {
            ServerFuserVelocity.logger.warn("Client disconnected: {}", remote);
            ServerFuserVelocity.logger.warn(e.toString());
        } catch (IOException e) {
            ServerFuserVelocity.logger.error("Connection error: {}: {}", remote, e);
            ServerFuserVelocity.logger.error(e.toString());
        } finally {
            if (conn != null && CONNECTIONS.remove(conn.shardId(), conn)) {
                UUID id = conn.shardId();
                ServerFuserVelocity.logger.info("Shard {} removed", id);
                PENDING.forEach((k, v) -> {
                    if (v.target().equals(id) && PENDING.remove(k, v)) {
                        failToSender(k, MessageTypes.STATUS_UNKNOWN);
                    } else if (k.sender().equals(id)) {
                        PENDING.remove(k);
                    }
                });
            }
        }
    }
}

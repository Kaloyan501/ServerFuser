package com.kaloyandonev.serverfuser.Interconnect;

import com.kaloyandonev.serverfuser.*;
import com.kaloyandonev.serverfuser.Messages.*;
import com.kaloyandonev.serverfuser.Messages.Helpers.Packets;
import com.kaloyandonev.serverfuser.config.Config;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public final class InterconnectClient {
    private final String host;
    private final int port;
    private static final BlockingQueue<byte[]> outbox = new LinkedBlockingQueue<>(1024); // bounded
    private static volatile Socket current;
    private volatile boolean running = true;

    private static final long PING_INTERVAL_NS = TimeUnit.SECONDS.toNanos(5);
    long lastPing = System.nanoTime();

    private static final java.util.concurrent.atomic.AtomicInteger IDS =
            new java.util.concurrent.atomic.AtomicInteger();
    private final int id = IDS.incrementAndGet();
    private final UUID shardId;

    private final Runnable onFatal;
    private final long lossTimeoutNs;
    private volatile long lastLinkUpNs = System.nanoTime();
    private static volatile boolean connected = false;


    public InterconnectClient(String host, int port, int lossTimeoutSeconds, Runnable onFatal) {
        this.host = host;
        this.port = port;
        this.onFatal = onFatal;
        this.lossTimeoutNs = TimeUnit.SECONDS.toNanos(lossTimeoutSeconds);

        Constants.LOG.info("[ServerFuser #{}] created", id);
        try {
            this.shardId = Config.loadOrCreateShardId(Path.of("config", "serverfuser-shard-id.txt"));
        } catch (IOException e) {
            throw new RuntimeException("Could not load or create the shard ID", e);
        }
    }

    public static boolean isConnected() { return connected; }

    public void start(byte[] modHashSet, Supplier<MinecraftServer> server) {
        Constants.LOG.info("[ServerFuser #{}] client started: {}", id, System.identityHashCode(this));
        Thread thread = new Thread(() -> runLoop(modHashSet, server), "ServerFuser-Interconnect");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Safe to call from any thread. A full outbox means the link is stalled: it is torn down,
     * and the normal disconnect path fails all in-flight transfers.
     */
    public static void send(byte[] message) {
        if (!connected) return;
        if (outbox.offer(message)) return;
        Constants.LOG.error("[ServerFuser] Outbox full, link stalled; dropping connection");
        Socket s = current;
        if (s != null) try { s.close(); } catch (IOException ignored) { }
    }

    private void runLoop(byte[] modHashSet, Supplier<MinecraftServer> server) {
        long backoff = 1000;
        while (running) {
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(host, port), 5000);
                current = socket;
                socket.setTcpNoDelay(true);
                socket.setKeepAlive(true);
                socket.setSoTimeout(15_000);
                backoff = 1000; // reset after a successful connect

                var out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));

                var in  = new DataInputStream(socket.getInputStream());

                byte[] hs = Packets.encode(new Handshake(shardId, MessageTypes.PROTOCOL_VER, SharedConstants.getCurrentVersion().getDataVersion().getVersion(), modHashSet));

                out.writeInt(hs.length);
                out.write(hs);
                out.flush();

                // Reader runs on its own thread so writes don't block on reads
                Thread reader = new Thread(() -> readLoop(in, server), "ServerFuser-Interconnect-Reader");
                reader.setDaemon(true);
                reader.start();

                while (running && reader.isAlive()) {

                    if (System.nanoTime() - lastPing >= PING_INTERVAL_NS) {
                        byte[] ping = Packets.encode(new Ping());
                        out.writeInt(ping.length);
                        out.write(ping);
                        out.flush();
                        lastPing = System.nanoTime();
                    }

                    byte[] msg = outbox.poll(1, TimeUnit.SECONDS);
                    if (msg == null) continue;
                    out.writeInt(msg.length);
                    out.write(msg);
                    out.flush();
                }
                System.out.println("[ServerFuser #" + id + "]  write loop exited: running=" + running
                        + " readerAlive=" + reader.isAlive());
            } catch (InterruptedException e) {
                Constants.LOG.error(e.toString());
                return;
            } catch (Throwable t) {
                // connection failed or dropped: fall through to backoff
                System.out.println("[ServerFuser #" + id + "] reader ended: " + t);
            }
            finally {
                current = null;
                connected = false;
                System.out.println("[ServerFuser #" + id + "]  reader thread exiting");
                outbox.clear(); //Clear inflight. Prevents dupe glithes.
                Transfers.failAll(MessageTypes.STATUS_TARGET_OFFLINE);

            }
            if (running && System.nanoTime() - lastLinkUpNs > lossTimeoutNs) {
                Constants.LOG.error("[ServerFuser] No interconnect link for {} s, shutting down",
                        TimeUnit.NANOSECONDS.toSeconds(lossTimeoutNs));
                running = false;
                onFatal.run();
                return;
            }
            try { //noinspection BusyWait
                Thread.sleep(backoff);
            } catch (InterruptedException e) {
                return;
            }
            backoff = Math.min(backoff * 2, 5000);
        }
    }

    private static void sendAck(UUID sender, long txId, byte status) {
        try {
            send(Packets.encode(new TransferAck(sender, txId, status)));
        } catch (IOException ex) {
            Constants.LOG.error(ex.toString());
        }
    }

    private void readLoop(DataInputStream in, Supplier<MinecraftServer> server) {
        try {
            while (running) {
                int len = in.readInt();
                if (len < 1 || len > 1_048_576) throw new IOException("bad frame length " + len);
                byte[] body = new byte[len];
                in.readFully(body);

                var d = new DataInputStream(new ByteArrayInputStream(body));
                Packet p = Packets.read(d);
                onReadPacket(p, server);
            }
        } catch (Throwable t) {
            System.out.println("[ServerFuser] reader ended: " + t);
        } finally {
            try { in.close(); } catch (IOException ignored) { }
        }
    }

    private void onReadPacket(Packet p, Supplier<MinecraftServer> server) {
        if (connected) lastLinkUpNs = System.nanoTime();
        switch (p) {
            case HandshakeResponse r -> {
                if (r.status().equals(MessageTypes.HS_OK)) {
                    lastLinkUpNs = System.nanoTime();
                    connected = true;
                    Constants.LOG.info("[ServerFuser] Handshake accepted");
                } else {
                    Constants.LOG.error("[ServerFuser] Rejected by proxy: {}", r.status());
                    running = false;       // stop retrying; the config has to be fixed
                    onFatal.run();
                }
            }
            case EntityData e -> AfterTransferHandler.spawnEntity(e.nbt(), e.dimId(), status -> {
                AppliedTx.record(e.senderUUID(), e.txID(), status);   // before the ack: a query can never miss an applied tx
                sendAck(e.senderUUID(), e.txID(), status);
                }, server.get());
            case TransferQuery q -> {
                MinecraftServer s = server.get();
                // Server thread: queued after any pending apply of this tx, so the answer is final
                if (s != null) s.execute(() -> sendAck(q.senderUUID(), q.txId(), AppliedTx.lookup(q.senderUUID(), q.txId())));
            }
            case TransferAck a -> Transfers.complete(a.txId(), a.status());
            case PlayerData pd -> AfterTransferHandler.spawnPlayer(pd.playerUUID(), pd.nbt(), pd.playerAdvancements(), pd.playerStats(),
                    status -> sendAck(pd.senderUUID(), pd.txID(), status), server.get());
            case Chat c -> {
                MinecraftServer s = server.get();
                if (s != null) s.execute(() -> {
                    Component msg = Component.Serializer.fromJson(c.chatComponentJSON(), s.registryAccess());
                    if (msg != null) ChatDelivery.deliver(s, msg);
                });
            }
            case Ping ignored -> { }
            default -> System.out.println("[ServerFuser] unexpected packet " + p);
        }
    }
}
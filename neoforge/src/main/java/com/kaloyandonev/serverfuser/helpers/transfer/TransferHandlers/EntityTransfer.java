package com.kaloyandonev.serverfuser.helpers.transfer.TransferHandlers;

import com.kaloyandonev.serverfuser.Constants;
import com.kaloyandonev.serverfuser.Interconnect.InterconnectClient;
import com.kaloyandonev.serverfuser.MessageTypes;
import com.kaloyandonev.serverfuser.Messages.EntityData;
import com.kaloyandonev.serverfuser.Messages.Helpers.Packets;
import com.kaloyandonev.serverfuser.Messages.TransferQuery;
import com.kaloyandonev.serverfuser.Transfers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import static com.kaloyandonev.serverfuser.MessageTypes.statusName;
import static com.kaloyandonev.serverfuser.helpers.transfer.TransferHelper.findEntity;

public class EntityTransfer {
    public static boolean sendEntity(UUID entityUuid, UUID recieverUuid){
        MinecraftServer s = ServerLifecycleHooks.getCurrentServer();
        // Sender UUID is blank here as the ServerFuser interconnect will replace the UUID with the correct one and vouch for it on forward.
        // Avoids weird network shenanigans.
        UUID senderUuid = new UUID(0, 0);
        if (s == null) return false;
        if (!InterconnectClient.isConnected()) {
            Constants.LOG.warn("[ServerFuser] Not transferring {}: interconnect is down", entityUuid);
            return false;
        }

        try {
            CompoundTag tag = new CompoundTag();

            Entity entity = null;
            for (ServerLevel level: s.getAllLevels()) {
                entity = level.getEntity(entityUuid);
                if (entity != null) break;
            }
            if (entity == null) return false;

            entity = entity.getRootVehicle();
            ResourceKey<Level> dim = entity.level().dimension();
            String dimId = dim.location().toString();
            UUID rootUuid = entity.getUUID();
            if (!entity.save(tag)) return false;

            NbtUtils.addCurrentDataVersion(tag);
            var nbtOut = new ByteArrayOutputStream();
            NbtIo.writeCompressed(tag, nbtOut);
            byte[] nbt = nbtOut.toByteArray();

            byte[] sha = MessageDigest.getInstance("SHA-256").digest(nbt);

            long txId = ThreadLocalRandom.current().nextLong();

            Stash stash = new Stash(txId, recieverUuid, dim, tag, System.nanoTime() + DEADLINE_NS);
            entity.getSelfAndPassengers().toList().forEach(Entity::discard);   // move semantics: nothing to touch while in flight
            Transfers.register(txId).whenComplete((st, t) -> onTransferResult(s, stash, t != null ? MessageTypes.STATUS_UNKNOWN : st));
            InterconnectClient.send(Packets.encode(new EntityData(senderUuid, recieverUuid, txId, rootUuid, dimId, sha, nbt.length, nbt)));
        } catch(Exception e) {
            Constants.LOG.error(e.toString());
            return false;
        }
        return true;
    }

    private record Stash(long txId, UUID receiver, ResourceKey<Level> dim, CompoundTag tag, long deadlineNs) {}

    private static final long DEADLINE_NS = TimeUnit.MINUTES.toNanos(10);
    private static final ScheduledExecutorService RETRY = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "ServerFuser-TxResolve");
        t.setDaemon(true);
        return t;
    });

    private static boolean ambiguous(byte st) {
        return st == MessageTypes.STATUS_UNKNOWN || st == MessageTypes.STATUS_TIMEOUT;
    }

    private static void onTransferResult(MinecraftServer s, Stash st, byte status) {
        if (status == MessageTypes.STATUS_OK) return;                    // it lives on the target now; drop the stash
        if (ambiguous(status)) { query(s, st); return; }
        Constants.LOG.warn("[ServerFuser] tx {} failed ({}), restoring", st.txId(), statusName(status));
        restore(s, st);
    }

    private static void query(MinecraftServer s, Stash st) {
        if (System.nanoTime() - st.deadlineNs() > 0) {
            Constants.LOG.error("[ServerFuser] tx {} unresolved after deadline, restoring (possible duplicate on {})", st.txId(), st.receiver());
            restore(s, st);
            return;
        }
        if (!InterconnectClient.isConnected()) { retry(s, st); return; }

        byte[] q;
        try {
            q = Packets.encode(new TransferQuery(new UUID(0, 0), st.receiver(), st.txId()));
            } catch (IOException e) {
            Constants.LOG.error("[ServerFuser] tx {}: query encode failed: {}", st.txId(), e.toString());
            retry(s, st);
            return;
        }

        Transfers.register(st.txId()).whenComplete((ans, t) -> {
            byte a = t != null ? MessageTypes.STATUS_UNKNOWN : ans;
            if (a == MessageTypes.STATUS_OK) {
                Constants.LOG.info("[ServerFuser] tx {} resolved: applied on target", st.txId());
            } else if (a == MessageTypes.STATUS_TARGET_OFFLINE || ambiguous(a)) {
                retry(s, st);                                            // can't ask right now
            } else {
                Constants.LOG.info("[ServerFuser] tx {} resolved: not applied ({}), restoring", st.txId(), statusName(a));
                restore(s, st);
            }
        });
        InterconnectClient.send(q);
    }

    private static void retry(MinecraftServer s, Stash st) {
        RETRY.schedule(() -> query(s, st), 5, TimeUnit.SECONDS);
    }

    private static void restore(MinecraftServer s, Stash st) {
        s.execute(() -> {
            ServerLevel level = s.getLevel(st.dim());
            Entity e = level == null ? null : EntityType.loadEntityRecursive(st.tag(), level, x -> x);
            if (e == null || !level.tryAddFreshEntityWithPassengers(e))
                Constants.LOG.error("[ServerFuser] tx {}: could not restore entity", st.txId());
        });
    }
}

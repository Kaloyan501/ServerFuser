package com.kaloyandonev.serverfuser.helpers.transfer.TransferHandlers;

import com.kaloyandonev.serverfuser.Constants;
import com.kaloyandonev.serverfuser.Interconnect.InterconnectClient;
import com.kaloyandonev.serverfuser.MessageTypes;
import com.kaloyandonev.serverfuser.Messages.EntityData;
import com.kaloyandonev.serverfuser.Messages.Helpers.Packets;
import com.kaloyandonev.serverfuser.Messages.TransferQuery;
import com.kaloyandonev.serverfuser.Transfers;
import com.kaloyandonev.serverfuser.helpers.transfer.TxResolver;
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
import java.security.MessageDigest;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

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

            var tx = TxResolver.begin(txId, recieverUuid, () -> restoreEntity(s, dim, tag, txId));
            entity.getSelfAndPassengers().toList().forEach(Entity::discard);   // move semantics: nothing to touch while in flight
            Transfers.register(txId).whenComplete((st, t) -> TxResolver.onResult(tx, st, t));
            InterconnectClient.send(Packets.encode(new EntityData(senderUuid, recieverUuid, txId, rootUuid, dimId, sha, nbt.length, nbt)));
        } catch(Exception e) {
            Constants.LOG.error(e.toString());
            return false;
        }
        return true;
    }

    private static void restoreEntity(MinecraftServer s, ResourceKey<Level> dim, CompoundTag tag, long txId) {
        s.execute(() -> {
            ServerLevel level = s.getLevel(dim);
            Entity e = level == null ? null : EntityType.loadEntityRecursive(tag, level, x -> x);
            if (e == null || !level.tryAddFreshEntityWithPassengers(e))
                Constants.LOG.error("[ServerFuser] tx {}: could not restore entity", txId);
        });
    }
}

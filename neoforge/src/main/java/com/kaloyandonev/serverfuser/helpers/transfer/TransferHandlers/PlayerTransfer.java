package com.kaloyandonev.serverfuser.helpers.transfer.TransferHandlers;

import com.kaloyandonev.serverfuser.Constants;
import com.kaloyandonev.serverfuser.TransferState;
import com.kaloyandonev.serverfuser.Interconnect.InterconnectClient;
import com.kaloyandonev.serverfuser.MessageTypes;
import com.kaloyandonev.serverfuser.Messages.Helpers.Packets;
import com.kaloyandonev.serverfuser.Messages.PlayerData;
import com.kaloyandonev.serverfuser.Transfers;
import com.kaloyandonev.serverfuser.helpers.transfer.TxResolver;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import static com.kaloyandonev.serverfuser.helpers.transfer.GetPlayerParameters.*;
import static com.kaloyandonev.serverfuser.helpers.transfer.TransferHelper.findEntity;

public class PlayerTransfer {
    record Frozen(long txId, GameType mode, CompoundTag shoulderL, CompoundTag shoulderR, @Nullable UUID vehicle) {
    }

    static final Map<UUID, Frozen> FROZEN = new ConcurrentHashMap<>();

    public static boolean sendSaveFile(UUID playerUuid, UUID recieverUuid) {
        MinecraftServer s = ServerLifecycleHooks.getCurrentServer();
        UUID senderUuid = new UUID(0, 0);   // proxy overwrites with the real sender
        if (!InterconnectClient.isConnected()) {
            Constants.LOG.warn("[ServerFuser] Not transferring {}: interconnect is down", playerUuid);
            return false;
        }
        if (s == null) return false;
        if (!s.isSameThread()) throw new IllegalStateException("sendSaveFile must run on the server thread");

        ServerPlayer p = s.getPlayerList().getPlayer(playerUuid);   // callers are on the server thread
        if (p == null) return false;
        if (FROZEN.containsKey(playerUuid)) {
            Constants.LOG.warn("{} is already being transferred", playerUuid);
            return false;
        }
        try {
            // 1. Snapshot: real game mode, vehicle and shoulders are all captured here
            GameType mode = p.gameMode.getGameModeForPlayer();
            CompoundTag tag = p.saveWithoutId(new CompoundTag());
            NbtUtils.addCurrentDataVersion(tag);
            var nbtOut = new ByteArrayOutputStream();
            NbtIo.writeCompressed(tag, nbtOut);
            byte[] nbt = nbtOut.toByteArray();
            byte[] sha = MessageDigest.getInstance("SHA-256").digest(nbt);
            long txId = ThreadLocalRandom.current().nextLong();
            byte[] packet = Packets.encode(new PlayerData(senderUuid, recieverUuid, txId, playerUuid, mode.getId(),
                    getPlayerAdvancements(p), getPlayerStats(p), sha, nbt.length, nbt));

            // 2. Freeze, only after everything that can throw
            Entity root = p.getRootVehicle();
            UUID vehicle = (root != p && root.hasExactlyOnePlayerPassenger()) ? root.getUUID() : null;
            CompoundTag l = p.getShoulderEntityLeft().copy(), r = p.getShoulderEntityRight().copy();
            p.setShoulderEntityLeft(new CompoundTag());     // clear without spawning the parrots
            p.setShoulderEntityRight(new CompoundTag());
            p.setGameMode(GameType.SPECTATOR);              // dismounts; vehicle handled on OK
            FROZEN.put(playerUuid, new Frozen(txId, mode, l, r, vehicle));

            // 3. Register and send
            Transfers.register(txId).whenComplete((status, t) ->
                    s.execute(() -> onResult(s, playerUuid, txId, t == null ? status : MessageTypes.STATUS_TIMEOUT)));
            InterconnectClient.send(packet);
        } catch (IOException | NoSuchAlgorithmException e) {
            Constants.LOG.error(e.toString());
            return false;
        }
        return true;
    }

    /**
     * Server thread.
     */
    private static void onResult(MinecraftServer s, UUID playerUuid, long txId, byte status) {
        Constants.LOG.info("player transfer {} -> {}", txId, MessageTypes.statusName(status));
        Frozen f = FROZEN.get(playerUuid);
        if (f == null || f.txId() != txId) return;

        boolean ok = status == MessageTypes.STATUS_OK;
        if (ok || TxResolver.ambiguous(status)) {
            // OK: the proxy is switching them now. Ambiguous: the ack may have been lost on the way back,
            // but the proxy may still have switched them, so stay frozen and let the safety net decide.
            TransferState.addDeparting(playerUuid);
            if (ok && f.vehicle() != null) {
                Entity v = findEntity(s, f.vehicle());
                if (v != null && v.getPassengers().isEmpty()) v.discard();
            }
            CompletableFuture.delayedExecutor(10, TimeUnit.SECONDS).execute(() -> s.execute(() -> {
                Frozen still = FROZEN.get(playerUuid);
                if (still != null && still.txId() == txId) {
                    Constants.LOG.warn("transfer {} ({}) but {} never left, unfreezing", txId, MessageTypes.statusName(status), playerUuid);
                    unfreeze(s, playerUuid, still, false);
                }
            }));
        } else {
            unfreeze(s, playerUuid, f, true);
        }
    }

    /**
     * Server thread.
     */
    private static void unfreeze(MinecraftServer s, UUID playerUuid, Frozen f, boolean remount) {
        FROZEN.remove(playerUuid, f);
        ServerPlayer p = s.getPlayerList().getPlayer(playerUuid);
        if (p == null) return;
        p.setGameMode(f.mode());
        p.setShoulderEntityLeft(f.shoulderL());
        p.setShoulderEntityRight(f.shoulderR());
        if (remount && f.vehicle() != null) {
            Entity v = findEntity(s, f.vehicle());
            if (v != null && v.getPassengers().isEmpty()) p.startRiding(v, true);
        }
    }

    public static void onLogout(UUID playerUuid) {
        FROZEN.remove(playerUuid);
    }
}

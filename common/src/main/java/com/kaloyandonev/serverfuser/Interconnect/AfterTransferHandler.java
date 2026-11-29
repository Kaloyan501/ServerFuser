package com.kaloyandonev.serverfuser.Interconnect;

import com.kaloyandonev.serverfuser.Constants;
import com.kaloyandonev.serverfuser.TransferState;
import com.kaloyandonev.serverfuser.MessageTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.LevelResource;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import java.util.UUID;

import static com.kaloyandonev.serverfuser.AtomicWriter.writeAtomic;

public class AfterTransferHandler {
    public static void spawnEntity(byte[] nbt, String dimId, Consumer<Byte> ack, MinecraftServer s) {
        //MinecraftServer s = ServerLifecycleHooks.getCurrentServer();
        if (s == null) {
            ack.accept(MessageTypes.STATUS_INVALID_PLAYER);
            return;
        }   // pick/add a fitting status

        s.execute(() -> {
            byte status;
            try {
                CompoundTag tag = NbtIo.readCompressed(new ByteArrayInputStream(nbt), NbtAccounter.unlimitedHeap());
                ServerLevel level = s.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dimId)));
                if (level == null) {
                    status = MessageTypes.STATUS_BAD_DIMENSION;
                    } else {
                    Entity e = EntityType.loadEntityRecursive(tag, level, x -> x);
                    status = (e != null && level.tryAddFreshEntityWithPassengers(e))
                            ? MessageTypes.STATUS_OK
                            : MessageTypes.STATUS_WRITE_FAILED;
                }
            } catch (Exception ex) {
                Constants.LOG.error(ex.toString());
                status = MessageTypes.STATUS_WRITE_FAILED;
            }
            ack.accept(status);                // send TRANSFER_ACK from here, after the result is known
        });
    }

    public static void spawnPlayer(UUID playerUuid, byte[] nbt, String advancements, String stats, Consumer<Byte> ack, MinecraftServer s) {
        if (s == null) {
            ack.accept(MessageTypes.STATUS_INVALID_PLAYER);
            return;
        }

        s.execute(() -> {
            byte status;
            try {
                if (s.getPlayerList().getPlayer(playerUuid) != null) {
                    status = MessageTypes.STATUS_DUPLICATE_UUID;
                } else {
                    String id = playerUuid.toString();
                    writeAtomic(s.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(id + ".dat"), nbt);
                    writeAtomic(s.getWorldPath(LevelResource.PLAYER_ADVANCEMENTS_DIR).resolve(id + ".json"),
                            advancements.getBytes(StandardCharsets.UTF_8));
                    writeAtomic(s.getWorldPath(LevelResource.PLAYER_STATS_DIR).resolve(id + ".json"),
                            stats.getBytes(StandardCharsets.UTF_8));
                    TransferState.addArriving(playerUuid);
                    status = MessageTypes.STATUS_OK;
                }
            } catch (Exception ex) {
                Constants.LOG.error("player write failed", ex);
                status = MessageTypes.STATUS_WRITE_FAILED;
            }
            ack.accept(status);
        });

    }
}

package com.kaloyandonev.serverfuser.Messages;

import com.kaloyandonev.serverfuser.MessageTypes;
import com.kaloyandonev.serverfuser.Messages.Helpers.Wire;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public record PlayerData(UUID senderUUID, UUID recieverUUID, long txID, UUID playerUUID, int playerGameMode, String playerAdvancements, String playerStats,byte[] sha, int nbtLen, byte[] nbt) implements Packet{
    /**
     * Implementation of the Playerdata ServerFuser packet type. This packet is used when transferring a player between servers.
     * See Javadoc on Packets for more info about how to read/write a packet.
     * @param senderUUID UUID of the shard sending the player
     * @param recieverUUID UUID of the shard receiving the player
     * @param txID Unique transmit ID for tracking if the player transfer has completed successfully.
     * @param playerUUID UUID of the player
     * @param playerGameMode Game mode of the player. Stored here because during transfers, the player is set to spectator mode to prevent duplication glitches.
     * @param playerAdvancements JSON serialized data of the player's advancements.
     * @param playerStats JSON serialized data of the player's stats.
     * @param sha SHA256 of the NBT
     * @param nbtLen Length of the NBT
     * @param nbt Byte array of the NBT
     */
    public PlayerData {
        if (sha.length != 32) throw new IllegalArgumentException("sha must be 32 bytes");
    }

    public byte id() { return MessageTypes.PLAYERDATA; }
    public void write(DataOutputStream o) throws IOException {
        Wire.writeUuid(o, senderUUID);
        Wire.writeUuid(o, recieverUUID);
        o.writeLong(txID);
        Wire.writeUuid(o, playerUUID);
        o.writeInt(playerGameMode);
        Wire.writeBlob(o, playerAdvancements.getBytes(StandardCharsets.UTF_8));
        Wire.writeBlob(o, playerStats.getBytes(StandardCharsets.UTF_8));
        o.write(sha);
        o.writeInt(nbtLen);
        o.write(nbt);
    }

    public static PlayerData read(DataInputStream d) throws IOException {
        UUID senderUUID = Wire.readUuid(d);
        UUID recieverUUID = Wire.readUuid(d);
        long txID = d.readLong();
        UUID playerUUID = Wire.readUuid(d);
        int playerGameMode = d.readInt();
        String playerAdvancements = new String(Wire.readBlob(d, 1_048_576), StandardCharsets.UTF_8);
        String playerStats = new String(Wire.readBlob(d, 1_048_576), StandardCharsets.UTF_8);
        byte[] sha = new byte[32];
        d.readFully(sha);
        int nbtLen = d.readInt();
        if (nbtLen < 0 || nbtLen > d.available()) throw new IOException("bad nbt length " + nbtLen);
        byte[] nbt = new byte[nbtLen];
        d.readFully(nbt);
        return new PlayerData(senderUUID, recieverUUID, txID, playerUUID, playerGameMode, playerAdvancements, playerStats, sha, nbtLen, nbt);
    }
}


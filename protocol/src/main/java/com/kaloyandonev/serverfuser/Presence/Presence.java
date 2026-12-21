package com.kaloyandonev.serverfuser.Presence;

import com.kaloyandonev.serverfuser.Messages.Helpers.Wire;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Objects;
import java.util.UUID;

public record Presence(UUID playerUUID, UUID shardUUID, String playerName, String shardName, boolean countToSleep, boolean sleepLongEnough, boolean sleeping) {
    public static final UUID NO_SHARD = new UUID(0, 0);
    public static final int MIN_BYTES = 16 + 16 + 2 + 2 + 1 + 1 + 1;

    public Presence {
        Objects.requireNonNull(playerUUID); Objects.requireNonNull(shardUUID);
        Objects.requireNonNull(playerName); Objects.requireNonNull(shardName);
    }

    public static Presence skeleton(UUID player, String name) {
        return new Presence(player, NO_SHARD, name, "", true, false, false);
    }

    public Presence withSleep(boolean count, boolean deep, boolean sleeping) { return new Presence(playerUUID, shardUUID, playerName, shardName, count, deep, sleeping); }

    public Presence mergeReport(Presence report) {
        return new Presence(playerUUID, shardUUID, playerName, shardName,       // proxy-owned
                report.countToSleep, report.sleepLongEnough, report.sleeping);        // shard-owned
    }

    public void write(DataOutputStream o) throws IOException {
        Wire.writeUuid(o, playerUUID);
        Wire.writeUuid(o, shardUUID);
        o.writeUTF(playerName);
        o.writeUTF(shardName);
        o.writeBoolean(countToSleep);
        o.writeBoolean(sleepLongEnough);
        o.writeBoolean(sleeping);
    }

    public static Presence read(DataInputStream d) throws IOException {
        return new Presence(Wire.readUuid(d), Wire.readUuid(d), d.readUTF(), d.readUTF(), d.readBoolean(), d.readBoolean(), d.readBoolean());
    }
}
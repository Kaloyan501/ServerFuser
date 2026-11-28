package com.kaloyandonev.serverFuserVelocity.PacketHandler;

import com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants;
import com.kaloyandonev.serverFuserVelocity.Interconnect.ShardConnection;
import com.kaloyandonev.serverFuserVelocity.ServerFuserVelocity;
import com.kaloyandonev.serverfuser.MessageTypes;
import com.kaloyandonev.serverfuser.Messages.Helpers.Packets;
import com.kaloyandonev.serverfuser.Messages.PlayerData;
import com.kaloyandonev.serverfuser.Messages.TransferAck;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import static com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants.HANDOFFS;
import static com.kaloyandonev.serverFuserVelocity.TransferRouter.forward;

public class PlayerHandler {
    public static void handle(PlayerData pd, ShardConnection conn, byte[] body) throws IOException {
        byte[] calc;
        try { calc = MessageDigest.getInstance("SHA-256").digest(pd.nbt()); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
        if (!MessageDigest.isEqual(calc, pd.sha())) {
            conn.send(Packets.encode(new TransferAck(conn.shardId(), pd.txID(), MessageTypes.STATUS_CHECKSUM_INVALID)));
            return;
        }

        ServerFuserVelocity.logger.info("Got player data for playerUUID: {} with length {} and sha {}\n", pd.playerUUID().toString(), pd.nbtLen(), HexFormat.of().formatHex(pd.sha()));
        ServerFuserVelocity.logger.info(HexFormat.of().formatHex(pd.nbt()));

        HANDOFFS.put(new InterconnectRuntimeConstants.TxKey(conn.shardId(), pd.txID()), new InterconnectRuntimeConstants.Handoff(pd.playerUUID(), pd.recieverUUID()));

        forward(conn, pd.recieverUUID(), pd.txID(), body);
    }
}
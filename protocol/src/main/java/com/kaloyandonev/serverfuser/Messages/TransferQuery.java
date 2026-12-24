package com.kaloyandonev.serverfuser.Messages;

import com.kaloyandonev.serverfuser.MessageTypes;
import com.kaloyandonev.serverfuser.Messages.Helpers.Wire;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.UUID;

/**
 * Implementation of the TransferQuery ServerFuser packet type. See Javadoc on Packets for more info about how to read/write a packet.
 * Answers the question of if we have applied txID X to the target server.
 * Answered with a TransferAck
 * @param senderUUID - Sender shard UUID
 * @param receiverUUID - Receiver shard UUID
 * @param txId - Transaction ID
 */
public record TransferQuery(UUID senderUUID, UUID receiverUUID, long txId) implements Packet {
    public byte id() { return MessageTypes.TRANSFER_QUERY; }

    public void write(DataOutputStream o) throws IOException {
        Wire.writeUuid(o, senderUUID);
        Wire.writeUuid(o, receiverUUID);
        o.writeLong(txId);
    }

    public static TransferQuery read(DataInputStream d) throws IOException {
        return new TransferQuery(Wire.readUuid(d), Wire.readUuid(d), d.readLong());
    }
}
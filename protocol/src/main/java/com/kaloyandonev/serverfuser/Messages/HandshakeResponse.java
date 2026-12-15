package com.kaloyandonev.serverfuser.Messages;

import com.kaloyandonev.serverfuser.MessageTypes;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public record HandshakeResponse(String status, Boolean authority, Boolean syncGameRules) implements Packet {
    /**
     * Implementation of the HandshakeResponse ServerFuser packet type. See Javadoc on Packets for more info about how to read/write a packet.
     * @param status - status of the handshake
     * @param authority - Weather the shard connection to the Interconnect is the Time, Weather and GameRule authority.
     * @param syncGameRules - Do we sync GameRules between shards?
     */
    public HandshakeResponse {

    }
    public byte id() { return MessageTypes.HANDSHAKE_RESPONSE; }
    public void write(DataOutputStream o) throws IOException {
        o.writeUTF(status);
        o.writeBoolean(authority);
        o.writeBoolean(syncGameRules);
    }

    public static HandshakeResponse read(DataInputStream d) throws IOException {
        String status = d.readUTF();
        Boolean authority = d.readBoolean();
        Boolean syncGameRules = d.readBoolean();
        return new HandshakeResponse(status, authority, syncGameRules);
    }
}

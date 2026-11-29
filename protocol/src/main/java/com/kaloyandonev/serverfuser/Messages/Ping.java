package com.kaloyandonev.serverfuser.Messages;

import com.kaloyandonev.serverfuser.MessageTypes;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
public record Ping() implements Packet{

    /**
     * Implementation for the Ping ServerFuser packet type. Used to find a dead proxy or shard.
     * See Javadoc on Packets for more info about how to read/write a packet.
     */
    public Ping{

    }

    public byte id() {
        return MessageTypes.PING;
    }

    public void write(DataOutputStream o) throws IOException {

    }

    public static Ping read(DataInputStream d) throws IOException {
        return new Ping();
    }
}

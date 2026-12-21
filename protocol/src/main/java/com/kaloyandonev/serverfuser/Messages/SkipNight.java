package com.kaloyandonev.serverfuser.Messages;

import com.kaloyandonev.serverfuser.MessageTypes;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public record SkipNight() implements Packet {
    /**
     * Implementation of the SkipNight ServerFuser packet type. Used to request the authority shard to skip the night.
     * See Javadoc on Packets for more info about how to read/write a packet.
     */
    public SkipNight {

    }

    public byte id() { return MessageTypes.SKIP_NIGHT; }

    public void write(DataOutputStream o) {}
    public static SkipNight read(DataInputStream d) { return new SkipNight(); }
}

package com.kaloyandonev.serverfuser.Messages;

import com.kaloyandonev.serverfuser.MessageTypes;

import java.io.DataInputStream;
import java.io.DataOutput;
import java.io.DataOutputStream;
import java.io.IOException;

public record Time(long time) implements Packet{
    /**
     * Implementation of the Time ServerFuser packet type. Emitted from the interconnect to the shards periodically, to sync game time.
     * See Javadoc on Packets for more info about how to read/write a packet.
     * @param time - World time (ticks since world creation)
      */
    public Time {

    }

    public byte id() {
        return MessageTypes.TIME;
    }

    public void write(DataOutputStream o) throws IOException {
        o.writeLong(time);
    }

    public static Time read(DataInputStream d) throws IOException {
        long time = d.readLong();
        return new Time(time);
    }
}

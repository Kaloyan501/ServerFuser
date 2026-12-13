package com.kaloyandonev.serverfuser.Messages;

import com.kaloyandonev.serverfuser.MessageTypes;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public record Time(long gameTime, long dayTime) implements Packet{
    /**
     * Implementation of the Time ServerFuser packet type. Emitted from the interconnect to the shards periodically, to sync game time.
     * See Javadoc on Packets for more info about how to read/write a packet.
     * @param gameTime - World time (ticks since world creation)
     * @param dayTime - Time of Minecraft world (sunrise, sunset, etc.)
      */
    public Time {

    }

    public byte id() {
        return MessageTypes.TIME;
    }

    public void write(DataOutputStream o) throws IOException {
        o.writeLong(gameTime);
        o.writeLong(dayTime);
    }

    public static Time read(DataInputStream d) throws IOException {
        long gameTime = d.readLong();
        long dayTime = d.readLong();
        return new Time(gameTime, dayTime);
    }
}

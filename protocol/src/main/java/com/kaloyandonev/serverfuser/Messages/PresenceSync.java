package com.kaloyandonev.serverfuser.Messages;

import com.kaloyandonev.serverfuser.MessageTypes;
import com.kaloyandonev.serverfuser.Messages.Helpers.Wire;
import com.kaloyandonev.serverfuser.Presence.Presence;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.List;

public record PresenceSync(List<Presence> players) implements Packet {
    public PresenceSync { players = List.copyOf(players); }

    public byte id() { return MessageTypes.PRESENCE_SYNC; }

    public void write(DataOutputStream o) throws IOException {
        Wire.writeList(o, players, (out, p) -> p.write(out));
    }

    public static PresenceSync read(DataInputStream d) throws IOException {
        return new PresenceSync(Wire.readList(d, Presence.MIN_BYTES, Presence::read));
    }
}
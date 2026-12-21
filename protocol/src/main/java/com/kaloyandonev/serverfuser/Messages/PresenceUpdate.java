package com.kaloyandonev.serverfuser.Messages;

import com.kaloyandonev.serverfuser.MessageTypes;
import com.kaloyandonev.serverfuser.Presence.Presence;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public record PresenceUpdate(Presence presence) implements Packet{
    /**
     * Implementation of the PresenceUpdate ServerFuser packet type.
     * Used to update a Presence object in the PresenceRegistry from a follower shard (for example, when changing sleep states).
     * @param presence - Presence object to be updated.
     */
    public PresenceUpdate {

    }

    public byte id() { return MessageTypes.PRESENCE_UPDATE; }

    public void write(DataOutputStream o) throws IOException {
        presence.write(o);
    }

    public static PresenceUpdate read(DataInputStream d) throws IOException {
        Presence presence = Presence.read(d);
        return new PresenceUpdate(presence);
    }
}

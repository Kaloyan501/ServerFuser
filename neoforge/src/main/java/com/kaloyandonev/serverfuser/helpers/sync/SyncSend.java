package com.kaloyandonev.serverfuser.helpers.sync;

import com.kaloyandonev.serverfuser.Constants;
import com.kaloyandonev.serverfuser.Interconnect.InterconnectClient;
import com.kaloyandonev.serverfuser.Messages.Helpers.Packets;
import com.kaloyandonev.serverfuser.Messages.Packet;

import java.io.IOException;

public class SyncSend {
    public static void send(Packet p) {
        try { InterconnectClient.send(Packets.encode(p)); }
        catch (IOException ex) { Constants.LOG.error("[sync] encode failed: {}", ex.toString()); }
    }
}

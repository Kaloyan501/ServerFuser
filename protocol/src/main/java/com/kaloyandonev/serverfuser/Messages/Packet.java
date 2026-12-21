package com.kaloyandonev.serverfuser.Messages;

import java.io.DataOutputStream;
import java.io.IOException;


public sealed interface Packet permits
        Handshake,
        Chat,
        EntityData,
        PlayerData,
        HandshakeResponse,
        TransferAck,
        Ping,
        TransferQuery,
        Time,
        Weather,
        GameRuleData,
        PresenceSync,
        SkipNight,
        PresenceUpdate
    {
    byte id();
    void write(DataOutputStream o) throws IOException;
}

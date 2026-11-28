package com.kaloyandonev.serverFuserVelocity.PacketHandler;

import com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants;
import com.kaloyandonev.serverFuserVelocity.Interconnect.ShardConnection;
import com.kaloyandonev.serverfuser.MessageTypes;
import com.kaloyandonev.serverfuser.Messages.Helpers.Packets;
import com.kaloyandonev.serverfuser.Messages.TransferAck;

import java.io.IOException;

import static com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants.*;
import static com.kaloyandonev.serverFuserVelocity.ServerFuserVelocity.proxy;
import static com.kaloyandonev.serverFuserVelocity.ServerFuserVelocity.serverFor;

public class TransferAckHandler {
    public static void handle(TransferAck a, ShardConnection conn) throws IOException {
        var key = new InterconnectRuntimeConstants.TxKey(a.senderUUID(), a.txId());
        InterconnectRuntimeConstants.Pending pend = PENDING.get(key);
        if (pend == null || !pend.target().equals(conn.shardId())) return;
        if (!PENDING.remove(key, pend)) return;
        ShardConnection origin = CONNECTIONS.get(a.senderUUID());
        if (origin != null) origin.send(Packets.encode(a));

        InterconnectRuntimeConstants.Handoff h = HANDOFFS.remove(key);
        if (h != null && a.status() == MessageTypes.STATUS_OK) {
            proxy.getPlayer(h.player()).ifPresent(p ->
                    serverFor(h.targetShard()).ifPresent(rs ->
                            p.createConnectionRequest(rs).connect().thenAccept(r -> {
                                if (!r.isSuccessful()) { /* TODO: send UNFREEZE to origin */ }
                            })));
        }
    }
}

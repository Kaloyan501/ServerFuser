package com.kaloyandonev.serverFuserVelocity.PacketHandler;

import com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants;
import com.kaloyandonev.serverFuserVelocity.Interconnect.ShardConnection;
import com.kaloyandonev.serverfuser.MessageTypes;
import com.kaloyandonev.serverfuser.Messages.Helpers.Packets;
import com.kaloyandonev.serverfuser.Messages.TransferAck;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.io.IOException;

import static com.kaloyandonev.serverFuserVelocity.Interconnect.InterconnectRuntimeConstants.*;
import static com.kaloyandonev.serverFuserVelocity.ServerFuserVelocity.*;

public class TransferAckHandler {
    public static void handle(TransferAck a, ShardConnection conn) throws IOException {
        var key = new InterconnectRuntimeConstants.TxKey(a.senderUUID(), a.txId());
        InterconnectRuntimeConstants.Pending pend = PENDING.get(key);
        if (pend == null || !pend.target().equals(conn.shardId())) return;
        if (!PENDING.remove(key, pend)) return;
        ShardConnection origin = CONNECTIONS.get(a.senderUUID());
        if (origin != null) origin.send(Packets.encode(a));

        if (pend.player() != null && a.status() == MessageTypes.STATUS_OK) {
            proxy.getPlayer(pend.player()).ifPresent(p ->
                    serverFor(pend.target()).ifPresent(rs ->
                            p.createConnectionRequest(rs).connect().whenComplete((r, t) -> {
                                if (t != null) logger.warn("Handoff of {} to {} failed: {}", p.getUsername(), rs.getServerInfo().getName(), t.toString());
                                else if (!r.isSuccessful()) logger.warn("Handoff of {} to {} rejected: {}", p.getUsername(), rs.getServerInfo().getName(),
                                        r.getReasonComponent().map(c -> PlainTextComponentSerializer.plainText().serialize(c)).orElse(r.getStatus().toString()));
                            })));
        }
    }
}

# Handshake Subsystem

The Handshake subsystem is the starting component of initializing a Shard pool. It is used to check all vital parameters of the Shards before they are incorporated into the pool by the Interconnect.

## Operation

When the [Interconnect Client](../subsystems/interconnectclient.md) starts its main thread, after setting up the socket, in and out data streams, it send a [Handshake Packet](../packets/messages/handshake.md)  [`Code`](<src:common/src/main/java/com/kaloyandonev/serverfuser/Interconnect/InterconnectClient.java#byte[] hs = Packets.encode>)

That packet then gets recieved on the [Interconnect Server](../subsystems/interconnectserver.md) [`Code`](<src:proxy/src/main/java/com/kaloyandonev/serverFuserVelocity/Interconnect/InterconnectServer.java#case Handshake h>)

Before any actual work on the handshake is done, the [Interconnect Server](../subsystems/interconnectserver.md) check if the IP that the packet is originating from is known to Velocity (aka is it configured in velocity.toml).

Any non-handshake packet sent from a Shard before the Handshake packet drops the connection.

Operationns done by[`Handshake Handler`](<src:proxy/src/main/java/com/kaloyandonev/serverFuserVelocity/PacketHandler/HandshakeHandler.java>):

 1. Evaluates if the shard connecting is the [Authority Shard](../misc/authorityshard.md) based on the UUID configured in the [Interconnect config](../misc/interconnectconfig.md).
 2. Trips protoFlag, dataVerFlag and modHashSet if the protocol version, data version and mod hash set match respectively.
 3. If any of the flags mentioned above are NOT tripped, a [Handshake Responce](../packets/messages/handshakeresponce.md) with the respective [Status](../packets/messages/handshakeresponce.md#statuses) is sent via [`reject`](<src:proxy/src/main/java/com/kaloyandonev/serverFuserVelocity/PacketHandler/HandshakeHandler.java#private static void reject>)
 4. Checks if the baseLine parameter of the shard pool has been set. If not, sets baseLine, dataVer, modHashSet, then trips baseLineSet.
 5. Stores the new connection in conn, puts it in the CONNECTIONS list and closes the old connection.
 6. Sends a [Handshake Responce](../packets/messages/handshakeresponce.md) with the appropriate data.
 7. Sends all data cached in SyncRelay.
 8. Send all data Presence data.
 9. Return the connection.

## Handshake Responce Operation

After sending the [Handshake Packet](../packets/messages/handshake.md), the Shard awaits for the [Handshake Responce](../packets/messages/handshakeresponce.md).

When that packet is eventually recieved by the shard, [`onHandshakeResponce`](<src:common/src/main/java/com/kaloyandonev/serverfuser/Interconnect/InterconnectClient.java#private void onHandshakeResponse>) is called, which:

* If the responce has status OK, sets the initial value of lastLinkUpNs, trips the connected flag, sets if the shard is an authority and if it needs to sync game rules.
* If the responce has any other status, sets running = false, and calls the onFatal runnable, which ends the Shard.
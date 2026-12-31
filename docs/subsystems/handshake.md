# Handshake Subsystem

The Handshake subsystem is the starting component of initializing a Shard pool. It is used to check all vital parameters of the Shards before they are incorporated into the pool by the Interconnect.

## Operation

When the [Interconnect Client](../subsystems/interconnectclient.md) starts its main thread, after setting up the socket, in and out data streams, it send a [Handshake Packet](../packets/messages/handshake.md)  [`Code`](<src:common/src/main/java/com/kaloyandonev/serverfuser/Interconnect/InterconnectClient.java#byte[] hs = Packets.encode>)

That packet then gets recieved on the [Interconnect Server](../subsystems/interconnectserver.md) [`Code`](<src:proxy/src/main/java/com/kaloyandonev/serverFuserVelocity/Interconnect/InterconnectServer.java#case Handshake h>)

The information in the packet is then processed in 2 ways depending on what state the Interconnect is in.

### Processing of Handshake Packet in 0 connected shards case since startup

In the case where 0 shards have connected since startup (The shard that send the Handshake is the first one that will connect), the [`Handshake Handler`](<src:proxy/src/main/java/com/kaloyandonev/serverFuserVelocity/PacketHandler/HandshakeHandler.java>) sets the following things based off of the information in the [Handshake Packet](../packets/messages/handshake.md):

 1. Checks if the baseLine parameters of the Shard pool has already been set. If it has, it proceeds to [Normal Case](handshake.md#normal-case).
 2. Sets the baseline dataVer, modHashSet
 3. Trips the baseLineSet flag to true

### Normal case

In the case where 1 or more shards have connected since startup, the [`Handshake Handler`](<src:proxy/src/main/java/com/kaloyandonev/serverFuserVelocity/PacketHandler/HandshakeHandler.java>) does the following:

 1. Sets the [Authority Shard](../misc/authorityshard.md) based on the UUID configured in the [Interconnect config](../misc/interconnectconfig.md).
 2. Checks if the [0 connected shards case](handshake.md#processing-of-handshake-packet-in-0-connected-shards-case-since-startup) needs to be executed.
 3. Trips protoFlag, dataVerFlag and modHashSet if the protocol version, data version and mod hash set match respectively.
 4. If any of the flags mentioned above are NOT tripped, a [Handshake Responce](../packets/messages/handshakeresponce.md) with the respective [Status](../packets/messages/handshakeresponce.md#statuses) is sent via [`reject`](<src:proxy/src/main/java/com/kaloyandonev/serverFuserVelocity/PacketHandler/HandshakeHandler.java#private static void reject>)
 5. Create the ShardConnection conn, which contains the current ShardConnection.
 6. Create the ShardConnection old, which in 1 line puts the new shard connection in CONNECTIONS, but also shoves the old value in the variable.
 7. If old is not null, closes the old connection.
 8. Sends a [Handshake Responce](../packets/messages/handshakeresponce.md) with the appropriate data.
 9. Sends all data cached in SyncRelay.
 10. Send all data Presence data.
 11. Return the connection.

## Handshake Responce Operation

After sending the [Handshake Packet](../packets/messages/handshake.md), the Shard awaits for the [Handshake Responce](../packets/messages/handshakeresponce.md).

When that packet is eventually recieved by the shard, [`onHandshakeResponce`](<src:common/src/main/java/com/kaloyandonev/serverfuser/Interconnect/InterconnectClient.java#private void onHandshakeResponse>) is called, which:

* If the responce has status OK, sets the initial value of lastLinkUpNs, trips the connected flag, sets if the shard is an authority and if it needs to sync game rules.
* If the responce has any other status, sets running = false, and calls the onFatal runnable, which ends the Shard.
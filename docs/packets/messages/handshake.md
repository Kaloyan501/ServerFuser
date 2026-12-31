# Handshake

Packet used to start a handshake from the Shard to the Interconnect.
This packet is used in [Subsystem/Handshake](../../subsystems/handshake.md)

Pair packet with [Handshake Responce](../../packets/messages/handshakeresponce.md)

## Inputs
The Handshake packet requires the following data to be provided:
* ```shardUUID``` UUID of the shard trying to handshake with the interconnect
* ```protocolVer``` ServerFuser protocol version the shard is using
* ```dataVer``` The Minecraft data version the shard is using
* ```modHashSet``` A combined hash of all the mods installed on the server. 

::: warning

Mods loaded via classPath are not considered in the modHashSet and may cause weird issues.
    
:::
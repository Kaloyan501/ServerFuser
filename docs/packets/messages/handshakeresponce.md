# Handshake Responce

Packet used by the Interconnect to respond to a Shard trying to handshake with a status.

This packet is used in [Subsystem/Handshake](../../subsystem/handshake.md)

Pair packet with [Handshake](../../packets/messages/handshake.md)

## Inputs
The Handshake Responce packet requires the following data to be provided:

* ```status``` - status of the handshake
* ```authority``` - Weather the shard connection to the Interconnect is the Time, Weather and GameRule authority.
* ```syncGameRules``` - Do we sync GameRules between shards?

## Statuses

The Handshake Responce packet has a handfull of statuses that it can respond with.

* ```HS_OK``` - Everything went smoothly, Interconnect has accepted Shard.
* ```HS_PROTOCOL_MISMATCH``` - There is a mismatch between the Shard's and Interconnect's ServerFuser protocol versions. Shard was not accepted.
* ```HS_DATAVER_MISMATCH``` - Minecraft Data Version mismatch between the Shard and Interconnect expected value. Usually caused by trying to mix multiple versions of Minecraft server into one shard array, which is not supported.
* ```HS_MODHASHSET_MISMATCH``` - Mismatch between the Interconnect's expected Mod Hash Set and the one on the shard trying to connect. Resolved by matching mods on each and every shard.
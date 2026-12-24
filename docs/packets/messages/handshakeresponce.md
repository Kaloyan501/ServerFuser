# Handshake Responce

Packet used by the Interconnect to respond to a Shard trying to handshake with a status.

This packet is used in [Subsystem/Handshake](../../subsystem/handshake.md)

Pair packet with [Handshake](../../packets/messages/handshake.md)

## Inputs
The Handshake Responce packet requires the following data to be provided:

* ```status``` - status of the handshake
* ```authority``` - Whether the shard connection to the Interconnect is the Time, Weather and GameRule authority.
* ```syncGameRules``` - Do we sync GameRules between shards?

## Statuses

The Handshake Responce packet has a handfull of statuses that it can respond with.
The baseline comparison values for the protocol version, data version and modhashset are set by the first shard that connects to the Interconnect.

* ```OK``` - Everything went smoothly, Interconnect has accepted Shard.
* ```PROTOCOLVER_MISMATCH``` - There is a mismatch between the Shard's and Interconnect's ServerFuser protocol versions. Shard was not accepted.
* ```DATAVER_MISMATCH``` - Minecraft Data Version mismatch between the Shard and Interconnect expected value. Usually caused by trying to mix multiple versions of Minecraft server into one shard array, which is not supported.
* ```MODHASHSET_MISMATCH``` - Mismatch between the Interconnect's expected Mod Hash Set and the one on the shard trying to connect. Resolved by matching mods on each and every shard.
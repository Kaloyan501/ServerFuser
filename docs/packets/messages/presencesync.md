# Presence Sync

Packet used to sync the Presence objects of all players between the shards. Sent out by the Interconnect and recieved by Shards.

This packet is used in [Subsystem/Presence](../../subsystems/presence.md)

## Inputs

The Presence Sync packet requires the following data to be provided:
* A ```List<Presence>``` object, containing the Presence objects for all players.
# Presence Update

Packet used by a Shard to update a specific Presence entry in the Presence Registry.

This packet is used in [Subsystem/Presence](../../subsystems/presence.md)

## Inputs

* ```presence``` - Presence object to be updated. The old Presence object with the same player uuid is thrown out and replaced with the new one.
# Time

Packet used to sync time between the shards in the shard array. Periodically emitted by the Interconnect.

This packet is used in [Subsystem/Time sync](../../subsystems/time_sync.md)

##Inputs 

* ```gameTime``` - Ticks since world creation
* ```dayTime``` - Time of day (sunrise, sunset, etc.)
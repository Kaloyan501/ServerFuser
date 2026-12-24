# Entity Data

Packet used to transfer a whole entity to another shard by sending the gzip-compressed binary NBT object.

This packet is used in [Subsystem/Player and Entity Transfer](../../subsystems/player_and_entity_transfer.md)

## Inputs

The Entity Data packet requires the following data to be provided:
* ```senderUUID``` - UUID of the shard sending the mob
* ```recieverUUID``` - UUID of the shard receiving the mob
* ```txID``` - Unique transmit ID for tracking if the mob transfer has completed successfully.
* ```entityUUID``` - UUID of the entity
* ```dimId``` - Resource location of the dimension of the root mob, converted to a string (Example: minecraft:overworld)
* ```sha``` - SHA256 of the NBT
* ```nbtLen```- Length of the NBT
* ```nbt``` - Byte array of the NBT
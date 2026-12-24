# Player Data

Packet used to transfer a specific player's player data to another shard by sending the gzip-compressed binary NBT object.
This packet is used in [Subsystem/Player and Entity Transfer](../../subsystems/player_and_entity_transfer.md)

## Inputs

The Player Data packet requires the following data to be provided:

* ```senderUUID``` UUID of the shard sending the player
* ```recieverUUID``` UUID of the shard receiving the player
* ```txID``` Unique transmit ID for tracking if the player transfer has completed successfully.
* ```playerUUID``` UUID of the player
* ```playerGameMode``` Game mode of the player. Stored here because during transfers, the player is set to spectator mode to prevent duplication glitches.
* ```playerAdvancements``` JSON serialized data of the player's advancements.
* ```playerStats``` JSON serialized data of the player's stats.
* ```sha``` SHA256 of the NBT
* ```nbtLen``` Length of the NBT
* ```nbt``` Byte array of the NBT
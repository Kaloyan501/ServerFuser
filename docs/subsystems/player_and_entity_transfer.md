# Subsystem/Player and Entity Transfer

The and player and entity transfer system is meant to transfer a perfect copy of the data of an entity or player.

Currently this subsystem used via admin-only console command, but it is meant to be the main backbone of the [Shard Transfer Subsystem](../subsystems/shardtransfer.md)

## Entity Transfer

1. A null-initialized Entity object is created, then it is set to the entity if that entity exists on the server.
2. The Entity object is set to the entity + all Root vehicles.
3. The dimension ID of the entity is evaluated.
4. The UUID of the Root vehicle is evaluated.
5. The NBT of the entity gets stored.
6. Generate an NBT payload.
7. Generate a SHA-256 checksum of that NBT payload.
8. Generate a random txID.
9. Call the [TX Solver](safetynet.md#tx-solver) with the txID, recieverUUID and a runnable to a restore function (ran when a definitive failure is recieved).
10. Remove the original entity from the world (prevents dupe glitches!)
11. Add the transfer to the [Transfer Registry](safetynet.md#transfers-registry)
13. An [EntityData](../packets/messages/entitydata.md) packet is sent.

On Failure: [`restoreEntity`](<src:neoforge/src/main/java/com/kaloyandonev/serverfuser/helpers/transfer/TransferHandlers/EntityTransfer.java#private static void restoreEntity>)

## Player Transfer

1. Check if the interconnect is up.
2. Get the ServerPlayer object for the player being transfered.
3. Evaluate the GameMode.
4. Generate player NBT
5. Generate a SHA-256 checksum of that NBT payload.
6. Generate a random txID.
7. Encode a PlayerData packet, which, while encoding, evaluated and incorporates the advancements and player stats for the player.
8. Get the root vehicle if the player is on a mob and record it.
9. Copy the shoulder entity data and clear shoulders.
10. Switch the player to spectator.
11. Add the player as FROZEN (in spectator and awaiting transfer).
12. Add the transfer to the [Transfer Registry](safetynet.md#transfers-registry) with the [`onResult`](<src:neoforge/src/main/java/com/kaloyandonev/serverfuser/helpers/transfer/TransferHandlers/PlayerTransfer.java#private static void onResult>) runnable.

### onResult runnable
1. Evualuate if the player is FROZEN.
2. If the [TX Solver](safetynet.md#tx-solver) result is ambiguous and the packet status is OK set the player's [Transfer State](safetynet.md#transfer-state) to DEPARTING, 
3. Discard the player root vehicle.
4. Create a CompletableFuture that unfreezes the player via [`unfreeze`](<src:neoforge/src/main/java/com/kaloyandonev/serverfuser/helpers/transfer/TransferHandlers/PlayerTransfer.java#private static void unfreeze>) if they never leave the server.
5. If 2 is false, unfreeze the player via [`unfreeze`](<src:neoforge/src/main/java/com/kaloyandonev/serverfuser/helpers/transfer/TransferHandlers/PlayerTransfer.java#private static void unfreeze>).
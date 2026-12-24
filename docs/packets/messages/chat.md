# Chat

Packet used to synchronize chat troughout the whole network.
This packet is used in [Subsystem/Chat Sync](../../subsystem/chat_sync.md).

## Inputs

The Chat packet requires the following data to be provided:
 
* ```senderUUID``` - UUID of the player that sent the message. Reserved for future use.
* ```senderName``` - The text literal name of the player that sent the message. Reserved for future use.
* ```chatTypeKey``` - Registry key of the message's ChatType. Currently unused. Reserved for future use.
* ```chatComponentJSON``` - The actual message's Component object, serialized into a JSON.
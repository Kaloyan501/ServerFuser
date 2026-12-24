# Transfer Query

Packet used to ask about the status of a txID tracked transfer (Entity or Player Transfer).

This packet is used in [Subsystem/txID tracked transfers](../../subsystems/txID_track.md)

## Inputs

* ```senderUUID``` - Sender shard UUID
* ```receiverUUID``` - Receiver shard UUID
* ```txId``` - Transaction ID
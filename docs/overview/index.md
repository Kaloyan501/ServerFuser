# What is ServerFuser

ServerFuser is a mod and Velocity Plugin pair that tries to make multiple Minecraft servers (called Shards) feel like 1 big Minecraft server.

These shards can run on 1 machine and be a few, or be distributed across multiple physical machines to better reduce load.

::: danger     
Currently all servers need to be running in 1 LAN and the Interconnect port should be firewalled properly because the Interconnect has no encryption or shard legitamacy checks!
:::

The split between Velocity and Shards is handleded by the ServerFuser Interconnect (on the velocity side) and Plug mods on the Server side.

# Project Structure

ServerFuser is split into 5 subprojects.

* [Proxy](../subprojects/proxy.md) - Holds the source for the Interconnect velocity plugin. Imports and can use code in Protocol.
* [Protocol](../subprojects/protocol.md) - Holds everything [Packet](../packets/) related. Individual packet definitions, packet IDs, responces, protocol version, etc. Does not import, use or otherwise reference ANY Minecraft, loader or Velocity code, so it can be used everywhere.
* [NeoForge](../subprojects/neoforge.md) - Holds the source for the NeoForge Plug mod, managing connecting to the Interconnect. Currently also includes some thing that should be in Common. Can use Common and Protocol.
* [Fabric](../subprojects/fabric.md) - Currently unused. Can use Common and Protocol.
* [Common](../subprojects/common.md) - Holds code for the Plug mods, that is loader but not Minecraft agnostic.

The [NeoForge](../subprojects/neoforge.md), [Fabric](../subprojects/fabric.md) and [Proxy](../subprojects/proxy.md) projects bundle the other subprojects in their respective ways and produce a ready jar.
ServerFuser is split in such way to try and reduce duplicate code as much as possible.

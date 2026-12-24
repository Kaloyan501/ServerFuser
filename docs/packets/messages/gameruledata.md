# Game Rule Data

Packet used to synchronize game rules between the whole shard array.
This packet is used in [Subsystem/Game Rule Synchronization](../../subsystems/gamerulesync.md)

## Inputs
The Game Rule Data packet requires the following data to be provided:

* A ```Map<String, String>``` object. 

    This Map holds the keys and values of ALL gamerules. 
    
    The first String is the Game Rule Key (e.g. doWeatherCycle), the second String is the Game Rule Value (e.g. 1 or true)
# Weather

Packet used to sync Weather in the shard array.

This packet is used in [Subsystem/Weather sync](../../subsystems/weather_sync.md)

This packet follows the level.dat data structure from vanilla Minecraft.
A reference for it can be found here: [Minecraft Wiki](https://minecraft.wiki/w/Weather.dat)

::: warning
TODO: See if this should be a separate subsystem. 
:::

## Inputs

* ```raining``` true if the world is currently experiencing rain, snow, or overcast weather.
* ```thundering``` true if the rain/snow/overcast is a thunderstorm.
* ```rainTime``` The number of ticks before [Boolean] raining is toggled.
* ```thunderTime``` The number of ticks before [Boolean] thundering is toggled.
* ```clearWeatherTime``` The number of ticks until "clear weather" has ended.
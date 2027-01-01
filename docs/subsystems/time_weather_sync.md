# Time and Weather Sync Subsystem

The Time and Weather Sync subsystem is very simple system used by the [Authority Shard](../misc/authorityshard.md) to distribute sync packets for Time and Weather to other shards in the Shard pool.

## Operation

Time is sent every 100 ticks, Weather is sent every 600 ticks.

1. An int variable ticks is defined. This will be used to track when a [Time](../packets/messages/time.md) and/or [Weather](../packets/messages/weather.md) needs to be sent.
2. 3 boolens are defined: haveLast, lastRaining, lastThundering. These booleans store: if the subsystem has data for the last weather state, if the last state was raning and if the last state was thundering respectively.
3. weatherChanged is evaluated. It is true if:
    * The subsystem doesnt have the last weather state
    * The current raining state is different from the last
    * The current thundering state is different from the last
4. A [Time](../packets/messages/time.md) packet is sent if the subsystem doesnt have the last weather state or the 100 ticks timeout has been surpassed.
5. A [Weather](../packets/messages/time.md) packet is sent if weatherChanged 
6. lastRaining and lastThundering are set to the current state.
7. haveLast is set to true.
8. ticks is incremented.
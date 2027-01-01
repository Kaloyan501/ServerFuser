# Interconnect Config

The Interconnect velocity plugin has a config file, located in `<velocity root>/plugins/serverfuservelocity/serverfuser-proxy-config.yml`

By default, it should look something like this:

```
serverfuser-proxy:
  port: <port>
  shards:
    "<uuid>": "<Velocity.toml name>"
  authorityShard: <uuid>
  syncGameRules: true
```

An example configured config looks like this:

```
serverfuser-proxy:
  port: 6666
  shards:
    "ed5540d0-4661-4181-8208-c70510967ba9": "IDE"
    "257b01ed-91a0-4143-9a48-bbead197030e": "TESTBED"
  authorityShard: ed5540d0-4661-4181-8208-c70510967ba9
  syncGameRules: true
```

## Parameters

`port`: The port the Interconnect Server will run on, and subsequently where Shards will connect.

`shards`: An array of all shard UUIDs (which can be found in `<shard root>/config/serverfuser-shard-id.txt`), a : and then the name for that shard defined in velocity.toml (WARNING: CASE SENSITIVE!)

`authorityShard`: The UUID of the shard you want to be the [Authority Shard](../misc/authorityshard.md).

`syncGameRules`: Weather to sync Game Rules from the [Authority Shard](../misc/authorityshard.md) to other Shards.
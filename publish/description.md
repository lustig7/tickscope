# Tickscope

**Find out what is lagging your server, in plain text, in game.**

Tickscope measures how long every block entity (machines, hoppers, furnaces, chests, tanks) and every
entity (mobs, items, minecarts) takes per server tick, and tells you which **mod**, which **block**,
which **entity** and which **chunk** is responsible. It also times world generation steps.
No flamegraphs, no extra tools.

## How it works

1. `/tickscope start 30` measures for 30 seconds (default is configurable).
2. When the time is up, the report appears in chat. Run `/tickscope report` to see it again.
3. Click a `[tp]` button to jump to the worst chunk or block.

## Commands (permission level 2)

| Command                                                | What it does                     |
| ------------------------------------------------------ | -------------------------------- |
| `/tickscope start [seconds]`                           | Start a measurement              |
| `/tickscope stop`                                      | End it early and show the report |
| `/tickscope report`                                    | Show the last report             |
| `/tickscope top <mods\|blocks\|entities\|chunks\|positions\|worldgen> [n]` | Longer ranking |
| `/tickscope tp <dimension> <x> <y> <z>`                | Used by the `[tp]` buttons       |

Example output:

```
=== Tickscope: 30.0 s, 600 ticks, 4.21 ms/tick (8.4% of the 50 ms budget) ===
Top mods
  1. mekanism     2.100 ms/t   49.9%
  2. minecraft    1.350 ms/t   32.1%
Hints
 - Chunk minecraft:overworld [12, -4] alone causes 41% of all measured time.
```

## Config

`serverconfig/tickscope-server.toml`: default and maximum session length, rows per ranking, warning
threshold in ms per tick, JSON export on or off.

## Good to know

- Server side only. Clients do not need the mod.
- Costs nothing while no session runs.
- It measures block entity and entity ticks. World generation (features, structures, surface, carvers) is shown separately as CPU time on worker threads. Noise and biome generation are not included yet.
- Want sampling and flamegraphs? Use [spark](https://spark.lucko.me/). Tickscope answers the simpler
  question "which machine or chunk is it?".

NeoForge 1.21.1. Made with AI assistance (Claude).

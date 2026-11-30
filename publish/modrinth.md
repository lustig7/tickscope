# Modrinth project form

**Name:** Tickscope

**Summary (max 256 chars):**
In-game server lag profiler. Shows which mod, block entity, entity and chunk eats your tick time, with plain-text hints and click-to-teleport hotspots. Server side only, zero overhead while idle.

**URL slug:** tickscope
**Project type:** Mod
**Categories:** Management, Utility
**Environment:** Client: unsupported (not needed). Server: required
**License:** MIT
**Source:** https://github.com/lustig7/tickscope
**Issues:** https://github.com/lustig7/tickscope/issues
**Icon:** src/main/resources/logo.png (400x400)

**Gallery (upload in this order, publish/screenshots/):**

1. 1-report-mods-entities.png (featured). Title: "Full report". Description: Ranking by mod, block entity and entity.
2. 2-entities-chunks-tp.png. Title: "Chunk hotspots". Description: Entity ranking and top chunks with click-to-teleport buttons.
3. 3-hints-teleport.png. Title: "Hints". Description: Plain-text hints and the teleport tooltip.

**First version:**

- Version number: 0.1.2
- Loader: NeoForge
- Game version: 1.21.1
- Release channel: Release
- File: build/libs/tickscope-0.1.2.jar
- Changelog: publish/changelog.md
- Dependencies: none

---

## Description (paste into the body, Markdown)

# Tickscope: find out what is lagging your server

Your server drops below 20 TPS and you do not know why? **Tickscope tells you which mod, which machine, which mob and which chunk is responsible.** In plain text, in game, without extra tools.

Start a short measurement and Tickscope times every block entity (hoppers, furnaces, machines, tanks, chests) and every entity (villagers, cows, zombies, minecarts) tick by tick. When the time is up it ranks the worst offenders and tells you what to look at first.

## Features

- **Rankings by mod, block entity type, entity type, chunk and exact block position**
- **Click-to-teleport `[tp]` buttons** that take you straight to the hotspot
- **Plain-text hints**, for example "Mod X causes 38% of the measured time" or "Chunk [12, -4] alone causes 41%"
- **Worst single tick** shown next to every ranking row, so short spikes do not get lost in the average
- **Share of the 50 ms tick budget**, so you see how much of a tick is used up
- **World generation timing** per step (features, structures, surface, carvers), so you can tell when new chunks are the problem
- **JSON report** saved to `<game dir>/tickscope/` after every session, for sharing in bug reports
- **Zero overhead while idle.** Nothing is measured until you start a session
- **Server side only.** Players do not need to install it

## How to use

1. Run `/tickscope start 30` to measure for 30 seconds
2. The report appears in chat when the time is up
3. Click `[tp]` to visit the worst chunk or block

## Commands (permission level 2)

| Command                                                                    | What it does                     |
| -------------------------------------------------------------------------- | -------------------------------- |
| `/tickscope start [seconds]`                                               | Start a measurement              |
| `/tickscope stop`                                                          | End it early and show the report |
| `/tickscope report`                                                        | Show the last report again       |
| `/tickscope top <mods\|blocks\|entities\|chunks\|positions\|worldgen> [n]` | Longer ranking                   |

## Example output

```
=== Tickscope: 30.0 s, 600 ticks, 5.99 ms/tick (12.0% of the 50 ms budget) ===
Top block entities
  1. minecraft:hopper        0.282 ms/t   4.7%
Top entities
  1. minecraft:villager      2.983 ms/t  49.8%
  2. minecraft:cow           0.787 ms/t  13.1%
Hints
 - 'minecraft' costs 5.99 ms per tick, above the warning threshold of 5.00 ms.
```

## Configuration

`serverconfig/tickscope-server.toml`: default and maximum session length, rows per ranking, warning threshold in ms per tick, JSON export on or off.

## Good to know

- Measures **block entity ticks and entity ticks**. World generation is measured as CPU time per step on the worker threads. It is shown separately and not counted in the tick budget. Noise and biome generation are not included yet
- Not a replacement for [spark](https://spark.lucko.me/). spark samples the whole JVM and draws flamegraphs. Tickscope answers the simpler question "which machine, mob or chunk is it?"
- For modpack authors: run it on a stress-test world before release to catch the one mod that eats your tick budget

## Compatibility

Minecraft 1.21.1, NeoForge. No dependencies. Works with any mod that adds block entities or entities.

_Made with AI assistance (Claude)._

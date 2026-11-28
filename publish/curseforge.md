# CurseForge project form

**Project name:** Tickscope

**Summary (max 250 chars):**
In-game server lag profiler. Shows which mod, block entity and chunk eats your tick time, in plain text with click-to-teleport hotspots. Server side only, zero overhead while idle.

**Slug:** tickscope
**Class:** Mods
**Categories:** Server Utility (main), Utility & QoL
**Game version / loader:** Minecraft 1.21.1, NeoForge
**Environment:** Server (client optional)
**License:** MIT
**Source:** https://github.com/lustig7/tickscope**Issues:** https://github.com/lustig7/tickscope/issues
**Logo:** src/main/resources/logo.png (400x400)

---

## Description (paste into the project description)

# Tickscope: find out what is lagging your server

Your server drops below 20 TPS and you do not know why? **Tickscope tells you which mod, which machine and which chunk is responsible.** In plain text, in game, without extra tools.

It measures the tick time of every block entity (machines, hoppers, furnaces, tanks, chests) and every entity (mobs, items, minecarts) during a short session, plus world generation work, and then ranks the worst offenders.

## Features

- **Rankings by mod, block entity type, entity type, chunk and exact block position**
- **World generation timing** per step (features, structures, surface, carvers), so you can see if chunk generation is the problem
- **Click-to-teleport `[tp]` buttons** that take you straight to the hotspot
- **Plain-text hints**, for example "Mod X causes 38% of the measured time" or "Chunk [12, -4] alone causes 41%"
- **Share of the 50 ms tick budget**, so you see how much of a tick is used up
- **JSON report** saved to `<game dir>/tickscope/` after every session, for sharing in bug reports
- **Zero overhead while idle.** Nothing is measured until you start a session
- **Server side only.** Players do not need to install it

## How to use

1. Run `/tickscope start 30` to measure for 30 seconds
2. The report appears in chat when the time is up
3. Click `[tp]` to visit the worst chunk or block

## Commands (permission level 2)

| Command | What it does |
|---|---|
| `/tickscope start [seconds]` | Start a measurement |
| `/tickscope stop` | End it early and show the report |
| `/tickscope report` | Show the last report again |
| `/tickscope top <mods\|blocks\|entities\|chunks\|positions\|worldgen> [n]` | Longer ranking |

## Example output

```
=== Tickscope: 30.0 s, 600 ticks, block entities use 4.21 ms/tick (8.4% of the 50 ms budget) ===
Top mods
  1. mekanism     2.100 ms/t   49.9%
  2. minecraft    1.350 ms/t   32.1%
Hints
 - Chunk minecraft:overworld [12, -4] alone causes 41% of all measured time.
```

## Configuration

`serverconfig/tickscope-server.toml`: default and maximum session length, rows per ranking, warning threshold in ms per tick, JSON export on or off.

## Good to know

- Measures **block entity ticks and entity ticks**. World generation is measured as CPU time per step on the worker threads (features, structures, surface, carvers). It is shown separately and not counted in the tick budget. Noise and biome generation are not included yet
- Not a replacement for [spark](https://spark.lucko.me/). spark samples the whole JVM and draws flamegraphs. Tickscope answers the simpler question "which machine or chunk is it?"
- For modpack authors: run it on a stress-test world before release to catch the one mod that eats your tick budget

## Compatibility

Minecraft 1.21.1, NeoForge. No dependencies. Works with any mod that adds block entities or entities.

*Made with AI assistance (Claude).*

## 0.1.2

- Rankings show the worst single tick ("max x ms") for block entity types, entity types, chunks and positions, so short spikes no longer hide in the session total. Also in the JSON report as `worstTickMs`.

## 0.1.1

- Entity ticks are now measured too. New ranking: `/tickscope top entities`. Entity time counts towards the mod and chunk rankings and the hints.
- World generation timing per step (features, structures, surface, carvers) as CPU time on the worker threads. New ranking: `/tickscope top worldgen`. Also in the JSON report.
- Shorter chat lines so the report no longer wraps. Chunk and position rows drop the `minecraft:` prefix and keep their coordinates.
- New logo, magnifier now in front of the chart.

## 0.1.0

First release.

- `/tickscope start [seconds]` measures every block entity tick on the server.
- Rankings by mod, block entity type, chunk and exact position (`/tickscope top <mods|blocks|chunks|positions> [n]`).
- Click-to-teleport `[tp]` buttons to hotspots.
- Plain-text hints, for example when one mod or one chunk causes most of the time.
- JSON report written to `<game dir>/tickscope/` when a session ends.
- Zero overhead while no session is running.

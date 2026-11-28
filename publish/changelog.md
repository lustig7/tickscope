## 0.1.0

First release.

- `/tickscope start [seconds]` measures every block entity tick on the server.
- Rankings by mod, block entity type, chunk and exact position (`/tickscope top <mods|blocks|chunks|positions> [n]`).
- Click-to-teleport `[tp]` buttons to hotspots.
- Plain-text hints, for example when one mod or one chunk causes most of the time.
- JSON report written to `<game dir>/tickscope/` when a session ends.
- Zero overhead while no session is running.

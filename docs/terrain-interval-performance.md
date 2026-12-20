# Terrain solid intervals + obstacle model: current state and optimization plan

## Current implementation (0.2.0-SNAPSHOT)

Core (`dev.groundwave.space`):

- `SolidInterval(bottomY, height, materialId)`
- `SolidIntervalColumn` — sorted solid runs; air and the top sky are the implied complement
- `ObstacleField.extraLossDb(tx, rx, frequencyHz)` — optional extra voxel loss
- `VirtualWorld.obstacles()` — default `NONE`
- `LinkReport.obstacleLossDb` — reported separately from terrain diffraction

Skyfield Minecraft adapter:

- `SkyfieldSolidTerrain` is an **in-memory experimental cache** per `ServerLevel`
  - loaded column: scans every Y from `minY..maxY`, groups `BlockState.blocksMotion()` runs
  - unloaded column: uses `ChunkGenerator.getBaseHeight(..., WORLD_SURFACE_WG, level, randomState)`
  - `groundTop = highestSolidAtOrBelow(baseHeight)` (fallback = base)
  - TTL: 10 game ticks; max 16384 cached columns (clear-all fallback)
- `SkyfieldGroundwaveWorld.obstacles()` samples up to 2048 points along the ray, checks loaded
  columns' solid runs above `groundTop`, de-duplicates the same column/interval, and adds a
  **placeholder material loss** (metal 15 dB, stone/concrete 6 dB, wood 2 dB, glass 0.5 dB,
  scaled by `sqrt(f/145.5MHz)`). This is not calibrated shielding physics yet.
- No persistent snapshot file, no block-change/chunk-unload invalidation, and no 3D Fresnel
  volume yet. Those are explicit follow-ups below.

## Measured baseline (Java 25, flat terrain, warm, single thread)

| Operation | Time |
|---|---:|
| `LinkEngine` HF 7 MHz, 500 km | ~50 µs/link |
| `LinkEngine` HF 7 MHz, 2000 km | ~45 µs/link |
| `LinkEngine` VHF 145.5 MHz, 8.6 km | ~16 µs/link |
| `LinkEngine` VHF 145.5 MHz, 500 km | ~35 µs/link |
| `BandShard.tick`, two FM stations | ~0.99 ms/tick |

These timings do **not** include full solid-column scanning, file IO, or realistic obstacle
DDA. Full scan is 256 columns × 384 Y = ~98k block-state reads per chunk; it must not be done
synchronously for hundreds of chunks during login.

## Space estimates

At roughly 4–5 compressed bytes per solid interval (varint bottom/height + material byte),
plus one count byte per column:

| Intervals/column | Raw per chunk | 100k chunks | 1M chunks |
|---:|---:|---:|---:|
| 1 | ~1.3 KB | ~130 MB | ~1.3 GB |
| 3 | ~3.9 KB | ~390 MB | ~3.9 GB |
| 5 | ~6.5 KB | ~650 MB | ~6.5 GB |

Compression and delta coding can reduce this, but a large server must keep only an LRU in RAM.
Current code keeps up to 16384 columns (~256 columns/chunk → 64 chunks) then clears the map,
which is a temporary safety cap, not a production cache policy.

## Optimization plan

1. **Persistent `TerrainSnapshot` files**
   - per dimension/chunk, format version + seed/generator/datapack hash
   - `groundTop` deltas vs `BaseHeight`, material palette, full solid intervals
   - varint/delta coding, compression, temp file + atomic replace
   - write only dirty chunks on unload/save; never write unchanged natural chunks
2. **Exact invalidation**
   - block-change hook marks the affected column/chunk dirty
   - chunk unload flushes; chunk load reconciles live blocks with snapshot
   - per-chunk revision instead of one global world revision
3. **Avoid synchronous full-column scans**
   - build columns lazily on first path use or in a bounded worker pool
   - use chunk sections/palettes where possible instead of `getBlockState` per Y
   - keep an LRU and expose metrics for cache build time
4. **Replace ray sampling with chunk-aware interval DDA**
   - 2D chunk traversal; skip chunks without obstacle columns
   - inside obstacle chunks intersect the ray's Y range with `SolidIntervalColumn`
   - use 3–5 ray/Fresnel samples near obstacle chunks, not thousands of samples
   - cap work for VHF paths far beyond radio horizon; HF must stay on `RadioSky` and skip voxel DDA
5. **Calibrated material attenuation**
   - replace placeholder metal/stone/wood constants with frequency-dependent shielding values
   - store per-interval material palette; consider multi-ray aperture/leakage later
6. **Link and shard caching**
   - cache propagation profile by `(tx, rx, frequency, chunk revisions)`
   - update at 1–2 Hz or on relevant changes; audio mixing remains at 20 Hz
   - bucket stations by frequency/mode/bandwidth; current BandShard is O(receivers ×
     transmitters) and the 2-station ~1 ms/tick prototype cannot support 150 same-frequency
     users at 20 Hz without caching/parallelism/modulation reuse
7. **Tests / instrumentation**
   - synthetic columns: cave, floating cable, solid wall, metal room, explosion lowering
   - benchmark: per-link time, bytes/chunk, cache hit ratio, chunk scan time, BandShard tick
   - large-server soak with spread and same-frequency user patterns

## Correctness boundary

For a chunk that has never been loaded, only generator `BaseHeight` is known; worldgen
features and modded structures above it are not known until the chunk is visited. The
snapshot design fixes that once the chunk has been loaded, but it cannot magically know
unvisited worldgen features. The current short-TTL in-memory cache is therefore a functional
prototype for the live-world path, not the final large-server implementation.

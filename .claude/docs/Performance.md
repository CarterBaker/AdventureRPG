# Performance

The rules that keep frame time flat and memory small. Read it before any change to rendering, meshing, world
generation, per-frame or async work, or anything that allocates or stores bulk data. `.claude/CLAUDE.md` still
applies in full.

---

## The standard

- **Performance is the top priority.** Lag spikes, GC pauses, frame dips and memory growth are bugs.
- **No optimization is too small.** If an optimization can still be made, the code was a mistake, so every one is
  made, however small. The ideal state of this game is one with no room left for improvement.
- **Build for the theoretical limit.** Every system, big or small, is built so that even a weak computer could run as
  much of it at once as possible: a million people on screen, a million towns, a planet that is one city, travelling
  seamlessly at 10,000 km/h. The game will never do these things, but building for them is standard practice here.
  With moderate assets and content used sparingly, the game then never lags and never dips.
- **Spend the time.** This engine is polished to perfection by design: the extra effort a faster structure needs is
  always spent.

## Garbage and memory

- **As close to zero garbage as possible.** Nothing allocates per frame or per quad. Pool, reuse and clear instead of
  `new`. Keep scratch buffers on their owner (one per thread where work is async). No boxing, and no iterators,
  lambdas or string building in hot paths. No `ensureCapacity(size + n)` growth loops: reserve the exact total once,
  then append.
- **Cache whatever can be cached.** A value worked out more than once from the same inputs is worked out once and
  kept: resolved IDs, handles, lookups, derived values, sizes and strings shown on screen.
- **Release what nothing will read again.** `clear()` keeps storage for an imminent rebuild. Once data is on the GPU
  or written out, release its storage (`QuadPacketInstance.release()`, trimmed lists).
- **Released storage that comes back goes through a pool.** Block palettes give their arrays to
  `BlockStoragePoolStruct` (owned by `BlockManager`) when a subchunk collapses, unloads or regenerates, and take them
  back when it populates, so streaming frees nothing to the collector. Storage of the same kind does the same.
- **Stream what can be streamed.** An asset large enough to matter is resident only while something near or in use
  needs it, and loads and evicts through the thread pipeline under a per-frame budget (see
  `.claude/docs/Engine.md`, Everything is data).

## Footprint

- **Smallest footprint.** Pack data into the fewest bits that hold its range (see the Quad Records group in
  `EngineSetting`). Pack coordinates and keys into `long`s. Never duplicate per-quad data per vertex, and never keep a
  CPU copy of what the GPU already holds.
- **Rigged vertex data is shared and packed.** A rigged mesh stores a vertex once however many quads meet at it, and
  packs each attribute into the smallest type that holds its range (`RiggedMeshGeometryUtility`, the typed layouts of
  `VAOData`). Never expand a mesh to one float vertex per corner. In their files, rigged and static quad meshes hold
  typed arrays with each vertex stored once (the compact layout), never one object per quad.
- **All generated mesh is greedily merged.** Terrain, partial blocks, water, items, trees and constructs go through a
  greedy mesher and merge as far as their shared attributes allow. Never emit one quad per face.

## Compute less

- **Read, don't compute.** Anything the game, editor or shaders compute that could be stored in a PNG, a noise
  texture or another simple 2D map, without losing quality, is baked into that map (by the editor or a bake tool) and
  read at run time: curves, falloffs, gradients, noise, lookup tables, masks.
- **Data goes to the GPU once, in UBOs,** and shaders read it from there (see `.claude/docs/Engine.md`, Shaders).
- **Resolve variation through data,** with lookup tables indexed by ID, never chains of conditionals.

## Measure

- **Measure before and after.** A change that affects memory or frame time states its numbers.

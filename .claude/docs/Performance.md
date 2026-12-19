# Performance

The rules that keep frame time flat and memory small.

---

- **Top priority; nothing too small.** Lag spikes, GC pauses, frame dips and memory growth are bugs. If an
  optimization can still be made, the code was a mistake; spend the time.
- **Build for the theoretical limit:** a million people on screen, a million towns, a planet that is one city crossed
  at 10,000 km/h, on a weak computer.
- **Zero garbage.** Nothing allocates per frame or per quad: pool, reuse and clear. Scratch lives on its owner, one per
  thread when async. No boxing, iterators, lambdas or string building in hot paths. Never grow with
  `ensureCapacity(size + n)` in a loop: reserve the exact total once, then append.
- **Cache** every value worked out more than once from the same inputs: IDs, handles, lookups, derived values, sizes,
  on-screen strings.
- **Release** what nothing reads again (`clear()` keeps storage for an imminent rebuild; once data is on the GPU or
  written out, release it). Released storage that comes back goes through a pool (`BlockStoragePoolStruct`).
- **Stream** any asset large enough to matter (`Engine.md`, Data).
- **Smallest footprint.** Pack data into the fewest bits that hold its range; pack coordinates and keys into `long`s;
  never duplicate per-quad data per vertex or keep a CPU copy of what the GPU holds. Rigged meshes store each vertex
  once in packed types (`RiggedMeshGeometryUtility`).
- **Greedy-merge all generated mesh** (terrain, partial blocks, water, items, trees, constructs); never one quad per
  face.
- **Read, don't compute.** Curves, falloffs, gradients, noise, lookup tables and masks that a 2D map holds without
  losing quality are baked and read.
- **Data to the GPU once, in UBOs.** Variation through lookup tables indexed by ID, never conditional chains.
- **Measure** before and after; a change to memory or frame time states its numbers.

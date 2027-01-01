# Engine Core — Instructions for Claude

The code guide for the engine core: the root classes every other class stems from, the shared utilities, the platform
layer, the kernel pipelines (threads, kernels, windows, input, frame rate, profiler), the settings pipeline, the
launcher and the entry points. The rules are in `.claude/docs/Engine.md` and `.claude/docs/Syntax.md`; the native
kernels have their own guide, `.claude/docs/KernelPipeline.md`. `.claude/CLAUDE.md` still applies in full.

---

## Where it lives

| Folder (under `core/src/java/` unless noted) | Holds |
|---|---|
| `engine/root/` | The class hierarchy (`UtilityPackage` to `EnginePackage`), the four engines, `EngineSetting`, `EngineContext`, `SystemContext`, `EngineState`, `WindowPlatform` |
| `engine/util/` | `arpg/` (the `.arpg` format, see `.claude/docs/ARPG.md`), `io/` (files, asset manifests), `log/`, `registry/`, `memory/` (direct buffers), `queue/`, `mathematics/` |
| `engine/assets/` | `Pixmap` and `PixmapUtility` (RGBA images), `TilePixmap` (a large image in tiles that hold only what differs, one color for a flat one), `PngUtility` (reads a PNG straight into such tiles a band at a time; the file must not be interlaced), `AtlasUtility` (rectangle packing), the camera Data and Instances |
| `engine/graphics/` | `Color` and `PackedColorUtility`, `Display`, the `GL20`/`GL30`/`GL40` call surfaces |
| `engine/input/` | `Keys`, `Buttons`, `InputCode`, `Binding`, `Input` (the backend contract), `InputNameUtility` |
| `engine/settings/` | `Settings` (the user's settings), `KeyBindings`, `SettingsUtility` |
| `engine/lwjgl3/`, `engine/audio/` | The LWJGL backend: application, window platform, input, GL, display, OpenAL |
| `application/kernel/` | `ApplicationKernelAssembly` and its six pipelines |
| `application/bootstrap/settingspipeline/` | `SettingsSystem`, which applies settings to the running engine |
| `launcher/` | The launcher's own bootstrap assembly and runtime context |
| `lwjgl3/src/java/lwjgl3/` | The entry points (`Lwjgl3Launcher*`), `Lwjgl3LauncherUtility`, `StartupUtility`, the ARPG and bake tools |
| `core/src/c/` | The native kernels (see `.claude/docs/KernelPipeline.md`) |

## The root

| Class | Owns |
|---|---|
| `UtilityPackage` | The root of every engine class: logging (`debug`, `log`, `errorLog`, `timeStampLog`) and `throwException`, fatal outside an isolated context |
| `SystemPackage` | The lifecycle of one system: `create`, `get`, `awake`, `release`, `start`, `update`, `fixedUpdate`, `lateUpdate`, `render`, `dispose`, each entered through its `internal*` twin, which checks the phase (`SystemContext.canEnterFrom`) and times it for the profiler |
| `ManagerPackage` | Children: `create(Class)` makes and registers a system, `get(Class)` looks one up (the context's registry first, then the engine's), `registerSystem` is the one place a system enters a registry; a fetched loader becomes `internalLoader` |
| `EnginePackage` | The game loop (`execute`), the state machine (`EngineState`: kernel, bootstrap, create, start, update, exit), the engine registry, contexts and their isolation, the fixed clock (`beginFixedClock`, `endFixedClock`), the asset manifest (`assetManifest()`), and `abandonStart`, which ends a start the player turned back from with nothing disposed or saved |
| `PipelinePackage`, `AssemblyPackage` | Managers that only create their members in order |
| `LoaderPackage` | Scan (`scan`, `queueFile`), batched load (`LOADER_BATCH_SIZE` a frame), `onComplete`, `request(File)`; it releases itself once empty unless `persists()` |
| `BuilderPackage`, `BranchPackage` | Special systems: one ARPG tree into Data and a Handle; one route of a manager's work |
| `ContextPackage` | A window's systems in their own registry; a crash listener isolates it |
| `InstancePackage`, `HandlePackage` | Engine objects made only through `create(Class)` and set up in `constructor(...)` |
| `AsyncContainerPackage`, `SyncContainerPackage` | Per-thread scratch (`getInstance`, `reset`); shared state behind one int lock (`tryAcquire`, `acquire`, `release`) |
| `DataPackage`, `StructPackage` | Plain objects with Java constructors |
| `GameEngine`, `EditorEngine`, `LauncherEngine`, `TrainerEngine`, `BenchmarkEngine`, `FlightBenchmarkEngine` | The engines the entry points run: each creates the kernel assembly, then its bootstrap assembly and contexts (the trainer's and both benchmarks' under `application/runtime/trainer/` and `application/runtime/benchmark/`, their systems in `dialoguepipeline/dialoguemanager/` and `worldpipeline/worldstreammanager/`); the flight benchmark runs the game's `RuntimeContext` with one timing system added |
| `EngineContext` | The platform singletons (`gl20`, `input`, the window platform), set once by the backend |
| `WindowPlatform` | What the engine asks of the system's windows; `ask` puts a yes or no question in the system's own dialog, for what must be answered before a menu can draw (no quotes or apostrophes in its text: the dialog library refuses them) |
| `EngineUtility` | Static access to the running engine for utilities: logging, `throwException`, async dispatch, camera instances |

## The kernel pipelines

`ApplicationKernelAssembly` creates them in this order, and every engine (game, editor, launcher, trainer, benchmark)
has all of them.

| Pipeline | Manager and parts | Notes |
|---|---|---|
| `ThreadPipeline` | `ThreadManager` (every named pool, `executeAsync` the one dispatch point), `ThreadLoader` (reads `assets/application/threads/`), `ThreadBuilder`, `ThreadHandle` (a pool, its backpressure and load), `NamedThreadFactory` | A thread entry has `name`, `size` (a count or `auto`: the processors less `AUTO_THREAD_POOL_RESERVED_CORES`, at least `MIN_AUTO_THREAD_POOL_SIZE`, clamped to `MAX_THREAD_POOL_SIZE`) and optional `maxInFlight` (default `DEFAULT_IN_FLIGHT_MULTIPLIER` times the size) and `priority` (1 to 10, 5 by default; the `Language` pool runs at 2). Keys are the `THREAD_KEY_*` settings |
| `KernelPipeline` | `KernelManager`, `KernelLoader`, `KernelBuilder` | See `.claude/docs/KernelPipeline.md` |
| `WindowPipeline` | `WindowManager` (every window, focus, the hovered list, `setFocusedWindow` the one focus change), `WindowInstance` (OS or logical window) | A logical window (a tab) has no native handle and composites onto an OS window through a target and rect; `WindowInstance.dispose` is the one teardown |
| `InputPipeline` | `InputManager` (`syncFocus`, the one authority for focus and capture; `publishActiveInput`), `RawInputHandle` (a window's key and button state), `CursorSystem` (capture and shape) | A hovered window without the focus reads the pointer and wheel only; pointer movement adds up over every event of a frame and is handed on unscaled, the mouse sensitivity being the game camera's |
| `FrameRatePipeline` | `FrameRateManager` (`beginFrame`, `capFrameRate`, the measured FPS) | Sleeps in bounded chunks, then spins the rest; a fixed clock is never paced |
| `ProfilerPipeline` | `ProfilerManager` and its branches (`SystemSampleBranch`, `GpuTimerBranch`, `ThreadSampleBranch`, `MemorySampleBranch`, `ProfilerReportBranch`) | Frame time and phases are always measured; everything else only while sampling is held open. A capture writes a report into the `Profiler` folder (`PROFILER_DIRECTORY`), its keys the `PROFILER_REPORT_KEY_*` settings |

## Settings

- **`Settings`** holds every user setting as a public field, grouped by labels; its constructor sets the defaults from
  `EngineSetting` (`SETTINGS_DEFAULT_*` under `// Settings Defaults`, the interface colours copied so a player's change
  never touches the constant). `SettingsUtility.load` and `save` store every public field under its own name, so a new
  field persists with no further work, and `sanitize` clamps loaded values to what the settings menu offers.
- **`KeyBindings`** holds the live bindings; `SettingsUtility.applyBindings` fills them from `Settings`,
  `flushBindings` writes them back and `resetBindings` restores the defaults. Primary and Pause are never rebound.
- **`SettingsSystem`** (bootstrap) is the one route a settings change takes into the running engine:
  `applyRenderSettings`, `onRenderSettingsChanged`, `applyCharacterDetail`, the texture and tree detail, `applyPostProcessing`,
  `applyFullscreen`, `applyVsync`, `applyFieldOfView`, `resetBindings` and `saveSettings`. It owns
  the `RenderSettingsData` and `PostProcessData` UBOs and the play and menu grid ranges.

## Utilities

- **Registry** (`RegistryUtility`): `createNameIndex`, `createPalette`, `registerID`, `registerHandle`, `getHandle`,
  `toNameSeed`, and `createIDMask` with `hasID` for a set of IDs tested in a hot loop (a bitmask, one bit an ID). See
  `.claude/docs/Engine.md`, Registry IDs.
- **Files** (`FileUtility`): directory checks, filtered collection (always in the order Windows lists folders, case
  ignored, so every machine loads and registers in one order; never walk a folder of assets by hand),
  `deleteDirectory` (a folder with all it holds), extensions,
  resource names, name validation (a name every supported system can store: none of the characters Windows forbids, no
  control character, no trailing space or dot, none of Windows' reserved device names in any case), `toPascalCase`.
- **Asset manifests** (`AssetManifestUtility`, `AssetManifestStruct`): the assets an engine queues at bootstrap.
  `EVERYTHING` for the game and editor; the launcher runs a whitelist, so anything it leaves out fails loudly when
  asked for.
- **Logging** (`LogUtility`): the session log, under `bin/Logs` (`LOG_DIRECTORY`).
- **Buffers** (`BufferUtility`): direct buffers and `ensureCapacity` growth for scratch buffers.
- **Mathematics** (`engine/util/mathematics/`): vectors, matrices, quaternions, curves, noise and packed coordinates.
  The numbers that define the math stay here as named `private static final` values (`.claude/docs/Engine.md`,
  Constants), and the types keep their mathematical names.
  - `Coordinate2Long`: x in the high 32 bits, y in the low 32. `Coordinate3Long`: x 26 bits, y 12, z 26, z lowest.
    `Coordinate3Int`: 10 bits each, y then z then x, signed -512 to 511. `Coordinate4Long`: four signed 16-bit
    components, x highest.
  - `Direction3Vector`: an orientation is `facing * 4 + spin` (24 in all); `FACE_REMAP` gives, for an orientation and
    a world face, the local face whose texture it shows, and `ENCODED_FACE_LOOKUP` the encoded face (0 to 23).
  - `NoiseUtility`: OpenSimplex2 (K.jpg's faster variant), unchanged. 3D: `noise3_ImproveXY` or `noise3_ImproveXZ`
    for terrain and time-varied fields (the third axis the vertical or time), `noise3_Fallback` only where neither
    fits. `noise2` is the one 2D variant; the 4D ones went as unused.
  - `NaturalNoiseUtility`: a baked lattice (`bakeLattice`) sampled periodically on both axes; `toWrappedLattice` folds a
    world coordinate into one period first, so worlds of any size keep full precision.
  - `CurveStruct` and `CurveUtility`: keyed curves with auto, aligned and free handles (`CurveKeyMode`); auto handles
    never overshoot their neighbours, and a handle never reaches past the next key.
    `CurveUtility.hermite` is the one cubic Hermite segment (two values, their tangents and the span), `smoothstep`
    the one smoothstep (with a two-edge form, and `smoothstepClamped` in float and double), `smootherstep` the one
    quintic fade.
  - `PeriodUtility`: the one wrap into a period. `wrap(value, period)` (double and long) folds a value into
    `[0, period)`, a period of zero or less leaving it unwrapped; `wrapFraction` (double and float) keeps the fraction
    in `[0, 1)`. Terrain noise, world wrapping, the seasons and the sun and moon all wrap through it.
  - `SeamlessAxisNoiseUtility`: wraps a noise field along one axis by blending toward the one-period-back sample near
    the seam. `sample` hands its `AxisSampler` the seed and the two fixed coordinates, so a static method reference
    serves it without allocating; `sample3D` inlines the blend for terrain.
  - `TransformUtility`: bone transforms, and `transformPoint`, `transformDirection` and `getTranslation`, the one way a
    point or direction is carried through a `Matrix4` without reading its `val` slots by number.
- **Colour** (`Color`, `PackedColorUtility`): float RGBA, packed ABGR floats for vertex colours (`rgba8888`,
  `toPackedFloat`), ARGB ints from images, and HSB.

## The entry points

- **`Lwjgl3Launcher`** (the game), `Lwjgl3LauncherEditor`, `Lwjgl3LauncherTrainer`, `Lwjgl3LauncherBenchmark`,
  `Lwjgl3LauncherArpg` (the ARPG tool) and `Lwjgl3LauncherBake` (the texture bake). Each calls
  `StartupUtility.startNewJvmIfRequired()` first and stops when it returns true.
- **`StartupUtility`** restarts the JVM with `-XstartOnFirstThread` on macOS when the game was started off the first
  thread, as LWJGL's windows need there (adapted from damios' StartupHelper, Apache License 2.0: keep its header).
- **`Lwjgl3Configuration`** starts at the engine's OpenGL version (`OPENGL_VERSION_MAJOR`, `OPENGL_VERSION_MINOR`),
  `WINDOW_TITLE` and the default window size; every launcher sets its own title and size.
- **`Lwjgl3LauncherUtility`** is the one startup path: the game directory, the session log, settings, the GLFW
  configuration, then the engine run until the application exits. Windowed, framed, borderless and hidden engines
  differ only in the configuration it builds.
- **The launcher** (`launcher/`) runs in its own window under `LauncherEngine` with a whitelist manifest.

## EngineSetting layout

`EngineSetting` holds the engine's constants (`Engine.md`, Constants): Internal (the OpenGL and OpenAL values,
sentinels, shared values, colours, file paths, the ARPG format, tools, user settings, world scale, the camera and the
math library's tuning), then one `// Name \\` section to each kernel pipeline (Thread, Kernel, Window, Input,
Profiler). Every bootstrap pipeline's constants have moved into its own `<Pipeline>Setting`, each in the shader token
list. Constants sit under a short label for their class or feature; what a label means is in the owning pipeline's
code guide.

## Traps

- **Phases are enforced.** Calling a lifecycle method out of order throws, and a system can only be created during
  the kernel, bootstrap and create phases (`ManagerPackage.createSystem`). Engine objects are made by reflection
  through `setupConstructor`; `new` on one throws.
- **Registries are per context.** A system created under a context is invisible to other contexts; `get(Class)` falls
  back to the engine registry only.
- **A loader releases itself** once its queue empties, so `request` on a released loader fails: content loaded while
  the game runs needs `persists()` to return true.
- **`throwException` halts the process** outside an isolated context. Refusals a user can recover from (a bad file in
  an editor tool) are catchable `InternalException`s instead.
- **Setting static order matters.** A constant may only refer to constants above it in its own file, so shared values
  sit in `EngineSetting`'s Internal section; one in another Setting class is named through that class.
- **Settings fields are the file format.** Renaming a public field of `Settings` drops the user's stored value for it.
- **`StartupUtility` runs before any engine exists**, so it uses only `EngineUtility`'s static helpers and
  `EngineSetting`.

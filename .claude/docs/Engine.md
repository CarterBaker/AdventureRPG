# Engine Rules

The class hierarchy, phases, lifecycle, data chain, constants, units, scale and conventions that every Java change
follows. Read it before writing or changing any Java code. The layout of the code itself is in
`.claude/docs/Syntax.md`. `.claude/CLAUDE.md` still applies in full.

---

## The hierarchy: trunk, branches, leaves

- **One chain.** Every engine class stems from `UtilityPackage`. The core chain is `SystemPackage`, then
  `ManagerPackage`, then `EnginePackage`. There is **one engine** (the trunk), with **managers** (branches) that own
  and manage systems, and **systems** (leaves) that do the work.
- **Special versions add names, not behaviour.** Each special class exists for clarity of role. It adds only what that
  role cannot work without:

  | Special class | Is a special | Role |
  |---|---|---|
  | `*Pipeline` (`PipelinePackage`) | manager | Groups like managers and systems and creates them in dependency order |
  | `*Assembly` (`AssemblyPackage`) | manager | Groups members that are always created together but share no purpose (kernel, bootstrap) |
  | `*Loader` (`LoaderPackage`) | manager | Scans, queues and loads one kind of file, at bootstrap and on request |
  | `*Context` (`ContextPackage`) | manager | Attaches to a window and assembles the runtime systems that run it |
  | `*Branch` (`BranchPackage`) | system | One route a manager can send work down: building mesh for water as opposed to a chunk |
  | `*Builder` (`BuilderPackage`) | system | Turns one ARPG tree into Data and a Handle |
  | `*AsyncContainer`, `*SyncContainer` | instance | Hands one job's inputs and results across the thread pipeline |

- **Every class is named for what it inherits:** `CalendarPipeline`, `CalendarManager`, `CalendarLoader`,
  `CalendarBuilder`, `SolarTrackerBranch`, `ClockBufferSystem`, `CalendarData`, `CalendarHandle`, `ClockInstance`,
  `CalendarStartStruct`, `CelestialUtility` (`EngineUtility`, all static), `RuntimeSetting` (a plain constants class).
  An enum or an interface is named for what it is (`ProfilerPhase`, `PaletteProvider`, `NodeGraphSource`).
  The math value types (`Vector3`, `Matrix4`, `Quaternion`, `Coordinate3Long`, `Direction3Vector`, `Color` and their
  kin) keep their mathematical names: they are plain value types that inherit no engine class (owner's decision).
  The shader uniforms are a named family of Structs, one to each GLSL type they push, named `<GlslType>Uniform`
  (`FloatUniform`, `Vector3Uniform`, `Matrix4ArrayUniform`) under their base `UniformAttributeStruct`, the way a
  branch is a named system (owner's decision).
- **Folder layout mirrors the pipeline:** `xpipeline/XPipeline.java`, then `xpipeline/xmanager/` (the manager, its
  loader, builder, branches and systems), then `xpipeline/x/` (its data, handle, instance and structs), with
  `xpipeline/util/` for its utilities.
- **Sources are split by language.** Java lives under `core/src/java/` and `lwjgl3/src/java/`, each package path
  below its root unchanged. C exists only as kernels behind `KernelPipeline`: stateless functions under
  `core/src/c/`, mirroring the Java folder that calls them, and called only through `KernelManager.invoke` (see
  `.claude/docs/Kernel.md`).

## Phases

- **The engine runs in three phases: kernel, bootstrap and runtime.** The code is organized the same way:
  `application/kernel/`, `application/bootstrap/` and `application/runtime/` (and `editor/` the same way).
  - **Kernel** is what the engine needs before anything else can run: threads, windows, input, the frame rate, the
    profiler and the native kernels.
  - **Bootstrap** is the engine itself: every pipeline, and every feature. The bulk of the code lives here.
  - **Runtime** is the contexts. A context tells the engine how to assemble its puzzle pieces for one window. Runtime
    code stays minimal: it creates, wires and forwards, and draws everything else from bootstrap. A feature written
    in runtime code belongs in a pipeline.
- **Contexts run the game, and make the editor possible with the same code.** `RuntimeContext` runs the game in the
  game's window and in the editor's Preview alike; every editor tab is a context assembling the same pipelines.
- **Utilities are where shared code lives:** static, stateless methods that many classes use robustly and
  dynamically (`util/` beside each pipeline, `engine/util/` for the whole engine).

## Lifecycle

- **The clean timeframe is create, get, awake, then the frame.** `create()` makes classes and registers them with the
  engine (`create(Class)`). `get()` takes them from the engine very early, before much code runs, so managers and
  systems can work together (`get(Class)`). `awake()` holds pre-frame code. Then come `release()` and `start()`. Each
  frame runs `update()`, `fixedUpdate()`, `lateUpdate()` and `render()`, then the engine's `draw()`, and `dispose()`
  runs at shutdown. The engine enforces the phases and throws on any call out of order.
- **`render()` does not render.** It is a regular update phase, timed late in the frame so draw calls are pushed at the
  right moment. Drawing happens in the engine's `draw()` phase.
- **No Java constructors for engine classes.** The engine makes them by reflection, so systems, handles and instances
  are never built with `new`: they are made with `create(Class)` and set up through a `constructor(...)` method. This
  is a known quirk of the engine and the correct form. Data and Struct objects are plain objects and use Java
  constructors.

## Data: Data, Handle, Instance

- **Data lives in Data classes, owned by the right manager.** A manager holds each kind of data in its palette and
  hands it out:
  - When one copy serves everyone, a **Handle** wraps the Data (taking it through `constructor(...)` and delegating
    its accessors) and is passed out.
  - When each user needs its own, an **Instance** is made from the Handle, a clone for that task, and passed out.
- **The chain is Data, then Handle, then Instance,** named `XData`, `XHandle` and `XInstance`.
- **Structs are the last resort.** A Struct ignores every engine rule and simply carries data, so it is used only when
  the Data, Handle and Instance chain cannot hold that form of data: a short-lived bundle of values passed between
  two calls, a packed record, or a thread hand-off. Hold data in its manager and pass out handles and instances first.
  A Struct is never the default.

## Everything is data

- **The engine is entirely data driven.** As little as possible is hard-coded: the engine knows how to tick, and
  everything it ticks comes from `.arpg` data. Kinds of things are data too: genders, damage types, tiers, stats and
  professions are entries, never enums or code branches.
- **Loaders and builders load it.** Data-driven content goes through the Loader and Builder pattern, with every read,
  write and validation routed through `ArpgUtility` (see `.claude/docs/ARPG.md`). There is no Gson and no JSON library;
  never add one.
- **Bootstrap loads a few; everything else loads on request.** The engine settings name the few entries bootstrap
  loads. Everything else is requested when first needed, and the caller waits for the next frame or tick to carry
  on, so no request ever stalls a frame.
- **Assets that can be streamed are streamed,** so memory holds only what is near or in use. Texture streaming
  (`TextureStreamBranch`) is the pattern: users register what they need with where they are, tiers load by distance
  under a per-frame budget on the thread pipeline, and the least recently released goes first when space is needed.
  Any asset kind large enough to matter follows the same pattern.
- **No seams.** Data is one sphere, run by the same code wherever possible. Systems join through the same shared
  paths and use the same methods for the same job, never a special case where two systems meet.

## Registry IDs

- **IDs are assigned, never hashed.** A manager owns a `name2ID` map (`RegistryUtility.createNameIndex()`) and an
  `ID2Handle` `ObjectArrayList` palette (`RegistryUtility.createPalette()`, with slot 0 reserved as the sentinel).
- **IDs are handed out at load time, in registration order,** by `RegistryUtility.registerID` and `registerHandle`
  only: in the bootstrap batch or on request, never at scan and never eagerly. A builder gets its ID from its
  manager's `registerXName(name)`, and lookups go through `RegistryUtility.getHandle`. Resolve a name once, cache the
  int ID, and index by ID from then on.
- **Names are the only uniqueness requirement,** and a duplicate name is an error.
- **IDs differ between runs.** Never persist an ID (saves store names), and never seed anything with one: world
  generation salts its noise with `RegistryUtility.toNameSeed(name)`. Items keep their index in the upper 16 bits
  (`ItemRegistryUtility`).

## Constants

- **All constants live in a Setting file, all of them.** No number other than 0 and 1, no name, key or path, and no
  extension appears in logic. A diagnostic message (an exception's or a log's text) is the one string that stays
  inline.
- **The category comes first: which file it lives in.**
  - `EngineSetting` holds every constant the engine needs, and anything more than one context shares.
  - A context's own `<Name>Setting` sits beside the context (`RuntimeSetting` beside `RuntimeContext`,
    `EditorSetting` and each editor tab's `<Tab>Setting`) and holds only the constants that context alone uses.
  - Each constant lives in exactly one Setting file.
- **Then it follows the order of the engine and the class.** Inside a Setting file, constants are grouped under a
  `// Name \\` header for each pipeline or system, in the order the engine creates them (kernel, then the bootstrap
  pipelines in assembly order, then runtime). Inside that, they sit under a short `// Label` for each class or
  feature, in the order the constants appear in that class.
- **Setting classes are plain `public static final` holders** with one short class comment.
- **The math library defines its own numbers.** A number that defines the math itself, such as a matrix's element
  layout or a published noise algorithm's primes, skews and gradient tables, is part of that algorithm. It stays in
  `engine/util/mathematics/` as a named `private static final`. Every tuning value is still a setting.
- **Shader values have one source each** (owner's decision). A system's frame or state value reaches a shader in
  that system's UBO, a player setting in the settings UBO, and an engine constant Java also uses as an `ENGINE_<NAME>`
  token injected from `EngineSetting`, never typed again in GLSL. A look value only one shader or include uses is a
  named `const` at the top of the file that owns it, a value several share lives once in their shared include, and
  mathematical identities stay inline. The full rules are in `.claude/docs/ShaderPipeline.md`, Shaders.

## Shaders

- **Data reaches shaders through UBOs.** Everything a system writes per frame is written to its UBO
  (`assets/ubos/`, `UBOManager`) and read from it; a material's values are its uniforms, and loose uniforms are only
  for what truly varies per draw.
- **Shaders are compartmentalized like the Java.** One job to a shader file. Shared code lives once in
  `assets/shaders/includes/` and is included, never copied. Shader files follow the same naming
  and folder rules as every other asset.
- **Bake what can be baked.** Anything the game, editor or shaders compute that could be read instead from a PNG,
  noise texture or other simple 2D map, without losing quality, is baked into that map and read (see
  `.claude/docs/Performance.md`).

## Units, menus and scale

- **Units are always scientific standard units:** metres, kilometres, seconds, kilograms, and so on. A block is one
  metre (`BLOCK_SIZE`). There are no feet, miles or other customary units anywhere in code, data or settings. A
  constant whose unit is not obvious names it (`_METERS`, `_KM`, `_SECONDS`).
- **Menu space runs 0 to 1.** Left to right is 0 to 1 and bottom to top is 0 to 1: the left and bottom edges are 0,
  the right and top edges are 1.
- **Everything assumes massive scale.** Every list may be large, every world large and wrapping where it must, every
  count beyond what a test shows. Coordinates and keys pack into `long`s. Nothing is built lazily on the assumption
  that it stays small.
- **Every job has one home pipeline, and lives there.** Each kind of work belongs to exactly one pipeline, and the
  code doing it lives in that pipeline, wherever the work is asked for. All mesh building is the geometry pipeline's,
  each kind of mesh a branch there. The shader machinery (shaders, UBOs, textures, materials) is the shader
  pipeline's, and the render machinery (cameras, framebuffers, the render queue, the draw phase) the render
  pipeline's. All saving is the save pipeline's. Every other kind of work has its home the same way. A pipeline never
  keeps a private copy of another pipeline's job.
- **Feature pipelines keep their bridges (owner's decision).** A feature's own render systems, which submit its draw
  calls to the render pipeline, and its own UBO writers (`*BufferSystem`), which write its data into its UBO, stay in
  the feature's pipeline: they are the feature's bridges to the shared machinery, not copies of it, as Unreal's scene
  proxies live with their components. Every draw still goes through the render pipeline's queue, which sorts and
  batches it; nothing draws around it. Drawing code in a
  runtime or editor context is not a bridge: it moves into a pipeline, as every feature does.

## No backwards compatibility

- **No code caters to old or outdated anything.** No migration of old files, no fallbacks for old formats, no
  relocation of old folders, no deprecated paths kept alive. Backwards compatibility is bloat, and bloat is slow.
- **When a format or a rule changes, the assets change with it,** in the same delivery: updating every asset to fit is
  part of the job. An outdated file may fail loudly; it is never quietly accepted.

## Naming

- **Code and assets follow standard Java conventions:** folders and packages all lowercase, files PascalCase
  (`SeasonManager.java`, `Spring.arpg`, `FBOs.arpg`). Acronyms stay upper case, and a texture's variant follows one
  underscore (`Skin_A.png`). The asset tree is laid out the way a Java source tree is.
- **A file's name is its resource name,** so references in data must match its case exactly. Change a file's case
  with `git mv` or through a temporary name, never a direct case-only rename on Windows, which git does not record.
- Variable, method and collection naming is in `.claude/docs/Syntax.md`.

## Conventions

- **No raw `Thread` usage.** Async work goes through the thread pipeline.
- **Errors use `throwException(...)`** with a clear, specific message. Logging uses the `UtilityPackage` helpers.
- **Collections** use fastutil (`Object2ObjectOpenHashMap`, `ObjectArrayList`, `Int2ObjectOpenHashMap`, ...), with
  primitive-keyed maps and lists wherever the key or value is a primitive. Maps are named `key2Value`
  (`calendarName2CalendarHandle`).
- **Visibility is deliberate.** Whatever only the pipeline needs stays package-private (loaders, builders,
  `addXHandle`). Only what other systems use is public.
- **One world, saves, the population and the editor** have their own rules: `.claude/docs/Save.md`,
  `.claude/docs/World.md`, `.claude/docs/Population.md` and `.claude/docs/Editor.md`.

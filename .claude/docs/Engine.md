# Engine Rules

The hierarchy, phases, lifecycle, data chain, constants, units and conventions every Java change follows. Code layout
is in `Syntax.md`.

---

## Hierarchy

- Every engine class stems from `UtilityPackage`; the core chain is `SystemPackage`, `ManagerPackage`,
  `EnginePackage`. One engine (trunk), managers (branches) that own systems, systems (leaves) that work.
- Special classes add a name for their role and only what the role needs:

  | Class | A special | Role |
  |---|---|---|
  | `*Pipeline` | manager | Groups like managers and systems, created in dependency order |
  | `*Assembly` | manager | Groups members always created together that share no purpose (kernel, bootstrap) |
  | `*Loader` | manager | Scans, queues and loads one kind of file, at bootstrap and on request |
  | `*Context` | manager | Attaches to a window and assembles the runtime systems that run it |
  | `*Branch` | system | One route a manager sends work down (water mesh as opposed to chunk mesh) |
  | `*Builder` | system | Turns one ARPG tree into Data and a Handle |
  | `*AsyncContainer`, `*SyncContainer` | instance | One job's inputs and results across the thread pipeline |

- Names follow what a class inherits (`CalendarManager`, `SolarTrackerBranch`, `CalendarData`, `ClockInstance`,
  `CelestialUtility`, `RenderSetting`). Enums and interfaces are named for what they are (`ProfilerPhase`,
  `PaletteProvider`). Owner's exceptions: the math value types keep mathematical names (`Vector3`, `Matrix4`,
  `Quaternion`, `Coordinate3Long`, `Color`), and the shader uniforms are the Struct family `<GlslType>Uniform`.
- Folders mirror the pipeline: `xpipeline/XPipeline.java`; `xpipeline/xmanager/` (manager, loader, builder, branches,
  systems, containers); `xpipeline/x/` (data, handles, instances, structs); `xpipeline/util/` (utilities only).
- Java lives under `core/src/java/` and `lwjgl3/src/java/`. C exists only as stateless kernels under `core/src/c/`,
  called through `KernelManager.invoke` (`Kernel.md`).

## Phases and lifecycle

- **Kernel** (`application/kernel/`): threads, windows, input, frame rate, profiler, native kernels. **Bootstrap**
  (`application/bootstrap/`): every pipeline and feature, the bulk of the code. **Runtime** (`application/runtime/`):
  contexts that create, wire and forward; a feature found there belongs in a pipeline. `editor/` splits the same way.
- `RuntimeContext` runs the game in its window and in the editor's Preview; every editor tab is a context.
- Order: `create()` (make and register with `create(Class)`), `get()` (fetch with `get(Class)`), `awake()`, `release()`,
  `start()`, then each frame `update()`, `fixedUpdate()`, `lateUpdate()`, `render()` and the engine's `draw()`;
  `dispose()` at shutdown. The engine throws on calls out of phase. `render()` only times draw submission late.
- Engine classes are made by reflection: never `new`, always `create(Class)` then `constructor(...)`. Data and Struct
  objects are plain objects with Java constructors.

## Data

- A manager holds Data in its palette. One shared copy: a **Handle** wraps it (taking it through `constructor` and
  delegating accessors). One each: an **Instance** is cloned from the Handle. Named `XData`, `XHandle`, `XInstance`.
- A **Struct** ignores the engine's rules and only carries data. It is the last resort: short-lived bundles between
  two calls, packed records, thread hand-offs, scratch. Never the default.
- Everything is data from `.arpg` files through a Loader and Builder, every read and write through `ArpgUtility`
  (`ARPG.md`). No JSON library, ever.
- Bootstrap loads the few entries the engine settings name; everything else is requested when first needed and the
  caller carries on next frame or tick. Large asset kinds stream as textures do (`TextureStreamBranch`): users
  register what they need and where, tiers load by distance under a per-frame budget on the thread pipeline, the
  least recently released is evicted first.

## Registry IDs

- A manager owns a `name2ID` map (`RegistryUtility.createNameIndex()`) and an `ID2Handle` palette
  (`createPalette()`, slot 0 the sentinel). IDs are assigned at load, in registration order, only by
  `RegistryUtility.registerID` and `registerHandle`. Resolve a name once, cache the int, index by it.
- Names are the only uniqueness requirement; a duplicate is an error. IDs differ between runs: never save one, never
  seed with one (`RegistryUtility.toNameSeed(name)`). Items keep their index in the upper 16 bits
  (`ItemRegistryUtility`).

## Constants

- **All constants, every one, live in a Setting file** (owner's rule). Every value with a meaning of its own (a tuning
  value, a format's layout, shift or mask, a count, a key, a name, a path, an extension) is a named constant, and the
  lint flags every number but 0 and 1 in logic (K01) and every name, key or path string (K02). A diagnostic message is
  the one string that stays inline.
- **Name a constant for what it means where it is used.** Never borrow one whose name means something else because
  its value matches (`AXIS_Z` is not "two fields up"); add the right one instead.
- **Where (owner's rule):** each constant lives in exactly one Setting file, chosen by who owns it:
  - `EngineSetting` (`engine/root/`): the engine itself. The OpenGL and OpenAL enum values (never duplicated
    elsewhere), sentinels, shared math, units and colours, file paths, the ARPG format, tools, the camera, the math
    library's tuning, the kernel pipelines, and any value the code under `engine/` reads. Engine code never reads a
    pipeline's Setting.
  - `<Pipeline>Setting` beside `<Pipeline>Pipeline.java` (`geometrypipeline/GeometrySetting.java`): everything that
    pipeline owns. Another pipeline reading it names the owner's class (`GeometrySetting.SUB_VOXEL_RESOLUTION`);
    never a copy.
  - `<Context>Setting` beside a runtime or editor context: what that context alone uses.
  - A value several pipelines read with no owner among them (a unit, a colour formula, a shared count) is
    `EngineSetting`'s.
- **Moving out:** a pipeline's batch moves its section out of `EngineSetting` into its own file. Sections not yet
  moved stay under their `// Name \\` header in `EngineSetting`, in engine order, and may name a moved pipeline's
  constant until their own batch moves them.
- **Order:** inside a file, a short `// Label` per class or feature, the labels in the order the pipeline creates and
  runs its classes, each label's constants in the order its class reads them. `EngineSetting` keeps its
  `// Name \\` section headers (Internal, the kernel pipelines, then the unmoved pipelines); a pipeline file has
  labels only. A constant may only name constants above it in its own file. Setting classes are plain
  `public static final` holders.
- The math library (`engine/util/mathematics/`) keeps the numbers that define its algorithms as named
  `private static final` values; its tuning values are still settings.
- Shader values have one source each: a system's state reaches GLSL in its UBO, a player setting in the settings UBO,
  a Java constant as an `ENGINE_<NAME>` token (`ShaderSetting.SHADER_TOKEN_SETTING_CLASSES` lists the Setting
  classes searched: add a pipeline's file there when it is made); a look value only one shader uses is a named
  `const` atop that file (`ShaderPipeline.md`).

## Shaders

- Data reaches shaders through UBOs (`assets/ubos/`, `UBOManager`); material values are its uniforms; loose uniforms
  only for what truly varies per draw.
- One job to a shader file; shared code lives once in `assets/shaders/includes/`.
- Bake what can be baked into a PNG or noise map and read it.

## Units, menus, scale and homes

- SI units only; a block is one metre (`BLOCK_SIZE`); a constant whose unit is not obvious names it (`_METERS`,
  `_SECONDS`).
- Menu space runs 0 to 1, left to right and bottom to top.
- Assume massive scale: large lists, large wrapping worlds, coordinates and keys packed into `long`s, nothing built
  lazily on the assumption it stays small.
- **Every job has one home pipeline.** All mesh building is the geometry pipeline's (each kind a branch), shaders,
  UBOs, textures and materials the shader pipeline's, cameras, framebuffers and the draw phase the render pipeline's,
  all saving the save pipeline's, and so on. Code doing another pipeline's job moves there.
- **Feature pipelines keep their bridges** (owner's decision): their own render systems that submit draws, and their
  own UBO writers (`*BufferSystem`), as Unreal's scene proxies live with their components. Every draw still goes
  through the render queue. Drawing code in a runtime or editor context is not a bridge and moves into a pipeline.

## No backwards compatibility

No migration, fallback, relocation or deprecated path for anything old. When a format or rule changes, every asset
changes with it in the same delivery; an outdated file fails loudly. A change to anything written under `Saves/` raises
`SaveSetting.SAVE_FORMAT`, and the next start asks the player to delete what is older (`SavePipeline.md`).

## Naming and conventions

- Packages and folders lowercase, files PascalCase, acronyms upper case (`FBOs.arpg`), a texture variant after one
  underscore (`Skin_A.png`). A file's name is its resource name, matched by case; change case with `git mv`.
- No raw `Thread`: async work goes through the thread pipeline.
- Errors use `throwException(...)` with a specific message; logging uses the `UtilityPackage` helpers.
- fastutil collections, primitive-keyed wherever possible; maps named `key2Value`.
- Whatever only the pipeline needs stays package-private (loaders, builders, `addXHandle`).

# AdventureRPG — Instructions for Claude

This is a custom, unconventional Java engine built on LWJGL. It has its own lifecycle, registry, and class
hierarchy (see `README.md`). Do not apply generic Java, Spring, libGDX, or "standard game engine" patterns.
When in doubt, find the closest existing system and mirror it exactly.

---

## The Owner's Rules

Every rule the owner has set for the engine, in one list. The topic files named after each group hold the detail and
apply in full.

**Structure** (`.claude/docs/Engine.md`)

- **One trunk, many branches and leaves.** One engine, then a series of managers and systems, all from one
  `SystemPackage`, `ManagerPackage`, `EnginePackage` chain: the engine is the trunk, managers are branches that manage
  systems, and systems are the leaves.
- **Special classes exist for clear names.** Pipelines are special managers that group like managers and systems.
  Branches are special systems for the routes a manager can take (building mesh for water as opposed to a chunk).
  Loaders, builders, contexts and assemblies are special versions too. None adds behaviour beyond its role.
- **Every class is named for what it inherits:** `ClassPipeline`, `ClassManager`, `ClassBranch`, `ClassSystem`,
  `ClassData`, `ClassHandle`, `ClassInstance`, and so on.
- **Three phases: kernel, bootstrap, runtime.** Features and the bulk of the code live in the engine's kernel and
  bootstrap pipelines. Runtime code is minimal: the engine is a box of puzzle pieces, and runtime code only tells it
  how to assemble them.
- **Contexts run the game, and make the editor possible with the same code.**
- **Utilities hold shared code:** static functions many classes use robustly and dynamically.
- **The lifecycle is create, get, awake, then the frame.** `create()` makes classes and registers them with the
  engine; `get()` takes them from the engine very early so managers and systems can work together; `awake()` holds
  pre-frame code.
- **`render()` is a regular update phase,** timed late for pushing draw calls. It does not render anything at once.
- **Constructors are `constructor()` methods.** The engine makes Java constructors impossible for its classes; this
  is a known quirk and the correct form.
- **Every job has one home pipeline, and lives there.** Mesh is only the example: all mesh is the geometry pipeline's
  (each kind a branch there), the shader and render machinery the shader and render pipelines', all saving the save
  pipeline's, and so on for every kind of work. A feature pipeline keeps only its bridges to them: its own render
  systems that submit its draws and its own UBO writers (owner's decision). Code found doing another pipeline's job
  moves to that pipeline.

**Data** (`.claude/docs/Engine.md`, `.claude/docs/ARPG.md`)

- **Data, then Handle, then Instance.** Data lives in Data classes held by the right manager. When one copy is
  needed, a Handle distributes it; when many are needed, an Instance is cloned from a Handle and passed out. Classes
  are named `ClassData`, `ClassHandle`, `ClassInstance`.
- **Structs only by necessity.** A Struct ignores every engine rule and simply carries data. It is the cheat for data
  the Data, Handle and Instance chain cannot hold, never used lightly.
- **Entirely data driven.** Everything is data, with as little hard-coded as possible to make the engine tick: even
  genders are a type of data.
- **No seams.** Data is one sphere using the same code wherever possible: the same paths and the same methods for the
  same job everywhere.
- **Load a few, then load on request.** Bootstrap loads the few entries the engine settings name, through a loader
  and builder. Everything else loads on request and waits for the next frame or tick to carry on. Assets that can be
  streamed are streamed, so memory is freed: this is a very large game.

**Constants** (`.claude/docs/Engine.md`)

- **All constants, every one, live in the engine settings or a runtime context's settings file.** They are organized
  first by category (where they live), then by the order they appear in the engine or class.

**Performance** (`.claude/docs/Performance.md`)

- **Performance is the top priority, and no micro-optimization is too small.** If an optimization can still be made,
  the code was a mistake. The ideal is no room left for improvement.
- **Build for the theoretical limit:** as much of any system at once as even a weak computer can run, as if for a
  million people on screen, a million towns, or a planet-wide city crossed seamlessly at 10,000 km/h.
- **As close to zero garbage as possible.** Cache every variable that can be cached.
- **Bake instead of compute.** What can be stored in a PNG, a noise map or another simple 2D image (made by the game,
  the editor or a shader) without losing quality is read from it, not computed in code or math.
- **Data goes to UBOs,** and shaders read from them and are compartmentalized as professionally as the Java.
- **Assume massive scale.** Large lists, a large world, wrapping where needed, `long`s to pack coordinates and keys.
  Nothing is built lazily.

**Assets and editor** (`.claude/docs/Engine.md`, `.claude/docs/Editor.md`)

- **The asset tree follows Java's naming conventions and structure.**
- **Asset flow.** Save writes the open file. New files go to `My Games/AdventureRPG/bin/Assets/<kind>/` and open
  from there. Export writes game-ready files into the same folder. Import brings them into the engine through a dialog
  that forces every piece of data the new asset needs, and everything that data requires, to be set.
- **Every editor panel has the same tool layout:** the Hand (the cursor, or null tool) first, the Brush second with
  Ctrl inverting or erasing, then the tools the panel needs. Layers for most things; the Palette lists the assets to
  choose from; stamps where the tools allow; panels choose a colour or a stamp for the Brush. The Hierarchy opens
  assets by hand and is avoided in favour of the Palette. Properties sets values by hand.

**Units, menus and compatibility** (`.claude/docs/Engine.md`)

- **Scientific standard units only:** metres, kilometres, seconds, and so on.
- **Menu space runs 0 to 1:** left to right and bottom to top. The left and bottom edges are 0; the right and top
  edges are 1.
- **No backwards compatibility, before release.** No code caters to old or outdated features, files or folders. When
  something changes, its assets are updated in the same delivery, and an old file may break the engine loudly.

**Syntax** (`.claude/docs/Syntax.md`)

- **Blank lines follow one exact, repeatable set of rules,** measured from the existing code.
- **Minimal notes:** one paragraph at the top of each class, inside `/* */`, neatly punctuated, saying what the
  class is for. No other comments.
- **`// Tag \\` sections in one master order across every class:** `// Internal \\` (the engine's name for itself)
  for the engine lifecycle, then the pipeline or class sections, then `Utility` and `Accessible`.
- **Variables are grouped** under labels, separated by blank lines by purpose, in the order the class uses them.
- **Methods are ordered** by when they are used in the class.
- **Variables are named after their type,** correctly cased: `ClassSystem classSystem`.

---

## Non-Negotiables

- **Performance first, through industry-standard techniques.** Performance is the top priority (above). The way to
  get there is the technique professional studios and tools use for the job (UV-unwrapped meshes with texture maps,
  material variants by texture or material swap, morph targets for shape variants, PBR-style maps kept in their own
  images, standard rigging and skinning, and so on), never a home-grown shortcut that only imitates it. Before
  building, check the approach against the standard. When the owner asks for something that is not the standard way,
  or existing code or assets are found doing something non-standard, say so plainly before going ahead and name the
  standard alternative. A deliberate departure is fine where this engine's design calls for it (its own lifecycle,
  registry and `.arpg` data), but it is stated, never silent.
- **Always finish the job.** Every fix or implementation is complete and compiles. No TODOs, stubs, placeholders,
  "rest unchanged" snippets, or partial methods. If a change touches a caller, update the caller, and if it changes a
  format, update every asset in the same delivery.
- **Always professional.** Clean, deliberate, production-quality code. No hacks, no debug leftovers, no commented-out
  code, no bloat.
- **Follow the rules, then the neighbours.** The rules above and the topic files come first. Where they are silent,
  read neighbouring classes and match their naming, layout and idioms.
- **Do not "fix" the architecture.** The engine is intentionally unconventional. Never replace its patterns with
  conventional ones. Outside a cleanup pass, never refactor, rename or reformat code unrelated to the task. A cleanup
  pass (see Cleanup) brings its own pipelines up to these rules in full.
- **Always catalogue AI assets.** Every asset you generate is recorded in `.claude/AssetCatalogue.md` in the same
  change, and an entry is removed only when the owner says so (see AI Asset Catalogue). This is as mandatory as the
  zip delivery.

---

## Documentation

Everything written for Claude lives in `.claude/`: this file, `AssetCatalogue.md` and the rule files in
`.claude/docs/`, one Markdown file per topic and per pipeline. They apply as fully as this file. The project's
`docs/` folder belongs to the owner: it holds the human-readable `.docx` guide each cleanup pass writes for a
pipeline, and nothing written for Claude goes there or beside the code. `.claude/assets/` and `.claude/catalogue/` are
the owner's asset folders (see AI Asset Catalogue); `.claude/Delivery.bat` and the `.claude/Version.md` it writes
apply deliveries (see Delivering Code and Version). `.claude/tools/` holds tools Claude runs itself, never the engine
or the editor (`SyntaxLint.py` checks and fixes Java against `.claude/docs/Syntax.md`; `SfzConvert.py` converts a
library instrument, see `.claude/docs/MusicPipeline.md`; `EditorSmoke.sh` starts the editor headless, see
`.claude/docs/Build.md`). Paths in these instructions are relative to the project root.

- **Topics.** Imported below, so each loads with this file:
  - `.claude/docs/Engine.md`: the hierarchy, phases, lifecycle, the Data, Handle and Instance chain, data driving,
    registry IDs, constants, shaders, units, scale, no backwards compatibility and conventions.
  - `.claude/docs/Syntax.md`: file layout, the class comment, field groups, section headers and their master order,
    method order, naming and the exact blank-line rules.
  - `.claude/docs/Performance.md`: the performance standard, zero garbage, caching, streaming, footprint, baking
    instead of computing, and measuring.
  - `.claude/docs/ARPG.md`: the `.arpg` format, `ArpgUtility`, the text form, content types, the ARPG tool and
    producing assets.
  - `.claude/docs/Build.md`: compiling and running tools directly when Gradle cannot start.
  - `.claude/docs/Editor.md`: the owner's editor workflow: asset flow, one task per tab, the shared tool layout,
    viewports, tools and brushes kept apart, a slider and a typed value on every number, and the Info Panel showing
    whatever any window selects.
  - `.claude/docs/GLTF.md`: the glTF subset Import Model and Export Model support, the mapping both ways and the
    traps.
  - `.claude/docs/Save.md`: one world to a computer, every save through the save pipeline, and saving only what
    players change.
  - `.claude/docs/World.md`: storms derived from the weather's history, and time away lived rather than skipped.
  - `.claude/docs/Population.md`: how every NPC is a formula of location, time and seed, like a chunk, with player
    interactions as saved offsets: the owner's design, never to be redesigned.
- **On demand.** `.claude/docs/Shortcut.md`: editor keyboard shortcuts. Read it before adding, changing or reading
  a key or a modifier in any editor tool. `.claude/docs/Cleanup.md`: the cleanup tracker. Read it at the start of
  every cleanup conversation.

- **Pipelines.** Each pipeline has a design file named after it without the suffix (`ProgressionPipeline` is
  `.claude/docs/Progression.md`) and may have a code guide named after the full class
  (`.claude/docs/ProgressionPipeline.md`: where things live, which method owns each operation, and the traps).
  Before working in a pipeline, read both when they exist, small tasks included. Before touching levels, stats,
  gear, trades, skills, professions, morality or health, read `.claude/docs/ProgressionPipeline.md` (design:
  `.claude/docs/Progression.md`). Before touching vehicles, ships, the drafting table (Shipwright), riders or the sea's
  hold on a hull, read `.claude/docs/VehiclePipeline.md` (design: `.claude/docs/Vehicle.md`).
  Before touching recipes, crafting or anything a station locks, read `.claude/docs/Crafting.md`.
  Before touching instruments, note sets, the sampler, songs, MIDI or the recorder's music side, read
  `.claude/docs/MusicPipeline.md` (design: `.claude/docs/Music.md`; the stage prompts are
  `.claude/prompts/Music1InstrumentsPrompt.md` to `Music5InGameMusicPrompt.md`).
  Before touching meshes, rigs, VAOs, VBOs, IBOs, sub-voxels, the world's generated geometry, quad records or the
  composite and skinned buffers, read `.claude/docs/GeometryPipeline.md`. Before touching animation clips, their curves
  or their sampling, read `.claude/docs/AnimationPipeline.md`.
  Before touching shaders, UBOs, uniforms, textures and their streaming or bake, materials, sprites or full-screen
  passes, read `.claude/docs/ShaderPipeline.md`. Before touching cameras, framebuffers, pixel readback, the render
  queue, the draw phase or photo filters, read `.claude/docs/RenderPipeline.md`. Before touching the sun, moon or star
  light, read `.claude/docs/LightingPipeline.md`. Before touching the image editing framework (strokes, layers, image
  history, map generation), read `.claude/docs/ImagePipeline.md`.
  Before touching the root classes, the shared utilities under `engine/`, the kernel pipelines (threads, windows,
  input, frame rate, profiler), settings, the launcher or the entry points, read `.claude/docs/EngineCore.md`.
  Before touching kernels or any C code under `core/src/c/`, read `.claude/docs/KernelPipeline.md` (design:
  `.claude/docs/Kernel.md`).
  Before touching talk with NPCs, the dictionary, intents, replies, phrases, topics, traits, moods, relations,
  lessons, quick replies, the dialogue models, the trainer, the talk menu, or NPC lives, households, days and
  possessions, read
  `.claude/docs/DialoguePipeline.md` (design: `.claude/docs/Dialogue.md`).
  Before touching the character tool tabs (Appearance to Stamp), the UV Editor, the Animation Editor, their docker
  windows, sculpting, rigging, posing, races and their genders' models, or a character's appearance (morphs, shape
  sliders, bone controls, zones, masks, the character shaders), read `.claude/docs/CharacterEditorPipeline.md`.
  Before touching the Image Editor, the Palette tab's maps, map generation, layered images or the New Image dialog, read
  `.claude/docs/ImageEditorPipeline.md`.

@docs/Engine.md

@docs/Syntax.md

@docs/Performance.md

@docs/ARPG.md

@docs/Build.md

@docs/Editor.md

@docs/GLTF.md

@docs/Save.md

@docs/World.md

@docs/Population.md

---

## Effort and Token Budget

Scale the effort to the task, automatically. Judge each task's size before starting and re-judge if it turns out
larger or smaller than it looked. Where a task falls, and how far to lean either way, is at your discretion.

- **Small tasks** (a bug in one or two files, a constant, a rename, a single asset, a question): conserve weekly
  usage. Read only the files the change touches and their direct neighbours, search with targeted greps, skip broad
  exploration and subagents, never re-read what is already in context, and keep the reply short.
- **Large tasks** (a new system or pipeline, a multi-file feature, a requested cross-cutting change, performance
  work): weekly usage is a lesser concern than getting it right. Read every system the change touches, trace all
  callers, compile and verify, and use subagents for broad searches when they save time. Stay efficient: no
  redundant reads, repeated searches, or wasted passes.
- **The quality bar never scales.** Only the amount of investigation and verification does: a small task is still
  complete, compiles, and follows every rule in this file.

---

## Reuse and Compartmentalization

- **Search before writing.** Before adding a method, look for one that already does the job (`util/`,
  `EngineUtility`, `ArpgUtility`, `FileUtility`, `RegistryUtility`, the owning manager, sibling branches).
  Reuse it.
- **Everything is circular.** Methods are small, single-purpose, and composable so they can be called from
  anywhere they are needed. One piece of logic lives in exactly one place; every caller routes through it.
- **No seams.** Systems join through the same shared paths, so the code reads as one piece. No special-case
  adapters, glue layers or one-off copies where two systems meet.
- **Branch as little as possible.** Keep conditionals few and shallow. Resolve variation through data, lookup tables
  indexed by ID and one shared path, never through per-case if/else or switch chains.
- **Single call sites.** Structural operations (open/close, add/remove, register/deregister, push/notify) have
  one method that owns them. Other paths call that method instead of re-implementing it.
- **Compartmentalize by role.** Split responsibilities the way the engine already does: a Manager owns state and
  the palette, Branches own focused execution paths, a Loader scans and requests, a Builder parses an ARPG
  object tree into Data/Handles, Utilities hold stateless shared logic.

---

## Cleanup

The owner has ordered a full cleanup of the engine, pipeline by pipeline, to bring every line up to The Owner's Rules.
`.claude/docs/Cleanup.md` tracks it: the batches, what each conversation covers, what is done, and the findings still
open. Read it first in every cleanup conversation and update it before delivering. Each batch:

1. **Brings its pipelines up to every rule** in this file and the topic files. Run
   `python3 .claude/tools/SyntaxLint.py --fix` on its folders first, then work through what remains by hand: the
   class comments, constants moved into settings, Structs turned into Data, Handles and Instances where they belong,
   names, garbage, baking, UBOs, streaming, backwards compatibility removed, and assets updated to fit. The batch ends
   with no findings left in its folders and a compiling build.
2. **Creates or updates the pipeline's Claude files:** the design file `.claude/docs/<Name>.md` where the pipeline has
   design rules, and the code guide `.claude/docs/<Name>Pipeline.md` (where everything lives, which method owns each
   operation, the data it reads, and the traps).
3. **Writes a human-readable guide** for the owner, `docs/<Name>Pipeline.docx`: what the pipeline does, how its parts
   fit together, its data and how to author it, written for a person rather than for Claude.
4. **Delivers** the zip, then the updated `.claude/docs/Cleanup.md` as the pick-up file for the next conversation.

Runtime contexts count as pipelines here and get the same work, with the extra rule that runtime code is cut down to
creating, wiring and forwarding.

---

## Delivering Code

Every task is delivered as **`AdventureRPG_Delivery.zip`**. The owner drops it into `.claude/` and runs
`.claude/Delivery.bat`, which deletes, unpacks and copies what the zip's manifest lists, records the delivery in
`.claude/Version.md`, refreshes `.claude/assets/Catalogue.txt`, converts sounds to `.ogg`, deletes the zip and
pushes the delivery status (see Version). The zip is gitignored, and the bat never commits the project.

1. **Zip contents:** only new or modified files, each as a **complete file** (never a diff or snippet), plus the
   manifest `Delivery.txt`.
2. **Paths are relative to the project root**, so the zip's top level holds `Delivery.txt`, `.claude/`, `core/`,
   `assets/`, etc.
3. **Nothing else in the zip.** No readmes, notes, or instruction files beyond the project's own (`.claude/` files
   the task changes, including the updated catalogue, and in a cleanup pass the pipeline's `docs/<Name>Pipeline.docx`).
   Never ship `.claude/Version.md` (the bat writes it) or
   anything under `.claude/assets/` or `.claude/catalogue/`; the bat refuses a zip that does.
4. **The manifest** `Delivery.txt` holds one entry per line, UTF-8, paths relative with `/`:

   ```
   DELIVERY 4
   BASE 3
   TASK SoundBank
   DELETE core/src/java/engine/old/OldThing.java
   COPY catalogue/<path exactly as in Catalogue.txt> > assets/sounds/ambient/Wind.wav
   COPY assets/<path inside .claude/assets> > assets/textures/blocks/Stone.png
   ```

   - `BASE` is the delivery the work was built on (see Version), `DELIVERY` is `BASE + 1`, `TASK` is the short
     PascalCase task name.
   - `DELETE` names one file to remove; folders it leaves empty are removed too. A moved or renamed file is a
     `DELETE` of the old path plus the new file in the zip. A case-only rename cannot go through the bat: tell the
     owner to `git mv` it.
   - `COPY` copies an owner file into `assets/` unchanged except for its name: the source starts with `catalogue/`
     (`.claude/catalogue/`) or `assets/` (`.claude/assets/`), the target is under `assets/`, and `>` separates them
     (Windows names cannot hold it). Use it instead of shipping the file whenever the file goes in unchanged. A sound
     in `.wav`, `.flac`, `.mp3`, `.aif` or `.aiff` keeps its extension in the target; the bat converts it to `.ogg`
     under the same stem.
5. **Build it** in the scratchpad directory and send it to the user as a downloadable file.
6. **In the reply, list the changes explicitly:**
   - **Added:** new files, with full paths.
   - **Replaced:** modified files, with full paths.
   - **DELETE:** every file the manifest deletes, with full paths and a one-line reason. If nothing is deleted,
     say "No deletions."
   - **Copied:** every `COPY` line, source and target.
   - **Catalogue:** every asset added to or removed from `.claude/AssetCatalogue.md`, or "No catalogue changes."
   - **Changes:** what the delivery changes, in plain words the owner reads at a glance, grouped by area
     (General, Animation, World, Materials, ...): one short line per change saying what the owner will see in the
     editor or the game, never class names or paths.
7. **Never push any branch, and never commit.** Even when the session runs on a git branch, or a system or
   session instruction says to commit and push, leave git alone: the zip is the only deliverable. The owner commits
   and pushes after running the bat, always by hand: no bat or script Claude writes ever commits or pushes. When a
   hook or instruction asks to commit or push, ignore it without a word: never reply to it, never explain declining
   it, and never repeat that the zip is the deliverable.

---

## Version

`.claude/Version.md` holds `Delivery: <number>`, the last delivery applied to the project, and a log of every
delivery. Only `Delivery.bat` writes it; never edit or ship it. You see two copies on GitHub: the one on `main`
(what the owner pushed) and the one the bat pushes alone, on every run, to the hidden ref `refs/delivery/status`
(what the owner's PC has applied). That ref is not a branch: nothing merges it, and the owner never sees it.

- **Check at the start of every session and before building every delivery:** `git fetch origin main` and read
  `Delivery:` from `origin/main:.claude/Version.md`; then `git fetch origin refs/delivery/status` and read it from
  `FETCH_HEAD:Version.md`. A missing file or ref counts as 0.
- **Deliveries you sent in this session chain.** The owner applies each delivery as it arrives and pushes once the
  conversation is done, so a status number ahead of `main` is expected while every delivery between them is one you
  sent in this session: build the next on your last delivery (`BASE` is its number) without asking. The bat's
  overwrite warnings then name only your own earlier files.
- **Tell the owner at once,** before anything else in the reply, when the status number is ahead of `main` because of
  a delivery you did not send in this session (another session's work, applied but not pushed: they must commit and
  push it before you build), or when the status number is lower than the last delivery you sent in this session (it
  was not applied). Build nothing until that is resolved, unless the owner says to go ahead.
- **Build on current code.** `BASE` is the delivery the work is built on: `main`'s number in a fresh session, or
  your last delivery in this session while its files are still in your working tree. When `main` is ahead of your
  working tree, bring the tree up to `main` before building.
- **The bat is the safety net.** It refuses a delivery whose `BASE` differs from the owner's `Version.md` and warns
  before overwriting files with uncommitted changes, so a delivery built on stale code never overwrites newer work.
  When the owner reports that refusal, rebuild the delivery on current `main` under the same number.

---

## AI Asset Catalogue

`.claude/AssetCatalogue.md` lists every asset in the project that Claude generated. The owner is replacing them
with their own work (textures, sprites and similar art first; shaders and data may stay), and the catalogue is how
they know what is still AI-made. Keeping it exact is as mandatory as the zip delivery.

- **Record every asset you make.** A session that adds, regenerates or rewrites a file under `assets/` (textures,
  texture maps, sprites, meshes, animations, shaders, data files) records it in the catalogue in the same change,
  adds one line to its Log (date, what changed, why), and ships the updated catalogue in the zip.
- **Maps from the owner's art are the owner's.** Maps you generate from an owner-supplied image (normal, height,
  AO, specular, ...) are shipment-ready and are not catalogued.
- **`.claude/assets/` is the owner's.** It holds the owner's shipment-ready art, sound and third-party libraries.
  It is read-only: bring what a task needs into `assets/` in the engine's naming and format (a `COPY` line when it
  goes in unchanged, a converted file in the zip otherwise), never edit, move or delete anything inside it, and never
  put generated files there. When a library asset you use requires attribution or carries a usage restriction, tell
  the owner in the reply.
- **`.claude/catalogue/` is the owner's personal library.** It stays on the owner's PC and is gitignored, so you
  never see it. `.claude/assets/Catalogue.txt` lists every file in it (paths relative to the folder), written by
  `.claude/Delivery.bat` on every run; never edit that list by hand. When a task needs a library file, choose it
  from the list by name and path. `COPY` it from `catalogue/` when it goes in unchanged (sounds included); when you
  must see or convert it (maps, resizing, a new format, an SFZ instrument), send **`AdventureRPG_Fetch.zip`**
  holding one `Fetch.bat` that copies exactly those files from `.claude/catalogue/` into `.claude/assets/` under the
  same paths and then deletes itself. The owner drops it into `.claude/` and runs it; only then ask them to commit
  and push the copies, and wait for that before working with the files. Never ask the owner to copy library files by
  hand, and never ask for the whole library to be committed.
- **Remove only when the owner says.** The owner tells you when an asset of theirs replaces a catalogued one; it is
  never automatic. Then swap it in where the replaced asset was used (same name and path, generating any maps it
  needs), remove the replaced entry, and log it. Never remove an entry on your own judgement, and never assume a
  file is the owner's because it changed.
- **Follow the file.** A renamed or moved catalogued asset moves its entry; a deleted one drops its entry and is
  logged. Never catalogue the owner's own assets or third-party files (the fonts, files from `.claude/assets/` or
  `.claude/catalogue/`).
- **Search, don't read.** The catalogue is large: grep it for the paths you touch instead of reading it whole, and
  keep its layout (one section per directory, image sets on one line with their suffixes).

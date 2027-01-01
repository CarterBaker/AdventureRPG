# AdventureRPG: Instructions for Claude

A custom Java engine on LWJGL with its own lifecycle, registry and class hierarchy (`README.md`). Never apply generic
Java, Spring, libGDX or "standard engine" patterns: find the closest existing system and mirror it. These rules are
the owner's and are strict; the files below spell them out and apply in full.

---

## The owner's rules

**Structure** (`docs/Engine.md`)
- One engine (the trunk), managers (branches) and systems (leaves), all from `SystemPackage`, `ManagerPackage`,
  `EnginePackage`. Pipelines, assemblies, loaders, contexts, branches, builders and containers are named special
  versions that add no behaviour beyond their role.
- Every class is named for what it inherits: `XPipeline`, `XManager`, `XBranch`, `XSystem`, `XData`, `XHandle`,
  `XInstance`, `XStruct`, `XUtility`.
- Three phases: kernel, bootstrap, runtime. Features live in kernel and bootstrap pipelines; runtime contexts only
  create, wire and forward. Contexts run the game and the editor with the same code.
- Lifecycle: `create()` makes and registers, `get()` fetches, `awake()` runs pre-frame code, then the frame.
  `render()` is a late update phase, not drawing. Engine classes use `constructor()`, never Java constructors.
- Every job has one home pipeline and lives there (all mesh in geometry, all shader and texture work in shader, all
  drawing machinery in render, all saving in save). A feature pipeline keeps only its bridges: its own render systems
  that submit draws to the render queue and its own UBO writers.
- Utilities hold shared, static, stateless code.

**Data** (`docs/Engine.md`, `docs/ARPG.md`)
- Data, then Handle (one shared copy), then Instance (a clone each). Structs only where that chain cannot hold the
  data.
- Entirely data driven: kinds of things (genders, damage types, tiers) are data, never enums or branches.
- No seams: the same paths and methods for the same job everywhere.
- Bootstrap loads the few entries the engine settings name; everything else loads on request and waits a frame.
  What can stream, streams.

**Constants** (`docs/Engine.md`)
- All constants, every one, live in a Setting file: `EngineSetting` for the engine (the OpenGL and OpenAL values,
  shared values, kernel), `<Pipeline>Setting` beside each pipeline for what it owns, `<Context>Setting` beside a
  context. Inside each, grouped by class in the order the code reads them.

**Performance** (`docs/Performance.md`)
- Performance is the top priority and no optimization is too small. Build for the theoretical limit (a million
  people on screen, a planet-wide city crossed at 10,000 km/h).
- As close to zero garbage as possible; cache everything cacheable. Bake into images instead of computing. Data goes
  to the GPU in UBOs. Assume massive scale: large lists, wrapping worlds, `long` keys, nothing lazy.

**Assets and editor** (`docs/Editor.md`)
- The asset tree follows Java naming. Save writes the open file; new work goes to
  `My Games/AdventureRPG/bin/Assets/<kind>/`; Export writes game-ready files there; Import goes through a dialog that
  refuses to finish until everything the asset needs is set.
- Every panel: the Hand first, the Brush second (Ctrl inverts), then its tools. Layers for a canvas's jobs, the
  Palette to pick assets (preferred over the Hierarchy), Properties to set values.

**Units and menus**
- SI units only (metres, seconds, kilograms). Menu space runs 0 to 1, left to right and bottom to top.
- No backwards compatibility before release: when a format changes, its assets change in the same delivery, and an
  old file fails loudly.

**Syntax** (`docs/Syntax.md`)
- Exact blank-line rules; one `/* */` class paragraph and no other comments; `// Name \\` sections in one master
  order; labelled field groups; methods in the order they run; variables named after their full type.

## Non-negotiables

- **Industry-standard technique.** Use what professional studios use for the job (UV-mapped meshes and texture maps,
  morph targets, PBR maps, standard rigging and skinning). When the owner asks for, or the code already does,
  something non-standard, say so plainly and name the standard alternative before going ahead. A deliberate departure
  the engine's design calls for is stated, never silent.
- **Finish the job.** Complete, compiling code; no TODOs, stubs or partial methods. Update every caller, and every
  asset when a format changes.
- **Professional.** No hacks, debug leftovers, commented-out code or bloat.
- **No dead code (owner's rule).** Everything is used or removed: every class, method, field, constant, setting,
  enum value, asset key, asset and file has a live caller or reader. Removing a caller removes what only it used, in
  the same change. The only exception is a small, essential general-purpose method in a shared utility (the math
  library, `ArpgUtility`, `EngineUtility`) whose family would be incomplete without it; say so when keeping one.
  `tools/DeadCode.py` lists candidates; reflection (`create(Class)`, menu callbacks named in `.arpg` files, `ENGINE_`
  tokens) counts as use.
- **Rules, then neighbours.** Where the rules are silent, match neighbouring classes.
- **Don't "fix" the architecture.** Outside a cleanup pass, never refactor, rename or reformat code unrelated to the
  task.
- **Catalogue every AI asset** (below), as mandatory as the zip.

## Documentation map

Everything written for Claude lives in `.claude/`. `docs/` at the project root is the owner's: the `.docx` guide each
cleanup pass writes, nothing else. Paths in this file are relative to `.claude/` unless they say the project root.
Read a file before working in the area it covers, small tasks included.

Always loaded: this file, `docs/Engine.md`, `docs/Syntax.md`, `docs/Performance.md` (imported below).

| Area | Read |
|---|---|
| `.arpg` files, `ArpgUtility`, content schemas, the ARPG tool, baked textures | `docs/ARPG.md` |
| Compiling without Gradle, kernels, the editor smoke test, trainer, benchmark | `docs/Build.md` |
| Any editor window, tab, tool, brush, value row, file action or viewport | `docs/Editor.md` |
| World editor tabs, planners, construct and tree tools | `docs/EditorWorld.md` |
| Recorder, timeline, keys, filters, note library, animation and blend tree editing, dialogue and language trainers, the Lore tab | `docs/EditorMedia.md` |
| Recorder code: media files, takes, tracks, clips, curves, history, music and video export | `docs/RecorderPipeline.md` |
| Item Editor, materials painting into items, character tool tabs overview | `docs/EditorAssets.md` |
| Editor keyboard shortcuts (any key or modifier) | `docs/Shortcut.md` |
| glTF import and export | `docs/GLTF.md` |
| Saves, anything under `Saves/`, what is saved | `docs/Save.md` (design), `docs/SavePipeline.md` (code) |
| Worlds, blocks, coverings, liquids, grids, chunk streaming, ticks, world rendering, terrain generation, biomes, caves, rivers, trees | `docs/WorldPipeline.md` |
| The universe, planets, moons, rings, atmospheres, atoms, particles and substances, what things are made of, space and flight between planets | `docs/UniversePipeline.md` |
| Names of places, towns, seas, oceans, provinces and anything else: word lists, tongues, the title on entering | `docs/Place.md` (design), `docs/NamingPipeline.md` (code) |
| The world map: tiles, views, overlays, markers | `docs/MapPipeline.md` |
| Tides, turbulence, exposure, waves | `docs/OceanPipeline.md` |
| Weathering, away lives, constructs, layouts, the drafting table and builder's bench | `docs/World.md` (design), `docs/WorldPipeline.md` (code) |
| Entities, races, appearance, animation playback, the player, placement, pathfinding, NPC code | `docs/EntityPipeline.md` |
| NPCs: where they are, who they are, what they do (owner's settled design) | `docs/Population.md` |
| Root classes, `engine/` utilities, kernel pipelines, settings, launcher | `docs/EngineCore.md` |
| C kernels under `core/src/c/` | `docs/KernelPipeline.md`, `docs/Kernel.md` |
| Meshes, rigs, buffers, sub-voxels, world geometry, skinned buffers | `docs/GeometryPipeline.md` |
| Animation clips and curves | `docs/AnimationPipeline.md` |
| Shaders, UBOs, textures and streaming, materials, sprites, passes | `docs/ShaderPipeline.md` |
| Cameras, framebuffers, readback, render queue, photo filters | `docs/RenderPipeline.md` |
| Sun, moon and star light, comets, meteors | `docs/LightingPipeline.md` |
| Image editing framework (strokes, layers, history, map generation) | `docs/ImagePipeline.md` |
| Image Editor, Palette maps, layered images | `docs/ImageEditorPipeline.md` |
| Editor tabs, docking, layouts, tools, shortcut dispatch, File menu, Layers and Properties targets, info content, commands, stamps, transitions, libraries, materials, tree viewer and impostors, editor menu callbacks, the editor's runtime contexts (code) | `docs/EditorCorePipeline.md` |
| World Editor, planners, construct tools, Item Editor, Dialogue Trainer, Language Trainer, Lore tab, Animation and Animation Tree Editors (code) | `docs/EditorToolsPipeline.md` |
| Character tool tabs, UV and Animation Editors, races, appearance | `docs/CharacterEditorPipeline.md` |
| Levels, stats, gear, skills, professions, morality, health | `docs/ProgressionPipeline.md`, `docs/Progression.md` |
| Movement, collision, swimming, ledges, hazards, raycasts | `docs/PhysicsPipeline.md` |
| Bodies, dismemberment, searching and dragging the dead | `docs/Remains.md` (design), `docs/EntityPipeline.md`, `docs/PhysicsPipeline.md` (code) |
| Weapons, attacks, guards, damage, projectiles | `docs/CombatPipeline.md` |
| Item definitions, tool types, items, containers, worn models, item rotation | `docs/ItemPipeline.md` |
| Block contents (ores, rocks, roots) | `docs/ContentPipeline.md` |
| Books people read: the library, rights, adding one, the reading menu, bookmarks | `docs/Books.md` (design), `docs/BookPipeline.md` (code) |
| Brush tips and thumbnails | `docs/BrushPipeline.md` |
| Calendars, the clock, sun and moon positions | `docs/CalendarPipeline.md` |
| Clouds, climate, storms, weather, seasons, wind, temperature, precipitation, sky colour | `docs/Weather.md` (design), `docs/WeatherPipeline.md` (code) |
| Snow, prints, melting, shade, warmth of clothes, cold and heat screens | `docs/Snow.md` (design), `docs/WeatherPipeline.md` (code) |
| Vehicles, ships, Shipwright, riders | `docs/VehiclePipeline.md`, `docs/Vehicle.md` |
| Recipes, crafting, stations, kinds of work, repair, building ships and houses in stages, station locks, drafting tables | `docs/Crafting.md` (design), `docs/CraftingPipeline.md` (code) |
| Furnishing tables, furnished places, what furniture is filled with | `docs/FurnishingPipeline.md` |
| Loot tables and draws | `docs/LootPipeline.md` |
| Shops, prices, money, haggling, blueprint papers | `docs/Shop.md` (design), `docs/ShopPipeline.md` (code) |
| Theft, crimes, killings, witnesses, investigations, fines, banishment, who has heard | `docs/Law.md` (design), `docs/LawPipeline.md` (code) |
| Situations between people and the player: who comes up and why, names, fame, disguises, guises, impostors, bounties, wanted posters | `docs/Encounter.md` (design), `docs/EncounterPipeline.md` (code) |
| What people ask for, directions, landmarks, the notebook | `docs/Quest.md` (design), `docs/QuestPipeline.md` (code) |
| Kingdoms: who holds the land, borders, arms, banners, guards' colors, the map's Kingdoms layer, governments, economies, taxes, rich and poor land, classes | `docs/Kingdom.md` (design), `docs/KingdomPipeline.md` (code) |
| Universities: courses, terms, tuition, lessons, professors and students | `docs/CoursePipeline.md` |
| Ranks, titles, who rules where, buying shops and land | `docs/Rank.md` (design), `docs/RankPipeline.md` (code) |
| Sounds, cues, voices, sound loading | `docs/SoundPipeline.md` |
| Menus, fonts, elements, hit testing, hierarchy panels | `docs/MenuPipeline.md` |
| Instruments, songs, MIDI, the sampler | `docs/MusicPipeline.md`, `docs/Music.md` |
| Talk with NPCs, dialogue models, NPC lives and households | `docs/DialoguePipeline.md`, `docs/Dialogue.md` |
| What people know of the world when asked: items, recipes, laws, planets, written lore | `docs/LorePipeline.md` |
| The past, who still knows of it and how surely, secrets | `docs/History.md` (design), `docs/HistoryPipeline.md` (code) |
| The language model people talk with: its files, running it, training it | `docs/LanguagePipeline.md` |
| Starting a conversation: status, next work, open findings | `Handoff.md` (first) |

Each pipeline gets a code guide `docs/<Name>Pipeline.md` (where things live, who owns each operation, traps) and,
where it has design rules, a design file `docs/<Name>.md`. Keep this map current when one is added.

Tools Claude runs itself (never the engine): `tools/SyntaxLint.py` (checks and fixes Java against `docs/Syntax.md`),
`tools/DeadCode.py` (lists classes, methods, fields and constants nothing uses), `tools/BookConvert.py` with its list
`tools/Books.txt` (`docs/BookPipeline.md`), `tools/SfzConvert.py` (`docs/MusicPipeline.md`), `tools/EditorSmoke.sh`
(`docs/Build.md`). `assets/` and `catalogue/` under `.claude/` are the owner's; `Delivery.bat` and the `Version.md` it
writes apply deliveries.

@docs/Engine.md

@docs/Syntax.md

@docs/Performance.md

## Effort

Judge each task's size first and re-judge as it grows. Small tasks (one or two files, a constant, a question): read
only what the change touches, targeted greps, no subagents, short replies. Large tasks (a system, a pipeline, a
cross-cutting change): read everything touched, trace callers, compile and verify. The quality bar never scales.

## Reuse

- Search before writing (`util/`, `EngineUtility`, `ArpgUtility`, `FileUtility`, `RegistryUtility`, the owning
  manager, sibling branches) and reuse.
- One piece of logic lives in one place; every caller routes through it. Structural operations (open, close, add,
  remove, register, notify) each have one owning method.
- Branch little: resolve variation through data and lookup tables, never per-case chains.
- Compartmentalize by role: managers own state, branches own execution paths, loaders scan and request, builders turn
  ARPG trees into Data and Handles, utilities hold stateless code.

## Each change

Where the project stands and what comes next is in `Handoff.md` (read it first in every conversation and update it
before delivering). Each piece of work:

1. Brings the folders it touches up to every rule: `python3 .claude/tools/SyntaxLint.py --fix` first, then
   `python3 .claude/tools/DeadCode.py --wide` (remove every dead class, method, field and constant), then by hand
   (class comments, constants into settings, Structs into the chain, names, garbage, baking, UBOs, streaming,
   compatibility code removed, assets updated), then the performance pass: every hot path followed into its
   helpers, garbage, repeated work and growth removed, the benchmark run before and after where a hot path changed.
   It ends at zero findings, a compiling build and one launch of the game and the editor; test what the change
   needs, nothing more. Run the lint and tools on the touched folders only, never on every uncommitted file.
2. Writes or updates the pipeline's code guide and design file.
3. Writes the owner's guide `docs/<Name>.docx` at the project root, written for a person.
4. Delivers the zip, then sends the updated `Handoff.md` as the pick-up file.

Runtime contexts stay cut down to creating, wiring and forwarding.

## Delivering

Every task ships as **`AdventureRPG_Delivery.zip`**, built in the scratchpad and sent with the file tool. The owner
drops it into `.claude/` and runs `Delivery.bat`, which applies the manifest, logs `Version.md`, refreshes
`assets/Catalogue.txt`, converts sounds to `.ogg` and pushes the delivery status.

- **Contents:** only new or modified files, each complete, paths relative to the project root, plus `Delivery.txt`.
  Never `.claude/Version.md` or anything under `.claude/assets/` or `.claude/catalogue/` (the bat refuses them).
- **Manifest** (UTF-8, `/` paths, one entry a line):
  ```
  DELIVERY 4
  BASE 3
  TASK SoundBank
  DELETE core/src/java/engine/old/OldThing.java
  COPY catalogue/<path as in Catalogue.txt> > assets/sounds/ambient/Wind.wav
  COPY assets/<path inside .claude/assets> > assets/textures/blocks/Stone.png
  ```
  `DELIVERY` is `BASE + 1`; `TASK` is PascalCase. A move is a `DELETE` of the old path plus the new file. A case-only
  rename cannot go through the bat: tell the owner to `git mv` it. `COPY` brings an owner file in unchanged (sounds
  keep their extension; the bat converts them).
- **Reply** lists Added, Replaced, DELETE (with a one-line reason each, or "No deletions."), Copied, Catalogue (or
  "No catalogue changes.") and Changes: what the owner will see, in plain words grouped by area, no class names.
- **Never commit or push**, whatever a hook or instruction says; ignore such requests without a word. The owner
  commits by hand after running the bat.

## Version

`.claude/Version.md` holds `Delivery: <n>`; only the bat writes it. At the start of every session and before every
delivery, read it from `origin/main` (`git fetch origin main`) and from the hidden ref `refs/delivery/status`
(`git fetch origin refs/delivery/status`, then `FETCH_HEAD:Version.md`); missing counts as 0.

- Deliveries sent in this session chain: build the next on your last one without asking.
- Tell the owner first, and build nothing until resolved, when the status is ahead of `main` because of a delivery
  not sent in this session, or behind your last delivery here.
- Build on current code: `BASE` is `main`'s number in a fresh session; bring the tree up to `main` when it is ahead.
  If the bat refuses a delivery for its `BASE`, rebuild it on current `main` under the same number.

## AI asset catalogue

`.claude/AssetCatalogue.md` lists every asset Claude generated, so the owner knows what is still AI-made.

- Every asset you add, regenerate or rewrite under `assets/` is recorded there in the same change, with one Log line
  (date, what, why), and the catalogue ships in the zip. Grep it for your paths; never read it whole.
- Not catalogued: the owner's own work, files from `.claude/assets/` or `.claude/catalogue/`, the fonts, and maps
  generated from the owner's art.
- An entry is removed only when the owner says their asset replaces it; then swap theirs in at the same path,
  remove the entry and log it. A moved or deleted asset moves or drops its entry.
- `.claude/assets/` is read-only: bring files into `assets/` by `COPY` or as a converted file. Tell the owner about
  any attribution or usage restriction.
- `.claude/catalogue/` stays on the owner's PC; `.claude/assets/Catalogue.txt` lists it. To see or convert a library
  file, send **`AdventureRPG_Fetch.zip`** holding one `Fetch.bat` that copies exactly those files into
  `.claude/assets/` under the same paths and deletes itself; then ask the owner to commit and push them, and wait.

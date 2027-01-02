# AI Asset Catalogue

Every asset in this project that Claude generated. The owner replaces these with their own work over time, so this
file is the record of what is still AI-made. The rules for keeping it are in `.claude/CLAUDE.md` under
"AI Asset Catalogue". An entry leaves this file only when the owner says their own asset has replaced it.

Not listed: the owner's assets and libraries in `.claude/assets/` and `.claude/catalogue/` and anything copied
from them, maps generated from the owner's art (the owner's by rule), and the third-party fonts
`assets/fonts/IMFellEnglish.ttf` and `assets/fonts/MontserratAlternates.ttf`.

---

## Log

One line per session that changed this file: the date, what was added or removed, and why.

- 2026-10-29: Catalogue created. Every file under `assets/` recorded as AI-generated (2187 images, 172 shaders,
  1436 data files), the two fonts excepted.
- 2026-10-29: Rule change. Maps generated from the owner's art are the owner's and are not catalogued;
  `.claude/assets/` added as the owner's asset folder.
- 2026-10-29: `.claude/catalogue/` added as the owner's personal library, listed in `.claude/assets/Catalogue.txt`.
- 2026-10-30: Sound pipeline. Added the transport icons `LoopIcon`, `PauseIcon`, `PlayIcon`, `RecordIcon`,
  `RewindIcon`, `SkipEndIcon` and `StopIcon`, the interface sounds `Click.wav` and `Confirm.wav` with their
  companions, the `SoundLibrary.arpg` menu and the `Sounds.arpg` schema; regenerated `Recorder.arpg` (icon transport,
  sound clip bars) and `EditorWindow.arpg` (Sound Library entry).
- 2026-10-30: Full game audio. Added 159 generated placeholder sounds (footsteps per surface, movement, water,
  combat, blocks, items, trees, weather, ambience, ships, cannons, chests, progression, vitality, interface and three
  music pieces), a companion `.arpg` for every sound the game plays (generated or imported from the library), 106 sound
  cues under `assets/soundcues/` and the `SoundCues.arpg` schema; rewrote `TerraArcanaBlocks.arpg` and every covering
  (surface sounds), `Cannons.arpg` and `Furniture.arpg` (action cues), the game menus (open, close and click cues),
  `Launcher.arpg` (manifest) and the `Blocks`, `Coverings`, `Items` and `Sounds` schemas.
- 2026-10-30: Sounds are Ogg Vorbis only. The 134 generated `.wav` sounds under `assets/sounds/` renamed to `.ogg`,
  converted on the owner's PC.
- 2026-10-30: Removed `sounds/interface/Confirm.ogg` and its companion `Confirm.arpg`: no cue or code plays it.
- 2026-10-30: Tree performance and fades. Added `shaders/trees/includes/TreeFade.glsl` (dithered hand-over between a
  tree's looks); rewrote `TreeBarkShader.fsh`, `TreeLeafShader.fsh` (fade) and `TreeLeafSprig.glsl` (far leaves read
  as solid foliage without tracing blades).
- 2026-10-30: Tree Planner and Tree Viewer. Added the menus `TreePlanner.arpg` and `TreeViewer.arpg`, the shaders
  `editor/treeviewer/TreeViewerBarkShader` and `TreeViewerLeafShader` (`.arpg` and `.fsh`) with `TreeViewerLight.glsl`,
  and the materials `TreeViewerBarkMaterial.arpg` and `TreeViewerLeafMaterial.arpg`; regenerated `EditorWindow.arpg`
  (Tree Planner and Tree Viewer entries in the World menu).
- 2026-10-30: Vehicles (recorded again after the tree change overwrote this file). Added the textures `Ratlines`,
  `Rope`, `Rungs` and `ShipGlass` under `textures/items/standard/` and the test ship `vehicles/Galleon.arpg`; removed
  `schemas/Ships.arpg` and `ships/Sloop.arpg`, deleted when ships became vehicles.
- 2026-10-31: Rewrote `menus/editor/BiomePlanner.arpg`: the 3x3 biome grid is held square at the top of its panel.
- 2026-10-31: Ship waist, rig and furniture. Added the texture `ShipGrating` under `textures/items/standard/` (grated
  hatch lids); regenerated `vehicles/Galleon.arpg` (open waist, guns behind their own ports, two-floor captain's loft
  with a porch, more windows), `menus/Shipwright.arpg` (Waist tool, mast buttons removed), `schemas/Vehicles.arpg`
  (waists), `items/furniture/Furniture.arpg` and the meshes `furniture/Barrel.arpg` and `furniture/CargoCrate.arpg`
  (barrels and crates open as containers).
- 2026-10-31: Transitions, and the Recordings tool. Added the 12 transitions under `assets/transitions/` with the
  `Transitions.arpg` schema, the shader `editor/recorder/TransitionShader` (`.arpg` and `.fsh`) with the material
  `RecorderTransitionMaterial.arpg`, and the menus `Transitions.arpg` and `Recordings.arpg`; regenerated
  `Recorder.arpg` (recordings panel moved to its own tool, transition marks on clips) and `EditorWindow.arpg`
  (Recordings and Transitions entries).
- 2026-10-31: Shipwright table rework. Regenerated `vehicles/Galleon.arpg` (a boarding ladder over either side of the
  main deck amidships; otherwise unchanged and buildable at the new table), `menus/Shipwright.arpg` (catalogue panel,
  line naming what is under the cursor, turn buttons, tool buttons inline so the picked one lights) and
  `schemas/Vehicles.arpg` (`boarding_ladders`). The texture `ShipGrating` is no longer used by any lid; its entry
  stays until the owner says otherwise.
- 2026-11-01: Shipwright catalogue and dialogs. Regenerated `menus/Shipwright.arpg` (scrolling pictured catalogue with
  section headings, one Open button, the Ships, Confirm and Notice dialogs).
- 2026-11-01: Shipwright railings. Regenerated `vehicles/Galleon.arpg` (the stern porch is now the poop deck drawn
  three octants further aft and railed round, its two stern windows below moved onto the new counter),
  `menus/Shipwright.arpg` (Porch button removed, name-only catalogue tiles) and `schemas/Vehicles.arpg` (`railings`,
  no `porch`).
- 2026-11-01: Character tool suite. Added `menus/editor/CharacterDock.arpg` (docker window for the character and
  animation panels), `menus/editor/AnimationTimeline.arpg` (timeline docker with a dope sheet) and
  `shortcuts/AnimationTimeline.arpg`; regenerated `menus/editor/CharacterEditor.arpg` (Sculpt and Rig modes, panels
  moved to dockers), `menus/editor/AnimationEditor.arpg` (Undo and Redo, panels and timeline moved to dockers),
  `menus/editor/EditorWindow.arpg` (the five new windows in the Content menu), `shortcuts/Tools.arpg` (Inflate,
  Pinch, Flatten, Nudge), `shortcuts/CharacterEditor.arpg` (undo routed by mode, Ctrl inverts a sculpt stroke) and
  `shortcuts/AnimationEditor.arpg` (undo, redo, pose snap).
- 2026-11-02: Modelled characters. Regenerated `mesh/characters/humanoid/HumanoidBodyMesh.arpg` (one mesh with the
  whole anime-style head modelled in: eyeballs, lids, lashes, brows, lips, teeth, ears; zones, freckle/blush/lip/liner
  masks and 48 morph targets for the face and body sliders, blinks and expressions), `BobHairMesh`, `PonytailHairMesh`
  and `ShortHairMesh`, and the features `BobHair`, `PonytailHair` and `ShortHair`; added `LongWavyHairMesh`,
  `LongStraightHairMesh` and their features, the shader includes `CharacterAppearance.glsl`, `CharacterSurface.glsl`
  and `CharacterZone.glsl`; rewrote `StandardCharacterShader.vsh`/`.fsh`, `CharacterViewCharacterShader.fsh`,
  `entities/HumanoidEntity.arpg` (colors, palettes, details, shape sliders, expressions) and the `Entities` and
  `Features` schemas. Removed, as replaced by the modelled face: the head and nose meshes and features, the eye, brow
  and mouth features, the face overlay textures (`Face`, every eye, brow and mouth set), `Hair_A.png`,
  `CharacterFace.glsl`, and the hair styles `BunHair`, `BuzzHair`, `LongHair`, `MohawkHair`, `SpikyHair` and
  `SweptHair` (meshes and features), built for the old split head.
- 2026-11-02: Editor menus. Regenerated `menus/editor/EditorWindow.arpg` (every tool sorted into the Content, Assets,
  Characters, World, Media and Debug dropdowns, each sectioned under headers; the Testing dropdown folded into Media
  and Debug).

- 2026-11-02: Basic woman and man. Regenerated `mesh/characters/humanoid/HumanoidBodyMesh.arpg` (anime proportions about
  seven heads tall, body rebuilt on anatomical forms, anime eyes with a full iris and a solid lash line, a
  `masculine` morph turning the woman into a man), the five hair meshes (refitted to the larger head),
  `rigs/HumanoidRig.arpg` (shoulders at ±0.175, arms in a slight A-pose), `entities/HumanoidEntity.arpg` (plain
  default colors, gender presets, arm anchors moved) and `schemas/Entities.arpg` (`genders`), and rewrote
  `CharacterSurface.glsl` (anime eye).
- 2026-11-02: Ship Viewer. Added the menu `menus/editor/ShipViewer.arpg`, the shader
  `editor/shipviewer/ShipViewerShader` (`.arpg` and `.fsh`) and the material `ShipViewerMaterial.arpg`, for the editor
  tab that shows each ship as it is saved at the Shipwright; regenerated `EditorWindow.arpg` (Ship Viewer button under
  Vehicles in the Assets dropdown).
- 2026-11-02: Ship Viewer follows the choice. Regenerated `menus/editor/ShipViewer.arpg` (Previous and Next toolbar
  removed; the viewer shows the ship chosen in the hierarchy or at the Shipwright).
- 2026-11-05: Grates. Regenerated `schemas/Vehicles.arpg` (`grates` in the deck default) for the Grate opening that
  covers a waist or other floor hole with a fixed walkable grate.
- 2026-11-05: Shipwright tabs. Regenerated `menus/Shipwright.arpg` (the seven tool buttons replaced by the Structure,
  Style, Masts and Furniture tabs) and `schemas/Vehicles.arpg` (`lips`, `glass_floors` and `gun_platforms` in the
  deck default) for the tabbed catalogue, lips, glass floors and gun platforms.
- 2026-11-05: Shipwright Hull and Fittings tabs. Regenerated `menus/Shipwright.arpg` (the Structure and Style tabs
  renamed Hull and Fittings, the floors and gun platform moved into Fittings).
- 2026-11-05: Ship Viewer views and cutaway. Rewrote `editor/shipviewer/ShipViewerShader.fsh` (the cutaway above the
  deck shown, the sea tint under the waterline), regenerated `materials/editor/ShipViewerMaterial.arpg` (`u_cutaway`)
  and `menus/editor/ShipViewer.arpg` (view, centre and deck toolbar, axis gizmo).
- 2026-11-05: Ship Viewer scene gizmo. Rewrote `editor/shipviewer/ShipViewerShader.fsh` (water tint removed, the cutaway
  a float `u_cutawayHeight`), regenerated `materials/editor/ShipViewerMaterial.arpg` and `menus/editor/ShipViewer.arpg`
  (only the deck − and + buttons; the gizmo's arms, cones and centre).
- 2026-11-05: Shipwright porches and roofs. Regenerated `schemas/Vehicles.arpg` (`roofs` in the deck default) for the
  Roof tool, and `menus/editor/ShipViewer.arpg` (the gizmo pinned inside the window's top-right corner).
- 2026-11-05: Shared view camera and tool actions. Regenerated `menus/editor/Tools.arpg` (action group and action row
  templates for the actions a canvas lists under its tools; the tools panel taller than the options panel).
- 2026-11-06: Face Editor. Added `menus/editor/FaceEditor.arpg` (toolbar, status bar and the Face Outliner and Face
  Properties row templates) and `shortcuts/FaceEditor.arpg` (save, undo, redo, drag snap); regenerated
  `menus/editor/EditorWindow.arpg` (the Face Editor, Face Outliner and Face Properties windows in the Characters menu)
  and `schemas/Entities.arpg` (a shape's `name` and `bones` targets, a gender's body `mesh`) for face controls and a
  body per gender.
- 2026-11-06: Male and female base characters. Deleted `mesh/characters/humanoid/HumanoidBodyMesh.arpg`, the hair
  meshes `BobHairMesh`, `LongStraightHairMesh`, `LongWavyHairMesh`, `PonytailHairMesh` and `ShortHairMesh` and their
  features (scrapped for new models). Added `HumanoidMaleMesh.arpg` and `HumanoidFemaleMesh.arpg` (clothes-free,
  realistic proportions, weighted to the rig and its face bones, blink, body and ear morphs, skin masks, eye, brow and
  lash zones), the hair-card meshes `MaleShortHairMesh`, `MaleMediumHairMesh`, `FemaleMediumHairMesh` and
  `FemaleLongHairMesh` with their features, the strand texture `textures/characters/standard/Hair_A.png` and the
  includes `CharacterHair.glsl` (hair sways in the wind) and `ToonLighting.glsl` (toon tones and rim light);
  regenerated `rigs/HumanoidRig.arpg` (15 face bones) and `entities/HumanoidEntity.arpg` (a body per gender, face
  controls on the face bones); rewrote `StandardCharacterShader.vsh`, `CharacterSurface.glsl` (card hair),
  `CharacterViewCharacterShader.fsh` and `LightingShader.fsh` (toon lighting for characters).
- 2026-11-06: World painting tools. Added `menus/editor/HeightEditor.arpg` (Height Editor toolbar),
  `menus/editor/BiomePalette.arpg` (biomes only) and `shortcuts/HeightEditor.arpg`, and 20 brushes (`Airbrush`,
  `Blender`, `Calligraphy`, `CalligraphyBack`, `Chalk`, `Chisel`, `CoarseSpray`, `Dashed`, `Dotted`, `Feather`,
  `FineSpray`, `FlatSoft`, `Grain`, `Ink`, `Leaf`, `Marker`, `Pencil`, `SoftDiamond`, `Sponge`, `Stipple`); deleted
  `menus/editor/Palette.arpg` (replaced by the Biome Palette); regenerated `menus/editor/Tools.arpg` (no brush row,
  option sliders and typed values), `menus/editor/Brushes.arpg` (thumbnail rows), `menus/editor/WorldEditor.arpg` (no
  layer toggle), `menus/editor/EditorWindow.arpg` (Height Editor and Biome Palette in the World menu),
  `shortcuts/Tools.arpg` (Raise and Lower), `shortcuts/WorldEditor.arpg` (no layer toggle), `schemas/Brushes.arpg`
  (ratio and angle) and `materials/editor/WorldEditorBrushMaterial.arpg`, and rewrote `WorldEditorBrushShader.fsh`
  (turned and squashed tips).
- 2026-11-06: Character Editor split and value sliders. Added `menus/editor/CharacterMeshEditor.arpg` (Mesh,
  Sculpt, Weights and Rig toolbar) and `shortcuts/CharacterMeshEditor.arpg` (the mesh keys and held modifiers);
  regenerated `menus/editor/CharacterEditor.arpg` (Appearance, Build and Equipment toolbar, number rows with a
  slider), `menus/editor/FaceEditor.arpg`, `menus/editor/AnimationEditor.arpg` and
  `menus/editor/AnimationTreeEditor.arpg` (number rows with a slider), `menus/editor/EditorWindow.arpg` (Character
  Mesh Editor in the Characters menu) and `shortcuts/CharacterEditor.arpg` (undo, redo and save only).
- 2026-11-06: Recorder split into tabs. Added `shortcuts/RecorderKeys.arpg` and `shortcuts/RecorderBin.arpg`;
  regenerated `menus/editor/Recorder.arpg` (the timeline, Keys, Bin, Assets and Settings menus, one per tab),
  `menus/editor/EditorWindow.arpg` (the four new Recorder tabs in the Media menu) and `shortcuts/Recorder.arpg` (no
  pane keys; the key actions moved to the Keys tab).
- 2026-11-06: One shared Properties tab and one tab per character look mode. Added `menus/editor/Properties.arpg`
  (the Info Panel's toolbar, rows and status with the biome palette rows) and `shortcuts/Properties.arpg`,
  `shortcuts/CharacterAppearance.arpg`, `shortcuts/CharacterBuild.arpg` and `shortcuts/CharacterEquipment.arpg`;
  deleted `menus/editor/InfoPanel.arpg`, `menus/editor/BiomePalette.arpg`, `shortcuts/InfoPanel.arpg` and
  `shortcuts/CharacterEditor.arpg` (replaced by those); regenerated `menus/editor/CharacterEditor.arpg` (toolbar
  without mode buttons) and `menus/editor/EditorWindow.arpg` (Properties, the three character tabs, no per-tool
  properties windows or Biome Palette).
- 2026-11-06: Races. Added `races/Human.arpg` (the male and female genders, each with its mesh, rig, material and
  animation tree, with the equipment anchors and appearance moved from the entity), `schemas/Races.arpg` and
  `menus/editor/EntityEditor.arpg` (the Entity Editor's row templates); regenerated `entities/HumanoidEntity.arpg`
  (names its race; genders and model moved to the race), `schemas/Entities.arpg` (a required `race`, no `genders` or
  `model`) and `menus/editor/EditorWindow.arpg` (the Entity Editor in the Characters menu).
- 2026-11-06: Entity Editor editing. Regenerated `menus/editor/EntityEditor.arpg` (choice rows that step and type a
  value, and action rows) so the Entity Editor makes, deletes and picks entities, races, genders and their models.
- 2026-11-07: Hands and the File and Edit menus. Regenerated `mesh/characters/humanoid/HumanoidMaleMesh.arpg` and
  `HumanoidFemaleMesh.arpg` (each hand mirrored across its forearm so the palms face the thighs with the thumbs
  forward; they were modelled on the wrong sides), `menus/editor/EditorWindow.arpg` (File and Edit menus) and
  `menus/editor/AnimationEditor.arpg`, `AnimationTreeEditor.arpg`, `BiomePlanner.arpg`, `CharacterEditor.arpg`,
  `CharacterMeshEditor.arpg`, `FaceEditor.arpg`, `HeightEditor.arpg`, `ItemEditor.arpg`, `Properties.arpg`,
  `Recorder.arpg`, `Recordings.arpg`, `TreePlanner.arpg` and `WorldEditor.arpg` (their new, save, revert, delete,
  undo and redo buttons moved to those menus).
- 2026-11-07: Bald genders. Regenerated `schemas/Races.arpg` (`""` allowed for `hair` in a gender's and the race's
  `features`) so a gender can wear no hair under a race whose default gives some.
- 2026-11-07: Properties tab laid out for editing; Entity Editor removed. Regenerated `menus/editor/Properties.arpg`
  (number rows with a slider, choice rows, a Copy button on groups in lists and maps) and
  `menus/editor/EditorWindow.arpg` (no Entity Editor in the Characters menu); deleted `menus/editor/EntityEditor.arpg`
  (its tool was removed; entities and races are edited in the Properties tab).
- 2026-11-07: Hair, Hand and Foot Editors and digit rigging. Regenerated `rigs/HumanoidRig.arpg` (three-joint thumb and
  finger chains on both hands and a toe at each foot's ball, laid by the editor's Rig Digits) and
  `mesh/characters/humanoid/HumanoidMaleMesh.arpg` and `HumanoidFemaleMesh.arpg` (hands and feet weighed onto them by
  Weigh Onto Digits), `menus/editor/EditorWindow.arpg` (Hair, Hand and Foot Editors in the Characters menu) and
  `shortcuts/CharacterMeshEditor.arpg` (keys every modelling tab shares).
- 2026-11-07: IK handles and hair sway. Regenerated `rigs/HumanoidRig.arpg` (IK handles on both arms, legs, thumbs and
  fingers, added with the editor's Add IK Handle) and `schemas/Rigs.arpg` (the `ik` handles), and rewrote
  `CharacterHair.glsl` (gusting, per-lock, tip-trailing sway with flutter and lift).
- 2026-11-07: Spring-bone hair. Regenerated `rigs/HumanoidRig.arpg` (14 hair spring chains of five joints, laid by the
  editor's Rig Hair Locks), `mesh/characters/humanoid/hair/FemaleLongHairMesh.arpg` and `FemaleMediumHairMesh.arpg`
  (long cards weighed onto the chains by Weigh Onto Locks) and `schemas/Rigs.arpg` (the `springs` chains and their
  ranges), and rewrote `CharacterHair.glsl` and `StandardCharacterShader.vsh` (each lock's sway phase read from its
  bind position, so it adds cleanly to the bones' motion).
- 2026-11-07: Active window and hint bar. Regenerated every `shortcuts/*.arpg` (a `hint` on each shortcut the hint bar
  lists, kept to its `canvases` and `tools` where it applies to only some), `schemas/Shortcuts.arpg` (the `hint`,
  `canvases` and `tools` fields) and `menus/editor/EditorWindow.arpg` (the hint bar along the foot of the main window,
  the dock raised above it).
- 2026-11-08: Appearance outliner range rows. Regenerated `menus/editor/CharacterEditor.arpg` (a pair row template: two
  typed value boxes side by side, for a shape slider's Min and Max beneath its default slider).
- 2026-11-08: Biome Outliner. Added `menus/editor/BiomeOutliner.arpg` (the biome list the World Editor paints from);
  regenerated `menus/editor/BiomePlanner.arpg` (no biome list, the grid across the tab), `menus/editor/Properties.arpg`
  (no biome palette rows: painting shows the selected biome's fields) and `menus/editor/EditorWindow.arpg` (Biome
  Outliner in the World menu).
- 2026-11-08: One image per menu element. Every game menu element (main, pause, launcher, settings, character,
  creator, inventory, HUD, Shipwright) now draws its own sprite, baked from the shared art at its size in a 1920x1080
  window (the launcher at 860x800) so it looks as before but can be painted alone: added the `menus/character/`,
  `menus/launcher/`, `menus/mainmenu/`, `menus/pausemenu/`, `menus/settings/` and `menus/shipwright/` sets and new
  `menus/creator/` and `menus/inventory/` images with companions; rebaked `hud/KeyCap`, `creator/SliderTrack` and
  `inventory/ViewFrame` (companion removed) at their element sizes; removed the shared `boards/`, `paper/`,
  `wood/WoodPanel`, `wood/WoodPeg`, `inventory/Inset` and `inventory/Slot` images and companions; regenerated the
  nine menus that reference them.
- 2026-11-09: World time ticking. Rewrote `schemas/Worlds.arpg` with the `tick_time` boolean (default true): a world
  without it stands at noon, as the Biome Viewer's planner world now does.
- 2026-11-12: Anime heads, eyes, teeth, overlays and part editors. Regenerated
  `mesh/characters/humanoid/HumanoidFemaleMesh.arpg` and `HumanoidMaleMesh.arpg` (new smooth anime heads with eye
  sockets, lids, mouth cavity and ears, face bones weighed, blink and `ear_point` morphs rebuilt, brow strips removed,
  bodies made exactly symmetric), the four hair meshes (locks lifted clear of the new skulls), `rigs/HumanoidRig.arpg`
  (face joints on the new heads, `parts` and `poses`), `races/Human.arpg` (eyes and teeth features, nipple and body
  hair colors and palettes, overlay details, each gender's overlay placement), `menus/editor/EditorWindow.arpg` (Eye
  and Mouth Editors), `shortcuts/Tools.arpg` (Crease and Relax), the schemas `Races.arpg`, `Features.arpg` and
  `Rigs.arpg`, and the shaders `CharacterAppearance.glsl`, `CharacterHidden.glsl`, `CharacterSurface.glsl`,
  `StandardCharacterShader.vsh`/`.fsh` and `CharacterViewCharacterShader.fsh` (bone masks, overlays). Added
  `HumanoidEyesMesh.arpg`, `HumanoidTeethMesh.arpg`, the features `HumanoidEyes` and `HumanoidTeeth`, the materials
  `CharacterEyeMaterial` and `CharacterTeethMaterial`, the editor pose clips under `animations/humanoid/poses/` and the
  overlay images `BodyHairTile`, `BrowOverlay`, `ChestHairOverlay`, `NippleOverlay`, `PubicHairOverlay` and
  `StomachHairOverlay`.
- 2026-11-12: Overlay styles and creator colors. Added the style images `BrowStraightOverlay`, `BrowThickOverlay`,
  `BrowThinOverlay`, `NippleSmallOverlay`, `NippleLargeOverlay`, `ChestHairLightOverlay`, `ChestHairCenterOverlay`,
  `StomachHairFullOverlay`, `PubicHairTrimmedOverlay`, `PubicHairFullOverlay` and `BodyHairLightTile`; regenerated
  `races/Human.arpg` (overlay `styles` and defaults, teeth color and palette), `schemas/Races.arpg`,
  `menus/CharacterCreator.arpg` (style row) and the shaders `CharacterAppearance.glsl` and `CharacterSurface.glsl`
  (teeth color).
- 2026-11-12: Editor startup fix. Regenerated `schemas/Races.arpg` (each overlay's `default` names a style of its own
  gender's overlay through a local path, so the editor no longer refuses the schema at boot).
- 2026-11-12: Professional base bodies in an A-pose. Regenerated `mesh/characters/humanoid/HumanoidMaleMesh.arpg` and
  `HumanoidFemaleMesh.arpg` (new game-topology bodies after the owner's references, about seven heads tall, the old
  heads enlarged and the old hands kept, body morphs regenerated), `HumanoidEyesMesh.arpg`, `HumanoidTeethMesh.arpg`
  and the four hair meshes (moved with the enlarged head), `rigs/HumanoidRig.arpg` (A-pose bind, head and face bones
  moved), every non-additive clip under `animations/humanoid/` and `animations/humanoid/poses/` (retargeted onto the
  A-pose) and `races/Human.arpg` (anchors, face controls and overlay boxes on the new bodies).
- 2026-11-12: Character material maps and body UVs. Added the texture aliases `Roughness` and `Tint`, the shader include
  `characters/includes/CharacterMaterial.glsl` and the body maps `MaleBody` and `FemaleBody` (albedo, AO, normal in
  each body's UV layout); regenerated `ubos/CharactersStandard.arpg` (every material layer), `ubos/SettingsData.arpg`
  (`u_characterDetail`), `shaders/includes/SettingsData.glsl`, `characters/includes/CharactersStandard.glsl`,
  `CharacterSurface.glsl`, `characters/standard/StandardCharacterShader.fsh`,
  `editor/characterview/CharacterViewCharacterShader.fsh` and both body meshes (unwrapped, drawn with their maps).
- 2026-11-12: Overlays as UV-space layers. Baked every box-projected overlay into each body's UV layout as the
  starting art: added `MaleBrows*`, `MaleNipples*` (with height and normal maps for relief), `MaleChestHair*`,
  `MaleStomachHair*`, `MalePubicHair*`, `MaleUnderarmHair*`, `MaleArmHair*`, `MaleLegHair*` and the same `Female*`
  sets; deleted the projected images `BodyHairLightTile`, `BodyHairTile`, `BrowOverlay`, `BrowStraightOverlay`,
  `BrowThickOverlay`, `BrowThinOverlay`, `ChestHairCenterOverlay`, `ChestHairLightOverlay`, `ChestHairOverlay`,
  `NippleLargeOverlay`, `NippleOverlay`, `NippleSmallOverlay`, `PubicHairFullOverlay`, `PubicHairOverlay`,
  `PubicHairTrimmedOverlay`, `StomachHairFullOverlay` and `StomachHairOverlay` (superseded by the baked layers);
  regenerated `races/Human.arpg` (overlay regions and styles), `schemas/Races.arpg` (`region`, style `relief`; the box
  fields dropped), `characters/includes/CharacterMaterial.glsl`, `CharacterSurface.glsl` and both character shaders.
- 2026-11-12: Teeth as images. Added the teeth variant image sets `TeethStandard`, `TeethSharp`, `TeethFangs`,
  `TeethGapped`, `TeethMissing`, `TeethGoldTooth`, `TeethSilverTooth`, `TeethGoldGrill` and `TeethBraces` (albedo
  cutout, tint mask, metallic, roughness, normal, height); regenerated `mesh/characters/humanoid/HumanoidTeethMesh.arpg`
  (a UV-mapped strip per row, the tongue kept), `features/humanoid/teeth/HumanoidTeeth.arpg` (`variants`),
  `schemas/Features.arpg`, `menus/CharacterCreator.arpg` (variant row), `CharacterAppearance.glsl`,
  `CharacterSurface.glsl` and both character shaders.
- 2026-11-12: Eyes as images with reflections. Added the eye variant image sets `EyeAnime`, `EyeRealistic`, `EyeCat`
  and `EyeRinged` (albedo, tint mask, normal) and the lighting include
  `postprocessing/lighting/includes/SkyReflection.glsl`; regenerated `features/humanoid/eyes/HumanoidEyes.arpg` (`variants`), the body normal maps `MaleBody` and
  `FemaleBody` (soft, so toon lighting shows no speckle), `CharacterSurface.glsl`, both character shaders and
  `postprocessing/lighting/LightingShader.fsh`.
- 2026-11-12: Smoother bodies, new hands and feet. Regenerated `mesh/characters/humanoid/HumanoidMaleMesh.arpg` and
  `HumanoidFemaleMesh.arpg` (two subdivision levels; generated hands with jointed fingers and thumb, and feet with heel,
  arch and toe box, every vertex mirrored; unwrapped afresh), the body maps `MaleBody` and `FemaleBody` (a far softer
  normal and albedo), every overlay layer `Male*` and `Female*` (baked into the new layouts) and `races/Human.arpg`
  (overlay regions).
- 2026-11-12: Hair collision and the paint tool. Regenerated `rigs/HumanoidRig.arpg` (five colliders, head, neck,
  both shoulders and chest, sized inside the bodies, named by all 14 hair chains with a radius each),
  `schemas/Rigs.arpg` (the `colliders` and each chain's `radius` and `colliders`) and
  `menus/editor/CharacterMeshEditor.arpg` (a Paint mode button), so hair rests on the body and maps are painted in the
  modelling tabs.
- 2026-11-13: Music pipeline, instruments. Added the schemas `NoteSets.arpg` and `Instruments.arpg`, the `instrument`
  field in `schemas/Items.arpg` and `loopStart`/`loopEnd` in `schemas/Sounds.arpg`, and the instruments
  `instruments/BaroqueSopranoRecorder.arpg` and `instruments/FolkHarp.arpg` (their `midi_program` set by hand). Their
  note sets and samples under `sounds/notes/` are converted from the owner's VCSL library and are not catalogued.
- 2026-11-13: Music pipeline, songs. Added the schema `Songs.arpg` and the test song `songs/Test/Scale.arpg` (a C major
  scale on the Folk Harp over a drum line of sound clips, at 100 then 120 beats a minute), written to prove that songs
  build, play and read back from MIDI unchanged.
- 2026-11-13: Music pipeline, nested recordings. Added `menus/editor/Timeline.arpg` (the recorder's timeline in its
  own tab, titled with what is open) and `shortcuts/Timeline.arpg` (the timeline's keys and held modifiers moved from
  the Recorder's, Nest Selection, Open Nested, Back); regenerated `menus/editor/Recorder.arpg` (the Recorder menu is
  the transport: loop, in, out, clear, what is open with Back, the clock), `menus/editor/Recordings.arpg` (rows are
  dragged onto the Timeline to nest), `menus/editor/EditorWindow.arpg` (Timeline in the Media menu) and
  `shortcuts/Recorder.arpg` (transport keys only, loop range and Back), so the timeline is a tab of its own.
- 2026-11-13: Music pipeline, music editor. Added `menus/editor/PianoRoll.arpg` (the Piano Roll's grid, keyboard,
  ruler and note templates, and the Properties row templates of the piano roll and the music rows) and
  `shortcuts/PianoRoll.arpg` (Musical Typing's note, octave and velocity keys, the Notes actions, transport, undo);
  regenerated `menus/editor/Timeline.arpg` (lane stripes and mixer strips injected, 16 lanes for a Music file),
  `menus/editor/Recorder.arpg` (tempo, meter and key line, metronome button), `menus/editor/Recordings.arpg` (song
  rows), `menus/editor/EditorWindow.arpg` (Piano Roll in the Media menu), `shortcuts/Tools.arpg` (D for Draw) and
  `schemas/Shortcuts.arpg` (`claimed`, the Draw tool and the Music and Piano Roll canvases), so songs are made in the
  editor.
- 2026-11-13: Music pipeline, music in the game. Added 38 instruments under `instruments/` (display names and
  `midi_program` set by hand, converted from the owner's VCSL and VSCO libraries, whose note sets and samples are not
  catalogued) and gave 18 of them, `BaroqueSopranoRecorder.arpg` and `FolkHarp.arpg` among them, `HumanoidRig` rig
  entries; added the 14 looping hold and play clips under `animations/humanoid/instruments/` (seven ways of holding
  an instrument: pipe, flute, harp, lute, fiddle, cradle, drum), the 18 instrument item meshes under
  `mesh/items/instruments/`, their items in `items/instruments/Instruments.arpg` and `menus/SongbookMenu.arpg` (the
  Songbook, the play mode panel and its notice); regenerated `animationtrees/humanoid/HumanoidAnimationTree.arpg` (a
  `perform` layer playing the `play` action over the arms, hands and fingers) and `schemas/AnimationTrees.arpg` (the
  `play` action), so instruments are held and played in the game.
- 2026-11-14: Layers. Added the sprite `menus/EyeIcon`, the menu `menus/editor/Layers.arpg` (the Layers tab's rows,
  fold markers and eyes) and `shortcuts/CharacterEditor.arpg` (every Character Editor layer's keys, Undo, Redo and Save
  through the File menu's action); regenerated `menus/editor/EditorWindow.arpg` (Layers in the Content menu, one
  Character Editor in the Characters menu, no Height Editor), `menus/editor/FaceEditor.arpg` (row templates only),
  `rigs/HumanoidRig.arpg` and `schemas/Rigs.arpg` (the `head` and `ears` parts); removed `menus/editor/HeightEditor.arpg`,
  `menus/editor/CharacterMeshEditor.arpg` and the shortcuts `HeightEditor`, `CharacterAppearance`, `CharacterBuild`,
  `CharacterEquipment`, `CharacterMeshEditor` and `FaceEditor`, so the World Editor and the Character Editor work as
  layers.
- 2026-11-14: Texture streaming. Added the baked texture files under `bakedtextures/` (every tile of the three packs,
  baked from `textures/`), `mesh/util/vao/SubVoxelVAO.arpg` and the shaders `includes/TileTextures.glsl`,
  `items/includes/BlockAlbedo.glsl`, `surface/includes/FaceGradient.glsl` and `trees/includes/TreeBarkShading.glsl`;
  removed `ubos/SurfaceStandard.arpg`, `ubos/ItemsStandard.arpg`, `ubos/CharactersStandard.arpg` and the shaders
  `surface/includes/Albedo.glsl`, `AO.glsl`, `Emissive.glsl`, `Height.glsl`, `Metal.glsl`, `Specular.glsl`,
  `SurfaceStandard.glsl`, `items/includes/ItemsStandard.glsl` and `characters/includes/CharactersStandard.glsl`;
  regenerated every texture alias, `schemas/TextureAliases.arpg`, `ubos/SettingsData.arpg`, the materials that named a
  texture pack, every item mesh (the sub-voxel layout) and the shaders that sampled the old atlas, so every texture
  streams from fixed block-compressed pools.
- 2026-11-15: Dialogue. Added the dictionary under `words/` (six files), `intents/Intents.arpg`,
  `replies/Replies.arpg` and `replies/Beasts.arpg`, `phrases/Phrases.arpg`, `topics/Topics.arpg`,
  `traits/Traits.arpg`, `moods/Moods.arpg`, `relations/Relations.arpg`, `verdicts/Verdicts.arpg`,
  `scenarios/Scenarios.arpg`, the empty `lessons/Lessons.arpg` the trainer writes, the menu `menus/Dialogue.arpg`
  and the ten schemas `Words`, `Intents`, `Replies`, `Phrases`, `Topics`, `Traits`, `Moods`, `Relations`, `Verdicts`
  and `Scenarios`; regenerated the four NPCs (`traits`, `trait_pool`, `trait_draws`, `bonds`) and `schemas/Npcs.arpg`
  for the generative dialogue pipeline.
- 2026-11-15: Compact mesh layout. Rewrote, with the ARPG tool's `compact` and no change to what they hold or build,
  the eight rigged meshes under `mesh/characters/humanoid/` (`HumanoidFemaleMesh`, `HumanoidMaleMesh`,
  `HumanoidEyesMesh`, `HumanoidTeethMesh` and the four `hair/` meshes) and the six static quad meshes
  `mesh/editor/CharacterViewGrid`, `CharacterViewMarker`, `EditorViewportQuad`, `ItemEditorCursor`, `ItemEditorGrid`
  and `mesh/shipwright/ShipwrightQuad`, from one object per quad to typed arrays (shared vertices, quad indices,
  stored normals), so they are smaller and load faster. Entries unchanged.
- 2026-11-15: Model Import and Export. Regenerated `menus/editor/EditorWindow.arpg` (the File menu gains Import Model
  and Export Model below Delete, its panel taller to hold them). Entry unchanged.
- 2026-11-15: Character editor fixes. Rewrote `mesh/characters/humanoid/hair/MaleShortHairMesh.arpg`,
  `MaleMediumHairMesh.arpg`, `FemaleMediumHairMesh.arpg` and `FemaleLongHairMesh.arpg` with every card's v flipped
  (the root at the strand image's top, so the owner's `Hair_A.png` stands right side up), `CharacterHair.glsl` (reads
  the strand from the root at v 1) and `CharacterSurface.glsl` (an overlay's amount is its opacity, no longer a cut of
  its alpha that hid faint body hair). Entries unchanged.
- 2026-11-15: Character editor rigging workflow. Regenerated `shortcuts/CharacterEditor.arpg` (Hide H, Hide
  Unselected Shift+H, Reveal Alt+H, Reset Pose Alt+R on the mesh and weights layers) and `shortcuts/Tools.arpg` (Pose
  tool on Y). Entries unchanged.
- 2026-11-15: Layers from rig parts. Rewrote `rigs/HumanoidRig.arpg` (its `parts` a list of named parts, the head
  showing hair, eyes and teeth and taking the face, the eyes and mouth holding the eyes and teeth) and
  `schemas/Rigs.arpg` (the parts list: name, bones, holds, shows, face). Entries unchanged.
- 2026-11-15: One Character Outliner and per-gender ranges. Regenerated `menus/editor/EditorWindow.arpg` (the Face and
  Animation Outliners leave the Characters menu, its panel shorter) and `schemas/Races.arpg` (a gender's `ranges`, a
  `min` and `max` per shape slider). Entries unchanged.
- 2026-11-15: Character look and editor tools. Added the makeup overlay sets `MaleBlush*`, `FemaleBlush*` (Apples,
  Sculpted, Sunkissed), `*Eyeshadow*` (Halo, Smoky, Soft), `*Lips*` (Defined, Full, Natural, Ombre, Thin) and
  `*Eyeliner*` (Bold, Smudged, Thin, Winged), each drawn on the face's bind-pose surface through its UV layout at up to
  512 texels; regenerated every `*Brows*` and body hair image (`*ChestHair*`, `*StomachHair*`, `*PubicHair*`,
  `*UnderarmHair*`, `*ArmHair*`, `*LegHair*`) as full-strength strands at up to 512 texels over regions cut to what
  they cover, and `Hair_A.png` (side columns faded to nothing, colour padded under transparent texels, so card edges
  no longer show); removed `EyeAnime` (A, n, tint) and its baked files (the owner wants every eye realistic);
  regenerated `races/Human.arpg` (makeup overlays and regions, eyeshadow and eyeliner colors and palettes, liner and
  eyeshadow amounts 0), `schemas/Races.arpg` (makeup overlays, colors and the eyeshadow detail, a gender's
  `feature_variants`), `schemas/Shortcuts.arpg` (the `pose`, `crease` and `relax` tools and the `character_paint`
  canvas, which flagged `shortcuts/CharacterEditor` red in the Hierarchy), `features/humanoid/eyes/HumanoidEyes.arpg`
  (Realistic the default), `menus/editor/EditorWindow.arpg` (Outliner under a Tools section, Color Wheel, a Textures
  menu, File > Generate Maps), the shaders `CharacterAppearance.glsl`, `CharacterSurface.glsl`, `SkyReflection.glsl`,
  `LightingShader.fsh` and `CharacterViewCharacterShader.fsh` (makeup overlays, the lash line as skin, a cornea
  catchlight) and the baked files of every changed image; added `menus/editor/ColorWheel.arpg` and
  `menus/editor/GenerateMapsDialog.arpg`.
- 2026-11-15: Character tool tabs. Regenerated `menus/editor/EditorWindow.arpg` (the Character Editor button replaced
  by one button per character tool tab, Appearance to Face, the Characters menu grown to hold them) and
  `shortcuts/CharacterEditor.arpg` (keys every tab built on `CharacterToolContext`).
- 2026-11-15: UV tools. Added the shaders `UVEditorBackgroundShader` and `UVEditorOverlayShader` (`.vsh`, `.fsh`,
  `.arpg`), the materials `UVEditorBackgroundMaterial.arpg` and `UVEditorOverlayMaterial.arpg` and
  `shortcuts/UVEditor.arpg` for the new UV Editor; regenerated `menus/editor/EditorWindow.arpg` (UV and UV Editor
  buttons), `shortcuts/CharacterEditor.arpg` (the UV tab's selection, Unwrap and seam keys) and `schemas/Shortcuts.arpg`
  (the `character_uv` and `uv_editor` canvases).
- 2026-11-15: Bone controls. Added `bonecontrols/HumanoidRig.arpg` (the 28 composite face and body sliders of the old
  Human race as controls over bone sliders, keys matching their old pushes) and `schemas/BoneControls.arpg`;
  regenerated `rigs/HumanoidRig.arpg` (each shaped bone's slider channels), `races/Human.arpg` (`appearance.sliders`
  in place of `shapes`: the 37 old sliders' groups, ranges and defaults kept, every bone slider hidden from the
  player), the schemas `Races.arpg` (`sliders`), `Rigs.arpg` (a bone's `sliders`) and `Shortcuts.arpg` (no
  `character_face` canvas), `menus/editor/EditorWindow.arpg` (no Build or Face button) and
  `shortcuts/CharacterEditor.arpg` (no Face canvas); deleted `menus/editor/FaceEditor.arpg` with the Face tab.
- 2026-11-16: Note Library replaces the Piano Roll. Added `menus/editor/NoteLibrary.arpg` (the instrument's notes, each
  dragged onto the Timeline as a note clip); regenerated `menus/editor/Recorder.arpg` (the transport is Record, Play,
  Pause and Stop alone; the music row templates moved in from the Piano Roll), `menus/editor/EditorWindow.arpg` (Note
  Library in place of Piano Roll), `menus/editor/Timeline.arpg` (hint), `shortcuts/Recorder.arpg` (no loop toggle,
  range hints), `shortcuts/Tools.arpg` (no Draw tool) and `schemas/Shortcuts.arpg` (no Piano Roll canvas or Draw
  tool); deleted `menus/editor/PianoRoll.arpg` and `shortcuts/PianoRoll.arpg` with the Piano Roll.
- 2026-11-16: One Media folder. Regenerated `menus/editor/Recordings.arpg` (one list of media files, no song rows),
  `menus/editor/EditorWindow.arpg` (the tab named Media) and `schemas/Shortcuts.arpg` (no Music Timeline canvas).
- 2026-11-16: Scene Assets replaces Recorder Assets. Added `menus/editor/SceneAssets.arpg` (what the Dev window
  shows, section by section); regenerated `menus/editor/Recorder.arpg` (no Assets menu or asset rows) and
  `menus/editor/EditorWindow.arpg` (Scene Assets under ARPG Viewer, no Recorder Assets).
- 2026-11-16: Creator laid out by the race. Regenerated `races/Human.arpg` (`playable`, the `player` flags and the
  `creator` layout of the Appearance, Hair and Body tabs), `schemas/Races.arpg` (`playable`, `appearance.player` and
  `appearance.creator`) and `menus/CharacterCreator.arpg` (race row).
- 2026-11-16: Topology brush. Regenerated `shortcuts/Tools.arpg` (`D` Topology, brush keys for it),
  `shortcuts/CharacterEditor.arpg` (Ctrl hinted as Fewer faces on Topology) and `schemas/Shortcuts.arpg` (the
  topology tool).
- 2026-11-16: Stamps. Added `stamps/humanoid/` (Torso, Head, Arm, Hand, Leg and Foot, cut from the male body with
  their bones, weights, morphs, UVs, layers, plug and sockets), `schemas/Stamps.arpg` and `menus/editor/Stamps.arpg`
  (the Stamps tab); regenerated `menus/editor/EditorWindow.arpg` (Stamps under Characters, Save Selection As Stamp
  under File).
- 2026-11-16: Image Editor. Added the sprites `menus/NewLayerIcon` and `menus/DeleteLayerIcon` (the Layers tab's
  New Layer and Delete Layer icons), the menus `menus/editor/ImageEditor.arpg` (the Image Editor's row templates) and
  `menus/editor/NewImageDialog.arpg` (File, New: name, size, background), the shader `editor/imageeditor/ImageEditorShader`
  (`.fsh`, `.arpg`), the material `editor/ImageEditorMaterial.arpg` and `shortcuts/ImageEditor.arpg`; regenerated
  `menus/editor/Layers.arpg` (the icon footer) and `menus/editor/EditorWindow.arpg` (Image Editor and Maps under
  Textures, no Generate Maps in the File menu); deleted `menus/editor/GenerateMapsDialog.arpg` (Generate moved to the
  Maps tab).
- 2026-11-16: Stamp placement. Regenerated `menus/editor/EditorWindow.arpg` (the Character Stamp tab under
  Characters), `shortcuts/Tools.arpg` (`[` and `]` size the brush or scale the part), `shortcuts/CharacterEditor.arpg`
  (`,` and `.` twist the part) and `schemas/Shortcuts.arpg` (the character stamp canvas and the stamp tool).
- 2026-11-16: Fur stamps. Added `stamps/fur/` (Short Fur and Long Fur, a strand card each with its fur patch) for
  laying fur; regenerated `schemas/Stamps.arpg` (`fur`) and `shortcuts/CharacterEditor.arpg` (`/` flips the comb).
- 2026-11-16: Expressions as clips. Added `animations/humanoid/expressions/HumanoidBlink.arpg` (the blink as morph
  curves); regenerated `races/Human.arpg` (`expressions` names the blink clip), `schemas/Races.arpg` (`expressions` a
  map of clips) and `schemas/Animations.arpg` (`morphs`).
- 2026-11-17: Media tools. Regenerated `menus/editor/Recorder.arpg` (the transport's clock and status line, so a
  refused Record or Play says why), `menus/editor/Timeline.arpg` (lane strips show only their number and name, ...
  renames; mute, solo, volume and pan left to the Properties tab) and `menus/editor/EditorWindow.arpg` (Note Library
  under Library in the Media menu).
- 2026-11-17: Topology on the Mesh tab. Regenerated `shortcuts/CharacterEditor.arpg` (the Fewer faces hint shown on
  the Mesh canvas, where the Topology tool now lives).
- 2026-11-17: Tool option controls. Regenerated `menus/editor/Tools.arpg` (a switch row for on and off options, a
  drop-down row and its choice rows for named options), so only numbers have sliders.
- 2026-11-17: Wrapping tab strips. Regenerated `menus/editor/TabFrame.arpg` (the strip stacks rows of entries, a
  `tab_strip_row` template), so tabs shrink and then wrap instead of hiding.
- 2026-11-17: Hair with weight. Regenerated `rigs/HumanoidRig.arpg` (every hair chain near critically damped:
  stiffness 120, damping 20, drag 3), so hair settles after a move.
- 2026-11-17: Editor menu sections. Regenerated `menus/editor/EditorWindow.arpg` (Tools sections at the foot of the
  Content, Characters, Textures and Media menus; Maps, Stamps and the Color Wheel under Textures; the Recorder under
  Media's Tools; Dev Mode renamed Preview and the old Preview entry removed); removed the Texture Viewer's
  `menus/editor/TextureViewer.arpg`, `materials/editor/TextureViewerAtlasMaterial.arpg` and
  `shaders/editor/textureviewer/` (`TextureViewerAtlasShader.arpg`, `.fsh`, `.vsh`) with the tool.
- 2026-11-17: Stamps on the Sculpt Brush. Regenerated `menus/editor/EditorWindow.arpg` (no Stamp tab, no Save
  Selection As Stamp), `shortcuts/CharacterEditor.arpg` (`,` `.` turn and `/` comb on the Sculpt Brush),
  `schemas/Shortcuts.arpg` (no Stamp canvas or tool) and `schemas/Stamps.arpg` (`fixed_entries`).
- 2026-11-17: Stamp animations. Regenerated every `stamps/humanoid/` stamp (`animations` taken from the Humanoid clips
  that key their bones, `left` and `right` from the `_l` and `_r` tracks), `schemas/Stamps.arpg` (`animations`) and
  `schemas/Animations.arpg` (`parts`, each joined part's tracks kept apart in the clip).
- 2026-11-17: Workspace. Regenerated `menus/editor/EditorWindow.arpg` (File's New File replaced by Open; Import Model
  and Export Model named Import and Export).
- 2026-11-17: Boot fix. Regenerated `shortcuts/Tools.arpg` (Smaller and Larger no longer name the removed Stamp tool,
  which stopped the editor at startup).

---
- 2026-11-17: Added `commands/Character.arpg`, the command console's Character group (Mirror Body and Mirror
  Hair, each way), run in the character tabs.
- 2026-11-17: Regenerated `menus/editor/EditorWindow.arpg` (Character Commands under the Characters menu's Tools).
- 2026-11-18: Restored `menus/editor/EditorWindow.arpg` to its form before Character Commands: the Command Console's
  view now follows the window worked in, so the separate tab is gone.
- 2026-11-19: Recorder workflow. Regenerated `menus/editor/Recorder.arpg` (Loop button on the transport, the Keys menu
  left to the layer's rows, the new Keys Graph menu, the Bin and Settings menus and their row templates removed),
  `menus/editor/Layers.arpg` (view buttons at the foot), `menus/editor/EditorWindow.arpg` (Keys and Keys Graph in the
  Media menu, Recorder Bin and Recorder Settings gone) and `shortcuts/Recorder.arpg` (L toggles Loop, Clear Range
  gone); added `shortcuts/RecorderKeyGraph.arpg`; removed `shortcuts/RecorderBin.arpg` with its tab.
- 2026-11-19: Takes dragged onto the Timeline. Regenerated `menus/editor/Layers.arpg` (row templates a layer is
  dragged out of the tab by).
- 2026-11-19: Entity, Mesh, Topology and Hair tabs. Regenerated `menus/editor/EditorWindow.arpg` (the Characters menu
  renamed Entities with Hair and Hair Materials, a new Mesh menu holding the modelling tabs and Topology) and
  `shortcuts/CharacterEditor.arpg` (Make Face and Merge on the Topology canvas, selection keys and hints there and on
  Hair); renamed `commands/Character.arpg` to `commands/Entity.arpg`, the console's Entity group.
- 2026-11-19: Item Editor workflow and the Materials tab. Added `menus/editor/Materials.arpg`, the shader
  `editor/itemeditor/ItemEditorStampShader` (`.arpg`, `.vsh`, `.fsh`) and the materials
  `ItemEditorStampBuildMaterial.arpg` and `ItemEditorStampDigMaterial.arpg` (the brush's sub-voxel stamp); regenerated
  `menus/editor/ItemEditor.arpg` (status bar only, its parts now the Layers tab's), `menus/editor/EditorWindow.arpg`
  (a Materials menu holding the Materials tab, Hair Materials gone from Entities) and `shortcuts/ItemEditor.arpg`
  (F2 renames a part, the texture keys gone).
- 2026-11-19: Items in the mesh tools. Added `rigs/ItemRig.arpg` (the one-bone rig every baked item is skinned to),
  `animations/item/ItemIdle.arpg` and `animationtrees/item/ItemAnimationTree.arpg` (its rest pose, so a baked item
  previews without a race). The maps Export bakes under `textures/items/baked/` are made on the owner's machine from
  the materials they choose and are not catalogued.
- 2026-11-19: Painted items in the game. Added `mesh/util/vao/PaintedItemVAO.arpg`, the include
  `shaders/items/includes/PaintedAlbedo.glsl`, the shaders `items/painted/StandardPaintedItemShader`,
  `EquipmentPaintedItemShader`, `InventoryPaintedItemShader` and `VehiclePaintedItemShader` (`.arpg`, `.vsh`, `.fsh`)
  and `editor/shipviewer/ShipViewerPaintedShader` (`.arpg`, `.fsh`), and their materials
  `materials/items/StandardPaintedItemMaterial.arpg`, `EquipmentPaintedItemMaterial.arpg`,
  `InventoryPaintedItemMaterial.arpg`, `VehiclePaintedItemMaterial.arpg` and
  `materials/editor/ShipViewerPaintedMaterial.arpg`; regenerated `schemas/Items.arpg` (the `painted` field). The
  rigs, clips and trees New Rig For The Model writes are made on the owner's machine and are not catalogued.
- 2026-11-19: Worn gear. Regenerated `schemas/Items.arpg` (the `worn` list: `mesh`, `gender`, `material`, `hides`).
  The worn meshes Import writes under `mesh/worn/` are the owner's models and are not catalogued.
- 2026-11-19: Editor crash fix. Regenerated `animationtrees/item/ItemAnimationTree.arpg`: its base layer now plays
  its idle node as the `default` for every state, since a base layer naming a node for idle alone is refused at load.
- 2026-11-20: File menu crash fix. Regenerated `menus/editor/EditorWindow.arpg`: Import and Export run the `import`
  and `export` actions, as `FileMenuAction` names them, instead of the retired `import_model` and `export_model`.
- 2026-11-20: Recorder undo. Regenerated `shortcuts/Recorder.arpg`, `shortcuts/Timeline.arpg`,
  `shortcuts/RecorderKeys.arpg` and `shortcuts/RecorderKeyGraph.arpg`: Ctrl+Z undoes, Ctrl+Y and Ctrl+Shift+Z redo, through
  the Edit menu's `undo` and `redo`.
- 2026-11-20: Worn gear models. Added 32 worn meshes under `mesh/worn/armor/` and `mesh/worn/clothing/` (each armor
  and clothing item fitted to the male and female bodies, paired pieces left and right; shells offset from the body
  they fit, the cloak a sheet on the cape chains) and the include `shaders/characters/includes/CharacterCloth.glsl`;
  regenerated `rigs/HumanoidRig.arpg` (cape chains `cape_l`, `cape_c` and `cape_r`, colliders `back`, `hips`,
  `thigh_l`, `thigh_r`, `shin_l` and `shin_r`), `items/armor/Armor.arpg` and `items/clothing/Clothing.arpg` (their
  `worn` lists), `schemas/Items.arpg` (`side`, `hides_features`), and `CharacterAppearance.glsl`,
  `CharacterSurface.glsl`, `CharacterZone.glsl` and `StandardCharacterShader.vsh` (the gear zone and cloth flutter).
- 2026-11-20: Material painting and the Material Viewer. Added the shader `editor/materialviewer/MaterialViewerShader`
  (`.arpg`, `.vsh`, `.fsh`), `materials/editor/MaterialViewerMaterial.arpg` and `menus/editor/MaterialViewer.arpg`;
  regenerated `menus/editor/EditorWindow.arpg` (the Outliner under Content's Tools, the Material Viewer under
  Materials), `menus/editor/Materials.arpg` (the workspace material's rows and the Outliner's material rows),
  `shortcuts/Tools.arpg` (`M` Material, `G` Light) and `shaders/editor/treeviewer/TreeViewerLight.glsl` (the light's
  view direction shared). Materials made, exported and imported in the workspace are the owner's and are not
  catalogued.
- 2026-11-20: Material images and history. Added `shortcuts/Materials.arpg` and `shortcuts/MaterialViewer.arpg` (Save,
  Undo, Redo); regenerated `menus/editor/Materials.arpg` (the Outliner's action row, a map's Choose Image) and
  `shaders/editor/materialviewer/MaterialViewerShader.fsh` (each map read from the material's own image).
- 2026-11-20: Animation on the media timeline. Rewrote every clip under `animations/` and the six stamps under
  `stamps/humanoid/` that carry motion into per-channel curves (each axis of each channel its own keys, auto handles)
  and regenerated `schemas/Animations.arpg` and `schemas/Stamps.arpg` for them; regenerated
  `menus/editor/EditorWindow.arpg` (Animation Timeline removed, Media tab named Tracks) and
  `menus/editor/Recordings.arpg` (animation rows); deleted `menus/editor/AnimationTimeline.arpg` and
  `shortcuts/AnimationTimeline.arpg` with the tab.
- 2026-11-20: Animation layers and morph curves. Rewrote `animations/humanoid/expressions/HumanoidBlink.arpg` (its
  morph keys made `linear` curve keys) and regenerated `schemas/Animations.arpg` (`morphs` as curves) and
  `menus/editor/Recordings.arpg` (the Media / Animations switch).
- 2026-11-20: Editor re-organization. Added `sprites/menus/FileIcon.png` (floppy disk) and `sprites/menus/EditIcon.png`
  (pencil), the File and Edit icon buttons; regenerated `sprites/menus/Sword.png` at 64 texels in colour as every
  editor window's taskbar icon; regenerated `menus/editor/EditorWindow.arpg` (icon buttons, the divider, Content
  renamed Tools and holding every shared tab), `menus/editor/Properties.arpg` (the biome palette rows) and
  `menus/editor/ColorWheel.arpg` (its sliders moved to the Properties tab); removed `menus/editor/BiomeOutliner.arpg`
  (the Biome Outliner merged into the Properties tab).
- 2026-11-20: Editor clarity. Added `layouts/Animate.arpg`, `layouts/Paint.arpg`, `layouts/Sculpt.arpg` and
  `layouts/World.arpg` (the task layouts the editor ships); regenerated `menus/editor/EditorWindow.arpg` (dropdowns
  fit their rows, wider File and Edit), `menus/editor/Properties.arpg` (the biome palette as a swatch grid),
  `menus/editor/CharacterEditor.arpg`, `ImageEditor.arpg`, `AnimationEditor.arpg`, `Materials.arpg` and `Recorder.arpg`
  (header rows fold) and `shortcuts/Properties.arpg` (its keys run the File menu's items).
- 2026-11-20: General editor fixes. Removed `layouts/Animate.arpg`, `layouts/Paint.arpg`, `layouts/Sculpt.arpg` and
  `layouts/World.arpg` (layouts are the user's own only); regenerated `menus/editor/EditorWindow.arpg` (ARPG Viewer
  moved to the Debug menu), `schemas/Shortcuts.arpg` (`repeat`, current canvas and tool names) and
  `shortcuts/Tools.arpg` (`[` and `]` repeat while held).
- 2026-11-20: Editor workflow fixes. Regenerated `shortcuts/Tools.arpg` (Material tool key removed),
  `schemas/Shortcuts.arpg` (tool names), `shortcuts/WorldEditor.arpg` (Ctrl lowers with Raise), `schemas/Worlds.arpg`
  (`biomes`) and `worlds/TerraArcana.arpg` (its biome list); rewrote `shaders/characters/includes/CharacterSurface.glsl`,
  `shaders/characters/standard/StandardCharacterShader.fsh` and
  `shaders/editor/characterview/CharacterViewCharacterShader.fsh` (hair cards read clamped to their edges).
- 2026-11-20: Bone display. Added `mesh/editor/CharacterViewBoneOctahedral.arpg` and
  `mesh/editor/CharacterViewBoneSphere.arpg`, the octahedral bone and joint sphere markers.
- 2026-11-20: Viewport gizmos. Added `menus/editor/ViewGizmo.arpg` (the axis gizmo every 3D viewport shows);
  regenerated `menus/editor/ShipViewer.arpg` (its own gizmo removed).
- 2026-11-21: Triangles. Regenerated `shortcuts/CharacterEditor.arpg` (Triangulate Faces, Ctrl+T; Triangles to Quads,
  Alt+J).
- 2026-11-21: Precipitation pictures. Added `sprites/weather/Snowflake.png` and `sprites/weather/Raindrop.png`;
  rewrote `shaders/weather/precipitation/PrecipitationShader.fsh` to draw near flakes and drops from them.
- 2026-11-21: Hazards. Rewrote `shaders/vitality/VitalityShader.fsh` (bloodshot veins as a forking, kinked web).
- 2026-11-21: Macro crinkle. Added `shaders/surface/includes/MacroCrinkle.glsl`; regenerated
  `shaders/surface/macro/MacroTerrainShader.vsh`, `shaders/includes/SettingsData.glsl` and `ubos/SettingsData.arpg`
  (the crinkle's two settings).
- 2026-11-21: Tree hand-over. Regenerated `shaders/trees/includes/TreeFade.glsl`, `TreeLeafSprig.glsl`,
  `shaders/trees/bark/TreeBarkShader.fsh`, `shaders/trees/leaf/TreeLeafShader.fsh`,
  `shaders/surface/macro/MacroTerrainShader.fsh`, `shaders/includes/SettingsData.glsl` and `ubos/SettingsData.arpg`
  (grid trees hand over to macro stand-ins by distance; leaves hold their shape on a fallback texture); more limbs
  on `trees/conifer/CoastRedwood.arpg` and `trees/fey/ElvenheartOak.arpg`.
- 2026-11-21: Animation recording. Regenerated `menus/editor/Recorder.arpg` (the record icon an entry point, lit while
  recording).
- 2026-11-21: Blender selection. Regenerated `shortcuts/CharacterEditor.arpg` (Select All, Deselect All, Invert, Select
  More and Less, Alt for loops); added `shortcuts/Layers.arpg` (Up and Down pick the next layer).
- 2026-11-21: Tools menu context. Regenerated `menus/editor/EditorWindow.arpg` (the Tools menu names the window each
  shared tab serves as it opens).
- 2026-11-21: Photo mode. Added `photofilters/PhotoFilters.arpg` (the eight standard filters), `schemas/PhotoFilters.arpg`
  and `menus/PhotoMode.arpg`; regenerated `menus/PauseMenu.arpg` (Photo Mode under Continue) and
  `shaders/postprocessing/effects/PostCompositeShader.fsh` (photo mode's look).
- 2026-11-21: Photo mode fixes. Regenerated `menus/PhotoMode.arpg` (buttons stacked, Fly Camera, the flying hint).
- 2026-11-21: Macro tree models. Added `shaders/surface/includes/MacroGround.glsl` (macro ground sunk beneath the
  grid's rim, closing the pale seam) and `shaders/trees/includes/TreeFar.glsl` (a macro tile's tree models stand on
  that ground); regenerated `MacroTerrainShader.vsh`, `TreeFade.glsl`, `TreeBarkShader.vsh` and `TreeLeafShader.vsh`.
- 2026-11-21: Stamp lanes. Regenerated `schemas/Rigs.arpg` (the `stamps` records of the bones each joined part brought).
- 2026-11-21: Macro tree fades. Regenerated `shaders/surface/macro/MacroTerrainShader.fsh` (a tile's canopy and
  stand-ins fade through the tree dither when it is built again).
- 2026-11-21: Tree hand-over by chunk. Regenerated `shaders/trees/includes/TreeFade.glsl`, `TreeFar.glsl`,
  `shaders/trees/bark/TreeBarkShader.vsh`, `TreeBarkShader.fsh`, `shaders/trees/leaf/TreeLeafShader.vsh`,
  `TreeLeafShader.fsh`, `shaders/surface/macro/MacroTerrainShader.fsh`, `shaders/surface/includes/MacroGround.glsl`,
  `shaders/includes/SettingsData.glsl` and `ubos/SettingsData.arpg` (distant trees yield whole by chunk instead of
  dissolving by distance; the rim sink stays at the rim).
- 2026-11-21: Leaf coverage. Regenerated `shaders/trees/includes/TreeLeafSprig.glsl` (leaf alpha raised by mip level
  before the gap test, so leaves keep their fill across mips, tiers and looks).
- 2026-11-21: Tree fade order. Regenerated `shaders/trees/includes/TreeFade.glsl` (the new look rises whole before
  the old falls away, so crowns never thin mid-fade).
- 2026-11-21: Content amounts. Added a growth map (`_g`) to all 134 content overlays under
  `textures/surface/standard/` and their bakes (each nugget its own threshold, so a block shows as much ore as it
  holds); regenerated every content file under `contents/` (`yield` became `max_amount`), `schemas/Contents.arpg`,
  `ubos/ContentData.arpg`, `shaders/includes/ContentData.glsl`, `shaders/surface/includes/Content.glsl`,
  `Coverage.glsl` and `shaders/surface/standard/StandardSurfaceShader.vsh`.
- 2026-11-21: Ledge climbing. Added `animations/humanoid/HumanoidClamber.arpg` and `HumanoidMantle.arpg`;
  regenerated every stamp under `stamps/humanoid/` (each carries its tracks of both clips),
  `animationtrees/humanoid/HumanoidAnimationTree.arpg` (clamber and mantle nodes) and `schemas/AnimationTrees.arpg`.
- 2026-11-21: Item Editor tools. Regenerated `shortcuts/ItemEditor.arpg` (Ctrl held inverts the Brush to erase).
- 2026-11-21: Bone eyes. Regenerated `menus/editor/CharacterEditor.arpg` (eye row templates for the bones the
  Properties tab lists).
- 2026-11-21: Collider tool. Regenerated `shortcuts/CharacterEditor.arpg` (Ctrl held removes a collider).
- 2026-11-21: Material thumbnails. Regenerated `menus/editor/Materials.arpg` (each material row carries a thumbnail).
- 2026-11-26: Water effects. Regenerated `shaders/liquid/WaterShader.vsh`, `WaterShader.tcs`, `WaterShader.tes`,
  `WaterShader.fsh`, `MacroWaterShader.fsh`, `UnderwaterShader.fsh` and `shaders/liquid/includes/WaterShading.glsl`
  (river rifts along each column's flow, churn at a fall's foot, streaks down falling faces, rising bubbles).
- 2026-11-26: Wind. Added `shaders/weather/includes/WindStreaks.glsl`; regenerated
  `shaders/weather/precipitation/PrecipitationShader.fsh`, `shaders/includes/WindData.glsl` and `ubos/WindData.arpg`
  (cartoon wind lines and swirls on gusts, leaves blown and falling where trees stand near).
- 2026-11-26: Editor cleanup. Added `sprites/menus/GearIcon.png` (Settings beside File and Edit) and
  `sprites/menus/SearchIcon.png` (the toolbar's and Settings dialog's search boxes); regenerated
  `menus/editor/EditorWindow.arpg` (Settings as a gear icon, dividers closing the menus and before Layouts, the search
  box between them with its results panel, the Settings dialog's search box) and `schemas/Shortcuts.arpg` (the
  `collider` tool, which `shortcuts/CharacterEditor.arpg` names).
- 2026-11-26: Palette tab. Added `menus/editor/Palette.arpg` (the Palette tab: the colour wheel's area over the rows,
  the wheel and the biome grid templates); regenerated `menus/editor/Properties.arpg` (biome templates moved to the
  Palette) and `menus/editor/EditorWindow.arpg` (Palette in the Tools menu in place of Maps and Color Wheel); deleted
  `menus/editor/ColorWheel.arpg` (the wheel lives in the Palette).
- 2026-11-26: Palette standard. Regenerated `menus/editor/AnimationTreeEditor.arpg` (no list or properties panel of its
  own: the tree's layers and nodes are picked in the Palette tab and set in the Properties tab).
- 2026-11-26: Tool icons and Materials grid. Added the 31 tool emblems under `sprites/menus/tools/` (one per editor
  tool, shown beside its name in the Tools tab); regenerated `menus/editor/Tools.arpg` (the tool rows' emblem) and
  `menus/editor/Materials.arpg` (the material rows replaced by a grid row and its tiles).
- 2026-11-26: Tree Viewer layers. Regenerated `menus/editor/TreeViewer.arpg` (no toolbar of frame buttons: the details
  are layers in the Layers tab).
- 2026-11-26: Tree LOD ladder. Deleted `menus/editor/TreePlanner.arpg` (the Tree Planner's jobs moved to the
  Hierarchy, Properties, Layers and Tools tabs and the Tree Viewer); regenerated `menus/editor/EditorWindow.arpg` (no
  Tree Planner in the World menu) and `schemas/Trees.arpg` (`lod_seed`, the seed each species' shared far model grows
  from).
- 2026-11-26: Teeth and Pose tab. Regenerated `mesh/characters/humanoid/HumanoidTeethMesh.arpg` (each row of teeth
  single-sided: the second surface behind it showed through the gaps as a doubled row; the flat disc tongue replaced
  by one lofted inside the lower arch), `menus/editor/EditorWindow.arpg` (Pose under Rigging in the Mesh menu),
  `schemas/Shortcuts.arpg` (the `character_pose` canvas) and `shortcuts/CharacterEditor.arpg` (Reset Pose on it).
- 2026-11-26: Tree Planner restored. Added `menus/editor/TreePlanner.arpg` again (its generator graph and status line
  only, with the row templates the Palette tab lists trees with and the Properties tab a node's fields with);
  regenerated `menus/editor/EditorWindow.arpg` (the Tree Planner back in the World menu).
- 2026-11-26: Hand tool. Added `sprites/menus/tools/Hand.png` (the Hand's emblem); regenerated
  `shortcuts/Tools.arpg` (`H` chooses the Hand) and `schemas/Shortcuts.arpg` (the `hand` tool).
- 2026-11-26: Tree impostors. Added the octahedral impostor shaders `shaders/trees/impostor/TreeImpostorShader`
  (`.vsh`, `.fsh`, `.arpg`) with `shaders/trees/includes/TreeImpostor.glsl`, the editor bake shaders
  `shaders/editor/treeimpostor/TreeImpostorBakeBarkShader` and `TreeImpostorBakeLeafShader` (`.vsh`, `.fsh`, `.arpg`)
  with `TreeImpostorBake.glsl`, the viewer shader `shaders/editor/treeviewer/TreeViewerImpostorShader` (`.vsh`,
  `.fsh`, `.arpg`) and the materials `materials/trees/TreeImpostorMaterial.arpg`,
  `materials/editor/TreeImpostorBakeBarkMaterial.arpg`, `TreeImpostorBakeLeafMaterial.arpg` and
  `TreeViewerImpostorMaterial.arpg`; regenerated `application/fbos/FBOs.arpg` (the `TreeImpostorBake` target).
- 2026-11-26: One impostor stage, blended and faded. Added `shaders/trees/includes/TreeDither.glsl` (the trees'
  dither pattern, out of `TreeFade.glsl`) and `TreeImpostorFade.glsl`; regenerated
  `shaders/trees/includes/TreeImpostor.glsl`, `shaders/trees/impostor/TreeImpostorShader.vsh` and `.fsh` and
  `shaders/editor/treeviewer/TreeViewerImpostorShader.vsh` and `.fsh` (the three nearest frames blended, each instance
  rising in and falling away through the dither), `TreeFade.glsl`, `TreeFar.glsl`,
  `shaders/includes/MacroCoverageData.glsl`, `MacroCoverageUtility.glsl`, `ubos/MacroCoverageData.arpg` and
  `shaders/surface/macro/MacroTerrainShader.fsh` (a second coverage mask, so a macro tile's trees yield only once the
  grid has that chunk's trees on the GPU).
- 2026-11-26: Macro tiles swap whole. Regenerated `shaders/surface/macro/MacroTerrainShader.fsh` (its notes: a tile's
  land, canopy and stand-ins are never dithered, since interleaved surfaces are inked as edges by the lighting pass).
- 2026-11-26: Layouts dropdown. Regenerated `menus/editor/EditorWindow.arpg` (the Layouts dropdown panel an entry
  point, so it is sized to the layouts it lists).
- 2026-11-21: Height midlevel. Regenerated `shaders/surface/includes/HeightDisplacement.glsl` (relief measured from
  the tile's own mean height, so tiles with no height map stop sinking every block 0.06 of a block).
- 2026-11-26: World-space wind, leaves, bubbles and rapids. Added `sprites/weather/Leaf.png`, `sprites/water/Bubble.png`,
  `shaders/particles/includes/ParticleScene.glsl`, `shaders/particles/windline/WindLineShader` (`.vsh`, `.fsh`,
  `.arpg`), `shaders/particles/leaf/LeafShader` (`.vsh`, `.fsh`, `.arpg`), `shaders/particles/bubble/BubbleShader`
  (`.vsh`, `.fsh`, `.arpg`), `materials/particles/WindLineMaterial.arpg`, `LeafMaterial.arpg`, `BubbleMaterial.arpg`
  and `mesh/util/vao/ParticleVAO.arpg` (wind lines, falling leaves and breath bubbles as particles in the world);
  removed `shaders/weather/includes/WindStreaks.glsl` (replaced by the particles); regenerated
  `shaders/weather/precipitation/PrecipitationShader.fsh` (wind taken out), `shaders/liquid/UnderwaterShader.fsh`
  (bubbles taken out), `shaders/liquid/includes/WaterShading.glsl` (cartoon rapids on running water),
  `shaders/includes/WindData.glsl` and `ubos/WindData.arpg` (`u_windFoliage` dropped).
- 2026-11-27: Item materials. Added `shaders/includes/GBufferSurface.glsl` (the world target's metalness and emissive
  layer), `shaders/includes/MaterialSpecular.glsl` (the one roughness and metalness highlight rule) and
  `shaders/items/includes/ItemSurface.glsl`; regenerated `application/fbos/FBOs.arpg` (`MainScene`'s `surface` target),
  `shaders/includes/GBufferData.glsl`, `shaders/items/includes/BlockAlbedo.glsl`, every item shader under
  `shaders/items/standard/`, `equipment/`, `vehicle/` and `painted/` (`Standard`, `Equipment`, `Vehicle`), the
  character shader and `shaders/characters/includes/CharacterMaterial.glsl`, the tree, terrain and impostor world
  shaders (`surface/standard/`, `surface/macro/`, `trees/bark/`, `trees/leaf/`, `trees/impostor/`) and
  `shaders/postprocessing/lighting/LightingShader.fsh` with `includes/SkyReflection.glsl` (metals reflect in their own
  colour and mirror the sky, emissive texels glow).
- 2026-11-27: Media workflow. Added `menus/editor/Filters.arpg` (the Filters tab, beside Transitions); regenerated
  `menus/editor/Recorder.arpg` (the Palette tab's take rows), `menus/editor/EditorWindow.arpg` (Tracks named
  Recordings, Filters under Transitions), `shortcuts/RecorderKeys.arpg` and `shortcuts/RecorderKeyGraph.arpg`
  (Ctrl+C and Ctrl+V copy and paste keys).
- 2026-11-27: Worn pieces carry their own skeletons. Added `rigs/hair/FemaleLongHairRig.arpg`,
  `rigs/hair/FemaleMediumHairRig.arpg` and `rigs/clothing/CrimsonCloakRig.arpg` (each following `HumanoidRig` with the
  hair or cape chains and colliders of its own); regenerated `rigs/HumanoidRig.arpg` (the body alone, its hair and cape
  bones, chains and colliders moved onto those rigs), `schemas/Rigs.arpg` (`follows`), and the meshes
  `mesh/characters/humanoid/hair/FemaleLongHairMesh.arpg`, `FemaleMediumHairMesh.arpg` and
  `mesh/worn/clothing/CrimsonCloakFemale.arpg`, `CrimsonCloakMale.arpg` (each naming its own rig).
- 2026-11-27: Blender-style vertex selection. Regenerated `shortcuts/CharacterEditor.arpg` (O turns proportional
  editing on and off in the Mesh tab).
- 2026-11-27: Architecture slots and the Architecture Builder. Added `menus/editor/ArchitectureBuilder.arpg` and the
  bed tables `furnishings/beds/Large.arpg`, `Small.arpg`, `Parents.arpg` and `KidsBunk.arpg`; regenerated
  `architectures/Tudor.arpg` and `Fachwerk.arpg` (`blocks` slots), every structure under `structures/tudor/`,
  `structures/fachwerk/` and `structures/shared/` (palette `slot`s, beds from the new tables),
  `schemas/Architectures.arpg` (`blocks`, `furniture`), `schemas/Structures.arpg` (`slot`) and
  `menus/editor/EditorWindow.arpg` (Architecture Builder under Planners in the World menu); removed
  `furnishings/house/Bed.arpg`, `furnishings/keep/Bed.arpg` and `furnishings/tavern/Bed.arpg`, replaced by the bed
  tables.
- 2026-11-27: Structure Editor. Added `menus/editor/StructureEditor.arpg` (status line and Palette row templates);
  regenerated `menus/editor/EditorWindow.arpg` (Structure Editor under Planners in the World menu).
- 2026-11-27: Structure layers. Regenerated `schemas/Structures.arpg` (`parts`, each with its own name, layers,
  blocks, furnishings and spawns) for the Structure Editor's stack of layers.
- 2026-11-27: Layout Planner. Added `menus/editor/LayoutPlanner.arpg` (status line, Palette and Properties row
  templates); regenerated `menus/editor/EditorWindow.arpg` (Layout Planner under Planners in the World menu).
- 2026-11-27: Road Planner. Added `menus/editor/RoadPlanner.arpg` (the Biome Planner's grid with road actions and
  Palette row templates); regenerated `menus/editor/EditorWindow.arpg` (Road Planner under Planners in the World menu).
- 2026-11-27: River water and waterfalls. Regenerated `shaders/liquid/WaterShader.vsh`, `WaterShader.tcs`,
  `WaterShader.tes`, `WaterShader.fsh`, `MacroWaterShader.fsh`, `shaders/liquid/includes/WaterShading.glsl` and
  `WaterLight.glsl` (rivers in a cartoon azure palette with pale flow streaks, falls poured as sheets from a
  glassy lip, accelerating down their face, whiter with the drop); added
  `shaders/particles/waterfallspray/WaterfallSprayShader` (`.vsh`, `.fsh`, `.arpg`) and
  `materials/particles/WaterfallSprayMaterial.arpg` (splashes, foam and mist at the foot of every fall, sized by
  its drop).
- 2026-11-27: Painted macro terrain. Removed `shaders/surface/includes/MacroCrinkle.glsl` (the vertex crinkle,
  replaced); added `shaders/surface/includes/MacroPaint.glsl` (distant ground painted in flat steps, brush patches,
  cliff strata and a faint block pattern near the rim); regenerated `shaders/surface/includes/MacroGround.glsl`,
  `shaders/surface/macro/MacroTerrainShader.vsh`, `MacroTerrainShader.fsh`, `shaders/trees/includes/TreeFar.glsl`,
  `shaders/includes/SettingsData.glsl` and `ubos/SettingsData.arpg` (`u_macroPaint`, `u_macroBlocks`).
- 2026-11-27: River water fixes. Regenerated `shaders/liquid/WaterShader.tcs` (near water tessellated a vertex
  per block so merged faces stop cracking) and `shaders/liquid/includes/WaterShading.glsl` (thin bank foam on rivers,
  sparse short ripple dashes in place of the hatching, no white crests, falls mostly azure, only pouring faces shaded
  as falls); regenerated `shaders/particles/waterfallspray/WaterfallSprayShader.fsh` (rounded foam, not stars).
- 2026-11-27: Painted macro lighting. Added `shaders/postprocessing/lighting/includes/PaintedLighting.glsl`
  (distant terrain lit in three flat tones with cool blue shade, hazing into the horizon); rewrote
  `shaders/surface/includes/MacroPaint.glsl` (steepness blend along a blobby edge, meadow patches, cool rock, pale
  peaks; the block pattern, strata and flat steps removed); regenerated `MacroTerrainShader.fsh`,
  `shaders/postprocessing/lighting/LightingShader.fsh`, `shaders/includes/GBufferSurface.glsl`,
  `shaders/includes/SettingsData.glsl` and `ubos/SettingsData.arpg` (the Distant Paint and Distant Blocks settings
  removed).
- 2026-11-27: Globe worlds, stage 1. Rewrote `schemas/Worlds.arpg` with the `shape` enum (torus or globe, default
  torus) and `cube_rotation` (degrees about X, Y and Z turning a globe's block grid cube inside its globe).
- 2026-11-27: Globe worlds, horizon. Added `ubos/WorldShapeData.arpg`, `shaders/includes/WorldShapeData.glsl` and
  `shaders/includes/WorldCurvature.glsl` (a globe's ground falls away from the camera to a true horizon); regenerated
  `surface/standard/StandardSurfaceShader.tes`, `surface/macro/MacroTerrainShader.vsh`, `liquid/WaterShader.tes`,
  `liquid/MacroWaterShader.vsh`, every tree vertex shader, `characters/standard/StandardCharacterShader.vsh` and every
  item vertex shader to draw through it.
- 2026-11-28: Globe worlds, World Editor. Added `shaders/editor/worldeditor/WorldEditorGlobeShader.fsh` and `.arpg` and
  `materials/editor/WorldEditorGlobeMaterial.arpg` (a globe world's image shown and painted on its globe, with the
  block grid's cube inside it).
- 2026-11-28: Globe worlds, TerraArcana. Rewrote `worlds/TerraArcana.arpg` as a globe (`shape: globe`,
  `cube_rotation` [5, 30, -45], every cube corner in open sea) and regenerated `materials/editor/WorldEditorGlobeMaterial.arpg`
  (the inner cube fades as the camera nears the ground). `TerraArcana.png` and `TerraArcana_Height.png` were converted
  from the owner's map to cube faces and stay the owner's, uncatalogued.
- 2026-11-28: Globe worlds, World Map. Added `shaders/editor/worldmap/WorldMapGlobeTileShader.fsh` and `.arpg` and
  `materials/editor/WorldMapGlobeTileMaterial.arpg` (a globe world's map tiles drawn on its globe).
- 2026-11-28: World Map layers. Rewrote `shaders/editor/worldmap/WorldMapGlobeTileShader.fsh` and
  `materials/editor/WorldMapGlobeTileMaterial.arpg` (day and night and weather on the globe) and `menus/editor/WorldMap.arpg`
  (its Day/Night and Weather buttons removed: they are Layers tab eyes now).
- 2026-12-03: Editor menus. Regenerated `menus/editor/EditorWindow.arpg`: the Recorder moved to the Media menu, the
  Entities section to the Assets menu, a new Animations menu (Pose Editor, Blend Tree), the Textures menu folded into
  Materials and the Road Planner under Planners.
- 2026-12-03: World Editor Players layer. Regenerated `menus/editor/WorldEditor.arpg`: its Players button removed (the
  markers are the Layers tab's Players layer now).
- 2026-12-03: Recordings in the Palette. Deleted `menus/editor/Recordings.arpg` (the Recordings tab is gone: media
  files and animations are listed in the Palette tab); regenerated `menus/editor/EditorWindow.arpg` (no Recordings
  item), `menus/editor/Recorder.arpg` (palette rows drag through `dragPaletteRow`) and
  `menus/editor/AnimationEditor.arpg` (a read-only text row for the clip's rig and length).
- 2026-12-03: Info dialog and biome palettes. Added `menus/editor/InfoDialog.arpg` (New, Duplicate and Delete of a
  content entry: the name and fields drafted until they check out, or every use of what is deleted removed or
  replaced); regenerated `menus/editor/Palette.arpg` (a biome swatch chooses through `BiomePaletteBranch`, so the
  Biome Planner and Biome Viewer palettes work like the World Editor's).
- 2026-12-03: Every tool keyed. Regenerated `shortcuts/Tools.arpg` (Shift+E Flip Edge, Shift+R Loop Cut, Shift+L
  Dissolve Loop, Shift+B Draw, Shift+I IK, Shift+P Collider), so every tool has a rebindable key.
- 2026-12-03: Pose tab merged into the Pose Editor. Regenerated `menus/editor/EditorWindow.arpg` (Pose gone from
  the Mesh menu's Rigging section).
- 2026-12-03: Node graphs. Added `menus/editor/NodeGraph.arpg` (the shared node graph: cards, lines, links and
  arrowheads over a ground that slides); regenerated `menus/editor/TreePlanner.arpg` (its fixed Planner menu gone,
  the planner drawn in the node graph).
- 2026-12-03: Pose canvas references removed. Regenerated `shortcuts/CharacterEditor.arpg` (Reset Pose on the Mesh
  and Weights canvases only) and `schemas/Shortcuts.arpg` (no `character_pose` canvas), which the Pose tab's removal
  left naming a canvas that no longer exists.
- 2026-12-03: Blend Tree graph. Regenerated `menus/editor/EditorWindow.arpg` (Blend Tree and Blend Preview under
  Animations) and `menus/editor/AnimationTreeEditor.arpg` (the preview's view buttons gone; the views open from the
  Blend Tree's node graph).
- 2026-12-03: Ship drives, styles and rigging. Added the `TabStyles` sprite with its companion (a copy of the other tab
  sprites, for the Styles tab), the `ShipStyles.arpg` schema and the default ship styles `Merchantman.arpg`,
  `ManOfWar.arpg` and `Corsair.arpg` under `assets/shipstyles/`; regenerated `menus/Shipwright.arpg` (the Styles tab
  between Fittings and Masts) and `schemas/Vehicles.arpg` (`style`, `console`, and the `inboard_motors`,
  `outboard_motors`, `fans` and `envelopes` lists in the deck default).
- 2026-12-04: Crafting framework. Added the `Recipes.arpg` schema and the example recipes `Motors.arpg` and
  `AirShips.arpg` under `assets/recipes/shipwright/` (drafting table options unlocked by Seafaring).
- 2026-12-04: Ship designs. Added the default designs `Chevron`, `NordicCross`, `Quartered`, `Saltire`, `Stripes` and
  `Sunburst` under `assets/textures/designs/` (128-pixel flags in the fixed design palette) and their baked files;
  regenerated `menus/Shipwright.arpg` (the Design dialog asking Sails or Flag) and `schemas/Vehicles.arpg`
  (`sail_design`, `flag_design`).
- 2026-12-04: Painter's easel. Added the menu `menus/Easel.arpg` (the easel, built from the drafting table's sprites,
  and its open, unsaved-changes and notice dialogs) and the mesh `mesh/items/furniture/Easel.arpg`; regenerated
  `items/furniture/Furniture.arpg` (the `easel` item, station `painter`), `schemas/Items.arpg` (the `painter`
  station) and `shipwright/ShipwrightPaperShader.fsh` (mode 3, the easel's canvas).
- 2026-12-04: Designs tab. Regenerated `menus/editor/EditorWindow.arpg` (Designs under Vehicles in the Assets menu).
- 2026-12-04: Style Builder and the Shipwright in the shared tabs. Added the menus `menus/editor/StyleBuilder.arpg` (its
  status line and Palette row templates) and `menus/editor/ShipwrightPalette.arpg` (the Shipwright's Palette row
  templates); regenerated `menus/editor/EditorWindow.arpg` (Style Builder under Vehicles in the Assets menu).
- 2026-12-04: Layer edits and the Structure Editor's brush. Added the sprites `menus/MoveLayerUpIcon`,
  `menus/MoveLayerDownIcon` and `menus/RenameLayerIcon` (the Layers tab's new footer icons) and
  `shortcuts/StructureEditor.arpg` (layer keys, Ctrl erases); regenerated `menus/editor/Layers.arpg` (five footer
  icons), `shortcuts/Layers.arpg` (new, delete, move and rename layer keys) and `shortcuts/ImageEditor.arpg` (New
  Layer through the Layers tab).
- 2026-12-04: Constructs. Moved every structure under `structures/` to `constructs/` (same paths), each regenerated
  with its `type`, `tags` (the roles it was listed for) and `weight` (its weight in those lists); replaced the road
  types `roads/CobbleStreet`, `FlagstoneStreet`, `CobbleRoad` and `DirtPath` with the road constructs
  `constructs/roads/Street`, `Road` and `Path` (surface, bridge and tunnel in block slots); removed every construct
  list under `structurelists/`; regenerated `architectures/Tudor.arpg` and `Fachwerk.arpg` (no roads or roles,
  Fachwerk's `street` slots), `schemas/Architectures.arpg` and `schemas/Worlds.arpg` (construct placements); replaced
  `schemas/Structures.arpg` with `schemas/Constructs.arpg` (`type`, `tags`, `weight`, `road`) and removed
  `schemas/StructureLists.arpg` and `schemas/Roads.arpg`; moved `menus/editor/StructureEditor.arpg` and
  `shortcuts/StructureEditor.arpg` to `ConstructEditor.arpg`; regenerated `menus/editor/EditorWindow.arpg` (Construct
  Editor in the World menu). Structures and road types became constructs, every one buildable in every architecture.
- 2026-12-04: Layouts. Moved `settlements/Hamlet.arpg`, `Town.arpg` and `Village.arpg` to `layouts/` (same names),
  each regenerated with `kind: village`; replaced `schemas/Settlements.arpg` with `schemas/Layouts.arpg` (`kind`);
  regenerated `schemas/Architectures.arpg` and `architectures/Tudor.arpg` and `Fachwerk.arpg` (`settlements` renamed
  `layouts`) and `schemas/Worlds.arpg` (settlement placements name layouts); removed `menus/editor/RoadPlanner.arpg`
  and regenerated `menus/editor/EditorWindow.arpg` (no Road Planner). Settlement types became layouts, and the Road
  Planner folded into the Layout Planner's Roads layer.
- 2026-12-04: Dungeons. Added the partial constructs `constructs/dungeons/Entrance`, `Corridor`, `Corner`, `Junction`,
  `Hall`, `Stairs`, `Vault` and `Cap` (joined by `corridor` connectors), the layout `layouts/Crypt.arpg` (kind
  `dungeon`) and the overlay materials `materials/editor/VoxelPreviewHighlightMaterial.arpg`,
  `VoxelPreviewEntranceMaterial.arpg` and `VoxelPreviewExitMaterial.arpg`; regenerated `schemas/Constructs.arpg`
  (`connectors`), `schemas/Layouts.arpg` (the `dungeon` kind and object), `architectures/Tudor.arpg` and
  `Fachwerk.arpg` (Crypt among their layouts), `menus/editor/ConstructEditor.arpg` (the Connections tab's rows and
  status line) and `menus/editor/EditorWindow.arpg` (Connections under Planners). Dungeons snap pieces together by
  their connectors, and the Connections tab joins them by hand.
- 2026-12-05: Placement. Added the shader `shaders/placement/PlacementShader` (`.vsh`, `.fsh`, `.arpg`) and the
  materials `materials/placement/PlacementValidMaterial.arpg`, `PlacementRefusedMaterial.arpg`,
  `PlacementBreakMaterial.arpg`, `PlacementGhostValidMaterial.arpg` and `PlacementGhostRefusedMaterial.arpg`;
  regenerated `shortcuts/ConstructEditor.arpg` (the Ctrl hint covers Place). The game and the Construct Editor's Place
  tool frame what a click would build or break, and ghost furniture, green, red or black.
- 2026-12-05: Discovery. Regenerated the schemas `schemas/Recipes.arpg` and `schemas/Professions.arpg` (the
  `discovered` requirement kind, and `name` required for the kinds that read one). Requirements can ask for what a
  being has discovered, and walking into a construct discovers it.
- 2026-12-05: Construct drawings. Regenerated the schema `schemas/Constructs.arpg` (the `drawing` a construct drawn
  at the land drafting table keeps: materials by role and storeys of floors, walls, windows, doorways, stairs, roofs,
  wear and furniture). A drawn construct is built into blocks as it loads.
- 2026-12-05: Structure drafting table. Regenerated the schema `schemas/Constructs.arpg` (`display_name` in a
  construct's `drawing`, the name the table shows).
- 2026-12-05: Structure table screen. Added the menu `menus/StructureTable.arpg` (the structure drafting table's
  sheet, tools, storeys and dialogs, on the Shipwright's buttons); regenerated `items/furniture/Furniture.arpg` (the
  Architect's Table, station `architect`), `schemas/Items.arpg` (the `architect` station) and
  `menus/editor/EditorWindow.arpg` (Structure Table under Planners).
- 2026-12-05: Builder's bench. Added the menu `menus/StructureBench.arpg` (the map, the structures offered and the
  Place, Turn and Close buttons, on the Shipwright's buttons); regenerated `items/furniture/Furniture.arpg` (the
  Builder's Bench, station `builder`) and `schemas/Items.arpg` (the `builder` station).
- 2026-12-05: Placed structures. Regenerated the menu `menus/StructureBench.arpg` (Pick Up and Take Down).
- 2026-12-05: Structures inside structures. Regenerated the menu `menus/StructureBench.arpg` (Storey buttons).
- 2026-12-05: Designs tab. Regenerated the menu `menus/Easel.arpg` (the layer row's Eye and layer buttons written
  out in full, so the easel finds them and the tab opens) and `menus/editor/EditorWindow.arpg` (Designs in its own
  section of the Assets menu).
- 2026-12-05: Shortcut canvases. Regenerated `schemas/Shortcuts.arpg` (the `cube`, `tree`, `construct`, `layout`
  and `connections` canvases), so the Hierarchy no longer flags `shortcuts/ConstructEditor.arpg` as an error.
- 2026-12-05: World Editor globe fixes. Rewrote `shaders/editor/worldmap/WorldMapGlobeTileShader.fsh` (day and night
  read with each face's outer texels on its edges, so the night side crosses every seam unbroken) and regenerated
  `shortcuts/WorldEditor.arpg` (Ctrl lowers with the Heights layer's Brush, which replaces Raise there).
- 2026-12-05: Scale-model sky and Preview read-out. Added the menu `menus/editor/DevInfo.arpg` (the Preview's
  read-out rows in the Properties tab); regenerated `schemas/Calendars.arpg` (the star's `eccentricity`, `perihelion`
  and `equinox`) and `calendars/TerraArcanaCalendar.arpg` (an Earth-like orbit, closest in early winter).
- 2026-12-10: Globe seen from space. Added the shader `shaders/editor/globespace/GlobeSpaceShader` (`.fsh` and `.arpg`),
  the material `materials/editor/GlobeSpaceMaterial.arpg` and `shaders/sky/util/StarField.glsl` (the star catalogue,
  moved out of `SkyStars.glsl`, which was rewritten to include it); regenerated `schemas/Calendars.arpg` and
  `calendars/TerraArcanaCalendar.arpg` (the moon's `distance` and `radius` in the world's radii).
- 2026-12-10: Refraction, haze and the sky from height. Regenerated `ubos/CelestialData.arpg` (`u_sunSquash`,
  `u_moonSquash`), `ubos/SkyColorData.arpg` (`u_skyAtmosphere`), `schemas/Worlds.arpg` (`atmosphere_scale_height`)
  and `materials/editor/GlobeSpaceMaterial.arpg` (the air's optical depths); rewrote
  `shaders/includes/CelestialData.glsl`, `shaders/includes/SkyColorData.glsl`, `shaders/sky/util/SkyColor.glsl`,
  `SkyBodies.glsl`, `SkySun.glsl`, `SkyMoon.glsl`, `SkyStars.glsl` and `shaders/editor/globespace/GlobeSpaceShader.fsh`.
- 2026-12-10: Talk board and speech bubbles. Added the placeholder sprites `sprites/menus/dialogue/Board`
  (`.png` and `.arpg`), `Paper` (`.png` and `.arpg`) and `Bubble` (`.png`) for the talk menu's wooden board, its two
  papers and the comic bubbles over speakers' heads; rewrote `menus/Dialogue.arpg` (the board and its papers, the
  bubble menu), added the event intents and their replies to `intents/Intents.arpg` and `replies/Replies.arpg`, marked
  `smuggling` private and added the private `romance` topic in `topics/Topics.arpg`, and added the `event` and
  `private` fields to `schemas/Intents.arpg` and `schemas/Topics.arpg`.
- 2026-12-10: Quick replies and the talk board in the game's art. Added `quickreplies/QuickReplies.arpg` (235 lines
  the talk board offers in place of typing) and `schemas/QuickReplies.arpg`; regenerated
  `sprites/menus/dialogue/Board.png` (the inventory board's planks restacked to the talk board's shape) and
  `sprites/menus/dialogue/Bubble.png` (redrawn in the notes' paper and ink); deleted `sprites/menus/dialogue/Paper`
  (`.png` and `.arpg`), the papers now being the settings menu's own note; rewrote `menus/Dialogue.arpg` (the lower
  paper's quick reply columns and flip tab) and `menus/Settings.arpg` (the Talk tab's rows), and reworded the
  `confused` intent's description in `intents/Intents.arpg`.
- 2026-12-10: Dialogue Trainer. Added the 16-pixel trainer icons under `sprites/menus/dialoguetrainer/` (one per
  verdict, `Verdict` for a verdict naming none, and `DetectTags`) and `menus/editor/DialogueTrainer.arpg` (the tab and
  its rows); added the `icon` and `rejects` fields to `schemas/Verdicts.arpg` and set them on every verdict in
  `verdicts/Verdicts.arpg`; regenerated `menus/editor/EditorWindow.arpg` (the Dialogue menu).
- 2026-12-10: NPC lifetimes and nicknames. Added the `life` object to `schemas/Races.arpg` and `races/Human.arpg`
  (lifespan 70, spread 10, adult 16), `naming` to `schemas/Intents.arpg` and the `rename_me` intent to
  `intents/Intents.arpg`, the `rename` action to `schemas/Replies.arpg` and the `rename_accept` and `rename_refuse`
  replies to `replies/Replies.arpg`, the `nickname` phrase to `phrases/Phrases.arpg`, the word `honey` to
  `words/Nouns.arpg` and a bond's `chance` to `schemas/Npcs.arpg`.
- 2026-12-10: Households. Added `household` to `schemas/Constructs.arpg`, `child_scale` and `age_shape` to a race's
  `life` in `schemas/Races.arpg` and the required `mate`, `parent` and `sibling` to `schemas/Relations.arpg`;
  regenerated the homes `constructs/StoneCottage.arpg`, `fachwerk/Buergerhaus.arpg`, `fachwerk/Haus.arpg`,
  `tudor/Cottage.arpg`, `tudor/Longhouse.arpg`, `tudor/Townhouse.arpg` and `tudor/Farm.arpg` (each a home of a Villager
  household, their Villager spots removed), so homes hold families traced by seed and time.
- 2026-12-11: Time away. Added the away lives `awaylives/Temperate.arpg`, `Arid.arpg`, `Frozen.arpg`, `Volcanic.arpg`
  and `OpenWater.arpg` with their schema `schemas/AwayLives.arpg`, the away constructs `constructs/away/Camp.arpg`,
  `LeanTo.arpg`, `SnowShelter.arpg`, `Cabin.arpg`, `Woodshed.arpg` and `GardenPlot.arpg`, and the furnishing tables
  `furnishings/away/Fire.arpg` and `Pack.arpg`; added `away_life` to `schemas/Biomes.arpg` and `schemas/Worlds.arpg`
  and to 210 volcanic, frozen, arid and open-sea biomes under `biomes/`; regenerated `menus/PauseMenu.arpg` (the quit
  warning), so a character away from the game makes a life where it stood, or may not live through it.
- 2026-12-11: Places and backstories. Added the livings `livings/Lodger.arpg`, `InnGuest.arpg`, `Drifter.arpg`,
  `RoughSleeper.arpg`, `Squatter.arpg`, `Wanderer.arpg` and `Adventurer.arpg` with their schema
  `schemas/Livings.arpg`; added `lodging` and `commons` to `schemas/Constructs.arpg`; regenerated
  `constructs/tudor/Tavern.arpg` and `fachwerk/Gasthaus.arpg` (rooms to let) and `tudor/Well.arpg` (a commons), so
  those who leave home live somewhere derived by seed and time.
- 2026-12-11: Days. Added the clips `animations/humanoid/activities/HumanoidSweep.arpg`, `HumanoidSleep.arpg` and
  `HumanoidDeathbed.arpg` (placeholders for the owner to replace), the activities `activities/Deathbed.arpg`,
  `Drink.arpg`, `Gather.arpg`, `Linger.arpg`, `Play.arpg`, `Potter.arpg`, `SitAtHome.arpg`, `Sleep.arpg`,
  `SleepWithParents.arpg`, `Sweep.arpg`, `Toil.arpg` and `Work.arpg`, the schedule `schedules/Villager.arpg` and the
  schemas `schemas/Activities.arpg` and `schemas/Schedules.arpg`; regenerated `animationtrees/humanoid/
  HumanoidAnimationTree.arpg` (the activity layer), `npcs/Villager.arpg` (schedule, workplaces), `traits/Traits.arpg`
  (sociability) and the schemas `AnimationTrees.arpg`, `Npcs.arpg` and `Traits.arpg`, so residents keep days derived
  by seed and time.
- 2026-12-11: Possessions. Added the schema `schemas/Possessions.arpg` and 26 possessions under `possessions/`
  (beds of every kind, a cradle, chests, chairs, benches, tables, lights, rugs, bookshelves, books, desks, sideboards,
  a broom, a bucket, a cooking pot, an axe, a shovel, a pickaxe, an instrument, toys, arms and a purse); the household
  items `items/household/Household.arpg` (broom, bucket, cooking pot, cradle, wooden horse, book) with their meshes
  under `mesh/items/household/`; the furnishing tables `furnishings/house/Arms.arpg`, `Book.arpg`, `Bookshelf.arpg`,
  `Broom.arpg`, `Bucket.arpg`, `Cradle.arpg`, `Desk.arpg`, `Digging.arpg`, `Instrument.arpg`, `Mining.arpg`, `Pot.arpg`,
  `Purse.arpg`, `Sideboard.arpg`, `Toy.arpg` and `Woodcutting.arpg`; the activities `activities/ChopWood.arpg`,
  `Cook.arpg`, `Dig.arpg`, `FetchWater.arpg`, `PlayMusic.arpg`, `PlayWithToy.arpg`, `Read.arpg`, `Tidy.arpg` and
  `Write.arpg`; regenerated `activities/Sleep.arpg`, `Deathbed.arpg`, `SleepWithParents.arpg`, `Sweep.arpg` and
  `SitAtHome.arpg` (the things they use), `npcs/Villager.arpg` (its households' possessions), `schedules/Villager.arpg`
  (the new activities) and the schemas `Activities.arpg` and `Npcs.arpg`, so every household keeps things derived by
  seed and time.
- 2026-12-11: World items kept. Regenerated the away lives `awaylives/Temperate.arpg`, `Arid.arpg`, `Frozen.arpg` and
  `Volcanic.arpg` (what a character away sets down, and after how many days) and their schema
  `schemas/AwayLives.arpg`, so a character away sets its pack and what it holds in hand down at its camp or home.
- 2026-12-11: Settling and storms. Regenerated the weathers `weathers/standard/StormyWeather.arpg`,
  `BlizzardWeather.arpg`, `WindyWeather.arpg` and `DownpourWeather.arpg` (gust momentum), the tool types
  `tools/Standard.arpg` (where each tool's blocks are gathered) and the schemas `schemas/Weathers.arpg` and
  `schemas/Tools.arpg`, so storms break buildings by block durability and settlements dig and fell for their mending.
- 2026-12-11: Closed-form lives. Regenerated the livings `livings/Adventurer.arpg`, `Drifter.arpg`, `InnGuest.arpg`,
  `Lodger.arpg`, `RoughSleeper.arpg`, `Squatter.arpg`, `Wanderer.arpg` and the schema `schemas/Livings.arpg` without
  `stay_years`, as every stay now lasts a fixed span worked out from the day alone.
- 2026-12-11: Roaming lives. Added the livings `livings/Outlaw.arpg` and `Peddler.arpg` and the NPCs
  `npcs/Adventurer.arpg`, `Bandit.arpg` and `Peddler.arpg`; regenerated `livings/Wanderer.arpg` and `Adventurer.arpg`
  (each now roams the world), the schemas `schemas/Livings.arpg` (`roam`) and `schemas/Biomes.arpg` (`habitability`),
  and 347 land biomes under `biomes/` with a `habitability` (harsh lands, heights and marshes lower), so beings who roam
  are found wherever the land suits them.
- 2026-12-17: Shader cleanup (delivery 219). Rewrote every shader under `shaders/` (one paragraph at the top, no other
  comments, every value from one source) and re-sealed 18 shader descriptors and the 11 blocks under `ubos/`. Added the
  shared includes `includes/Angles.glsl`, `FaceDirection.glsl`, `Luma.glsl`, `OrderedDither.glsl`, `PackedColor.glsl`,
  `RotatedGrid.glsl` and `ScreenPass.glsl`, the editor includes `editor/includes/BrushTip.glsl`, `CanvasBackdrop.glsl`,
  `GlobeFace.glsl`, `GlobeView.glsl`, `MarkerShape.glsl`, `OverlayLine.glsl`, `ViewerLight.glsl` and
  `WorldMapOverlay.glsl`, and the shared stages `util/ScreenPassShader.vsh`, `ViewRectShader.vsh`,
  `VertexColorShader.fsh` and `UniformColorShader.fsh`. Removed the duplicates they replace:
  `editor/charactereditor/CharacterMeshOverlayShader.fsh`, `editor/characterview/CharacterViewMarkerShader.fsh`,
  `editor/itemeditor/ItemEditorCursorShader.fsh` and `ItemEditorStampShader.fsh`,
  `editor/treeviewer/TreeViewerLight.glsl`, `editor/uveditor/UVEditorOverlayShader.fsh`,
  `editor/worldmap/WorldMapTileShader.vsh`, `items/inventory/InventoryVehicleShader.fsh` and `.vsh`,
  `postprocessing/effects/PostEffectShader.vsh`, `postprocessing/lighting/LightingShader.vsh`,
  `postprocessing/ssao/SSAOShader.vsh`, `shipwright/ShipwrightPaperShader.vsh` and `trees/includes/TreeDither.glsl`.
- 2026-12-19: World cleanup (delivery 223). Rewrote `shaders/surface/includes/TiledSampling.glsl` to read the block face
  axis modes as `ENGINE_` tokens from the world settings instead of its own numbers.
- 2026-12-19: Render follow-ups (delivery 224). Rewrote `shaders/liquid/includes/OceanSurface.glsl` (reads the baked
  sea noise map), `shaders/includes/OceanData.glsl` and `ubos/OceanData.arpg` (`u_oceanNoiseShape` became the two-value
  `u_oceanNoiseRange`).
- 2026-12-20: Performance pass (delivery 225). Rewrote `schemas/Shortcuts.arpg` without the `claimed` field, as the
  shortcut claim feature it set was removed.
- 2026-12-21: Character editor cleanup (delivery 226). Rewrote the shaders `CharacterAppearance.glsl`,
  `CharacterHidden.glsl`, `CharacterSurface.glsl` and `StandardCharacterShader.vsh` to read the color, detail, mask mode
  and overlay numbering as `ENGINE_SKINNED_` tokens instead of their own copies. Resaved the 32 worn meshes under
  `mesh/worn/armor/` and `mesh/worn/clothing/` with their normals baked in, so they no longer compute them at load.
- 2026-12-21: Game runtime cleanup (delivery 226). Removed the debug shaders `DebugSurfaceShader` and
  `DebugSurfaceUVShader` (their `.arpg`, `.vsh` and `.fsh`) and their materials `DebugSurfaceMaterial.arpg` and
  `DebugSurfaceUVMaterial.arpg`: nothing loads them. Rewrote the game menus `MainMenu`, `PauseMenu`, `PhotoMode`,
  `Settings`, `CharacterCreator`, `Character`, `Inventory`, `Dialogue`, `SongbookMenu`, `Easel`, `Shipwright`,
  `StructureTable`, `StructureBench` and `util/GenericButtons` with their button handlers under the menu pipeline's
  new `menueventsmanager` package; nothing else in them changed.
- 2026-12-21: Editor runtime cleanup (delivery 227). Rewrote the 41 editor menus under `menus/editor/` and the 20
  shortcut files under `shortcuts/` with their handlers and tools under the editor pipelines' new packages; nothing
  else in them changed. Removed `menus/editor/CharacterDock.arpg`: nothing opens it.
- 2026-12-21: Engine-wide sweep (delivery 228). Renamed `StandardcharacterShader` (`.arpg`, `.vsh`, `.fsh`) to
  `StandardCharacterShader` and rewrote the four files naming it (`StandardCharacterMaterial.arpg`,
  `CharacterEyeMaterial.arpg`, `CharacterTeethMaterial.arpg`, `CharacterViewCharacterShader.arpg`); rewrapped one line
  of `BubbleShader.vsh`. Removed what nothing reads: the textures `OakLogNorth` and `ShipGrating` with their baked
  tiles, the sprites `EditorTab`, `SkipEndIcon` and `WoodSlat`, the meshes `LensPass` and `DockChromeQuad`, the VAOs
  `DockChromeVAO` and `LabelVAO`, and `SphericalPassShader.vsh`. Rewrote `worlds/TerraArcana.arpg` without
  `days_per_day`, which nothing reads (the calendar holds the day length).
- 2026-12-24: Shader bake pass (delivery 228). Rewrote the shaders `OceanSurface.glsl`, `WaterShading.glsl` and
  `WaterLight.glsl` (ripples, foam, running water and caustics read baked maps), `SkyNoise.glsl` (reads the baked sky
  noise), `NoiseUtility.glsl` (the gradient, PCG and fractal noise removed with their last readers) and
  `OceanData.glsl`; re-encoded `ubos/OceanData.arpg` without `u_oceanNoisePeriod`, which nothing read.
- 2026-12-24: Item kinds as data (delivery 229). Added `itemcategories/ItemCategories.arpg` (the ten headings
  `ItemCategory` held), `bodyslots/BodySlots.arpg` (29 numbered slots), `fits/Fits.arpg` (17 fits: one for every old
  equip type, `two_hands` and `carried`) and the schemas `ItemCategories.arpg`, `BodySlots.arpg` and `Fits.arpg`.
  Rewrote `races/Human.arpg` (its anchors regrouped into 29 equipment boxes), the item files under `items/` that named
  `equip` or `two_handed` (`Armor`, `Clothing`, `Containers`, `Furniture`, `Household`, `Instruments`, `Jewelry`,
  `Logs`, `Tools`, `Cannons`, `Weapons`: each now names a `fit`) and the schemas `Items.arpg` and `Races.arpg`.
- 2026-12-24: Appearance as data (delivery 230). Split `CharacterSurface.glsl` into one include per shading model
  under `shaders/characters/shading/` (`SkinShading`, `LayerShading`, `EyeShading`, `HairShading`, `TintShading`,
  `FlatShading`, `MouthShading`) plus the shared `CharacterShading.glsl`, and rewrote `CharacterAppearance.glsl`
  (shading inputs and up to 32 painted layers in the palette row). Rewrote `races/Human.arpg` (colors and amounts
  with defaults, ranges and labels, a `blemishes` tint color, fourteen `layers` with freckles and blemishes as spots
  layers, and `shading` bindings) and `schemas/Races.arpg` (colors, palettes, amounts, player flags and gender
  overlays as open maps; layers and shading).
- 2026-12-24: Building kit, layouts and paths (delivery 231). Added two-sided Roof, Wall and Floor kinds to
  `blocks/TerraArcanaBlocks.arpg` (25 pairings of existing finishes) and `faces`, `outside`, `inside` to
  `schemas/Blocks.arpg`; a `shell` group to `architectures/Fachwerk.arpg` and `Tudor.arpg` and all seven layouts to
  their lists; rewrote the layouts `Hamlet`, `Village`, `Town`, `Crypt` as steps and added `Roadside`, `Ringed` and
  `Waterside`, with `schemas/Layouts.arpg` rewritten for steps; widened the doorway in the plans of the thirteen
  buildings with doors (`away/Cabin`, `fachwerk/Buergerhaus`, `Gasthaus`, `Haus`, `shared/Castle`, `Keep`,
  `tudor/Cottage`, `Farm`, `Longhouse`, `Tavern`, `Townhouse`, `Watchtower`, `Windmill`); arched cobblestone
  bridges and a shallower tunnel for `constructs/roads/Road.arpg` and `Street.arpg`, `arch` in
  `schemas/Constructs.arpg`; regenerated the meshes `OakDoor`, `OakDoorOpen` (1.5 by 2.5 blocks), `WritingDesk` and
  `Sideboard` (plain tops) and added `CabinDoor`, `CabinDoorOpen` (the old door, for ships), `Armchair`, `Chest`,
  `CoatRack`, `Counter`, `Cradle`, `Cupboard`, `DiningTable`, `DoubleBed`, `Dresser`, `Footstool`, `Nightstand`,
  `Pew`, `RoundTable`, `SideTable`, `SingleBed` and `Wardrobe` under `mesh/items/furniture/`, with their items in
  `items/furniture/Furniture.arpg`; `furnishings/ship/Door.arpg` now names the cabin door; `entities/HumanoidEntity.arpg`
  sized 9/16 by 5/16.
- 2026-12-24: Building content (delivery 232). Redrew as drawings the constructs `tudor/Cottage`, `Longhouse`,
  `Townhouse`, `Tavern`, `Watchtower`, `Farm`, `fachwerk/Haus`, `Buergerhaus`, `Gasthaus` and `away/Cabin`, and added
  `tudor/Smithy`, `tudor/Chapel`, `desert/House`, `desert/CourtyardHouse`, `desert/Tavern` and the ten canyon pieces
  under `constructs/canyon/`; added the architectures `Desert` and `Highland`, the layout `CanyonTrial`, and the
  furnishing tables `house/KitchenTable`, `house/Wardrobe`, `house/Dresser`, `house/Nightstand`, `shop/Counter` and
  `chapel/Pew`; regenerated `beds/Parents`, `beds/Small`, `house/Chair`, `blocks/TerraArcanaBlocks.arpg` (sandstone
  finishes), `architectures/Tudor` and `Fachwerk`, the layouts `Village`, `Ringed` and `Town` (smithy and chapel),
  27 biome files (their architectures), `items/furniture/Furniture.arpg` and the schemas `Architectures` (`roles`)
  and `Constructs` (`open_to_sky`); removed the meshes `Chest` and `Cradle` (duplicates of existing pieces).
- 2026-12-25: The universe (delivery 233). `assets/worlds/` became `assets/planets/`: added the definitions, maps,
  heights and overviews of `Mercury`, `Venus`, `Mars`, `Jupiter`, `Saturn`, `Uranus`, `Neptune` and `Pluto`, and cut
  `TerraArcana`'s map and heights into six faces with an overview. Added `universes/`, `atoms/`, `particles/`,
  `species/`, the biomes of the eight planets, their seasons and weathers, the blocks Metallic Hydrogen and Superionic
  Ice with their textures and baked files, `commands/Species.arpg`, `vehicles/Starships/StarSkiff.arpg` (made from the
  owner's `Airships/AirshipBase`), `recipes/shipwright/StarShips.arpg`, the UBO `SpaceData`, the shaders `SpaceData`,
  `SpaceFade`, `PlanetRing`, `SkyComets`, `SkyGas`, `SkyPlanets` and `SkyRing`, and the schemas `Atoms`, `Particles`,
  `Planets` (was `Worlds`), `Species` and `Universes`; moved `GlobeFace.glsl` to `shaders/includes/`; rewrote the sky,
  cloud, water, fog, lighting and editor globe shaders, the UBOs `CelestialData` and `SkyColorData`,
  `blocks/TerraArcanaBlocks.arpg`, `calendars/`, `damagetypes/`, `races/Human.arpg`, `commands/Teleport.arpg`,
  `materials/editor/GlobeSpaceMaterial.arpg` and the schemas `Calendars`, `Races`, `Vehicles` and `Weathers`. The
  owner's `AirshipBase`, `GalleonBase` and `RaftBase` only gained an empty `star_drives` list to a deck and stay the
  owner's.
- 2026-12-25: Snow and temperature. Added `snows/` (WaterSnow, DryIceSnow, NitrogenSnow), the blocks Snow, Dry Ice Snow
  and Nitrogen Snow with their block and item textures and baked files, the meshes `SnowShovel`, `Snowball`,
  `DryIceSnowball` and `NitrogenSnowball` and their items, the sounds and cues under `snow/`, the sprites under
  `sprites/thermal/` (frost, snowflake, sweat drop, flame noise), the snow, snow puff and thermal shaders with their
  materials and pass, the UBO `SnowData`, the weathers `CarbonSnowfallWeather` and `NitrogenSnowfallWeather` and the
  schema `Snows`; rewrote the standard surface, macro terrain, tree and deferred lighting shaders, `FBOs.arpg`, 71
  biomes (their own temperatures), the seasons and definitions of Mars and Pluto, `TerraArcana.arpg`,
  `TerraArcanaBlocks.arpg`, `species/`, `stats/`, `items/clothing/`, `items/armor/` (warmth), `items/misc/`,
  `items/tools/`, `tools/Standard.arpg`, `furnishings/house/Digging.arpg` and the schemas `Biomes`, `Blocks`, `Items`,
  `Planets`, `Species`, `Sprites` and `Stats`.
- 2026-12-25: Editor tools. Added the tool icons `Clay`, `Grab` and `Mask` in `sprites/menus/tools/`, drawn in the
  set's own flat white style; rewrote `shortcuts/CharacterEditor.arpg`, `shortcuts/Tools.arpg`,
  `CharacterMeshOverlayShader.vsh`, `CharacterViewGridMaterial.arpg` and `ItemEditorGridMaterial.arpg`.
- 2026-12-25: Real models for tools and weapons. Added the item patterns `Sword`, `Dagger`, `Hatchet`, `BattleAxe`,
  `Pickaxe`, `Shovel`, `Staff` and `Shield` in `itempatterns/`, the 84 part meshes under `mesh/items/parts/`, the 27
  textures under `textures/items/parts/` with their baked files, the includes `PaintedNormal.glsl` and
  `PaintedFacing.glsl` and the schema `ItemPatterns`; laid the shapes `Axe`, `Pickaxe`, `Shovel`, `BattleAxe`,
  `OakShield` and `OakStaff` out again to fit their models; rewrote `items/weapons/Weapons.arpg`,
  `items/tools/Tools.arpg`, the painted item shaders, `ShipViewerPaintedShader.fsh` and the schema `Items`.
- 2026-12-25: Editor tools, second half. Added the twelve `stamps/humanoid/` stamps cut from the new male and female
  bodies, in place of the six old ones (deleted), `menus/editor/PropertyRows.arpg` and `shortcuts/CameraPlanner.arpg`;
  rewrote 18 menus under `menus/editor/`, `menus/util/Hierarchy.arpg`, six files under `shortcuts/`, the schemas
  `Stamps` and `Shortcuts` and `WorldEditorGlobeShader.fsh`.
- 2026-12-25: Building styles and canyons. Regenerated every construct under `constructs/` but the dungeons (the
  `architectures` each occurs in, a block slot on every plain block, the `foundation_slot`) and the four
  `architectures/` (no `roles`, every slot filled), so buildings stand only in their own biomes' styles. Added the
  desert `Chapel`, `Farm`, `Overpass`, `Smithy`, `Watchtower`, `Well` and `Windmill`. Redrew every piece in
  `constructs/canyon/` with parts laid by chance and added `Arch`, `Climb`, `Crossing`, `Falls`, `ForkWest`, `Narrows`,
  `Oasis`, `Steps` and `Winding`; regenerated `layouts/CanyonTrial.arpg` (longer, more forks) and the schemas
  `Constructs` (`architectures`, `foundation_slot`, a part's `chance`) and `Architectures` (no `roles`). Rewrote
  `TiledSampling.glsl`, `FaceGradient.glsl` and the standard surface shader's two later stages so a turned block's
  texture lies flat on its face, and removed `BlockOrientationMapData.glsl` and `.arpg`, which nothing reads now.
- 2026-12-25: Characters remade. New man and woman (`HumanoidMaleMesh`, `HumanoidFemaleMesh`, `HumanoidEyesMesh`,
  `HumanoidTeethMesh`, `HumanoidRig`, `CrimsonCloakRig`), their shape begun from MakeHuman's base mesh (released
  under CC0, no credit owed) and reshaped, relaid and mirrored here. Added 18 hair
  styles with the 9 flattened and 7 banded ones hats and hairbands turn them into (34 meshes and features, 18 rigs), the
  strand sheet `HairStrands`, tattoos, freckles, blemishes, face, hand, foot and muscle lines, nails, lipstick, sheen and
  facial hair as image overlays, `LinenCoif`, `LinenHeadband` and `StrawHat`, the smooth cloth, leather and plate
  textures worn gear is drawn with, `StartingOutfit.arpg`, the hand clips, five fist guards and five punches; rewrote
  the other humanoid clips and poses, the humanoid animation tree, `Unarmed.arpg`, `Human.arpg`, `HumanoidEntity.arpg`,
  `HumanoidEyes.arpg`, `BodySlots.arpg`, `Fits.arpg`, `Armor.arpg`, `Clothing.arpg`, `VillagerOutfit.arpg`,
  `IronHelm.arpg`, every worn model, the schemas `AnimationTrees`, `Entities`, `Features`, `Items` and `Races`,
  `HairShading.glsl` and `ToonLighting.glsl`; removed the four old hair styles with their meshes and two rigs, the
  helmet's male and female models (one fits both), the halo eyeshadow and the woman's arm, chest, leg and stomach hair
  images, which nothing offers any more.
- 2026-12-25: World Map star system. Added `shaders/editor/starmap/StarMapShader` (`.arpg`, `.fsh`), the includes
  `shaders/includes/SpaceGlobes.glsl` and `shaders/editor/includes/StarBackdrop.glsl` (parts of `SkyPlanets` and
  `GlobeSpaceShader` moved out to be shared) and `materials/editor/StarMapMaterial.arpg`; rewrote `SkyPlanets.glsl`,
  `GlobeSpaceShader.fsh`, `menus/editor/WorldMap.arpg` (planet names) and `schemas/Blocks.arpg` (paired blocks).
- 2026-12-25: Shops, money and blueprints. Added the shops in `shops/` (`GeneralStore`, `Smith`, `Outfitter`,
  `Draughtsman`, `Luthier`, `Peddler`), the buildings `constructs/tudor/Shop`, `constructs/fachwerk/Shop` and
  `constructs/desert/Shop`, the shop shelf (`mesh/items/furniture/ShopShelf`, `furnishings/shop/Shelf`), the keepers
  `npcs/Shopkeeper` and `npcs/Blacksmith` with `schedules/Shopkeeper`, `activities/KeepShop` and `possessions/Counter`,
  the plans in `items/misc/Blueprints`, `menus/ShopMenu` and the schema `Shops`; refurnished both smithies as shops;
  gave every item under `items/` a value; rewrote `menus/HUD`, `npcs/Peddler`, `deeds/Deeds`, `intents/Intents`,
  `replies/Replies`, `quickreplies/QuickReplies`, the four files under `words/`, the layouts `Town`, `Village`,
  `Ringed`, `Roadside` and `Waterside`, and the schemas `Constructs`, `Intents`, `Items`, `Npcs`, `Phrases`,
  `QuickReplies`, `Replies`, `Topics` and `Words`.
- 2026-12-25: World Map weather and day and night. Rewrote `shaders/editor/includes/WorldMapOverlay.glsl`,
  `shaders/editor/worldmap/WorldMapGlobeTileShader.fsh` and `WorldMapTileShader.fsh` (each weather drawn as its own
  clouds, rain, snow, storms and dust, on every planet; night by the planet's own sun) and
  `materials/editor/WorldMapGlobeTileMaterial.arpg` and `WorldMapTileMaterial.arpg` (their colors).
- 2026-12-25: Weather from climate and storms. Rewrote the 19 files in `seasons/` and `schemas/Seasons.arpg` (no wind
  direction, which the climate now gives), `shaders/editor/includes/WorldMapOverlay.glsl` (frayed edges between
  weathers) and `shaders/editor/worldmap/WorldMapGlobeTileShader.fsh` and `WorldMapTileShader.fsh` (clouds turned with
  the winds).
- 2026-12-25: Block bevel. Rewrote `shaders/surface/includes/Bevel.glsl` and
  `shaders/surface/standard/StandardSurfaceShader.tes` so blocks round only close to their edges and keep flat faces.
- 2026-12-25: Theft, the law, and quests. Added the wrongs people hold against a player (`crimes/Crimes.arpg`), what
  people are in need of (`needs/Needs.arpg`), the buildings they tell the way by (`landmarks/Landmarks.arpg`), the
  notebook's page (`menus/NotebookMenu.arpg`), the buyer of stolen goods (`shops/Fence.arpg`) and the schemas `Crimes`,
  `Needs` and `Landmarks`. Wrote the replies,
  intents, quick replies and words for being charged, for asking and bringing, and for telling the way; marked who
  sleeps, who stands outside the law and who buys stolen goods; gave the household possessions the words people ask
  for them by; removed the phrase `directions`.
- 2026-12-25: Rank and property. Added the ranks (`ranks/Ranks`), the captain, priest, lord and king (`npcs/Captain`,
  `npcs/Priest`, `npcs/Lord`, `npcs/King`) with their clothes (`CaptainOutfit`, `PriestOutfit`, `NobleOutfit` and
  `RoyalOutfit` in `loottables/gear/`) and `loottables/npcs/Noble`, the rulers' land for sale (`shops/Seat`) and the
  schema `Ranks`; put them in `constructs/shared/Castle`, `constructs/shared/Keep`, `constructs/shared/Gatehouse`,
  `constructs/tudor/Chapel` and `constructs/desert/Chapel`; added the deed to land to `items/misc/Misc` and a price to
  the shops `GeneralStore`, `Smith`, `Outfitter`, `Luthier` and `Draughtsman`; rewrote `deeds/Deeds`,
  `landmarks/Landmarks`, `intents/Intents`, `replies/Replies`, `quickreplies/QuickReplies`, `words/Nouns` and
  `words/Verbs`, and the schemas `Items`, `Npcs`, `Phrases`, `QuickReplies`, `Replies`, `Shops`, `Topics` and `Words`.
- 2026-12-25: Canyon trial redone. Removed the 19 pieces of `constructs/canyon/` and added passages laid along a line
  (`Gorge`, `Ravine`, `Cave`), the `Gate`, the cliff village (`Hut`, `Dwelling`, `Loft`, `Store`, `Hall`), camps and dens
  (`BanditCamp`, `TravellersCamp`, `BanditDen`, `Shrine`) and `constructs/dungeons/Cavern`; regenerated the layouts
  `CanyonTrial` and `Crypt`, the four `architectures/` (`canyon/*` slots now timber) and the schemas `Constructs` and
  `Layouts`. Gave 27 desert biomes under `biomes/solmara/` a river `wall_block`, so canyon and river walls are cut in
  their own sandstone or granite.
- 2026-12-26: Menus. Rewrote `menus/Dialogue.arpg` (larger words wrapped over the papers, the Quick Replies button in the
  lower paper's name line), `menus/PauseMenu.arpg` (the quit warning's buttons below its board), `menus/PhotoMode.arpg`
  (its buttons in one row clear of the options) and `menus/Inventory.arpg` (slots that fit their column, names on two
  lines), whose parts lay over each other.
- 2026-12-26: What things are made of. Added `substances/Substances.arpg` and `schemas/Substances.arpg`; 130 particles to
  `particles/Particles.arpg`; a symbol to every atom; and what each is made of to every item file, to
  `blocks/TerraArcanaBlocks.arpg` and to every ore and rock in `contents/`, with their schemas (`Atoms`, `Particles`,
  `Items`, `Blocks`, `Contents`). `menus/Inventory.arpg` gained a detail text of two lines.
- 2026-12-26: A moon to land on. Added `planets/Luna.arpg` with its six maps, six heights and overview under
  `planets/Luna/`, the five biomes under `biomes/luna/`, `seasons/LunaDay.arpg`, and the blocks Moon Dust and Dark Moon
  Dust in `blocks/TerraArcanaBlocks.arpg` with their block and item textures and baked files; listed Luna in
  `universes/Universe.arpg` and gave `schemas/Planets.arpg` its `circles`. Rewrote the shaders `SkyMoon`, `SkyPlanets`,
  `SkyStars`, `SpaceGlobes`, `SpaceData`, `CelestialData`, `StarMapShader.fsh`, `LightingShader.fsh`, `WaterLight`,
  `WaterShading`, `CloudVisual` and `MacroPaint`.
- 2026-12-26: The dead. Added `items/remains/Remains.arpg` (the space of a body and of each part that comes off),
  `soundcues/remains/` (`Strike`, `Sever`, `Grab`, over sounds already in the game) and
  `shaders/characters/includes/CharacterSevered.glsl` (the painted inside of a cut); regenerated `races/Human.arpg` (the
  `body` parts a body falls and comes apart by), `damagetypes/DamageTypes.arpg` (`severs`), `intents/Intents.arpg`,
  `replies/Replies.arpg` and `quickreplies/QuickReplies.arpg` (what witnesses and whoever finds a body say, paying and
  frightening one), the shaders `CharacterAppearance.glsl`, `CharacterHidden.glsl` and `StandardCharacterShader.fsh`, and
  the schemas `DamageTypes`, `Intents`, `Phrases`, `QuickReplies`, `Races`, `Replies`, `Topics` and `Words`.
- 2026-12-26: Language model. Added `languages/Village.arpg` and its weights (`Village_A`, `Village_B`, `Village_C`),
  SmolLM2 360M by Hugging Face (Apache 2.0) trained further on talks Claude wrote for this game; rewrote
  `intents/Intents` (40 new intents, 4,552 examples of how people talk), `replies/Replies` and `replies/Beasts` (voices,
  50 new replies), `quickreplies/QuickReplies`, `landmarks/Landmarks` (more words asked by), the schemas `Intents`,
  `Phrases`, `QuickReplies`, `Replies`, `Topics` and `Words`, `application/threads/ThreadPools` (the language thread)
  and `traits/Traits` with its schema (traits only grown people show).
- 2026-12-31: The moment and everything else a player may say. Trained the language model again on the full set; rewrote
  `intents/Intents` (25 more intents), `replies/Replies` (36 more replies), `quickreplies/QuickReplies` (108 more
  lines), `phrases/Phrases` (the weather as it is), `topics/Topics` (8 more topics), `words/Nouns` and the schemas
  `Phrases`, `QuickReplies`, `Replies`, `Topics` and `Words` (what is so at the moment); gave every file in
  `activities/` a `saying` and the schema `Activities` its key.
- 2026-12-26: Airships and spaceships. Added the textures `Aluminium`, `Brass`, `EnergyGlow`, `ExhaustGlow`, `HeatTile`,
  `LaserGlow`, `OrangePlastic`, `ShieldGlow` and `WhitePlastic` in `textures/items/standard/` with their baked files, the
  ship styles `Aeronaut`, `Moonliner`, `Orbiter` and `Skyliner`, the vehicles `Airships/Aeronaut`, `Starships/Orbiter`
  and `Starships/Saucer` and the recipe `shipwright/SpaceLasers`; rewrote the recipes `AirShips` and `StarShips`,
  `menus/Shipwright.arpg` (the Kind tab), `schemas/Vehicles.arpg`, the UBO `PrecipitationData` and its include and
  `PrecipitationShader.fsh` (no rain or snow inside a cabin). Removed `Starships/StarSkiff.arpg`, which the star drive
  went with. The owner's `AirshipBase` became an airship and lost its inboard motor, which only a boat may carry; it,
  `GalleonBase` and `RaftBase` hold the new machine lists to a deck in place of `star_drives` and stay the owner's.
- 2026-12-26: Stars with places, and seeds. Rewrote the shaders `sky/util/StarField.glsl` (reads the stars `StarManager`
  writes in place of hashing its own), `SkyStars.glsl`, `SkyPlanets.glsl` and `editor/includes/StarBackdrop.glsl`, and
  gave `universes/Universe.arpg` its `seed`, `history_seed` and its star system's `place`, with their entries in
  `schemas/Universes.arpg`, so stars shift between star systems and a universe can be drawn anew.
- 2026-12-26: Crafting, metal and wood. Added 19 metal and water textures and 21 wood grains in
  `textures/items/standard/` with their baked files, the stations and the pieces worked on them (`items/workshop/`),
  planks of every tree (`items/timber/Planks`, `Materials` gave up its oak one), recipe papers
  (`items/misc/RecipePapers`), 103 recipes under `recipes/`, `works/Works.arpg`, the cues `soundcues/crafting/` over
  sounds of the owner's library, the furnishings `furnishings/smithy/`, the `Workshop` menu, the `Works` schema, the
  materials `HeatedItemMaterial` and `PuffMaterial` and their shaders; regenerated `Materials`, `Tools` and `Standard`
  (hammer, saw, tongs, knife), `Substances`, `Particles`, `Deeds`, `Skills`, the shops `Smith`, `GeneralStore` and
  `Draughtsman`, both `Smithy` constructs, `menus/Inventory.arpg` and the schemas `Items` and `Recipes`. Removed the
  snow puff's shader and material, which `Puff` replaced.
- 2026-12-26: Ship looks and shields. Redrew the textures `WhitePlastic`, `OrangePlastic`, `Aluminium`, `Brass` and
  `HeatTile` smooth and seamless in place of their tiled look, added `BlackPlastic`, `RedPlastic`, `BluePlastic`,
  `YellowPlastic`, `Carbon`, `GoldFoil`, `CandyStripe`, `HazardStripe` and `NightSky` in `textures/items/standard/`, all
  with their baked files, added ten ship styles and filled every slot of the other seven, and added the shield's flare
  (`materials/vehicles/ShieldMaterial`, `shaders/vehicles/shield/`) and its cue `soundcues/ships/ShieldHit` over a sound
  of the owner's; removed `ShieldGlow`. The parts decide what a ship is: the Kind tab left `menus/Shipwright.arpg`, the
  kind left `schemas/Vehicles.arpg`, the ready-made vehicles and the owner's `AirshipBase` (which has its inboard motor
  back), `GalleonBase` and `RaftBase`, and the recipes `AirShips` and `StarShips` unlock no kinds.
- 2026-12-26: Named the universe. `universes/Universe.arpg` became `universes/Delta14D.arpg`, its contents unchanged, at
  the owner's word.
- 2026-12-26: Crafting, the shipyard. Added what ships are built of (`shipmaterials/`, nine files) and the stages they
  go up in (`shipyards/`, three), the schemas `ShipMaterials` and `Shipyards`, the `Shipyard` menu, and the items
  sailcloth, glass pane and plastic sheet with their meshes under `mesh/items/materials/`; regenerated `Materials`
  (items), `Works` (shipbuilding) and its schema, `Substances` and `Particles` (polyethylene), `GeneralStore`
  (sailcloth and glass) and `menus/Shipwright.arpg` (Lay Keel for Launch).
- 2026-12-31: Named the universe D14Delta and parted its seeds, at the owner's word. `universes/Delta14D.arpg` became
  `universes/D14Delta.arpg` with a `name`, a `world_seed` and a `personality_seed`, and `schemas/Universes.arpg` lists
  the three.
- 2026-12-31: Crafting, houses in stages. `shipmaterials/` became `buildmaterials/` with its schema, now also what
  blocks are made of and take: `Timber` and `Glass` rewritten, `Stone`, `Plaster`, `Thatch`, `Tile`, `Earth` and `Ice`
  added. Added the stages a building goes up in (`constructstages/House.arpg`) and the schema `ConstructStages`; the
  `Shipyard` menu became `BuildYard`, for houses too; regenerated `Works` (one kind of work, building, for both).
- 2026-12-31: Crafting, cloth, leather, food, draughts and jewelry. Added 16 tiles under `textures/items/standard/`
  with their baked packs, 67 meshes under `mesh/items/`, ten sounds with their cues (`sounds/crafting/`,
  `sounds/items/`), the gathered plants (`items/flora/Wild.arpg`), 75 recipes under `recipes/` and what plants give
  (`loottables/gathering/`, twelve files). Regenerated the item files (new materials, food, draughts, jewelry, tools,
  six stations, half-made pieces, papers, and weights and values that follow from what things are made of), the 22
  coverings that can be gathered, `Works`, `Trades` (jewelry), `Skills` (five), the tool type `Standard`, four shops,
  four chests, the furnishings `house/Hearth` and `house/Desk`, and the schemas `Items` and `Coverings`.
- 2026-12-31: Crafting, the space age. Added the textures `Silicon`, `SiliconWafer`, `CircuitBoard`, `SpaceHelmet`
  (with metal and roughness maps), `SpaceSuitMale` and `SpaceSuitFemale` under `textures/items/standard/` with their
  baked packs, 22 meshes under `mesh/items/`, three worn models (`mesh/worn/clothing/`, the suit fitted from the
  bodies), four sounds with their cues (`crafting/Press`, `crafting/Solder`, `crafting/Pump`, `items/Breathe`), 20
  recipes and the build material `Electronics`. Regenerated the item files (new materials, oxygen tanks, the soldering
  iron, the space suit and helmet, four pieces of furniture, four stations, half-made pieces, a paper), `Works`,
  `Trades` (engineering), `Skills` (two), `Stats` (`air_supply`, `sealing`), `Substances` and `Particles` (silicon,
  liquid oxygen), `Fits` (`suit`), the tool type `Standard`, the build material `Aluminium`, four shops and the schema
  `Works`.
- 2026-12-31: People away from home. New `trips/` (SeeTown, Trade, VisitFamily) with its schema, the schedules
  FamilyGuest, Trader, Traveller and Wayfarer and the activities HawkWares and RestByWay, so people are found trading,
  visiting and on the road; the four roaming livings name the hours they walk and the schedule they rest by, and the
  Livings and Schedules schemas allow both.
- 2026-12-31: Oil shale that can be dug. Rewrote `recipes/plastic/PlasticPellets.arpg` to take the pieces of
  `rocks/OilShaleSeams`, the shale the ground really holds, beside those of the block `Oil Shale`.
- 2026-12-31: People mend storm-worn buildings. New activities `BreakStone`, `CollectPieces`, `CutThatch`, `DigClay`,
  `FellTimber`, `FetchMaterials`, `HireMender` and `MendBuilding`, the possession `Hammer` and its furnishing table
  `furnishings/house/Hammering.arpg` (the iron hammer); `npcs/Villager.arpg` names both `mends` and the hammer,
  and the schemas `Activities` and `Npcs` their keys.
- 2026-12-31: What people know. Added `aspects/Aspects.arpg` (the ways of asking after a thing), `lores/Lores.arpg` (61
  subjects written about how the world and the game work) and the schemas `Aspects.arpg` and `Lores.arpg`; rewrote
  `intents/Intents.arpg` and `replies/Replies.arpg` (telling what is known, telling who would know, never having heard
  of it), `application/threads/ThreadPools.arpg` (the language thread gives way to every other) and the schemas
  `Phrases`, `QuickReplies`, `Replies`, `Topics`, `Words` and `Threads`; trained the language model
  `languages/Village` again on 1,670 talks about all of it and 4,300 more lines as players of all ages type them.
- 2026-12-31: Training in the engine. Added `talks/everyday/`, `talks/known/` and `talks/heard/` (244 files holding the
  12,003 talks the language model was taught, all written by Claude), `schemas/Talks.arpg` and
  `menus/editor/LanguageTrainer.arpg` (the tab that trains it); rewrote `menus/editor/EditorWindow.arpg` (its entry in
  the Dialogue menu) and `application/threads/ThreadPools.arpg` (the threads that learn).
- 2027-01-01: What happened in the past. Added `histories/Histories.arpg` (the owner's history of magic and of the end
  of the old world, worded by Claude) and its schema; rewrote `replies/Replies.arpg` (half remembering, hearsay, keeping
  a secret), `intents/Intents.arpg` (where those are said), `lores/Lores.arpg` (no longer says there is no magic) and
  the schemas `Phrases`, `QuickReplies`, `Replies`, `Topics` and `Words`.
- 2027-01-01: The Lore tab. Added `menus/editor/LoreEditor.arpg` and `shortcuts/LoreEditor.arpg` (the list of written
  lore and who knows it, and its keys); rewrote `menus/editor/EditorWindow.arpg` (Lore under Writing in the Dialogue
  menu) and the schemas `Histories` and `Lores` (a new entry starts with a fact that can be saved; `space` is required).
- 2027-01-01: The Second Age, from the owner's words. Rewrote `calendars/TerraArcanaCalendar.arpg` (the First and Second
  Ages, and a start in year 500 of the Second), `histories/Histories.arpg` (one entry an event: magic, the Great
  Collapse, the First Age, the Second Age), `lores/Lores.arpg` (dragons are rare), `intents/Intents.arpg` (asking about
  the ages and the collapse) and the schemas `Calendars` and `Histories` (ages; an event's age).
- 2027-01-01: Block pieces are items in the editor too. The schemas `Blocks` and `Contents` say with `pieces` that an
  entry that breaks is also an item, so build materials shown or ordered as blocks are no longer marked wrong.
- 2027-01-01: Names kept until given. Rewrote the reply `tell_name` in `replies/Replies.arpg` (it always holds the
  name and lets the speaker know it from then on) and the four lines asking for a name in
  `quickreplies/QuickReplies.arpg`, offered only until it is known, with the matter `named` in the schemas `Phrases`,
  `QuickReplies`, `Replies`, `Topics` and `Words` and the action `introduce` in `Replies`.
- 2027-01-01: Named places. New `namings/` (8 tongues, 113 kinds of place, 2 kinds of province) with the schema
  `Namings`, so every stretch of land and water, every small biome in it and every province has a name made from the
  seed; 492 biomes and the schema `Biomes` name what their places are called (`place_naming`) and the tongue spoken
  there (`tongue`), nothing else in them changed; `menus/HUD.arpg` holds the title shown on entering, over the new
  sprites `PlaceBand` and `PlaceRule` (`sprites/menus/hud/`).
- 2027-01-01: How people tell of the past. Added `talks/telling/` (4 files, 400 talks told surely, half remembered, as
  hearsay and kept back; the past in them is the owner's history and nothing else); rewrote `aspects/Aspects.arpg` and
  `histories/Histories.arpg` (asking why, and more ways of naming the collapse) and trained the three
  `languages/Village` weight files again. In `talks/everyday/AskReal.arpg` nobody gives a name unasked any more.
  Added the reply `young_ask_home` to `replies/Replies.arpg` and closed six others to children; in
  `intents/Intents.arpg` it answers three intents, with seven more examples.
- 2027-01-01: Who holds the land. Added `heraldries/Courtly` (the parts of a coat of arms and their tinctures),
  `namings/kingdoms/Kingdom`, the banner (`mesh/items/furniture/Banner`, its parts in `mesh/items/parts/banners/`,
  `itempatterns/Banner`, `furnishings/keep/Banner`), ten dyed cloths (`Cloth*_A`, and their baked tiles), the coat of
  plates and the livery cloak (`mesh/items/parts/livery/`, `mesh/worn/armor/CoatOfPlates*`, and their item patterns),
  the schema `Heraldries` and the map's `WorldMapKingdom.glsl`; rewrote `constructs/shared/` `Castle`, `Keep`,
  `Gatehouse` and `WallTower` (banners), the layouts `Town`, `Ringed` and `Village` (`seat`), `itempatterns/Shield`
  (tinctures), the items `Armor`, `Clothing` and `Furniture`, the gear of guards, captains, nobles and kings, the npcs
  `King`, `Lord`, `Captain` and `Guard` (`wears_arms`), `menus/HUD` (the kingdom under the place), `replies/Replies`
  (who rules, whom they answer to and what kingdom this is), `intents/Intents` (asking it), the schemas `ItemPatterns`,
  `Layouts`, `Npcs`, `Phrases`, `QuickReplies`, `Replies`, `Topics` and `Words`, and the shaders
  `CharacterAppearance.glsl` and `WorldMapGlobeTileShader.fsh`.
- 2027-01-01: Names for towns and oceans. New `namings/settlements/` (4) and `namings/waters/` (oceans and storied
  waters), `namings/provinces/Isles` in place of `Sea`, `namings/places/sea/Sea` rewritten, and words for towns in the 8
  files of `namings/tongues/`; the 8 files of `layouts/` and the schema `Layouts` say what a settlement is named by
  (`naming`). Added the reply `tell_town` to `replies/Replies.arpg` (people say what town it is), answering in
  `intents/Intents.arpg`, with the matter `town` in the schemas `Phrases`, `QuickReplies`, `Replies`, `Topics` and
  `Words`. The 36 sea biomes painted on TerraArcana (`biomes/`) go by their own names again (`place_naming` taken out).
- 2027-01-01: How people live. Added `governments/Governments`, `economies/Economies`, `socialclasses/SocialClasses` and
  their schemas, the names of lands under other governments (`namings/kingdoms/` `Clans`, `Commonwealth`, `League`,
  `See`), the rulers `npcs/` `Chancellor`, `MerchantPrince`, `HighPriest`, `Chief`, `Governor`, `Prior`, `Headman` and
  `Mayor`, and the gear `PoorOutfit`, `ComfortableOutfit`, `RichOutfit`, `MerchantPrinceOutfit`, `HighPriestOutfit` and
  `ChiefOutfit`; rewrote `npcs/` `King` (`crowned`), `Villager`, `Shopkeeper`, `Blacksmith` and `Peddler` (dressed by
  class), `professions/Professions` (classes, the rulers), the talk data `Intents`, `Replies`, `Phrases` and
  `QuickReplies` (times, livings, taxes, governments, callings) and the schemas `Npcs`, `Phrases`, `Professions`,
  `QuickReplies`, `Replies`, `Topics` and `Words`.
- 2027-01-01: Situations between people and the player. Added the 91 situations under `encounters/` and the guises `King`,
  `Noble` and `Guard` under `guises/`, with their schemas; the crown, mummer's crown, wool hood and cloth mask
  (`mesh/worn/clothing/`, `mesh/items/clothing/`); the wanted poster (`mesh/items/furniture/WantedPoster`, its parts in
  `mesh/items/parts/posters/`, `itempatterns/WantedPoster`, the eleven `Poster*` textures of `textures/items/parts/` with
  their baked files), `furnishings/street/Notice` and the gear `FalseKingOutfit` and `FalseNobleOutfit`. Rewrote
  `bodyslots/BodySlots`, `fits/Fits` and `races/Human` (a slot over the face), `items/` `Clothing`, `Armor` and `Misc`, the
  gear `RoyalOutfit`, `SmugglerOutfit` and `VillagerOutfit`, the shops `Outfitter`, `Peddler` and `Fence`,
  `crimes/Crimes` (impersonation, usurpation), `deeds/Deeds` (`renown`, three deeds), `quickreplies/QuickReplies` (the
  speaker's own name), the schemas `Items`, `Deeds` and `ItemPatterns`, and the taverns, shops, smithies, watchtowers,
  gatehouse and keep that have a poster nailed up.
- 2027-01-01: Big cities. New layouts `City` and `GridCity`, and the apartment buildings `Tenement`, `GreatTenement` and
  `TallHouse` in `constructs/shared/` and `constructs/desert/`; `layouts/Town` is a seat of the first rank; the four
  files of `architectures/` build cities, and 17 island biomes under `biomes/isles/` name a style to build in; the
  schemas `Constructs` (`dwellings`) and `Layouts` (`from_blocks`, `to_blocks`, `straight`).
- 2027-01-01: Sea names. Removed `namings/places/sea/` `Bay`, `Calm`, `Firth`, `Floe`, `Sea`, `Strait` and `Trench`, which
  nothing used once the painted seas kept their own names.
- 2027-01-01: Universities. New `courses/Courses`, the building `University` in `constructs/shared/` and
  `constructs/desert/`, `npcs/Professor`, `schedules/Professor`, `livings/Student`, the activities `Attend`, `Study` and
  `Teach`, and the schema `Courses`; students in `schedules/Villager` and `Shopkeeper`; a university in `layouts/City` and
  `GridCity`; the profession, landmark, intent, quick replies and replies of a professor; the schemas `Activities`,
  `Constructs`, `Livings`, `Phrases`, `QuickReplies`, `Replies`, `Schedules`, `Topics` and `Words`.
- 2027-01-01: The books of the library (`assets/books/`) are real public domain works, not AI-made, and are not listed.
  Made for them: the sprite `sprites/menus/book/Spread`, the menu `BookMenu`, the shop `Bookseller`, the item files
  `items/books/`, the tables `furnishings/house/books/`; rewritten: `furnishings/house/Book`, `shops/GeneralStore`, the
  `book` of `items/household/Household`, `needs/Needs`, the three `Shop` constructs, the schemas `Items` and `Shops`.
- 2027-01-01: Furniture stands empty and the world fills it. Added the fillings, 18 book shapes, a couch, two pillows,
  a mug, an inkwell, their items and furnishing tables and the Fillings schema; rewrote the bookshelf mesh (its books
  are gone) and the book mesh, the furniture and household items, 28 constructs (marked places, a couch and a desk in
  the Buergerhaus), five possessions (what they are filled with), the Structure Table menu (Fill) and the Items,
  Constructs and Possessions schemas.
- 2027-01-01: Books that look real, and the journal. Added the sprite `sprites/menus/book/Paper` (a paper tile the
  shader reads) in place of `Spread`, `shaders/menus/book/BookSpreadShader`, `materials/menus/BookSpreadMaterial` and the
  item `items/misc/Journals`; rewrote `menus/BookMenu`, the shops `Bookseller`, `GeneralStore` and `Peddler`, the schema
  `Items`, every file in `items/books/` (the color of each cover) and the tables `furnishings/house/Book` and
  `house/books/Devout` (two more books); removed `menus/NotebookMenu`.
- 2027-01-02: Books have a heading of their own. Rewrote `itemcategories/ItemCategories` (the category `book`), every file
  in `items/books/` and `items/misc/Journals` (their category), the shops `Bookseller`, `Draughtsman`, `Fence`,
  `GeneralStore`, `Luthier` and `Peddler` (they buy books as before) and `economies/Economies` (the same price for them).
- 2027-01-02: The character creator laid out anew, photo mode under Continue. Rewrote `races/Human` (the creator's tabs
  Head, Hair, Body and Tattoos, and what each section looks at), the schema `Races` (`focus` and `side`),
  `menus/CharacterCreator` (the row for where a character comes from) and `menus/PauseMenu` (the order of its buttons, the
  quit warning a row lower).

## Textures and Sprites (3092 files)

One line per image set: the name before the last underscore, then the suffixes present (`AbyssalOoze: a, ao, h, n, spec`
is `AbyssalOoze_a.png` through `AbyssalOoze_spec.png`). `(no suffix)` is the bare name, such as `TerraArcana.png`.

### `assets/sprites/menus/`

- `Button`
- `ButtonOutline`
- `CloseIcon`
- `CursorStretchIconHorizontal`
- `CursorStretchIconVertical`
- `DeleteLayerIcon`
- `DialFace`
- `DialNeedle`
- `DialRing`
- `EditIcon`
- `EyeIcon`
- `FileIcon`
- `FrameOutline`
- `GearIcon`
- `LoopIcon`
- `MaximizeIcon`
- `MinimizeIcon`
- `MoveLayerDownIcon`
- `MoveLayerUpIcon`
- `NewLayerIcon`
- `Panel`
- `PanelHeader`
- `PanelOutline`
- `PauseIcon`
- `PlayIcon`
- `RecordIcon`
- `RenameLayerIcon`
- `RewindIcon`
- `SearchIcon`
- `Shadow`
- `StatusBar`
- `StopIcon`
- `Sword`
- `Title`
- `ToolBar`

### `assets/sprites/menus/book/`

- `Paper`

### `assets/sprites/menus/character/`

- `AttributeRow`
- `Back`
- `Clear`
- `Confirm`
- `ProfessionRow`
- `SheetPanel`
- `SheetTab`
- `SheetTitle`
- `SummaryPanel`
- `SummaryTitle`
- `ValueRow`

### `assets/sprites/menus/creator/`

- `AttributeRow`
- `Back`
- `Create`
- `CreatorPanel`
- `CreatorTab`
- `CreatorTitle`
- `DetailsPanel`
- `DetailsTitle`
- `FeatureRow`
- `GenderRow`
- `NameField`
- `ProfessionRow`
- `Randomize`
- `SliderKnob`
- `SliderTrack`
- `Swatch`
- `SwatchGlow`
- `SwatchRing`

### `assets/sprites/menus/dialogue/`

- `Board`
- `Bubble`

### `assets/sprites/menus/dialoguetrainer/`

- `DetectTags`
- `Dull`
- `Good`
- `Nonsense`
- `OffTopic`
- `OutOfCharacter`
- `TooHarsh`
- `TooSoft`
- `Understood`
- `Verdict`
- `WellSaid`

### `assets/sprites/menus/hud/`

- `Crosshair`
- `KeyCap`
- `PlaceBand`
- `PlaceRule`

### `assets/sprites/menus/inventory/`

- `BagBox`
- `BagListTitle`
- `BagListToggle`
- `BagPanel`
- `BagTitleNote`
- `BagToggle`
- `BoardBottom`
- `BoardLeft`
- `BoardRight`
- `BoardTop`
- `CharacterButton`
- `ChestBox`
- `ChestListTitle`
- `ChestListToggle`
- `ChestPanel`
- `ChestTitleNote`
- `ChestToggle`
- `EquipmentSlot`
- `Eye`
- `EyeClosed`
- `ListRow`
- `RingSlot`
- `StatsBox`
- `ViewFrame`

### `assets/sprites/menus/launcher/`

- `Board`
- `Launch`
- `Options`
- `Quit`

### `assets/sprites/menus/mainmenu/`

- `Back`
- `CharacterSlot`
- `Continue`
- `Load`
- `NewGame`
- `Options`
- `Panel`
- `Quit`
- `TitleNote`

### `assets/sprites/menus/pausemenu/`

- `Continue`
- `Options`
- `Quit`
- `TitleNote`

### `assets/sprites/menus/settings/`

- `ActionRow`
- `Back`
- `BindingRow`
- `OptionRow`
- `PlaceholderNote`
- `SettingsPanel`
- `SettingsTab`
- `SettingsTitle`
- `SliderKnob`
- `SliderTrack`

### `assets/sprites/menus/shipwright/`

- `AddDeck`
- `CatalogueItem`
- `CatalogueNext`
- `CatalogueNote`
- `CataloguePrevious`
- `CatalogueText`
- `Close`
- `ConfirmCancel`
- `ConfirmDiscard`
- `ConfirmPanel`
- `ConfirmSave`
- `DeckDown`
- `DeckNote`
- `DeckUp`
- `InspectNote`
- `Launch`
- `Name`
- `New`
- `NoticeOk`
- `NoticePanel`
- `Open`
- `Redo`
- `RemoveDeck`
- `Save`
- `ShipRow`
- `ShipsCancel`
- `ShipsPanel`
- `StatsNote`
- `TabFittings`
- `TabFurniture`
- `TabHull`
- `TabMasts`
- `TabStyles`
- `TurnLeft`
- `TurnRight`
- `Undo`

### `assets/sprites/menus/title/`

- `TitleBoard`
- `TitleGlint`
- `TitleSlit`
- `TitleSword`

### `assets/sprites/menus/tools/`

- `Brush`
- `Clay`
- `Collider`
- `Crease`
- `Cut`
- `DissolveLoop`
- `Draw`
- `Erase`
- `Fill`
- `Flatten`
- `FlipEdge`
- `Grab`
- `Hand`
- `Ik`
- `Inflate`
- `Light`
- `LoopCut`
- `Lower`
- `Mask`
- `Move`
- `Nudge`
- `Pick`
- `Pinch`
- `Place`
- `Pose`
- `Raise`
- `Relax`
- `Rotate`
- `Scale`
- `Scatter`
- `Select`
- `Smooth`
- `Swirl`
- `Topology`
- `Wall`

### `assets/sprites/sky/`

- `Moon`
- `Star`
- `Sun`
- `SunFlames`

### `assets/sprites/thermal/`

- `FlameNoise`
- `Frost`
- `Snowflake`
- `SweatDrop`

### `assets/sprites/util/`

- `Default`

### `assets/sprites/water/`

- `Bubble`

### `assets/sprites/weather/`

- `Leaf`
- `Raindrop`
- `Snowflake`

### `assets/textures/characters/standard/`

- `BackTattooGreatWings`: A
- `BackTattooMoons`: A
- `BackTattooSpineRunes`: A
- `BackTattooWorldTree`: A
- `EyeAnime`: A, tint
- `EyeCat`: A, n, tint
- `EyeRealistic`: A, n, tint
- `EyeRinged`: A, n, tint
- `FaceTattooBlades`: A
- `FaceTattooChinMarks`: A
- `FaceTattooDots`: A
- `FaceTattooStripes`: A
- `FaceTattooTears`: A
- `FaceTattooWarPaint`: A
- `FemaleBlemishesAcne`: A
- `FemaleBlemishesBeautyMark`: A
- `FemaleBlemishesFew`: A
- `FemaleBlemishesMoles`: A
- `FemaleBlemishesRedness`: A
- `FemaleBlushApples`: A
- `FemaleBlushSculpted`: A
- `FemaleBlushSunkissed`: A
- `FemaleBody`: A, ao, n, tint
- `FemaleBrowsAngled`: A
- `FemaleBrowsArched`: A
- `FemaleBrowsStraight`: A
- `FemaleBrowsThick`: A
- `FemaleBrowsThin`: A
- `FemaleChestTattooCollar`: A
- `FemaleChestTattooSun`: A
- `FemaleChestTattooTribal`: A
- `FemaleChestTattooWings`: A
- `FemaleEyelinerBold`: A
- `FemaleEyelinerSmudged`: A
- `FemaleEyelinerThin`: A
- `FemaleEyelinerWinged`: A
- `FemaleEyeshadowBlock`: A
- `FemaleEyeshadowSmoky`: A
- `FemaleEyeshadowSoft`: A
- `FemaleEyeshadowWinged`: A
- `FemaleFaceLinesAged`: A
- `FemaleFaceLinesRugged`: A
- `FemaleFaceLinesSmooth`: A
- `FemaleFootLinesNatural`: A
- `FemaleFrecklesDense`: A
- `FemaleFrecklesLight`: A
- `FemaleFrecklesNose`: A
- `FemaleFrecklesSunSpots`: A
- `FemaleHandLinesNatural`: A
- `FemaleLipsDefined`: A
- `FemaleLipsFull`: A
- `FemaleLipsNatural`: A
- `FemaleLipsOmbre`: A
- `FemaleLipsThin`: A
- `FemaleMuscleLinesDefined`: A
- `FemaleMuscleLinesSoft`: A
- `FemaleNailsNatural`: A
- `FemaleNipplesLarge`: A, h, n
- `FemaleNipplesMedium`: A, h, n
- `FemaleNipplesSmall`: A, h, n
- `FemalePalmsNatural`: A
- `FemalePubicHairFull`: A
- `FemalePubicHairNatural`: A
- `FemalePubicHairTrimmed`: A
- `FemaleSheenSoft`: A
- `FemaleToenailsNatural`: A
- `FemaleUnderarmHairFull`: A
- `FemaleUnderarmHairLight`: A
- `Hair`: A
- `HairStrands`: A
- `LeftArmTattooBands`: A
- `LeftArmTattooFeathers`: A
- `LeftArmTattooRunes`: A
- `LeftArmTattooSerpent`: A
- `LeftArmTattooThorns`: A
- `LeftArmTattooTribal`: A
- `LeftLegTattooBands`: A
- `LeftLegTattooFeathers`: A
- `LeftLegTattooRunes`: A
- `LeftLegTattooSerpent`: A
- `LeftLegTattooThorns`: A
- `LeftLegTattooTribal`: A
- `MaleArmHairFull`: A
- `MaleArmHairLight`: A
- `MaleBlemishesAcne`: A
- `MaleBlemishesBeautyMark`: A
- `MaleBlemishesFew`: A
- `MaleBlemishesMoles`: A
- `MaleBlemishesRedness`: A
- `MaleBlushApples`: A
- `MaleBlushSculpted`: A
- `MaleBlushSunkissed`: A
- `MaleBody`: A, ao, n, tint
- `MaleBrowsAngled`: A
- `MaleBrowsArched`: A
- `MaleBrowsStraight`: A
- `MaleBrowsThick`: A
- `MaleBrowsThin`: A
- `MaleChestHairCenter`: A
- `MaleChestHairFull`: A
- `MaleChestHairLight`: A
- `MaleChestTattooCollar`: A
- `MaleChestTattooSun`: A
- `MaleChestTattooTribal`: A
- `MaleChestTattooWings`: A
- `MaleEyelinerBold`: A
- `MaleEyelinerSmudged`: A
- `MaleEyelinerThin`: A
- `MaleEyelinerWinged`: A
- `MaleEyeshadowBlock`: A
- `MaleEyeshadowSmoky`: A
- `MaleEyeshadowSoft`: A
- `MaleEyeshadowWinged`: A
- `MaleFaceLinesAged`: A
- `MaleFaceLinesRugged`: A
- `MaleFaceLinesSmooth`: A
- `MaleFacialHairChinBeard`: A
- `MaleFacialHairChinStrap`: A
- `MaleFacialHairFullBeard`: A
- `MaleFacialHairGoatee`: A
- `MaleFacialHairMoustache`: A
- `MaleFacialHairStubble`: A
- `MaleFootLinesNatural`: A
- `MaleFrecklesDense`: A
- `MaleFrecklesLight`: A
- `MaleFrecklesNose`: A
- `MaleFrecklesSunSpots`: A
- `MaleHandLinesNatural`: A
- `MaleLegHairFull`: A
- `MaleLegHairLight`: A
- `MaleLipsDefined`: A
- `MaleLipsFull`: A
- `MaleLipsNatural`: A
- `MaleLipsOmbre`: A
- `MaleLipsThin`: A
- `MaleMuscleLinesDefined`: A
- `MaleMuscleLinesSoft`: A
- `MaleNailsNatural`: A
- `MaleNipplesLarge`: A, h, n
- `MaleNipplesMedium`: A, h, n
- `MaleNipplesSmall`: A, h, n
- `MalePalmsNatural`: A
- `MalePubicHairFull`: A
- `MalePubicHairNatural`: A
- `MalePubicHairTrimmed`: A
- `MaleSheenSoft`: A
- `MaleStomachHairFull`: A
- `MaleStomachHairTrail`: A
- `MaleToenailsNatural`: A
- `MaleUnderarmHairFull`: A
- `MaleUnderarmHairLight`: A
- `RightArmTattooBands`: A
- `RightArmTattooFeathers`: A
- `RightArmTattooRunes`: A
- `RightArmTattooSerpent`: A
- `RightArmTattooThorns`: A
- `RightArmTattooTribal`: A
- `RightLegTattooBands`: A
- `RightLegTattooFeathers`: A
- `RightLegTattooRunes`: A
- `RightLegTattooSerpent`: A
- `RightLegTattooThorns`: A
- `RightLegTattooTribal`: A
- `Skin`: A
- `TeethBraces`: A, h, m, n, rough, tint
- `TeethFangs`: A, h, m, n, rough, tint
- `TeethGapped`: A, h, m, n, rough, tint
- `TeethGoldGrill`: A, h, m, n, rough, tint
- `TeethGoldTooth`: A, h, m, n, rough, tint
- `TeethMissing`: A, h, m, n, rough, tint
- `TeethSharp`: A, h, m, n, rough, tint
- `TeethSilverTooth`: A, h, m, n, rough, tint
- `TeethStandard`: A, h, m, n, rough, tint

### `assets/textures/designs/`

- `Chevron`: A
- `NordicCross`: A
- `Quartered`: A
- `Saltire`: A
- `Stripes`: A
- `Sunburst`: A

### `assets/textures/items/parts/`

- `AshHaft`: A, m, rough
- `Blacksteel`: A, m, rough
- `Bloodsteel`: A, m, rough
- `Bluesteel`: A, m, rough
- `Brass`: A, m, rough
- `Bronze`: A, m, rough
- `CherryHaft`: A, m, rough
- `ClothBlack`: A
- `ClothBlue`: A
- `ClothCrimson`: A
- `ClothGold`: A
- `ClothGreen`: A
- `ClothMulberry`: A
- `ClothOrange`: A
- `ClothPurple`: A
- `ClothSky`: A
- `ClothWhite`: A
- `EbonyHaft`: A, m, rough
- `FieldChevron`: A, m, rough
- `FieldIron`: A, m, rough
- `FieldLeaf`: A, m, rough
- `FieldMoon`: A, m, rough
- `FieldOak`: A, m, rough
- `FieldSun`: A, m, rough
- `Gems`: A, e, m, rough
- `Gold`: A, m, rough
- `Iron`: A, m, rough
- `LeatherBlack`: A, m, rough
- `LeatherBlue`: A, m, rough
- `LeatherBrown`: A, m, rough
- `LeatherRed`: A, m, rough
- `LeatherTan`: A, m, rough
- `OakHaft`: A, m, rough
- `PosterCloth`: A
- `PosterHairBrown`: A
- `PosterHairDark`: A
- `PosterHairFair`: A
- `PosterMan`: A
- `PosterNotice`: A
- `PosterRewardFair`: A
- `PosterRewardGreat`: A
- `PosterRewardSmall`: A
- `PosterSheet`: A
- `PosterWoman`: A
- `Runesteel`: A, e, m, rough
- `Silver`: A, m, rough
- `Starsteel`: A, e, m, rough
- `Steel`: A, m, rough

### `assets/textures/items/standard/`

- `AbyssalOoze`: A
- `AcaciaBark`: A
- `AcaciaGrain`: A
- `AcaciaHeartwood`: A
- `AccentAcorn`: A
- `AccentBaobab`: A
- `AccentBlossom`: A
- `AccentCoconut`: A
- `AccentDates`: A
- `AccentEmber`: A
- `AccentGlowBlue`: A
- `AccentGlowPink`: A
- `AccentGold`: A
- `AccentHazelnut`: A
- `AccentJuniper`: A
- `AccentMangrove`: A
- `AccentMoon`: A
- `AccentSamara`: A
- `AgateOre`: A
- `AlexandriteOre`: A
- `AlkaliFlat`: A
- `Alluvium`: A
- `Aluminium`: A, m, rough
- `AluminiumIngot`: A
- `AmazoniteOre`: A
- `AmberDraught`: A
- `AmberOre`: A
- `Amethyst`: A
- `AmethystCrystal`: A
- `AmethystOre`: A
- `Amphibolite`: A
- `Andesite`: A
- `Anorthosite`: A
- `Antimony`: A
- `Apple`: A
- `AquamarineOre`: A
- `Aragonite`: A
- `Arkose`: A
- `ArsenopyriteOre`: A
- `AshSoil`: A
- `AzureDraught`: A
- `AzurewoodBark`: A
- `AzurewoodGrain`: A
- `AzurewoodHeartwood`: A
- `AzuriteOre`: A
- `BandedIron`: A
- `BandedSandstone`: A
- `BaobabBark`: A
- `BaobabGrain`: A
- `BaobabHeartwood`: A
- `BaryteOre`: A
- `Basalt`: A
- `BasaltScree`: A
- `BastnasiteOre`: A
- `BauxiteOre`: A
- `Beachrock`: A
- `BeechBark`: A
- `BeechGrain`: A
- `BeechHeartwood`: A
- `BenitoiteOre`: A
- `Bentonite`: A
- `BerylOre`: A
- `BirchBark`: A
- `BirchGrain`: A
- `BirchHeartwood`: A
- `Bismuth`: A
- `BismuthiniteOre`: A
- `BlackEarth`: A
- `BlackGranite`: A
- `BlackGravel`: A
- `BlackMarble`: A
- `BlackMud`: A
- `BlackPlastic`: A, rough
- `BlackSand`: A
- `BlueClay`: A
- `BlueIce`: A
- `BluePlastic`: A, rough
- `Bluestone`: A
- `BlushwoodBark`: A
- `BlushwoodGrain`: A
- `BlushwoodHeartwood`: A
- `BoraxOre`: A
- `BorniteOre`: A
- `BraggiteOre`: A
- `Brass`: A, m, rough
- `BrassIngot`: A
- `Bread`: A
- `Breccia`: A
- `BromargyriteOre`: A
- `BrownSand`: A
- `CalaveriteOre`: A
- `CalcareousOoze`: A
- `Calcite`: A
- `Caliche`: A
- `CandyStripe`: A, rough
- `Canvas`: A
- `Carbon`: A, rough
- `CarnalliteOre`: A
- `CarnelianOre`: A
- `CarnotiteOre`: A
- `CelestineOre`: A
- `ChalcopyriteOre`: A
- `Chalk`: A
- `CherryBark`: A
- `CherryGrain`: A
- `CherryHeartwood`: A
- `Chert`: A
- `ChromiteOre`: A
- `Chromium`: A
- `ChrysoberylOre`: A
- `ChrysocollaOre`: A
- `Cinders`: A
- `CinnabarOre`: A
- `CircuitBoard`: A
- `CitrineOre`: A
- `ClausthaliteOre`: A
- `Clay`: A
- `Claystone`: A
- `CoalOre`: A
- `CoarseDirt`: A
- `Cobalt`: A
- `CobaltOre`: A
- `Cobblestone`: A
- `ColemaniteOre`: A
- `ColumbiteOre`: A
- `Conglomerate`: A
- `Copper`: A
- `CopperOre`: A
- `Coquina`: A
- `CoralRubble`: A
- `CoralSand`: A
- `CrackedClay`: A
- `CrackedEarth`: A
- `Crimson`: A
- `CrimsonCloth`: A
- `CryoliteOre`: A
- `CypressBark`: A
- `CypressGrain`: A
- `CypressHeartwood`: A
- `Dacite`: A
- `DarkLimestone`: A
- `DarkMoonDust`: A
- `DarkTimber`: A
- `Diabase`: A
- `Diamond`: A
- `DiamondOre`: A
- `Diatomite`: A
- `DioptaseOre`: A
- `Diorite`: A
- `Dirt`: A
- `Dolomite`: A
- `Dough`: A
- `Dripstone`: A
- `DryIceSnow`: A
- `Eclogite`: A
- `ElvenheartBark`: A
- `ElvenheartGrain`: A
- `ElvenheartHeartwood`: A
- `EmberbarkBark`: A
- `EmberbarkGrain`: A
- `EmberbarkHeartwood`: A
- `Emerald`: A
- `EmeraldOre`: A
- `EnergyGlow`: A, e
- `ExhaustGlow`: A, e
- `Fieldstone`: A
- `Flagstone`: A
- `FlaxStalk`: A
- `Flint`: A
- `FlintGravel`: A
- `Flowstone`: A
- `FluoriteOre`: A
- `FossilLimestone`: A
- `Gabbro`: A
- `GalenaOre`: A
- `GalliteOre`: A
- `GarnetOre`: A
- `GarnetSand`: A
- `GermaniteOre`: A
- `Geyserite`: A
- `GlacialTill`: A
- `Glass`: A
- `Gneiss`: A
- `Gold`: A
- `GoldenSand`: A
- `GoldenSandstone`: A
- `GoldFoil`: A, m, rough
- `GoldOre`: A
- `Granite`: A
- `GraniteScree`: A
- `GraphiteOre`: A
- `Gravel`: A
- `GreenMarble`: A
- `GreenockiteOre`: A
- `GreenSlate`: A
- `Greenstone`: A
- `GreyClay`: A
- `GreyMud`: A
- `GreySand`: A
- `Greywacke`: A
- `Guano`: A
- `GypsumRock`: A
- `Halite`: A
- `Hardpan`: A
- `HazardStripe`: A, rough
- `HazelBark`: A
- `HazelGrain`: A
- `HazelHeartwood`: A
- `HeatTile`: A, rough
- `HematiteOre`: A
- `Hornfels`: A
- `Humus`: A
- `Ice`: A
- `IlmeniteOre`: A
- `IoliteOre`: A
- `Iron`: A
- `IronOre`: A
- `Ironstone`: A
- `JadeOre`: A
- `Jasper`: A
- `Jet`: A
- `JuniperBark`: A
- `JuniperGrain`: A
- `JuniperHeartwood`: A
- `Kimberlite`: A
- `Komatiite`: A
- `KunziteOre`: A
- `KyaniteOre`: A
- `LabradoriteOre`: A
- `LapisOre`: A
- `LarimarOre`: A
- `LaserGlow`: A, e
- `Laterite`: A
- `LauriteOre`: A
- `LautariteOre`: A
- `Lead`: A
- `LeadedWindow`: A
- `LeadOre`: A
- `LeafLitter`: A
- `Leather`: A
- `LeavesAcacia`: A
- `LeavesAzure`: A
- `LeavesBaobab`: A
- `LeavesBeech`: A
- `LeavesBirch`: A
- `LeavesBlush`: A
- `LeavesCherry`: A
- `LeavesCypress`: A
- `LeavesDate`: A
- `LeavesElven`: A
- `LeavesEmber`: A
- `LeavesHazel`: A
- `LeavesJuniper`: A
- `LeavesMangrove`: A
- `LeavesMaple`: A
- `LeavesMoon`: A
- `LeavesOak`: A
- `LeavesPalm`: A
- `LeavesPine`: A
- `LeavesPoplar`: A
- `LeavesRedwood`: A
- `LeavesSpruce`: A
- `LeavesWillow`: A
- `LepidoliteOre`: A
- `Limestone`: A
- `LimestoneScree`: A
- `LimoniteOre`: A
- `Linen`: A
- `LinenCloth`: A
- `LinenPantsFemale`: A
- `LinenPantsMale`: A
- `LinenShirtFemale`: A
- `LinenShirtMale`: A
- `Loam`: A
- `Loess`: A
- `LoranditeOre`: A
- `MagnesiteOre`: A
- `Magnesium`: A
- `MagnetiteOre`: A
- `MalachiteOre`: A
- `Manganese`: A
- `ManganeseOre`: A
- `MangroveBark`: A
- `MangroveGrain`: A
- `MangroveHeartwood`: A
- `MangroveMud`: A
- `MapleBark`: A
- `MapleGrain`: A
- `MapleHeartwood`: A
- `Marble`: A
- `Marl`: A
- `MetallicHydrogen`: A
- `MicaOre`: A
- `Migmatite`: A
- `MolybdeniteOre`: A
- `Molybdenum`: A
- `MonaziteOre`: A
- `MoonDust`: A
- `Moonmilk`: A
- `MoonsilverBark`: A
- `MoonsilverGrain`: A
- `MoonsilverHeartwood`: A
- `MoonstoneOre`: A
- `MorganiteOre`: A
- `Mud`: A
- `MuddySand`: A
- `Mudstone`: A
- `Mushroom`: A
- `MycelialEarth`: A
- `Nickel`: A
- `NickelOre`: A
- `NightSky`: A, e, rough
- `NitratineOre`: A
- `NitrogenSnow`: A
- `NoduleBed`: A
- `Oak`: A
- `OakBark`: A
- `OakHeartwood`: A
- `OakPlanks`: A
- `Obsidian`: A
- `OchreEarth`: A
- `OchreSand`: A
- `OilShale`: A
- `OlivineSand`: A
- `OnyxOre`: A
- `Oolite`: A
- `OpalOre`: A
- `OrangePlastic`: A, rough
- `OrpimentOre`: A
- `OsmiridiumOre`: A
- `PackedDirt`: A
- `PalmBark`: A
- `PalmGrain`: A
- `PalmHeartwood`: A
- `Paper`: A
- `PeaGravel`: A
- `Peat`: A
- `Pebbles`: A
- `Pegmatite`: A
- `PelagicClay`: A
- `Peridotite`: A
- `PeridotOre`: A
- `PetrifiedWood`: A
- `PhosphateOre`: A
- `Phyllite`: A
- `PillowBasalt`: A
- `PineBark`: A
- `PineGrain`: A
- `PineHeartwood`: A
- `PineNeedles`: A
- `PinkGranite`: A
- `PinkMarble`: A
- `PinkSand`: A
- `PlateGold`: A
- `PlateIron`: A
- `Platinum`: A
- `PlatinumOre`: A
- `PlayaCrust`: A
- `Podzol`: A
- `PolluciteOre`: A
- `PoplarBark`: A
- `PoplarGrain`: A
- `PoplarHeartwood`: A
- `Porphyry`: A
- `Potion`: A
- `Pumice`: A
- `PurpleSlate`: A
- `PyriteOre`: A
- `PyrochloreOre`: A
- `QuartzCrystal`: A
- `Quartzite`: A
- `QuartzOre`: A
- `QuartzSand`: A
- `Ratlines`: A
- `RawHide`: A
- `RealgarOre`: A
- `RedClay`: A
- `RedEarth`: A
- `RedGranite`: A
- `RedGravel`: A
- `RedMud`: A
- `RedPlastic`: A, rough
- `RedRoofTile`: A
- `RedSand`: A
- `RedSandstone`: A
- `RedwoodBark`: A
- `RedwoodGrain`: A
- `RedwoodHeartwood`: A
- `ReefRock`: A
- `RhodochrositeOre`: A
- `RhodoniteOre`: A
- `Rhyolite`: A
- `RockSalt`: A
- `RockyDirt`: A
- `RootedEarth`: A
- `Rope`: A
- `RoquesiteOre`: A
- `RoseQuartzOre`: A
- `Ruby`: A
- `RubyOre`: A
- `Rungs`: A
- `RutileOre`: A
- `SaltCrust`: A
- `SaltpeterOre`: A
- `Sand`: A
- `Sandstone`: A
- `SandstoneScree`: A
- `SandyLoam`: A
- `Sapphire`: A
- `SapphireOre`: A
- `Schist`: A
- `Scoria`: A
- `Scree`: A
- `SeedAzure`: A
- `SeedBerry`: A
- `SeedCone`: A
- `SeedEmber`: A
- `SeedGold`: A
- `SeedHusk`: A
- `SeedNut`: A
- `SeedPink`: A
- `SeedPit`: A
- `SeedPod`: A
- `SeedSilver`: A
- `SeedWing`: A
- `Selenite`: A
- `Serpentinite`: A
- `Shale`: A
- `ShellSand`: A
- `Shingle`: A
- `ShipGlass`: A
- `SideriteOre`: A
- `Silicon`: A
- `SiliconWafer`: A
- `Silt`: A
- `Siltstone`: A
- `Silver`: A
- `SilverOre`: A
- `Slate`: A
- `SlateDraught`: A
- `SlateScree`: A
- `SmokyQuartzOre`: A
- `SmoothLeather`: A
- `Snow`: A
- `Soapstone`: A
- `SodaliteOre`: A
- `SpaceHelmet`: A
- `SpaceHelmet`: m
- `SpaceHelmet`: rough
- `SpaceSuitFemale`: A
- `SpaceSuitMale`: A
- `SperryliteOre`: A
- `SphaleriteOre`: A
- `SpinelOre`: A
- `SpodumeneOre`: A
- `SpruceBark`: A
- `SpruceGrain`: A
- `SpruceHeartwood`: A
- `Stem`: A
- `StibniteOre`: A
- `Stone`: A
- `StoneBrick`: A
- `SulfideRock`: A
- `SulfurCrust`: A
- `SulfurOre`: A
- `SunstoneOre`: A
- `SuperionicIce`: A
- `SwampMuck`: A
- `Syenite`: A
- `SylviteOre`: A
- `Table`: A
- `Tallow`: A
- `TantaliteOre`: A
- `TanzaniteOre`: A
- `Thatch`: A
- `ThorianiteOre`: A
- `ThortveititeOre`: A
- `TigerEyeOre`: A
- `Tin`: A
- `TinOre`: A
- `Titanium`: A
- `TitaniumOre`: A
- `TopazOre`: A
- `TourmalineOre`: A
- `Travertine`: A
- `TronaOre`: A
- `Tuff`: A
- `TundraSoil`: A
- `Tungsten`: A
- `TungstenOre`: A
- `TurquoiseOre`: A
- `UraniniteOre`: A
- `Uranium`: A
- `VanadiniteOre`: A
- `VerdantDraught`: A
- `VioletDraught`: A
- `VolcanicAsh`: A
- `WaterSurface`: A
- `WhiteClay`: A
- `WhitePlaster`: A
- `WhitePlastic`: A, rough
- `WhiteSand`: A
- `WhiteSandstone`: A
- `WillowBark`: A
- `WillowGrain`: A
- `WillowHeartwood`: A
- `WollastoniteOre`: A
- `Wool`: A
- `XenotimeOre`: A
- `Yarn`: A
- `YellowPlastic`: A, rough
- `Zinc`: A
- `ZincOre`: A
- `ZirconOre`: A

### `assets/textures/surface/standard/`

- `AbyssalOoze`: a, ao, h, n, spec
- `AgateOreOverlay`: a, ao, g, n, spec
- `AlexandriteOreOverlay`: a, ao, g, n, spec
- `AlkaliFlat`: a, ao, h, n, spec
- `Alluvium`: a, ao, h, n, spec
- `AlpineGrassSide`: a, ao, g, h, n, spec
- `AlpineGrassTop`: a, ao, g, h, n, spec
- `AmazoniteOreOverlay`: a, ao, g, n, spec
- `AmberOreOverlay`: a, ao, g, n, spec
- `AmethystCrystal`: a, ao, h, n, spec
- `AmethystOreOverlay`: a, ao, g, n, spec
- `Amphibolite`: a, ao, h, n, spec
- `Andesite`: a, ao, h, n, spec
- `Anorthosite`: a, ao, h, n, spec
- `AquamarineOreOverlay`: a, ao, g, n, spec
- `Aragonite`: a, ao, h, n, spec
- `Arkose`: a, ao, h, n, spec
- `ArsenopyriteOreOverlay`: a, ao, g, n, spec
- `AshSoil`: a, ao, h, n, spec
- `AshenGrassSide`: a, ao, g, h, n, spec
- `AshenGrassTop`: a, ao, g, h, n, spec
- `AzuriteOreOverlay`: a, ao, g, n, spec
- `BandedIron`: a, ao, h, n, spec
- `BandedSandstone`: a, ao, h, n, spec
- `BaryteOreOverlay`: a, ao, g, n, spec
- `Basalt`: a, ao, h, n, spec
- `BasaltScree`: a, ao, h, n, spec
- `BastnasiteOreOverlay`: a, ao, g, n, spec
- `BauxiteOreOverlay`: a, ao, g, n, spec
- `Beachrock`: a, ao, h, n, spec
- `BenitoiteOreOverlay`: a, ao, g, n, spec
- `Bentonite`: a, ao, h, n, spec
- `BentoniteLensesOverlay`: a, ao, g, n, spec
- `BerylOreOverlay`: a, ao, g, n, spec
- `BismuthiniteOreOverlay`: a, ao, g, n, spec
- `BlackEarth`: a, ao, h, n, spec
- `BlackGranite`: a, ao, h, n, spec
- `BlackGravel`: a, ao, h, n, spec
- `BlackMarble`: a, ao, h, n, spec
- `BlackMud`: a, ao, h, n, spec
- `BlackSand`: a, ao, h, n, spec
- `BlueClay`: a, ao, h, n, spec
- `BlueIce`: a, ao, h, n, spec
- `Bluestone`: a, ao, h, n, spec
- `BlushwoodPetalsTop`: a, ao, g, h, n, spec
- `BoraxOreOverlay`: a, ao, g, n, spec
- `BorniteOreOverlay`: a, ao, g, n, spec
- `BraggiteOreOverlay`: a, ao, g, n, spec
- `BrambleSide`: a, ao, g, h, n, spec
- `BrambleTop`: a, ao, g, h, n, spec
- `Breccia`: a, ao, h, n, spec
- `BromargyriteOreOverlay`: a, ao, g, n, spec
- `BrownSand`: a, ao, h, n, spec
- `CalaveriteOreOverlay`: a, ao, g, n, spec
- `CalcareousOoze`: a, ao, h, n, spec
- `Calcite`: a, ao, h, n, spec
- `Caliche`: a, ao, h, n, spec
- `CarnalliteOreOverlay`: a, ao, g, n, spec
- `CarnelianOreOverlay`: a, ao, g, n, spec
- `CarnotiteOreOverlay`: a, ao, g, n, spec
- `CelestineOreOverlay`: a, ao, g, n, spec
- `ChalcopyriteOreOverlay`: a, ao, g, n, spec
- `Chalk`: a, ao, h, n, spec
- `Chert`: a, ao, h, n, spec
- `ChromiteOreOverlay`: a, ao, g, n, spec
- `ChrysoberylOreOverlay`: a, ao, g, n, spec
- `ChrysocollaOreOverlay`: a, ao, g, n, spec
- `Cinders`: a, ao, h, n, spec
- `CinnabarOreOverlay`: a, ao, g, n, spec
- `CitrineOreOverlay`: a, ao, g, n, spec
- `ClausthaliteOreOverlay`: a, ao, g, n, spec
- `Clay`: a, ao, h, n, spec
- `Claystone`: a, ao, h, n, spec
- `CloverGrassSide`: a, ao, g, h, n, spec
- `CloverGrassTop`: a, ao, g, h, n, spec
- `CoalOreOverlay`: a, ao, g, n, spec
- `CoarseDirt`: a, ao, h, n, spec
- `CobaltOreOverlay`: a, ao, g, n, spec
- `Cobblestone`: a
- `ColemaniteOreOverlay`: a, ao, g, n, spec
- `ColumbiteOreOverlay`: a, ao, g, n, spec
- `Conglomerate`: a, ao, h, n, spec
- `CopperOreOverlay`: a, ao, g, n, spec
- `Coquina`: a, ao, h, n, spec
- `CoralRubble`: a, ao, h, n, spec
- `CoralSand`: a, ao, h, n, spec
- `CrackedClay`: a, ao, h, n, spec
- `CrackedEarth`: a, ao, h, n, spec
- `CryoliteOreOverlay`: a, ao, g, n, spec
- `CushionMossSide`: a, ao, g, h, n, spec
- `CushionMossTop`: a, ao, g, h, n, spec
- `Dacite`: a, ao, h, n, spec
- `DarkLimestone`: a, ao, h, n, spec
- `DarkMoonDust`: a, ao, h, n, spec
- `DarkTimber`: a
- `Diabase`: a, ao, h, n, spec
- `DiamondOreOverlay`: a, ao, g, n, spec
- `Diatomite`: a, ao, h, n, spec
- `DioptaseOreOverlay`: a, ao, g, n, spec
- `Diorite`: a, ao, h, n, spec
- `Dirt`: a
- `Dolomite`: a, ao, h, n, spec
- `Dripstone`: a, ao, h, n, spec
- `DryGrassSide`: a, ao, g, h, n, spec
- `DryGrassTop`: a, ao, g, h, n, spec
- `DryIceSnow`: a, ao, h, n, spec
- `DuneGrassSide`: a, ao, g, h, n, spec
- `DuneGrassTop`: a, ao, g, h, n, spec
- `Eclogite`: a, ao, h, n, spec
- `EmeraldOreOverlay`: a, ao, g, n, spec
- `FernSide`: a, ao, g, h, n, spec
- `FernTop`: a, ao, g, h, n, spec
- `Fieldstone`: a, ao, h, n, spec
- `Flagstone`: a
- `Flint`: a, ao, h, n, spec
- `FlintGravel`: a, ao, h, n, spec
- `FlintNodulesOverlay`: a, ao, g, n, spec
- `Flowstone`: a, ao, h, n, spec
- `FluoriteOreOverlay`: a, ao, g, n, spec
- `ForestLitterTop`: a, ao, g, h, n, spec
- `FossilLimestone`: a, ao, h, n, spec
- `Gabbro`: a, ao, h, n, spec
- `GalenaOreOverlay`: a, ao, g, n, spec
- `GalliteOreOverlay`: a, ao, g, n, spec
- `GarnetOreOverlay`: a, ao, g, n, spec
- `GarnetSand`: a, ao, h, n, spec
- `GermaniteOreOverlay`: a, ao, g, n, spec
- `Geyserite`: a, ao, h, n, spec
- `GlacialTill`: a, ao, h, n, spec
- `Gneiss`: a, ao, h, n, spec
- `GoldOreOverlay`: a, ao, g, n, spec
- `GoldenGrassSide`: a, ao, g, h, n, spec
- `GoldenGrassTop`: a, ao, g, h, n, spec
- `GoldenSand`: a, ao, h, n, spec
- `GoldenSandstone`: a, ao, h, n, spec
- `Granite`: a, ao, h, n, spec
- `GraniteScree`: a, ao, h, n, spec
- `GraphiteOreOverlay`: a, ao, g, n, spec
- `Gravel`: a, ao, h, n, spec
- `GreenMarble`: a, ao, h, n, spec
- `GreenMossSide`: a, ao, g, h, n, spec
- `GreenMossTop`: a, ao, g, h, n, spec
- `GreenSlate`: a, ao, h, n, spec
- `GreenockiteOreOverlay`: a, ao, g, n, spec
- `Greenstone`: a, ao, h, n, spec
- `GreyClay`: a, ao, h, n, spec
- `GreyMud`: a, ao, h, n, spec
- `GreySand`: a, ao, h, n, spec
- `Greywacke`: a, ao, h, n, spec
- `Guano`: a, ao, h, n, spec
- `GypsumRock`: a, ao, h, n, spec
- `GypsumRosesOverlay`: a, ao, g, n, spec
- `Halite`: a, ao, h, n, spec
- `Hardpan`: a, ao, h, n, spec
- `HeatherSide`: a, ao, g, h, n, spec
- `HeatherTop`: a, ao, g, h, n, spec
- `HematiteOreOverlay`: a, ao, g, n, spec
- `Hornfels`: a, ao, h, n, spec
- `Humus`: a, ao, h, n, spec
- `Ice`: a, ao, h, n, spec
- `IlmeniteOreOverlay`: a, ao, g, n, spec
- `IoliteOreOverlay`: a, ao, g, n, spec
- `IronOreOverlay`: a, ao, g, n, spec
- `Ironstone`: a, ao, h, n, spec
- `JadeOreOverlay`: a, ao, g, n, spec
- `Jasper`: a, ao, h, n, spec
- `Jet`: a, ao, h, n, spec
- `JetOverlay`: a, ao, g, n, spec
- `JungleGrassSide`: a, ao, g, h, n, spec
- `JungleGrassTop`: a, ao, g, h, n, spec
- `Kimberlite`: a, ao, h, n, spec
- `Komatiite`: a, ao, h, n, spec
- `KunziteOreOverlay`: a, ao, g, n, spec
- `KyaniteOreOverlay`: a, ao, g, n, spec
- `LabradoriteOreOverlay`: a, ao, g, n, spec
- `LapisOreOverlay`: a, ao, g, n, spec
- `LarimarOreOverlay`: a, ao, g, n, spec
- `Laterite`: a, ao, h, n, spec
- `LauriteOreOverlay`: a, ao, g, n, spec
- `LautariteOreOverlay`: a, ao, g, n, spec
- `LeadOreOverlay`: a, ao, g, n, spec
- `LeadedWindow`: a
- `LeafLitter`: a, ao, h, n, spec
- `LepidoliteOreOverlay`: a, ao, g, n, spec
- `LichenSide`: a, ao, g, h, n, spec
- `LichenTop`: a, ao, g, h, n, spec
- `Limestone`: a, ao, h, n, spec
- `LimestoneScree`: a, ao, h, n, spec
- `LimoniteOreOverlay`: a, ao, g, n, spec
- `Loam`: a, ao, h, n, spec
- `Loess`: a, ao, h, n, spec
- `LoranditeOreOverlay`: a, ao, g, n, spec
- `MagnesiteOreOverlay`: a, ao, g, n, spec
- `MagnetiteOreOverlay`: a, ao, g, n, spec
- `MalachiteOreOverlay`: a, ao, g, n, spec
- `ManganeseOreOverlay`: a, ao, g, n, spec
- `MangroveLitterTop`: a, ao, g, h, n, spec
- `MangroveMud`: a, ao, h, n, spec
- `Marble`: a, ao, h, n, spec
- `Marl`: a, ao, h, n, spec
- `MarshGrassSide`: a, ao, g, h, n, spec
- `MarshGrassTop`: a, ao, g, h, n, spec
- `MeadowGrassSide`: a, ao, g, h, n, spec
- `MeadowGrassTop`: a, ao, g, h, n, spec
- `MetallicHydrogen`: a, ao, h, n, spec
- `MicaOreOverlay`: a, ao, g, n, spec
- `Migmatite`: a, ao, h, n, spec
- `MolybdeniteOreOverlay`: a, ao, g, n, spec
- `MonaziteOreOverlay`: a, ao, g, n, spec
- `MoonlitGrassSide`: a, ao, g, h, n, spec
- `MoonlitGrassTop`: a, ao, g, h, n, spec
- `MoonDust`: a, ao, h, n, spec
- `Moonmilk`: a, ao, h, n, spec
- `MoonstoneOreOverlay`: a, ao, g, n, spec
- `MorganiteOreOverlay`: a, ao, g, n, spec
- `Mud`: a, ao, h, n, spec
- `MuddySand`: a, ao, h, n, spec
- `Mudstone`: a, ao, h, n, spec
- `MycelialEarth`: a, ao, h, n, spec
- `NickelOreOverlay`: a, ao, g, n, spec
- `NitratineOreOverlay`: a, ao, g, n, spec
- `NitrogenSnow`: a, ao, h, n, spec
- `NoduleBed`: a, ao, h, n, spec
- `OakPlanks`: a
- `Obsidian`: a, ao, h, n, spec
- `ObsidianShardsOverlay`: a, ao, g, n, spec
- `OchreEarth`: a, ao, h, n, spec
- `OchreSand`: a, ao, h, n, spec
- `OilShale`: a, ao, h, n, spec
- `OilShaleSeamsOverlay`: a, ao, g, n, spec
- `OlivineSand`: a, ao, h, n, spec
- `OnyxOreOverlay`: a, ao, g, n, spec
- `Oolite`: a, ao, h, n, spec
- `OpalOreOverlay`: a, ao, g, n, spec
- `OrpimentOreOverlay`: a, ao, g, n, spec
- `OsmiridiumOreOverlay`: a, ao, g, n, spec
- `PackedDirt`: a
- `PeaGravel`: a, ao, h, n, spec
- `Peat`: a, ao, h, n, spec
- `Pebbles`: a, ao, h, n, spec
- `PebblesOverlay`: a, ao, g, n, spec
- `Pegmatite`: a, ao, h, n, spec
- `PelagicClay`: a, ao, h, n, spec
- `PeridotOreOverlay`: a, ao, g, n, spec
- `Peridotite`: a, ao, h, n, spec
- `PetrifiedWood`: a, ao, h, n, spec
- `PhosphateOreOverlay`: a, ao, g, n, spec
- `Phyllite`: a, ao, h, n, spec
- `PillowBasalt`: a, ao, h, n, spec
- `PineLitterTop`: a, ao, g, h, n, spec
- `PineNeedles`: a, ao, h, n, spec
- `PinkGranite`: a, ao, h, n, spec
- `PinkMarble`: a, ao, h, n, spec
- `PinkSand`: a, ao, h, n, spec
- `PlatinumOreOverlay`: a, ao, g, n, spec
- `PlayaCrust`: a, ao, h, n, spec
- `Podzol`: a, ao, h, n, spec
- `PolluciteOreOverlay`: a, ao, g, n, spec
- `Porphyry`: a, ao, h, n, spec
- `Pumice`: a, ao, h, n, spec
- `PurpleSlate`: a, ao, h, n, spec
- `PyriteOreOverlay`: a, ao, g, n, spec
- `PyrochloreOreOverlay`: a, ao, g, n, spec
- `QuartzCrystal`: a, ao, h, n, spec
- `QuartzOreOverlay`: a, ao, g, n, spec
- `QuartzSand`: a, ao, h, n, spec
- `Quartzite`: a, ao, h, n, spec
- `RealgarOreOverlay`: a, ao, g, n, spec
- `RedClay`: a, ao, h, n, spec
- `RedEarth`: a, ao, h, n, spec
- `RedGranite`: a, ao, h, n, spec
- `RedGravel`: a, ao, h, n, spec
- `RedMud`: a, ao, h, n, spec
- `RedRoofTile`: a
- `RedSand`: a, ao, h, n, spec
- `RedSandstone`: a, ao, h, n, spec
- `ReedBedSide`: a, ao, g, h, n, spec
- `ReedBedTop`: a, ao, g, h, n, spec
- `ReefRock`: a, ao, h, n, spec
- `RhodochrositeOreOverlay`: a, ao, g, n, spec
- `RhodoniteOreOverlay`: a, ao, g, n, spec
- `Rhyolite`: a, ao, h, n, spec
- `RockSalt`: a, ao, h, n, spec
- `RockyDirt`: a, ao, h, n, spec
- `RootedEarth`: a, ao, h, n, spec
- `RootletsOverlay`: a, ao, g, n, spec
- `RootsOverlay`: a, ao, g, n, spec
- `RoquesiteOreOverlay`: a, ao, g, n, spec
- `RoseQuartzOreOverlay`: a, ao, g, n, spec
- `RubyOreOverlay`: a, ao, g, n, spec
- `RutileOreOverlay`: a, ao, g, n, spec
- `SaltCrust`: a, ao, h, n, spec
- `SaltmarshGrassSide`: a, ao, g, h, n, spec
- `SaltmarshGrassTop`: a, ao, g, h, n, spec
- `SaltpeterOreOverlay`: a, ao, g, n, spec
- `Sand`: a
- `Sandstone`: a, ao, h, n, spec
- `SandstoneScree`: a, ao, h, n, spec
- `SandyLoam`: a, ao, h, n, spec
- `SapphireOreOverlay`: a, ao, g, n, spec
- `SavannaGrassSide`: a, ao, g, h, n, spec
- `SavannaGrassTop`: a, ao, g, h, n, spec
- `Schist`: a, ao, h, n, spec
- `Scoria`: a, ao, h, n, spec
- `Scree`: a, ao, h, n, spec
- `SeagrassSide`: a, ao, g, h, n, spec
- `SeagrassTop`: a, ao, g, h, n, spec
- `Selenite`: a, ao, h, n, spec
- `Serpentinite`: a, ao, h, n, spec
- `ShadowMossSide`: a, ao, g, h, n, spec
- `ShadowMossTop`: a, ao, g, h, n, spec
- `Shale`: a, ao, h, n, spec
- `ShellSand`: a, ao, h, n, spec
- `Shingle`: a, ao, h, n, spec
- `SideriteOreOverlay`: a, ao, g, n, spec
- `Silt`: a, ao, h, n, spec
- `Siltstone`: a, ao, h, n, spec
- `SilverOreOverlay`: a, ao, g, n, spec
- `Slate`: a, ao, h, n, spec
- `SlateScree`: a, ao, h, n, spec
- `SmokyQuartzOreOverlay`: a, ao, g, n, spec
- `Snow`: a, ao, h, n, spec
- `Soapstone`: a, ao, h, n, spec
- `SodaliteOreOverlay`: a, ao, g, n, spec
- `SperryliteOreOverlay`: a, ao, g, n, spec
- `SphaleriteOreOverlay`: a, ao, g, n, spec
- `SpinelOreOverlay`: a, ao, g, n, spec
- `SpodumeneOreOverlay`: a, ao, g, n, spec
- `SteppeGrassSide`: a, ao, g, h, n, spec
- `SteppeGrassTop`: a, ao, g, h, n, spec
- `StibniteOreOverlay`: a, ao, g, n, spec
- `Stone`: a
- `StoneBrick`: a
- `StonesOverlay`: a, ao, g, n, spec
- `SulfideRock`: a, ao, h, n, spec
- `SulfurCrust`: a, ao, h, n, spec
- `SulfurOreOverlay`: a, ao, g, n, spec
- `SunstoneOreOverlay`: a, ao, g, n, spec
- `SuperionicIce`: a, ao, h, n, spec
- `SwampMuck`: a, ao, h, n, spec
- `Syenite`: a, ao, h, n, spec
- `SylviteOreOverlay`: a, ao, g, n, spec
- `TantaliteOreOverlay`: a, ao, g, n, spec
- `TanzaniteOreOverlay`: a, ao, g, n, spec
- `Thatch`: a
- `ThorianiteOreOverlay`: a, ao, g, n, spec
- `ThortveititeOreOverlay`: a, ao, g, n, spec
- `TigerEyeOreOverlay`: a, ao, g, n, spec
- `TinOreOverlay`: a, ao, g, n, spec
- `TitaniumOreOverlay`: a, ao, g, n, spec
- `TopazOreOverlay`: a, ao, g, n, spec
- `TourmalineOreOverlay`: a, ao, g, n, spec
- `Travertine`: a, ao, h, n, spec
- `TronaOreOverlay`: a, ao, g, n, spec
- `Tuff`: a, ao, h, n, spec
- `TundraGrassSide`: a, ao, g, h, n, spec
- `TundraGrassTop`: a, ao, g, h, n, spec
- `TundraSoil`: a, ao, h, n, spec
- `TungstenOreOverlay`: a, ao, g, n, spec
- `TurquoiseOreOverlay`: a, ao, g, n, spec
- `UraniniteOreOverlay`: a, ao, g, n, spec
- `VanadiniteOreOverlay`: a, ao, g, n, spec
- `VolcanicAsh`: a, ao, h, n, spec
- `WhiteClay`: a, ao, h, n, spec
- `WhitePlaster`: a
- `WhiteSand`: a, ao, h, n, spec
- `WhiteSandstone`: a, ao, h, n, spec
- `WildflowerMeadowSide`: a, ao, g, h, n, spec
- `WildflowerMeadowTop`: a, ao, g, h, n, spec
- `WollastoniteOreOverlay`: a, ao, g, n, spec
- `XenotimeOreOverlay`: a, ao, g, n, spec
- `ZincOreOverlay`: a, ao, g, n, spec
- `ZirconOreOverlay`: a, ao, g, n, spec

### `assets/planets/`

One folder a planet, `Jupiter`, `Luna`, `Mars`, `Mercury`, `Neptune`, `Pluto`, `Saturn`, `TerraArcana`, `Uranus` and
`Venus`, each holding `Map_1` to `Map_6` and `Overview`, and all but `Jupiter` and `Saturn` also `Height_1` to `Height_6`.
`TerraArcana`'s are the former `assets/worlds/TerraArcana` and `TerraArcana_Height` cut into their six faces.

## Shaders (268 files)

### `assets/shaders/characters/includes/`

`CharacterAppearance.glsl`, `CharacterCloth.glsl`, `CharacterHair.glsl`, `CharacterHidden.glsl`,
`CharacterMaterial.glsl`, `CharacterNormal.glsl`, `CharacterSevered.glsl`, `CharacterShading.glsl`,
`CharacterSurface.glsl`, `CharacterZone.glsl`

### `assets/shaders/characters/shading/`

`EyeShading.glsl`, `FlatShading.glsl`, `HairShading.glsl`, `LayerShading.glsl`, `MouthShading.glsl`,
`SkinShading.glsl`, `TintShading.glsl`

### `assets/shaders/characters/standard/`

`StandardCharacterShader.fsh`, `StandardCharacterShader.vsh`

### `assets/shaders/debug/`

`DebugCameraOrientationBaseShader.fsh`, `DebugCameraOrientationHUDShader.fsh`, `DebugUVShader.fsh`,
`DebugUVShader.vsh`

### `assets/shaders/editor/charactereditor/`

`CharacterMeshOverlayShader.vsh`

### `assets/shaders/editor/characterview/`

`CharacterViewCharacterShader.fsh`, `CharacterViewMarkerShader.vsh`

### `assets/shaders/editor/includes/`

`BrushTip.glsl`, `CanvasBackdrop.glsl`, `GlobeView.glsl`, `MarkerShape.glsl`, `OverlayLine.glsl`, `StarBackdrop.glsl`,
`ViewerLight.glsl`, `WorldMapKingdom.glsl`, `WorldMapOverlay.glsl`

### `assets/shaders/editor/itemeditor/`

`ItemEditorCursorShader.vsh`, `ItemEditorGridShader.fsh`, `ItemEditorGridShader.vsh`, `ItemEditorModelShader.fsh`,
`ItemEditorModelShader.vsh`, `ItemEditorStampShader.vsh`

### `assets/shaders/editor/placementicon/`

`PlacementIconShader.fsh`

### `assets/shaders/editor/recorder/`

`TransitionShader.fsh`

### `assets/shaders/editor/materialviewer/`

`MaterialViewerShader.fsh`, `MaterialViewerShader.vsh`

### `assets/shaders/editor/shipviewer/`

`ShipViewerPaintedShader.fsh`, `ShipViewerShader.fsh`

### `assets/shaders/editor/treeimpostor/`

`TreeImpostorBake.glsl`, `TreeImpostorBakeBarkShader.fsh`, `TreeImpostorBakeBarkShader.vsh`,
`TreeImpostorBakeLeafShader.fsh`, `TreeImpostorBakeLeafShader.vsh`

### `assets/shaders/editor/treeviewer/`

`TreeViewerBarkShader.fsh`, `TreeViewerImpostorShader.fsh`, `TreeViewerImpostorShader.vsh`, `TreeViewerLeafShader.fsh`

### `assets/shaders/editor/imageeditor/`

`ImageEditorShader.fsh`

### `assets/shaders/editor/uveditor/`

`UVEditorBackgroundShader.fsh`, `UVEditorBackgroundShader.vsh`, `UVEditorOverlayShader.vsh`

### `assets/shaders/editor/worldeditor/`

`WorldEditorBrushShader.fsh`, `WorldEditorGlobeShader.fsh`, `WorldEditorHeightShader.fsh`

### `assets/shaders/editor/globespace/`

`GlobeSpaceShader.fsh`

### `assets/shaders/editor/starmap/`

`StarMapShader.fsh`

### `assets/shaders/editor/worldmap/`

`WorldMapGlobeTileShader.fsh`, `WorldMapMarkerShader.fsh`, `WorldMapMarkerShader.vsh`, `WorldMapTileShader.fsh`

### `assets/shaders/fonts/standard/`

`StandardFontShader.fsh`, `StandardFontShader.vsh`

### `assets/shaders/includes/`

`Angles.glsl`, `CameraData.glsl`, `CelestialData.glsl`, `ContentData.glsl`,
`CoveringData.glsl`, `FaceDirection.glsl`, `GBufferData.glsl`, `GBufferNormal.glsl`, `GBufferSurface.glsl`,
`GlobeFace.glsl`, `GridCoordinateData.glsl`, `ItemRotationData.glsl`, `Luma.glsl`, `MacroCoverageData.glsl`,
`MacroCoverageUtility.glsl`, `MacroWaterData.glsl`, `MaterialSpecular.glsl`, `MoonLightData.glsl`,
`NaturalNoiseData.glsl`, `NoiseUtility.glsl`, `OceanData.glsl`, `OrderedDither.glsl`, `OrthoData.glsl`,
`PackedColor.glsl`, `PlanetRing.glsl`, `PlayerPositionData.glsl`, `PostProcessData.glsl`, `PrecipitationData.glsl`,
`QuadRecord.glsl`, `RotatedGrid.glsl`, `ScreenPass.glsl`, `SettingsData.glsl`, `SkyColorData.glsl`, `SliceData.glsl`,
`SnowData.glsl`, `SnowDust.glsl`, `SnowLook.glsl`, `SnowPack.glsl`, `SpaceData.glsl`, `SpaceFade.glsl`,
`SpaceGlobes.glsl`, `SunLightData.glsl`, `TileTextures.glsl`, `TimeData.glsl`, `WeatherMapData.glsl`, `WeatherMapUtility.glsl`,
`WindData.glsl`, `WorldCurvature.glsl`, `WorldShapeData.glsl`

### `assets/shaders/items/equipment/`

`EquipmentItemShader.fsh`, `EquipmentItemShader.vsh`, `HeatedItemShader.fsh`

### `assets/shaders/items/includes/`

`BlockAlbedo.glsl`, `BlockRepeat.glsl`, `ItemSurface.glsl`, `PaintedAlbedo.glsl`, `PaintedFacing.glsl`,
`PaintedNormal.glsl`

### `assets/shaders/items/inventory/`

`InventoryItemShader.fsh`, `InventoryItemShader.vsh`

### `assets/shaders/items/painted/`

`EquipmentPaintedItemShader.fsh`, `EquipmentPaintedItemShader.vsh`, `InventoryPaintedItemShader.fsh`,
`InventoryPaintedItemShader.vsh`, `StandardPaintedItemShader.fsh`, `StandardPaintedItemShader.vsh`,
`VehiclePaintedItemShader.fsh`, `VehiclePaintedItemShader.vsh`

### `assets/shaders/items/standard/`

`StandardItemShader.fsh`, `StandardItemShader.vsh`

### `assets/shaders/items/tierframe/`

`TierFrameShader.fsh`, `TierFrameShader.vsh`

### `assets/shaders/items/vehicle/`

`VehicleItemShader.fsh`, `VehicleItemShader.vsh`

### `assets/shaders/liquid/`

`MacroWaterShader.fsh`, `MacroWaterShader.vsh`, `UnderwaterShader.fsh`, `WaterShader.fsh`, `WaterShader.tcs`,
`WaterShader.tes`, `WaterShader.vsh`

### `assets/shaders/liquid/includes/`

`OceanSurface.glsl`, `OceanTessellation.glsl`, `WaterLight.glsl`, `WaterReflection.glsl`, `WaterSceneData.glsl`,
`WaterShading.glsl`

### `assets/shaders/menus/book/`

`BookSpreadShader.arpg`, `BookSpreadShader.fsh`, `BookSpreadShader.vsh`

### `assets/shaders/particles/bubble/`

`BubbleShader.fsh`, `BubbleShader.vsh`

### `assets/shaders/particles/includes/`

`ParticleScene.glsl`

### `assets/shaders/particles/leaf/`

`LeafShader.fsh`, `LeafShader.vsh`

### `assets/shaders/particles/puff/`

`PuffShader.fsh`, `PuffShader.vsh`

### `assets/shaders/particles/waterfallspray/`

`WaterfallSprayShader.fsh`, `WaterfallSprayShader.vsh`

### `assets/shaders/particles/windline/`

`WindLineShader.fsh`, `WindLineShader.vsh`

### `assets/shaders/placement/`

`PlacementShader.fsh`, `PlacementShader.vsh`

### `assets/shaders/postprocessing/effects/`

`PostBlurShader.fsh`, `PostCompositeShader.fsh`, `PostPrefilterShader.fsh`

### `assets/shaders/postprocessing/effects/includes/`

`PostAntiAliasing.glsl`, `PostBlurRadius.glsl`, `PostFocus.glsl`

### `assets/shaders/postprocessing/includes/`

`InverseDistance.glsl`, `ViewPosReconstruct.glsl`

### `assets/shaders/postprocessing/lighting/`

`LightingShader.fsh`

### `assets/shaders/postprocessing/lighting/includes/`

`AtmosphericFog.glsl`, `Outline.glsl`, `PaintedLighting.glsl`, `SkyReflection.glsl`, `ToonLighting.glsl`

### `assets/shaders/postprocessing/ssao/`

`SSAOData.glsl`, `SSAOOcclusion.glsl`, `SSAOShader.fsh`

### `assets/shaders/shipwright/`

`ShipwrightPaperShader.fsh`

### `assets/shaders/sky/squint/`

`SquintShader.fsh`

### `assets/shaders/sky/standard/`

`StandardSkyShader.fsh`, `StandardSkyShader.vsh`

### `assets/shaders/sky/util/`

`SkyBodies.glsl`, `SkyColor.glsl`, `SkyComets.glsl`, `SkyGas.glsl`, `SkyMoon.glsl`, `SkyNoise.glsl`,
`SkyPlanets.glsl`, `SkyRing.glsl`, `SkyStars.glsl`, `SkySun.glsl`, `SkySunVisibility.glsl`, `StarField.glsl`

### `assets/shaders/sprites/standard/`

`StandardSpriteShader.fsh`, `StandardSpriteShader.vsh`

### `assets/shaders/surface/includes/`

`Bevel.glsl`, `CloudShadow.glsl`, `ColumnCode.glsl`, `Content.glsl`, `Coverage.glsl`, `FaceGradient.glsl`,
`HeightDisplacement.glsl`, `MacroGround.glsl`, `MacroPaint.glsl`, `NearTerrainNoise.glsl`, `Normal.glsl`,
`PatchCulling.glsl`, `SnowGround.glsl`, `SnowSurface.glsl`, `SnowTrail.glsl`, `SurfaceTessellationTier.glsl`,
`SurfaceTierFlat.glsl`, `SurfaceTierFull.glsl`, `TiledSampling.glsl`

### `assets/shaders/surface/macro/`

`MacroTerrainShader.fsh`, `MacroTerrainShader.vsh`

### `assets/shaders/surface/standard/`

`StandardSurfaceShader.fsh`, `StandardSurfaceShader.tcs`, `StandardSurfaceShader.tes`, `StandardSurfaceShader.vsh`

### `assets/shaders/thermal/`

`ThermalShader.fsh`

### `assets/shaders/trees/bark/`

`TreeBarkFallingShader.fsh`, `TreeBarkFallingShader.vsh`, `TreeBarkShader.fsh`, `TreeBarkShader.vsh`

### `assets/shaders/trees/impostor/`

`TreeImpostorShader.fsh`, `TreeImpostorShader.vsh`

### `assets/shaders/trees/includes/`

`TreeBark.glsl`, `TreeBarkShading.glsl`, `TreeFade.glsl`, `TreeFar.glsl`, `TreeImpostor.glsl`, `TreeImpostorFade.glsl`,
`TreeLeaf.glsl`, `TreeLeafSprig.glsl`, `TreeShading.glsl`

### `assets/shaders/trees/leaf/`

`TreeLeafFallingShader.fsh`, `TreeLeafFallingShader.vsh`, `TreeLeafShader.fsh`, `TreeLeafShader.vsh`

### `assets/shaders/util/`

`BlitShader.fsh`, `BlitShader.vsh`, `PlanarPassShader.vsh`, `ScreenPassShader.vsh`, `UniformColorShader.fsh`,
`VertexColorShader.fsh`, `ViewRectShader.vsh`

### `assets/shaders/vehicles/shield/`

`ShieldShader.fsh`, `ShieldShader.vsh`

### `assets/shaders/vitality/`

`VitalityShader.fsh`

### `assets/shaders/weather/includes/`

`CloudComposite.glsl`, `CloudDome.glsl`, `CloudMarch.glsl`, `CloudRain.glsl`, `CloudVisual.glsl`

### `assets/shaders/weather/precipitation/`

`PrecipitationShader.fsh`

### `assets/shaders/weather/standard/`

`WeatherShader.fsh`

## Sounds (187 files)

Audio the sound pipeline loads from `assets/sounds/`, each beside its companion `.arpg` (listed under Data Files).
Every sound is Ogg Vorbis. Sounds imported from `.claude/catalogue/` are the owner's library and are not listed.

### `assets/sounds/ambience/`

`Birds.ogg`, `Crickets.ogg`, `Ocean.ogg`

### `assets/sounds/blocks/dirt/`

`Break_A.ogg`, `Break_B.ogg`, `Break_C.ogg`, `Dig_A.ogg`, `Dig_B.ogg`, `Dig_C.ogg`, `Place_A.ogg`, `Place_B.ogg`,
`Place_C.ogg`

### `assets/sounds/blocks/glass/`

`Break_A.ogg`, `Break_B.ogg`, `Break_C.ogg`, `Dig_A.ogg`, `Dig_B.ogg`, `Dig_C.ogg`, `Place_A.ogg`, `Place_B.ogg`,
`Place_C.ogg`

### `assets/sounds/blocks/leaves/`

`Break_A.ogg`, `Break_B.ogg`, `Break_C.ogg`, `Dig_A.ogg`, `Dig_B.ogg`, `Dig_C.ogg`, `Place_A.ogg`, `Place_B.ogg`,
`Place_C.ogg`

### `assets/sounds/blocks/snow/`

`Break_A.ogg`, `Break_B.ogg`, `Break_C.ogg`, `Dig_A.ogg`, `Dig_B.ogg`, `Dig_C.ogg`, `Place_A.ogg`, `Place_B.ogg`,
`Place_C.ogg`

### `assets/sounds/blocks/stone/`

`Break_A.ogg`, `Break_B.ogg`, `Break_C.ogg`, `Dig_A.ogg`, `Dig_B.ogg`, `Dig_C.ogg`, `Place_A.ogg`, `Place_B.ogg`,
`Place_C.ogg`

### `assets/sounds/blocks/wood/`

`Break_A.ogg`, `Break_B.ogg`, `Break_C.ogg`, `Dig_A.ogg`, `Dig_B.ogg`, `Dig_C.ogg`, `Place_A.ogg`, `Place_B.ogg`,
`Place_C.ogg`

### `assets/sounds/combat/`

`Death.ogg`, `HitFlesh_A.ogg`, `HitFlesh_B.ogg`, `HitFlesh_C.ogg`, `HitWood_A.ogg`, `HitWood_B.ogg`, `HitWood_C.ogg`,
`Swing_A.ogg`, `Swing_B.ogg`, `Swing_C.ogg`, `SwingHeavy_A.ogg`, `SwingHeavy_B.ogg`, `SwingHeavy_C.ogg`, `Throw_A.ogg`,
`Throw_B.ogg`, `Throw_C.ogg`

### `assets/sounds/crafting/`

`Crush.ogg`, `Knead.ogg`, `Press.ogg`, `Pump.ogg`, `Set.ogg`, `Simmer.ogg`, `Snip.ogg`, `Solder.ogg`, `Stitch.ogg`,
`Weave.ogg`

### `assets/sounds/footsteps/dirt/`

`Dirt_A.ogg`, `Dirt_B.ogg`, `Dirt_C.ogg`, `Dirt_D.ogg`

### `assets/sounds/footsteps/grass/`

`Grass_A.ogg`, `Grass_B.ogg`, `Grass_C.ogg`, `Grass_D.ogg`

### `assets/sounds/footsteps/gravel/`

`Gravel_A.ogg`, `Gravel_B.ogg`, `Gravel_C.ogg`, `Gravel_D.ogg`

### `assets/sounds/footsteps/leaves/`

`Leaves_A.ogg`, `Leaves_B.ogg`, `Leaves_C.ogg`, `Leaves_D.ogg`

### `assets/sounds/footsteps/sand/`

`Sand_A.ogg`, `Sand_B.ogg`, `Sand_C.ogg`, `Sand_D.ogg`

### `assets/sounds/footsteps/snow/`

`Snow_A.ogg`, `Snow_B.ogg`, `Snow_C.ogg`, `Snow_D.ogg`

### `assets/sounds/footsteps/stone/`

`Stone_A.ogg`, `Stone_B.ogg`, `Stone_C.ogg`, `Stone_D.ogg`

### `assets/sounds/footsteps/water/`

`Water_A.ogg`, `Water_B.ogg`, `Water_C.ogg`, `Water_D.ogg`

### `assets/sounds/footsteps/wood/`

`Wood_A.ogg`, `Wood_B.ogg`, `Wood_C.ogg`, `Wood_D.ogg`

### `assets/sounds/furnishings/`

`ChestClose.ogg`, `ChestOpen.ogg`

### `assets/sounds/interface/`

`Click.ogg`, `Close.ogg`, `Error.ogg`

### `assets/sounds/items/`

`BagClose.ogg`, `BagOpen.ogg`, `Breathe.ogg`, `Drink.ogg`, `Drop_A.ogg`, `Drop_B.ogg`, `Eat.ogg`, `EquipMetal_A.ogg`,
`EquipMetal_B.ogg`, `Equip_A.ogg`, `Equip_B.ogg`, `Pickup_A.ogg`, `Pickup_B.ogg`, `Scooped.ogg`

### `assets/sounds/movement/`

`Jump_A.ogg`, `Jump_B.ogg`, `Land_A.ogg`, `Land_B.ogg`, `LandHard_A.ogg`, `LandHard_B.ogg`

### `assets/sounds/music/`

`Day.ogg`, `MainMenu.ogg`, `Night.ogg`

### `assets/sounds/progression/`

`LevelUp.ogg`, `Profession.ogg`, `Skill.ogg`

### `assets/sounds/trees/`

`Chop_A.ogg`, `Chop_B.ogg`, `Chop_C.ogg`, `Fall.ogg`, `Land.ogg`

### `assets/sounds/vehicles/ship/`

`Anchor.ogg`, `HullCreak.ogg`, `HullImpact_A.ogg`, `HullImpact_B.ogg`, `Rudder_A.ogg`, `Rudder_B.ogg`, `SailLuff.ogg`

### `assets/sounds/vitality/`

`Defeat.ogg`, `Heartbeat.ogg`

### `assets/sounds/water/`

`Splash_A.ogg`, `Splash_B.ogg`, `Splash_C.ogg`, `SplashBig_A.ogg`, `SplashBig_B.ogg`, `SplashBig_C.ogg`,
`SwimStroke_A.ogg`, `SwimStroke_B.ogg`, `SwimStroke_C.ogg`, `Underwater.ogg`

### `assets/sounds/weapons/`

`Fizzle.ogg`, `Load.ogg`, `Prime.ogg`

### `assets/sounds/weather/`

`Rain.ogg`, `RainHeavy.ogg`, `Thunder_A.ogg`, `Thunder_B.ogg`, `Thunder_C.ogg`, `ThunderFar_A.ogg`, `ThunderFar_B.ogg`,
`ThunderFar_C.ogg`, `Wind.ogg`, `WindStrong.ogg`

## Data Files (6192 files)

Sealed `.arpg` content: definitions, meshes, animations, menus, schemas and the companions beside PNGs.

### `assets/aspects/`

`Aspects.arpg`

### `assets/awaylives/`

`Arid.arpg`, `Frozen.arpg`, `OpenWater.arpg`, `Temperate.arpg`, `Volcanic.arpg`

### `assets/atoms/`

`Atoms.arpg`

### `assets/bakedtextures/`

Every file below `tiles/`, `tier128/`, `tier256/` and `tier512/` (2560 files: one definition per tile and one file
per tier it fills, 1071 tiles across `characters/standard/`, `designs/`, `items/parts/`, `items/standard/` and
`surface/standard/`),
generated by the texture bake from the images under `assets/textures/`. Each baked tile follows its source images:
once the owner's images replace a tile's and it is baked again, its baked files are the owner's too.

### `assets/animations/item/`

`ItemIdle.arpg`

### `assets/activities/`

`Attend.arpg`, `BreakStone.arpg`, `ChopWood.arpg`, `CollectPieces.arpg`, `Cook.arpg`, `CutThatch.arpg`, `Deathbed.arpg`,
`Dig.arpg`, `DigClay.arpg`, `Drink.arpg`, `FellTimber.arpg`, `FetchMaterials.arpg`, `FetchWater.arpg`, `Gather.arpg`,
`HawkWares.arpg`, `HireMender.arpg`, `KeepShop.arpg`, `Linger.arpg`, `MendBuilding.arpg`, `Play.arpg`, `PlayMusic.arpg`,
`PlayWithToy.arpg`, `Potter.arpg`, `Read.arpg`, `RestByWay.arpg`, `SitAtHome.arpg`, `Sleep.arpg`,
`SleepWithParents.arpg`, `Study.arpg`, `Sweep.arpg`, `Teach.arpg`, `Tidy.arpg`, `Toil.arpg`, `Work.arpg`, `Write.arpg`

### `assets/animations/humanoid/`

`HumanoidAim.arpg`, `HumanoidAttackOverhead.arpg`, `HumanoidAttackRising.arpg`, `HumanoidAttackSlashLeft.arpg`,
`HumanoidAttackSlashRight.arpg`, `HumanoidAttackThrust.arpg`, `HumanoidBlock.arpg`, `HumanoidChop.arpg`,
`HumanoidClamber.arpg`, `HumanoidDive.arpg`, `HumanoidFall.arpg`, `HumanoidFistGuardHigh.arpg`,
`HumanoidFistGuardLeft.arpg`, `HumanoidFistGuardLow.arpg`, `HumanoidFistGuardMiddle.arpg`,
`HumanoidFistGuardRight.arpg`, `HumanoidGuardHigh.arpg`, `HumanoidGuardLeft.arpg`, `HumanoidGuardLow.arpg`,
`HumanoidGuardMiddle.arpg`, `HumanoidGuardRight.arpg`, `HumanoidIdle.arpg`, `HumanoidJog.arpg`, `HumanoidJump.arpg`,
`HumanoidLeanLeft.arpg`, `HumanoidLeanRight.arpg`, `HumanoidLookDown.arpg`, `HumanoidLookForward.arpg`,
`HumanoidLookLeft.arpg`, `HumanoidLookRight.arpg`, `HumanoidLookUp.arpg`, `HumanoidMantle.arpg`, `HumanoidPickUp.arpg`,
`HumanoidPlace.arpg`, `HumanoidPunchHammer.arpg`, `HumanoidPunchHookLeft.arpg`, `HumanoidPunchHookRight.arpg`,
`HumanoidPunchStraight.arpg`, `HumanoidPunchUppercut.arpg`, `HumanoidRecoil.arpg`, `HumanoidRun.arpg`,
`HumanoidShallowWadeIdle.arpg`, `HumanoidShallowWadeRun.arpg`, `HumanoidStagger.arpg`, `HumanoidSurfacing.arpg`,
`HumanoidSwim.arpg`, `HumanoidSwing.arpg`, `HumanoidThrow.arpg`, `HumanoidTread.arpg`, `HumanoidUnderwaterSwim.arpg`,
`HumanoidUnderwaterTread.arpg`, `HumanoidWade.arpg`, `HumanoidWadeIdle.arpg`, `HumanoidWadeRun.arpg`,
`HumanoidWadeShallow.arpg`, `HumanoidWalk.arpg`, `HumanoidWaterJump.arpg`, `HumanoidWaterLeap.arpg`

### `assets/animations/humanoid/expressions/`

`HumanoidBlink.arpg` (morph curves closing each eye through its half shape)

### `assets/animations/humanoid/poses/`

`ArmsRaised.arpg`, `Crouching.arpg`, `Kneeling.arpg`, `Reaching.arpg`, `Sitting.arpg`, `Stride.arpg`, `TPose.arpg`

### `assets/animations/humanoid/activities/`

`HumanoidDeathbed.arpg`, `HumanoidSleep.arpg`, `HumanoidSweep.arpg` (placeholder clips for the owner to replace)

### `assets/animations/humanoid/instruments/`

`HumanoidCradleHold.arpg`, `HumanoidCradlePlay.arpg`, `HumanoidDrumHold.arpg`, `HumanoidDrumPlay.arpg`,
`HumanoidFiddleHold.arpg`, `HumanoidFiddlePlay.arpg`, `HumanoidFluteHold.arpg`, `HumanoidFlutePlay.arpg`,
`HumanoidHarpHold.arpg`, `HumanoidHarpPlay.arpg`, `HumanoidLuteHold.arpg`, `HumanoidLutePlay.arpg`,
`HumanoidPipeHold.arpg`, `HumanoidPipePlay.arpg`

### `assets/animations/humanoid/hands/`

`HumanoidLeftHandFist.arpg`, `HumanoidLeftHandHold.arpg`, `HumanoidLeftHandRest.arpg`, `HumanoidRightHandFist.arpg`,
`HumanoidRightHandHold.arpg`, `HumanoidRightHandRest.arpg`

### `assets/animationtrees/humanoid/`

`HumanoidAnimationTree.arpg`

### `assets/animationtrees/item/`

`ItemAnimationTree.arpg`

### `assets/application/fbos/`

`FBOs.arpg`

### `assets/application/manifests/`

`Launcher.arpg`

### `assets/application/threads/`

`ThreadPools.arpg`

### `assets/architectures/`

`Desert.arpg`, `Fachwerk.arpg`, `Highland.arpg`, `Tudor.arpg`

### `assets/attributes/`

`Attributes.arpg`

### `assets/behaviors/`

`Bipedal.arpg`

### `assets/biomes/aldermere/`

`AshbourneValeBiome.arpg`, `BlushwoodBiome.arpg`, `CairnhollowMoorsBiome.arpg`, `DuskwaterValeBiome.arpg`,
`EllowenTerracesBiome.arpg`, `GildenSavannaBiome.arpg`, `GreyspineMountainsBiome.arpg`, `HoarfrostReachBiome.arpg`,
`NorthmarkPinewildsBiome.arpg`, `SunmereVineyardsBiome.arpg`, `ValdrenHeartmeadowsBiome.arpg`, `WardenPeaksBiome.arpg`

### `assets/biomes/aldermere/ashbourne/`

`AshbourneKnollsBiome.arpg`, `AshbourneMireBiome.arpg`, `AshbourneOxbowsBiome.arpg`

### `assets/biomes/aldermere/blush/`

`BlushClearingsBiome.arpg`, `BlushKnollsBiome.arpg`, `BlushMeresBiome.arpg`, `BlushTorsBiome.arpg`

### `assets/biomes/aldermere/cairnhollow/`

`CairnhollowGorgeBiome.arpg`, `CairnhollowLochsBiome.arpg`, `CairnhollowMireBiome.arpg`,
`CairnhollowMonadnockBiome.arpg`, `CairnhollowTorsBiome.arpg`

### `assets/biomes/aldermere/duskwater/`

`DuskwaterDownsBiome.arpg`, `DuskwaterMireBiome.arpg`, `DuskwaterOxbowsBiome.arpg`

### `assets/biomes/aldermere/ellowen/`

`EllowenGrovesBiome.arpg`, `EllowenKarstTowersBiome.arpg`, `EllowenMeresBiome.arpg`, `EllowenScarpsBiome.arpg`

### `assets/biomes/aldermere/gilden/`

`GildenGrovesBiome.arpg`, `GildenKopjeHillsBiome.arpg`, `GildenLionsmountBiome.arpg`, `GildenMesasBiome.arpg`,
`GildenWaterholesBiome.arpg`

### `assets/biomes/aldermere/greyspine/`

`GreyspineAlpineMeadowsBiome.arpg`, `GreyspineCirquesBiome.arpg`, `GreyspineSaddlesBiome.arpg`,
`GreyspineScreeFieldsBiome.arpg`, `GreyspineSpiresBiome.arpg`

### `assets/biomes/aldermere/hoarfrost/`

`HoarfrostCrevassesBiome.arpg`, `HoarfrostFrostfangPeaksBiome.arpg`, `HoarfrostIceDomesBiome.arpg`,
`HoarfrostMorainesBiome.arpg`

### `assets/biomes/aldermere/northmark/`

`NorthmarkDrumlinsBiome.arpg`, `NorthmarkKettleLakesBiome.arpg`, `NorthmarkMireBiome.arpg`,
`NorthmarkMorainesBiome.arpg`, `NorthmarkTorsBiome.arpg`

### `assets/biomes/aldermere/sunmere/`

`SunmereButtesBiome.arpg`, `SunmereGrovesBiome.arpg`, `SunmereHillsBiome.arpg`, `SunmereScarpsBiome.arpg`

### `assets/biomes/aldermere/valdren/`

`ValdrenBarrowDownsBiome.arpg`, `ValdrenCopseBiome.arpg`, `ValdrenKnollsBiome.arpg`, `ValdrenMeresBiome.arpg`,
`ValdrenTorsBiome.arpg`

### `assets/biomes/aldermere/warden/`

`WardenAlpineMeadowsBiome.arpg`, `WardenCirquesBiome.arpg`, `WardenScreeFieldsBiome.arpg`, `WardenSpiresBiome.arpg`

### `assets/biomes/isles/`

`CinnabarKeysBiome.arpg`, `CorwenBiome.arpg`, `DrownbellIslesBiome.arpg`, `EmberlightArchipelagoBiome.arpg`,
`FrostholmBiome.arpg`, `HrimgardBiome.arpg`, `JotunTeethBiome.arpg`, `LanternIslesBiome.arpg`, `SerrensRestBiome.arpg`,
`ShiverstonesBiome.arpg`, `SkaldhornIsleBiome.arpg`, `VeylBiome.arpg`, `WhisperstonesBiome.arpg`,
`WinterholtGlacierBiome.arpg`, `WinterholtPinesBiome.arpg`, `WinterholtSkerriesBiome.arpg`,
`WyrmtoothSkerriesBiome.arpg`

### `assets/biomes/isles/cinnabar/`

`CinnabarDunesBiome.arpg`, `CinnabarLagoonsBiome.arpg`, `CinnabarMangrovesBiome.arpg`

### `assets/biomes/isles/corwen/`

`CorwenDownsBiome.arpg`, `CorwenLochsBiome.arpg`, `CorwenMireBiome.arpg`, `CorwenTorsBiome.arpg`

### `assets/biomes/isles/drownbell/`

`DrownbellCirquesBiome.arpg`, `DrownbellMireBiome.arpg`, `DrownbellTorsBiome.arpg`

### `assets/biomes/isles/emberlight/`

`EmberlightGrovesBiome.arpg`, `EmberlightHillsBiome.arpg`, `EmberlightLagoonsBiome.arpg`,
`EmberlightTwinPitonsBiome.arpg`

### `assets/biomes/isles/frostholm/`

`FrostholmIceDomesBiome.arpg`, `FrostholmKettleLakesBiome.arpg`, `FrostholmMorainesBiome.arpg`,
`FrostholmTorsBiome.arpg`

### `assets/biomes/isles/hrimgard/`

`HrimgardMorainesBiome.arpg`, `HrimgardPingosBiome.arpg`, `HrimgardTorsBiome.arpg`

### `assets/biomes/isles/jotun/`

`JotunCirquesBiome.arpg`, `JotunSpiresBiome.arpg`

### `assets/biomes/isles/lanternisle/`

`LanternisleCinderConesBiome.arpg`, `LanternisleGorgeBiome.arpg`, `LanternisleHillsBiome.arpg`

### `assets/biomes/isles/serren/`

`SerrenCinderConesBiome.arpg`, `SerrenDownsBiome.arpg`, `SerrenWatchersQuarryBiome.arpg`

### `assets/biomes/isles/shiver/`

`ShiverMireBiome.arpg`, `ShiverRavinesBiome.arpg`, `ShiverTorsBiome.arpg`

### `assets/biomes/isles/skaldhorn/`

`SkaldhornCinderConesBiome.arpg`, `SkaldhornLavaFlowsBiome.arpg`

### `assets/biomes/isles/veyl/`

`VeylHillsBiome.arpg`, `VeylMangrovesBiome.arpg`, `VeylTsingarStoneForestBiome.arpg`

### `assets/biomes/isles/whisperkey/`

`WhisperkeyLagoonsBiome.arpg`, `WhisperkeyMangrovesBiome.arpg`

### `assets/biomes/isles/winterglacier/`

`WinterglacierCrevassesBiome.arpg`, `WinterglacierIceDomesBiome.arpg`, `WinterglacierNunataksBiome.arpg`

### `assets/biomes/isles/winterpine/`

`WinterpineMireBiome.arpg`, `WinterpineMorainesBiome.arpg`, `WinterpineTorsBiome.arpg`

### `assets/biomes/isles/winterskerry/`

`WinterskerryIceDomesBiome.arpg`, `WinterskerryTorsBiome.arpg`

### `assets/biomes/isles/wyrmtooth/`

`WyrmtoothIceDomesBiome.arpg`, `WyrmtoothSpiresBiome.arpg`

### `assets/biomes/jupiter/`

`JupiterAmberBeltsBiome.arpg`, `JupiterCreamZonesBiome.arpg`, `JupiterEquatorialZoneBiome.arpg`,
`JupiterFestoonsBiome.arpg`, `JupiterGreatRedSpotBiome.arpg`, `JupiterPolarGyresBiome.arpg`,
`JupiterRustBeltsBiome.arpg`

### `assets/biomes/lakes/`

`LakeSolenneBiome.arpg`, `MirrormereBiome.arpg`, `SkyfallTarnBiome.arpg`

### `assets/biomes/lakes/mirror/`

`MirrorDeepPoolsBiome.arpg`, `MirrorReedIslesBiome.arpg`, `MirrorShallowsBiome.arpg`

### `assets/biomes/lakes/solenne/`

`SolenneDeepPoolsBiome.arpg`, `SolenneReedIslesBiome.arpg`

### `assets/biomes/lakes/tarn/`

`TarnDeepPoolsBiome.arpg`, `TarnReedfolkIslesBiome.arpg`

### `assets/biomes/luna/`

`LunaBrightRaysBiome.arpg`, `LunaColdTrapsBiome.arpg`, `LunaCraterRimsBiome.arpg`, `LunaHighlandsBiome.arpg`,
`LunaSeasBiome.arpg`

### `assets/biomes/mars/`

`MarsCanyonlandsBiome.arpg`, `MarsCrateredHighlandsBiome.arpg`, `MarsDarkSandsBiome.arpg`, `MarsDustBasinsBiome.arpg`,
`MarsGreatVolcanoesBiome.arpg`, `MarsPolarCapBiome.arpg`, `MarsRustPlainsBiome.arpg`, `MarsTharsisBiome.arpg`

### `assets/biomes/mercury/`

`MercuryBrightRaysBiome.arpg`, `MercuryCalorisBiome.arpg`, `MercuryCrateredPlainsBiome.arpg`,
`MercuryDarkPlainsBiome.arpg`

### `assets/biomes/neptune/`

`NeptuneAzureSeaBiome.arpg`, `NeptuneGreatDarkSpotBiome.arpg`, `NeptuneIndigoSeaBiome.arpg`,
`NeptuneScooterIceBiome.arpg`

### `assets/biomes/pluto/`

`PlutoCthulhuWastesBiome.arpg`, `PlutoIceMountainsBiome.arpg`, `PlutoMethanePolesBiome.arpg`,
`PlutoSputnikPlainBiome.arpg`, `PlutoTanUplandsBiome.arpg`

### `assets/biomes/saturn/`

`SaturnGoldBandsBiome.arpg`, `SaturnHexagonBiome.arpg`, `SaturnPaleBandsBiome.arpg`, `SaturnRingShadeBiome.arpg`,
`SaturnSouthEyeBiome.arpg`, `SaturnTawnyBandsBiome.arpg`

### `assets/biomes/seas/`

`BayOfBrineBiome.arpg`, `BlackwaterShallowsBiome.arpg`, `BonewhiteBanksBiome.arpg`, `CinderBayBiome.arpg`,
`DrownedThroneBiome.arpg`, `EmberlightReefBiome.arpg`, `FrostholmSoundBiome.arpg`, `GlasswaterSeaBiome.arpg`,
`GreyfrostShallowsBiome.arpg`, `GreyhallowFirthBiome.arpg`, `GulfOfWhispersBiome.arpg`, `HollowExpanseBiome.arpg`,
`KelpwrackShallowsBiome.arpg`, `KrakensGateBiome.arpg`, `KrakenShoalsBiome.arpg`, `LanternReefsBiome.arpg`,
`MonsoonShoalsBiome.arpg`, `MournwaterFlatsBiome.arpg`, `NethervaultTrenchBiome.arpg`, `PaleFloesBiome.arpg`,
`PearlShallowsBiome.arpg`, `RimeveilBanksBiome.arpg`, `RimeveilSeaBiome.arpg`, `SaltwindSeaBiome.arpg`,
`SargassineCalmBiome.arpg`, `SeaOfLanternsBiome.arpg`, `ShatteredFloesBiome.arpg`, `ShiverstoneShoalsBiome.arpg`,
`StormwrackPassageBiome.arpg`, `StraitOfVeylBiome.arpg`, `SunderingDeepBiome.arpg`, `SunkenSpineBiome.arpg`,
`TidemournShoalsBiome.arpg`, `VeylShoalsBiome.arpg`, `WeedmireShallowsBiome.arpg`, `WeepingBightBiome.arpg`,
`WhisperstoneShoalsBiome.arpg`, `WinterholtChannelBiome.arpg`, `WreckersShoalsBiome.arpg`

### `assets/biomes/seas/bight/`

`BightSandBanksBiome.arpg`, `BightSeamountsBiome.arpg`, `BightSeaStacksBiome.arpg`

### `assets/biomes/seas/blackwater/`

`BlackwaterBasaltIslesBiome.arpg`, `BlackwaterHotSpringsBiome.arpg`, `BlackwaterSeaStacksBiome.arpg`

### `assets/biomes/seas/bonewhite/`

`BonewhiteIcebergsBiome.arpg`, `BonewhiteSandBanksBiome.arpg`, `BonewhiteSkerriesBiome.arpg`

### `assets/biomes/seas/brine/`

`BrineMangroveCaysBiome.arpg`, `BrineMudBanksBiome.arpg`, `BrineSandBanksBiome.arpg`

### `assets/biomes/seas/channel/`

`ChannelIcebergsBiome.arpg`, `ChannelSeamountsBiome.arpg`, `ChannelSkerriesBiome.arpg`

### `assets/biomes/seas/cinder/`

`CinderSeamountsBiome.arpg`, `CinderSurtlingIslesBiome.arpg`, `CinderVentFieldsBiome.arpg`

### `assets/biomes/seas/glasswater/`

`GlasswaterAbyssalPlainBiome.arpg`, `GlasswaterBirdRocksBiome.arpg`, `GlasswaterHighIslesBiome.arpg`,
`GlasswaterSeamountsBiome.arpg`, `GlasswaterSirensRocksBiome.arpg`

### `assets/biomes/seas/greyfrost/`

`GreyfrostIcebergsBiome.arpg`, `GreyfrostKelpForestBiome.arpg`, `GreyfrostSkerriesBiome.arpg`

### `assets/biomes/seas/greyhallow/`

`GreyhallowSeamountsBiome.arpg`, `GreyhallowSeaStacksBiome.arpg`, `GreyhallowSkerriesBiome.arpg`

### `assets/biomes/seas/hollow/`

`HollowAbyssalPlainBiome.arpg`, `HollowIcebergsBiome.arpg`, `HollowSeamountsBiome.arpg`, `HollowTabularBergsBiome.arpg`,
`HollowVolcanicIslesBiome.arpg`

### `assets/biomes/seas/kelpwrack/`

`KelpwrackKelpForestBiome.arpg`, `KelpwrackSeaStacksBiome.arpg`, `KelpwrackSkerriesBiome.arpg`

### `assets/biomes/seas/kraken/`

`KrakenIcebergsBiome.arpg`, `KrakenKrakensTeethBiome.arpg`, `KrakenSeamountsBiome.arpg`, `KrakenVentFieldsBiome.arpg`

### `assets/biomes/seas/lantern/`

`LanternCoralCaysBiome.arpg`, `LanternHighIslesBiome.arpg`, `LanternSeamountsBiome.arpg`, `LanternVentFieldsBiome.arpg`,
`LanternVolcanicIslesBiome.arpg`

### `assets/biomes/seas/lanternreef/`

`LanternreefBlueHoleBiome.arpg`, `LanternreefCoralCaysBiome.arpg`, `LanternreefPalmIslesBiome.arpg`,
`LanternreefReefsBiome.arpg`

### `assets/biomes/seas/monsoon/`

`MonsoonMangroveCaysBiome.arpg`, `MonsoonMudBanksBiome.arpg`, `MonsoonSandBanksBiome.arpg`

### `assets/biomes/seas/mournwater/`

`MournwaterReedIslesBiome.arpg`, `MournwaterSandBanksBiome.arpg`, `MournwaterSkerriesBiome.arpg`

### `assets/biomes/seas/nethervault/`

`NethervaultHadalPitsBiome.arpg`, `NethervaultTrenchWallsBiome.arpg`, `NethervaultVentFieldsBiome.arpg`

### `assets/biomes/seas/pale/`

`PaleIcebergsBiome.arpg`, `PalePressureRidgesBiome.arpg`, `PaleTabularBergsBiome.arpg`

### `assets/biomes/seas/pearl/`

`PearlCoralCaysBiome.arpg`, `PearlReefsBiome.arpg`, `PearlSandBanksBiome.arpg`

### `assets/biomes/seas/reef/`

`ReefBlueEyeBiome.arpg`, `ReefCoralCaysBiome.arpg`, `ReefPalmIslesBiome.arpg`, `ReefReefsBiome.arpg`

### `assets/biomes/seas/rimebank/`

`RimebankIcebergsBiome.arpg`, `RimebankSandBanksBiome.arpg`, `RimebankSkerriesBiome.arpg`

### `assets/biomes/seas/rimeveil/`

`RimeveilAbyssalPlainBiome.arpg`, `RimeveilIcebergsBiome.arpg`, `RimeveilSeamountsBiome.arpg`,
`RimeveilTabularBergsBiome.arpg`

### `assets/biomes/seas/saltwind/`

`SaltwindCoralCaysBiome.arpg`, `SaltwindDragonbloodIsleBiome.arpg`, `SaltwindSandBanksBiome.arpg`,
`SaltwindSeamountsBiome.arpg`

### `assets/biomes/seas/sargassine/`

`SargassineAbyssalPlainBiome.arpg`, `SargassineDriftingIslesBiome.arpg`, `SargassineSeamountsBiome.arpg`,
`SargassineVentFieldsBiome.arpg`

### `assets/biomes/seas/shattered/`

`ShatteredIcebergsBiome.arpg`, `ShatteredPressureRidgesBiome.arpg`

### `assets/biomes/seas/shiverstone/`

`ShiverstoneKelpForestBiome.arpg`, `ShiverstoneSeaStacksBiome.arpg`, `ShiverstoneSkerriesBiome.arpg`

### `assets/biomes/seas/shoals/`

`ShoalsIcebergsBiome.arpg`, `ShoalsKelpForestBiome.arpg`, `ShoalsSkerriesBiome.arpg`

### `assets/biomes/seas/sound/`

`SoundIcebergsBiome.arpg`, `SoundSeamountsBiome.arpg`, `SoundSkerriesBiome.arpg`

### `assets/biomes/seas/spine/`

`SpineRiftValleysBiome.arpg`, `SpineSeamountsBiome.arpg`, `SpineVentFieldsBiome.arpg`, `SpineVolcanicIslesBiome.arpg`

### `assets/biomes/seas/stormwrack/`

`StormwrackAbyssalPlainBiome.arpg`, `StormwrackIcebergsBiome.arpg`, `StormwrackSeaStacksBiome.arpg`

### `assets/biomes/seas/strait/`

`StraitCoralCaysBiome.arpg`, `StraitHighIslesBiome.arpg`, `StraitSeamountsBiome.arpg`

### `assets/biomes/seas/sundering/`

`SunderingAbyssalPlainBiome.arpg`, `SunderingGuyotsBiome.arpg`, `SunderingSeamountsBiome.arpg`,
`SunderingSmokingIslesBiome.arpg`, `SunderingVentFieldsBiome.arpg`

### `assets/biomes/seas/throne/`

`ThroneBrineLakesBiome.arpg`, `ThroneHadalPitsBiome.arpg`

### `assets/biomes/seas/tidemourn/`

`TidemournKelpForestBiome.arpg`, `TidemournSandBanksBiome.arpg`, `TidemournSeaStacksBiome.arpg`,
`TidemournSkerriesBiome.arpg`

### `assets/biomes/seas/veylshoal/`

`VeylshoalCoralCaysBiome.arpg`, `VeylshoalPalmIslesBiome.arpg`, `VeylshoalReefsBiome.arpg`

### `assets/biomes/seas/weedmire/`

`WeedmireReefsBiome.arpg`, `WeedmireSandBanksBiome.arpg`, `WeedmireSandCaysBiome.arpg`

### `assets/biomes/seas/whisper/`

`WhisperBlueHoleBiome.arpg`, `WhisperMangroveCaysBiome.arpg`, `WhisperSandBanksBiome.arpg`, `WhisperSandCaysBiome.arpg`

### `assets/biomes/seas/whisperstone/`

`WhisperstoneMangroveCaysBiome.arpg`, `WhisperstoneSandBanksBiome.arpg`, `WhisperstoneSandCaysBiome.arpg`

### `assets/biomes/seas/wreckers/`

`WreckersKelpForestBiome.arpg`, `WreckersShipbreakersBiome.arpg`, `WreckersSkerriesBiome.arpg`

### `assets/biomes/shores/`

`AmberCoastBiome.arpg`, `BlacksandShoreBiome.arpg`, `BrinewoodMangrovesBiome.arpg`, `DragonwallCliffsBiome.arpg`,
`FjordsOfCairnhollowBiome.arpg`, `FrostShingleBiome.arpg`, `GildenshoreBiome.arpg`, `GreyspinePalisadesBiome.arpg`,
`IcecliffsBiome.arpg`, `MossbackBluffsBiome.arpg`, `MudflatsOfThornwyldBiome.arpg`, `PearlbeachBiome.arpg`,
`RedwallBluffsBiome.arpg`, `SaffronStrandBiome.arpg`, `SunlitStrandBiome.arpg`, `SunmereStrandBiome.arpg`

### `assets/biomes/solmara/`

`AmberleaPlainsBiome.arpg`, `AshenCragsBiome.arpg`, `AurelmarkSteppeBiome.arpg`, `BrinewoodDeltaBiome.arpg`,
`DragonspineBiome.arpg`, `EmberfallCinderfieldsBiome.arpg`, `GlimmerfrostExpanseBiome.arpg`,
`HighthronePlateauBiome.arpg`, `MountAurethysBiome.arpg`, `MountCindermawBiome.arpg`, `NineKingsValeBiome.arpg`,
`RedrockBadlandsBiome.arpg`, `SaffronWastesBiome.arpg`, `SaltglassFlatsBiome.arpg`, `SkyfallValeBiome.arpg`,
`SunscarRidgeBiome.arpg`, `TelAmarinOasesBiome.arpg`, `VarskTaigaBiome.arpg`

### `assets/biomes/solmara/amberlea/`

`AmberleaButtesBiome.arpg`, `AmberleaHillsBiome.arpg`, `AmberleaHollowboughCopseBiome.arpg`,
`AmberleaMonadnockBiome.arpg`, `AmberleaPotholesBiome.arpg`, `AmberleaRavinesBiome.arpg`

### `assets/biomes/solmara/ashen/`

`AshenCinderConesBiome.arpg`, `AshenFumarolesBiome.arpg`, `AshenScreeFieldsBiome.arpg`, `AshenSpiresBiome.arpg`

### `assets/biomes/solmara/aurelmark/`

`AurelmarkDunesBiome.arpg`, `AurelmarkHillsBiome.arpg`, `AurelmarkInselbergBiome.arpg`, `AurelmarkKurgansBiome.arpg`,
`AurelmarkSaltLakesBiome.arpg`

### `assets/biomes/solmara/aurethys/`

`AurethysCirquesBiome.arpg`, `AurethysSpiresBiome.arpg`

### `assets/biomes/solmara/cindermaw/`

`CindermawCraterBiome.arpg`, `CindermawFumarolesBiome.arpg`, `CindermawLavaFlowsBiome.arpg`

### `assets/biomes/solmara/delta/`

`DeltaLagoonsBiome.arpg`, `DeltaLeveesBiome.arpg`, `DeltaMangrovesBiome.arpg`, `DeltaTerracesBiome.arpg`

### `assets/biomes/solmara/dragonspine/`

`DragonspineAlpineMeadowsBiome.arpg`, `DragonspineSaddlesBiome.arpg`, `DragonspineScreeFieldsBiome.arpg`,
`DragonspineSpiresBiome.arpg`, `DragonspineWeepingIcefallBiome.arpg`

### `assets/biomes/solmara/emberfall/`

`EmberfallCinderConesBiome.arpg`, `EmberfallFumarolesBiome.arpg`, `EmberfallGeyserFlatsBiome.arpg`,
`EmberfallLavaFlowsBiome.arpg`

### `assets/biomes/solmara/glimmerfrost/`

`GlimmerfrostCrevassesBiome.arpg`, `GlimmerfrostIceDomesBiome.arpg`, `GlimmerfrostNunataksBiome.arpg`,
`GlimmerfrostPingosBiome.arpg`

### `assets/biomes/solmara/highthrone/`

`HighthroneMonadnockBiome.arpg`, `HighthroneMorainesBiome.arpg`, `HighthronePlayaBiome.arpg`,
`HighthroneRavinesBiome.arpg`

### `assets/biomes/solmara/ninekings/`

`NinekingsKnollsBiome.arpg`, `NinekingsMeresBiome.arpg`, `NinekingsTerracesBiome.arpg`

### `assets/biomes/solmara/redrock/`

`RedrockArchesBiome.arpg`, `RedrockButtesBiome.arpg`, `RedrockGorgeBiome.arpg`, `RedrockHoodooChoirBiome.arpg`,
`RedrockMesasBiome.arpg`

### `assets/biomes/solmara/saffron/`

`SaffronInselbergBiome.arpg`, `SaffronMesasBiome.arpg`, `SaffronOasisPoolsBiome.arpg`, `SaffronPlayaBiome.arpg`,
`SaffronSingingDunesBiome.arpg`, `SaffronStarDunesBiome.arpg`

### `assets/biomes/solmara/saltglass/`

`SaltglassBrinePoolsBiome.arpg`, `SaltglassSaltDomesBiome.arpg`, `SaltglassThornkeepBiome.arpg`

### `assets/biomes/solmara/skyfall/`

`SkyfallKnollsBiome.arpg`, `SkyfallPlayaBiome.arpg`, `SkyfallTorsBiome.arpg`

### `assets/biomes/solmara/sunscar/`

`SunscarButtesBiome.arpg`, `SunscarHoodoosBiome.arpg`, `SunscarMesasBiome.arpg`, `SunscarRavinesBiome.arpg`

### `assets/biomes/solmara/telamarin/`

`TelamarinDunesBiome.arpg`, `TelamarinGrovesBiome.arpg`, `TelamarinOasisPoolsBiome.arpg`

### `assets/biomes/solmara/varsk/`

`VarskHillsBiome.arpg`, `VarskKettleLakesBiome.arpg`, `VarskMireBiome.arpg`, `VarskMorainesBiome.arpg`,
`VarskPingosBiome.arpg`

### `assets/biomes/thornwyld/`

`BleakmarchBiome.arpg`, `CapeMournBiome.arpg`, `FernmarchBiome.arpg`, `GrievingPinesBiome.arpg`,
`HollowEchoesValeBiome.arpg`, `MirrormereFensBiome.arpg`, `MossbackFellsBiome.arpg`, `ThornwyldDeepwoodBiome.arpg`,
`UmbralCanopyBiome.arpg`

### `assets/biomes/thornwyld/bleakmarch/`

`BleakmarchKettleLakesBiome.arpg`, `BleakmarchMesasBiome.arpg`, `BleakmarchMorainesBiome.arpg`,
`BleakmarchPingosBiome.arpg`

### `assets/biomes/thornwyld/deepwyld/`

`DeepwyldCenotesBiome.arpg`, `DeepwyldHillsBiome.arpg`, `DeepwyldKarstTowersBiome.arpg`,
`DeepwyldMoonlitGladesBiome.arpg`, `DeepwyldTepuiOlvashtiBiome.arpg`

### `assets/biomes/thornwyld/echoes/`

`EchoesClearingsBiome.arpg`, `EchoesKnollsBiome.arpg`, `EchoesOxbowsBiome.arpg`

### `assets/biomes/thornwyld/fells/`

`FellsBaldsBiome.arpg`, `FellsCirquesBiome.arpg`, `FellsGorgeBiome.arpg`, `FellsKnobsBiome.arpg`

### `assets/biomes/thornwyld/fens/`

`FensLagoonsBiome.arpg`, `FensLeveesBiome.arpg`, `FensMireBiome.arpg`

### `assets/biomes/thornwyld/fernmarch/`

`FernmarchClearingsBiome.arpg`, `FernmarchKnollsBiome.arpg`, `FernmarchMeresBiome.arpg`, `FernmarchRavinesBiome.arpg`

### `assets/biomes/thornwyld/grieving/`

`GrievingKettleLakesBiome.arpg`, `GrievingMireBiome.arpg`, `GrievingMorainesBiome.arpg`, `GrievingTorsBiome.arpg`

### `assets/biomes/thornwyld/mourn/`

`MournGorgeBiome.arpg`, `MournMireBiome.arpg`, `MournMonadnockBiome.arpg`, `MournTorsBiome.arpg`

### `assets/biomes/thornwyld/umbral/`

`UmbralCloudPeaksBiome.arpg`, `UmbralGorgeBiome.arpg`, `UmbralScarpsBiome.arpg`, `UmbralTepuiBiome.arpg`

### `assets/biomes/uranus/`

`UranusCyanSeaBiome.arpg`, `UranusDeepSeaBiome.arpg`, `UranusPaleSeaBiome.arpg`, `UranusPolarIceBiome.arpg`

### `assets/biomes/venus/`

`VenusLavaPlainsBiome.arpg`, `VenusSulfurLowlandsBiome.arpg`, `VenusTesseraeBiome.arpg`,
`VenusVolcanicRisesBiome.arpg`

### `assets/blocks/`

`TerraArcanaBlocks.arpg`

### `assets/bonecontrols/`

`HumanoidRig.arpg`

### `assets/bodyslots/`

`BodySlots.arpg`

### `assets/brushes/`

`Airbrush.arpg`, `Basic.arpg`, `Blender.arpg`, `Calligraphy.arpg`, `CalligraphyBack.arpg`, `Chalk.arpg`,
`Chisel.arpg`, `CoarseSpray.arpg`, `Dashed.arpg`, `Diamond.arpg`, `Dotted.arpg`, `Feather.arpg`, `FineSpray.arpg`,
`FlatSoft.arpg`, `Grain.arpg`, `Ink.arpg`, `Leaf.arpg`, `Marker.arpg`, `Pencil.arpg`, `Soft.arpg`, `SoftDiamond.arpg`,
`SoftSquare.arpg`, `Speckle.arpg`, `Sponge.arpg`, `Spray.arpg`, `Square.arpg`, `Stipple.arpg`

### `assets/buildmaterials/`

`Aluminium.arpg`, `Brass.arpg`, `Canvas.arpg`, `Earth.arpg`, `Electronics.arpg`, `Glass.arpg`, `Gold.arpg`, `Ice.arpg`,
`Iron.arpg`, `Nails.arpg`, `Plaster.arpg`, `Plastic.arpg`, `Stone.arpg`, `Thatch.arpg`, `Tile.arpg`, `Timber.arpg`

### `assets/calendars/`

`TerraArcanaCalendar.arpg`

### `assets/cavebiomes/`

`AmethystGeodes.arpg`, `AridEvaporites.arpg`, `CarbonatiteVaults.arpg`, `ClayBanks.arpg`, `CopperPorphyry.arpg`,
`DolomiteCaverns.arpg`, `DripstoneHalls.arpg`, `EpithermalVeins.arpg`, `GabbroDeeps.arpg`, `GemPockets.arpg`,
`GneissBasement.arpg`, `GraniteFissures.arpg`, `GuanoCaves.arpg`, `GypsumCrystalCaves.arpg`, `IceCaves.arpg`,
`KimberlitePipes.arpg`, `LavaTubes.arpg`, `LimestoneGrottos.arpg`, `MarbleCaves.arpg`, `MossyHollows.arpg`,
`PegmatitePockets.arpg`, `RareEarthPegmatites.arpg`, `SaltCaverns.arpg`, `SandstoneCaves.arpg`, `SchistDeeps.arpg`,
`SeaGrottos.arpg`, `SerpentiniteDeeps.arpg`, `ShaleSeams.arpg`, `SulfideVaults.arpg`, `SulfurGrottos.arpg`

### `assets/clouds/standard/`

`Altocumulus.arpg`, `Altostratus.arpg`, `Cumulonimbus.arpg`, `Cumulus.arpg`, `Nimbus.arpg`, `Sirrus.arpg`,
`Stratocumulus.arpg`, `Stratus.arpg`

### `assets/commands/`

`Camera.arpg`, `Entity.arpg`, `Items.arpg`, `Recorder.arpg`, `Species.arpg`, `Teleport.arpg`, `Time.arpg`,
`Vehicles.arpg`

### `assets/constructs/`

`LavaWatchtower.arpg`, `OreShrine.arpg`, `StoneCottage.arpg`

### `assets/constructs/away/`

`Cabin.arpg`, `Camp.arpg`, `GardenPlot.arpg`, `LeanTo.arpg`, `SnowShelter.arpg`, `Woodshed.arpg`

### `assets/constructs/canyon/`

`BanditCamp.arpg`, `BanditDen.arpg`, `Cave.arpg`, `Dwelling.arpg`, `Gate.arpg`, `Gorge.arpg`, `Hall.arpg`, `Hut.arpg`,
`Loft.arpg`, `Ravine.arpg`, `Shrine.arpg`, `Store.arpg`, `TravellersCamp.arpg`

### `assets/constructs/caves/`

`MinersCamp.arpg`, `SmugglersCove.arpg`

### `assets/constructs/dungeons/`

`Cap.arpg`, `Cavern.arpg`, `Corner.arpg`, `Corridor.arpg`, `Entrance.arpg`, `Hall.arpg`, `Junction.arpg`,
`Stairs.arpg`, `Vault.arpg`

### `assets/constructs/desert/`

`Chapel.arpg`, `CourtyardHouse.arpg`, `Farm.arpg`, `GreatTenement.arpg`, `House.arpg`, `Overpass.arpg`, `Shop.arpg`,
`Smithy.arpg`, `TallHouse.arpg`, `Tavern.arpg`, `Tenement.arpg`, `University.arpg`, `Watchtower.arpg`, `Well.arpg`,
`Windmill.arpg`

### `assets/constructs/fachwerk/`

`Buergerhaus.arpg`, `Gasthaus.arpg`, `Haus.arpg`, `Overpass.arpg`, `Shop.arpg`

### `assets/constructs/roads/`

`Path.arpg`, `Road.arpg`, `Street.arpg`

### `assets/constructs/shared/`

`Castle.arpg`, `Gatehouse.arpg`, `GreatTenement.arpg`, `Keep.arpg`, `TallHouse.arpg`, `Tenement.arpg`,
`University.arpg`, `WallTower.arpg`

### `assets/constructs/tudor/`

`Chapel.arpg`, `Cottage.arpg`, `Farm.arpg`, `Longhouse.arpg`, `Overpass.arpg`, `Shop.arpg`, `Smithy.arpg`,
`Tavern.arpg`, `Townhouse.arpg`, `Watchtower.arpg`, `Well.arpg`, `Windmill.arpg`

### `assets/constructstages/`

`House.arpg`

### `assets/contents/ores/`

`AgateOre.arpg`, `AlexandriteOre.arpg`, `AmazoniteOre.arpg`, `AmberOre.arpg`, `AmethystOre.arpg`, `AquamarineOre.arpg`,
`ArsenopyriteOre.arpg`, `AzuriteOre.arpg`, `BaryteOre.arpg`, `BastnasiteOre.arpg`, `BauxiteOre.arpg`,
`BenitoiteOre.arpg`, `BerylOre.arpg`, `BismuthiniteOre.arpg`, `BoraxOre.arpg`, `BorniteOre.arpg`, `BraggiteOre.arpg`,
`BromargyriteOre.arpg`, `CalaveriteOre.arpg`, `CarnalliteOre.arpg`, `CarnelianOre.arpg`, `CarnotiteOre.arpg`,
`CelestineOre.arpg`, `ChalcopyriteOre.arpg`, `ChromiteOre.arpg`, `ChrysoberylOre.arpg`, `ChrysocollaOre.arpg`,
`CinnabarOre.arpg`, `CitrineOre.arpg`, `ClausthaliteOre.arpg`, `CoalOre.arpg`, `CobaltOre.arpg`, `ColemaniteOre.arpg`,
`ColumbiteOre.arpg`, `CopperOre.arpg`, `CryoliteOre.arpg`, `DiamondOre.arpg`, `DioptaseOre.arpg`, `EmeraldOre.arpg`,
`FluoriteOre.arpg`, `GalenaOre.arpg`, `GalliteOre.arpg`, `GarnetOre.arpg`, `GermaniteOre.arpg`, `GoldOre.arpg`,
`GraphiteOre.arpg`, `GreenockiteOre.arpg`, `HematiteOre.arpg`, `IlmeniteOre.arpg`, `IoliteOre.arpg`, `IronOre.arpg`,
`JadeOre.arpg`, `KunziteOre.arpg`, `KyaniteOre.arpg`, `LabradoriteOre.arpg`, `LapisOre.arpg`, `LarimarOre.arpg`,
`LauriteOre.arpg`, `LautariteOre.arpg`, `LeadOre.arpg`, `LepidoliteOre.arpg`, `LimoniteOre.arpg`, `LoranditeOre.arpg`,
`MagnesiteOre.arpg`, `MagnetiteOre.arpg`, `MalachiteOre.arpg`, `ManganeseOre.arpg`, `MicaOre.arpg`,
`MolybdeniteOre.arpg`, `MonaziteOre.arpg`, `MoonstoneOre.arpg`, `MorganiteOre.arpg`, `NickelOre.arpg`,
`NitratineOre.arpg`, `OnyxOre.arpg`, `OpalOre.arpg`, `OrpimentOre.arpg`, `OsmiridiumOre.arpg`, `PeridotOre.arpg`,
`PhosphateOre.arpg`, `PlatinumOre.arpg`, `PolluciteOre.arpg`, `PyriteOre.arpg`, `PyrochloreOre.arpg`, `QuartzOre.arpg`,
`RealgarOre.arpg`, `RhodochrositeOre.arpg`, `RhodoniteOre.arpg`, `RoquesiteOre.arpg`, `RoseQuartzOre.arpg`,
`RubyOre.arpg`, `RutileOre.arpg`, `SaltpeterOre.arpg`, `SapphireOre.arpg`, `SideriteOre.arpg`, `SilverOre.arpg`,
`SmokyQuartzOre.arpg`, `SodaliteOre.arpg`, `SperryliteOre.arpg`, `SphaleriteOre.arpg`, `SpinelOre.arpg`,
`SpodumeneOre.arpg`, `StibniteOre.arpg`, `SulfurOre.arpg`, `SunstoneOre.arpg`, `SylviteOre.arpg`, `TantaliteOre.arpg`,
`TanzaniteOre.arpg`, `ThorianiteOre.arpg`, `ThortveititeOre.arpg`, `TigerEyeOre.arpg`, `TinOre.arpg`,
`TitaniumOre.arpg`, `TopazOre.arpg`, `TourmalineOre.arpg`, `TronaOre.arpg`, `TungstenOre.arpg`, `TurquoiseOre.arpg`,
`UraniniteOre.arpg`, `VanadiniteOre.arpg`, `WollastoniteOre.arpg`, `XenotimeOre.arpg`, `ZincOre.arpg`, `ZirconOre.arpg`

### `assets/contents/rocks/`

`BentoniteLenses.arpg`, `FlintNodules.arpg`, `GypsumRoses.arpg`, `Jet.arpg`, `ObsidianShards.arpg`,
`OilShaleSeams.arpg`, `Pebbles.arpg`, `Stones.arpg`

### `assets/contents/roots/`

`Rootlets.arpg`, `Roots.arpg`

### `assets/courses/`

`Courses.arpg`

### `assets/coverings/grass/`

`AlpineGrass.arpg`, `AshenGrass.arpg`, `Bramble.arpg`, `CloverGrass.arpg`, `DryGrass.arpg`, `DuneGrass.arpg`,
`Fern.arpg`, `GoldenGrass.arpg`, `Heather.arpg`, `JungleGrass.arpg`, `MarshGrass.arpg`, `MeadowGrass.arpg`,
`MoonlitGrass.arpg`, `ReedBed.arpg`, `SaltmarshGrass.arpg`, `SavannaGrass.arpg`, `Seagrass.arpg`, `SteppeGrass.arpg`,
`TundraGrass.arpg`, `WildflowerMeadow.arpg`

### `assets/coverings/litter/`

`BlushwoodPetals.arpg`, `ForestLitter.arpg`, `MangroveLitter.arpg`, `PineLitter.arpg`

### `assets/coverings/moss/`

`CushionMoss.arpg`, `GreenMoss.arpg`, `Lichen.arpg`, `ShadowMoss.arpg`

### `assets/crimes/`

`Crimes.arpg`

### `assets/damagetypes/`

`DamageTypes.arpg`

### `assets/deeds/`

`Deeds.arpg`

### `assets/economies/`

`Economies.arpg`

### `assets/encounters/fame/`

`Admirer.arpg`, `AskName.arpg`, `BadName.arpg`, `Challenger.arpg`, `Doubter.arpg`, `FalseNameHeard.arpg`,
`GuardAsksName.arpg`, `KnelTo.arpg`, `KnownKing.arpg`, `MistakenFor.arpg`, `OnTheHouse.arpg`, `StepAside.arpg`

### `assets/encounters/guise/`

`ChildSeesMask.arpg`, `FalseGuard.arpg`, `FalseKing.arpg`, `FalseKingCaught.arpg`, `FalseNoble.arpg`, `FoundOut.arpg`,
`FoundOutKing.arpg`, `GuardDoubtsKing.arpg`, `GuardDoubtsNoble.arpg`, `GuardSeesThrough.arpg`, `HelpGuard.arpg`,
`KneelToFalse.arpg`, `MaskedCustomer.arpg`, `NobleAsked.arpg`, `RealOneTells.arpg`, `RulerSeesThrough.arpg`,
`ShowYourFace.arpg`, `WhoSworeYou.arpg`

### `assets/encounters/heart/`

`ChildHero.arpg`, `ChildQuestion.arpg`, `Confession.arpg`, `GiftBack.arpg`, `GiftSmall.arpg`, `Grief.arpg`,
`Grudge.arpg`, `Jealous.arpg`, `Lonely.arpg`, `Married.arpg`, `Matchmaker.arpg`, `Quarrel.arpg`, `Revenge.arpg`

### `assets/encounters/odd/`

`BetOnYou.arpg`, `EndIsNear.arpg`, `Haunted.arpg`, `OneWhoKnows.arpg`, `SaysNothing.arpg`, `Twins.arpg`, `Whistler.arpg`

### `assets/encounters/rank/`

`BribeGuard.arpg`, `Claimant.arpg`, `FlattererKing.arpg`, `FlattererLord.arpg`, `PaidWatch.arpg`, `PetitionBaron.arpg`,
`PetitionKing.arpg`, `PetitionKnight.arpg`, `PetitionLord.arpg`, `Recruiter.arpg`, `SmugglersOffer.arpg`

### `assets/encounters/road/`

`Beggar.arpg`, `CollectorBall.arpg`, `CollectorClover.arpg`, `CollectorHorse.arpg`, `CollectorKey.arpg`, `Dare.arpg`,
`Drunk.arpg`, `DrunkFight.arpg`, `FalseBeggar.arpg`, `LateWalker.arpg`, `LateWalkerSmallHours.arpg`,
`OutOfTheRain.arpg`, `Pickpocket.arpg`, `Preacher.arpg`, `PutItAway.arpg`, `Robber.arpg`, `TooCold.arpg`,
`WatchedStealing.arpg`, `Wonders.arpg`, `Wounded.arpg`

### `assets/encounters/wanted/`

`BountyHunter.arpg`, `Friend.arpg`, `GiveUp.arpg`, `KnowsFace.arpg`, `OutlawMet.arpg`, `OutlawPride.arpg`,
`PayBounty.arpg`, `PriceOfSilence.arpg`, `WarnOfOutlaw.arpg`, `WorkItOff.arpg`

### `assets/entities/`

`HumanoidEntity.arpg`

### `assets/features/humanoid/eyes/`

`HumanoidEyes.arpg`

### `assets/features/humanoid/hair/`

`AfroHair.arpg`, `AfroUnderHair.arpg`, `BobBandedHair.arpg`, `BobHair.arpg`, `BobUnderHair.arpg`, `BraidHair.arpg`,
`BraidUnderHair.arpg`, `BunHair.arpg`, `BuzzCutHair.arpg`, `CropBandedHair.arpg`, `CropHair.arpg`, `CropUnderHair.arpg`,
`LocsBandedHair.arpg`, `LocsHair.arpg`, `LocsUnderHair.arpg`, `LongStraightBandedHair.arpg`, `LongStraightHair.arpg`,
`LongStraightUnderHair.arpg`, `LongWavyBandedHair.arpg`, `LongWavyHair.arpg`, `LongWavyUnderHair.arpg`,
`LowPonytailHair.arpg`, `LowPonytailUnderHair.arpg`, `MohawkHair.arpg`, `PixieBandedHair.arpg`, `PixieHair.arpg`,
`PonytailHair.arpg`, `SidePartBandedHair.arpg`, `SidePartHair.arpg`, `SidePartUnderHair.arpg`, `SpikyHair.arpg`,
`SweptBackHair.arpg`, `TwinTailsHair.arpg`, `UndercutHair.arpg`

### `assets/features/humanoid/teeth/`

`HumanoidTeeth.arpg`

### `assets/fits/`

`Fits.arpg`

### `assets/fillings/house/`

`Bookshelf.arpg`, `Couch.arpg`, `Desk.arpg`, `Dresser.arpg`, `Meal.arpg`, `Nightstand.arpg`

### `assets/fillings/tavern/`

`Drinks.arpg`

### `assets/furnishings/away/`

`Fire.arpg`, `Pack.arpg`

### `assets/furnishings/beds/`

`KidsBunk.arpg`, `Large.arpg`, `Parents.arpg`, `Small.arpg`

### `assets/furnishings/chapel/`

`Pew.arpg`

### `assets/furnishings/farm/`

`Stores.arpg`

### `assets/furnishings/house/`

`Arms.arpg`, `Bench.arpg`, `Book.arpg`, `Bookshelf.arpg`, `Bowl.arpg`, `Broom.arpg`, `Bucket.arpg`, `Chair.arpg`,
`Couch.arpg`, `Cradle.arpg`, `Desk.arpg`, `Digging.arpg`, `Door.arpg`, `Dresser.arpg`, `Food.arpg`, `Hammering.arpg`,
`Hearth.arpg`, `Inkwell.arpg`, `Instrument.arpg`, `Keepsake.arpg`, `KitchenTable.arpg`, `Light.arpg`, `Mining.arpg`,
`Mug.arpg`, `Nightstand.arpg`, `Paper.arpg`, `Pillow.arpg`, `Pot.arpg`, `Purse.arpg`, `Rug.arpg`, `Shelf.arpg`,
`Sideboard.arpg`, `SmallTable.arpg`, `Storage.arpg`, `Table.arpg`, `Toy.arpg`, `Wardrobe.arpg`, `Woodcutting.arpg`

### `assets/furnishings/house/books/`

`Children.arpg`, `Devout.arpg`, `Poetry.arpg`, `Practical.arpg`, `Scholarly.arpg`, `Stories.arpg`

### `assets/furnishings/keep/`

`Banner.arpg`, `Seat.arpg`, `Table.arpg`

### `assets/furnishings/ship/`

`Bedding.arpg`, `Bench.arpg`, `Berth.arpg`, `Bookshelf.arpg`, `CabinChair.arpg`, `Cannon.arpg`, `CaptainsBed.arpg`,
`CaptainsChair.arpg`, `Chest.arpg`, `Door.arpg`, `GreatTable.arpg`, `Lamp.arpg`, `MessTable.arpg`, `Rug.arpg`,
`Sideboard.arpg`, `Stores.arpg`, `Stove.arpg`, `TableLight.arpg`, `WritingDesk.arpg`

### `assets/furnishings/shop/`

`Counter.arpg`, `Shelf.arpg`

### `assets/furnishings/smithy/`

`Anvil.arpg`, `Forge.arpg`, `Grindstone.arpg`, `Trough.arpg`

### `assets/furnishings/street/`

`Notice.arpg`

### `assets/furnishings/tavern/`

`Bench.arpg`, `Casks.arpg`, `LongTable.arpg`

### `assets/genders/`

`Genders.arpg`

### `assets/governments/`

`Governments.arpg`

### `assets/guises/`

`Guard.arpg`, `King.arpg`, `Noble.arpg`

### `assets/heraldries/`

`Courtly.arpg`

### `assets/histories/`

`Histories.arpg`

### `assets/instruments/`

`BaroqueAltoRecorder.arpg`, `BaroqueBassRecorder.arpg`, `BaroqueSopranoRecorder.arpg`, `BaroqueTenorRecorder.arpg`,
`Bassoon.arpg`, `CelloSection.arpg`, `Clarinet.arpg`, `ConcertHarp.arpg`, `Contrabass.arpg`, `DanTranh.arpg`,
`Flute.arpg`, `FolkHarp.arpg`, `FrameDrum.arpg`, `FrenchHorn.arpg`, `Glockenspiel.arpg`, `Harmonica.arpg`,
`Harpsichord.arpg`, `Kalimba.arpg`, `Marimba.arpg`, `Oboe.arpg`, `Ocarina.arpg`, `Piccolo.arpg`, `PipeOrgan.arpg`,
`PizzicatoStrings.arpg`, `Psaltery.arpg`, `RenaissanceOrgan.arpg`, `Strumstick.arpg`, `Tambourine.arpg`,
`TenorSaxophone.arpg`, `Timpani.arpg`, `Trombone.arpg`, `Trumpet.arpg`, `Tuba.arpg`, `TubularBells.arpg`,
`UprightPiano.arpg`, `Vibraphone.arpg`, `ViolaSection.arpg`, `Violin.arpg`, `ViolinSection.arpg`, `Xylophone.arpg`

### `assets/intents/`

`Intents.arpg`

### `assets/itemcategories/`

`ItemCategories.arpg`

### `assets/itempatterns/`

`Banner.arpg`, `BattleAxe.arpg`, `CoatOfPlates.arpg`, `Dagger.arpg`, `Hatchet.arpg`, `LiveryCloak.arpg`, `Pickaxe.arpg`,
`Shield.arpg`, `Shovel.arpg`, `Staff.arpg`, `Sword.arpg`, `WantedPoster.arpg`

### `assets/items/armor/`

`Armor.arpg`

### `assets/items/books/`

One file for each author of a book (the items only; the texts are the real works).

### `assets/items/clothing/`

`Clothing.arpg`

### `assets/items/consumables/`

`Consumables.arpg`

### `assets/items/containers/`

`Containers.arpg`

### `assets/items/flora/`

`Coverings.arpg`, `Seeds.arpg`, `Wild.arpg`

### `assets/items/furniture/`

`Furniture.arpg`

### `assets/items/household/`

`Household.arpg`

### `assets/items/instruments/`

`Instruments.arpg`

### `assets/items/jewelry/`

`Jewelry.arpg`

### `assets/items/materials/`

`Materials.arpg`

### `assets/items/misc/`

`Blueprints.arpg`, `Journals.arpg`, `Misc.arpg`, `RecipePapers.arpg`

### `assets/items/remains/`

`Remains.arpg`

### `assets/items/timber/`

`Logs.arpg`, `Planks.arpg`

### `assets/items/tools/`

`Tools.arpg`

### `assets/items/weapons/`

`Cannons.arpg`, `Weapons.arpg`

### `assets/items/workshop/`

`Pieces.arpg`, `Stations.arpg`

### `assets/landmarks/`

`Landmarks.arpg`


### `assets/languages/`

`License.txt`, `Village.arpg`, `Village_A.weights`, `Village_B.weights`, `Village_C.weights`

### `assets/layouts/`

`CanyonTrial.arpg`, `City.arpg`, `Crypt.arpg`, `GridCity.arpg`, `Hamlet.arpg`, `Ringed.arpg`, `Roadside.arpg`, `Town.arpg`, `Village.arpg`, `Waterside.arpg`

### `assets/lessons/`

`Lessons.arpg`

### `assets/livings/`

`Adventurer.arpg`, `Drifter.arpg`, `InnGuest.arpg`, `Lodger.arpg`, `Outlaw.arpg`, `Peddler.arpg`, `RoughSleeper.arpg`,
`Squatter.arpg`, `Student.arpg`, `Wanderer.arpg`

### `assets/loottables/containers/`

`HouseChest.arpg`, `KeepChest.arpg`, `MinersCache.arpg`, `ShipStores.arpg`, `SmugglersStash.arpg`, `TavernChest.arpg`

### `assets/loottables/gathering/`

`Bramble.arpg`, `Clover.arpg`, `DryStalks.arpg`, `ForestFloor.arpg`, `Grain.arpg`, `Heather.arpg`, `Highland.arpg`,
`Lichen.arpg`, `Meadow.arpg`, `Moonlit.arpg`, `Reeds.arpg`, `Wildflowers.arpg`

### `assets/loottables/gear/`

`CaptainOutfit.arpg`, `ChiefOutfit.arpg`, `ComfortableOutfit.arpg`, `FalseKingOutfit.arpg`, `FalseNobleOutfit.arpg`,
`GuardArms.arpg`, `GuardOutfit.arpg`, `GuardShield.arpg`, `HighPriestOutfit.arpg`, `MerchantPrinceOutfit.arpg`,
`MinerOutfit.arpg`, `NobleOutfit.arpg`, `PoorOutfit.arpg`, `PriestOutfit.arpg`, `RichOutfit.arpg`, `RoyalOutfit.arpg`,
`SmugglerOutfit.arpg`, `StartingOutfit.arpg`, `VillagerOutfit.arpg`

### `assets/loottables/npcs/`

`Adventurer.arpg`, `Bandit.arpg`, `Guard.arpg`, `Miner.arpg`, `Noble.arpg`, `Peddler.arpg`, `Smuggler.arpg`,
`Villager.arpg`

### `assets/lores/`

`Lores.arpg`

### `assets/materials/characters/`

`CharacterEyeMaterial.arpg`, `CharacterTeethMaterial.arpg`, `StandardCharacterMaterial.arpg`

### `assets/materials/debug/`

`DebugCameraOrientationBaseMaterial.arpg`, `DebugCameraOrientationHUDMaterial.arpg`, `DebugUVMaterial.arpg`

### `assets/materials/editor/`

`CharacterMeshOverlayMaterial.arpg`, `CharacterViewCharacterMaterial.arpg`, `CharacterViewGridMaterial.arpg`,
`GlobeSpaceMaterial.arpg`, `StarMapMaterial.arpg`,
`CharacterViewMarkerMaterial.arpg`, `CharacterViewMarkerSelectedMaterial.arpg`, `ItemEditorCursorEraseMaterial.arpg`,
`ItemEditorCursorPaintMaterial.arpg`, `ItemEditorCursorPlaceMaterial.arpg`, `ItemEditorGridMaterial.arpg`,
`ItemEditorModelMaterial.arpg`, `ItemEditorStampBuildMaterial.arpg`, `ItemEditorStampDigMaterial.arpg`,
`ImageEditorMaterial.arpg`, `MaterialViewerMaterial.arpg`, `PlacementIconMaterial.arpg`,
`RecorderTransitionMaterial.arpg`, `ShipViewerMaterial.arpg`, `ShipViewerPaintedMaterial.arpg`,
`TreeImpostorBakeBarkMaterial.arpg`, `TreeImpostorBakeLeafMaterial.arpg`, `TreeViewerBarkMaterial.arpg`,
`TreeViewerImpostorMaterial.arpg`, `TreeViewerLeafMaterial.arpg`, `UVEditorBackgroundMaterial.arpg`,
`UVEditorOverlayMaterial.arpg`, `VoxelPreviewEntranceMaterial.arpg`, `VoxelPreviewExitMaterial.arpg`,
`VoxelPreviewHighlightMaterial.arpg`,
`WorldEditorBrushMaterial.arpg`, `WorldEditorGlobeMaterial.arpg`, `WorldEditorHeightMaterial.arpg`,
`WorldEditorImageMaterial.arpg`, `WorldMapGlobeTileMaterial.arpg`, `WorldMapMarkerMaterial.arpg`, `WorldMapTileMaterial.arpg`

### `assets/materials/menus/`

`BookSpreadMaterial.arpg`

### `assets/materials/fonts/`

`StandardFontMaterial.arpg`

### `assets/materials/items/`

`EquipmentItemMaterial.arpg`, `EquipmentPaintedItemMaterial.arpg`, `HeatedItemMaterial.arpg`,
`InventoryItemMaterial.arpg`, `InventoryPaintedItemMaterial.arpg`, `InventoryVehicleMaterial.arpg`,
`StandardItemMaterial.arpg`, `StandardPaintedItemMaterial.arpg`, `TierFrameMaterial.arpg`, `VehicleItemMaterial.arpg`,
`VehiclePaintedItemMaterial.arpg`

### `assets/materials/liquid/`

`MacroWaterMaterial.arpg`, `UnderwaterMaterial.arpg`, `WaterMaterial.arpg`

### `assets/materials/particles/`

`BubbleMaterial.arpg`, `LeafMaterial.arpg`, `PuffMaterial.arpg`, `WaterfallSprayMaterial.arpg`, `WindLineMaterial.arpg`

### `assets/materials/placement/`

`PlacementBreakMaterial.arpg`, `PlacementGhostRefusedMaterial.arpg`, `PlacementGhostValidMaterial.arpg`,
`PlacementRefusedMaterial.arpg`, `PlacementValidMaterial.arpg`

### `assets/materials/postprocessing/`

`LightingMaterial.arpg`, `PostBlurMaterial.arpg`, `PostCompositeMaterial.arpg`, `PostPrefilterMaterial.arpg`,
`SSAOMaterial.arpg`

### `assets/materials/shipwright/`

`ShipwrightPaperMaterial.arpg`

### `assets/materials/sky/`

`SquintMaterial.arpg`, `StandardSkyMaterial.arpg`

### `assets/materials/sprites/`

`StandardSpriteMaterial.arpg`

### `assets/materials/surface/`

`MacroTerrainMaterial.arpg`, `StandardSurfaceMaterial.arpg`

### `assets/materials/thermal/`

`ThermalMaterial.arpg`

### `assets/materials/trees/`

`TreeBarkFallingMaterial.arpg`, `TreeBarkMaterial.arpg`, `TreeImpostorMaterial.arpg`, `TreeLeafFallingMaterial.arpg`,
`TreeLeafMaterial.arpg`

### `assets/materials/util/`

`BlitMaterial.arpg`

### `assets/materials/vehicles/`

`ShieldMaterial.arpg`

### `assets/materials/vitality/`

`VitalityMaterial.arpg`

### `assets/materials/weather/`

`PrecipitationMaterial.arpg`, `WeatherMaterial.arpg`

### `assets/menus/`

`BookMenu.arpg`, `BuildYard.arpg`, `Character.arpg`, `CharacterCreator.arpg`, `Dialogue.arpg`, `Easel.arpg`, `HUD.arpg`,
`Inventory.arpg`, `Launcher.arpg`, `MainMenu.arpg`, `PauseMenu.arpg`, `PhotoMode.arpg`,
`Settings.arpg`, `Shipwright.arpg`, `ShopMenu.arpg`, `SongbookMenu.arpg`, `StructureBench.arpg`, `StructureTable.arpg`,
`Workshop.arpg`

### `assets/menus/editor/`

`AnimationEditor.arpg`, `AnimationTreeEditor.arpg`, `ArchitectureBuilder.arpg`, `ArpgViewer.arpg`,
`LanguageTrainer.arpg`, `LayoutPlanner.arpg`, `LoreEditor.arpg`, `ConstructEditor.arpg`,
`BiomePlanner.arpg`, `BiomeViewer.arpg`, `Brushes.arpg`, `CameraPlanner.arpg`, `CharacterEditor.arpg`,
`CommandConsole.arpg`, `Console.arpg`, `DevInfo.arpg`, `DialogueTrainer.arpg`, `EditorWindow.arpg`, `Filters.arpg`,
`ImageEditor.arpg`, `InfoDialog.arpg`, `ItemEditor.arpg`, `Layers.arpg`, `MaterialViewer.arpg`, `Materials.arpg`,
`NewImageDialog.arpg`, `NoteLibrary.arpg`, `Palette.arpg`, `Profiler.arpg`, `Properties.arpg`, `PropertyRows.arpg`,
`Recorder.arpg`, `SceneAssets.arpg`, `SettlementPlanner.arpg`, `ShipViewer.arpg`, `ShipwrightPalette.arpg`, `SoundLibrary.arpg`,
`Stamps.arpg`, `StyleBuilder.arpg`,
`TabFrame.arpg`,
`Timeline.arpg`, `Tools.arpg`, `Transitions.arpg`, `TreePlanner.arpg`, `TreeViewer.arpg`, `ViewGizmo.arpg`,
`WorldEditor.arpg`, `WorldMap.arpg`

### `assets/menus/util/`

`Containers.arpg`, `GenericButtons.arpg`, `Hierarchy.arpg`, `MenuToolBar.arpg`

### `assets/mesh/characters/humanoid/`

`HumanoidEyesMesh.arpg`, `HumanoidFemaleMesh.arpg`, `HumanoidMaleMesh.arpg`, `HumanoidTeethMesh.arpg`

### `assets/mesh/characters/humanoid/hair/`

`AfroHairMesh.arpg`, `AfroUnderHairMesh.arpg`, `BobBandedHairMesh.arpg`, `BobHairMesh.arpg`, `BobUnderHairMesh.arpg`,
`BraidHairMesh.arpg`, `BraidUnderHairMesh.arpg`, `BunHairMesh.arpg`, `BuzzCutHairMesh.arpg`, `CropBandedHairMesh.arpg`,
`CropHairMesh.arpg`, `CropUnderHairMesh.arpg`, `LocsBandedHairMesh.arpg`, `LocsHairMesh.arpg`, `LocsUnderHairMesh.arpg`,
`LongStraightBandedHairMesh.arpg`, `LongStraightHairMesh.arpg`, `LongStraightUnderHairMesh.arpg`,
`LongWavyBandedHairMesh.arpg`, `LongWavyHairMesh.arpg`, `LongWavyUnderHairMesh.arpg`, `LowPonytailHairMesh.arpg`,
`LowPonytailUnderHairMesh.arpg`, `MohawkHairMesh.arpg`, `PixieBandedHairMesh.arpg`, `PixieHairMesh.arpg`,
`PonytailHairMesh.arpg`, `SidePartBandedHairMesh.arpg`, `SidePartHairMesh.arpg`, `SidePartUnderHairMesh.arpg`,
`SpikyHairMesh.arpg`, `SweptBackHairMesh.arpg`, `TwinTailsHairMesh.arpg`, `UndercutHairMesh.arpg`

### `assets/mesh/editor/`

`CharacterMeshOverlayVAO.arpg`, `CharacterViewBoneOctahedral.arpg`, `CharacterViewBoneSphere.arpg`,
`CharacterViewGrid.arpg`, `CharacterViewMarker.arpg`, `EditorViewportQuad.arpg`, `ItemEditorCursor.arpg`,
`ItemEditorGrid.arpg`

### `assets/mesh/fonts/`

`FontMesh.arpg`

### `assets/mesh/items/armor/`

`IronBreastplate.arpg`, `IronGauntlet.arpg`, `IronGreave.arpg`, `IronHelm.arpg`, `IronPauldron.arpg`,
`LeatherBelt.arpg`, `LeatherBoot.arpg`, `LeatherBracer.arpg`

### `assets/mesh/items/clothing/`

`ClothMask.arpg`, `CrimsonCloak.arpg`, `Crown.arpg`, `LinenCoif.arpg`, `LinenHeadband.arpg`, `LinenPants.arpg`,
`LinenShirt.arpg`, `MummersCrown.arpg`, `SpaceHelmet.arpg`, `SpaceSuit.arpg`, `StrawHat.arpg`, `WoolHood.arpg`

### `assets/mesh/items/consumables/`

`Apple.arpg`, `AppleTart.arpg`, `BreadLoaf.arpg`, `CoolingDraught.arpg`, `EmptyFlask.arpg`, `EmptyOxygenTank.arpg`,
`FortuneDraught.arpg`, `HealthPotion.arpg`, `MushroomStew.arpg`, `OxygenTank.arpg`, `Porridge.arpg`,
`StoneskinDraught.arpg`, `SwiftnessDraught.arpg`, `WarmingDraught.arpg`, `WaterFlask.arpg`

### `assets/mesh/items/containers/`

`CanvasRucksack.arpg`, `CoinPouch.arpg`, `ExpeditionPack.arpg`, `LeatherSatchel.arpg`, `OakChest.arpg`,
`TravelersPack.arpg`

### `assets/mesh/items/flora/`

`AcaciaPod.arpg`, `Acorn.arpg`, `AzureSeed.arpg`, `BaobabSeed.arpg`, `Beechnut.arpg`, `BirchSeed.arpg`,
`BlushSeed.arpg`, `BrambleBerries.arpg`, `CherryPit.arpg`, `Coconut.arpg`, `CypressCone.arpg`, `DateStone.arpg`,
`ElvenAcorn.arpg`, `EmberSeed.arpg`, `FieldMushroom.arpg`, `FlaxStalks.arpg`, `FourLeafClover.arpg`, `Hazelnut.arpg`,
`HeatherSprig.arpg`, `JuniperBerry.arpg`, `LichenScrap.arpg`, `MangrovePropagule.arpg`, `MapleSamara.arpg`,
`MoisturePouch.arpg`, `MoonSeed.arpg`, `Moonbloom.arpg`, `PineCone.arpg`, `PoplarSeed.arpg`, `RedwoodCone.arpg`,
`SeedPouch.arpg`, `Snowbell.arpg`, `SporePouch.arpg`, `SpruceCone.arpg`, `Straw.arpg`, `WildGrain.arpg`,
`WillowCatkin.arpg`, `Yarrow.arpg`

### `assets/mesh/items/furniture/`

`Armchair.arpg`, `Banner.arpg`, `Barrel.arpg`, `Bedroll.arpg`, `Bench.arpg`, `Berth.arpg`, `Bookshelf.arpg`,
`CabinDoor.arpg`, `CabinDoorOpen.arpg`, `Candlestick.arpg`, `CaptainsBed.arpg`, `CaptainsChair.arpg`, `CargoCrate.arpg`,
`CoatRack.arpg`, `Couch.arpg`, `Counter.arpg`, `CrewBunk.arpg`, `Cupboard.arpg`, `DiningTable.arpg`, `DoubleBed.arpg`,
`DraftingTable.arpg`, `Dresser.arpg`, `Easel.arpg`, `Footstool.arpg`, `GalleyStove.arpg`, `GreatTable.arpg`,
`Lantern.arpg`, `LongTable.arpg`, `MetalTable.arpg`, `MouldedChair.arpg`, `Nightstand.arpg`, `OakChair.arpg`,
`OakDoor.arpg`, `OakDoorOpen.arpg`, `PanelLamp.arpg`, `Pew.arpg`, `RoundTable.arpg`, `Rug.arpg`, `ShopShelf.arpg`,
`Sideboard.arpg`, `SideTable.arpg`, `SingleBed.arpg`, `Stool.arpg`, `WantedPoster.arpg`, `Wardrobe.arpg`,
`WritingDesk.arpg`

### `assets/mesh/items/household/`

`Book.arpg`, `Broom.arpg`, `Bucket.arpg`, `CookingPot.arpg`, `Cradle.arpg`, `CrimsonPillow.arpg`, `Inkwell.arpg`,
`LinenPillow.arpg`, `Mug.arpg`, `WoodenBowl.arpg`, `WoodenHorse.arpg`

### `assets/mesh/items/household/books/`

`MiddleCrimson.arpg`, `MiddleForest.arpg`, `MiddleLeather.arpg`, `MiddleLinen.arpg`, `MiddleNavy.arpg`,
`MiddleUmber.arpg`, `ThickCrimson.arpg`, `ThickForest.arpg`, `ThickLeather.arpg`, `ThickLinen.arpg`, `ThickNavy.arpg`,
`ThickUmber.arpg`, `ThinCrimson.arpg`, `ThinForest.arpg`, `ThinLeather.arpg`, `ThinLinen.arpg`, `ThinNavy.arpg`,
`ThinUmber.arpg`

### `assets/mesh/items/instruments/`

`BaroqueAltoRecorder.arpg`, `BaroqueBassRecorder.arpg`, `BaroqueSopranoRecorder.arpg`, `BaroqueTenorRecorder.arpg`,
`Clarinet.arpg`, `Flute.arpg`, `FolkHarp.arpg`, `FrameDrum.arpg`, `FrenchHorn.arpg`, `Harmonica.arpg`, `Kalimba.arpg`,
`Oboe.arpg`, `Ocarina.arpg`, `Piccolo.arpg`, `Strumstick.arpg`, `Tambourine.arpg`, `Trumpet.arpg`, `Violin.arpg`

### `assets/mesh/items/jewelry/`

`AmethystRing.arpg`, `CopperRing.arpg`, `DiamondRing.arpg`, `EmeraldRing.arpg`, `GoldRing.arpg`, `RubyRing.arpg`,
`SapphireRing.arpg`, `SilverRing.arpg`

### `assets/mesh/items/materials/`

`AluminiumIngot.arpg`, `Amethyst.arpg`, `AntimonyIngot.arpg`, `BismuthIngot.arpg`, `BrassIngot.arpg`, `Charcoal.arpg`,
`ChromiumIngot.arpg`, `CircuitBoard.arpg`, `CobaltIngot.arpg`, `CopperIngot.arpg`, `CopperWire.arpg`,
`CrimsonCloth.arpg`, `Diamond.arpg`, `Emerald.arpg`, `Flour.arpg`, `GlassBottle.arpg`, `GlassPane.arpg`,
`GoldIngot.arpg`, `Gunpowder.arpg`, `IronIngot.arpg`, `LeadIngot.arpg`, `LeatherHide.arpg`, `LinenCloth.arpg`,
`LinenThread.arpg`, `MagnesiumIngot.arpg`, `ManganeseIngot.arpg`, `MolybdenumIngot.arpg`, `Nails.arpg`,
`NickelIngot.arpg`, `OakPlank.arpg`, `Paper.arpg`, `PlasticPellets.arpg`, `PlasticSheet.arpg`, `PlatinumIngot.arpg`,
`RawHide.arpg`, `Ruby.arpg`, `Sailcloth.arpg`, `Sapphire.arpg`, `SiliconIngot.arpg`, `SiliconWafer.arpg`,
`SilverIngot.arpg`, `Tallow.arpg`, `TinIngot.arpg`, `TitaniumIngot.arpg`, `TungstenIngot.arpg`, `UraniumIngot.arpg`,
`WoolCloth.arpg`, `WoolFleece.arpg`, `WoolYarn.arpg`, `ZincIngot.arpg`

### `assets/mesh/items/misc/`

`DryIceSnowball.arpg`, `GoldCoin.arpg`, `Lockpick.arpg`, `NitrogenSnowball.arpg`, `OldKey.arpg`, `RolledMap.arpg`,
`SilverCoin.arpg`, `Snowball.arpg`, `Torch.arpg`

### `assets/mesh/items/parts/banners/`

`AnchorCharge.arpg`, `BannerCloth.arpg`, `BendDivision.arpg`, `BorderDivision.arpg`, `ChiefDivision.arpg`,
`CrescentCharge.arpg`, `CrossDivision.arpg`, `CrownCharge.arpg`, `FessDivision.arpg`, `HammerCharge.arpg`,
`KeyCharge.arpg`, `PaleDivision.arpg`, `PlainDivision.arpg`, `RoseCharge.arpg`, `SaltireDivision.arpg`,
`StarCharge.arpg`, `SunCharge.arpg`, `SwordCharge.arpg`, `TowerCharge.arpg`, `TreeCharge.arpg`, `WheelCharge.arpg`

### `assets/mesh/items/parts/battleaxes/`

`CarvedGreatHaft.arpg`, `ChainedHaft.arpg`, `CrescentHead.arpg`, `OathHaft.arpg`, `ReaverHead.arpg`, `RuneHead.arpg`,
`TwinHead.arpg`

### `assets/mesh/items/parts/daggers/`

`DaggerBallPommel.arpg`, `DaggerBandedGrip.arpg`, `DaggerCrossGuard.arpg`, `DaggerDiscGuard.arpg`,
`DaggerHornGuard.arpg`, `DaggerJewelPommel.arpg`, `DaggerRibbedGrip.arpg`, `DaggerScentPommel.arpg`,
`DaggerWheelPommel.arpg`, `DaggerWingGuard.arpg`, `DaggerWrappedGrip.arpg`, `KrisBlade.arpg`, `LeafDagger.arpg`,
`RondelBlade.arpg`, `RuneDagger.arpg`, `TalonBlade.arpg`

### `assets/mesh/items/parts/hatchets/`

`BeardedHead.arpg`, `BoundHaft.arpg`, `CarvedHaft.arpg`, `FellingHead.arpg`, `MoonHead.arpg`, `TrailHead.arpg`,
`WrappedHaft.arpg`

### `assets/mesh/items/parts/livery/`

`CoatOfPlates.arpg`, `LiveryCloak.arpg`

### `assets/mesh/items/parts/picks/`

`BoundMinerHaft.arpg`, `CrescentPick.arpg`, `MattockHead.arpg`, `MinerHaft.arpg`, `MinerHead.arpg`, `QuarryHead.arpg`,
`WrappedMinerHaft.arpg`

### `assets/mesh/items/parts/posters/`

`BareNails.arpg`, `CoveredNails.arpg`, `ManPortrait.arpg`, `NoticePortrait.arpg`, `PosterSheet.arpg`,
`WomanPortrait.arpg`

### `assets/mesh/items/parts/shields/`

`BucklerShield.arpg`, `DomeBoss.arpg`, `HeaterShield.arpg`, `JewelBoss.arpg`, `KiteShield.arpg`, `RoundShield.arpg`,
`SpikeBoss.arpg`, `StarBoss.arpg`, `TowerShield.arpg`

### `assets/mesh/items/parts/shovels/`

`CrossHaft.arpg`, `HeartBlade.arpg`, `LoopHaft.arpg`, `SpadeBlade.arpg`, `SquareBlade.arpg`, `TrenchBlade.arpg`,
`WrappedSpadeHaft.arpg`

### `assets/mesh/items/parts/staffs/`

`BandedShaft.arpg`, `CapHead.arpg`, `CrookHead.arpg`, `CrystalHead.arpg`, `GnarledShaft.arpg`, `KnobFoot.arpg`,
`MoonStaffHead.arpg`, `PlainShaft.arpg`, `ShodFoot.arpg`, `SpikeFoot.arpg`, `SpiralShaft.arpg`, `TalonHead.arpg`

### `assets/mesh/items/parts/swords/`

`ArmingBlade.arpg`, `BallPommel.arpg`, `BandedGrip.arpg`, `CrossGuard.arpg`, `DiscGuard.arpg`, `FalchionBlade.arpg`,
`FlameBlade.arpg`, `HornGuard.arpg`, `JewelPommel.arpg`, `KnightBlade.arpg`, `KnuckleGuard.arpg`, `LeafBlade.arpg`,
`RibbedGrip.arpg`, `RuneBlade.arpg`, `SabreBlade.arpg`, `ScentPommel.arpg`, `WheelPommel.arpg`, `WingGuard.arpg`,
`WrappedGrip.arpg`

### `assets/mesh/items/timber/`

`AcaciaGreatLog.arpg`, `AcaciaLargeLog.arpg`, `AcaciaLog.arpg`, `AcaciaPlank.arpg`, `AcaciaSmallLog.arpg`,
`AzurewoodGreatLog.arpg`, `AzurewoodLargeLog.arpg`, `AzurewoodLog.arpg`, `AzurewoodPlank.arpg`,
`AzurewoodSmallLog.arpg`, `BaobabGreatLog.arpg`, `BaobabLargeLog.arpg`, `BaobabLog.arpg`, `BaobabPlank.arpg`,
`BaobabSmallLog.arpg`, `BeechGreatLog.arpg`, `BeechLargeLog.arpg`, `BeechLog.arpg`, `BeechPlank.arpg`,
`BeechSmallLog.arpg`, `BirchGreatLog.arpg`, `BirchLargeLog.arpg`, `BirchLog.arpg`, `BirchPlank.arpg`,
`BirchSmallLog.arpg`, `BlushwoodGreatLog.arpg`, `BlushwoodLargeLog.arpg`, `BlushwoodLog.arpg`, `BlushwoodPlank.arpg`,
`BlushwoodSmallLog.arpg`, `CherryGreatLog.arpg`, `CherryLargeLog.arpg`, `CherryLog.arpg`, `CherryPlank.arpg`,
`CherrySmallLog.arpg`, `CypressGreatLog.arpg`, `CypressLargeLog.arpg`, `CypressLog.arpg`, `CypressPlank.arpg`,
`CypressSmallLog.arpg`, `ElvenheartGreatLog.arpg`, `ElvenheartLargeLog.arpg`, `ElvenheartLog.arpg`,
`ElvenheartPlank.arpg`, `ElvenheartSmallLog.arpg`, `EmberbarkGreatLog.arpg`, `EmberbarkLargeLog.arpg`,
`EmberbarkLog.arpg`, `EmberbarkPlank.arpg`, `EmberbarkSmallLog.arpg`, `HazelLog.arpg`, `HazelPlank.arpg`,
`HazelSmallLog.arpg`, `JuniperLog.arpg`, `JuniperPlank.arpg`, `JuniperSmallLog.arpg`, `MangroveGreatLog.arpg`,
`MangroveLargeLog.arpg`, `MangroveLog.arpg`, `MangrovePlank.arpg`, `MangroveSmallLog.arpg`, `MapleGreatLog.arpg`,
`MapleLargeLog.arpg`, `MapleLog.arpg`, `MaplePlank.arpg`, `MapleSmallLog.arpg`, `MoonsilverGreatLog.arpg`,
`MoonsilverLargeLog.arpg`, `MoonsilverLog.arpg`, `MoonsilverPlank.arpg`, `MoonsilverSmallLog.arpg`, `OakGreatLog.arpg`,
`OakLargeLog.arpg`, `OakLog.arpg`, `OakSmallLog.arpg`, `PalmGreatLog.arpg`, `PalmLargeLog.arpg`, `PalmLog.arpg`,
`PalmPlank.arpg`, `PalmSmallLog.arpg`, `PineGreatLog.arpg`, `PineLargeLog.arpg`, `PineLog.arpg`, `PinePlank.arpg`,
`PineSmallLog.arpg`, `PoplarGreatLog.arpg`, `PoplarLargeLog.arpg`, `PoplarLog.arpg`, `PoplarPlank.arpg`,
`PoplarSmallLog.arpg`, `RedwoodGreatLog.arpg`, `RedwoodLargeLog.arpg`, `RedwoodLog.arpg`, `RedwoodPlank.arpg`,
`RedwoodSmallLog.arpg`, `SpruceGreatLog.arpg`, `SpruceLargeLog.arpg`, `SpruceLog.arpg`, `SprucePlank.arpg`,
`SpruceSmallLog.arpg`, `WillowGreatLog.arpg`, `WillowLargeLog.arpg`, `WillowLog.arpg`, `WillowPlank.arpg`,
`WillowSmallLog.arpg`

### `assets/mesh/items/tools/`

`Axe.arpg`, `Hammer.arpg`, `Knife.arpg`, `Needle.arpg`, `Pickaxe.arpg`, `Saw.arpg`, `Shovel.arpg`, `SnowShovel.arpg`,
`SolderingIron.arpg`, `Tongs.arpg`

### `assets/mesh/items/weapons/`

`BattleAxe.arpg`, `Cannonball.arpg`, `IronCannon.arpg`, `IronDagger.arpg`, `IronSword.arpg`, `OakShield.arpg`,
`OakStaff.arpg`

### `assets/mesh/items/workshop/`

`AirPlant.arpg`, `AlchemyTable.arpg`, `Anvil.arpg`, `AxeBlank.arpg`, `BareBoard.arpg`, `Boards.arpg`,
`BrewingFlask.arpg`, `ChoppedFood.arpg`, `CookingHearth.arpg`, `CurvedPlate.arpg`, `CutLeather.arpg`, `CutLinen.arpg`,
`CutWool.arpg`, `DaggerBlank.arpg`, `Dough.arpg`, `DyeBath.arpg`, `ElectronicsBench.arpg`, `Embers.arpg`, `Forge.arpg`,
`Furnace.arpg`, `GlassBubble.arpg`, `GrainHeap.arpg`, `Grindstone.arpg`, `HalfCloth.arpg`, `HalvedLog.arpg`,
`HammerBlank.arpg`, `HelmBowl.arpg`, `IronBar.arpg`, `IronPlate.arpg`, `IronRod.arpg`, `IronSheet.arpg`,
`JewelersBench.arpg`, `Loom.arpg`, `MeltedMetal.arpg`, `MoltenPlastic.arpg`, `Mortar.arpg`, `MouldingPress.arpg`,
`PickBlank.arpg`, `Refinery.arpg`, `RingBlank.arpg`, `RoughGem.arpg`, `SawBlank.arpg`, `Sawhorse.arpg`,
`SewingTable.arpg`, `ShovelBlank.arpg`, `SimmeringPot.arpg`, `SlicedSilicon.arpg`, `SoakedHide.arpg`, `SpunFibre.arpg`,
`SquaredLog.arpg`, `StitchedLeather.arpg`, `StitchedLinen.arpg`, `StitchedWool.arpg`, `StoneCourse.arpg`,
`StoneWall.arpg`, `StraightenedStraw.arpg`, `SwordBlank.arpg`, `TanningRack.arpg`, `TimberBody.arpg`,
`TimberFrame.arpg`, `TongsBlank.arpg`, `Warp.arpg`, `WaterTrough.arpg`, `WireCoil.arpg`, `Workbench.arpg`

### `assets/mesh/shipwright/`

`ShipwrightQuad.arpg`

### `assets/mesh/sprites/`

`SpriteMesh.arpg`

### `assets/mesh/util/`

`BlitMesh.arpg`, `PlanarPass.arpg`

### `assets/mesh/util/vao/`

`ChunkVAO.arpg`, `ItemVAO.arpg`, `MacroVAO.arpg`, `MacroWaterVAO.arpg`, `PaintedItemVAO.arpg`, `ParticleVAO.arpg`,
`QuadVAO.arpg`, `SubVoxelVAO.arpg`

### `assets/mesh/worn/armor/`

`CoatOfPlates` (`Female`, `Male`), `IronBreastplate` (`Female`, `Male`), `IronGauntlet`, `IronGreave` and `IronPauldron`
(`LeftFemale`, `LeftMale`, `RightFemale`, `RightMale`), `IronHelm`, `LeatherBelt` (`Female`, `Male`), `LeatherBoot` and
`LeatherBracer` (`LeftFemale`, `LeftMale`, `RightFemale`, `RightMale`), all `.arpg`

### `assets/mesh/worn/clothing/`

`.arpg`, `ClothMask.arpg`, `CrimsonCloak`, `Crown.arpg`, `Female`, `LinenCoif`, `LinenHeadband`, `LinenPants`,
`LinenShirt`, `Male`, `MummersCrown.arpg`, `SpaceHelmet.arpg`, `SpaceSuitFemale.arpg`, `SpaceSuitMale.arpg`, `StrawHat`,
`WoolHood.arpg`

### `assets/moods/`

`Moods.arpg`

### `assets/namings/kingdoms/`

`Clans.arpg`, `Commonwealth.arpg`, `Kingdom.arpg`, `League.arpg`, `See.arpg`

### `assets/namings/places/desert/`

`Desert.arpg`, `Dune.arpg`, `Playa.arpg`, `SaltDome.arpg`, `SaltFlat.arpg`, `SaltLake.arpg`

### `assets/namings/places/fire/`

`Ashland.arpg`, `CinderCone.arpg`, `Crater.arpg`, `Fumarole.arpg`, `Geyser.arpg`, `LavaFlow.arpg`

### `assets/namings/places/hills/`

`Arch.arpg`, `Badland.arpg`, `Barrow.arpg`, `Butte.arpg`, `Fell.arpg`, `Hill.arpg`, `Hoodoo.arpg`, `Karst.arpg`,
`Knoll.arpg`, `Mesa.arpg`, `Monadnock.arpg`, `Moraine.arpg`, `Ridge.arpg`, `Ruin.arpg`, `Scarp.arpg`, `Tepui.arpg`,
`Tor.arpg`

### `assets/namings/places/ice/`

`Crevasse.arpg`, `Glacier.arpg`, `IceDome.arpg`, `IceField.arpg`, `Icefall.arpg`, `Nunatak.arpg`, `Pingo.arpg`,
`PressureRidge.arpg`

### `assets/namings/places/isles/`

`Cay.arpg`, `FireIsle.arpg`, `Isle.arpg`, `Key.arpg`, `ReedIsle.arpg`, `Skerry.arpg`, `Stack.arpg`

### `assets/namings/places/mountains/`

`Cirque.arpg`, `Crag.arpg`, `Gorge.arpg`, `Mountain.arpg`, `Ravine.arpg`, `Saddle.arpg`, `Scree.arpg`, `Spire.arpg`

### `assets/namings/places/plains/`

`Alp.arpg`, `Down.arpg`, `Meadow.arpg`, `Moor.arpg`, `Plain.arpg`, `Savanna.arpg`, `Steppe.arpg`, `Terrace.arpg`,
`Tundra.arpg`, `Vale.arpg`, `Vineyard.arpg`

### `assets/namings/places/sea/`

`Abyss.arpg`, `Iceberg.arpg`, `Kelp.arpg`, `Pit.arpg`, `Reef.arpg`, `Rift.arpg`, `Seamount.arpg`, `Shoal.arpg`,
`Vent.arpg`, `Wreck.arpg`

### `assets/namings/places/space/`

`Basin.arpg`, `ColdTrap.arpg`, `Crater.arpg`, `Dune.arpg`, `Highland.arpg`, `Lava.arpg`, `Mare.arpg`, `Plain.arpg`,
`PolarCap.arpg`, `Ray.arpg`, `Tessera.arpg`, `Volcano.arpg`

### `assets/namings/places/water/`

`Cenote.arpg`, `Deep.arpg`, `Delta.arpg`, `Fen.arpg`, `Kettle.arpg`, `Lagoon.arpg`, `Levee.arpg`, `Loch.arpg`,
`Mere.arpg`, `Mire.arpg`, `Oasis.arpg`, `Oxbow.arpg`, `Pool.arpg`, `Shallow.arpg`

### `assets/namings/places/woods/`

`Clearing.arpg`, `Forest.arpg`, `Grove.arpg`, `Jungle.arpg`, `Mangrove.arpg`, `Pinewood.arpg`, `Taiga.arpg`

### `assets/namings/provinces/`

`Isles.arpg`, `Land.arpg`

### `assets/namings/settlements/`

`Canyon.arpg`, `Crypt.arpg`, `Town.arpg`, `Waterside.arpg`

### `assets/namings/tongues/`

`Aldermeric.arpg`, `Astral.arpg`, `Aurelian.arpg`, `Norren.arpg`, `Qadiri.arpg`, `Sylvan.arpg`, `Varskan.arpg`,
`Veyan.arpg`

### `assets/namings/waters/`

`Legend.arpg`, `Ocean.arpg`

### `assets/needs/`

`Needs.arpg`

### `assets/npcs/`

`Adventurer.arpg`, `Bandit.arpg`, `Blacksmith.arpg`, `Captain.arpg`, `Chancellor.arpg`, `Chief.arpg`, `Governor.arpg`,
`Guard.arpg`, `Headman.arpg`, `HighPriest.arpg`, `King.arpg`, `Lord.arpg`, `Mayor.arpg`, `MerchantPrince.arpg`,
`Miner.arpg`, `Peddler.arpg`, `Priest.arpg`, `Prior.arpg`, `Professor.arpg`, `Shopkeeper.arpg`, `Smuggler.arpg`,
`Villager.arpg`

### `assets/particles/`

`Particles.arpg`

### `assets/planets/` (definitions)

`Jupiter.arpg`, `Luna.arpg`, `Mars.arpg`, `Mercury.arpg`, `Neptune.arpg`, `Pluto.arpg`, `Saturn.arpg`,
`TerraArcana.arpg`, `Uranus.arpg`, `Venus.arpg`

### `assets/phrases/`

`Phrases.arpg`

### `assets/possessions/`

`Arms.arpg`, `Axe.arpg`, `Bed.arpg`, `Bench.arpg`, `Book.arpg`, `Bookshelf.arpg`, `Broom.arpg`, `Bucket.arpg`,
`Chair.arpg`, `Chest.arpg`, `ChildBunk.arpg`, `CookingPot.arpg`, `Counter.arpg`, `Cradle.arpg`, `Desk.arpg`,
`EldersBed.arpg`, `Hammer.arpg`, `Instrument.arpg`, `Light.arpg`, `ParentsBed.arpg`, `Pickaxe.arpg`, `Purse.arpg`,
`Rug.arpg`, `Shovel.arpg`, `SideTable.arpg`, `Sideboard.arpg`, `Table.arpg`, `Toy.arpg`

### `assets/photofilters/`

`PhotoFilters.arpg`

### `assets/processingpasses/`

`DebugCameraOrientationBase.arpg`, `DebugCameraOrientationHUD.arpg`, `DebugUV.arpg`, `Lighting.arpg`, `PostBlur.arpg`,
`PostComposite.arpg`, `PostPrefilter.arpg`, `Precipitation.arpg`, `SSAO.arpg`, `Sky.arpg`, `Squint.arpg`,
`Thermal.arpg`, `Underwater.arpg`, `Vitality.arpg`, `Weather.arpg`

### `assets/professions/`

`Professions.arpg`

### `assets/quickreplies/`

`QuickReplies.arpg`

### `assets/races/`

`Human.arpg`

### `assets/ranks/`

`Ranks.arpg`

### `assets/recipes/armor/`

`Breastplate.arpg`, `Gauntlet.arpg`, `Greave.arpg`, `Helm.arpg`, `LeatherBelt.arpg`, `LeatherBoot.arpg`,
`LeatherBracer.arpg`, `Pauldron.arpg`

### `assets/recipes/bags/`

`CanvasRucksack.arpg`, `CoinPouch.arpg`, `ExpeditionPack.arpg`, `LeatherSatchel.arpg`, `TravelersPack.arpg`

### `assets/recipes/cloth/`

`CrimsonCloth.arpg`, `Leather.arpg`, `LinenCloth.arpg`, `LinenThread.arpg`, `Sailcloth.arpg`, `WoolCloth.arpg`,
`WoolYarn.arpg`

### `assets/recipes/clothing/`

`CrimsonCloak.arpg`, `LinenCoif.arpg`, `LinenHeadband.arpg`, `LinenPants.arpg`, `LinenShirt.arpg`, `SpaceHelmet.arpg`,
`SpaceSuit.arpg`, `StrawHat.arpg`

### `assets/recipes/draughts/`

`CoolingDraught.arpg`, `FortuneDraught.arpg`, `HealthPotion.arpg`, `StoneskinDraught.arpg`, `SwiftnessDraught.arpg`,
`WarmingDraught.arpg`

### `assets/recipes/electronics/`

`CircuitBoard.arpg`, `CopperWire.arpg`, `SiliconWafer.arpg`

### `assets/recipes/food/`

`AppleTart.arpg`, `BreadLoaf.arpg`, `Flour.arpg`, `MushroomStew.arpg`, `Porridge.arpg`

### `assets/recipes/furniture/`

`ArchitectsTable.arpg`, `Armchair.arpg`, `Barrel.arpg`, `Bedroll.arpg`, `Bench.arpg`, `Berth.arpg`, `Bookshelf.arpg`,
`BuildersBench.arpg`, `CabinDoor.arpg`, `Candlestick.arpg`, `CaptainsBed.arpg`, `CaptainsChair.arpg`, `CargoCrate.arpg`,
`CoatRack.arpg`, `Counter.arpg`, `CrewBunk.arpg`, `Cupboard.arpg`, `DiningTable.arpg`, `DoubleBed.arpg`,
`DraftingTable.arpg`, `Dresser.arpg`, `Easel.arpg`, `Footstool.arpg`, `GalleyStove.arpg`, `GreatTable.arpg`,
`Lantern.arpg`, `LongTable.arpg`, `MetalTable.arpg`, `MouldedChair.arpg`, `Nightstand.arpg`, `OakChair.arpg`,
`OakChest.arpg`, `OakDoor.arpg`, `PanelLamp.arpg`, `Pew.arpg`, `RoundTable.arpg`, `Rug.arpg`, `ShopShelf.arpg`,
`SideTable.arpg`, `Sideboard.arpg`, `SingleBed.arpg`, `Stool.arpg`, `Wardrobe.arpg`, `WritingDesk.arpg`

### `assets/recipes/glass/`

`GlassBottle.arpg`, `GlassPane.arpg`

### `assets/recipes/household/`

`Book.arpg`, `Broom.arpg`, `Bucket.arpg`, `CookingPot.arpg`, `Cradle.arpg`, `Gunpowder.arpg`, `Paper.arpg`,
`Torch.arpg`, `WoodenBowl.arpg`, `WoodenHorse.arpg`

### `assets/recipes/jewelry/`

`Amethyst.arpg`, `AmethystRing.arpg`, `CopperRing.arpg`, `Diamond.arpg`, `DiamondRing.arpg`, `Emerald.arpg`,
`EmeraldRing.arpg`, `GoldRing.arpg`, `Ruby.arpg`, `RubyRing.arpg`, `Sapphire.arpg`, `SapphireRing.arpg`,
`SilverRing.arpg`

### `assets/recipes/metal/`

`AluminiumIngot.arpg`, `AntimonyIngot.arpg`, `BismuthIngot.arpg`, `BrassIngot.arpg`, `Charcoal.arpg`,
`ChromiumIngot.arpg`, `CobaltIngot.arpg`, `CopperIngot.arpg`, `GoldIngot.arpg`, `IronIngot.arpg`, `IronNails.arpg`,
`LeadIngot.arpg`, `MagnesiumIngot.arpg`, `ManganeseIngot.arpg`, `MolybdenumIngot.arpg`, `NickelIngot.arpg`,
`PlatinumIngot.arpg`, `Silicon.arpg`, `SilverIngot.arpg`, `TinIngot.arpg`, `TitaniumIngot.arpg`, `TungstenIngot.arpg`,
`UraniumIngot.arpg`, `ZincIngot.arpg`

### `assets/recipes/oxygen/`

`EmptyOxygenTank.arpg`, `OxygenFromAir.arpg`, `OxygenFromIce.arpg`

### `assets/recipes/plastic/`

`PlasticPellets.arpg`, `PlasticSheet.arpg`

### `assets/recipes/shipwright/`

`AirShips.arpg`, `Motors.arpg`, `SpaceLasers.arpg`, `StarShips.arpg`

### `assets/recipes/timber/`

`AcaciaPlanks.arpg`, `AzurewoodPlanks.arpg`, `BaobabPlanks.arpg`, `BeechPlanks.arpg`, `BirchPlanks.arpg`,
`BlushwoodPlanks.arpg`, `CherryPlanks.arpg`, `CypressPlanks.arpg`, `ElvenheartPlanks.arpg`, `EmberbarkPlanks.arpg`,
`HazelPlanks.arpg`, `JuniperPlanks.arpg`, `MangrovePlanks.arpg`, `MaplePlanks.arpg`, `MoonsilverPlanks.arpg`,
`OakPlanks.arpg`, `PalmPlanks.arpg`, `PinePlanks.arpg`, `PoplarPlanks.arpg`, `RedwoodPlanks.arpg`, `SprucePlanks.arpg`,
`WillowPlanks.arpg`

### `assets/recipes/tools/`

`Axe.arpg`, `Hammer.arpg`, `Knife.arpg`, `Needle.arpg`, `Pickaxe.arpg`, `Saw.arpg`, `Shovel.arpg`, `SnowShovel.arpg`,
`SolderingIron.arpg`, `Tongs.arpg`

### `assets/recipes/weapons/`

`BattleAxe.arpg`, `Dagger.arpg`, `Shield.arpg`, `Staff.arpg`, `Sword.arpg`

### `assets/recipes/workshop/`

`AirPlant.arpg`, `AlchemyTable.arpg`, `Anvil.arpg`, `CookingHearth.arpg`, `ElectronicsBench.arpg`, `Forge.arpg`,
`Furnace.arpg`, `Grindstone.arpg`, `JewelersBench.arpg`, `Loom.arpg`, `MouldingPress.arpg`, `Refinery.arpg`,
`Sawhorse.arpg`, `SewingTable.arpg`, `TanningRack.arpg`, `WaterTrough.arpg`, `Workbench.arpg`

### `assets/relations/`

`Relations.arpg`

### `assets/replies/`

`Beasts.arpg`, `Replies.arpg`

### `assets/rigs/`

`HumanoidRig.arpg`, `ItemRig.arpg`

### `assets/rigs/clothing/`

`CrimsonCloakRig.arpg`

### `assets/rigs/hair/`

`BobBandedHairRig.arpg`, `BobHairRig.arpg`, `BobUnderHairRig.arpg`, `BraidHairRig.arpg`, `BraidUnderHairRig.arpg`,
`LocsBandedHairRig.arpg`, `LocsHairRig.arpg`, `LocsUnderHairRig.arpg`, `LongStraightBandedHairRig.arpg`,
`LongStraightHairRig.arpg`, `LongStraightUnderHairRig.arpg`, `LongWavyBandedHairRig.arpg`, `LongWavyHairRig.arpg`,
`LongWavyUnderHairRig.arpg`, `LowPonytailHairRig.arpg`, `LowPonytailUnderHairRig.arpg`, `PonytailHairRig.arpg`,
`TwinTailsHairRig.arpg`

### `assets/schedules/`

`FamilyGuest.arpg`, `Professor.arpg`, `Shopkeeper.arpg`, `Trader.arpg`, `Traveller.arpg`, `Villager.arpg`,
`Wayfarer.arpg`

### `assets/scenarios/`

`Scenarios.arpg`

### `assets/schemas/`

`Activities.arpg`, `Animations.arpg`, `AnimationTrees.arpg`, `Architectures.arpg`, `Aspects.arpg`, `Atoms.arpg`,
`Attributes.arpg`, `AwayLives.arpg`, `Behaviors.arpg`, `Biomes.arpg`, `Blocks.arpg`, `BodySlots.arpg`,
`BoneControls.arpg`, `Brushes.arpg`, `BuildMaterials.arpg`, `Calendars.arpg`, `CaveBiomes.arpg`, `Clouds.arpg`,
`Constructs.arpg`, `ConstructStages.arpg`, `Contents.arpg`, `Courses.arpg`, `Coverings.arpg`, `Crimes.arpg`,
`DamageTypes.arpg`, `Deeds.arpg`, `Economies.arpg`, `Encounters.arpg`, `Entities.arpg`, `FBOs.arpg`, `Features.arpg`,
`Fillings.arpg`, `Fits.arpg`, `Furnishings.arpg`, `Genders.arpg`, `Governments.arpg`, `Guises.arpg`, `Heraldries.arpg`,
`Histories.arpg`, `Instruments.arpg`, `Intents.arpg`, `ItemCategories.arpg`, `ItemPatterns.arpg`, `Items.arpg`,
`Landmarks.arpg`, `Layouts.arpg`, `Livings.arpg`, `LootTables.arpg`, `Lores.arpg`, `Materials.arpg`, `Moods.arpg`,
`Namings.arpg`, `Needs.arpg`, `NoteSets.arpg`, `Npcs.arpg`, `Particles.arpg`, `Passes.arpg`, `PhotoFilters.arpg`,
`Phrases.arpg`, `Planets.arpg`, `Possessions.arpg`, `Professions.arpg`, `QuickReplies.arpg`, `Races.arpg`, `Ranks.arpg`,
`Recipes.arpg`, `Relations.arpg`, `Replies.arpg`, `Rigs.arpg`, `Scenarios.arpg`, `Schedules.arpg`, `Seasons.arpg`,
`Shaders.arpg`, `ShipStyles.arpg`, `Shipyards.arpg`, `Shops.arpg`, `Shortcuts.arpg`, `Skills.arpg`, `Snows.arpg`,
`SocialClasses.arpg`, `Songs.arpg`, `SoundCues.arpg`, `Sounds.arpg`, `Species.arpg`, `Sprites.arpg`, `Stamps.arpg`,
`Stats.arpg`, `Substances.arpg`, `Talks.arpg`, `TextureAliases.arpg`, `Threads.arpg`, `Tiers.arpg`, `Tools.arpg`,
`Topics.arpg`, `Trades.arpg`, `Traits.arpg`, `Transitions.arpg`, `Trees.arpg`, `Trips.arpg`, `UBOs.arpg`,
`Universes.arpg`, `Vehicles.arpg`, `Verdicts.arpg`, `Weapons.arpg`, `Weathers.arpg`, `Words.arpg`, `Works.arpg`

### `assets/seasons/`

`Autumn.arpg`, `JupiterDay.arpg`, `LunaDay.arpg`, `MarsAutumn.arpg`, `MarsSpring.arpg`, `MarsSummer.arpg`,
`MarsWinter.arpg`, `MercuryDay.arpg`, `NeptuneDark.arpg`, `NeptuneLight.arpg`, `PlutoDark.arpg`, `PlutoLight.arpg`, `SaturnBright.arpg`,
`SaturnShade.arpg`, `Spring.arpg`, `Summer.arpg`, `UranusDark.arpg`, `UranusLight.arpg`, `VenusDay.arpg`,
`Winter.arpg`

### `assets/shaders/characters/standard/`

`StandardCharacterShader.arpg`

### `assets/shaders/debug/`

`DebugCameraOrientationBaseShader.arpg`, `DebugCameraOrientationHUDShader.arpg`, `DebugUVShader.arpg`

### `assets/shaders/editor/charactereditor/`

`CharacterMeshOverlayShader.arpg`

### `assets/shaders/editor/characterview/`

`CharacterViewCharacterShader.arpg`, `CharacterViewMarkerShader.arpg`

### `assets/shaders/editor/itemeditor/`

`ItemEditorCursorShader.arpg`, `ItemEditorGridShader.arpg`, `ItemEditorModelShader.arpg`, `ItemEditorStampShader.arpg`

### `assets/shaders/editor/placementicon/`

`PlacementIconShader.arpg`

### `assets/shaders/editor/recorder/`

`TransitionShader.arpg`

### `assets/shaders/editor/materialviewer/`

`MaterialViewerShader.arpg`

### `assets/shaders/editor/shipviewer/`

`ShipViewerPaintedShader.arpg`, `ShipViewerShader.arpg`

### `assets/shaders/editor/treeimpostor/`

`TreeImpostorBakeBarkShader.arpg`, `TreeImpostorBakeLeafShader.arpg`

### `assets/shaders/editor/treeviewer/`

`TreeViewerBarkShader.arpg`, `TreeViewerImpostorShader.arpg`, `TreeViewerLeafShader.arpg`

### `assets/shaders/editor/imageeditor/`

`ImageEditorShader.arpg`

### `assets/shaders/editor/uveditor/`

`UVEditorBackgroundShader.arpg`, `UVEditorOverlayShader.arpg`

### `assets/shaders/editor/worldeditor/`

`WorldEditorBrushShader.arpg`, `WorldEditorGlobeShader.arpg`, `WorldEditorHeightShader.arpg`

### `assets/shaders/editor/globespace/`

`GlobeSpaceShader.arpg`

### `assets/shaders/editor/starmap/`

`StarMapShader.arpg`

### `assets/shaders/editor/worldmap/`

`WorldMapGlobeTileShader.arpg`, `WorldMapMarkerShader.arpg`, `WorldMapTileShader.arpg`

### `assets/shaders/fonts/standard/`

`StandardFontShader.arpg`

### `assets/shaders/items/equipment/`

`EquipmentItemShader.arpg`, `HeatedItemShader.arpg`

### `assets/shaders/items/inventory/`

`InventoryItemShader.arpg`, `InventoryVehicleShader.arpg`

### `assets/shaders/items/painted/`

`EquipmentPaintedItemShader.arpg`, `InventoryPaintedItemShader.arpg`, `StandardPaintedItemShader.arpg`,
`VehiclePaintedItemShader.arpg`

### `assets/shaders/items/standard/`

`StandardItemShader.arpg`

### `assets/shaders/items/tierframe/`

`TierFrameShader.arpg`

### `assets/shaders/items/vehicle/`

`VehicleItemShader.arpg`

### `assets/shaders/liquid/`

`MacroWaterShader.arpg`, `UnderwaterShader.arpg`, `WaterShader.arpg`

### `assets/shaders/particles/bubble/`

`BubbleShader.arpg`

### `assets/shaders/particles/leaf/`

`LeafShader.arpg`

### `assets/shaders/particles/puff/`

`PuffShader.arpg`

### `assets/shaders/particles/windline/`

`WindLineShader.arpg`

### `assets/shaders/placement/`

`PlacementShader.arpg`

### `assets/shaders/postprocessing/effects/`

`PostBlurShader.arpg`, `PostCompositeShader.arpg`, `PostPrefilterShader.arpg`

### `assets/shaders/postprocessing/lighting/`

`LightingShader.arpg`

### `assets/shaders/postprocessing/ssao/`

`SSAOShader.arpg`

### `assets/shaders/shipwright/`

`ShipwrightPaperShader.arpg`

### `assets/shaders/sky/squint/`

`SquintShader.arpg`

### `assets/shaders/sky/standard/`

`StandardSkyShader.arpg`

### `assets/shaders/sprites/standard/`

`StandardSpriteShader.arpg`

### `assets/shaders/surface/macro/`

`MacroTerrainShader.arpg`

### `assets/shaders/surface/standard/`

`StandardSurfaceShader.arpg`

### `assets/shaders/thermal/`

`ThermalShader.arpg`

### `assets/shaders/trees/bark/`

`TreeBarkFallingShader.arpg`, `TreeBarkShader.arpg`

### `assets/shaders/trees/impostor/`

`TreeImpostorShader.arpg`

### `assets/shaders/trees/leaf/`

`TreeLeafFallingShader.arpg`, `TreeLeafShader.arpg`

### `assets/shaders/util/`

`BlitShader.arpg`

### `assets/shaders/vehicles/shield/`

`ShieldShader.arpg`

### `assets/shaders/vitality/`

`VitalityShader.arpg`

### `assets/shaders/weather/precipitation/`

`PrecipitationShader.arpg`

### `assets/shaders/weather/standard/`

`WeatherShader.arpg`

### `assets/shipstyles/`

`Aeronaut.arpg`, `CandyCane.arpg`, `Corsair.arpg`, `DockHand.arpg`, `GhostShip.arpg`, `ManOfWar.arpg`,
`Merchantman.arpg`, `MoonLander.arpg`, `Moonliner.arpg`, `NightRaider.arpg`, `Orbiter.arpg`, `RoyalBarge.arpg`,
`Skyliner.arpg`, `Starliner.arpg`, `StarryNight.arpg`, `Toybox.arpg`, `TreeHouse.arpg`

### `assets/shipyards/`

`Airship.arpg`, `Ship.arpg`, `Spaceship.arpg`

### `assets/shops/`

`Bookseller.arpg`, `Draughtsman.arpg`, `Fence.arpg`, `GeneralStore.arpg`, `Luthier.arpg`, `Outfitter.arpg`, `Peddler.arpg`, `Seat.arpg`,
`Smith.arpg`

### `assets/shortcuts/`

`AnimationEditor.arpg`, `AnimationTreeEditor.arpg`, `CameraPlanner.arpg`, `CharacterEditor.arpg`, `Hierarchy.arpg`, `ImageEditor.arpg`, `InfoDialog.arpg`, `ItemEditor.arpg`, `Layers.arpg`, `LoreEditor.arpg`, `MaterialViewer.arpg`, `Materials.arpg`, `Profiler.arpg`, `Properties.arpg`, `Recorder.arpg`,
`RecorderKeyGraph.arpg`,
`RecorderKeys.arpg`, `SettlementPlanner.arpg`, `ConstructEditor.arpg`, `Timeline.arpg`, `Tools.arpg`, `UVEditor.arpg`,
`WorldEditor.arpg`

### `assets/skills/`

`Skills.arpg`

### `assets/snows/`

`DryIceSnow.arpg`, `NitrogenSnow.arpg`, `WaterSnow.arpg`

### `assets/socialclasses/`

`SocialClasses.arpg`

### `assets/songs/Test/`

`Scale.arpg`

### `assets/soundcues/ambience/`

`Birds.arpg`, `Crickets.arpg`, `Gust.arpg`, `Ocean.arpg`, `Rain.arpg`, `RainHeavy.arpg`, `Shore.arpg`, `Thunder.arpg`,
`TreesCalm.arpg`, `TreesStormy.arpg`, `TreesWindy.arpg`, `Underwater.arpg`, `Wind.arpg`, `WindStrong.arpg`

### `assets/soundcues/combat/`

`Defeat.arpg`, `Guard.arpg`, `Hit.arpg`, `ProjectileBounce.arpg`, `Swing.arpg`, `Throw.arpg`, `Turned.arpg`

### `assets/soundcues/crafting/`

`Carve.arpg`, `Crush.arpg`, `Finished.arpg`, `Fire.arpg`, `Grind.arpg`, `Hammer.arpg`, `Join.arpg`, `Knead.arpg`,
`Press.arpg`, `Pump.arpg`, `Quench.arpg`, `Saw.arpg`, `Set.arpg`, `Simmer.arpg`, `Snip.arpg`, `Solder.arpg`,
`Stitch.arpg`, `Weave.arpg`

### `assets/soundcues/furnishings/`

`ChestClose.arpg`, `ChestOpen.arpg`, `DoorClose.arpg`, `DoorOpen.arpg`

### `assets/soundcues/interface/`

`Click.arpg`, `Close.arpg`, `Open.arpg`

### `assets/soundcues/items/`

`BagClose.arpg`, `BagOpen.arpg`, `Breathe.arpg`, `Drink.arpg`, `Eat.arpg`, `Equip.arpg`, `PickUp.arpg`, `Scooped.arpg`,
`SetDown.arpg`, `Stow.arpg`

### `assets/soundcues/movement/`

`Climb.arpg`, `Jump.arpg`, `Land.arpg`, `LandHard.arpg`, `Splash.arpg`, `SplashBig.arpg`, `Swim.arpg`, `Wade.arpg`

### `assets/soundcues/music/`

`Day.arpg`, `MainMenu.arpg`, `Night.arpg`

### `assets/soundcues/progression/`

`LevelUp.arpg`, `Profession.arpg`, `Skill.arpg`

### `assets/soundcues/remains/`

`Grab.arpg`, `Sever.arpg`, `Strike.arpg`

### `assets/soundcues/ships/`

`Anchor.arpg`, `Door.arpg`, `Ground.arpg`, `Helm.arpg`, `Hull.arpg`, `Launch.arpg`, `Rigging.arpg`, `SailHoist.arpg`,
`Sails.arpg`, `SailSet.arpg`, `ShieldHit.arpg`, `Wake.arpg`

### `assets/soundcues/shipwright/`

`Place.arpg`, `Refused.arpg`

### `assets/soundcues/surfaces/dirt/`

`Break.arpg`, `Dig.arpg`, `Place.arpg`, `Step.arpg`

### `assets/soundcues/surfaces/glass/`

`Break.arpg`, `Dig.arpg`, `Place.arpg`, `Step.arpg`

### `assets/soundcues/surfaces/grass/`

`Break.arpg`, `Dig.arpg`, `Place.arpg`, `Step.arpg`

### `assets/soundcues/surfaces/gravel/`

`Break.arpg`, `Dig.arpg`, `Place.arpg`, `Step.arpg`

### `assets/soundcues/surfaces/ice/`

`Break.arpg`, `Dig.arpg`, `Place.arpg`, `Step.arpg`

### `assets/soundcues/surfaces/leaves/`

`Break.arpg`, `Dig.arpg`, `Place.arpg`, `Step.arpg`

### `assets/soundcues/surfaces/sand/`

`Break.arpg`, `Dig.arpg`, `Place.arpg`, `Step.arpg`

### `assets/soundcues/surfaces/snow/`

`Break.arpg`, `Dig.arpg`, `Place.arpg`, `Step.arpg`

### `assets/soundcues/surfaces/stone/`

`Break.arpg`, `Dig.arpg`, `Place.arpg`, `Step.arpg`

### `assets/soundcues/surfaces/wood/`

`Break.arpg`, `Dig.arpg`, `Place.arpg`, `Step.arpg`

### `assets/soundcues/trees/`

`Chop.arpg`, `Fall.arpg`, `Land.arpg`

### `assets/soundcues/vitality/`

`Defeat.arpg`, `Heartbeat.arpg`

### `assets/soundcues/weapons/`

`CannonFire.arpg`, `CannonFizzle.arpg`, `CannonLoad.arpg`, `CannonPrime.arpg`

### `assets/sounds/ambience/`

`Birds.arpg`, `Crickets.arpg`, `Gust.arpg`, `Ocean.arpg`

### `assets/sounds/ambience/trees/`

`AspenGusts.arpg`, `CherryStrong.arpg`, `OakCalm.arpg`

### `assets/sounds/ambience/water/`

`Shore.arpg`

### `assets/sounds/blocks/dirt/`

`Break_A.arpg`, `Break_B.arpg`, `Break_C.arpg`, `Dig_A.arpg`, `Dig_B.arpg`, `Dig_C.arpg`, `Place_A.arpg`,
`Place_B.arpg`, `Place_C.arpg`

### `assets/sounds/blocks/glass/`

`Break_A.arpg`, `Break_B.arpg`, `Break_C.arpg`, `Dig_A.arpg`, `Dig_B.arpg`, `Dig_C.arpg`, `Place_A.arpg`,
`Place_B.arpg`, `Place_C.arpg`

### `assets/sounds/blocks/leaves/`

`Break_A.arpg`, `Break_B.arpg`, `Break_C.arpg`, `Dig_A.arpg`, `Dig_B.arpg`, `Dig_C.arpg`, `Place_A.arpg`,
`Place_B.arpg`, `Place_C.arpg`

### `assets/sounds/blocks/snow/`

`Break_A.arpg`, `Break_B.arpg`, `Break_C.arpg`, `Dig_A.arpg`, `Dig_B.arpg`, `Dig_C.arpg`, `Place_A.arpg`,
`Place_B.arpg`, `Place_C.arpg`

### `assets/sounds/blocks/stone/`

`Break_A.arpg`, `Break_B.arpg`, `Break_C.arpg`, `Dig_A.arpg`, `Dig_B.arpg`, `Dig_C.arpg`, `Place_A.arpg`,
`Place_B.arpg`, `Place_C.arpg`

### `assets/sounds/blocks/wood/`

`Break_A.arpg`, `Break_B.arpg`, `Break_C.arpg`, `Dig_A.arpg`, `Dig_B.arpg`, `Dig_C.arpg`, `Place_A.arpg`,
`Place_B.arpg`, `Place_C.arpg`

### `assets/sounds/combat/`

`Death.arpg`, `HitFlesh_A.arpg`, `HitFlesh_B.arpg`, `HitFlesh_C.arpg`, `HitWood_A.arpg`, `HitWood_B.arpg`,
`HitWood_C.arpg`, `Swing_A.arpg`, `Swing_B.arpg`, `Swing_C.arpg`, `SwingHeavy_A.arpg`, `SwingHeavy_B.arpg`,
`SwingHeavy_C.arpg`, `Throw_A.arpg`, `Throw_B.arpg`, `Throw_C.arpg`

### `assets/sounds/combat/metal/`

`BarrelHit.arpg`, `IronHit.arpg`, `SpadeHit.arpg`

### `assets/sounds/crafting/`

`Anvil_A.arpg`, `Anvil_B.arpg`, `Anvil_C.arpg`, `Coals.arpg`, `Crush.arpg`, `Finished.arpg`, `Grind_A.arpg`,
`Grind_B.arpg`, `Knead.arpg`, `Press.arpg`, `Pump.arpg`, `Quench.arpg`, `Saw.arpg`, `Set.arpg`, `Simmer.arpg`,
`Snip.arpg`, `Solder.arpg`, `Stitch.arpg`, `Weave.arpg`

### `assets/sounds/footsteps/dirt/`

`Dirt_A.arpg`, `Dirt_B.arpg`, `Dirt_C.arpg`, `Dirt_D.arpg`

### `assets/sounds/footsteps/grass/`

`Grass_A.arpg`, `Grass_B.arpg`, `Grass_C.arpg`, `Grass_D.arpg`

### `assets/sounds/footsteps/gravel/`

`Gravel_A.arpg`, `Gravel_B.arpg`, `Gravel_C.arpg`, `Gravel_D.arpg`

### `assets/sounds/footsteps/leaves/`

`Leaves_A.arpg`, `Leaves_B.arpg`, `Leaves_C.arpg`, `Leaves_D.arpg`

### `assets/sounds/footsteps/sand/`

`Sand_A.arpg`, `Sand_B.arpg`, `Sand_C.arpg`, `Sand_D.arpg`

### `assets/sounds/footsteps/snow/`

`Snow_A.arpg`, `Snow_B.arpg`, `Snow_C.arpg`, `Snow_D.arpg`

### `assets/sounds/footsteps/stone/`

`Stone_A.arpg`, `Stone_B.arpg`, `Stone_C.arpg`, `Stone_D.arpg`

### `assets/sounds/footsteps/water/`

`Water_A.arpg`, `Water_B.arpg`, `Water_C.arpg`, `Water_D.arpg`

### `assets/sounds/footsteps/wood/`

`Wood_A.arpg`, `Wood_B.arpg`, `Wood_C.arpg`, `Wood_D.arpg`

### `assets/sounds/furnishings/`

`ChestClose.arpg`, `ChestOpen.arpg`, `DoorCreak.arpg`, `DoorSlam.arpg`

### `assets/sounds/interface/`

`Click.arpg`, `Close.arpg`, `Error.arpg`, `WindowOpen.arpg`

### `assets/sounds/items/`

`BagClose.arpg`, `BagOpen.arpg`, `Breathe.arpg`, `Drink.arpg`, `Drop_A.arpg`, `Drop_B.arpg`, `Eat.arpg`,
`EquipMetal_A.arpg`, `EquipMetal_B.arpg`, `Equip_A.arpg`, `Equip_B.arpg`, `Pickup_A.arpg`, `Pickup_B.arpg`,
`Scooped.arpg`

### `assets/sounds/movement/`

`Jump_A.arpg`, `Jump_B.arpg`, `Land_A.arpg`, `Land_B.arpg`, `LandHard_A.arpg`, `LandHard_B.arpg`

### `assets/sounds/music/`

`Day.arpg`, `MainMenu.arpg`, `Night.arpg`

### `assets/sounds/progression/`

`LevelUp.arpg`, `Profession.arpg`, `Skill.arpg`

### `assets/sounds/trees/`

`Chop_A.arpg`, `Chop_B.arpg`, `Chop_C.arpg`, `Fall.arpg`, `Land.arpg`

### `assets/sounds/vehicles/ship/`

`Anchor.arpg`, `Hoist.arpg`, `HullCreak.arpg`, `HullImpact_A.arpg`, `HullImpact_B.arpg`, `RopeCreak.arpg`,
`Rudder_A.arpg`, `Rudder_B.arpg`, `SailFill.arpg`, `SailLuff.arpg`, `WaveImpacts.arpg`

### `assets/sounds/vitality/`

`Defeat.arpg`, `Heartbeat.arpg`

### `assets/sounds/water/`

`Splash_A.arpg`, `Splash_B.arpg`, `Splash_C.arpg`, `SplashBig_A.arpg`, `SplashBig_B.arpg`, `SplashBig_C.arpg`,
`SwimStroke_A.arpg`, `SwimStroke_B.arpg`, `SwimStroke_C.arpg`, `Underwater.arpg`

### `assets/sounds/weapons/`

`CannonFire.arpg`, `Fizzle.arpg`, `Load.arpg`, `Prime.arpg`

### `assets/sounds/weather/`

`Rain.arpg`, `RainHeavy.arpg`, `Thunder_A.arpg`, `Thunder_B.arpg`, `Thunder_C.arpg`, `ThunderFar_A.arpg`,
`ThunderFar_B.arpg`, `ThunderFar_C.arpg`, `Wind.arpg`, `WindStrong.arpg`

### `assets/species/`

`Species.arpg`

### `assets/sprites/menus/`

`Button.arpg`, `ButtonOutline.arpg`, `DialFace.arpg`, `DialNeedle.arpg`, `DialRing.arpg`,
`FrameOutline.arpg`, `Panel.arpg`, `PanelHeader.arpg`, `PanelOutline.arpg`, `Shadow.arpg`, `StatusBar.arpg`,
`ToolBar.arpg`

### `assets/sprites/menus/character/`

`AttributeRow.arpg`, `Back.arpg`, `Clear.arpg`, `Confirm.arpg`, `ProfessionRow.arpg`, `SheetPanel.arpg`,
`SheetTab.arpg`, `SummaryPanel.arpg`, `ValueRow.arpg`

### `assets/sprites/menus/creator/`

`AttributeRow.arpg`, `Back.arpg`, `Create.arpg`, `CreatorPanel.arpg`, `CreatorTab.arpg`, `DetailsPanel.arpg`,
`FeatureRow.arpg`, `GenderRow.arpg`, `NameField.arpg`, `ProfessionRow.arpg`, `Randomize.arpg`, `SliderKnob.arpg`,
`SliderTrack.arpg`

### `assets/sprites/menus/dialogue/`

`Board.arpg`

### `assets/sprites/menus/hud/`

`KeyCap.arpg`

### `assets/sprites/menus/inventory/`

`BagBox.arpg`, `BagListToggle.arpg`, `BagToggle.arpg`, `CharacterButton.arpg`, `ChestBox.arpg`, `ChestListToggle.arpg`,
`ChestToggle.arpg`, `ListRow.arpg`

### `assets/sprites/menus/mainmenu/`

`Back.arpg`, `CharacterSlot.arpg`, `Panel.arpg`

### `assets/sprites/menus/settings/`

`ActionRow.arpg`, `Back.arpg`, `BindingRow.arpg`, `OptionRow.arpg`, `PlaceholderNote.arpg`, `SettingsPanel.arpg`,
`SettingsTab.arpg`, `SliderKnob.arpg`, `SliderTrack.arpg`

### `assets/sprites/menus/shipwright/`

`AddDeck.arpg`, `CatalogueItem.arpg`, `CatalogueNext.arpg`, `CataloguePrevious.arpg`, `CatalogueText.arpg`,
`Close.arpg`, `ConfirmCancel.arpg`, `ConfirmDiscard.arpg`, `ConfirmSave.arpg`, `DeckDown.arpg`, `DeckUp.arpg`,
`Launch.arpg`, `New.arpg`, `Redo.arpg`, `RemoveDeck.arpg`, `Save.arpg`, `ShipRow.arpg`, `TabFittings.arpg`,
`TabFurniture.arpg`, `TabHull.arpg`, `TabMasts.arpg`, `TabStyles.arpg`, `TurnLeft.arpg`, `TurnRight.arpg`, `Undo.arpg`

### `assets/sprites/thermal/`

`FlameNoise.arpg`, `Frost.arpg`

### `assets/stamps/fur/`

`LongFur.arpg`, `ShortFur.arpg` (one strand card each, laid by the Stamp tool as fur)

### `assets/stamps/humanoid/`

`HumanoidFemaleArm.arpg`, `HumanoidFemaleFoot.arpg`, `HumanoidFemaleHand.arpg`, `HumanoidFemaleHead.arpg`,
`HumanoidFemaleLeg.arpg`, `HumanoidFemaleTorso.arpg`, `HumanoidMaleArm.arpg`, `HumanoidMaleFoot.arpg`,
`HumanoidMaleHand.arpg`, `HumanoidMaleHead.arpg`, `HumanoidMaleLeg.arpg`, `HumanoidMaleTorso.arpg` (cut from
`HumanoidMaleMesh` and `HumanoidFemaleMesh` by the Mesh tab's Save Parts as Stamps)

### `assets/stats/`

`Stats.arpg`

### `assets/substances/`

`Substances.arpg`

### `assets/talks/everyday/`

`AcceptOffer.arpg`, `Accuse.arpg`, `Agree.arpg`, `Apologize.arpg`, `AskAbout.arpg`, `AskAdvice.arpg`, `AskAge.arpg`,
`AskBelief.arpg`, `AskCraft.arpg`, `AskDate.arpg`, `AskDead.arpg`, `AskDoing.arpg`, `AskFamily.arpg`, `AskFollow.arpg`,
`AskGift.arpg`, `AskHealing.arpg`, `AskHelp.arpg`, `AskJoke.arpg`, `AskLaw.arpg`, `AskLife.arpg`, `AskLikes.arpg`,
`AskLodging.arpg`, `AskLook.arpg`, `AskMeta.arpg`, `AskName.arpg`, `AskOpinion.arpg`, `AskOrigin.arpg`, `AskPast.arpg`,
`AskPermission.arpg`, `AskPerson.arpg`, `AskPlace.arpg`, `AskPlay.arpg`, `AskProfession.arpg`, `AskReal.arpg`,
`AskRemember.arpg`, `AskRepeat.arpg`, `AskRiddle.arpg`, `AskRuler.arpg`, `AskRumor.arpg`, `AskSafety.arpg`,
`AskSelf.arpg`, `AskShop.arpg`, `AskSky.arpg`, `AskStory.arpg`, `AskTalk.arpg`, `AskTeach.arpg`, `AskTime.arpg`,
`AskTrade.arpg`, `AskTravel.arpg`, `AskWellbeing.arpg`, `AskWhere.arpg`, `AskWhy.arpg`, `AskWork.arpg`, `AskWrong.arpg`,
`Befriend.arpg`, `Beg.arpg`, `Brag.arpg`, `Bribe.arpg`, `Bring.arpg`, `BuyLand.arpg`, `BuyShop.arpg`, `Calm.arpg`,
`Challenge.arpg`, `CollectTakings.arpg`, `Command.arpg`, `Complain.arpg`, `Compliment.arpg`, `Confess.arpg`,
`Confused.arpg`, `Crude.arpg`, `Demand.arpg`, `Deny.arpg`, `Despair.arpg`, `Disagree.arpg`, `Dismiss.arpg`,
`Exclaim.arpg`, `Farewell.arpg`, `Flatter.arpg`, `Flirt.arpg`, `Foreign.arpg`, `GiveFreely.arpg`, `GiveGift.arpg`,
`Greet.arpg`, `Haggle.arpg`, `Hail.arpg`, `Hate.arpg`, `Hush.arpg`, `Insult.arpg`, `Introduce.arpg`, `Invite.arpg`,
`Joke.arpg`, `Laugh.arpg`, `Lewd.arpg`, `NeverMind.arpg`, `Parrot.arpg`, `Pay.arpg`, `PayFine.arpg`, `Promise.arpg`,
`Proposition.arpg`, `RefuseFine.arpg`, `RefuseOffer.arpg`, `RenameMe.arpg`, `ReportCrime.arpg`, `SeekRank.arpg`,
`ShareJoy.arpg`, `ShareSadness.arpg`, `SmallTalk.arpg`, `Surrender.arpg`, `TalkWeather.arpg`, `TellNeed.arpg`,
`TellNews.arpg`, `TellSelf.arpg`, `Thank.arpg`, `Threaten.arpg`, `Unsure.arpg`, `Wait.arpg`, `WarnDanger.arpg`,
`WishWell.arpg`

### `assets/talks/heard/`

`AcceptOffer.arpg`, `Accuse.arpg`, `Agree.arpg`, `Apologize.arpg`, `AskAbout.arpg`, `AskAdvice.arpg`, `AskAge.arpg`,
`AskBelief.arpg`, `AskCraft.arpg`, `AskDate.arpg`, `AskDead.arpg`, `AskDoing.arpg`, `AskFamily.arpg`, `AskFollow.arpg`,
`AskGift.arpg`, `AskHealing.arpg`, `AskHelp.arpg`, `AskJoke.arpg`, `AskLaw.arpg`, `AskLife.arpg`, `AskLikes.arpg`,
`AskLodging.arpg`, `AskLook.arpg`, `AskMeta.arpg`, `AskName.arpg`, `AskOpinion.arpg`, `AskOrigin.arpg`, `AskPast.arpg`,
`AskPermission.arpg`, `AskPerson.arpg`, `AskPlace.arpg`, `AskPlay.arpg`, `AskProfession.arpg`, `AskReal.arpg`,
`AskRemember.arpg`, `AskRepeat.arpg`, `AskRiddle.arpg`, `AskRuler.arpg`, `AskRumor.arpg`, `AskSafety.arpg`,
`AskSelf.arpg`, `AskShop.arpg`, `AskSky.arpg`, `AskStory.arpg`, `AskTalk.arpg`, `AskTeach.arpg`, `AskTime.arpg`,
`AskTrade.arpg`, `AskTravel.arpg`, `AskWellbeing.arpg`, `AskWhere.arpg`, `AskWhy.arpg`, `AskWork.arpg`, `AskWrong.arpg`,
`Befriend.arpg`, `Beg.arpg`, `Brag.arpg`, `Bribe.arpg`, `Bring.arpg`, `BuyLand.arpg`, `BuyShop.arpg`, `Calm.arpg`,
`Challenge.arpg`, `CollectTakings.arpg`, `Command.arpg`, `Complain.arpg`, `Compliment.arpg`, `Confess.arpg`,
`Confused.arpg`, `Crude.arpg`, `Demand.arpg`, `Deny.arpg`, `Despair.arpg`, `Disagree.arpg`, `Dismiss.arpg`,
`Exclaim.arpg`, `Farewell.arpg`, `Flatter.arpg`, `Flirt.arpg`, `Foreign.arpg`, `GiveFreely.arpg`, `GiveGift.arpg`,
`Greet.arpg`, `Haggle.arpg`, `Hail.arpg`, `Hate.arpg`, `Hush.arpg`, `Insult.arpg`, `Introduce.arpg`, `Invite.arpg`,
`Joke.arpg`, `Laugh.arpg`, `Lewd.arpg`, `NeverMind.arpg`, `Parrot.arpg`, `Pay.arpg`, `PayFine.arpg`, `Promise.arpg`,
`Proposition.arpg`, `RefuseFine.arpg`, `RefuseOffer.arpg`, `RenameMe.arpg`, `ReportCrime.arpg`, `SeekRank.arpg`,
`ShareJoy.arpg`, `ShareSadness.arpg`, `SmallTalk.arpg`, `Surrender.arpg`, `TalkWeather.arpg`, `TellNeed.arpg`,
`TellNews.arpg`, `TellSelf.arpg`, `Thank.arpg`, `Threaten.arpg`, `Unsure.arpg`, `Wait.arpg`, `WarnDanger.arpg`,
`WishWell.arpg`

### `assets/talks/known/`

`AskAbout.arpg`, `AskCraft.arpg`, `AskHealing.arpg`, `AskLaw.arpg`, `AskSky.arpg`, `AskTrade.arpg`, `AskTravel.arpg`,
`AskWhere.arpg`

### `assets/talks/telling/`

`Guarded.arpg`, `HalfRemembered.arpg`, `Heard.arpg`, `Sure.arpg`

### `assets/texturealiases/`

`Albedo.arpg`, `AO.arpg`, `Emissive.arpg`, `Growth.arpg`, `Height.arpg`, `Metal.arpg`, `Normal.arpg`, `Roughness.arpg`,
`Specular.arpg`, `Tint.arpg`

### `assets/tiers/`

`Tiers.arpg`

### `assets/tools/`

`Standard.arpg`

### `assets/topics/`

`Topics.arpg`

### `assets/trades/`

`Trades.arpg`

### `assets/traits/`

`Traits.arpg`

### `assets/transitions/`

`Crossfade.arpg`, `DipToBlack.arpg`, `DipToWhite.arpg`, `Iris.arpg`, `PushDown.arpg`, `PushLeft.arpg`,
`PushRight.arpg`, `PushUp.arpg`, `WipeDown.arpg`, `WipeLeft.arpg`, `WipeRight.arpg`, `WipeUp.arpg`

### `assets/trees/broadleaf/`

`Baobab.arpg`, `CopperBeech.arpg`, `EnglishOak.arpg`, `GoldenAcacia.arpg`, `SilverBirch.arpg`, `SugarMaple.arpg`

### `assets/trees/columnar/`

`ItalianCypress.arpg`, `LombardyPoplar.arpg`

### `assets/trees/conifer/`

`CoastRedwood.arpg`, `NorthmarkSpruce.arpg`, `ScotsPine.arpg`

### `assets/trees/fey/`

`BlueFairyTree.arpg`, `ElvenheartOak.arpg`, `EmberbarkTree.arpg`, `MoonsilverWillow.arpg`, `PinkFairyTree.arpg`,
`SakuraBlossom.arpg`

### `assets/trees/palm/`

`CoconutPalm.arpg`, `DatePalm.arpg`

### `assets/trees/shrub/`

`HazelThicket.arpg`, `JuniperScrub.arpg`, `RedMangrove.arpg`

### `assets/trees/weeping/`

`WeepingWillow.arpg`

### `assets/trips/`

`SeeTown.arpg`, `Trade.arpg`, `VisitFamily.arpg`

### `assets/ubos/`

`CameraData.arpg`, `CelestialData.arpg`, `ContentData.arpg`, `CoveringData.arpg`,
`GridCoordinateData.arpg`, `ItemRotationData.arpg`, `MacroCoverageData.arpg`, `MoonLightData.arpg`,
`NaturalNoiseData.arpg`, `OceanData.arpg`, `OrthoData.arpg`, `PlayerPositionData.arpg`, `PostProcessData.arpg`,
`PrecipitationData.arpg`, `SSAOData.arpg`, `SettingsData.arpg`, `SkyColorData.arpg`, `SliceData.arpg`, `SnowData.arpg`,
`SpaceData.arpg`, `SunLightData.arpg`, `TimeData.arpg`, `WeatherMapData.arpg`, `WindData.arpg`, `WorldShapeData.arpg`

### `assets/universes/`

`D14Delta.arpg`

### `assets/vehicles/`

`Galleon.arpg`

### `assets/vehicles/Airships/`

`Aeronaut.arpg`

### `assets/vehicles/Starships/`

`Orbiter.arpg`, `Saucer.arpg`

### `assets/verdicts/`

`Verdicts.arpg`

### `assets/weapons/`

`Axe.arpg`, `Dagger.arpg`, `Improvised.arpg`, `Pickaxe.arpg`, `Shovel.arpg`, `Staff.arpg`, `Sword.arpg`, `Unarmed.arpg`

### `assets/weathers/airless/`

`NitrogenSnowfallWeather.arpg`, `StillnessWeather.arpg`

### `assets/weathers/giants/`

`JupiterAmberBeltsHazeWeather.arpg`, `JupiterAmberBeltsStormWeather.arpg`, `JupiterCreamZonesHazeWeather.arpg`,
`JupiterCreamZonesStormWeather.arpg`, `JupiterEquatorialZoneHazeWeather.arpg`,
`JupiterEquatorialZoneStormWeather.arpg`, `JupiterFestoonsHazeWeather.arpg`, `JupiterFestoonsStormWeather.arpg`,
`JupiterGreatRedSpotHazeWeather.arpg`, `JupiterGreatRedSpotStormWeather.arpg`, `JupiterPolarGyresHazeWeather.arpg`,
`JupiterPolarGyresStormWeather.arpg`, `JupiterRustBeltsHazeWeather.arpg`, `JupiterRustBeltsStormWeather.arpg`,
`NeptuneAzureSeaHazeWeather.arpg`, `NeptuneAzureSeaStormWeather.arpg`, `NeptuneGreatDarkSpotHazeWeather.arpg`,
`NeptuneGreatDarkSpotStormWeather.arpg`, `NeptuneIndigoSeaHazeWeather.arpg`, `NeptuneIndigoSeaStormWeather.arpg`,
`NeptuneScooterIceHazeWeather.arpg`, `NeptuneScooterIceStormWeather.arpg`, `SaturnGoldBandsHazeWeather.arpg`,
`SaturnGoldBandsStormWeather.arpg`, `SaturnHexagonHazeWeather.arpg`, `SaturnHexagonStormWeather.arpg`,
`SaturnPaleBandsHazeWeather.arpg`, `SaturnPaleBandsStormWeather.arpg`, `SaturnRingShadeHazeWeather.arpg`,
`SaturnRingShadeStormWeather.arpg`, `SaturnSouthEyeHazeWeather.arpg`, `SaturnSouthEyeStormWeather.arpg`,
`SaturnTawnyBandsHazeWeather.arpg`, `SaturnTawnyBandsStormWeather.arpg`, `UranusCyanSeaHazeWeather.arpg`,
`UranusCyanSeaStormWeather.arpg`, `UranusDeepSeaHazeWeather.arpg`, `UranusDeepSeaStormWeather.arpg`,
`UranusPaleSeaHazeWeather.arpg`, `UranusPaleSeaStormWeather.arpg`, `UranusPolarIceHazeWeather.arpg`,
`UranusPolarIceStormWeather.arpg`

### `assets/weathers/mars/`

`CarbonSnowfallWeather.arpg`, `DustHazeWeather.arpg`, `DustStormWeather.arpg`, `IceCloudWeather.arpg`,
`ThinClearWeather.arpg`

### `assets/weathers/standard/`

`BlizzardWeather.arpg`, `ClearWeather.arpg`, `CloudyWeather.arpg`, `DownpourWeather.arpg`, `DrizzleWeather.arpg`,
`FoggyWeather.arpg`, `HeatwaveWeather.arpg`, `HighCirrusWeather.arpg`, `OvercastWeather.arpg`,
`PartlyCloudyWeather.arpg`, `RainWeather.arpg`, `StormyWeather.arpg`, `SunnyWeather.arpg`, `WindyWeather.arpg`

### `assets/weathers/venus/`

`SulfurDeckWeather.arpg`, `SulfurGlowWeather.arpg`

### `assets/words/`

`Adjectives.arpg`, `Beasts.arpg`, `Function.arpg`, `Names.arpg`, `Nouns.arpg`, `Verbs.arpg`

### `assets/works/`

`Works.arpg`

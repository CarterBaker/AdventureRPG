# Vehicle Pipeline — Instructions for Claude

The vehicle and drafting-table pipelines. The design and every rule are in `.claude/docs/Vehicle.md`. This file says
where things live, which method owns each operation, and the traps. `.claude/CLAUDE.md` still applies in full.

---

## Layout

- **`VehiclePipeline`** creates `VehicleManager`; **`ShipwrightPipeline`** creates `ShipStyleManager`, then
  `ShipDesignManager`, then `ShipwrightManager`, so every style and design is loaded before any ship compiles.
  Both are registered in `ApplicationBootstrapAssembly`.
- **`vehiclepipeline/vehiclemanager/`** — the runtime, the same for every kind of ship:

| Class | Owns |
|---|---|
| `VehicleManager` | Palette (`registerVehicle`), `spawn`/`despawn`, fixed step, helm, sails, doors, anchors, `animate` (a puppet's cloth and cables) |
| `VehicleAssemblyBranch` | `assemble(design)`: links parts, sails, doors, climb zones, bounds |
| `VehicleGeometryBranch` | Solid grid, hull and part meshes, rope quads, triangle count |
| `VehicleHullFormBranch` | Dry volume, columns, lumps, draft, righting arm |
| `VehicleHullBranch` | Sea sampling, buoyancy, drag, flooding |
| `VehicleRigBranch` | Rudder (steered or free), sails, braces, motors (throttle, spin, thrust), envelope (inflation, lift, drag), `isSteered`, `isPropelled`, `resolveApparentWind` |
| `VehicleFlightBranch` | Everything in the air: `canLift`, `settle` (take off, approach, set down, inflate), `isAtRest` and `rest`, `turn` (levelling, wheel), `applyForces`, the flames, and the voyage among the planets: leaving a sky, `voyage`, `rideAlong`, entering another, crossing to another star system (`enterSystem`) |
| `VehicleAirBranch` | The air in a type (`build`), what the outside has reached (`flood`, only once stale), `holdsAir`, `isSealed`, `isShielded`, `wouldVent`, and `isAirtight` for the table |
| `VehicleShieldBranch` | Raising the shield, `strike` (shield, then hull), `strikeShield` (a blow on the shield from outside: drain, flare, explosion, sound), ageing the flares, mending |
| `VehicleNavigationBranch` | The chart and compass, what is looked at over the table, laying a course, `guide` (the autopilot) |
| `VehicleLaserBranch` | Aiming, firing, beams |
| `VehicleMooringBranch` | Anchors: payout and haul per anchor, biting the bottom, the Verlet cables (`stepAnchors`, `settleAnchors`), the taut cable's pull and drag, the capstan's turn; spawn pose |
| `VehicleClothBranch` | Every sail and flag as Verlet cloth (`settle`, `step`, `toBase`) |
| `util/VehicleLiftUtility` | Gas volume, thrust and fan area from the parts, read by the table and the vehicle alike |
| `util/VehicleEllipsoidUtility` | The one ellipsoid of quads: an envelope's skin |
| `util/VehicleVerletUtility` | The one link constraint every cable and cloth is held to (`holdLink`) |
| `VehicleMotionBranch`, `VehicleGroundBranch` | Integration, grounding |
| `VehicleDoorBranch`, `VehicleSoundBranch` | Door swing, sound (`attach` makes each vehicle's `VehicleSoundInstance`: its four loops) |
| `VehicleRiderSystem` | Carrying riders, sweeps, unstick lift, climbing, boarding; one `VehicleRiderInstance` per rider, pooled (`obtainRider`, `releaseRider`) |
| `VehicleControlSystem` | Finding and working a control, steering input |
| `VehicleSystem` | Per window (`RuntimeContext` creates it): resolves the window's frame for the vehicle draw |
| `VehicleCargoSystem`, `VehicleCastSystem` | Cargo, raycasts (`castStrike`: what a shot meets first, a raised shield or the hull) |
| `VehicleShieldSystem` | Per window (`RuntimeContext` creates it before `PuffSystem`, so sparks show over the light): draws each flare on every struck shield, one instanced unit sphere |
| `VehicleRenderSystem`, `VehicleHullMaskSystem` | Drawing (the rig mesh pool: cloth and cables, one draw per vehicle; the painted rig pool: cloth carrying a design, `writeDesignSheet`), the water mask inside a hull |

- **`shipwrightpipeline/`** — the drafting table, the only place vehicles come from:

| Class | Owns |
|---|---|
| `ShipwrightManager` | Sessions, `compileSession`, save, open, `layKeel`, `toVehicleName`, registration at boot, `resolveVehicle` (the type a saved ship was built from, by name or by its drawing) |
| `ShipwrightLoader` / `ShipwrightBuilder` | The one vehicle loader: scans `assets/vehicles/` |
| `ShipwrightLibraryBranch` | Reading and writing files in the assets, or `Saves/Vehicles` through `SaveManager` |
| `ShipwrightEditBranch` | Every change: strokes, pick up / take away / place, `findPlacementProblem`, the tabs' entries (`getOptionCount` / `getOptionIndex` / `pickOption` / `hold` / `selectTab`), the bottom waist's glazing, cannon mounting, decks, undo, commit/refuse |
| `ShipwrightInspectBranch` | What stands at an octant over its whole footprint (`pick`), and the footprint any tool's option covers (`resolveFootprint`) |
| `ShipwrightCompileBranch` | `compile(blueprint, layout)` order, weighing, floating, `toDesign` |
| `ShipwrightHullBranch` | Sections (per side, `laySections` / `resolveSection`), shell, bulwarks, waist and its rails, walls, railings and lips, stairs, ladders, boarding ladders, hatches, grates and glass floors (`layCovers`), roofs (`layRoofs`, `findRoofProblem`), the railings' posts and handrails (`addRailings`) and window panes (`addPanes`, both through `addArm`); their `find...Problem` rules |
| `ShipwrightFittingBranch` | Doors, windows, gun platforms and their ports (`findPlatformProblem`), cannons (`findCannonProblem`), helm, capstan, rudder, anchors, hatch and port lids (`addPanel`, `resolveHingeSpin`), grates, glass floors, ladders, boarding ladders, windows glazed into `PANES` (`glazeWindow`), roofs (`addRoofs`), portholes (`addPortholes`), cargo |
| `ShipwrightRigBranch` | Bowsprit, masts (foot, height, sails and nest worked out; a raft's short pole and small sail), crow's nests, shrouds (tapered to the mast), the ladder up each mast over its nest, stays and spring stays (`addSpringStays`), the flag over the tallest mast (`addFlag`) |
| `ShipwrightDriveBranch` | The console (`addConsole`, `buildConsole`), the walk over every machine aboard (`addMachines`), and the ones a boat or a gas ship has: rules (`findMachineProblem`) and build of inboard engines and their screws, outboard motors, fans, propellers (`buildPropeller`), the envelope, its mooring and tethers (`addEnvelope`, `buildEnvelope`) |
| `ShipwrightSpaceBranch` | The rules (`findMachineProblem`) and build (`buildMachine`) of thrusters, gravity drive, life support, shield generator, landing gear, navigation table and laser, and ramps (`addRamps`) |
| `ShipwrightStyleBranch` | Dressing a compiled ship in its style (`dress`): its designs laid on the sails and flag (`layDesigns`), slots by role, piece and material, the hull cut into its four bands, the main deck |
| `ShipwrightPreviewBranch` | The catalogue's little models of every option no item stands for, the helm, console, capstan and drives among them, and every style's slice of hull (made as asked for, again once a style changes) |
| `ShipwrightDraftBranch` | Sheet glyphs at `SHIPWRIGHT_INK_SCALE`, the thing in hand, the hover outline, the water gauge, side and top views |
| `ShipwrightSurveyBranch` | Stability, speed, triangle survey |
| `ShipMaterialManager` (`shipmaterialmanager/`, `shipmaterial/`) | What ships are built of (`assets/shipmaterials/`): `getSurface(texture)` gives a texture's density, its color in the drafting table's views and its material, a texture no file names being the common one's |
| `ShipyardManager` (`shipyardmanager/`, `shipyard/`) | Every yard in the world: `layKeel`, `addYard`, `strike`, `setWorking`, `launch`, `clear`, `order`, `describe`, `findYard` |
| `ShipyardPlanBranch` | Cutting a finished ship into courses (`YardPlanStruct`, `YardCutStruct`): bones, layers, lengths, stages, loads |
| `ShipyardBerthBranch` | Where a yard stands, its posts, and the deep water nearest it |
| `ShipyardWorkBranch`, `ShipyardOrderBranch` | Strokes, stock and handing back; ordering what is missing |

- **Data:** `ShipBlueprintStruct` (the file's content; `getCategory` and `hasLift` are worked out from it), `ShipLayoutStruct` (one compile),
  `ShipOctantGridStruct` (octant grid and box merge), `ShipwrightSessionInstance` (one table in use, on the shared
  `DraftSessionInstance` of `.claude/docs/Crafting.md`: tab, the entry each tab last held, tool, option, the side option
  of Deck, Waist and Roof (`getSideOption`, `isMirroring`), facing, cursor, `hover` and `placementProblem`),
  `ShipPickStruct` (what stands somewhere, and its footprint), `ShipPiece` (with the height a slab piece keeps and its
  `ShipPieceShape`: merged blocks, a railing or a pane), `ShipwrightTab` (the catalogue's five tabs: fixed entries of
  tool, option and section, then a following tool's options), `ShipwrightTool` (a sided tool's one-side title,
  `getTitle(option)`), `ShipWall`, `ShipOpening`, `ShipClimb`, `ShipMachine` (the eleven machines, each with its size
  and whether one is all a ship carries; listed among the furniture tool's items from
  `SHIPWRIGHT_ITEM_MACHINES`, `ofItem`, `toItem`). **Styles:** `shipstylemanager/ShipStyleManager` (palette,
  `applyStyle` for a style saved while the game runs, its revision), `ShipStyleLoader` / `ShipStyleBuilder`,
  `shipstyle/ShipStyleHandle` / `ShipStyleData` / `ShipStyleSlot`. **Designs:** `shipdesignmanager/ShipDesignManager`
  (the list: the `designs` pack's tiles, then the player's; display names; revision), `ShipDesignLibraryBranch`
  (`Saves/Designs`: held to the palette, baked into `Saves/Designs/Baked` when changed, loaded through
  `TextureManager.loadBakedTile(bakeRoot, tile)`), `ShipDesignTarget` (sails or flag: blueprint key, cloth role, status
  text). **The easel:** `ShipDesignManager`'s Easel, Painting, Layers and History sections (new, open, save and rename,
  delete, strokes, layers, undo; every layered-image operation through `ImageManager`), `ShipDesignPaintBranch`
  (strokes, fill, pick; never blending), `shipdesign/ShipDesignSessionInstance` (one easel: its `DraftStorage`, the
  design, saved and typed names, tool, colour, brush size, cursor, stroke), `ShipDesignTool`; per window
  `shipdesignmanager/` (`ShipDesignSystem` input, cursor, swatches, layer rows, labels; `ShipDesignDialogSystem` the
  open list, unsaved question and notice; `ShipDesignRenderSystem` the table and canvas through the paper material's
  canvas mode) and `menupipeline/menueventsmanager/menus/shipdesign/ShipDesignBranch` (menu events, and the `PAINTER`
  station opening it), menu file `menus/Easel`; the editor's Designs tab is `ShipDesignContext` with
  `shipviewermanager/ShipDesignTabSystem` (the easel open on `ASSETS`, its layers in the workspace through
  `ShipDesignManager.setAssetLayerRoot`). `ShipDesignLibraryBranch` is the one place a storage is resolved: `ASSETS`
  pictures in `textures/designs`, baked through `TextureBakeUtility.bakeSource` into `bakedtextures`; `SAVES` in
  `Saves/Designs`, through `SaveManager`'s design library.
- **Editor tabs over the table:** the Style Builder (`editor/bootstrap/stylebuilderpipeline/StyleBuilderManager`,
  its context `editor/runtime/stylebuilder/`) edits `ShipStyles` entries through `InfoManager.editEntry`, each slot's as-built
  material being `ShipStyleSlot.getAsBuiltTexture`; the editor's `ShipwrightContext` is also a `LayersProvider` (decks, forwarded to `ShipwrightTabSystem`),
  `PaletteRowSource` (the tab open's options, `choosePaletteRow` through `ShipwrightPaletteBranch`) and
  `PropertiesProvider` (`INFO`).
  `DraftNameUtility` is the one name rule for ships and designs; `ShipwrightViewUtility` places a paper quad for both.
  **Utilities:** `ShipBlueprintArpgUtility` (the one file reader/writer), `ShipStyleArpgUtility` (the
  one style reader), `ShipCellUtility` (cell packing, mirroring, steps), `ShipRopeUtility` (the one rope layer).
- **Per window** (created by `RuntimeContext`): `shipwrightmanager/ShipwrightSystem` (input, bindings, labels, the lit tool),
  `ShipwrightCatalogueSystem` (the scrolling, sectioned tile list injected from the `shipwright_catalogue_*`
  templates; `ShipwrightManager.getOptionSection` / `getOptionItem` feed it), `ShipwrightDialogSystem` (the ship
  list, the unsaved-changes question through `requestLeave` / `DraftLeave`, the save notice, the close action),
  `ShipwrightRenderSystem`, `menupipeline/menueventsmanager/menus/shipwright/ShipwrightBranch` (menu events), and in the editor
  `shipviewerpipeline/shipviewermanager/ShipwrightTabSystem` (writes through `InfoManager` with the `Vehicles` schema), and the
  editor's Ship Viewer (`shipviewerpipeline/shipviewermanager/`, its context `editor/runtime/shipviewer/`). The ship it shows is `ShipViewerManager`'s choice: a vehicle by
  name, set by the hierarchy's Vehicles selection, or the table's session, set by `ShipwrightTabSystem` when the table
  opens and whenever a ship is written from it. For a vehicle `ShipViewerSystem` looks it up again whenever the choice
  or `VehicleManager.getPaletteRevision` moves; for the session it calls `ShipwrightManager.buildDraft` into a
  `ShipDraftStruct` of its own (its own compiled layout and resting meshes) whenever
  `ShipwrightSessionInstance.getSurveyRevision` moves, freeing the last draft's meshes first (`releaseDraft`).
  `ShipViewerRenderSystem` draws its meshes, and every cargo slot's first item, with the viewer's one material and its
  `u_cutawayHeight` uniform (items never cut; a slot above the cut is skipped); the editor's shared `ViewCameraSystem`
  frames `ShipViewerSystem` (its `ViewCameraSubject`), orbits, pans with the pointer, snaps (centred) and centres, and
  keeps the camera's right and up for the gizmo `ShipViewerMenuSystem` places from positions made once; buttons route through `ShipViewerBranch`. The game's own
  vehicle and item materials write the deferred G-buffer, which an editor viewport never lights, so the viewer keeps a
  material of its own on the game's vehicle vertex shader.

- **Designs in the Styles tab:** the STYLES tool's options run as built, every style, plain cloth
  (`ShipwrightManager.getDesignOptionOffset`), then every design (`isDesignOption`, `getOptionDesignName`,
  `getStyleOptionCount`). A design option taken up is held on the session (`holdDesign`, never stored as the tab's
  entry), `ShipwrightDialogSystem.update` asks once through `takeDesignQuestion` (menu `Shipwright/Design`), and
  `ShipwrightEditBranch.layDesign` commits it to `ShipBlueprintStruct.setDesignName(target, name)`. Taking up a style
  drops the design in hand. Every design is unlocked by `shipwright/styles/design`.

---

## Compile order

`ShipwrightCompileBranch.compile`: sections (lofted on a closed hull, `isLofted`) → shell → bulwarks (none on a raft or
a closed hull) → waist → walls, railings and lips → stairs → ladders → boarding ladders → hatches → ramps → grates and
glass floors → roofs (cells recorded) → openings (doors, windows glazed as panes, gun platforms and their ports) →
ladders let into the hull (`layHullLadders`) → merge pieces into parts (rails as posts and handrails, panes as sheets
reaching to their neighbours) → bowsprit → fittings (helm, console, capstan, machines, rudder, anchors, ramps, hatch
lids, grates, glass floors, port lids and linings, ladders, boarding ladders, hull ladders, roofs) → rig (flag and
spring stays last) → envelope → cargo → float → portholes (and float again when any were framed) → waterline → style. A
ship that flies (`ShipLayoutStruct.isFlying`) has no bowsprit, portholes, ballast or waterline rule, and a rudder only
under masts: `settleHull` only weighs it. `compile` lays an open-decked ship out again as a boat when what lifts it
cannot bear it. Everything that
cuts the grid runs before the merge; everything built as its own part runs after. Hatches run after stairs and ladders
so they can close the openings those cut. The waist runs before walls, stairs and furniture so they see its cut floor;
it cuts every octant first and rails the rim after, so a waist painted wide never rails its own octants.

---

## Settings

`VehicleSetting` beside `VehiclePipeline` and `ShipwrightSetting` beside `ShipwrightPipeline`, both in the shader token
list, one label per class in creation order, then the runtime and editor readers last (batch 15 moves those that only
a context reads into its context Setting). `VEHICLE_PATH` stays in `EngineSetting` (file paths are the engine's); the
quadratic, ellipse and ellipsoid factors, `QUARTER_TURN_RADIANS` and the axis sums are `EngineSetting`'s shared math.
Values a single other pipeline reads went to it: the vehicle mesher's to `GeometrySetting` (Vehicle Mesh Branch), the
hull probe to `PhysicsSetting` (Swim Branch), every `DRAFTING_*` to `CraftingSetting` (Draft Session Instance).
Units: lengths in blocks, octants (half blocks) or sub-voxels as each name says; masses in tonnes, densities in tonnes
per block.

- **Vehicle.** Drive: throttle and blades of the motors, the envelope's gas and its drag through the air. Anchors:
  cable paid out and hauled in, in blocks a second, each cable a Verlet rope of `VEHICLE_CABLE_POINTS` points, its
  taut pull per tonne of the hull's share, and the capstan's turn per block run. Cloth: every sail and flag a Verlet
  grid of columns along its edge and rows away from it. Form: surge drag runs from a fine wedge bow to a square one,
  half from how full the entrance is and half from how wide it opens. Float: how finely a draft or heeled waterline
  is solved for, and the draft of a hull that sinks. Spawn: how far beyond its half-beam a vehicle launched beside an
  entity lies clear of it. The `VEHICLE_COLUMN_*` and `VEHICLE_MASK_EXTENT_*` constants are slot indices of the
  packed column and mask records.
- **Ship sheet and cells.** Octants are the half-block partial blocks a ship is drawn in, every deck on one sheet; a
  cell packs deck, length, breadth and quarter turn into one int (`SHIP_CELL_*`). Hull and rig in octants unless
  named sub-voxels; fittings and drives in sub-voxels unless named octants.
- **Ship float and limits.** Ballast is laid until a ship sinks to its share of its sill, no deeper than its share of
  its beam; the limits are what a hull must be at its waterline to sail, lengths in blocks.
- **Ship styles.** The material slots a style paints, the band along the waterline in octants
  (`SHIP_BAND_BOUND_*` index the band's bounds), the part name suffix of every hull band by `ShipStyleSlot`, and how
  many materials a style may paint before it is reported.
- **Ship designs.** The pictures a ship flies on its flag and sets on its sails: size in texels, the blueprint key
  each is kept under, the pack the game's own are baked in, the pack and folders a player's are kept and baked in,
  the alias a picture is named with in its pack, and the fixed palette (128 colours packed as RGB: every step of a
  five-level cube, then three greys between its own). The easel's brush sizes and strength, swatches to a row, layers
  listed, cursor repeat, and its menus' entry points in list order.
- **Ship materials.** Every material a ship is built of with what a block of it weighs in tonnes as built into an
  octant (planking, spars and rope far thinner than the octant they fill), and its color in the sheet's views, is data
  in `assets/shipmaterials/`; the settings hold only its keys.
- **Shipyard.** The slope, room and depth a yard needs, how large a course is, what a ship costs
  (`SHIPYARD_COST_SHARE`), the strokes to a course and what an order costs.
- **Shipwright.** The drafting table the editor and the game share; its furniture is every furnishing. Unlocks are
  named `shipwright/<tool>/<option>`; a sided tool's two options are mirrored or one side. The furniture list is the
  helm, capstan, console, the machines (`ShipMachine`), then every furnishing table. The catalogue draws tiles under
  section headings, each picture larger than an inventory slot, fittings pictured from a corner, models of options no
  item stands for this many octants across. Draft textures in texels, ink in texels a side per octant, views at their
  finest in sub-voxels per texel, the water gauge in octants of the aft margin; ink and view colours RGBA over the
  paper. Problems keep a ship from being built; refusals say why a change, save or launch was not made. The screen
  draws between the vitality overlay and the menus.
- **File keys.** Every blueprint and style key is a `SHIP_BLUEPRINT_KEY_*` or `SHIP_STYLE_KEY_*` setting, read only
  by `ShipBlueprintArpgUtility` and `ShipStyleArpgUtility`.

## Structs kept

`VehicleRiderStruct` and `VehicleSoundStruct` became `VehicleRiderInstance` (pooled by `VehicleRiderSystem`) and
`VehicleSoundInstance` (made by `VehicleSoundBranch.attach`). The rest stay Structs because the chain cannot hold them:

- **Records inside `VehicleData`:** `VehicleHullStruct`, `VehicleHandlingStruct`, `VehicleDesignStruct`,
  `VehicleColumnStruct`, `VehicleLumpStruct`, `VehicleSailStruct`, `VehiclePartStruct`.
- **Query results and scratch:** `VehicleCastStruct` (a raycast hit), `ShipPickStruct` (what stands at an octant),
  `ShipOctantGridStruct` (scratch grid and box merge), `ShipSurveyStruct` (one survey), `ShipLayoutStruct` (one
  compile).
- **File content:** `ShipBlueprintStruct` (the edit document), `ShipMastStruct`, `ShipFurnitureStruct`.
- **Candidates:** `ShipPreviewStruct` (the catalogue's meshes, owned by the table) and `ShipDraftStruct` (the Ship
  Viewer's draft, batch 17) could become Instances when their users are cleaned.

---

## Rules for changes

- **One path in.** A vehicle type enters the palette only through `VehicleManager.registerVehicle`, from
  `ShipwrightManager.registerVehicle`. Never add a second loader or a hand-written format.
- **One file format.** Every read and write of a vehicle file is `ShipBlueprintArpgUtility`. A new blueprint field
  gets its reader, writer, `findProblem` check and the `Vehicles` schema in the same change.
- **One placement rule each.** Each kind's rule is one `find...Problem` query (`ShipwrightHullBranch` for stairs,
  ladders, boarding ladders and hatches; `ShipwrightEditBranch` for furniture, masts, doors and windows), returning
  the reason or `SHIP_PROBLEM_NONE`. `ShipwrightEditBranch.findPlacementProblem` asks it for the ghost (through
  `ShipwrightManager.inspect`) and before setting anything down, and the compile's `lay...` asks the same query before
  laying (`reportBuildProblem`), so the ghost, the table and a loaded file never disagree.
- **One footprint each.** What an option covers once set down is `ShipwrightInspectBranch.resolveFootprint`; picking,
  the ghost, the hover outline, the sheet's glyphs and the furniture overlap check all read it.
- **New option.** Add it to its tool's enum or list, list it in its `ShipwrightTab` (tool, option, section), handle it
  in `ShipwrightEditBranch.getHeldOption` / `hold` when it is a new tool, `ShipwrightManager.getOptionName`, its
  footprint, its `find...Problem`, its glyph in `ShipwrightDraftBranch.drawGlyph`, its picture in
  `ShipwrightPreviewBranch` and its `pick` order in `ShipwrightInspectBranch`.
- **Catalogue indices are entries.** `getOptionIndex`, `pickOption` and the tiles' action argument are the tab's entry
  index, not the tool's option; read the tool's own option through `getHeldOption` / `getEntryOption`.
- **New fitting.** Lay what it cuts into the grid before the merge, record its octant box in `ShipLayoutStruct`
  (`addHatch`/`addLadder`/`addBoardingLadder`/`addPort`/`addPane` pattern), build its part in `ShipwrightFittingBranch.addFittings`, draw
  it in `ShipwrightDraftBranch`.
- **New machine.** Add it to `ShipMachine` with its size and kinds (`SHIPWRIGHT_ITEM_FURNISHINGS` moves up by one), its
  key to `SHIP_MACHINE_KEYS` and the `Vehicles` schema's deck default, its rule to a `findMachineProblem`, its build to
  `ShipwrightDriveBranch.addMachines` or `ShipwrightSpaceBranch.buildMachine`, its picture to `ShipwrightPreviewBranch`,
  its unlock to a recipe. What it does in the air is read once from its part in `VehicleAssemblyBranch` into the type's
  `VehicleFlightStruct`.
- **New material a ship is built of.** A file in `assets/shipmaterials/` naming the items that count as it, or a line
  under `surfaces` in the one it belongs to; a texture no file names is timber.
- **New style slot.** Add it to `ShipStyleSlot`, `SHIP_STYLE_BAND_SUFFIXES` (empty for any slot that is not a hull
  band), the `ShipStyles` schema, and its parts to `ShipwrightStyleBranch`'s tables.
- **New category.** Add it to `VehicleCategory` and to `ShipBlueprintStruct.getCategory`, which works it out from what is
  fitted; it is never stored or picked. Ask `isOpenDecked`, `hasLift` or `isFlying`, never the category itself.
- **Rope** goes through `ShipRopeUtility.addRope` or `VehiclePartStruct.addQuad`, never `addBox`.
- **A swinging lid** is a `DOOR` part built by `createLid` and `addPanel` (frame, recessed slats, battens on the inner
  face, all inside the fitting's octant box so it never meets cargo): pivot on the hinge line at the lid's top, axis
  along the hinge, `openAngle` signed for the way it must turn. A hatch hinges on the side `resolveHingeSpin` gives
  (a longer side); check the sign against `addHatchLids` and `addPortLids`.

---

## The building yard

- **A yard is a vehicle still being built.** `VehicleManager.assembleCourses` makes a type whose parts are the courses;
  its instance draws and collides only as far as `getFittedPartCount()` (`VehicleHandle.getDrawnIndexCount`,
  `VehicleSpaceUtility.isPartInPlace`). `isBuilding()` vehicles never step, sound or mask water. Course 0 is the cradle
  and is always there.
- **A building type names what it becomes** (`VehicleHandle.getFinishedVehicle`), so a finished type is not released
  while a yard still needs it, even when its drawing is saved again.
- **The menu** is `menueventsmanager/menus/shipyard/ShipyardBranch`; the line under the crosshair is
  `ShipyardManager.describe`.
- **A texture new to ships** needs a line under `surfaces` in the ship material it is, or it counts as timber.

## Traps

- **A voyage moves the frame, not the ship.** Between planets a ship's world position stays at the ceiling of the planet
  it left and its `VoyageStruct`'s `SpaceFrameStruct` moves (`UniversePipeline.md`). Anything reading a ship's place
  must ask `isUnderway()` first if height or ground matters to it.
- **`isAirborne` decides who moves it.** On the ground or the sea a flying ship is any vehicle, moved by buoyancy,
  ground and rig; in the air `VehicleFlightBranch` takes the place of gravity, wind and rudder. `settle` alone changes
  from one to the other (`FLIGHT_LANDING_SPEED` keeps a fast touch from counting as a landing, `isFalling` takes it up
  again when the ground gives way).
- **A landed ship at rest is not stepped** (`rest`), so whatever moves the ground under it has to wake it.
- **Flight state is on `VehicleFlightInstance`**, held by every vehicle and idle on boats, so nothing asks whether it is
  there. What never changes is on the type's `VehicleFlightStruct`.
- **Air is only worked out when stale.** Anything that opens, shuts or moves something solid aboard calls
  `setAirStale(true)`, or a leak goes unseen.
- **Spawning lifts a flier clear of the ground** (`VehicleGroundBranch.resolveRise`, on its gear through
  `VehicleManager.standOnGear`); a hull half in a hillside is thrown out of it otherwise.
- **Above the highest block** a flying ship steps without its chunk loaded; below it, it waits for the ground like any
  vehicle, so it never falls through land still streaming.
- **Lasers and the free camera:** the laser follows whoever holds the helm, not the camera in the window.
- **A vehicle of another planet** than the one being played neither steps nor draws.
- **Cargo claims its cells in the solid grid.** `ShipwrightFittingBranch.verifyCargo` checks each cargo item
  against the grid `VehicleManager.buildSolidGrid` returns and then writes its cells into that same grid
  (`SHIPWRIGHT_CARGO_CLAIM_PART`), so a later item that overlaps fails as if it met the hull; no separate set.
- **A design is a tile.** Its name is its texture tile's (`designs/<Name>`, `saved/<Name>`); a cloth part carries it
  as `VehiclePartStruct.getDesignName`, set in `dress` before any style check, and `VehicleGeometryBranch`
  resolves it once into `VehicleData.getClothDesignTiles` (0 for plain or a design no longer kept). A tile baked
  outside the assets never joins the pack list (`TextureLoader.loadBakedTile`), so nothing imports into it.

- **Cloth and cables live on the instance, in model blocks.** `VehicleInstance` keeps every cloth point
  (`VEHICLE_CLOTH_POINTS` per cloth part, `VehicleClothBranch.toBase`) and every cable point (`VEHICLE_CABLE_POINTS`
  per anchor) with the step before; they are stepped in the fixed step for vehicles afloat and by
  `VehicleManager.animate` for a recording's puppets, and laid at rest by `settle` / `settleAnchors` at spawn and
  puppet creation. An anchor that holds keeps its world point (chunk and local point), turned into model blocks each
  step. Cloth parts (`VehiclePartRole.isCloth`, sails and the flag) are never drawn from their part meshes in the
  world; the Ship Viewer and command console still draw those at rest.
- **Takes carry the drive.** A vehicle track keeps its throttle and inflation in a `drive` block of its own beside
  `samples` (`RecordingFileBranch.packVehicleDrive`), so takes made before motors read as idle and empty; the Keys tab
  shows them as the Throttle and Inflation curves, and the puppet takes them before `animate` spins its motors.
- **The rig mesh pool resets in `render()`**, as `ItemModelManager`'s models do; every vehicle drawn takes the next
  mesh, so a vehicle never owns one and a puppet dropped by the recorder frees nothing.
- **Anchors hang from their cable.** The `ANCHOR` part (`HANG`) is translated from its hawse (the top of its shank,
  `VehicleMooringBranch.resolveHawse`) to the cable's last point; there is no cable part. The capstan (`WINCH`)
  turns about its pivot, the middle of its drum; motors (`SPIN`) about their axle at their hub.
- **The helm part is the steering part.** `VehicleData`'s helm is the wheel or the console (`findSteeringPart`, never
  both); `VehicleControlSystem` measures reach from its pivot, so a console's pivot is its desk.
- **A style cuts hull parts after the float**, so it never changes buoyancy, but it adds up to four parts per hull
  band part: mind `SUB_VOXEL_MAX_PARTS`. Never style before floating.
- **The envelope is weighed by its skin** (`ShipwrightCompileBranch.weighSkin`), not its boxes, and lifts from its
  bounds as an ellipsoid; its boxes only draw it.

- **Items turn the other way round** from the sheet's quarter turns. Every furnishing's footprint and slot goes
  through `ShipwrightFittingBranch.resolveItemSpin`, which also turns a door a quarter further
  (`SHIP_DOOR_FACING_TURN`) so it lies in the wall it faces across. Never pass a cell's spin to an item directly.
- **Everything stays inside the model grid.** The sub-voxel grid holds no negative cell, and a box below or beside it
  is fatal at assembly. Clamp anything hung outboard (anchors) to the sheet and to the keel.
- **Part names are unique** across a vehicle; numbered fittings (`Hatch1`, `PortLid1`, `Anchor1`, `AnchorCable1`)
  rely on it. `SUB_VOXEL_MAX_PARTS` caps parts at 255; every hatch, port lid and anchor is a part.
- **Quad-only parts have flat bounds** (a min equal to its max on one axis). Nothing may assume a part has boxes;
  `isEmpty()` counts both.
- **Fitting boxes are in grid octants** (the sheet's x plus `originX`); blueprint cells are in sheet octants.
- **Edit-time checks read the last compiled layout**, so they see the ship as it stood before the change.
- **Outlines and sections are per side.** `getOutline(deck, x)` and `getSection(x, y)` give the wider side; anything
  built on one side (shrouds, channels, anchors, the boarding ladder, `isVolume`, `isOnDeck`) reads that side's own
  value (`getOutline(deck, x, side)`, `getSection(x, y, side)`, `findWidestSection(layout, x, side)`), the side from
  `ShipCellUtility.toSide(z)`. A mirrored stroke writes both sides; `port_outline` is written only when they differ.
- **Roof cells are grouped by floor.** `addRoofs` reads `ShipLayoutStruct.getRoofCells` in runs of one floor, which
  holds because `layRoofs` walks the blueprint's sorted `roofs`, whose level is the packed cell's top bits. It tells
  where a roof meets open air from the merged grid's floor beside it, so the grid must still hold its pieces after
  `mergePieces`.
- **The vehicle shader's alpha is a dither share.** Any vehicle texture with partial alpha is drawn see-through.
- **Stairs always rise `SHIP_DECK_HEIGHT`.** A stair that cannot land a deck up is refused, never shortened;
  `SHIP_STAIR_MAX_RISE` is only the tallest a ladder climbs.
- **Menu entry points name inline elements.** An element built with `use` takes its template's id, so an entry point
  naming it resolves to nothing. Every element the system reaches by entry point (the tool buttons, the name label) is
  written inline in `menus/Shipwright.arpg`.
- **The sheet's ink is `SHIPWRIGHT_INK_SCALE` texels to the octant.** The session's sheet size stays in octants (the
  cursor's units); the pixels, the upload and the ink rect multiply by the scale.
- **Masts are only a place.** `ShipMastStruct` keeps its `x` alone; height, sails and the crow's nest are worked out
  in `ShipwrightRigBranch.addRig` and kept per mast in the layout (`getMastHeight`, `getMastSailCount`,
  `hasCrowsNest`). Read them from the layout, never from the blueprint.
- **Rails are landings.** `clearLanding` opens a bulwark, rail or railing where a stair or ladder lands;
  the table lets the waist widen into a rim that carries only its own rail.
- **Gun ports are one per gun platform.** Ports belong to the platform, never to the cannon (cargo can be taken away);
  `findPlatformProblem` refuses a platform that cuts no planking and one whose port touches a port already cut; never
  reintroduce open ports over a bulwark. A cannon's cell must equal a platform's cell (`findCannonProblem`), and the
  table snaps a cannon in hand to the platform under the cursor (`resolveMountCell`, `isMounting`).
- **Rails are posts.** `ShipPiece.RAILS` is still one octant in the grid for every rule and collision check, but is
  built by `ShipwrightHullBranch.addRailings` as posts and handrails, never merged whole. Lips and gun platforms are
  slab pieces: `ShipOctantGridStruct.mergeInto` keeps only `getHeight()` sub-voxels of their top layer.
- **Every opening through a wall is a tunnel.** Doors, windows and gun ports go through
  `ShipwrightFittingBranch.cutTunnel`: one depth for the whole opening, outboard through a curved side's open octants
  (`resolveTunnelReach`), and each column of the ring round its opening (sides, top, bottom, corners) that holds no
  piece along the tunnel's depth closed with one octant of the same wall, seated where the side's planking stands in
  that column (`frameTunnel`). Never thicken the hull to close a tunnel: one octant per open ring column only. A door
  or window finds its wall across the side with `resolveOpeningZ`, and the table keeps it at the octant found
  (`resolveWallCell`), so the compile, the cargo and the glyph agree.
- **Strokes compile as they go.** Walls, the waist and windows (`isPaintedHand`, all but the deck) are compiled at
  every octant a stroke changes; the stroke keeps whether a build problem stood before it began
  (`hadStrokeBuildProblem`), so the strict refusal at its end still compares with the ship before the stroke.
- **Glazed windows keep the sea out.** Only an open cut through the side lowers the opening sill; a window does not.
  `addPortholes` runs after the first float (it needs the draft) and the hull is floated again when it framed any.
- **The bottom deck's waist is glazed by the edit branch,** not the compile: `glazeWaist` adds a glass floor placement
  over each octant a waist stroke cut or uncovered, compiling after each, inside the same undo step.
- **Every wall kind shares one rule and one layer.** `findWallProblem` is the one rule for full walls, half walls,
  railings and lips (open floor, the waist's rail or a bulwark, or in place of the side for all but a full wall; the
  waterline only where `opensSide`), and `layWall` the one layer: in place of the side it calls `openSide`, which
  clears every layer up to the deck above walking outboard through a flared side (`clearOutboard`), otherwise
  `clearLanding` takes down a rail or bulwark; walls run after bulwarks and the waist. There is no porch: never add an
  overhanging floor; a porch is a railed stretch of deck.
- **Straight sides over a narrow deck.** `resolveSection` blends the side between two decks unless the deck above is
  drawn more than `SHIP_TUMBLEHOME_OCTANTS` inside the one below; then its own outline rises straight from the lower
  floor.
- **Every catalogue picture is built, not drawn.** `ShipwrightPreviewBranch` lays each option no item stands for in a
  scratch layout and builds it with the hull, fitting and compile branches' own builders (`mergePieces`,
  `addRailings`, `addHatchLids`, `addGrates`, `addGlassFloors`, `addPortLids`, `addLadders`, `addBoardingLadders`,
  `addPanes`, `buildHelm`, `buildCapstan`); a new option gets its picture there.
- **Grates and glass floors are fixed covers.** `layCovers` runs after hatches; `layOpeningCover` is the one extent
  rule for hatch lids and covers, `findCoverProblem` the one placement rule, and a cover takes down the waist rail
  along its sides (`unrailCover`). `addGrates` and `addGlassFloors` build every cover of a kind as fixed parts; never
  give one a hinge.
- **Masts step on decks, not the keel.** `resolveFootLayer` is the lowest deck drawn under both octants; heads are
  measured from `resolveHeadBase` and ranked from the middle mast of the line. The crow's nest stands over
  `SHIP_CROWS_NEST_TIERS` tiers, and `addMastLadder` builds the ladder up the mast's after face from the nest through
  `ShipwrightFittingBranch.addLadder`, the one ladder builder.
- **Dialogs hide the table.** A label draws over every menu's sprites, so the table's menus are hidden
  (`ShipwrightSystem.setMenusShown`) while a dialog is open, as the Settings menu hides its parent; the catalogue's
  icons are skipped then too.
- **Every leave goes through `ShipwrightDialogSystem.requestLeave`.** New, Open, Close and Pause never call the
  manager directly; the editor tab's close button reaches it through `TabManager.setCloseGuard`, and the dialog's
  close action closes the tab (`TabManager.closeTabOf`).
- **Bindings:** the table reads `CYCLE_*`, `LEVEL_*`, `TURN_LEFT`, `TURN_RIGHT` and `ROTATE_ITEM` from
  `KeyBindings`; adding one means `KeyBindings`,
  `Settings`, `SettingsUtility` (apply and store), `SettingsBinding` and its `MenuSetting` label.

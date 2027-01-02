# EntityPipeline

Code guide to `application.bootstrap.entitypipeline`: entity templates, races and their appearance, animation trees
and their playback, the player, placement, pathfinding and every resident of the world. `.claude/CLAUDE.md` still
applies in full; the NPC design is `Population.md`. Cleaned in batch 7.

---

## What it is

An entity is a template (`assets/entities/`) made of a race (`assets/races/`), each race offering genders with the
character model each requires (mesh, rig, material, animation tree) and the appearance a character starts with and may
be shaped to. `EntityManager.spawnEntity` makes an `EntityInstance` from a template; the player and every resident are
the same kind of instance, drawn the same way. `EntityPipeline` creates, in order: `BehaviorManager`, `FeatureManager`,
`AnimationTreeManager`, `BoneControlManager`, `SpeciesManager`, `RaceManager`, `EntityManager`, `PlayerManager`,
`PathfindingManager`, `LivingManager`, `PossessionManager`, `ActivityManager`, `ScheduleManager`, `RemainsManager`,
`NpcManager`. A race resolves its features, trees and rig controls while it loads, and a template its race, so each
comes after what it names.

## Where everything lives

| Folder | Holds |
|---|---|
| `behaviormanager/`, `behavior/` | Behaviors (what a template does when no player drives it) |
| `featuremanager/`, `feature/` | Appearance features by slot (head shape, hair, eyes, brows, mouth), `FeatureSlot` |
| `animationtreemanager/`, `animationtree/` | Trees (states to nodes, blends, bone masks); `AnimationStateHandle` (one body's playback), `AnimationSpringStruct` (its spring chains), `AnimationFollowerStruct` (a worn rig following the body) |
| `bonecontrolmanager/`, `bonecontrol/` | Rig controls (one slider driving several bone sliders along a curve) |
| `speciesmanager/`, `species/` | Species (`assets/species/`): the particle a being breathes and how much of it, or water, or nothing; the particles that poison it; the temperatures (dressed for home, and a player's `undressed`) and pressures it bears. A race names its species |
| `racemanager/`, `race/` | `RaceBuilder`, `AppearanceBuilder` (a race's look and creator), `RaceData`, `RaceGenderStruct` |
| `appearance/` | `AppearanceData` (a race's sliders, bodies, expressions, creator), `AppearanceHandle` (one character's look, face and followers) |
| `entitymanager/`, `entity/` | Templates, `EntityInstance`, its input, state and action handles, `EntityRenderSystem` (the one way characters draw) |
| `playermanager/`, `player/` | `PlayerManager` (per-window player and camera), `FirstPersonBranch`, `FollowCameraBranch` (trails the camera behind the eye, held in by ground and walls), `CameraShakeBranch`, `PhotoCameraBranch`, `MenuViewBranch`, `PlayerStandBranch` (stands the player before somebody to talk to, on the first clear side), `PlayerTravelBranch` (players between planets, each one's map kept in memory), the input and gesture systems, `PlayerBufferSystem`; `PlayerCameraInstance`, `PlayerPreviewInstance`, `PlayerPhotoInstance`, `MenuViewInstance` (per-window state) |
| `placementmanager/`, `placement/` | `PlacementManager` (the one route an action reaches the world), `BlockBranch`, `SnowBranch` (digging lying snow and taking snowballs), `ItemBranch`, `ItemActionBranch`, `CoverageBranch` (sowing, and gathering by hand), `ServingBranch` (eating, drinking, filling), `PlacementPreviewRenderSystem` |
| `pathfindingmanager/`, `pathfinding/` | `PathfindingManager`, `PathTerrainBranch` (where a body stands, climbs, drops, and the doors it may open), `PathSearchBranch` (A*), `PathStruct` |
| `livingmanager/`, `possessionmanager/`, `activitymanager/`, `schedulemanager/` (and their data folders) | How a being that left home lives, what a household keeps, what a being keeps to, its hours |
| `npcmanager/`, `npc/` | `NpcManager`, its branches (life, household, place, stay, guest: who stays where having left home, sight: who the camera sees, roam, trip: who is away from home and where, route: the ways they take, situation: what a trained talk is set in, frame: planned ground to chunk and back, mend: who mends what the weather broke and when, possession, routine: what its day has a resident do in any window, journey: the walk through that day, door, steer, perception, combat, speech, chat, repair, keeper: who keeps a shop and waits on its customers, `ShopPipeline.md`; warden: who charges, fines and drives out a wrongdoer, witness: who saw a killing and runs to tell, and inquest: who finds a body and looks into it, `LawPipeline.md`; moment: what is so as a talk goes on, for the dialogue to know of; need: what people ask a player for, and way: how they tell the way, `QuestPipeline.md`; seat: who rules where, rank: whom they raise, and holding: shops and land they sell and what they put by for the owner, `RankPipeline.md`), `NpcTableStruct` and the other packed tables, `NpcRenderSystem` |
| `remainsmanager/`, `remains/` | The dead: `RemainsManager` and its branches (body: a figure laid as a ragdoll and divided, content: what is on it, strike: blows on it, hold: dragging it), `RemainsRenderSystem`; `RemainsInstance`, `RemainsCastStruct` |
| Per window (`RuntimeContext` creates them) | `playermanager/InputSystem`, `PlayerSystem`, `PlayerRenderSystem`, `PlayerDiscoverySystem`; `npcmanager/NpcSystem`, `SpeechBubbleSystem`; `placementmanager/PlacementPreviewSystem` |
| `inventory/`, `progression/`, `statistics/` | The handles an instance carries (worn and held items, conduct and discovery, health and stats); `EquipmentBoxStruct`, `EquipmentAnchorStruct`, `EquipmentBoard` |
| `util/` | `BoneControlCurveUtility` (a control's monotone curve) |

Constants: `EntitySetting` beside the pipeline (moved out of `EngineSetting` in batch 7), listed in
`ShaderSetting.SHADER_TOKEN_SETTING_CLASSES`. Labels follow the creation order: the builders' keys, the animation
state, rig springs and colliders, bone sliders and controls, appearance and the creator, face animation, the entity rig
and player, spring wind, rendering, the player's camera, menu view, shake, photo camera and placement preview,
pathfinding, roaming, trips, possessions, days, then the residents. Keys are `<CLASS>_KEY_<NAME>` under `<Class>
Builder`.

## Who owns each operation

- **Equipment boxes are the body's:** a race's `"equipment"` lists its boxes in the board's order (name, label, the
  body slots it stands for, `hand`, `pack`, `hideable`, `side`, `board`, `anchors`). `EntityInstance.applyRace` hands
  them to `InventoryHandle.assignEquipmentBoxes`; the first two hand boxes are the main and off hand, the first pack
  box holds the pack. A piece goes in a box when its fit has an option taking up every slot the box stands for, or the
  box is a hand; two pieces never share a slot. `InventoryHandle.equipDisplacing` hands back what it knocks off;
  the inventory stows it (the box's own piece trades places, the rest go to the pack or a hand, else
  `ProjectileManager.dropAround` drops them at the wearer's feet). A box of board `none` is never shown, for pieces
  fitted another way, as an implant. Saves and away lives name boxes.
- **Size:** `EntityInstance` holds every body's size to whole sub-voxels (sixteenths) on construction and every
  `setSize`, so callers that change it in place call `setSize` after. Only the height scales the drawn model; width and
  depth are collision and spacing only (a human is 9/16 by 5/16).
- **Spawn:** `EntityManager.spawnEntity` and `despawnEntity`; `createPuppet` makes an instance that is only drawn (a
  recording's actor). `rerollEntity` rolls an instance again in place.
- **Dress:** `EntityManager.dressEntity(entity, lootTableIDs, seed, armsStruct)` draws loot tables and wears what they
  give: a template's `outfit` when `rerollEntity` makes a new character, a resident's gear when `NpcManager` raises it
  (`NpcDressBranch`). An NPC definition with `gear` wears that; one without dresses by its class and how well off the
  land is, strayed by its own draw (`SocialClassManager`, `KingdomManager.findLife`), so most trades should name none.
  The arms are those the gear shows, null for none: an NPC with `wears_arms` wears those of whoever holds the land
  (`KingdomPipeline.md`).
- **A new character's place:** `EntityManager.resolveStartChunk` draws random chunks until one lies in a biome people
  could live in with the sun well up, a set number of tries at most.
- **Draw:** `EntityRenderSystem.pushCharacter` is the one way a character is drawn, for the player, residents, puppets
  and the editors' previews: body, features and gear as skinned and rigid draws through the render queue, placed
  relative to the viewer's chunk across the world's wrap. Characters move, so they stay on the per-frame path, never
  retained calls.
- **Animate:** `AnimationStateHandle` plays an instance's tree each frame (layers, blends, actions, masks, the face,
  springs), allocating nothing; `TransformUtility` and `CurveUtility.smoothstep` do its math.
- **Hands:** an anchor marked `hold` names the `grip` parameter of the hand that closes round what it holds
  (`RIGHT_GRIP`, `LEFT_GRIP`: 0 at ease, 1 round a handle, 2 a fist). `EntityInstance.closeHands` eases each toward
  holding while its box shows a piece, a fist while it fights empty handed, else rest. The tree's `right_hand` and
  `left_hand` layers pose the fingers by it, and the additive `right_carry` and `left_carry` turn the forearm and wrist
  so what is held points ahead, under the action and combat layers, whose clips place the arm themselves.
- **Appearance:** `AppearanceHandle` holds one character's sliders, colours, details and features and applies them
  to the bones (`applyProportions`); a control's curve is `BoneControlCurveUtility.evaluate` (Fritsch and Carlson
  through the keys, `CurveUtility.hermite` per segment) into a caller's scratch.
- **Player:** `PlayerManager` owns each window's player, camera, zoom, first person, photo mode and menu view, made
  in `spawnPlayer` and forgotten in `despawnPlayer`. Only the hovered window's player updates. A character just created
  starts in first person (`holdFirstPerson`), a loaded one behind.
- **The preview camera** (character creator, bag) is `PlayerManager`'s, its state in `PlayerPreviewInstance`: turned and
  tilted by hand (`rotateCharacterPreview`), brought back to a side (`faceCharacterPreview`), moved in on bones
  (`focusCharacterPreview`). `FollowCameraBranch.keepClear` holds it in front of the ground, and a new preview whose view
  is blocked is turned a step a frame until it is open.
- **The follow camera:** only `FollowCameraBranch.trail` places it, a spring arm as engines have: `probeSolid`
  (`PhysicsPipeline.md`) goes back from the eye with a box holding the whole near plane, the camera comes in at once and
  eases back out. How far it is held in (`PlayerCameraInstance.getHeldDistance`) is kept apart from the zoom, so
  `isFirstPerson` still means what the player chose, and the controls never change because a wall is near. What is drawn
  goes by the distance shown: the bend of the chest, and the head hidden within `CAMERA_FOLLOW_HEAD_DISTANCE`
  (`isHeadHiddenForWindow`). Aiming is from the eye and never moves with it.
- **Actions:** `PlacementManager` is the one route a player's or a resident's action reaches blocks and items; the
  preview resolves the same way the action would. A station takes what is held first: `layOnStation`, or bare hands take
  back what lies there; `findTargetStation` alone says which one is aimed at. Food in hand is had only where Use would
  meet nothing else (`isActedOn`: a thing that opens or acts, cargo, somebody in reach), and is set down with the walk
  key held.
- **Ways:** `PathfindingManager` is the one place a way is found, a capped number of searches a frame: `findPath` for a
  body chasing or fleeing, `findWay` for a leg of a resident's day (further, the same for the same ground, through shut
  doors, answering whether all the ground was there to read) and `collectGround` for the columns one can stand on within
  a walk of any of several others. `PathGait` says what is let by: `WALKING` goes round furniture, `SQUEEZING` past it,
  `LOOKING` past it without listing the columns it fills, so a packed room is still seen whole. Furniture too low or
  too slight to matter is stepped over or round, so nothing small set down moves a way.
- **The dead:** `NpcManager.defeat` marks who falls; on the resident's next turn its branches hear of it and
  `RemainsManager.lay` takes over its very figure (the instance, look and gear), so nothing pops, and `finish` lets
  the last blow tell on it. The race's `"body"` (`BodyPartStruct`) gives the parts, their weights, joints, toughness
  and containers. A part cut through becomes a second `RemainsInstance` of the same body, its rows switched off in the
  first; `EntityRenderSystem.pushRemains` draws both through a `SEVERED` bone mask. The vessel is a real container
  item, opened by the inventory as any other (`InventorySessionInstance`); a thing taken out of it is taken off the
  figure (`RemainsContentBranch.refresh`). `cast` is the one ray test against the dead, for blows, the hand and the
  note on the screen alike. The design is `Remains.md`.
- **Residents:** `NpcManager.spawnResidents` and `despawnResidents` are the one way residents enter and leave the
  world, as their chunk's items do. Who lives where on a day is worked out from identities and the day
  (`NpcLifeBranch`, `NpcHouseholdBranch`), never stored, so a home brings back the same family.
- **A city of thousands:** only who is in the camera's sight is drawn and animated (`NpcSightBranch.isSeen`: in the
  view, and close by when under a roof), and everybody seen shares `NPC_ANIMATIONS_PER_FRAME` full animations a frame,
  the far ones moving in longer steps. Homes are furnished and filled a few a frame (`NPC_PLACES_STOOD_PER_FRAME`,
  `NPC_PLACES_PEOPLED_PER_FRAME`). Measured at 4,062 residents in 736 homes, without drawing, on a slow cloud machine:
  19 ms a frame in the middle and 39 ms at worst, against 85 to 165 ms before.

## Setting notes

- **Animation State.** The range an action's playback rate may be scaled within.
- **Rig Springs.** Substeps no longer than the step, at most the step count per update and no more time than the delta
  allows, reset when a body travels farther than the reset distance in one update; a joint swings at most the angle
  whose cosine is given. The ranges and default radius a rig may author stay in `AnimationSetting`.
- **Rig Colliders.** The floats one collider's two ends take, and the share of the way from its joint a bone must meet
  a collider before it is pushed.
- **Bone Slider Names.** A sided bone's suffixes, and what joins a bone slider's bone and channel in its name.
- **Bone Controls.** The most keys one drive's curve may hold, and a key's two floats (place, share).
- **Bone Control Curves.** The most points one holds (both ends and every key), the layout of its scratch (places,
  shares, tangents, slopes), and the tangent limit that keeps it from overshooting.
- **Appearance.** The keys of a race's colors, amounts, painted layers and shading bindings, the range an amount
  takes when the race leaves it out, and the range a shape slider takes when its template leaves it out. The colors,
  amounts and layers themselves are the race's (`AppearanceBuilder`).
- **Hand Grip.** The values of the grip parameters and how fast a hand opens and closes.
- **New Character.** How many places are tried, and the sun height and habitability one must have.
- **Appearance Features.** The name a look gives a slot to wear nothing there, so a gender can go bald under a race
  that gives hair.
- **Appearance Creator.** The blocks of a race's "player" flags, the section a layout gains for each kind of option it
  leaves out while the player is offered it, and the layout a race without "creator" is shown in.
- **Face Animation.** A race's expressions are clips by name: the one named blink plays by itself, once at a
  pseudo-random moment in every interval of a length each character draws between the two given, its clip closing the
  lids fully at the phase given; any other fades in and out over the fade given; the salt seeds each character's
  blinks.
- **Appearance Bones.** The least a face slider's scale may leave a bone at, so a bone never turns inside out.
- **Race Builder.** An overlay region's four floats (least U and V, most U and V).
- **Spring Wind.** The share of the wind's speed the air moving past a body carries into its springs' drag, and the
  gusts it swells and eases in on the wind's own clock, as the hair shader's gusts do.
- **Character Preview.** While a slider is worked the preview closes in on the bones it moves, framing them with this
  margin and never tighter than the smallest radius; turning the view eases it back out, and once the turn has stopped
  for the release time it eases back in.
- **Placement Preview.** The frame drawn round the cell or octant a piece is laid in or a blow breaks, and the ghost of
  an item set down, green where the game takes it, red where it refuses and black on what breaks; the frame's bars are
  sub-voxels thick and it stands a share of its size proud of the cell.
- **Residents.** How far an NPC wanders and how near counts as arrived, how long it walks before giving up, how far off
  it is drawn, how what it drops is thrown clear, its default profession, the salts its level, gender, gear, loot and
  bonds are drawn with, how many traits it draws, the bond reach and chance, how far off it overhears, how the packed
  tables grow, and the value each table's empty slot holds.
- **Resident Sight.** How far out NPCs are drawn, square about a player, how far off where a player looks a being
  still shows, the height of a being's eye, and how far off a being could still be seen.
- **Resident Journeys, Resident Doors.** How many windows an hour of a day is cut into, how much further than the crow
  flies a way is reckoned, how near its leg a being must stand to go on along it, how soon a leg whose ground was
  missing is tried again, how much a clock may jump before everybody is stood afresh; how near a being comes before a
  door opens and how long it stays so.
- **Resident Speech.** How many lines hang over heads and for how long; greeting checks, reach, chance and cooldowns;
  how many chats run at once, how they open, how near, how long apart their lines and how many, and the chance a
  speaker notices a listener.
- **Resident Repair.** How often a calm resident looks for damage, how far from home, how near it stands to mend, how
  long the mending and the walk may take.
- **Mending.** The hours a day of mending is asked for, cleared up, gathered for and worked in, how many buildings are
  looked over a frame, how many homes a hire tries, how far below a hole and outside a wall a hand stands, how long it
  keeps to one hole, and the salts. When a block is set back is the world's (`WorldSetting`, Construct Weathering): move
  both together.
- **Resident Situation.** What a trained talk may be set in (`NpcSituationBranch`): how often they are in a mood, know
  you, are busy or hurt, and how often you are armed or in blood, or a body lies near. Only the being's mood and regard
  are ever touched, and both come back when the talk ends.
- **Resident Minds.** An NPC's temper defaults, how often and how far it looks about, how long a blow provokes it, how
  a defender takes a side, and how it fights (aim, reach shares, fleeing, circling, guards, feints, pauses, combos).
- **Resident Lives.** Lifespans and coming of age unless a race says, how spots pass, stand-ins, the shares a child
  takes after its two parents, how often residents are looked over, a player's reach that freezes comings and goings,
  and the salts a life, size and build are drawn with.
- **Tenures, Households, Places Backstories And Stays, Roaming, Days, Possessions.** As `Population.md` describes:
  the lengths, chances, counts and salts each is drawn with, the bonds a family makes, the four waves of a roamer's
  sway, and the tags and roles a possession serves when it names none. Furniture a household keeps is filled
  by `NpcPossessionBranch` as it is set there, as its place is marked or its possession's `"filling"` says
  (`FurnishingPipeline.md`).
- **Trips.** The days of a period, how many homes send somebody, streams of travellers a town, towns away at most, how
  near a road one is met, crossings kept, homes looked at a frame, and the salts each is drawn with. The kinds of trip
  are `assets/trips/`, loaded by `TripManager` (`tripmanager/`, `trip/`), created after the schedules and shops it
  names.
- **Pathfinding.** Searches a frame, nodes one may open and hold, reach, waypoints and obstacle layers, how far a body
  climbs and drops (in sub-block layers), step costs and the goal's pull, when the goal counts as reached, and how a
  stuck walker is found.

- **Remains.** How long a body lies and how many are looked over a frame; how far a blow and a hand reach and what the
  blow that kills adds; how a struck or parted piece flies; where a dragged part hangs, when it slips from the hand and
  how heavy a body slows the walk; how far off the dead are drawn.
- **Witnesses, Inquests.** As `Law.md` describes: sight, the cry, the seconds a witness stands cornered, bolts and needs
  out of sight, whom it runs to, prices and chances of silence; how a body is found, looked into and carried off.

## Structs kept

`NpcWitnessStruct` and `NpcInquestStruct` are short-lived records of one errand, held by their branch;
`RemainsCastStruct` is a ray's result handed between calls; `BodyPartStruct` is part of its race's Data.

The packed resident tables (`NpcTableStruct`, `NpcPlaceTableStruct`, `NpcLedgerStruct`, `NpcRoamStruct`,
`NpcTenureStruct`) are component arrays swept by the branches; lineage, household, stay, chat, combat and speech
Structs are scratch or short-lived records the branches trade; the animation layer and node Structs, appearance
targets, drives, shapes, sections, tabs and options, `RaceGenderStruct`, `EquipmentBoxStruct`,
`EquipmentAnchorStruct`, `NpcBondStruct`, `NpcTemperamentStruct` and `ScheduleBlockStruct` are parts of their owner's
Data; `AnimationSpringStruct`,
`AnimationFollowerStruct` and `PathStruct` are per-body simulation scratch; `UseTargetStruct` and
`PlacementPreviewStruct` are a resolved aim handed between calls. The three per-window player records became Instances
in batch 7.

## Traps

- **Texture streaming follows the player through a push.** `PlayerManager.update` pushes the main window's player
  position, velocity, field of view and window height to `TextureManager.pushTextureStreamViewer` each frame; the
  shader pipeline never reads the player.
- **Never save an ID.** Residents, homes and spots are known by identity; tables, races and features by name.
- **A spring chain runs only while something worn weighs onto one of its bones**, and a body moved farther than the
  reset distance starts its springs afresh.
- **The face layer is read, never copied:** the appearance's own arrays are read at every pose.
- **A weapon clip plays only on the rig it was made for.**
- **A life must outlast coming of age even at its shortest**, or no being of the race could ever hold a spot
  (`RaceBuilder` refuses it).
- **A being moving between two places never stands in both:** check `isAbsent` before standing anyone.
- **Hidden residents only:** what comes or goes while a player watches waits until no one sees it.
- **A body follows its hips:** its chunk and place are its root part's, so what is saved, drawn and found all agree; a
  severed piece has a root of its own.
- **The dead are not residents.** A fallen resident's slot is freed; know a body by `getIdentity()`, never by a slot.
- **A body may not come apart** (`isDivisible`) when it was not grown; it is only shoved.
- **Aboard a ship** a body lies in the world and not on the deck's grid, so a sailing ship leaves it behind.
- **Scratch is per owner:** `AnimationStateHandle`, `AppearanceHandle`, the branches and the editors each hold their
  own curve and matrix scratch; never share one across threads.

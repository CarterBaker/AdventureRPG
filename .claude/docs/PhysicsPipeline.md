# Physics Pipeline — Instructions for Claude

How entities move, collide, swim, climb and get hurt by the world, and how rays find blocks. `.claude/CLAUDE.md` still
applies in full.

---

## What it is

`PhysicsPipeline` creates `PhysicsNoiseManager` (first: collision reads it on every axis test), `MovementManager`,
`RaycastManager` and `RagdollManager`. Everything runs in sub-block units against the chunk grid; nothing here draws.

## Where everything lives

| Folder | Holds |
|---|---|
| `movementmanager/` | `MovementManager` and its branches: `MovementBranch` (horizontal), `GravityBranch` (gravity, the one jump impulse), `SwimBranch` (every liquid interaction), `LedgeBranch` (clambering), `FlightBranch` (free flight), `FacingBranch`, `BlockCollisionBranch`, `HazardBranch` (falls, breath), `ExposureBranch` (the planet's cold, heat, pressure and poisons), `NaturalGroundOffsetBranch`, `MovementSoundBranch`, `SnowTreadBranch` (prints, trenches, wading and what stands under a foot) |
| `physicsnoisemanager/` | `NaturalNoiseSystem` (bakes the natural noise lattice once and pushes it to `NaturalNoiseData`), `PhysicsNoiseManager` (CPU sampling of it) |
| `raycastmanager/` | `RaycastManager`, `BlockCastBranch` (sub-block DDA), `BlockProbeBranch` (a small box along a ray, against the ground as drawn) |
| `ragdollmanager/`, `ragdoll/` | `RagdollManager`, `RagdollStepBranch` (one fixed step of a dead body), `RagdollCastBranch` (a ray against its parts); `RagdollStruct` (its parts' places, turns and speeds) |
| `util/` | `BlockCastStruct` (a cast's result, written in place), `RayBoxUtility` (the one ray-against-box test), `SubBlockSampleUtility` (sub-block world queries) |

## Who owns each operation

- **Moving an entity:** only `MovementManager.move`, in its fixed order: liquid contact and ladders, leaps, horizontal
  movement, swimming or climbing or gravity, collision against vehicles then the world, correction, water state. A
  resident keeping to its day is the one exception: its way is already known to be clear, so `MovementManager.carry`
  sets it along with its movement state and `turn` faces it, with no physics at all.
- **A jump:** only `GravityBranch.jump`, with the height already adjusted by `SwimBranch`.
- **Collision:** only `BlockCollisionBranch`, one axis at a time with a thin skin; solid world items near the move are
  gathered once per move and clamp the same sweep.
- **Hurt by the world:** only `HazardBranch` and `ExposureBranch`, through the combat damage path as a share of health
  with no source.
- **A dead body's fall:** only `RagdollManager.step`, called by `RemainsManager` for each body awake. Extended
  position based dynamics over rigid parts (Müller et al. 2020), as engines step ragdolls: substeps, joints, bend
  limits, contact with friction, and speeds read back. A body still for `RAGDOLL_SLEEP_SECONDS` sleeps and costs
  nothing.
- **Ray against a box:** only `RayBoxUtility` (world item picking and combat targeting both use it).
- **Ray against blocks:** only `BlockCastBranch`; callers pass a `BlockCastStruct` they own.
- **Box along a ray:** only `BlockProbeBranch`, through `RaycastManager.probeSolid`: how far a box goes before it meets
  solid blocks, natural ones where the noise bends them and open ground at the top of its snow. A side with something
  already closer than the box is wide is narrowed to fit for the whole way, so a wall alongside never stops it. World
  items, trees and vehicles do not stop it.

## Settings

`PhysicsSetting` beside `PhysicsPipeline`:

- **Physics & Movement.** Gravity, skin, ground snapping, and `FALL_SPEED_SQUARED_FACTOR` (the 2 in `v² = 2gh`, used
  by the jump impulse and by fall damage alike). `STEP_UP_HEIGHT_BLOCKS` is one `GeometrySetting.SUB_BLOCK_SIZE`.
- **Ledges.** A grounded entity walked into a ledge no higher than the clamber height climbs it with its hands, and one
  in the air blocked by a ledge its arms reach above its head grabs the edge and pulls itself up; each moves along a
  path swept clear before it starts, rising over its rise span and stepping onto the ledge over its forward span, both
  shares of its duration, and plays the state's clip for exactly that long.
- **Hazards.** A landing faster than a fall from the safe height hurts by the share of the way on to the lethal height
  its speed reached; a breath lasts so long under water or buried and returns once clear, and once spent every tick
  costs a share of health.
- **Exposure.** Once a tick an entity feels the air around it against what its species bears (`EntityPipeline.md`):
  temperature, pressure at its height, and each poison's partial pressure, each hurting by how far past its limit it is.
  Breath is held while the partial pressure of what it breathes is too low. A rider in a sealed cabin or a filled shield
  is sheltered from all of it (`VehicleRiderSystem.isSheltered`). A player feels the undressed range widened by its
  `warmth` and `cooling` stats, plus the sun unless shaded; what it feels eases into its thermal stress, which hurts
  only past 1 either way and which `ThermalSystem` draws.
- **Air of one's own.** Two stats, given by items and servings as any stat is, stand between a body and the air: above
  nothing `air_supply` means no breath is held and no poison drawn, wherever it is (`HazardBranch.canBreathe`,
  `ExposureBranch`); `sealing` of `EXPOSURE_SEALED` or more means thin air is not felt. Air that presses too hard is.
- **Snow Tread.** Every size is a share of the body's own, so a hare barely marks what a giant strides through.
- **Facing**, **Flight.** Turn smoothing and twist limits; free-camera flight speeds.
- **Block Probe Branch.** `PROBE_STEP_METERS` stays under half a block, or a probe could step over a sub-block;
  `PROBE_HALVINGS` settles where in the step it stops, to under a centimetre.

The fixed step (`FIXED_TIME_STEP`, `MAX_FIXED_STEPS_PER_FRAME`) is `EngineSetting`'s: `EnginePackage` runs it.

## Structs kept

`BlockCastStruct` is a caller-owned result written in place, never allocated per cast. `RagdollStruct` is one body's
simulation state in flat arrays, stepped in place.

## Traps

- Gravity is the planet's: `GRAVITY_FORCE` times its `gravity_multiplier`, for falls and fall damage alike. Aboard a
  flying ship it is `VehicleRiderSystem.resolveGravityMultiplier`, and a rider for whom `isWeightless` holds floats
  (`drift`) in place of falling.
- A turn in `RagdollStruct` is four floats, w first (`RAGDOLL_TURN_X` to `_Z`), from how the part stands at rest.
- A ragdoll never moves while a chunk about it is not loaded, and lies in the frame of its own chunk.
- Y is owned by gravity on land and by swimming once submerged; `MovementBranch` never touches it.
- Collision scratch (item boxes, ledge reach) lives on the branch; never allocate per move.
- The natural ground offset reads the same lattice the tessellation stages displace terrain with; change both or
  neither.

# Combat Pipeline — Instructions for Claude

Weapons, attacks, guards, blows, damage and thrown things. `.claude/docs/Progression.md` holds the damage and power
formulas. `.claude/CLAUDE.md` still applies in full.

---

## What it is

`CombatPipeline` creates `WeaponManager` (weapons load on demand when an item or entity names one), `CombatManager`
(every entity's actions and all damage) and `ProjectileManager` (everything thrown or fired in flight).

## Where everything lives

| Folder | Holds |
|---|---|
| `weapon/`, `weaponmanager/` | `WeaponData`, `WeaponHandle`, `AttackStruct`, `WeaponRigStruct`; `WeaponManager`, `WeaponLoader`, `WeaponBuilder` |
| `combatmanager/` | `CombatManager` and its branches: `AttackBranch`, `StrikeBranch`, `GuardBranch`, `ThrowBranch`, `DamageBranch` |
| `combat/` | `BlowStruct` (the one blow scratch every deliverer fills), `BlowOutcome` |
| `projectile/`, `projectilemanager/` | `ProjectileInstance`; `ProjectileManager`, `ProjectileFlightBranch`, `ProjectileLandingBranch`, `ProjectileRenderSystem` |
| Per window (`RuntimeContext` creates it) | `projectilemanager/ProjectileSystem` |
| `util/` | `CombatDirectionUtility` (two-axis input to a `CombatDirection`) |

## Who owns each operation

- **A blow landing:** only `CombatManager.land`, with a `BlowStruct` filled by the deliverer (strike or projectile).
- **Damage to an entity:** only `CombatManager.damage` → `DamageBranch` (guard, mitigation, bleeding by damage type).
- **A blow on the dead:** `StrikeBranch` asks `RemainsManager.cast` when it meets nobody alive nearer and lands the blow
  through `RemainsManager.strike`; a damage type's `severs` is the share of it that cuts (`Remains.md`). The blow that
  kills tells on the body through `RemainsManager.finish`.
- **A blow on a workshop station** that meets nobody first is a stroke of the work there (`WorkshopManager.strike`).
- **Anything flying:** only `ProjectileManager.launch` (hand throws, cannons) and `drop` (let fall, no blow).
- **A raised shield** (`VehicleCastStruct.isShieldHit`) spends anything flying at it from outside:
  `ProjectileFlightBranch.burst` hands its blow to `VehicleManager.strikeShield`, which explodes it there.
- **Landing a projectile:** only `ProjectileLandingBranch`, snapped to the sub-voxel grid; a block piece becomes a
  sub-block of its block in the nearest octant that takes it.
- **A shattering item** (`shatters_into`): `ProjectileFlightBranch` puffs its snow and marks it shattered in place of
  landing; `ProjectileManager` drops it. Its blow still lands.
- **A vehicle's lasers** are no projectile: `VehicleLaserBranch` casts the beam and hands `CombatManager` the blow; a
  vehicle that is hit takes it through `VehicleShieldBranch.strike`.
- **Drawing projectiles:** `ProjectileRenderSystem`, per frame (they move, so no retained draw), one pooled item
  model each from `ItemModelManager`.

## Settings

`CombatSetting` beside `CombatPipeline`: the weapon loader and builder keys first, then:

- **Combat.** A blow's momentum is the mass it drives times its speed, and does a point of durability's work for every
  `BLOW_MOMENTUM_PER_DURABILITY` of it.
- **Combat Gestures.** A step's side read from the movement axes, each a whole step of one.
- **Weapons**, **Throwing**, **Projectiles.** Defaults, throw power, drag, tumble and the render radius.

## Structs kept

`BlowStruct` is per-manager scratch; `AttackStruct` and `WeaponRigStruct` are immutable parts of `WeaponData`.
`BlowOutcome` is a code result, not content.

## Traps

- A projectile's tumble rotates about its shape's centre through `TransformUtility.transformDirection`; never read
  `Matrix4.val` slots by number.
- Every hurt the world deals goes through `HazardBranch` and `ExposureBranch` (physics) into `damageShare`, a share of
  health with no source.

# Universe Pipeline

Code guide to `application.bootstrap.universepipeline`: atoms, particles, the universe and its star systems, planets'
air, moons and rings, where everything in space stands, and flying between planets. `.claude/CLAUDE.md` still applies
in full.

---

## What it is

A **universe** (`assets/universes/`) holds star systems; a star system names its star, its **planets**
(`assets/planets/`, TerraArcana among them) and its comets. A planet is what the world pipeline calls a world: its
`WorldHandle` carries its grid, its map, its generation and, from this pipeline, its orbit, atmosphere, moons, rings
and meteor showers. The names inside the code still say world for a planet.

`UniversePipeline` is created before the calendar and world pipelines (`AtomManager`, `ParticleManager`,
`UniverseManager`), so a planet's builder finds everything it names. `SpaceManager` is created with them and fetches
the clock, the worlds and the vehicles in `get()`.

## The owner's rules

- **One scale for everything.** The universe file's `scale` (0.052389, about 1 to 19.1) multiplies every real length:
  radii, orbits, ring and moon distances, the star. TerraArcana is Earth at that scale. Never scale one body alone.
- **TerraArcana's gravity is 1**; every other planet's `gravity_multiplier` is a share of it.
- **Air is made of particles, particles of atoms.** `Atoms.arpg` (symbol, mass, color) is the base later content (ores)
  builds on; `Particles.arpg` combines atoms; a planet lists each particle's share of its air and its surface
  pressure. Everything else about the air (molar mass, scale height, scattering, thickness of the sky, partial
  pressures at a height) is worked out from those by `PlanetAtmosphereStruct`, never written down.
- **Species say what they breathe, what poisons them and what they bear** (`EntityPipeline.md`); the planet never says
  who survives.
- **One calendar for the universe**, one clock to a save; a planet names only its seasons (`CalendarPipeline.md`).
- **A planet nobody visits costs its overview only** (a 1536 by 256 picture of its six faces). Its map is read when a
  player nears or enters it and let go after (`WorldPipeline.md`).

## Where everything lives

| Folder | Holds |
|---|---|
| `atommanager/`, `atom/` | The atom palette |
| `particlemanager/`, `particle/` | The particle palette, each summed from its atoms |
| `universemanager/`, `universe/` | `UniverseManager` (the universe the engine settings name: scale, systems, planet names, which system a planet is in), `StarSystemStruct` (the star: luminosity and color from its radius and temperature, and what it gives at a distance), `CometStruct` |
| `planet/` | What a planet's `WorldData` carries: `PlanetOrbitStruct`, `PlanetAtmosphereStruct`, `PlanetMoonStruct`, `PlanetRingStruct`, `MeteorShowerStruct` |
| `space/` | `SpaceBodyStruct` (a planet's place, equator and spin this frame, and the ellipse it keeps round its star), `SpaceFrameStruct` (a place and a set of axes among the planets) |
| `spacemanager/` | `SpaceManager` (where everything stands, each grid's frame), `SpaceGroundBranch` (the square of ground painted under a ship near a planet), `SpaceBufferSystem` (the globe pictures and the `SpaceData` UBO) |
| `util/` | `PlanetArpgUtility` (reads a planet's orbit, air, moons and rings), `PlanetUniformUtility` (packs them for shaders), `SpaceFrameUtility` (turns between frames) |

## Where a star system stands

- The system's own axes are fixed: the planets circle in its x and y plane, z is its north, the star is at the origin,
  lengths are metres at the universe's scale, in doubles. The star sphere and the comets are fixed to these axes, so
  the stars are the same from every planet and from space.
- A **frame** is a place and a matrix whose columns are its own axes seen from the system. On the ground a grid's frame
  is the level ground under its camera; aboard a ship on a voyage it is the ship's.
- `SpaceManager.advance()` runs from `ClockManager.update()` once the clocks are read: planets first, then every
  voyaging ship is carried along with the planet nearest it (`VehicleManager.carryVoyages`), then every grid's frame.
  A ship moved on any other clock would jitter against its planet by a frame of orbit, kilometres at a time.
- Out in space `ClockInstance.enterSpace` takes the sun and the moons from the frame, so the sky, the light and the
  phases use the one path the ground uses.

## Flight between planets

There is no space mode and no loading. A ship with a **star drive** (`Vehicle.md`, Drives) flies up through the same
sky it sailed under:

1. **In the sky** it is an ordinary vehicle on an ordinary grid, its weight borne by the drive.
2. **Past the ceiling** (`SpaceBodyStruct.getCeiling()`: six scale heights of the air, at least 3 km) its voyage begins.
   The ship stops moving on its grid and its `SpaceFrameStruct` moves among the planets instead. By then the ground has
   already given way to the planet's globe drawn by the sky (`SKY_SPACE_FADE_FIRST` to `SKY_SPACE_FADE_LAST` of the
   ceiling), so nothing is seen to change.
3. **On the voyage** its speed is its distance from the nearest planet or the star over `STAR_DRIVE_CLOSING_SECONDS`,
   so any crossing takes a minute or two and every arrival slows by itself.
4. **Nearing a planet** (`SPACE_MAP_NEAR_RADII`) that planet's map is read on the thread pipeline.
5. **Below its ceiling** `SpaceManager.resolveGroundPlace` finds the block under the ship, the ship and everyone aboard
   change world there, and the grid streams the new ground from far below as it does under any ship. A ship arriving
   before the map is read is held just under the ceiling.

`VehicleStarDriveBranch` owns all of it on the vehicle's side, `VoyageStruct` keeps a ship's place, and
`VehicleRiderSystem.crossTo` with `PlayerTravelBranch.crossTo` takes the riders. While the ground is out of sight
(`GridInstance.isGroundHidden`) it is not drawn and the grid lets its chunks go a few a frame (`ChunkQueueManager`), so
the change of planet itself has nothing left to clear. `PlayerTravelBranch.send` (the
console's `travel` command) crosses without a ship by the same steps.

## Drawing it

`sky/util/SkyPlanets.glsl` draws every planet from `SpaceData`, the farthest first: a point while it is under a pixel,
else a ball whose ground is read from its row of the globe picture, lit from the side the sun is on, with its air as a
rim and a halo. The planet the camera stands on is drawn the same way as the ground below fades
(`includes/SpaceFade.glsl`). `SkyRing.glsl` lays the rings of the ringed planet standing largest. Terrain, water and
clouds write `1 - resolveSpaceFade(distance)` as their alpha, so a new surface that lies on the ground must too.

## Constants

`UniverseSetting`, one label to a class in creation order, in the shader token list.

## Traps

- `SPACE_MAX_BODIES` planets to a system and `PLANET_MAX_MOONS` moons to a planet are array sizes in UBOs.
- A body is found by its `WorldHandle` (`getBody`), null for a planet of another system.
- Never keep a `SpaceBodyStruct`'s place across frames; keep the body and read it.
- Interlaced PNG maps are refused; save maps without interlacing.
- A planet with no `Overview.png` has no globe in the sky.

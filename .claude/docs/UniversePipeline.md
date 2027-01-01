# Universe Pipeline

Code guide to `application.bootstrap.universepipeline`: atoms, particles, substances, the universe and its star systems,
planets' air, moons and rings, where everything in space stands, and flying between planets. `.claude/CLAUDE.md` still
applies in full.

---

## What it is

A **universe** (`assets/universes/`; the one that ships is `D14Delta`) holds star systems; a star system names its star,
its **planets** (`assets/planets/`, TerraArcana among them), its comets and its place among the stars. A planet is what
the world pipeline calls a world: its `WorldHandle` carries its grid, its map, its generation and, from this pipeline,
its orbit, atmosphere, moons, rings and meteor showers. The names inside the code still say world for a planet.

`UniversePipeline` is created before the calendar and world pipelines (`AtomManager`, `ParticleManager`,
`SubstanceManager`, `UniverseManager`, `StarManager`), so a planet's builder finds everything it names. `SpaceManager` is
created with them and fetches the clock, the worlds and the vehicles in `get()`.

## The owner's rules

- **One scale for everything.** The universe file's `scale` (0.052389, about 1 to 19.1) multiplies every real length:
  radii, orbits, ring and moon distances, the star. TerraArcana is Earth at that scale. Never scale one body alone.
- **TerraArcana's gravity is 1**; every other planet's `gravity_multiplier` is a share of it.
- **Everything is made of atoms, by one system.** `Atoms.arpg` (symbol, mass) is the base; `Particles.arpg` combines
  atoms into both the gases of the air and what solid things hold; `Substances.arpg` (a display name, a density in
  tonnes to a cubic metre, particles by share of weight) names the metals, minerals, woods, hides and foods. Every item,
  every breakable block and every content that hands out pieces says what it is `made_of`: substances by share of
  weight, adding up to 1. Nothing writes down a thing's atoms; they are worked out.
- **Air is made of particles, particles of atoms.** A gas also says how it scatters light. A planet lists each
  particle's share of its air and its surface pressure. Everything else about the air (molar mass, scale height,
  scattering, thickness of the sky, partial pressures at a height) is worked out from those by `PlanetAtmosphereStruct`,
  never written down.
- **Species say what they breathe, what poisons them and what they bear** (`EntityPipeline.md`); the planet never says
  who survives.
- **Stars are places** (Stars, below): seen from another star system they stand elsewhere, and the sky can be steered
  by from anywhere.
- **A universe carries its name and two seeds** (Seeds, below): one for its stars and its ground, one for the natures
  and doings of its people. The engine carries the seed of their bloodlines. One star and one universe ship; another
  universe is another file.
- **One calendar for the universe**, one clock to a save; a planet names only its seasons (`CalendarPipeline.md`).
- **A moon with a ground is a planet of its own** (Moons with a ground, below). A moon without one stays a light in its
  planet's sky.
- **A planet nobody visits costs its overview only** (a 1536 by 256 picture of its six faces). Its map is read when a
  player nears or enters it and let go after (`WorldPipeline.md`).

## Where everything lives

| Folder | Holds |
|---|---|
| `atommanager/`, `atom/` | The atom palette |
| `particlemanager/`, `particle/` | The particle palette, each summed from its atoms, with its formula |
| `substancemanager/`, `substance/` | The substance palette, each opened into its atoms as it loads. `SubstanceManager` is the one reader of `made_of` (`parseMakeup`) and the one that opens a makeup into atoms (`resolveAtoms`) or works out its density (`resolveDensity`) |
| `universemanager/`, `universe/` | `UniverseManager` (the universe the engine settings name: its name, scale, seeds, systems, planet names, which system a planet is in), `StarSystemStruct` (the star: luminosity and color from its radius and temperature, its place, and what it gives at a distance), `CometStruct` |
| `starmanager/`, `star/` | `StarManager` (the sky of stars as seen from a place, a few kept at once), `StarDealBranch` (deals them), `StarSkyStruct` (one kept sky and how far the eye may move in it), `StarGridStruct` (one of the picture's two grids) |
| `planet/` | What a planet's `WorldData` carries: `PlanetOrbitStruct`, `PlanetAtmosphereStruct`, `PlanetMoonStruct`, `PlanetRingStruct`, `MeteorShowerStruct` |
| `space/` | `SpaceBodyStruct` (a planet's or moon's place, equator and spin this frame, and the ellipse it keeps round its star or its planet's), `SpaceFrameStruct` (a place and a set of axes among the planets) |
| `spacemanager/` | `SpaceManager` (where everything stands, each grid's frame), `SpaceGroundBranch` (the square of ground painted under a ship near a planet), `SpaceBufferSystem` (the globe pictures and the `SpaceData` UBO) |
| `util/` | `MakeupUtility` (shares that add up to 1, and mixing them), `PlanetArpgUtility` (reads a planet's orbit, air, moons and rings), `PlanetUniformUtility` (packs them for shaders), `SpaceFrameUtility` (turns between frames) |

## Where a star system stands

- The system's own axes are fixed: the planets circle in its x and y plane, z is its north, the star is at the origin,
  lengths are metres at the universe's scale, in doubles. The stars and the comets are fixed to these axes, so the
  stars are the same from every planet of the system. Every system's axes point the same way.
- The bodies of **one star system** are kept at a time, the one the planet being played on is in.
- A **frame** is a place and a matrix whose columns are its own axes seen from the system. On the ground a grid's frame
  is the level ground under its camera; aboard a ship on a voyage it is the ship's.
- `SpaceManager.advance()` runs from `ClockManager.update()` once the clocks are read: planets first, then every
  voyaging ship is carried along with the planet nearest it (`VehicleManager.carryVoyages`), then every grid's frame.
  A ship moved on any other clock would jitter against its planet by a frame of orbit, kilometres at a time.
- Out in space `ClockInstance.enterSpace` takes the sun and the moons from the frame, so the sky, the light and the
  phases use the one path the ground uses.

## Stars

- **Dealt, never stored.** Space is laid out in cubes on `STAR_LEVELS` levels, each twice as wide as the one before with
  stars four times as bright, one star to a cube, its place, light and tone hashed from the universe's seed. A star is
  as bright as its light over the square of its distance, so the near ones slide on a flight between systems and the
  far, great ones hardly move. There is no edge to it.
- **The star systems of the universe are among them** at their own places, always among the brightest
  (`STAR_SYSTEM_LEAST_RANK`), so any of them can be found and flown to. The one flown in is the sun instead, and turns
  into a star between `STAR_SIGHT_FIRST_LIGHT_YEARS` and `STAR_SIGHT_LAST_LIGHT_YEARS` out, as its planets' points fade.
- **One picture a sky.** `StarDealBranch` writes the stars seen into a half-float texture: a cube of fine cells, one
  point of light to a cell, and below it a cube of coarse cells of the few brightest, drawn as pictures. A texel holds
  a star's place in its cell, its rank from faintest to brightest and its tone. A star near an edge is written to every
  cell it reaches, over the cube's seams too, so a shader reads one cell. `StarField.glsl` is the one reader, for the
  game's sky, the editor's globes and the star system view.
- **Dealt again only when the eye has moved** far enough to shift the nearest star by `STAR_DRIFT_ANGLE`: never on a
  planet or between planets, every frame in the middle of a crossing (about 2.5 ms each).
- **To add a star system** give the universe file another entry under `systems`: a `name`, a `place` in light-years at
  least `STAR_SYSTEM_LEAST_APART_LIGHT_YEARS` from any other, `radius`, `temperature` and at least one planet.

## Seeds

Three seeds, each for one thing, so any of them can be changed and the other two hold (owner's rule):

| Seed | Where it lives | Read through | Draws |
|---|---|---|---|
| World (810) | the universe file, `world_seed` | `WorldHandle.getSeed()`, `UniverseManager.getWorldSeed()` | the stars, and the ground, caves, rivers, trees, settlements and roads under the painted maps |
| Personality (25) | the universe file, `personality_seed` | `WorldHandle.getPersonalitySeed()` | natures, bonds, wants, levels, and everything people do and where they stay |
| Bloodlines (14) | the engine, `EntitySetting.NPC_BLOODLINE_SEED` | `WorldHandle.getBloodlineSeed()` | births, lifespans, marriages, children, heirs, gender, looks and names |

- **The same families in every universe.** A line of people belongs to its settlement's cell, the kind of household and
  its number among its like there (`IdentityUtility.fromGround`), never to the block its house stands on. Another world
  seed lays the settlement out anew and may give it more homes or fewer; the families both have are the same people. A
  place outside any settlement has only its own column to be known by.
- **How a planet's are made.** The world seed is mixed into the planet's own `seed`; the bloodline seed is mixed with
  the planet's name (`WorldBuilder`).
- **How these three were picked.** The world seed from 4,000 skies, for a pole star (the brightest class of star, half
  a degree from TerraArcana's north), then from the 26 best of those by the ground: how near a new character stands to a
  town and to a river. The bloodline seed from 43, for homes lived in, children, heirs and three generations under a
  roof. The personality seed from 27, for all 22 traits being met and none crowding out the rest.
- What a shop has out on a day is drawn from the shop alone, and no seed of the universe changes it.
- **Saves belong to one universe and its seeds.** `Saves/Universe.arpg` names them all, and a start that
  finds saves of others asks whether to delete them (`SavePipeline.md`, Stale saves).

## Moons with a ground

A planet's file lists its moons (`moons`: name, distance, radius, days, tilt), which alone makes them stand in its sky
and move the tides. To land on one, give it a planet file of its own:

- **The file** (`planets/Luna.arpg` is the example) says `"circles": "<Planet>"` in place of an `orbit`, carries the
  same name as the planet's entry for it, and is sized to that entry's radius (within
  `UniverseSetting.MOON_SIZE_TOLERANCE`, or it fails loudly). Where it stands comes from the entry, so its
  place is written once. The universe file lists it after the planet it circles.
- **It keeps one face to its planet.** It turns once in its month, so its day is that long: the clock reads midnight in
  the middle of the near side at new moon and noon at full. The near side is the globe's +Z, longitude 0, the middle of
  Map 1. A moon's year and seasons are its planet's place round the star.
- **Its own `moons` holds the planet as seen from it,** drawn as a globe with its map, lit by the same phases
  (`SpaceBodyStruct.getParent`), and its light falls on the moon's night, up to `MOON_INTENSITY_CEILING`
  (`LightingPipeline.md`).
- **Nothing else knows it is a moon:** its map, biomes, blocks, air (none), gravity, flight and landing go down the
  paths every planet uses.

## Flight between planets

There is no space mode and no loading. An airship or a spaceship with thrusters that bear its weight and
air for whoever steers it (`Vehicle.md`, 2a and 5a) flies up through the same sky it stood under:

1. **In the sky** it is an ordinary vehicle on an ordinary grid, its weight borne by its gas and thrusters.
2. **Past the ceiling** (`SpaceBodyStruct.getCeiling()`: six scale heights of the air, at least 3 km) its voyage begins.
   The ship stops moving on its grid and its `SpaceFrameStruct` moves among the planets instead. By then the ground has
   already given way to the planet's globe drawn by the sky (`SKY_SPACE_FADE_FIRST` to `SKY_SPACE_FADE_LAST` of the
   ceiling), so nothing is seen to change.
3. **On the voyage** its speed is its distance from the nearest planet or star over `FLIGHT_CLOSING_SECONDS`,
   so any crossing takes a minute or two and every arrival slows by itself.
4. **Nearing a planet** (`SPACE_MAP_NEAR_RADII`) that planet's map is read on the thread pipeline.
5. **Below its ceiling** `SpaceManager.resolveGroundPlace` finds the block under the ship, the ship and everyone aboard
   change world there, and the grid streams the new ground from far below as it does under any ship. A ship arriving
   before the map is read is held just under the ceiling.

`VehicleFlightBranch` owns all of it on the vehicle's side, `VoyageStruct` keeps a ship's place, and
`VehicleRiderSystem.crossTo` with `PlayerTravelBranch.crossTo` takes the riders. While the ground is out of sight
(`GridInstance.isGroundHidden`) it is not drawn and the grid lets its chunks go a few a frame (`ChunkQueueManager`), so
the change of planet itself has nothing left to clear. `PlayerTravelBranch.send` (the console's `travel` command)
crosses without a ship by the same steps.

**To another star** is the same flight, about two minutes for a few light-years. Halfway, where the other star becomes the
nearer, `SpaceManager.enterSystem` measures the ship from that star, keeps its planets in place of the old ones, and the
ship and everyone aboard change world to the first of its planets, far below and out of sight, once that planet's map is
read. A ship without the player aboard is not handed over.

## Drawing it

`sky/util/SkyPlanets.glsl` draws every planet from `SpaceData`, the farthest first: a point while it is under a pixel,
else a ball whose ground is read from its row of the globe picture, lit from the side the sun is on, with its air as a
rim and a halo. The planet the camera stands on is drawn the same way as the ground below fades
(`includes/SpaceFade.glsl`). `SkyRing.glsl` lays the rings of the ringed planet standing largest. Terrain, water and
clouds write `1 - resolveSpaceFade(distance)` as their alpha, so a new surface that lies on the ground must too.

## Constants

`UniverseSetting`, one label to a class in creation order, in the shader token list.

## Traps

- A makeup is a `ValueMapStruct`: IDs with their shares, never saved, since IDs change between runs.
- Substances share a particle where the chemistry is the same (ice, snow and water; ruby and sapphire; quartz and
  flint) and share a substance where the mineral is (amethyst, citrine and agate are quartz). A porous thing has its own
  substance for its lower density (pumice, snow).
- `SPACE_MAX_BODIES` planets and landable moons to a system and `PLANET_MAX_MOONS` moons to a planet are array sizes in
  UBOs.
- The star system view and the globes show the stars from the star system's own place, not the player's.
- A body is found by its `WorldHandle` (`getBody`), null for a planet of another system.
- Never keep a `SpaceBodyStruct`'s place across frames; keep the body and read it.
- Interlaced PNG maps are refused; save maps without interlacing.
- A planet with no `Overview.png` has no globe in the sky.
- The console's `noon` moves the clock only within the universe's day; on a moon move by days (`time day 14`) to change
  its light.

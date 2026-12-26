# Vehicles

How vehicles are made, stored, sailed, ridden and broken, and what is still open. The code guide is
`.claude/docs/VehiclePipeline.md`. Every number below is a tuning value in `EngineSetting`; none is hard-coded in logic.
`.claude/CLAUDE.md` still applies in full.

---

## 1. Principles

- **A ship is a vehicle.** Cars, ships, airships and spaceships are one kind of thing: one format, one folder, one
  loader, one runtime. What is fitted decides what a ship is and what it can do; nobody picks a kind (section 2a).
- **One or the other.** An airship is not a boat with a balloon on it: it has masts or an envelope, never both.
- **No vehicle is written by hand.** Every vehicle is drawn at the drafting table and compiled into parts. The editor
  draws the game's own vehicles; the player draws theirs in the game. There is no hand-authored part list format.
- **The editor and the game share one table.** The same session, edit, compile and menu code runs in the editor's
  Shipwright tab and at a drafting table in the world. Only where the file is written differs.
- **The table builds what the game sails.** A design compiles straight into the `VehicleDesignStruct` the vehicle
  pipeline assembles; nothing about a vehicle is worked out twice.
- **Controller first.** Every table action is reachable from bindings alone (section 4); the pointer is optional.

---

## 2. Storage

| Who draws it | Written to | Registered as |
|---|---|---|
| The editor | `assets/vehicles/<Name>.arpg`, through the Info Panel | `<Name>`, its path below `vehicles/` |
| The player | `Documents/My Games/AdventureRPG/Saves/Vehicles/<Name>.arpg` | `saved/<Name>` |

- The file is the `Vehicles` schema: `display_name`, `style` (the ship style it is dressed in, empty for as
  built), `sail_design` and `flag_design` (the design laid on its sails and its flag, a design's tile name, empty for
  plain cloth), `decks` (each `start`, `outline`, an optional `port_outline` written only where the sides differ,
  `waists`, `roofs`, `walls`, `half_walls`, `railings`, `lips`, `doors`, `windows`, `hatches`, `grates`, `glass_floors`,
  `gun_platforms`, `stairs`, `ladders`, `boarding_ladders`, `ramps`, the machines `inboard_motors`, `outboard_motors`,
  `fans`, `envelopes`, `thrusters`, `gravity_drives`, `life_supports`, `shields`, `landing_gear`, `navigation_tables`
  and `lasers`, `furniture`), `helm`, `console`, `capstan`, `masts` (each only its `x`; older files' `height`,
  `crows_nest` and `rigging` are ignored).
- `assets/vehicles/` is optional; the game boots with no vehicle of its own. A saved vehicle that cannot be read or
  built is logged and skipped; one in the assets stops the game.
- Saving a design registers it again at once, and the status line says the file it was written to. A save that
  cannot be made (no name, no helm or capstan, a problem in the design, the triangle limit) says why in a notice and
  leaves the ship on the sheet. Vehicles already afloat keep the type they were launched as (section 9).
- **Open** lists every ship kept where the table writes, to pick one. **New**, **Open** and closing the table (Close or
  Pause in the game, the tab's close button in the editor) go ahead at once over saved work; over unsaved work a
  dialog asks first: **Save** (and go on once saved), **Don't Save**, or **Cancel**. Closing the whole editor window
  does not ask yet.

---

## 2a. What is fitted decides what a ship is

Nobody picks a kind (owner's rule: the things put on a ship determine what it can and cannot do). `VehicleCategory` is
worked out from the parts (`ShipBlueprintStruct.getCategory`), never stored, and used for the hull's shape and for
grouping names in a list.

| Fitted | Turns out | Hull |
|---|---|---|
| Neither envelope nor thruster | Ship: the sea holds it up | Open decks, bulwarks, bowsprit, ballast |
| An envelope | Airship: gas holds it up, thrusters may help | Open decks and bulwarks, no ballast |
| Thrusters, with no mast, envelope or capstan | Spaceship: thrusters hold it up | Closed all round, glazed flush, lofted round |
| Thrusters beside a mast or a capstan | Ship that flies: masts, sails and open decks kept | Open decks and bulwarks, no ballast |

- **Masts or an envelope, one or the other**: the table refuses the second and says which to take down. Everything else
  fits every ship. A ramp alone asks for something that lifts, as it opens on the ground.
- **It flies when it can.** A ship with an envelope or thrusters that bear its own weight is laid out as a flying one.
  An open-decked ship too heavy for what lifts it is laid out as a boat and floats; a spaceship too heavy for its
  thrusters cannot be saved.
- **Ships saved before this** need nothing done to them: their parts say what they are. One holding both masts and an
  envelope keeps both.
- **Lofted hulls.** Between two decks of a spaceship, each drawn in one piece and no more than `SHIP_LOFT_MAX_OCTANTS`
  apart in length or breadth, the side follows a quarter of an ellipse from the lower outline to the upper, all the way
  round. Round decks therefore make a saucer, and a long hull rounds its nose and stern up into its roof. A wing or a
  fin, drawn far wider or shorter than the deck beside it, keeps straight sides. It is still built of half-block steps;
  the engine has no smooth-skinned hull.
- **Leaving the sky** is open to any ship that flies. It needs two things: thrusters that bear its
  whole weight (gas is no help where there is no air), and air for whoever steers it: a hull that is **closed**, or a
  **shield filled by life support**. So a wooden balloon ship with thrusters, a shield and life support reaches Mars
  with its deck open, and a shuttle does it with neither, because its cabin is shut.
- **Landing gear is never required.** Without it a ship sets down on its belly, and its ramp has no room to fall.
- **Ready made** (`assets/vehicles/`): `Starships/Saucer` (a round hull, four legs, a ramp to the surface, one laser),
  `Starships/Orbiter` (a winged shuttle whose hull is closed), `Airships/Aeronaut` (a balloon ship with
  brass thrusters, a shield and an open deck) and the owner's `Airships/AirshipBase` (gas and a fan; it cannot leave the
  sky).

---

## 3. Drawing a ship

The sheet is the plan of the deck picked, bow to the right, starboard down, in octants (half blocks), inked at
`SHIPWRIGHT_INK_SCALE` texels to the octant so everything set down is drawn as what it is: a staircase as treads
climbing darker, a ladder as rails and rungs, a hatch, grate or glass floor as a grating with its hinge drawn heavy, a
window as panes, a gun platform, a cannon in iron, every piece of furniture over its whole footprint with its front
edge marked in gold. The sea is never drawn on the sheet: a deck being drawn is inked as floor inside its planking,
like everything else. The **water gauge** in the sheet's aft margin shows where the water sits in the deck picked:
empty when the deck stands clear of the water, full when the whole deck lies under it, and filled as far up as the
waterline crosses it.

The catalogue has five tabs; each lists the options of several tools, and every tool works as described below.

| Tab | Options (by section) |
|---|---|
| Hull | Deck, Porch, Waist, Side waist, Roof, Side roof |
| Fittings | Walls: Full wall, Half wall, Railing, Lip · Doors & Windows: Door, Window · Floors: Hatch, Grate, Glass floor · Gunnery: Gun platform · Helm, Console & Capstan · Drives: Inboard motor, Outboard motor, Fan, Envelope, Thruster, Landing gear · Space & Flight: Life support, Shield generator, Gravity drive, Navigation table, Laser turret · Stairs, Ladders & Ramps: Staircase, Ladder, Boarding ladder, Ramp |
| Styles | As built, then every ship style kept (`assets/shipstyles/`) |
| Masts | Every mast stepped (none picked steps a new one) |
| Furniture | Every furnishing in the game, cannons included, by the folder it is kept in |

| Tool | Does |
|---|---|
| Deck | Draws the deck's outline out to the cursor, **mirrored** port and starboard; **Porch** draws it on the cursor's side alone |
| Waist | Cuts the deck's floor open, **mirrored**, railed round; through the bottom deck too; **Side waist** one side alone |
| Roof | Lays a low stepped shingle roof over open floor with no deck above, **mirrored**; **Side roof** one side alone |
| Walls | Paints walls on open floor, **not mirrored**; railings and lips also in place of the side or a bulwark |
| Openings | Door or window **on the wall it is cut through**; hatch, grate or glass floor in a floor; gun platform facing the side |
| Stairs & Ladders | Staircase climbing one deck the way it faces; ladder; boarding ladder over the side |
| Styles | Dresses the whole ship in the style picked, one change; never set down on the sheet |
| Masts | Steps a mast on the centre line; the rest is worked out |
| Furniture | Sets the helm, the console, the capstan, a drive or any furnishing in the game down |

**Working the table.** The catalogue under the sheet is one scrolling list of every option of the tab open, grouped
under section headings, each a tile pictured by its item's model, the helm and the capstan by the very fittings a ship
builds, and every option no item stands for by a little model built the way a ship builds it (a deck a square of
floor, a porch a strip reaching out to one side, the waist a railed hole, a roof over railed floor, each wall on a strip of floor, the lip a sill between posts of planking, a window, a
hatch, grate and glass floor, a gun platform facing its port, a staircase, the ladders and a mast with its yard and
sail; `ShipwrightPreviewBranch`), the one picked lit; a click or Previous / Next Option picks one,
and an option picked by the bindings is scrolled into view. A tab opened again takes up the option it last held. Under the cursor the thing in hand is drawn whole, as it
would be set down, red where it could not stand, and the line under the sheet says why. Draw sets it down. Draw over
anything already set down **picks it up** (the tool, option and facing that set it down go into the hand) so the
next draw moves it; Erase **takes away** whatever is under the cursor, found over its whole footprint. Whatever is
under the cursor is outlined and named, with what Draw and Erase will do to it. Deck, Waist, Roof (and their
one-side options), every wall and windows are painted: Draw and Erase paint and unpaint as the cursor is dragged, and
the waist, roofs, walls and windows are built
again at every octant the stroke changes, so the sheet shows them as they are painted and erased.

Rules the compile enforces (the change is refused with the reason shown when it breaks one):

- **Mirroring.** The outline, the waist and roofs are mirrored, or worked on one side alone with Porch, Side waist and
  Side roof; a deck drawn as a porch keeps a `port_outline` apart from its starboard `outline`, and the hull, its
  side and its shrouds follow each side's own outline. Walls, openings, stairs, ladders, masts' fittings and furniture
  stand only where they are set.
- **Doors and windows** are set on a wall, bulwark or the hull's side, found **across the side** from the octant
  pointed at (that octant, else the nearest outboard, else inboard, within `SHIP_OPENING_REACH`), so one set on a
  deck's rim finds a side that curves out or in over the deck. Each is cut as a **tunnel**: through the wall and, in a
  curved side, outboard through the open octants to the planking beyond, to one depth across the whole opening, and
  every open octant beside, over or under the tunnel at the hull is closed with the same wall, so an opening never
  leaves a gap. They turn themselves across the wall; Rotate flips the side. Taking a wall down takes its doors and
  windows with it. A window turns the wall into **panes** of glass, a thin sheet (`SHIP_PANE_SUB_VOXELS`) up the middle
  of each octant that reaches out to every wall, side and pane beside it, bending round corners as it goes, so a
  window at a corner meets the wall on both faces and leaves no stray block; windows are painted along a wall like
  walls.
- **Stairs** always climb exactly one deck (`SHIP_DECK_HEIGHT` octants), one octant per octant along their facing,
  two octants wide, set down whole: the foot must be floor, the run clear of the hull, bulwarks and anything built
  under the deck above, and the octant past the last tread the next deck's floor. The floor above is opened over the
  whole run **and two octants back past the foot**, so a climber's head clears the deck above from the first step.
- **Ladders** stand on 2×2 octants of open floor and climb to the floor right over them, cutting a hatchway there, or
  in the open up the face of the raised deck they face. Rails and a rung sheet; climbable.
- **The waist** is cut out of a deck's floor, mirrored, only where the floor is open with open room below. Every floor
  octant left beside it gets a rail `SHIP_WAIST_RAIL_HEIGHT` high, so a main deck cut through its middle is left as
  railed gangways either side looking down onto the deck below, which is open to the sky. Cut the decks below as well
  and the pit runs as many decks deep. A stair or ladder climbing out of it opens the rail where it lands; a hatch set
  on it closes as much of it as the largest lid covers. Erasing the waist takes up any grate or glass floor set there.
- **The bottom deck's waist** opens the hull to the sea below and is **glazed automatically**: every octant a stroke
  cuts (or uncovers) gets a glass floor over it. Take the glass floor away and that stretch is left open as a
  **diving bay** to drop through into the sea; the hull's buoyancy is unchanged (it is worked out layer by layer, so a
  hole in the bottom does not flood it).
- **Roofs** are laid over a deck's open floor where no deck stands above (`findRoofProblem`) and rest on it,
  taking down any bulwark, railing or lip in their octants; a wall stays and rises through. Each run of roofed octants
  touching along a side is one roof of shingles (`SHIP_TEXTURE_ROOF`) that slopes down on every side to a slab lying
  flush on the floor wherever it meets open air, and climbs evenly in steps to a half wall's top
  (`SHIP_ROOF_RIDGE_HEIGHT` octants over the floor) where it lies farthest in from open air, diagonals counting as
  one: along the side where it meets the deck it stands on, so a porch roof rises toward the deck and a half wall
  there, or along the middle of its longer way with open air all round. Each step is
  `SHIP_ROOF_THICKNESS_SUB_VOXELS` thick and reaches down to the steps beside it, so nothing shows under it. Drawing
  the deck above a porch and roofing it there covers the porch.
- **Walls, half walls, railings and lips are one tool under one rule** (`findWallProblem`). Any of them is painted on
  open floor anywhere, a diving bay's rim or any waist included, replacing the waist's rail or a bulwark standing there;
  every kind but a full wall can also be painted **in place of the ship's side** (the planking between a deck and the
  one above), which is then opened up to the deck above **right through**, however far the side flares out over those
  layers, so a lip there is a doorway in the side and a railing a porch or a stern gallery. Only a wall that opens the
  ship to the sea (any kind in the side, a railing or lip in place of a bulwark) must stand **above the waterline**; it
  lowers the sill to its deck. Full and half walls are planked like the hull. A full wall rises to the deck above under
  cover or `SHIP_DECKHOUSE_HEIGHT` in the open; a half wall `SHIP_HALF_WALL_HEIGHT`, a railing `SHIP_RAILING_HEIGHT`, a
  lip a sill `SHIP_LIP_SUB_VOXELS` high, stepped over. Painting one kind over another replaces it; erasing puts the
  side, rail or bulwark back. Every rail, the waist's included, is built as a post up the middle of each octant under a
  handrail that runs on to the rails beside it (`SHIP_RAILING_POST_SUB_VOXELS`, `SHIP_RAILING_CAP_SUB_VOXELS`,
  `SHIP_RAILING_CAP_WIDTH_SUB_VOXELS`).
- **Raised decks.** The side between two decks blends from one outline to the next, so a deck drawn a little wider
  flares the side and a little narrower draws it in; a deck drawn more than `SHIP_TUMBLEHOME_OCTANTS` inside the deck
  below instead **rises from it with straight sides**, leaving the lower deck's floor round it open (with its own
  bulwark at the outer edge), so a narrow deckhouse or walkway can be drawn on a deck and stairs set beside it on the
  open floor, climbing sideways onto it. Those straight sides are the ship's side under the wall rule, so the inner wall a
  porch or a narrower deck leaves standing on the deck below is taken out by painting a lip, railing or half wall in
  its place.
- **Grates** are an opening laid over a hole in a deck's floor (a waist, or any opening a stair or ladder leaves),
  covering the whole run of it up to `SHIP_GRATE_MAX_OCTANTS` with a fixed grate flush with the deck: thin slats
  (`SHIP_GRATE_SLAT_SUB_VOXELS`) with wide gaps (`SHIP_GRATE_GAP_SUB_VOXELS`), walked on, seen through, never opened.
  The waist rail along each side it covers is taken down so it is walked onto.
- **Glass floors** are laid the same way, the bottom deck's waist included: glass set a sub-voxel below an iron frame
  and a bar every `SHIP_GLASS_FLOOR_PANE_OCTANTS` octants either way.
- **Hatches** lie in a deck's floor over open room inside the hull below (never on the bottom deck, never over the
  outside where the side curves in under the floor; the waist and a stair's headroom keep the same rule). Set on a stair, ladder or waist
  opening, the lid closes the whole opening; anywhere else it cuts a 2×2 hole. Every lid is built as a hatch: a plank
  frame flush with the deck, slats set a sub-voxel down between it with gaps you can see through, two battens under
  them. It is **hinged along its longer side** (the facing picks which of the two) and swings up and over with
  Activate.
- **Boarding ladders** hang from the edge of an **open** deck (both octants the outermost of its floor, no deck
  over them) down the outside of the hull to the keel, rungs between two ropes, clear of the widest the side reaches
  below, with a step bridging the ladder's head to the deck. The bulwark is opened where it comes aboard. They face
  outboard by themselves and are climbed from the water or the deck like any ladder.
- **A raft** is a hull of the bottom deck alone: it carries no bulwark (the sea comes aboard over its edge) and every
  mast on it is a short pole (`SHIP_RAFT_MAST_HEIGHT`) carrying one small sail no wider than
  `SHIP_RAFT_SAIL_HALF_SPAN` either side.
- **Ladders let into the hull** are built on every ship, one either side, as near amidships as the side runs whole
  from above the bilge up to an open deck's edge, clear of every mast's channels: each octant of the outermost
  planking is opened for a recess `SHIP_HULL_LADDER_RECESS_SUB_VOXELS` deep and closed behind it by a backing, so the
  hull stays whole and watertight, two rungs cross each octant in the recess, and at the deck's edge the bulwark is
  opened and a post and grab rail stand to come aboard by. Nothing pokes out of the side, and whoever falls overboard
  can always climb back.
- **Gun platforms** (Fittings tab) are part of the ship: a low bed (`SHIP_GUN_PLATFORM_SUB_VOXELS`) over a cannon's
  footprint on open floor, facing the side. Each cuts a **port of its own** right through the planking before it,
  however far out the side flares (within `SHIP_OPENING_REACH`), its lid on the outer face, `SHIP_GUN_PORT_SILL` octants over the floor, the height of the barrel of a cannon standing on the bed,
  closed from outside by a framed lid, its board set in from the frame and battened inside, that swings out and up
  about its top edge with Activate. Every port is lined through its whole depth by a paper-thin sleeve
  (`SHIP_PORT_LINING_SUB_VOXELS`: sill, head and both cheeks, up to the closed lid), so the planking a curved side
  leaves at different depths round the port never shows a gap through to the deck. A platform facing a bulwark or nothing (one on an open deck) and two platforms
  whose ports would touch are refused. A port lowers the opening sill, so one under the waterline is a shape problem.
- **Cannons** (`ship/Cannon`) stand only on a gun platform: drawn over an empty platform the cannon is set down where
  the platform stands, facing its way, its barrel in the port. A cannon is cargo and can be taken away; the platform
  and its port stay. Files kept before gun platforms get one under every cannon when read.
- **Masts** are placed by hand; **everything else about them is worked out**. A mast is stepped on the lowest deck
  drawn under both its octants, so it never pokes through a deck drawn shorter than the rest. Every mast's head is
  measured from the lowest deck any mast rises from, as high as the hull's length (`SHIP_MAST_HEIGHT_SHARE`) and beam
  (`SHIP_MAST_BEAM_SHARE`) let it: the middle mast of the line is the tallest and each is shorter by up to
  `SHIP_MAST_END_TAPER` the farther along the line it stands, so a mast stepped through a raised deck is no taller for
  it. Its sails are every tier that fits under its head. A mast that carries the `SHIP_CROWS_NEST_TIERS` (course,
  topsail and topgallant) gets a **crow's nest over the topgallant**. Every mast is rigged so **every sail and the nest
  can be reached**: the shrouds climb from a **channel** (`SHIP_CHANNEL_REACH_SUB_VOXELS` out from the hull at the
  deck's edge) to the nest's rim, level with its floor, where its rail is left open, or to the mast's head where it has
  none, close in under the head and spreading toward the foot (`SHIP_SHROUD_CURVE`), and narrower at the head than
  the foot: without a nest it closes in to the mast's own width at the head, so no shroud sticks out past the mast;
  over a nest a **ladder runs up
  the after face of the mast** from the nest's floor to the head, past every upper yard. Every mast is stayed forward
  to the next mast's foot or the bowsprit, and every mast's head is stayed to the next mast's head (spring stays), so
  the rigging joins the whole line whatever heights the masts are worked out at. **A flag** flies aft from a staff over
  the tallest mast's head (`SHIP_FLAG_*`), cloth in the world. The **bowsprit is automatic** on every hull at least
  `SHIP_BOWSPRIT_MIN_HULL_LENGTH` long, sized to the hull.
- **Windows** under water are fine: glass keeps the sea out, so a window does not lower the opening sill. Every
  window in the side the waterline reaches is framed in iron as a **porthole** (a rim through the planking with its
  corners filled in) and the ship is floated again with the frames aboard.
- **Furniture** must stand on open floor. Every door and piece of furniture is cargo: a real item, taken up, set down
  and used like the same item in the world. Chests, barrels and cargo crates open (`ship/Chest`, `ship/Stores`).
- **Anchors are automatic**: one per `SHIP_ANCHOR_LENGTH_PER_ANCHOR` blocks of hull, up to `SHIP_MAX_ANCHORS`, bow
  pair first, then the quarters, hung at catheads outboard of the side. Their cables are simulated in the world
  (section 5), not built.
- **The helm or the console.** A ship is steered from one place: the wheel, or a powered **console** (a pedestal
  with a slanted desk, 1 × 2 octants on open floor). Setting one down while the other stands is refused. A ship
  carrying any machine must be steered from a console to be saved.
- **Drives** (Fittings tab, Drives section), each run from the console:
  - **Inboard motor**: an engine on the bottom deck's open floor (2 × 2) turning a screw under the stern, just
    aft of the rudder; up to `SHIP_MAX_SCREWS`, the second and third screws either side of the first.
  - **Outboard motor**: a small propeller hung over an open deck's outermost octant, facing outboard: its head
    on the deck, an arm out to a shaft hanging clear of the widest the side reaches below, down to the keel.
  - **Fan**: a great airscrew on a pylon (`SHIP_FAN_PYLON_OCTANTS` high) on 2 × 2 of open deck under the sky.
  - **Envelope** (one to a ship): set down as its mooring post on 2 × 2 of the top deck's open floor; the gas bag is
    built over everything aboard, the tallest mast included (`SHIP_ENVELOPE_CLEARANCE`), as long and broad as shares of
    the hull, a smooth ellipsoid of quads (`SHIP_ENVELOPE_RINGS` by `SHIP_ENVELOPE_SEGMENTS`) centred over its post, and
    tethered to the edge of the highest deck under it either side by at least two pairs of ropes (four points), more as
    it is longer. It is weighed by its skin alone. Never on a ship with masts.
  - **Thruster**: an engine on 2 × 2 of any deck's open floor, its duct run aft to a nozzle that flares out through the
    stern at that height. It pushes by the area of its mouth (`FLIGHT_NOZZLE_PRESSURE`) and turns that push whichever
    way the ship needs, up included. Two may not share a nozzle's place.
- **Space and flight machines** (Fittings tab, Space & Flight section), for any ship, one of each to a ship
  but for landing gear and lasers:
  - **Landing gear**: a leg folded into the bottom deck's open floor, let down by itself near the ground.
  - **Gravity drive**: everyone aboard weighs what they do at home wherever the ship goes. Without one they float.
  - **Life support**: fills the shield with air. It does nothing for a closed hull, which keeps its own.
  - **Shield generator**: a shield round the whole ship, unseen until something hits it, that holds the air in and takes
    blows before the hull does (section 5c).
  - **Navigation table**: a round table that throws the heavens above it in light (section 5b). Set it before the
    helm.
  - **Laser turret**: on open floor under the sky, fired from the console (section 5c).
- **Ramp** (Stairs, Ladders & Ramps section): a piece of the bottom deck's floor that swings down to the ground from the
  end it faces away from, and up again flush. It opens by hand with Activate, only on the ground, and only as far as
  there is room under the ship, so landing gear and a ramp belong together. Shut, it is part of the closed hull.
  Every screw, propeller and fan is a motor part whose blades spin while it runs.
- **Facings.** A placement's quarter turn is the way it faces on the sheet: a cannon facing starboard points its
  muzzle to starboard, and a door or window faces across the wall it is cut through.
- **Saving needs** a name, a buildable ship within the triangle limit, a **helm or a console** (a **console** when it
  carries machines) and, for a ship nothing lifts, a **capstan** (it weighs the anchors). Any ship with a capstan
  carries anchors. A spaceship must bear its own weight to be saved.
- **The test ship** is `assets/vehicles/Galleon.arpg`: a large Spanish galleon of seven decks (hold, orlop, lower gun
  deck, main deck, quarterdeck and forecastle, poop, poop royal), four masts, thirty guns each behind its own lidded
  port, the main deck's waist cut open over the lower gun deck, hatches, forty windows, a boarding ladder over either
  side of the main deck's gangways amidships, and a captain's loft of two floors (great cabin and bedchamber, a stair
  inside) with a railed stern gallery off it, drawn only with what the table offers and editable piece by piece at
  the table.

---

## 3a. Styles

A **ship style** (`assets/shipstyles/<Name>.arpg`, the `ShipStyles` schema) is the material every piece of a ship is
painted with, so a player's ship looks how they choose while staying deterministic. Its slots (`ShipStyleSlot`):
the hull in four bands from the keel up — `bottom` under the waterline, `band` along the waterline
(`band_height` octants high), `topsides` up to the main deck and `upperworks` above it — then `decks`, `walls`,
`rails`, `roofs`, `spars`, `sails` (the envelope too), `flag`, `rigging`, `glass` and `iron`. A slot left empty keeps
the material the ship is built with. The **main deck** is the deck under the lowest deck drawn in more than one piece
(a quarterdeck and a forecastle standing apart over the waist), else the highest deck the waist is cut through, else
the top deck. A ship is dressed as the last step of its compile, after it is floated, so a style never changes how
it floats; the hull's planking, bulwarks, ladder backings and channels are cut into a part per band, every port lid
takes the band its middle lies in. A ship naming a style no longer kept is built as built. A style that paints more
different materials than `SHIP_STYLE_MATERIAL_WARNING` is reported in the console when it loads or is saved, as every
material is another texture a ship keeps resident; painting more materials never adds a draw call.

Styles are made and edited in the editor's Style Builder (Assets, Vehicles: the slots as layers, a material dropped
from the Materials tab painting the slot picked, the whole entry in the Properties tab) or as any content in the
Hierarchy; saving one dresses the ship on an open drafting table in it at once. The game ships seventeen,
and every one fills every slot, so any ship at all can wear any of them, a galleon in white plastic or a saucer in oak:

| Look | Styles |
|---|---|
| Wood | Merchantman, Man of War, Corsair, Aeronaut (oak and brass), Tree House (bark and leaves), Ghost Ship (dark timber, pale blue glow) |
| Space | Starliner (white with black and carbon), Skyliner (aluminium, white and red), Moonliner (white, orange and black), Orbiter (white over black heat tiles), Moon Lander (gold foil), Night Raider (carbon with a glowing band), Starry Night |
| Playful | Toybox, Candy Cane, Dock Hand (yellow with hazard stripes), Royal Barge (marble, gold and crimson) |

The plastics, metals and carbon they use are smooth and seamless: no seams, rivets or grid that would show the metre they
repeat at. On a flying ship `bottom` is the belly, and a closed hull's outer skin takes `upperworks`.

## 3b. Designs

A **design** is a 128 × 128 picture a ship flies on its flag and sets on its sails, held to one fixed palette of 128
colours (`SHIP_DESIGN_PALETTE`: every step of a five-level RGB cube, 125 colours, and three greys between its own, as
the 216-colour web-safe set is a six-level cube). A design therefore travels as 128 × 128 palette indices. The game's
own are the `designs` texture pack (`assets/textures/designs/<Name>_A.png`, baked as every tile is, named
`designs/<Name>`): Chevron, Nordic Cross, Quartered, Saltire, Stripes and Sunburst. A player's are kept in their saves
as `Saves/Designs/<Name>.png`, named `saved/<Name>`, held to the palette and baked into `Saves/Designs/Baked/` when the
picture changed since its last bake, and read in as tiles at boot; nothing of a player's is written under `assets/`.

The Styles tab lists, after the styles, Plain cloth and then every design, each pictured on a square of cloth. Picking
one (a click or Q/F) takes it into the hand and asks **Sails**, **Flag** or **Cancel**; the answer lays it, as one
change, on every sail or on the flag over the tallest mast (Plain cloth takes a design off). The design is squashed
once across the whole cloth, its top at the sail's head or the top of the flag's pole, and filtered smooth; a ship
naming a design no longer kept flies plain cloth.

A player paints designs at a **painter's easel** (the `easel` furniture item, station `painter`), its menu built like
the drafting table's: the canvas on the table's paper, 128 × 128 texels with the brush's reach tinted about the
cursor; the tools Brush, Erase, Fill and Pick; the brush in use from the shared Brushes (Q/F or the arrows), sized by
Page Up/Down, the wheel or Size − and +; the 128 palette colours as swatches; the layers listed top first with New
Layer, Delete Layer, an eye each and the one painted lit; and Name, New, Save, Open..., Delete, Undo, Redo and Close.
Strokes never blend, so a soft brush dithers instead of mixing a colour the palette lacks. Saving writes the design
under its name and bakes it, and every ship flying it shows it at once; saving under a new name moves it (ships
naming the old name fly plain cloth); Delete removes it from the saves and leaves the picture on the easel. New, Open
and Close ask first over unsaved work, as the table does. Everything works from the bindings too: the movement keys
step the cursor, Jump paints with the tool and Sprint erases, Activate takes up the next tool.

The editor's **Designs** tab (Assets, Vehicles) is the very same easel painting the game's own designs: saving writes
the picture held to the palette as `textures/designs/<Name>_A.png`, bakes it into the baked textures at once (commit
both) and keeps its layers in the workspace's `Designs` folder; Open lists every design of the pack, one with no
layers kept opening from its picture as one layer; Delete removes its layers, picture and bake.

---

## 4. Table bindings

| Binding | Default | Does |
|---|---|---|
| Move | WASD | Moves the cursor an octant, repeating while held |
| Jump / Sprint | Space / Shift (left / right click) | Draws, sets down or picks up / erases or takes away |
| Activate | E | Next tab |
| Turn Left / Turn Right | , / . (`<` / `>`) | Turns what is set down next a quarter turn either way |
| Rotate Item | R | Turns what is set down next, as Turn Right |
| Previous / Next Option | Q / F | Steps through the tab open |
| Level Up / Down | Page Up / Page Down (and the wheel) | Steps the deck |
| Save, Undo, Redo | Ctrl+S, Ctrl+Z, Ctrl+Y | As everywhere |
| Pause | Escape | Leaves a table in the game (asking over unsaved work); answers any open dialog as Cancel |

All are rebindable on the Controls tab. The engine has no gamepad input yet; a controller is mapped onto these.

---

## 5. Sailing

- **Propulsion accumulates.** Every drive adds to one propulsion (`VehicleRigBranch.isPropelled`): sails set past
  `VEHICLE_PROPELLED_HOIST` (always manual: set and taken in at their yards), motors running, and an envelope holding
  gas. Each pushes as hard as it drives: sails by the wind across them, every motor along the length by the disc its
  blades sweep (`DEFAULT_VEHICLE_MOTOR_FORCE`) at the throttle, swung with the rudder so motors steer in the air as
  on the water. With the anchors up the vehicle moves by all of it together; a console steers a ship under sail alone.
- **The helm or console steers only when** someone stands at it (taken with Activate, lost on walking off or
  swimming), **every anchor is aboard** (no cable out), and the vehicle is **propelled**. Otherwise it does nothing.
- **Motors** start at full ahead when the helm or console is taken, and run only while a hand is at it with the
  anchors aboard: forward and back open and close the throttle (`VEHICLE_THROTTLE_RATE`, astern to
  `VEHICLE_MOTOR_ASTERN_SHARE`); their blades spin as fast as they run. Nobody at the helm, they stop.
- **Unmanned, the rudder swings free** with the sea running across the hull (`VEHICLE_FREE_RUDDER_GAIN`), so a ship
  with nobody at the helm drifts with the wind and the waves.
- **Anchors** are let go and weighed together at the capstan, which turns with the cable as it runs. Each anchor pays
  out on its own (`VEHICLE_ANCHOR_PAYOUT_RATE`), sinking until it bites the bottom or its cable runs out
  (`DEFAULT_VEHICLE_ANCHOR_REACH`, the deepest water it can hold in), then lets out a scope of the depth
  (`VEHICLE_ANCHOR_SCOPE`). One that holds pulls its hawse back by a damped spring whenever the hull drifts farther
  than its cable, and the anchors drag the hull's drift and swing by their share that holds; in deeper water an
  anchor only hangs. Weighing hauls each cable in (`VEHICLE_ANCHOR_HAUL_RATE`). Every cable is a Verlet rope of
  `VEHICLE_CABLE_POINTS` points from hawse to anchor, kept out of the ground, so it hangs, swings and lies on the
  bottom as a chain does. Every vehicle enters the world at anchor, each anchor already on the bottom where it can
  reach it.
- **Rudder** lift needs way on the hull: it only bites while water streams past it.


## 5a. Flying

The owner's rule: flight is how ships work, not a separate system, and nothing ever loads on a screen. The same inputs
sail, fly and voyage.

- **At the console.** Jump climbs and sprint sinks; forward and back open and close the throttle, which stays where it
  is left; the wheel turns the ship. Let go of climb and sink and it hangs where it is, level. Leaving the console stops
  it there. A lifted anchor frees it at once; the cable is hauled in as it goes.
- **What holds it up.** Lift is the gas in the envelope, thinning with the air, plus the thrusters. A ship lifts off
  only when the two together bear `FLIGHT_LEAST_LIFT` times its weight; otherwise the console says it is too heavy. A
  gas ship rises slowly and stops climbing where the air is too thin; thrusters climb faster the higher they are
  (`FLIGHT_LOW_CLIMB` to `FLIGHT_HIGH_CLIMB`).
- **Coming down is slow by itself.** Within `FLIGHT_APPROACH_REACH` of the ground the sink rate falls with the height
  left, so a ship held in a full dive still lands gently. The gear comes down at `VEHICLE_GEAR_LET_DOWN_HEIGHT` and
  the ship levels on it even on a slope. On the ground its engines rest and it costs nothing to stand there.
- **Out of the sky.** The sky darkens, the stars come out by day, and the ground becomes the planet's globe below. Past
  the top of the air the same deck is among the planets; every planet and ring is where it truly is. A ship that may not
  leave (section 2a) stops under the top of the air and says which of the two things it lacks.
- **Crossing.** The farther everything is, the faster the ship goes, so any crossing takes a minute or two at full
  throttle and slows by itself at the end. Far from everything jump and sprint raise and lower the bow; near a planet
  the deck levels over its ground again and they climb and sink. A ship cannot fly into a star.
- **To another star.** Point the bow at a star system's star, one of the bright ones, and open the throttle. The sun
  shrinks to a star behind, the near stars slide past, the far ones hold still to steer by, and the new star grows into
  a sun in about two minutes. One star system ships for now.
- **Coming down elsewhere.** Sink toward any planet. Its map is read on the way in, and the ship enters its sky over the
  very spot it was above, turned the way it was heading, everyone aboard with it.
- **Air aboard.** A closed hull is found by letting the air outside run in through every opening (section 8a). Inside
  it, or inside a filled shield, nobody feels the vacuum, the cold, the weather or another planet's air. In flight, a
  door that would let the air out will not open while the air outside cannot be breathed; once landed it does, and a
  closed ship without a shield then loses its air through an open ramp. The shield goes up as the ship leaves the ground
  and stays up after landing wherever whoever steers it could not breathe.
- **Weight aboard.** On the ground everyone weighs what that planet says; in flight a gravity drive gives them their
  weight at home, and without one they float among the planets.
- **Not kept yet.** Vehicles are not saved, so quitting aboard leaves the character over the planet the ship last left
  or entered.

## 5b. The navigation table

- **Two views in light over the table.** The **chart** is the whole star system laid flat, every planet on its path,
  every moon that can be landed on drawn clear of its planet, and the ship where it is, pointing the way it heads. The
  **compass** is the sky round the ship, everything in the very direction it lies from the bow. Distances are on a log scale, so near and far both show.
- **Look at a planet or moon over the table** and it is named, with how far it is, how much you would weigh there and whether
  its air can be breathed. Activate lays a course to it, or gives the course up. Activate on nothing turns from one view
  to the other.
- **It flies itself.** With a course laid, out of the sky and with nobody touching the controls, the ship climbs clear,
  goes round whatever is in the way, runs for the planet and stops over its sky. Any input takes the ship back at once.

## 5c. Lasers, shields and damage

- **Lasers** follow the eye of whoever holds the console, within what their mounts allow (`LASER_LEAST_PITCH` to
  `LASER_MOST_PITCH`), and all fire together with Attack, `LASER_RANGE` far, every `LASER_RELOAD_SECONDS`. A beam stops
  at the ground, a creature or another vehicle, and never digs.
- **The shield** is one ellipsoid fitted round the whole ship, legs, masts and envelope included, `SHIELD_MARGIN` clear of
  it. It cannot be seen. Whatever is shot or thrown at it from outside **explodes on it** where it strikes: fire and
  sparks, and a cold light that runs out over the shield from there and fades within `SHIELD_FLARE_SECONDS`. Shots from
  inside pass out, and people and ships pass through it. Once it is drained, blows reach the hull again.
- **A blow drains the shield first** (`SHIELD_STRENGTH`, filling again in `SHIELD_CHARGE_SECONDS`), then the hull. A
  hurt hull lifts and drives the weaker for it, down to `FLIGHT_DAMAGE_SHARE` lost, and mends over `SHIELD_MEND_SECONDS`
  while somebody is aboard. A vehicle is never destroyed by blows.
- Lasers reach only what shares the ship's sky: between planets there is nothing to hit yet, and nobody else flies one.

---

## 6. Storms and capsizing

- Sea state is weather turbulence; storms raise it to `OCEAN_TURBULENCE_MAX_STRENGTH`, the swell to
  `OCEAN_WAVE_SWELL_MAX_AMPLITUDE_BLOCKS` and the chop to `OCEAN_WAVE_CHOP_MAX_AMPLITUDE_BLOCKS`. The same values feed
  the GPU, so a wave drawn is the wave a hull meets. Calm seas are untouched by the storm caps.
- **Nothing holds a hull upright** but its own form. Every lump of dry hull is lifted by the sea it displaces against
  the live wave surface, sails push through their centre high above the hull, and ballast is laid at the table so a
  ship floats at its share of its sill.
- **Flooding:** a hull heeled past `VEHICLE_DOWNFLOOD_UPRIGHTNESS`, or with `VEHICLE_SWAMP_SHARE` of its deck edge
  under, takes water through every edge column under. Water aboard runs to the low side and heels it further, so a
  ship can and does capsize; one full of water sinks. It is pumped out only while upright and dry at the edge.
- The table's stability line says whether a design rights itself, how far, or capsizes as launched.

---

## 7. Riders

- A rider's feet are kept in the vehicle's model frame and carried rigidly with the deck after every vehicle step,
  so heave, roll and pitch move the rider exactly with the deck.
- Every move is swept through the vehicle's solid sub-voxels in its own frame, continuously, one axis at a time.
- **A deck that has moved up into an entity** (a non-rider, or between two moves) lifts it clear first, up to
  `VEHICLE_RIDER_UNSTICK_LIMIT`, when it then stands clear.
- **A rider washed off its feet** by a sea coming aboard stays aboard while it is over the vehicle's footprint; only
  swimming clear of the hull or leaving its reach puts it ashore.
- **Ladders and shrouds** are climbed along the vehicle's up axis; a climber within `VEHICLE_CLIMB_CREST_HEIGHT` of
  a ladder's top walks off it as it climbs.
- Falling through is still possible by design where the floor opens: an open hatch, an open stairwell, a capsized hull.

---

## 8. Geometry

- Hull, decks, walls, stairs and spars are octant boxes merged by the greedy mesher, as every sub-voxel mesh is.
- **Cloth.** Every sail and the flag are cloth in the world: a Verlet grid of `VEHICLE_CLOTH_COLUMNS` by
  `VEHICLE_CLOTH_ROWS` points stepped in the vehicle's frame, a sail's head held along its braced yard and its clews
  drawn toward their sheets so the wind fills a belly between them, its rows closed up toward the yard as it is taken
  in; the flag streams and flutters from its staff. The sail's drive is still worked out from the wind and the canvas
  set; the cloth is how it is seen. Cloth and anchor cables are written each frame into one rig mesh per vehicle drawn
  (one draw for all of them), from a pool the frame's vehicles share. The Ship Viewer shows sails and flag at rest.
- **Rope is never sub-voxels.** Stays, cables, shroud netting and ladder rungs are flat quads (`VehiclePartStruct`
  quads) drawn from both sides with their texture's cut-outs open: `Rope`, `Ratlines`, `Rungs`. They fill no
  sub-voxel; ladders and shrouds are climbable through climb zones built around each quad.
- **Glass** is a solid pane a sub-voxel thick textured `ShipGlass`. The vehicle shader keeps a texel's alpha share of
  its pixels through an ordered dither, so glass is see-through in the deferred pass. There is no blended
  transparency pass; true blended glass would need one.

## 8a. Air

- A vehicle type is cut once, as it is assembled, into cells half a metre across. A box spanning a cell in two
  directions walls it off; doors, hatches, lids and ramps are walls while shut, and so is solid cargo such as a cabin
  door. Air outside runs in from every side; what it cannot reach is sealed. It is worked out again only after something
  aboard opened, shut or moved.
- The table asks the same question of the drawing with everything shut and says whether the hull is closed. A closed
  hull's windows are glazed a whole octant thick for this; a boat's thin panes would leak at the corners.
- Rain and snow stay out of a cabin or a filled shield too: precipitation is drawn only from beyond it.

---

## 9. Open items

- **From the owner's ship list:** everything is built. In the editor's shared tabs the Shipwright shows its decks
  (Layers), the catalogue's options (Palette) and the vehicle entry (Properties); the Tools tab offers it nothing, as the
  table's tools are its catalogue's options and it has no brush. Crafting is a data framework only
  (`.claude/docs/Crafting.md`): how the owner wants crafting to play is not designed yet, so nothing beyond the recipe
  locks is built.
- **No sound** yet for motors, the envelope, thrusters, the shield or lasers.
- **Untested in play:** cloth sails and flag, anchor cables and holding, and boats' motors were built and compiled but
  not yet sailed; tune `VEHICLE_CLOTH_*`, `VEHICLE_ANCHOR_*` and `DEFAULT_VEHICLE_MOTOR_FORCE` from a test ship.
- **Hulls are at most 16 m wide**, the breadth of the drafting table's sheet.
- **Round hulls are stepped**, in half blocks. A smooth skin needs hull parts laid as quads, as envelopes are.
- **The camera behind the player passes through cabin walls**, as it does through any wall; first person is the way to
  see a cabin.
- **Live refit:** saving a design does not change vehicles of it already afloat; they keep the old type until
  launched again. Refitting them in place needs their cargo restowed.
- **A car** needs a kind of its own (`VehicleCategory`), with its compile step (chassis and wheels) and its support by
  the ground.
- **Naming:** the table and its classes are still called Shipwright; a generic name is the owner's call.
- **Untested in play:** the lid hinge directions of the new hatch and port lids, climbing boarding ladders from the
  water, ladder climbing, climbing onto a crow's nest and up the mast's ladder, the waist's rails, anchor placement, the unstick lift, washed riders, the free rudder gain and storm
  strength were built and compiled but not yet sailed. Tune them from a test ship. So were the post-and-rail railings,
  lips, glass floors, portholes, gun platforms with a cannon's barrel in its port, and dropping through a diving bay.
- **Untested in play:** the Style Builder, the Shipwright's rows in the shared tabs, the painter's easel and the
  editor's Designs tab (menu layout, painting, saving and baking a
  design while the game or the editor runs).
- **Designs at rest:** the Ship Viewer and the command console draw cloth from its resting part meshes, so they show
  sails and the flag plain; designs show on ships afloat.
- **The Ship Viewer** (editor) shows the ship on the Shipwright's table as it is drawn, built again whenever the sheet
  rests, with its furniture in place; a vehicle chosen in the hierarchy is shown instead until the table is saved
  from. Left drag orbits, right drag pans with the ship following the pointer, the wheel zooms. The axis gizmo turns
  with the view like a scene gizmo: an arm out to a cone for every axis, X (the length) red, Y (up) green, Z (across)
  blue and their opposites grey; clicking a cone looks back at the ship along that axis, centred, and its middle
  square centres the view. The toolbar's − and + step the cutaway down a deck at a time (every deck above the one
  shown is cut away) and back up to all decks.
- **Diving bay:** the sea surface is masked out of the whole hull, so the water does not show inside the bay, and
  nothing yet climbs back up into it from the sea; a ladder that hangs into a bay is still to come.
- **Furniture use:** cargo is taken up, set down, opened and acted on as in the world, but the engine has no sitting
  or sleeping yet, and a container's model must span one block, so beds, tables, desks, sideboards and bookshelves
  cannot hold anything.
- **Saves moved:** ships a player saved before to `Saves/Ships/` load only once moved to `Saves/Vehicles/`.
- **Q/F:** F is also the editor's Focus Selected binding.

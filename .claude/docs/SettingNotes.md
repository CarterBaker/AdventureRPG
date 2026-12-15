# Setting Notes

The explanations the group labels of `EngineSetting` once carried, kept here by the pipeline header they
now sit under. Each cleanup batch moves its pipeline's notes into that pipeline's code guide
(`.claude/docs/<Name>Pipeline.md`) and deletes them here; once every section is gone, this file is deleted.

---

## Geometry

- **Quad Records.** The packed per-quad records terrain and water draw from, pulled by their shaders from a buffer
  texture with no vertex attributes. Word 0 of every layout is the quad's position in sub-blocks from its draw's origin,
  so merging shifts a record with one add. A solid record carries the geometry meta word, the content its block holds
  above the meta's flags, the coverage word below the tile's ID (QUAD_RECORD_TILE_SHIFT up, so a tile ID fits in sixteen
  bits), then one stream of 24-bit words — four corner tints, four low and four high edge words — packed four words to
  three ints. A liquid record carries its face, extents, level and tidal flag in one word. Layouts must match
  includes/QuadRecord.glsl.
- **Rigged Mesh.** A face's UV flag in a mesh file: the lowest bit marks the UVs as its own, the four above it its
  pinned corners

## Animation

- **Rig Springs.** Chains of bones a rig simulates instead of keying, stepped in substeps no longer than the step, at
  most the step count per update and no more time than the delta allows, reset when a body travels farther than the
  reset distance in one update; a joint swings at most the angle whose cosine is given from the way the pose holds its
  bone; their stiffness, damping, gravity, drag and radius stay within these ranges, a chain naming no radius as thick
  as the default
- **Spring Wind.** The share of the wind's speed the air moving past a body carries into its springs' drag, and the
  gusts it swells and eases in on the wind's own clock (speed, swell, the share of the wind still blowing between
  gusts), as the hair shader's gusts do
- **Rig Blending.** Turns closer than the angle whose cosine is given are blended straight and normalised, where slerp
  would divide by almost nothing
- **Rig Colliders.** Spheres and capsules a rig's bones carry for its spring chains to rest against, at most the count
  given per rig, each a radius up to the maximum; a bone's segment is pushed out only where it meets a collider at least
  the share given of the way from its joint above, the rest of the push left to that joint
- **Rig Parts.** Names the editor keeps for its own layers
- **Face Animation.** A race's expressions are clips by name: the one named blink plays by itself, once at a
  pseudo-random moment in every interval of a length each character draws between the two given, its clip closing the
  lids fully at the phase given; any other fades in and out over the fade given, a looping clip playing on and any other
  held at its end; the salt seeds each character's blinks
- **Curves.** Keys closer together than this are one key, and a Bezier segment is solved for a moment in at most this
  many steps, to within this share of a second
- **Animation Fields.** The keys of a clip, its bone channels' curves, each axis's keys and their handles (a moment and
  a value from the key), and its morph curves

## Shader

- **Texture Compression.** BC7 mode 6 for colour and packed maps, BC5 for normal maps, as the GPU reads them
- **Texture Bake.** What the bake tool writes under bakedtextures/ from the sources under textures/, one definition per
  tile (its average, reveal, fallback and extra maps) and one file per tier it fills
- **Texture Streaming.** Fixed pools allocated once from the quality setting; slot N of a tier holds the same tile in
  every map's array, layer 0 of each array is the reserved sentinel, and the tile lookup texture maps a tile ID to its
  slots in two words: the base and middle tier slots, then the top tier slot, the extra layer and the fallback layer.
  Layouts must match includes/TileTextures.glsl.

## Render

- **Photo Filters.** Each file's array of filters, the plain one photo mode opens on, and the matrix a filter that names
  none lays: three rows of red, green, blue and offset, one per output channel
- **Placement Preview.** The frame drawn round the cell or octant a piece is laid in or a blow breaks, and the ghost of
  an item set down, glowing green where the game takes it, red where it refuses and black on what breaks; the frame's
  bars are sub-voxels thick and it stands a share of its size proud of the cell, never on a face's plane

## Image

- **Images And Brushes.** The layered images, their strokes, history and maps, and the brush tips, shared by the
  editor's painting tools and the game's design table

## Sound

- **Sound.** Every sound is decoded once into 16-bit samples at no more than the sample rate cap, a spatial one
  downmixed to mono so it can be placed, and played through a fixed pool of voices. A voice handle packs its pool slot
  in the low bits and the generation of that slot above them, so a handle kept after its voice ended or was taken never
  reaches the sound that took its slot.
- **Sound Defaults.** Every optional field of a sound's companion file
- **Sound Cues.** What the game plays for each kind of moment, and the defaults of every optional cue field
- **Sound Surfaces.** The cue folder a block or covering names, and the four cues every surface folder holds
- **Sound Cue Names.** The moments the shared world sounds, each a file under SOUND_CUE_PATH
- **Sound Moments.** How the shared world's movement, blows and ships set what they sound
- **Sound Decoding.** Where the backend writes a decoded file's format

## Music

- **Music Notes.** A pitch is a MIDI note number, 60 is middle C (C4), twelve steps to an octave; a velocity is how hard
  a note is played
- **Music Scales.** The steps above a key's root each scale holds
- **Music Note Sets.** The samples an instrument plays from, each region stretched no more than an octave from the pitch
  it was recorded at, its volume no louder than the sample as recorded; the defaults of every optional field
- **Music Instruments.** What plays notes, and the defaults of every optional field
- **Music Sampler.** The notes that sound at once, in a fixed array of slots; a note handle packs its slot in the low
  bits and the generation of that slot above them
- **Music Songs.** A tick is a 480th of a quarter-note beat, as MIDI counts time; a tempo is quarter-note beats a
  minute; a note is four packed ints, its start and length in ticks from its clip's start, its pitch and velocity
- **Music MIDI.** Standard MIDI Files read and written as songs, player songs read from MEDIA_USER_DIRECTORY
- **Music Playback.** The notes a song holds at once, let go when they end
- **Music Performance.** An entity playing the instrument it holds: thirteen keys from one C to the next, the velocity
  they start at and how far a step moves it, and how long the play clip stays after the last note

## Progression

- **Stats.** The stats the engine reads by name, and the defaults of every optional stat field
- **Levels & Experience.** An even-level kill is worth experience per level it was made at, a level takes one more such
  kill than the level before, and the window above a level widens with it
- **Attributes.** Every attribute starts here, creation gives a pool capped per attribute, and each level one more
- **Power.** The growth every level is worth, the widest level gap it is raised over, and how absolute values read
- **Proficiency.** The range and rates trades and skills default to, how learning slows and relearning speeds, and how
  neglect wears them down over game days
- **Skills.** The skill bare hands train, the share of fed trades a skill carries, and the practice each use gives
- **Conduct.** Morality and affinity ranges, how a kill weighs the victim's morality, how a wound sours regard, the
  deeds the engine performs by name, and the salts identities are hashed apart by
- **Gear Tiers.** Tiers multiply nothing until gear is forged, and luck tilts every draw toward the rarer ranks
- **Gear.** Condition from new to old, the share of its stats old gear keeps, how far each use wears it, and how rolled
  bonuses are drawn
- **Vitality.** Health is a share from none to full; a wound holds regeneration off and freshens bleeding, which fades
  with time and with health regained

## Dialogue

- **Dialogue.** How a talk is read, answered and worded: the affinity a being's regard is banded at and how far its
  morality and a sentence's tone must lean to count, how sure an intent must be before it is acted on, how deep phrases
  expand, how short a word may be and still be matched one letter off, how long a sentence may be and how many features
  it and a turn may raise, the names the engine reserves, the brackets and marks of a line, what a mood and a trait
  default to, how hard kind or harsh words land, how much a repeated wording is marked down, how many wordings a reply
  is tried in, the salts and tries a being's name and traits are drawn from its identity with and the chance a child
  keeps each trait of its parent's, the phrase whose lines are the names a being calls another by and the salt one is
  drawn with, and the tag of the words a name given in talk is taken from when it gives no name the dictionary keeps or
  does not know, once a word that only joins others (the tag of such words) has come before it
- **Quick Replies.** The lines a talk offers its speaker to say instead of typing: how many are offered at once and the
  longest one may run, what a line suited to the occasion and to the topic is worth beside its weight, how far the offer
  is shuffled from one turn to the next, the occasions a line may name besides the intents it follows, the prefix of the
  keys a player's own lines are given, and the salt and shift the shuffle is drawn with
- **Dialogue Models.** The three weight tables built at every boot from the content and the lessons: how many feature
  buckets each holds, how fast each learns and how sharply it chooses, how many times the examples are passed over and
  how many steps one new lesson is given at once, the bound no weight passes, the numbers features are hashed with and
  the salt of each kind of feature, and the numbers an exchange's rolls are drawn with

## Item

- **Painted Items.** The field naming the painted mesh an item is drawn with, the name its drawn copy goes by, the
  layout of that copy (position, normal, UV, tile) and its stride in floats, and each item material's twin that draws it
- **Worn Items.** The field listing the models an item is worn as, the gender a model fitted to every gender names and
  the gender it stands for, the material a model drawn with the body's names, and how much a model fitted to the
  wearer's own gender, and to the slot's own side, counts toward being the one worn

## Loot

- **Loot.** The defaults of every optional table field, the table nothing names, and the salts a draw's rolls, its
  guaranteed entries, an entry's count and a found container's contents are drawn with

## Crafting

- **Recipes.** The section a recipe is listed under when it names none
- **Requirements.** A requirement in words, shared by the character page, crafting tables and the drafting table
- **Discovery.** What a being finds is named as a path, so a requirement counts everything found under a name: a
  construct walked into, a layout and each of its constructs, or anything else the world records

## Physics

- **Ledges.** A grounded entity walked into a ledge no higher than the clamber height climbs it with its hands, and one
  in the air blocked by a ledge its arms reach above its head grabs the edge and pulls itself up; each moves along a
  path swept clear before it starts, rising over its rise span and stepping onto the ledge over its forward span, both
  shares of its duration, and plays the state's clip for exactly that long
- **Hazards.** A landing faster than a fall from the safe height hurts by the share of the way on to the lethal height
  its speed reached; a breath lasts so long under water or buried and returns once clear, and once spent every tick
  costs a share of health

## Vehicle

- **Vehicle Drive.** The throttle and blades of the motors, the envelope's gas and its drag through the air
- **Vehicle Anchors.** Cable paid out and hauled in, in blocks a second, each cable a Verlet rope of
  VEHICLE_CABLE_POINTS points, its taut pull per tonne of the hull's share, and the capstan's turn per block run
- **Vehicle Cloth.** Every sail and flag a Verlet grid of columns along its edge and rows away from it, and no design
  laid across it
- **Vehicle Form.** Surge drag runs from a fine wedge bow to a square one, half from how full the entrance is and half
  from how wide it opens
- **Vehicle Float.** How finely a draft or a heeled waterline is solved for, and the draft of a hull that sinks
- **Vehicle Spawn.** How far beyond its half-beam a vehicle launched beside an entity lies clear of it

## Shipwright

- **Ships.** Ship names, problems and the triangle limit
- **Ship Sheet.** Octants, the half-block partial blocks a ship is drawn in, every deck on one sheet
- **Ship Cells.** Deck, length, breadth and quarter turn packed into one int
- **Ship Hull.** Octants unless named sub-voxels
- **Ship Float.** Ballast is laid until a ship sinks to its share of its sill, no deeper than its share of its beam;
  densities in tonnes per block
- **Ship Limits.** What a hull must be at its waterline to sail, lengths in blocks
- **Ship Rig.** Octants unless named sub-voxels
- **Ship Fittings.** Sub-voxels unless named octants
- **Ship Drives.** Sub-voxels unless named octants: the console's pedestal, the motors' blades, the fan's pylon, the
  envelope's size as shares of the hull, its clearance over the highest thing aboard and its tethers
- **Ship Styles.** The material slots a style paints, the band along the waterline in octants, the part name suffix of
  every hull band by ShipStyleSlot, and how many materials a style may paint before it is reported
- **Ship Designs.** The pictures a ship flies on its flag and sets on its sails: their size in texels, the blueprint key
  each is kept under, the texture pack the game's own are baked in, the pack a player's are named in, the folders under
  the saves a player's are kept and baked in, the alias a design's picture is named with in its pack, and the fixed
  palette every design is held to: 128 colours packed as RGB, every step of a five-level cube, then three greys between
  its own
- **Ship Design Easel.** The brush's sizes in texels and its strength, the swatches to a row, the layers listed, and how
  long a held movement binding waits to step the cursor again
- **Ship Design Easel Menus.** Entry points in the order each menu lists them
- **Ship Flag.** Sub-voxels unless named octants: the staff over the tallest mast's head and the flag flying aft
- **Ship Textures.** Every material a ship is built of, with what a block of it weighs in tonnes as it is built into an
  octant: planking, spars and rope far thinner than the octant they fill
- **Shipwright.** The drafting table the editor and the game share; its furniture is every furnishing in the game
- **Shipwright Unlocks.** The names recipes unlock the table's options by: shipwright/<tool>/<option>
- **Shipwright Options.** A sided tool's two options: mirrored either side of the centre line, or one side alone
- **Shipwright Items.** The furniture tool's list: the helm, the capstan, the console, the four drives (ShipDrive), then
  every furnishing table
- **Shipwright Catalogue.** The options of the tab open as tiles in rows under section headings, each picture drawn this
  much larger than an inventory slot draws it, the fittings pictured from a corner this far out in sub-voxels, every
  option no item stands for built in a little model this many octants across and a mast this many high
- **Shipwright Cursor.** Seconds a held movement binding waits before it repeats, then between steps
- **Shipwright Draft.** Texture sizes in texels, the sheet's ink in texels a side per octant, the views at their finest
  in sub-voxels per texel, the water gauge in octants of the sheet's aft margin
- **Shipwright Ink.** RGBA, drawn over the sheet's paper
- **Shipwright Views.** RGBA, every material a ship is built of drawn in its own colour, as SHIP_MATERIAL_TEXTURES
- **Shipwright Tabs.** The catalogue's four tabs and the sections their options are listed under
- **Shipwright Problems.** What keeps a ship from being built
- **Shipwright Refusals.** Why a change, a save or a launch was not made
- **Drafting.** The core every drafting table shares
- **Shipwright Screen.** Drawn between the vitality overlay and the menus, the views on cards inside a margin
- **Shipwright Menus.** Entry points in the order each menu lists them

## Entity

- **Character Preview.** Zoom: while a slider is worked the preview closes in on the bones it moves, framing them with
  this margin and never tighter than the smallest radius; turning the view eases it back out to the whole body, and once
  the turn has stopped for the release time it eases back in and turns back to where it stood
- **Bone Sliders.** How far either way a new bone channel slider slides: blocks moved, degrees turned, share sized
- **Bone Sliders.** A sided bone's suffixes, and what joins a bone slider's bone and channel in its name
- **Bone Controls.** The most keys one drive's curve may hold
- **Bone Control Curves.** The most points one holds (both ends and every key) and the scratch it is worked in
- **Appearance.** Detail defaults in SkinnedDetail order (iris size, pupil size, hair shine, lips, blush, freckles,
  liner, blemishes, brows, nipples, then the chest, stomach, pubic, underarm, arm and leg hair), and the range a shape
  slider takes when its template leaves it out
- **Appearance Features.** The name a look gives a slot to wear nothing there, so a gender can go bald under a race that
  gives hair
- **Appearance Creator.** The blocks of a race's "player" flags, the section a layout gains for each kind of option it
  leaves out while the player is offered it, and the layout a race without "creator" is shown in
- **Appearance Bones.** The least a face slider's scale may leave a bone at, so a bone never turns inside out
- **Residents.** How far an NPC wanders from its spot and how near counts as arrived, how long it walks before giving
  up, how far off it is drawn, how what it drops is thrown clear of it, the profession it holds unless it names one, the
  salts its level, gender, gear, loot and bonds are drawn from its identity with, how many traits it draws, how far
  apart its home may be from another's and the chance the two are bound unless it says, and how far off it overhears
  what is said and how much of it moves it
- **Resident Sight.** How far out NPCs are drawn, square about a player (one chunk past the drawn radius, so a being at
  its corner still counts), how far off where a player looks a being still shows (the cosine of the angle), the height
  of a being's eye over a spot it would stand at, how far up or down a point a being is stood at its ground is looked
  for, and how far a being no player sees may stray from where its formula has it before it is stood there
- **Resident Speech.** How many lines may hang over residents' heads at once and how long each hangs; how often a
  resident looks for a player to greet, how near one must be, the chance it greets on a look and how long before it
  greets again, and how soon a struck resident cries out again; how many chats run at once, the chance a resident opens
  one in a window of game time before its nature scales it, how near they must stand, how long apart their lines fall
  and how many a chat runs to, and the chance a speaker notices a player listening in on each line
- **Resident Repair.** How often a calm resident of a village looks for damage to its buildings, how far from home it
  looks, how near it stands to mend a cell, how long the mending takes and how long the walk there may last
- **Resident Minds.** What an NPC's temper defaults to, how often and how far it looks about and how long a blow
  provokes it, how near a defender must stand to take a side and how far that sours it, how long a way home may take,
  and how it fights: where it aims, the shares of its reach it closes, strikes and backs off within, when it runs, how
  it circles, how far a foe's blow is feared, how long its guard lingers, how much sooner its own blow must land to be
  traded, when it feints, how long it pauses between attacks, how many it chains, and how it runs
- **Resident Lives.** How long a being of a race lives, how far one life strays either way and the age it comes of age
  at, unless its race says; the chance a spot passes to its last holder's child rather than to a newcomer, the years
  past coming of age a newcomer standing in for a fallen holder arrives within, the fewest years a life is left to run
  once it takes a spot or a home, the most stand-ins one tenure of a spot is traced through, the share of a parent's
  shape and the chance of each of its colors a child takes after, how often residents are looked over for having
  outlived their years, how near a player stands that may turn to a being any moment, so it neither comes, goes nor is
  stood anew in their reach whichever way they look, the salts a life is drawn from its identity with, the salt and
  share a child's color is taken from one parent or the other by, how tall a newborn stands of a grown being unless its
  race says, a race naming no age shape, and the salts a being's size and build are drawn with
- **Tenures.** Every line of holders a spot or a home has is cut into tenures, one keeper to each, so who holds it on
  any day is a few draws whatever the day: how many years past its race's coming of age a tenure lasts, the share of a
  tenure its start strays later by, how many years past coming of age a keeper takes its tenure within, how many tenures
  a family's looks and nature are passed down through before a line draws them afresh, the most tenures kept worked out
  at once, and the salts a line's tenures are laid with
- **Households.** How many live in one home at most, the places of the keeper, its mate and its first child in a tenure,
  the chance a keeper takes a mate, how far apart in age the two may be and how long after both come of age and the
  keeper takes the home they join, the weight of each count of children a couple has (none first), how long after the
  union the first child comes, the years between children, how long past coming of age a parent may still bear and a
  child stays home, the chance a home passes to the keeping couple's child born in time to take it, the names of the
  bonds a family makes, the salt a member's floor cell is drawn with and the salts a household is drawn from its
  identities with
- **Places Backstories And Stays.** How far from a place the homes, inns and commons stand that its people come from
  and go to, the chance a home no heir takes stands empty that tenure, how many homes are tried for the one a newcomer
  or a mate was born in, the most a commons gathers and how far about it they spread, how many years one stay of a being
  that left home lasts and the share it strays later by, how many places are tried for one stay, and the salts each is
  drawn with
- **Roaming.** Those whose lives keep them to no place: a living that names no roam, its defaults, how many found at a
  place a list first holds, how many streams each roaming living is spread in, how many years a stream's drift takes to
  turn full circle, how many years one being holds a point of a roaming living's spread before another takes it, how
  steep the sway may lean (blocks across per block along) and how much faster and lighter its second wave is, the share
  of a walker's pace the fastest roamer may move at, how near a player a roamer's way must come for it to come into the
  world and how far from every player it leaves, how far ahead along its way it walks toward, how far its way must move
  before it turns toward it again, and the salts its spread, phases, drift, age and hardiness are drawn with
- **Days.** The clip an activity names for none, the NPC naming no schedule, how many hours of a schedule's block keep
  one activity, how far apart and for how long a being keeps to a point it wanders to, how near a spot it must stand to
  keep its activity there and how much further it may be nudged before it walks back, how often residents look to open a
  chat and greet, how much likelier a being that thinks the world of a player greets it, and the salts each is drawn
  with
- **Possessions.** How many members one serves, the chance a household gets one, the eldest it serves and how high a
  being rests on it (its top) when a possession names none, the household roles it serves then, the tag an activity asks
  for when it asks for none, the share a worn thing's years stray either way, the most times one unit is got in a home's
  walk, how many floor cells are tried for one, how far past a thing's own reach a being stands to use it and how far
  off its resting place it may stand before it is set there again, and the salts each is drawn with
- **Pathfinding.** How many searches a frame may run, how many nodes one may open and hold and how far it may reach, how
  many waypoints and obstacle layers are kept, how far a body climbs and drops between columns, how feet and height are
  read into layers, what each step costs and how hard the search leans to its goal, how near the goal counts as reached
  and how far it may drift before a search again, how searches are paced and a stuck walker found, and when a walker
  counts a waypoint reached or jumps for it

## World

- **Globe.** A globe world's image holds its six cube faces side by side in the standard cube map order, each as tall as
  the image, and its cube rotation turns the block grid's cube inside the globe, in degrees about X, Y and Z. Its
  canonical coordinates lay face after face along x a stride of face spans apart, with a margin of spans before and
  after each face, so a place measured past a face's edge still names that face
- **World Map.** The shared day and night and weather overlays any view can show, and how far a world image edit reaches
  past the pixels it changed, through the biome field's blend and warp
- **World.** Live edits restream what they reach of every loaded grid once edits have been quiet this long, and an
  edited world pixel reaches terrain this far past itself, through the biome field and the constructs it places
- **Liquid Flow.** The way a column's water runs, one code per block column: still, one of a ring of directions (east
  first, turning toward south), or churning where water pours onto it from beside; an upright face water pours out
  through, over open air or down onto the same liquid standing lower, falls
- **Liquid Falls.** Water pouring over open air: an upright face carries how far above its top edge its fall's lip
  stands and a churning top face the drop poured onto it, both held to the most the record's fall bits hold; the foot of
  a fall is kept per subchunk as one packed word: the cell it churns, the pool face's extents along x and z less one,
  the drop and the side it pours from
- **Coverage.** A covering's ID and level packed into one short per cell, the same with the face it shows on packed into
  one exact float per vertex, and the table the surface shader reads every covering's tiles from
- **Coverage Reveal.** How a covering's tile shows over a face, which the surface shader draws in full within the detail
  radius and the texture builder bakes for every tile so distant faces and maps approximate it: a texel shows once its
  growth is reached and its alpha clears the cutoff, and takes the biome's tint as far as its chroma stays below the
  band. Shares travel one byte per level, four levels to an int.
- **Coverage Growth.** How often coverage ticks, how many cells of a covered subchunk each tick draws, how far up or
  down a covering spreads, and the salts its rolls are drawn with
- **Covering Defaults.** Every optional field of a covering file
- **Biome Coverings.** The tint a biome lends the coverings that grow in it, and the optional coverings it lays
- **Biome Habitability.** How readily beings who roam the world are found on a biome that names none, and on an ocean
  that names none
- **Terrain Elevation.** A world's height layer, a grey image beside its world image with one level per world pixel,
  neutral leaving the biomes as they are. Raising pulls land toward the height limit and the sea floor toward the
  surface, lowering pulls land toward the shore and the sea floor toward the bottom of the world, each by its share of
  the way there, and elevation fades in across the shore so the coastlines, islands and lakes the biome map draws keep
  their shape
- **Caves.** Long tunnels, deep caverns and thin passages, measured in blocks from the nearest wall
- **Cave Lakes.** Still water standing in basin chambers at their own level, at any height
- **Cave Regions.** Which cave biome lines each stretch of the underground
- **Speleothems.** Small stalactites and stalagmites cut from sub-blocks, giant ones built of blocks
- **Biome Trees.** How a biome spreads each kind of tree it links
- **Rivers.** A world drains over a grid of map cells, each shedding its biome's runoff down the lowest way to the sea;
  a cell whose gathered flow passes the threshold carries a river to the cell it drains into, traced over the real
  ground between their jittered hearts, wound across flat land and cut into the land by its biome. No river above ground
  runs below the highest tide, so where one meets the sea it pours over its lip whenever the tide falls, and a reach a
  biome sends underground runs as a cave river beneath the land
- **Construct Drawing.** A construct drawn at a land drafting table, in octants: each storey's height, how high its half
  walls, railings, doorways and windows reach above its floor, how a cell is packed (across, along, then a byte of its
  own: a stair's turn or a cell's wear), how steep a roof may be, and how wear crumbles a storey, the floor least and
  the top most; a turn steps east, south, west then north
- **Construct Draft.** The structure drafting table: its sheet of octant cells, the border always kept clear around what
  is drawn, its zoom, the options it steps through and the materials and slots a new drawing starts with, by
  ConstructDrawingRole
- **Construct Draft Sheet.** RGBA colors of the sheet, the storey drawn's layers by ConstructDraftLayer
- **Construct Site.** The builder's bench: a square of blocks about the player surveyed into a map at a texel a block,
  the most the ground under a construct's corners and anchor may climb where its rules set no limit, the tint every
  anchor takes by whether the construct chosen fits there and every block a structure the player placed stands on, the
  resource folder a kept structure registers under, the unlock a construct is built by, how far past a placed
  construct's reach the world is streamed again, in world image pixels, and the blocks a storey of a drawn structure
  rises
- **Structure Bench.** The screen of the builder's bench: its menu, the entries it holds (the map, the list of
  structures offered, the labels), the template a structure's row is made from, and the words it shows; its paper,
  cursor and colours are the ship table's
- **Structure Table.** The screen of the structure drafting table: its menus, the entries they hold (the sheet, its
  labels, then a button for each tool the table offers in ConstructDraftTool order, an authoring tool's in the menu the
  editor's table alone opens), the template a kept structure's row is made from, and the words it shows; its paper,
  cursor and colours are the ship table's
- **Construct Content.** The space a layer row leaves untouched, a footprint column with no solid block, and the salts a
  placed construct's furnishing and spawn rolls are drawn with
- **Construct Tags.** The tag a road construct carries for each kind of road a layout lays, and the salt the road an
  architecture's settlements lay for a kind is drawn with
- **Architecture Slots.** A slot is named as its group and its place ("siding/wall"); a furniture slot is a furnishing
  table, its group the table's folder
- **Roads.** Centrelines a few blocks a point, bent by a few seeded harmonics, and the defaults of every optional road
  field
- **Layouts.** How lots keep apart from one another and from roads, the ground they stand on, and walls' battlements
- **Dungeons.** The share of a piece's further exits a dungeon follows unless its layout names one, and how many pieces
  it draws for an open exit before it gives up on it
- **Settlements.** One settlement cell per this many blocks each way, each holding at most one settlement a margin
  inside it, and how a settlement's ring, streets, lanes, wall, lots and trails are drawn
- **Settlement Links.** The roads joining neighbouring settlements east and south, the side trails off them, and how far
  one may stray from the straight run between its ends
- **World Placements.** A hand placement's numbered layout, 0 growing the one its settlement cell would, and the anchor
  height of a construct standing on the ground of its column rather than at a block of its own
- **Menu Cameras.** How far above the ground of its column a camera placement may look out from and the one turn its yaw
  is held to; the view the main menu takes above the column its player stands on in a world without one
- **Tree Parts.** The four parts every tree species is drawn with, and the texture corner each carries
- **Tree Mesh.** How a wood vertex packs its face and edge kinds, the slots a wood and a leaf vertex leave empty, the
  last of which a macro tile's tree model fills with the chunk of the tile its tree roots in, and how many upright leaf
  cards a cluster turns about its centre beside its level one
- **Tree Defaults.** Every optional field of a tree species file
- **Tree Growth.** How a species grows its skeleton, every share of its height or length
- **Tree Raster.** A node's radius in sub-voxels, and the salts of a leaf cluster's keep and accent rolls
- **Tree Placement.** The salts every placement roll is drawn with, the spacing biomes are looked for at around a chunk,
  and the ground cache's bound and markers
- **Tree Clearance.** The room a wild tree keeps around its root: a share of its typical crown, never less than its
  trunk and a margin
- **Tree Geometry.** The blocks of wood laid around a chunk so its borders mesh as if nothing ended there, and where a
  root's centre lies across its block
- **Tree Lifetime.** How long a tree nothing has touched keeps its grown shape before letting it go
- **Tree Detail.** How often every tree is judged against the LOD ladder besides whenever a grid moves, and the chunks
  past the tree detail distance a tree drawn in full keeps its detail for
- **Tree Fade.** How long a chunk's or mega's old trees take to fall away under its new ones, the steps of the dither
  pattern they fall through (TreeFade.glsl draws sixteen), the fade age that marks none under way, the uniform each
  standing tree material takes its fade through, the fade that shows a tree whole, and the uniform marking a macro
  tile's tree models as the far side of the grid's hand-over band
- **Tree LOD.** The ladder every tree is drawn by, whatever chunk, mega or macro tile draws it, judged from its own
  distance to the grid: level 0 grown in full within the tree detail distance, then each coarser level from the distance
  it starts at, its crown merged on a lattice of cells across and tiers up, never smaller than a block, each merged
  cluster pulled in to a share of its bounds and its cell laid out as below. A limb thinner than its level's girth (the
  level's distance times the girth a block of distance hides, never under the least girth) is left out only when every
  cluster it carries lies within half a cell of where it sets out, so a cluster never floats from the wood drawn. How
  near a segment must set out to the last one's end to carry its trunk on, how far a trunk box runs before its top
  strays past a share of its foot's radius or thins below a share of its girth, the steps a limb is boxed in, and the
  blocks past a level's start a tree keeps its level for. From the shared level on a tree stands at the one last stage,
  its species' impostor (Tree Impostor, below), drawn as such while nothing has altered it and its species has one
  baked; the shared level equal to the level count never reaches it. A tree with no LOD yet is judged without holding to
  any
- **Tree Impostor.** Each species' shared tree, grown from its LOD seed at full age, baked by the editor into a
  hemi-octahedral atlas of frames across and down, each seen from its own direction over the upper hemisphere, every
  frame square in texels and every map a BC7 chain from the atlas down to one texel, in its own directory beside the
  baked textures with the bake's version in its source checksum: albedo with the coverage the cutout keeps above a
  share, and the object-space normal with the occlusion. In the world every tree from the shared level on is one
  instance of its species' camera-facing quad, laid in per-species buffers rebuilt only when the trees they hold change,
  at most once a check; the instance carries its root chunk (as raw bits), its place in it, the height its framing
  sphere's centre stands at, that sphere's radius, its turn and its species' layer, then when its fade starts on the
  shaders' clock and which way it runs. A tree's turn is rolled from its seed; a tree reaching its impostor rises in
  over the fade, one leaving it keeps it for a hold while the mesh taking its place lands and falls away over the hold's
  last fade, and one arriving there stands whole from long before; the instances are laid again no more often than an
  interval
- **Tree Impostor.** A tree's trunk and the few lumps its crown is judged as without growing it, what macro terrain
  shapes its stand-ins from
- **Tree Stand-In.** The trees macro terrain draws one by one in flat colors on every tile sampled at least as finely as
  its coarsest tier, coarser tiles laying the canopy instead: the resolution each tier starts at, the sides its shapes
  turn with, the levels and reaches of a cone's, diamond's and dome's rings as shares of a lump's half-height and radius
  with the tip above and the foot below, how far up its crown a spire is widest, a trunk's reach from its box's
  half-width and its taper, and the salt every shape's turn is rolled with
- **Tree Canopy.** The jagged blanket distant macro terrain lays over its woods
- **Tree Fall.** How a felled piece comes down, rests and breaks into its drops
- **Tree Chop.** A level stroke's wedge, in sub-voxels, and the share of a cross-section that must stand for the wood to
  hold
- **Storms And Mending.** What the weather does to settlements' buildings and how a settlement mends them and what
  players broke: the site no lot weathers at, how many days, least and most, a block a player broke stands before its
  settlement mends it, no settlement, how far past a settlement's edge its quarry and wood lot stand and how far about a
  column they are sought, how wide a quarry pit is, how many blocks of wood a tree gives and how much ground each
  clears, how many days, least and most, a block a gust broke stands down before its settlement mends it, the chance a
  gusting hour strikes a block open to the sky, how far about a player lots are looked over each hour for blocks broken
  or mended, and the salts each is drawn with
- **World Items.** What the world's saves keep of the items players changed: how many days, least and most, an item set
  down in play lies in a settlement and in the wild before someone takes it, the salt that day is drawn with, and the
  keys a record is written under
- **Away Life.** What a player who stays away makes of the time where it last stood: the entry a world takes when it
  names none and the name a biome gives for none, how far from where it stood and how far apart a stage's construct is
  sought, how near it keeps to claimed ground, how far the climb under it may run, how far a later stage stands from the
  first and how far from the first the player may wander before a new life begins there, the fewest days away anything
  is made of, how near a home of the player's own it must have stood to live there instead, the fewest days away it sets
  its things down after when an away life names none, and the salts the draws of a stay are taken with

## Content

- **Contents.** The ore, rock or root a whole block holds and how much of it, its ID above the amount's bits in one
  short per cell, the same word carried in the geometry meta word above the quad's flags, and the table the surface
  shader reads every content's overlay tile and baked approximation from
- **Content Defaults.** Every optional field of a content file
- **Content Pieces.** What a whole block hands out in place of its own pieces when the content it holds breaks into
  pieces, named after the content behind a reserved prefix no item file can produce

## Combat

- **Combat.** A blow's momentum is the mass it drives times its speed, and does a point of durability's work for every
  BLOW_MOMENTUM_PER_DURABILITY of it
- **Combat Gestures.** A step's side read from the movement axes, each a whole step of one

## Map

- **World Map.** A tile pyramid whose finest tile spans one macro tile at one block per texel
- **Map Globe.** A globe tile's reach from its middle as a share of its side, how many steps along each side its window
  rectangle is found from, and how far that rectangle is widened for the bow of its edges between them

## Menu

- **Tab Strips.** The halvings that find the width a row's widest tabs shrink to (StripLayoutUtility)

## Save

- **Chunk Edits.** Every cell changed after generation, kept per world in region files of square chunks
- **World Memory.** What play changes laid over what code derives, kept once per world: the epoch the world's clock
  counts from when none is kept, the day a being that never fell falls on, the day a possession never taken was taken
  on, the years in which a being's regard for a character it barely knew fades by half and how many times longer the
  strongest regard lasts, the regard either way below which it is forgotten, and the years a name a being was asked to
  call a character by is kept once it has forgotten the character

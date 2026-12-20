# Setting Notes

The explanations the group labels of `EngineSetting` once carried, kept here by the pipeline header they now sit under,
for pipelines whose constants have not yet moved into their own Setting class. Each cleanup batch moves its pipeline's
notes into that pipeline's code guide (`.claude/docs/<Name>Pipeline.md`) and deletes them here; once every section is
gone, this file is deleted.

---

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

## Menu

- **Tab Strips.** The halvings that find the width a row's widest tabs shrink to (StripLayoutUtility)

## Save

- **Chunk Edits.** Every cell changed after generation, kept per world in region files of square chunks
- **World Memory.** What play changes laid over what code derives, kept once per world: the epoch the world's clock
  counts from when none is kept, the day a being that never fell falls on, the day a possession never taken was taken
  on, the years in which a being's regard for a character it barely knew fades by half and how many times longer the
  strongest regard lasts, the regard either way below which it is forgotten, and the years a name a being was asked to
  call a character by is kept once it has forgotten the character

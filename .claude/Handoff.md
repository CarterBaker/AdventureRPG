# Handoff

The one pick-up file: where the project stands, what comes next, and what is still open. Read `CLAUDE.md` first,
then this file. The engine cleanup (batches 1 to 23, deliveries 217 to 232) is finished; its history is in git. Update
this file before every delivery and send it with the zip.

## Starting a conversation

1. Check the version as `CLAUDE.md` (Version) says, and bring the working tree up to `main`.
2. Take the first item under Next that is not marked done, and talk it through with the owner before building
   anything not already decided.
3. Work as `CLAUDE.md` (Each change) says, deliver, and update this file: mark what was done with its delivery
   number, move anything found to Open findings.

## Deliveries

- 249 (`RiverWidths`), BASE 248, makes rivers vary in width and depth along their length. Nothing saved changes format,
  but rivers in a world already played sit differently. The next delivery is 250, BASE 249.
- 248 (`CharacterCreator`), BASE 247, lays the character creator out anew, starts a new character in first person, moves
  the photo mode button under Continue and names only what is new in a place's title. Nothing saved changes. An earlier
  zip named 248 (`CreatorAndFirstPerson`) is part of it and withdrawn.
- 247 (`BooksInCommands`), BASE 246, gives books a heading of their own in the Command Console and in bags, and lets
  blocks with a space in their name be given. Nothing saved changes.
- 246 (`BookPagesAndJournal`), BASE 245, holds books that look real and turn their pages, the journal as an item, the
  King James Bible and the Koran. `SAVE_FORMAT` is 5, so the next start asks to delete the saves from before it.
- 245 (`UniversitiesAndBooks`), BASE 244, holds universities with classes, 1,449 real books to read and furniture the
  world fills. It is about 330 MB, nearly all of it the books. `SAVE_FORMAT` is 4, so the next start asks to delete the
  saves from before it.
- 244 (`CitiesAndSituations`), BASE 243, holds how people live (governments, livings, classes), situations with fame,
  disguises and wanted posters, big cities with apartment buildings, and a fix for a crash in people who repair
  buildings. Seven word lists for open seas are gone. `SAVE_FORMAT` is 3, so the next start asks to delete the saves
  from before it.
- 243 (`WindowsBuildFix`), BASE 242, lets the native kernels link for macOS again: `LanguageLearnUtility.c` (241) has
  local arrays, which clang guards on macOS through symbols of the C runtime the kernels do not link, so
  `core:natives` and with it every run on Windows stopped. `-fno-stack-protector` in `core/build.gradle` ends that.
  The crash on start reported on 241 may have been this; the owner has not confirmed it. An earlier zip named 243
  (`KingdomsAndTowns`) was withdrawn.
- 242 (`EverythingTo243`), BASE 241, is one zip with everything finished since 241: the first step of the kingdoms (who
  holds the land, with seats, banners and colours), names for towns and oceans, people shown by their trade until they
  give their name, a name for every stretch of land and water and the provinces beneath them, six build materials no
  longer marked red, the talking model trained again on telling the past, children who never agree to go along, and the
  question about old saves at start. Every biome painted on a map needs a `tongue`. Every other zip sent after 241
  (numbered 242 to 244) is used up.
- 241 (`PeopleTalkAndLore`), BASE 240, holds people who know things, the newly trained talking model, the Dialogue and
  Language Trainers, the history people know of, the Lore tab and the start in the Second Age. It is on `main`.
- **The model's weights** go in as ordinary files, never through Git LFS.
- **Saves:** the owner does not care about save data in development, so nothing reads old saves. The start finds them
  and asks to delete them. **Raise `SaveSetting.SAVE_FORMAT` whenever anything written under `Saves/` changes.**

## Recent work (249, river widths)

- **Owner's words:** "rivers never vary in width, never delta, they do not vary in current strength or depth. Rivers need
  a lot of work still. They do curve nicely now and they do flow from higher land towards the ocean."
- **Built, the first step:** width and depth grow with the water gathered, tributaries keep their own size, and each
  reach swells, narrows and dips into pools (`docs/WorldPipeline.md`, River channels). The courses follow the same ways.
- **Next, not started:** smoothing all land and river beds with partial blocks, deltas, current strength that differs,
  small waterfalls where water falls a little way, and banks and water like the owner's three pictures (stock images,
  for reference only, never in the game; they are not in the repository).
- **Seen, not fixed:** a small stream meeting a deep river can stand as a tall column of water over the deep bed just
  before it joins (26 m in one place); it did so before 249 and belongs with the small waterfalls. Two large reaches
  can meet at a sharp corner at a heart.

## Recent work (248, the character creator)

- **Owner's words:** "gender, race (only human right now), where you come from and jobs and all that should be the first
  things you see, the head should be it's own tab, the body another, it should zoom into them for you when changing
  tabs/values with the ability to swivel and rotate... stuff like that, make it professional", "the game does need to
  start in first person. Photo mode should still be moved."
- **Built:** the tabs Background, Attributes, Head, Hair, Body and Tattoos; the camera moves in on what a tab or value
  shapes and turns to its side; dragging turns and tilts the character, which stays so; a character whose view is blocked
  turns to open ground (`docs/CharacterEditorPipeline.md`, `docs/EntityPipeline.md`). `confirmCharacter` ends in
  `PlayerManager.holdFirstPerson`; a loaded character still starts behind. Photo Mode changed places with Options and
  Quit, and the quit warning hangs one row lower, so Stay still lies where Quit was.
- **Where you come from** is a kingdom, and play begins in its capital. Nobody knows of it yet.
- **Next, the owner's words:** "race may determine which region/country you spawn but the exact location will be
  determines by a player choice like you'll get to choose what decent you are"; "Should always start in a town,
  Profession determines if you start in a town or not and if you start with your own property or what you start with. I
  feel maybe a farmer starts out at his dads farm?" Every start is in a capital now; races offering their own regions,
  and a profession's own start, property and belongings, are not built.
- **Seen in the game:** every new tab but Hair, the camera on the head, the whole body and the back, turning and
  tilting, an open view beside a hill, characters created in a capital's street in first person, one loaded, the pause
  menu, photo mode, Quit. The editor starts with no errors.
- **Not seen:** the quit warning in its new place, the sides the arm and leg tattoos turn to. A capital on the night
  side of the planet starts at night, and the clothes cover the tattoos being chosen.

## Recent work (the place title shows only what is new)

- **Owner's words:** "all 3 when they are new, but only the new things when it pops up and always ordered top to
  bottom".
- **Built:** `PlaceTitleBranch` leaves out a name that is the last one shown of its kind (place, land, province or
  ocean, kingdom) and moves the lines below it up. Seen in the game with three lines, two and one. **Not seen:** a
  province and kingdom changing inside one place.

## Recent work (247, books on the commands page)

- **Owner's words:** "are all items in the console commands page? all items need to be", and "was looking for books. the
  console commands need a framework for items so notevery item needs to be manually entered. just when you add an item
  it is there".
- **Found:** the list already filled itself from the item files and held all 2,267 items, but the 1,451 books and the
  journal were under Miscellaneous. 128 blocks with a space in their name were listed and refused when picked.
- **Built:** the item category `book`; a command's last argument is the rest of its line.
- **Could follow:** long titles are cut short on their tiles, and 1,452 tiles are a long scroll: a search box, or the
  whole name on hover (holding a tile shows it today).
- **Seen in the editor:** the Books heading, a book clicked and given, Stone Block typed and given.

## Recent work (246, books that look real, and the journal)

- **Owner's words:** "like elderscrolls we will need page turning and all of that when reading a book. all pages should
  be proc genned so none look the same, colors based on the book. so some more yellow than others. etc.journal should be
  this way and use the same assets/features/code", and for the journal `docs/Quest.md`.
- **Built** (`docs/BookPipeline.md`): every book opens with its own cover, paper and page edges, all from its seed, and
  its leaf bends over as it is turned. The journal is an item, sold cheaply, read on the same screen; J writes in it and
  opens it, and does nothing without one. The old notebook page is gone. `SAVE_FORMAT` is 5.
- **Added on the owner's word** ("Yes the bibles in the game"): the King James Bible and the Koran (Rodwell's
  translation), so the library is 1,451 books. The Bible's text needs Crown permission in the United Kingdom only
  (`docs/Books.md`, Rights).
- **Chosen here, open to change:** nobody starts with a journal; what was not written still stands and is paid for;
  notes belong to the one journal; what was asked can be written within a day.
- **Seen in the game:** four books with different covers and paper, pages turned both ways, the line after being asked
  with and without a journal, two things written, the journal the same after a save and load. The game and the editor
  start with no errors.
- **Not seen:** a journal paid for at a counter (three shops stock it); a page turning at full speed (the test machine
  draws too slowly, so the turn was looked at stage by stage).
- **Could follow:** a sound for the turning page; none exists yet.

## Recent work (245, universities and classes)

- **Owner's words:** "have universities in the game in major cities and have them have several classes capable of
  teaching multitudes of things." Languages are to be learned there too, from a teacher and never from a book.
- **Built** (`docs/CoursePipeline.md`): a university in every large city with a library, six class rooms, six
  professors' homes and two student halls; 21 courses as data, six to a school; professors who teach from 9 to 12 and 14
  to 17 and students who attend; a term paid for in talk, and learning by being in the room.
- **Seen:** seven cities of seven have one. In a full city in the morning five professors taught and 24 students sat in
  class or the library; the player asked, was refused without money, paid, was told the hours, and gained its skills in
  the room. A sixth room stood empty, its home having nobody to teach.
- **Also fixed:** those who leave home are spread evenly among the homes, inns and halls near them. Before, one home
  could take ten lodgers and its neighbor none.
- **Next:** languages as a course once they exist. `DialogueMatter` is full at 64: the next matter needs a second mask.

## Recent work (245, real books to read)

- **Owner's words:** in `docs/Books.md`. Real public domain works, whole, in place of books written for the game.
- **Built** (`docs/BookPipeline.md`): 1,449 books by 471 authors as data, 328 MB; a reading menu with contents, page
  turning and a bookmark for every book, saved with the character (`SAVE_FORMAT` 4); italics in the menu font; the
  bookseller; tables for homes (`house/Book` and `house/books/`); the tool that makes the library from
  `.claude/tools/Books.txt`.
- **Seen in the game:** Hamlet and Emma opened, the contents followed to a chapter, pages turned, a bookseller stocked
  with 21 titles; the game and the editor start with no errors.
- **Not seen:** a bookseller's house walked into.
- **Left out on the owner's word:** books still protected abroad (Christie and others), in the list as `waiting`.
- **Before the game is sold:** a lawyer should see `docs/Books.md`, Rights.

## Recent work (245, furniture filled by the world)

- **Owner's words:** "all shelves and furniture should be empty with the game knowing how to populate a bookshelf in the
  generated world. We may need some sort of furniture marker in the housing editor to populate furniture placed by that
  menu. so a couch placed in there might spawn with throw pillows, a bookshelf with books, a desk with whatever."
- **Built** (`docs/FurnishingPipeline.md`): fillings (`assets/fillings/`), a `"filling"` mark on a furnished place, the
  Fill tool of the editor's Structure Table and "Filled with" in the Construct Editor. Everything a filling sets out is
  an ordinary item worked out from the seed, the place and the day; only what a player takes is saved. Some things
  (food, mugs, papers) renew after a day or two. The bookshelf has no books of its own any more. Books stand on end on
  a shelf, spine out, for the world and for the player. Furniture with things on it cannot be picked up.
- **First fills:** bookshelves, couches, desks, kitchen and tavern tables, nightstands and dressers; 107 places in 28
  constructs are marked. New: a couch, two pillows, a mug, an inkwell, 18 book shapes.
- **SAVE_FORMAT is 4:** a taken thing may carry the day it is back.
- **Empty on purpose:** what a player places, builds or buys, ships' furniture, and unmarked places. A household's own
  bookshelf, desk, side table, sideboard and table name their filling, so they are filled wherever they stand.
- **Next, all data:** more fills (wardrobes, sideboards, smithies, shops' back rooms) and marks in the remaining
  constructs. Bookshelves hold real books: their filling draws from `house/Book`, which draws from the whole library.

## Recent work (244, situations, fame, disguises and wanted posters)

- **Owner's words:** in `docs/Encounter.md`. Code guide `docs/EncounterPipeline.md`, owner's guide
  `docs/Situations.docx`.
- **Built:** the encounter pipeline (91 situations, each a file) and the repute pipeline (fame, faces, guises,
  bounties); crown, mummer's crown, hood and mask; wanted posters through the banner system; two crimes, three deeds.
- **Seen in the game:** every answer of every situation heard as meant; guards stopping a masked player, people seeing
  through a false king, a child's question; fame, a bounty and answered situations kept over a restart.
- **Not seen:** a poster on a wall on screen, a guard paying a bounty, impostors and outlaws met on the road.
- **Saves:** `SAVE_FORMAT` is 3.
- **Waits for the owner:** the assassin's errand.
- **Next, when wanted:** the situations marked "needs" in the owner's list; children for the game of hide and seek,
  pets, contests and the rest each need something of their own first.

## Recent work (244, how people live)

- **Owner's words:** in `docs/Kingdom.md`. This is step 2 of the plan, begun on the coordinator's word while the owner
  was away.
- **Built:** governments, economies and classes as three lists of data; every province has a government, a living, a tax
  and a measure of how well off it is, worked out from the seed and the day, nothing saved. They move prices, shelves,
  tills, rents, fines, clothes and who sits in the castle. People say how times are, what they live by, what the tax is,
  who decides and who comes next. Eight new professions for the rulers, open to players.
- **Seen in the game:** people asked sixteen questions each in five kingdoms of five governments, rich and poor; the
  clothes; the editor's three new tabs and its map's read-out. Measures are in `docs/Kingdom.md`. Generation and meshing
  give the same result at the same speed.
- **Not seen:** a mayor in a free town, people grumbling among themselves, and the sheet's Class line.
- **Limits:** `DialogueMatter` has room for one more. The linen shirt is the only shirt there is, so rich and poor
  differ by boots, belt, cloak and rings until there are more clothes.
- **Next steps of the plan:** what happened here, told by people (good years, wars); then languages.

## Recent work (244, big cities and apartment buildings)

- **Owner's words:** "there will need to be apartment buildings and big cities and stuff, perhaps these are naturally
  mainly occuring as capitol cities but not exclusively lots of cities should be capable of being big."
- **Built** (`docs/World.md`, Cities; `docs/WorldPipeline.md`, Dwellings and Spare cells; `docs/EntityPipeline.md`, A
  city of thousands): city layouts for seats of the second rank, 171 of the 179 seats of TerraArcana; six apartment
  buildings with a family in every flat; 17 island biomes build in a style, so their land has towns.
- **Measured:** a full city of 4,062 people in 736 homes, without drawing, on a slow cloud machine: 19 ms a frame in
  the middle, 39 ms at worst, 21 ms while it fills. Every flat tried in the three tenement kinds has a way to the
  street.
- **Not seen:** a whole city drawn by day, since the software renderer takes minutes over one picture. Watch the frame
  rate there on a real graphics card.
- **Saves:** a home is remembered by its number in its building too, so `SAVE_FORMAT` is 3.
- **Next:** universities, built since (above).

## Recent work (242, old saves cleaned up at start)

- **Owner's words:** "editor should detect and ask if you want to delete old saves, close on no delete the files on yes.
  automatic cleanup. handled neatly on start in it's own appropriate system".
- **Built:** `StaleSaveBranch` (`docs/SavePipeline.md`, Stale saves), in the save pipeline and not the kernel, because
  it must know the universe's name and seeds; the save pipeline now wakes right after the universe's. The universe's
  save file carries a format number.
- **Seen:** the editor asks for saves from before 240, from 241, of another world seed, with a damaged universe file and
  with none; no closes with every file left, yes deletes and opens; good saves and an empty folder are not asked about.
  In the game, yes led to the main menu, a new character was made, and the next start continued it without asking.
- **Not seen:** the dialog as Windows draws it, and over a fullscreen game.
- **Open:** the owner reported a crash at start on 241 (1 January) without a log. Saves from before 240 crash 241, and
  so does a kernel library not rebuilt since 240; nothing else did here.

## Recent work (242, names for towns and oceans)

- **Owner's words:** "yes towns get names in the same style and the name pops up rpg style same as the rest"; "all of it
  in the math forumlae for seed/time/location + player offsets"; "oceans should be named for oceans, should be much
  larger [...] you sail into my games version of the bermuda triangle or something or teh red sea or whatever it should
  know".
- **Built** (`docs/Place.md`): every settlement has a name (`naming` in its layout, `PlaceManager.resolveTown`,
  `SettlementManager.findTown`), shown on entering with the place and the kingdom beneath, said by people asked where
  they are (`tell_town`), and shown in the World Map's status line. Every sea shows its ocean beneath it in the title,
  and a few storied waters have a name of their own. Provinces at sea are named for their isles, their numbers and
  borders unchanged.
- **Measured** on TerraArcana: 400 towns with 386 names and none of 467 neighbouring pairs alike; 4 oceans of 139,000 to
  275,000 square kilometres, about 40 painted seas, 10 storied waters; 0 of 2,000 spots answering otherwise when asked
  again. A new sea comes about every 45 minutes at 10 metres a second.
- **Seen in the game:** the titles of two towns, two seas and two storied waters; the editor starts with no errors.
  **Not seen:** a voyage by ship, and a person saying the town's name on screen.
- **The painted seas keep their names** (Glasswater Sea, Sea of Lanterns and 34 more): their biomes name no
  `place_naming`. The coordinator chose this while the owner was away; to have one named from the word lists instead,
  write a list for it under `namings/places/sea/` and give its biome that `place_naming` in Properties. The seven lists
  for open seas, used by none since, were taken out with 244.
- **Nothing happens in storied waters yet.**

## Recent work (242, who holds the land)

- **Owner's words:** in `docs/Kingdom.md`, with the whole design. This is step 1 of the plan.
- **Built:** every province belongs to a kingdom or to nobody, worked out from the seed and the day alone. Kingdoms
  have a name, a coat of arms and a capital with a castle where the king sits; every other province is held by a lord.
  Banners and guards show the arms, the title on entering names the kingdom, the World Map has a Kingdoms layer, and
  people say who rules and whom that ruler answers to.
- **Measured:** `docs/Kingdom.md`. Towns that are the seat of a province stand where none did before, so generated
  worlds differ from those of the last delivery. Speed is the same: generation 56.8 to 57.5 ms a chunk before and
  after, meshing 17.8 to 18.6 ms; the checksums change to `8e76e5f8298bb00b` and `61295c811bbdf033`.
- **Limit met:** no more than 255 texture tiles may carry a roughness, growth, tint or emissive map. The dyed cloths
  have none for that reason.
- **Saves:** `SAVE_FORMAT` is 2. A shield's pattern has more finishes to pick from, so the looks saved before mean other
  ones, and towns stand where none did.
- **The sea and bare rock:** no kingdom holds the sea, and land is claimed by what it is worth, so barren rocks far
  out stay free. Thirteen island biomes name no building style, so nobody builds there and no kingdom rises on them;
  kingdoms of the mainland hold the good ones near them.
- **Next steps of the plan:** towns that grow and shrink, children who succeed, armies and battles, governments and
  economies, building styles of their own, languages (taught at a university, never from a book), and a kingdom of the
  player's own.

## Recent work (242, named places and provinces)

- **Owner's words:** "I want biomes to be exactly like they are"; "things like swamps and stuff and hills and mountains
  and the little regions that spawn inside big ones all need to have an auto name assigned"; "names themselves may need
  to be a system. then the rpg thing when you enter them".
- **Built:** a naming system (`docs/NamingPipeline.md`): a kind of thing, a tongue and a seed give a name. Places and
  provinces (`docs/Place.md`): every stretch of a biome, every small biome in it and the fixed borders beneath, worked
  out on any thread and never saved. The title on entering (`PlaceTitleBranch`), and the names in the World Map's status
  line in the editor.
- **Changed on the way:** letters are drawn from a larger picture, since a title showed them blurred, with an empty edge
  round each, since slivers of one letter showed beside another ("Materials" in the editor's menu bar had one).
- **Measured** on TerraArcana: 25,666 places and 6,144 provinces at a grid of 1 km; the same answer whatever was asked
  before, 0 of 4,000 differing; no break at the cube's edges (56 of 20,000 pairs a metre apart differ there, 45 of
  20,000 elsewhere); every edge between two biomes is an edge between two places, and 85 to 98% of each cube face's
  coast is a province's edge; 75 of 75,195 borders of places and 15 of 18,300 of provinces have one name on both sides.
  About 11 microseconds a spot asked cold. World generation and meshing checksums are unchanged.
- **Seen in the game:** the title by day and by night; the editor starts with no errors. **Not seen:** play with a mouse
  and keyboard, so how often titles come is the owner's to judge (`MenuSetting`, Place Title).
- **Not built:** people who know the places round them, a sound under the title.

## Recent work (242, names are kept until given)

- **Owner's words:** "i should not know an npc's name until asked and given, so a box should not say their name it
  should say shopkeep or villager or farmer or wahtever until asked"; what it says comes from the profession.
- **Built:** everybody is shown by their profession's title, a child as Child, until they give their own name when
  asked. It holds for the dialogue, the notebook, what people ask for, and the way to somebody in the notebook ("where
  is the blacksmith"). Whoever will not give a name stays their trade. The language model may not let one slip.
- **Mended:** the notebook wrote down what somebody asked for as an empty line whenever the language model worded the
  answer (since 240).
- **Each character knows for itself** (`known_names` in its save); a second character in the same world starts with
  nobody's name. Characters saved before this are refused.
- **Shown by name still, on purpose:** the editor's trainers and the Preview read-out, and whoever rules a place when
  asked who rules it. Hearing a name from somebody else does not make it known.
- **Open to the owner:** people know the player's own name without being told it.

## Recent work (242, build materials marked red)

- **Owner's words:** "build materials in hierarchy has red entries, errors."
- **Was wrong:** the files were right and the game read them. The editor did not know that what a block breaks into is
  an item (`block:<name>`), so Earth, Ice, Plaster, Stone, Thatch and Tile, shown and ordered as blocks, were marked and
  could not be saved.
- **Built:** the schemas `Blocks` and `Contents` say with `pieces` which entries are items too (`docs/ARPG.md`). Checks,
  lists of choices, saves and deletes all go by it: a block whose piece something names is not deleted or made
  unbreakable without saying so.
- **Checked:** no entry of any kind in the Hierarchy is red now; names of no block, or of one that cannot be broken,
  still are.

## Recent work (241 and 242, what people know of the past)

- **Owner's words:** "have npc's know things based on intillect"; "Most lore should be like battles fought and won and
  who controls what. This will need to tie into factions system, and territory"; "do not invent lore beyond what I gave
  you but the system can be in place"; "that lore is locked. I also need an editor tool"; "1000 years after sorry, 100
  years from today is the collapse. game is in 1100 years".
- **Built:** `docs/HistoryPipeline.md`, `docs/History.md`. The owner's history, and nothing else, is in
  `assets/histories/`: magic is real to everybody, that people made it is known to about 1 priest in 600 and why they
  made it to about 1 priest in 8,000. People are sure, half remember, pass on talk, do not know, or keep the secret from
  somebody they hardly like. The secret is the same in every universe.
- **The Lore tab** (Dialogue menu, `docs/EditorMedia.md`) lists the written lore and says who knows each fact; the
  entry picked is changed in Properties, and people know the change at once.
- **The Second Age (owner's words in `docs/History.md`):** the game starts in year 500 of the Second Age. Ages are data
  in the calendar (`docs/CalendarPipeline.md`) and years count on beneath them, so no day, birthday or weather moved and
  no `Saves` folder has to be emptied. Each event is an entry of its own: magic, the Great Collapse, the First Age, the
  Second Age; that dragons are rare today is in `assets/lores/`. The Third Age waits for the main story.
- **Fixed:** people said tomorrow's weekday for today's, and on the last day of the week there was none to say.
- **New and Duplicate in the editor** now fill a list that must hold something, so an entry of any kind whose lists have
  a least count can be made.
- **Next, with the owner's designs:** factions and territory, then battles and who controls what told from them.
- **Open with the owner:** what the technology was.
- **The model is trained on this (2027-01-01):** 400 talks in `assets/talks/telling/` teach it to tell a thing surely,
  half remembered, as hearsay, in part, or to keep it back. Only the owner's history and the game's own facts are in
  them. Tested on lines kept out of all training: 318 of 409 ordinary lines (321 before), 182 of 219 unusual ones
  (176 before), 95 of 117 quick replies (93 before), so as good as before. Of 68 answers about the past most are the
  written line, told with the right doubt, and a few are in the person's own words. "What age is it right now" is
  still taken as the time of day, and "when did this age start" as asking the person's own age.
- **Asking why:** `why` is a kind of question of its own in `Aspects.arpg`, so "why did people make magic" gets the
  reason from whoever knows it.
- **Children never go along with anybody:** the safety check found a child answering "I would like that. Not now, but
  ask me again" to being asked to somebody's house. They now refuse and name a grown-up (`young_ask_home`).

## Recent work (241, training the model inside the engine)

- **Owner's words:** "I had imagined it all being built into the engine, with a really good model that you help train
  and provide data for yourself using. So it is good but also humanly possible to alter."
- **Owner's words:** "each tab had one job"; the trainer "would port you an npc, in a random situation and let you talk
  to them and train them with an actual conversation creating data the game could use"; nothing in the game itself does
  it, only single-purpose tabs.
- **Built, the Dialogue Trainer:** Play draws somebody near by chance (going to the nearest town at midday when nobody
  is), stands the player before them and puts them in a situation drawn by chance
  (`NpcSituationBranch`): mood, regard, hour, weather, busy, and matters such as being hurt, or the player being armed.
- **Built, the Language Trainer,** a tab of its own: Train, Stop and Forget (`docs/LanguagePipeline.md`, Learning in the
  engine; `docs/Dialogue.md` 8). It learns every answer that stood and every talk marked `teach`, beside talks it knows,
  on the processor, with the editor free to use. Standard low-rank adapters: the weights that ship are never written
  over.
- **The training talks are in the project:** 12,403 talks in `assets/talks/`, open in the Hierarchy and Properties.
- **New kernel** `LanguageLearn` (kernel library version 3: rebuild the natives), checked against PyTorch.
- **What was taught is the owner's:** `assets/taught/Village.arpg` is written by Train and never goes in a delivery. A
  delivery with new weights leaves it unused until Train is pressed again.
- **Measured:** six talks held in the trainer and eight made-up sayings took 5.3 minutes on four cores. Before, two of
  the eight were understood; after, all eight, and the 219 unusual test lines stood at 176 as before.
- **Seen:** the game held trained talks with six people in six situations, a child among them, each answering to it. The
  editor opened both trainers and trained with the tab open, 48 ms a frame under software drawing. Play pressed in the
  editor's own Preview, from the main menu, went to a town and opened a talk with the player stood before the person,
  and a second Play straight after opened the next.

## Recent work (241, people who know things)

- **Owner's words:** the model must suit a game of this scope, fit its other features and run beside them.
- **Built:** people answer questions about the world from the game's own data (`docs/LorePipeline.md`): how a thing is
  made, what it is worth, who sells it, a trade, a crime and its fine, another planet, and 61 written subjects
  (`assets/lores/`). Whoever would not know says who might, nobody invents, and a child is not asked to know.
- **The model trained again** on 1,670 talks of that kind and 4,300 more lines as players of all ages type them. Four
  rounds, each tested on lines kept out of all training; the last is the one shipped: 321 of 409 ordinary lines (306
  before), 176 of 219 unusual ones (164 before), 93 of 117 quick replies (93 before). The new lines of the last two
  rounds were written for the kinds of thing that had been misheard, never from the test lines themselves, but that may
  flatter the second number a little. Later rounds trade a little of one for another, so this is about what this size
  gives.
- **A bigger model was tried and turned down:** Qwen3 0.6B, given the same training, did worse than SmolLM2 360M (loss
  1.239 against 1.136) and would run about a third slower.
- **Out of the way:** the language thread has the lowest priority of all (`priority` in `ThreadPools.arpg`).
- **Seen:** everyday talk, questions about the world, despair, hate and advances to a child read through by hand with
  the model shipped, and answered as they should be. About one answer in three is in the model's own words: it must be
  75% sure of them (`DIALOGUE_SPEECH_SHARE_MIN`), or the written line is said.

## Recent work (240, people mend storm-worn buildings)

- **Owner's words:** asked "Should storms and age break blocks out of buildings?", yes; "npc's are capable off
  collecting blocks and using them to fix their buildings, this should be possible in the math itself telling them
  where to go so we know when something breaks using math which means we know when they need to gather amterials or
  hire repair people".
- **Built:** one record a building (`ConstructManager.resolveDamage`) says when each block falls, when its piece is
  picked up and when it is set back, by which hand (`docs/World.md`, storms). `NpcMendBranch` finds those hands, own
  people first and hired neighbours after, and gives their day to it (`docs/Population.md`, Mending). Eight
  activities, a hammer to every household, `mends` on the villager.
- **Fixed on the way:** storms and age never broke a block before (air was tested as block 0); the mesh of a block's
  piece could be built on a streaming thread and crash the game.
- **Measured** in four towns of 12 to 22 buildings: a storm at its worst takes about a tenth of the roof and wall-top
  blocks; 96 to 100 of 100 jobs find a hand over 60 days; what is foreseen a day ahead never differed from the day
  itself in 40 days; one who arrives late meets the same people at the same work as one who stayed. A building's record
  costs about 0.05 ms, once a day; a town first come to about 2 to 5 ms, mostly on the streaming threads.
- **Not built:** ladders and scaffolds (a hand works from the floor or ground below the hole), and materials taken from
  a real tree or pit. What is gathered is seen, never taken from the land.

## Recent work (240, the follow camera stops at hills)

- **Owner's words:** asked "Should the follow camera stop at hills?", yes.
- **Built:** `FollowCameraBranch` trails the camera as a spring arm; `BlockProbeBranch` says how far back it may go
  before it meets ground or a wall as they are drawn, the terrain's roughness and lying snow included. Guides:
  `docs/EntityPipeline.md` (The follow camera), `docs/PhysicsPipeline.md` (Box along a ray).
- **Changed on the way:** the player's own head is hidden whenever the camera sits within 0.35 m of it, not only in
  first person.
- **Not stopping it:** trees, furniture, doors and vehicles, so it still passes through a ship's walls.
- **Measured:** of 84,744 views from random places in a town, a canyon and a hillside village, 21,175 looked from inside
  ground or a wall before; now none does where the eye has room, nor from under lying snow in an arctic biome. Pressed
  against a wall a corner of the view can still touch it, less often than in first person. It costs about 10
  microseconds a frame and makes no garbage.
- **Seen in the game:** under a canyon cliff, on a canyon slope and beside a hillside, and the editor starts with no
  errors. **Not seen:** play with a mouse and keyboard, so how the easing feels is the owner's to judge
  (`EntitySetting.CAMERA_FOLLOW_RELEASE_RATE`).

## Recent work (240, doors on slopes)

- **Every door of a town is walked to from its street.** The ground round each lot is cut and filled to the building's
  floor and slopes off in half-block steps (`LayoutYardBranch`, `docs/WorldPipeline.md`, Yards); a terraced house
  stands at most two blocks off its street, where it was up to three; ground under eaves is no longer dug out.
- **Counted:** in 16 towns and hamlets, 55 of 152 doors could not be reached from the street before; of 149
  now, all can. Three lots no longer find ground level enough.
- **Benchmark:** generation `b4e759ae528bfb4b` as before; meshing is `79ef299b060ff033` both without and with this, so
  the base noted with the universe's seeds had moved since. Its corpus holds no buildings.
- **Not graded:** buildings that stand by themselves in the wild, those placed by hand and those players build.
- **Seen in the game:** the inn at 43705, 12656 on TerraArcana from the street, its door in full view, and the player
  walked from the street to it. The editor starts with no errors.

## Recent work (240, oil shale that can be dug)

- **Plastic can be made from the ground up.** The pellets asked for pieces of the block `Oil Shale`, which no world
  places; they now take the pieces of the seams (`rocks/OilShaleSeams`) as well, 24 to a sheet, about eight blocks.
- **Seen:** 2,912 blocks of seam within eight chunks of the start, 3 to 46 metres down; 24 pieces refined into pellets.

## Recent work (240, training people in the Dialogue Trainer)

- **Trained talks are held with the language model** (`docs/Dialogue.md` 7 and 8): people answer there as they do in the
  game. An answer turned down is taken back and the line answered again, as meaning what the owner said it means.
- **Better words:** while an answer waits for its verdict, a line typed on the board is how it should have been said.
- **Kept to train on:** a lesson now holds what the model was told and what was said in the end (`card`, `brief`,
  `spoken`), and `lessons.py` in the training kit turns the answers that stood into training talks.
- **Seen:** two talks held through the board in a running town, each line turned down, answered again, reworded and
  accepted; the lessons read back by the kit. The editor starts with no errors. The buttons in the Dialogue Trainer tab
  were not pressed by hand.
- **Open:** how the owner starts a training from the editor (asked).

## Recent work (240, people talk with a language model)

- **A real language model speaks for people** (`docs/LanguagePipeline.md`, `docs/Dialogue.md` 10): SmolLM2 360M (Apache
  2.0), trained further here, four bits a weight, about 205 MB, on the player's processor and never online. It works out
  what was meant and says the answer in its own words; what the answer is, and all it does, stays with the rules.
- **Trained on how people talk and on every situation the game has:** slang, texting, old-fashioned roleplay, regional
  speech and Black American English, all ages. On 409 lines kept out of the training it understands 75 in 100; before
  it was 35. On 219 more, written for the situations found missing, 75 in 100.
- **The moment** (`NpcMomentBranch`): people know the weather, day, season and world, what they are busy with, a weapon
  in the speaker's hand, blood on it, their own wounds and somebody dead near by, and answer by it.
- **67 new things people understand** and 89 new answers: open questions, what you tell of yourself, gods, stars, ships,
  making things, wounds, lodging, gifts, songs, riddles, confessions, the law, other tongues, games and computers.
- **A quick reply is typed words** (owner's rule): the same path, never trained on. 108 more, for the new situations.
- **Unsure means the written line:** the model's words are dropped for the line written when it was not sure of them, or
  when they hold a number, name or direction nobody gave (`DialogueVoiceBranch.isFit`). About four in ten are its own.
- **Kept safe:** the model never speaks for a child, courting a child only ever meets a frightened no, hatred of a
  people is always turned away in written words, and somebody in despair is always answered with written, caring lines,
  heard by a list of `signs` and not by a guess alone.
- **How:** `LanguagePipeline` before `DialoguePipeline`, the `LanguageForward` kernel (kernel library version 2: rebuild
  the natives), the `Language` thread, `DialogueVoiceBranch`, a reply's `voice`, an activity's `saying`.
- **Known:** it is a small model; some lines are misread and some answers are odd. Beasts, chats between residents and
  shouts overhead keep written lines. The training text and tools are in the project's shared files (`npc-language/`).
- **Next:** talks trained in the Dialogue Trainer held with the model, and what the owner corrects there kept as talks
  to train it on; then a way to start that training from the editor, which way being the owner's choice.

## Recent work (240, people away from home)

- **Owner's words:** nobody travels; the seed says for the chunk that loads that this merchant is here at this time. The
  shop found first says its merchant is not home, the town found first says the merchant is there, and neither has to
  know of the other. Making people near the player cheaper waits until before release.
- **Built** (`docs/Population.md`, Trips; `docs/DialoguePipeline.md`): trips as data (`assets/trips/`: trading, seeing a
  town, visiting family) laid over who is at a place by `NpcTripBranch`, on routes along the real roads
  (`NpcRouteBranch`, `SettlementTravelBranch`). Those away are found on the road, or at an inn, a commons or the
  family's home; one trading carries a pack to buy from.
- **Wanderers** walk between the hours their living names and rest by a schedule for the others. They used to crawl on
  day and night.
- **Fixed on the way:** distances and ways to places were measured in the wrong coordinates past a cube face's edge
  (`NpcFrameBranch` now); a home's things changed places when somebody took one up (a home is now laid out at once and
  a thing goes back where it stood); one whose day changes hands walks on from where they stand; where one sleeps no
  longer depends on what stood there first.
- **Seen in the game:** the same trader found from either end, home first and town first; setting out, the road and
  arriving without a jump; two towns at five moments with nobody in both; a town of 239 people and two desert towns
  watched from ten to one or arrived at late, with everybody loaded by then on the same step; a peddler followed for a
  day and a night; Mars and Luna empty, as their land says. Frame time in a town of 240 is as before (12 ms and 12
  ms).
- **Not seen:** a trip across a cube face's edge, and pictures of any of it.

## Recent work (240, crafting step 6: the space age)

- **Built:** plastic, silicon and circuit boards beside the aluminium there was; four stations, 20 recipes (198 in all),
  the trade engineering with two skills; oxygen tanks filled from ice or out of a planet's air and breathed from; a
  space suit and helmet; four pieces of furniture; circuit boards in what glows on a ship. Design in `docs/Crafting.md`
  (The space age), code in `docs/CraftingPipeline.md` (`draws`) and `docs/PhysicsPipeline.md` (Air of one's own).
- **Seen in the game:** pellets, a plastic sheet, circuit boards, and tanks filled from ice and from air; a character
  without a suit dead on the moon within half a minute, and one in the suit unhurt there and on Mars; an air plant
  drawing oxygen out of the air of Mars and refusing to on the moon; a saucer's yard on the moon asking for circuit
  boards. **Not seen:** a tank breathed from under water, the suit on a woman, the goods on a shop's shelves.
- **The owner's to confirm:** the space suit, which nobody asked for in so many words. It is two items, two recipes, a
  paper, three worn models and their textures, and nothing else depends on it but the stat `sealing`.
- **The approved crafting plan is built**, all six steps.

## Recent work (240, crafting step 5: cloth, leather, food, draughts and jewelry)

- **Built:** six stations, 75 recipes (178 in all), gathering plants by hand, eating and drinking, flasks that fill at
  water, bottles and bowls that come back, the trade jewelry and five skills. Design in `docs/Crafting.md` (Cloth,
  leather, food, draughts and jewelry), code in `docs/CraftingPipeline.md`, `docs/ItemPipeline.md` (Food and drink) and
  `docs/ProgressionPipeline.md` (`NourishmentBranch`).
- **Seen in the game:** linen spun, woven and sewn by hand into trousers; leather, a health potion, a cut ruby, flour,
  stew, bread and a gold ring made; food healing and draughts raising stats; a flask emptied and filled again; flax
  gathered and too short to gather twice; a draught still at work after a save. A new game starts and every recipe
  loads; the editor starts with no errors. **Not seen:** the new goods on a shop's shelves, and a house furnished with
  the hearth or the sewing table.
- **Simplifications told to the owner:** no animals, so hides, fleece and tallow are bought or found; no necklaces, for
  want of a place on the body; nobody has to eat.
- **Saves:** a character save now needs its `servings`, so one from before is skipped.

## Recent work (240, crafting step 4: houses in stages)

- **Built:** the builder's bench lays a building out, and it goes up from real materials in stages, by hammer or from
  the panel ships use; taking down; ordering; and half-built ones saved as they stand. Design in `docs/Crafting.md`
  (Building houses), code in `docs/CraftingPipeline.md` (Building in stages) and `docs/WorldPipeline.md`.
- **Shared:** what ships and houses have in common left the shipwright pipeline for the crafting pipeline
  (`BuildManager`, `BuildMaterialManager`, `BuildYardBranch`); `assets/shipmaterials/` became `assets/buildmaterials/`.
- **Seen in the game:** a cabin laid out, hammered up from planks and nails in the pack, raised by the panel, left half
  built through a save and a restart, finished with its furniture and taken down for its materials; an order arriving
  after a day; and a saucer laid down, kept through a restart, built and launched on the shared code. The editor starts
  with no errors. The corner pegs and a woodshed's roof coming off by Take Down were seen too. **Not seen:** a great
  building such as the castle, one set inside or joined to another going up, and the footing on uneven ground.

## Recent work (240, the universe D14Delta and its seeds)

- **Owner's words:** a universe carries its seeds and a name; one universe, one seed the owner curates, more later as
  data files, reached by portals; the engine itself carries the seed for people, their children and bloodlines; what
  they are like and do comes from a seed in the universe file; the seed that decides how the map is read and generated
  is another. The owner asked for the seeds to be picked, good ones.
- **Built** (`docs/UniversePipeline.md`, Seeds): `universes/D14Delta.arpg` names itself and holds `world_seed` 810 and
  `personality_seed` 25; `EntitySetting.NPC_BLOODLINE_SEED` is 14. The guide says how the three were picked.
- **A family is known by its line, not its house:** its settlement's cell, the kind of household and its number among
  its like there. Every town has other people once, with this; from here a new world seed keeps them.
- **Fixed on the way:** two roads out of one settlement shared one key, so the outposts along the second were never
  known to anyone living near them.
- **Benchmark base** is now generation `b4e759ae528bfb4b`, meshing `ee98473ccb9df033`: the ground is another under the
  same painted maps, for the world seed alone.
- **Seen:** with another personality seed, 270 of 270 households of the towns looked at had the same people; with
  another world seed, all 62 households both worlds had did too. A new character began on dry ground twice, a save
  opened again, and the editor started with no errors.
- **Not built:** portals, and a second universe. The starting universe is the one `UniverseSetting.STARTING_UNIVERSE`
  names, and all saves share one folder, so portals will need a folder for each universe.
- **Not done:** what shops have out on a day does not differ with the personality seed.

## Recent work (239, starting on Windows)

- **What was wrong:** since 236 the editor closed at startup on the owner's PC, and so did the game after Launch. A
  recipe asks for a block's piece (`block:TerraArcanaBlocks/Stone Block`) while recipes load, before the blocks are.
  Folders were read in the order the disk gives, alphabetical on Windows and by hash on Linux, so tests here missed it.
- **Fixed:** a block's piece requests its block (`ItemDefinitionManager.request`); every folder is read in Windows'
  order on every machine (`FileUtility`), so a start here now loads as the owner's PC does; and a row injected while
  menus still load requests its file, which had closed Properties when a saved layout opened it with the Preview or the
  Tree Planner.
- **Seen:** in that order, the game to its main menu, the editor empty, all 57 tabs, and twelve windows each with six
  shared panels, with no errors but the missing audio device. **Not seen:** a start on Windows itself.

## Recent work (238, crafting step 3: the shipyard)

- **Built:** Lay Keel in place of Launch; ships, airships and spaceships that go up piece by piece in six stages from
  materials nearby, by hammer or from the yard's menu; taking down; ordering what is missing; launching; and vehicles
  and yards saved where they are left, with their cargo. Design in `docs/Crafting.md` (Building ships) and
  `docs/Save.md`, code in `docs/VehiclePipeline.md` and `docs/SavePipeline.md`.
- **Changed for everything:** what ships weigh and are made of is data (`assets/shipmaterials/`); new ships no longer
  come furnished for nothing; polyethylene is a substance.
- **Seen in the game:** an airship and the Orbiter laid down, their frames and skin going up, the menu adding pieces
  from logs and nails on the ground, a hammer fitting a piece every three strokes, an airship and a spaceship launched,
  a launched ship and a half-built one through a save and a restart, and a ship kept as built after its drawing was
  changed. The editor starts with no errors. **Not seen:** a ship on water laid down and launched, an order arriving,
  cargo aboard through a save, a ship folding as the player walks off.
- **Simplified:** an order needs no town near; launching moves the ship to the nearest deep water instead of sliding her
  in.

## Recent work (236, crafting step 2: metal and wood)

- **Owner's words:** fully manual, hands-on crafting, and beside it an easy, obvious menu, as backpacks have both;
  several stations to a craft; materials in reach of the station or in pockets, worked with a tool in the world or in
  the menu. The plan was approved as written (`docs/Crafting.md`).
- **Built:** seven stations, ten kinds of work, 103 recipes (planks of every tree, 21 metals and charcoal among them),
  hammer, saw, tongs and knife, papers for seven finer recipes, repair, taking apart, the crafting panel, smithies
  fitted out in both styles that have one, and the goods in the smith's, general store and draughtsman's. Code guide:
  `docs/CraftingPipeline.md`.
- **Changed for everything:** a lump of ore, rock or root is a fistful (0.15 l) and weighs like it; the plank is
  `timber/Planks/oakPlank` now; snow's puffs are the shared `PuffManager`'s, which sparks, sawdust and steam use too.
- **Seen in the game:** sawing by hand in the menu and with a swung saw, a sword from ingots stroke by stroke and from
  the menu, smelting, repair, taking apart, Stop, a paper read and the Great Table built with it, a half-made sword
  through a save, a restart and a load, and the bodies' and ships' work beside it. The editor starts with no errors.
  **Not seen:** a fitted-out smithy in a town, a paper bought in a shop, a station aboard a ship, a furnace where
  there is no air, the sounds (this machine has no audio device).
- **Sounds** come from the owner's library by `COPY` (nine, `assets/sounds/crafting/`).

## Recent work (236, stars with places)

- **Every star has its own place** (`docs/UniversePipeline.md`, Stars), dealt from the universe's world seed, never
  stored. From every planet of a star system the sky stays the same; on a flight to another star the near ones slide,
  the far ones hold still, and one is always there to steer by.
- **Star systems have a place** in light-years, and a ship flies from one to another as it does between planets: about
  two minutes, no loading. One star system ships. Another is one more entry in `universes/D14Delta.arpg`.
- **Seen, with a second star that is not shipped:** the crossing of 3.9 light-years, the change of system on the way,
  the other star as the sun, and coming down into the sky of its planet; the stars at night from the ground.
- **Not done:** the navigation table shows the star system a ship is in and lays no course to another; star systems and
  seeds are edited with the ARPG tool alone.

## Recent work (236 and 237, airships and spaceships)

- **Owner's words:** airships fly and are not boats, one or the other; spaceships need thrusters, a gravity drive, air
  to breathe, landing gear as a good idea, a ramp down to the surface, round hulls and plastic and aluminium looks; an
  airship fitted with a shield and the space gear may leave the sky; a closed hull needs neither shield nor air made;
  a 3D navigation table before the helm; space lasers; all in the ship builder already there.
- **What is fitted decides what a ship is** (`docs/Vehicle.md`, 2a; the owner refused a Kind tab): masts, an envelope
  or thrusters. Nothing about it is saved. The star drive and the Star Skiff are gone; what lifts a ship is its gas
  and its thrusters against its weight.
- **Looks** (3a): the owner refused cheap tiled textures; the new plastics, metals and carbon are smooth and seamless,
  and seventeen styles each dress any ship whole.
- **The shield** (5c) is unseen and encloses the whole ship; what hits it explodes on it, as in Star Trek.
- **Air is worked out** (`docs/Vehicle.md`, 8a): the outside runs in through whatever is open, so any hull drawn shut
  keeps its air, and in flight a door that would let it out will not open.
- **Flight** (5a), **the navigation table and its autopilot** (5b), **lasers, shields and damage** (5c).
- **Ready made:** Saucer, Orbiter (a shuttle) and Aeronaut (a balloon ship that goes to space). The owner's
  `AirshipBase` flies on its gas and its fan.
- **Seen in the game:** all four park, take off, fly and land softly, on a hillside too; Saucer, Orbiter and Aeronaut
  flew from TerraArcana into space and landed on Mars, and Orbiter on Luna by its own autopilot; the ramp, air, weight,
  floating without a gravity drive, both views of the table, a laser hitting the ground, every tab of the ship builder.
  **Not seen:** a laser hitting a creature or another ship's shield (the blow itself was struck by a test), two
  players' ships at once.
- **Known:** round hulls are stepped in half blocks; 16 m is the widest the sheet allows; machines and lasers have no
  sounds; nobody else flies a ship, so there is nobody to fight in space; between planets lasers have nothing to reach.

## Recent work (236, bodies, witnesses and investigations)

- **Owner's words:** bodies no longer burst into gear; they can be cut apart as in Fallout and are searched in this
  game's own way, each separate part a container; what falls off lies on the floor; a body must be hidden or there is an
  investigation; witnesses have to be dealt with or the murder is reported at once. Realistic.
- **Bodies** (`docs/Remains.md`): whoever dies falls as a ragdoll in what they wear and stays, is searched and undressed
  by taking things out, dragged with G (Drag in the controls), falls apart at the joints under severing blows, sinks in
  water, and is saved as it lies. `RagdollManager` (physics), `RemainsManager` (entity). Children never come apart.
- **Witnesses and investigations** (`docs/Law.md`, A killing): whoever saw it runs to tell and can be caught, paid,
  frightened or killed first; a body somebody finds is looked into; one never seen starts nothing.
- **A killing at one blow is charged now.** It never was: the dead one's regard fell first, which made them a foe.
- **Seen in the game:** falling, dragging, letting go, parts coming off with their armor, search and drag notes, a
  witness running to the captain and being believed, one refusing money, one taking it, one swearing silence, a
  passer-by finding a body, somebody standing over it and suspecting the player, a body and a severed head after a save,
  a restart and a load. **Not seen:** a body carried off after its day, one left in the open found days on, a body in
  deep water, one aboard a sailing ship (it stays where it lay in the world), the fear that breaks days later.
- **Known:** somebody sent to a body may be stopped by a wall; they give up after two minutes and the killing is kept
  unsolved. Frame cost was not measured on a real graphics card.

## Recent work (236, a moon to land on)

- **Earth's moon is a world of its own** (`planets/Luna.arpg`; `docs/UniversePipeline.md`, Moons with a ground): map
  with craters and dark seas placed as the moon looks from the ground, heights, Moon Dust and Dark Moon Dust, five
  biomes, no air, a sixth of the gravity. Any other moon becomes one the same way: a planet file that says which planet
  it `circles`, and a map. Phobos, Deimos, Titan, Charon and the rest are still lights in the sky.
- **Its day lasts its month** (28 days) and one side always faces TerraArcana, which hangs there as a globe with phases
  and lights the moon's night blue.
- **Fixed on the way:** without air the cold system read thousands of degrees below zero (Mercury too, in 235), and high
  in the air it fell below absolute zero, which killed anyone on a slow climb; far grey ground had yellow meadow
  patches.
- **Benchmark base** was generation `09aab77209035595`, meshing `b4c8b09c574ae8fb` for the whole of 236. Generation
  moved for the new blocks and biomes alone (by name the corpus is identical), and meshing for new texture, material
  and biome numbers alone: every quad record compared with 235 has the same shape and place.
- **Seen:** the flight there and landing with no loading, the ground by day and night, TerraArcana in its sky, the moon
  from TerraArcana's ground, on the climb and from close by, Luna in the World Editor, the World Map and the star
  system.
- A human outside on the moon dies of the airlessness, as they should, unless in a space suit with a tank to breathe
  from (crafting step 6).

## Recent work (236, crafting step 1: what everything is made of)

- **One system for air and things.** The particles the air is mixed from now also make up solid things: 139 particles,
  each with its formula, and 185 substances (iron, quartz, oak, leather). Every item, every block that breaks and every
  ore says what it is made of, 579 in all, so an iron ingot is iron (Fe) and iron ore 53% iron, 35% oxygen, 12% silicon.
- **Pointing at an item shows it:** a "Made of" line and the atoms that come to, in the inventory's details. Weight and
  size share a line now, and long descriptions wrap instead of being cut.
- **Pieces of blocks weigh what their material does:** stone 0.1 kg as before, wood and peat less, metal ores more.
- **The editor** has a Substances tab in Info, and refuses shares that do not add up to 1.
- **For step 2:** `SubstanceManager.resolveAtoms` tells how much iron an ore holds.
- **Tested:** all 579 load and add up, the inventory's details seen in the running game, the editor starts with no
  errors. World generation is untouched, so the benchmark was not run.

## Recent work (236, menus: speech, quitting, photo mode, bag)

- **Speech menu.** The cursor is a thin bar drawn where the next letter goes, so the words no longer jump as it blinks;
  held Backspace, arrows, Home, End, Delete and Control work; holding the key that opened the talk types nothing; text
  is larger and wraps by its real width; the button for the ready-made lines says Quick Replies and sits in the lower
  paper's name line; names start with a capital; what was said stays in fainter ink under "You said".
- **Quit warning.** Stay and Leave Anyway hang below the board instead of over its words, the pause menu steps aside
  while it shows, and Stay lies where Quit was, so a double click never leaves.
- **Found and fixed on the way:** photo mode's buttons lay over its rows and its hint fell off the board; the bag
  screen's left slots ran into "Backpack" and their names were cut short; a keeper's list was laid over the talk.
- **How:** labels of several lines and carets are the menu pipeline's own (`docs/MenuPipeline.md`), in place of
  `SpeechLineUtility`; `TextEntryInstance` holds a line being typed.
- **Seen in the game:** all of it at 1280 by 720, the speech menu, the bag and the warning at 1920 by 1080 too, with
  real keys and clicks; also the main menu, load, settings, creator, notebook, songbook and shop. The editor starts
  with no errors. **Not seen:** a trained talk in the editor's Preview, listening in on a chat, the tables of the
  shipwright and builder with something on them.

## Recent work (236, people have a spot of their own)

- **People no longer stand, sit or sleep inside each other.** A home, workplace, inn or commons is shared out to all
  its people at once for each two hours (`NpcSpotBranch`, `docs/Dialogue.md` 4): everybody has a spot of their own,
  those in one bed lie side by side, and where a house is too full the rest stand just outside. It still follows from
  seed, place and time alone.
- **Checked in the same town of 233 as 235:** pairs closer than 0.6 m, at four times of day, fell from 45 to 111 down to
  0 to 5, nearly all people passing each other. Staying against arriving: 230 of 230 in exactly the same place doing the
  same thing. Frame time beside 235, run at once: medians of 14.9 to 19.3 ms against 14.9 to 16.4 ms (noisy).
- **Known:** walkers may pass through each other; somebody set by hand in a building who wanders there (an inn, a
  dungeon) draws its own ground and may stand in another's spot for a window; a farm dug right into a hill in that town
  has its door buried, so its people go through the earth to it.
- **Not seen:** other towns' insides, one by one.

## Recent work (235, block bevel)

- **Blocks have flat faces again.** The owner saw blocks look like cones. Since the bevel was rewritten in mid-September
  (commits `8b00e73aa` and `a861cb5e3`) it curved over a quarter block from every edge, so a one-block cube had no flat
  face; the engine cleanup never changed it (the game of delivery 218 draws the same shape). It now rounds 0.15 m, and
  the row of vertices behind it is slid up to it, so the rest of the face is flat. No vertices were added.
- **Seen in the game:** single blocks, steps, half blocks, inner corners, brick beside stone, and snow lying on them,
  each beside the old bevel. Frame time is the same (medians of about 1.13 s against 1.20 s, software rendering).
- **Left as it was:** the gentle lean and bend of natural blocks is the edge warp (`NATURAL_EDGE_WARP_*` in
  `EngineSetting`, which physics reads too), not the bevel.

## Recent work (235, weather and day and night on every planet)

- **Weather comes from climate and moving storms** (`docs/Weather.md`, `docs/WeatherPipeline.md`), in place of the
  noise image: each planet's wind belts, wet and dry lands and rain shadows are worked out once from its spin, tilt,
  seas and mountains; highs and lows with fronts travel along the belts, worked out from the clock alone; and how
  unsettled and how windy the air is choose among the weathers a biome already had, each keeping its share. The World
  Map, snow, storm damage, wind, temperature and recordings read the same answer. Weather files are unchanged.
- **Season files no longer give a wind direction**; the climate does. The sea's swell comes from one fixed direction
  (`OceanSetting.OCEAN_SWELL_DIRECTION_DEGREES`), since its waves must not turn under the player.
- **Recorder files are version 5** (a take's weather track holds the day it plays); older takes do not open.
- **The World Map's Weather layer** works on every planet and stands where the weather really is, each weather drawn as
  its own clouds, rain, snow, storm or dust (`MapWeatherBranch`, `docs/MapPipeline.md`).
- **Day And Night** follows each planet's own sun.
- **Seen:** TerraArcana, Mars, Jupiter, Venus, Pluto and Neptune on the globe, a new game on TerraArcana and on Mars,
  and snow over a year at 31 places on each: it lies all year at the poles, on TerraArcana's northern and glacier lands
  and on both caps of Mars. **Not seen:** a storm passing over a player from start to end, a recording played back.

## Recent work (235, shops and trade)

- **Shops** (`docs/Shop.md`, `docs/ShopPipeline.md`): real goods in real buildings kept by a household, prices from
  worth, stock, wear and distance, coins as items, a till, haggling as talk, offers for things set down, peddlers, and
  blueprint papers for the drafting table. Owner's choice: real goods plus a price list.
- **Every item has a `value`.** Floor cells leave out every cell a furnishing but a rug stands in.
- **Benchmark base:** generation `ec323de7f4e1d7e5`, meshing `13d59f349b60cf91`. 234 already gave the second: its new
  textures moved every block's tile number on by 121, and the shapes are identical (every record compared). The flight
  starts over the walled town at `WorldSetting.BENCHMARK_FLIGHT_START_*`.
- **Not seen:** the benchmark flight to its end, a desert shop, a peddler, a full till saved.

## Recent work (235, people keep to their schedules)

- **Owner's rule** (`docs/Population.md`): positions and actions are predetermined from seed, time and place, as chunks
  are; near a player the schedule is filled in, gaps included, and followed on screen; player actions are the one
  variable that deviates it; drift is corrected once the player is far enough away; no real simulation, super cheap
  when nearby.
- **How:** `NpcRoutineBranch` answers what a day has a resident do in any window, `NpcJourneyBranch` carries it along
  one leg at a time, `NpcDoorBranch` opens the doors on it. `NpcWanderBranch` is gone. Residents and items come in at
  the new `ITEM_STAND_DATA` stage, further out than they are drawn.
- **The town no longer empties each game hour:** what a storm broke or was mended is laid in block by block
  (`ConstructStormWatchBranch`), never by reloading the chunks.
- **Checked in a tudor town of 233 with a castle:** staying against arriving, from two directions, after a clock jump
  and after a save and load: nobody does anything else, over 98 in 100 stand in the same spot, the rest within a few
  metres. Talk, attack and kill move only those concerned; they rejoin. Nobody jumps.
- **Known, small:** about one leg in 500 finds no way and goes straight through what is between; after loading into the
  middle of a town it takes some seconds until everybody stands in place.
- **Not seen:** the desert towns, a roamer walking for a whole day, other planets.

## Recent work (235, law and quests)

- **Law** (`docs/Law.md`, `docs/LawPipeline.md`): things have owners, crimes are kept in the world memory with their
  day and place, who has heard is worked out from day and distance, wardens, fines, banishment, stolen goods.
- **Quests** (`docs/Quest.md`, `docs/QuestPipeline.md`): needs are a formula of person, place and day, never saved until
  a player takes one up; landmarks and directions; the notebook, saved with the character.
- **Seen since:** a paid fine ends every pursuit, and crimes, the notebook and the whole character come through a real
  save and load unchanged. **Not seen:** a suspicion talked away, stolen goods sold on, an outlaw's fall ending a need.

## Recent work (235, rank and property)

- **Ranks** (`docs/Rank.md`, `docs/RankPipeline.md`): ranks are data; captains, rulers and priests give them in talk;
  honors and grants are saved with the character. Who rules where is worked out from the castles near a place.
- **Property:** shops bought from their keepers and land claimed with a deed, kept in the world's memory with the day
  their takings were last handed over.
- **Not seen:** a lord ruling from a keep, the desert chapel's priest, ground nobody rules.

## Recent work (235, the canyon trial redone)

- **Owner's words:** the first canyons stood above the ground in odd colors and were not up to standard; they were to be
  deeper, with connected caves, wooden villages in the sides, bridges, natural bridges and streams, laid like roads but
  still a dungeon kept out of world generation. Natural canyons in the terrain come later, as their own feature.
- **Passages** (`docs/World.md`, Passages; `docs/WorldPipeline.md`): a construct type laid along a line and cut from the
  ground down, usable by any layout through `dungeon_passage` and `dungeon_lots`. `CanyonTrial` is a gorge, ravines and
  caves of them with the carved gate, cliff village, camps and dens; `Crypt` gained winding caverns. The 19 old pieces,
  `open_to_sky` and its code are gone. The assets were drawn by an offline generator (not in the repo).
- **Desert biomes have a river `wall_block`**, so canyon and river walls are cut in their own sandstone or granite.
- **Checked:** 110 sites planned, 109 with a full gorge and about a third fed by a real river (the odd one is in Open
  findings). Seen in the game: three canyons on TerraArcana, with the fall, village, bridges, walkways, a camp, the gate
  and cave rooms. **Not seen:** the vault behind the gate, a fight in one, `Crypt` with its caverns, other planets.
- **Benchmark:** generation and meshing checksums are unchanged.

## Recent work (234, building styles and canyons)

- **Architecture gating** (owner's model, `docs/World.md`): a construct lists the `architectures` it occurs in and a
  site draws only those listing its own (or none). Cottage, Longhouse, Townhouse, Tavern and the tudor Overpass are
  Tudor and Highland; Chapel, Farm, Smithy, Watchtower, Well and Windmill are Tudor, Fachwerk and Highland; the
  fachwerk buildings Fachwerk; the desert ones Desert; forts, roads and dungeons list none. The `roles` map and the
  `desert_*` tags are gone. Made without the owner's word, and told: the seven desert versions (Chapel, Farm, Overpass,
  Smithy, Watchtower, Well, Windmill).
- **Slots:** every plain block lies in one and all four architectures fill all 44. Left bare on purpose: air, water,
  lava, ores, and blocks wearing grass or moss.
- **Parts laid by chance:** a part's `chance`, any construct may use it, editable in the Construct Editor's Properties.
- **Found on the walk and fixed:** villages without their inn or smithy (leading roles are now fitted before houses);
  canyon walls standing up out of the ground and canyons cut through lakes; half blocks of ground left hanging over
  canyons, cleared footprints, road shoulders and quarry pits; the texture of every two-sided wall and roof facing east
  or west smeared into lines (`TiledSampling.glsl` read the wrong plane; `BlockBufferSystem` and its UBO are gone);
  walls built inside out beside stairwells and in the chapel, and an open strip around the chapel between its storeys
  (`ConstructDrawingBranch`); 66 drawn windows that never showed, being drawn across two blocks.
- **Benchmark:** the shapes are unchanged: its corpus holds no buildings or canyons, so
  it does not cover them. Places with either generate differently, on purpose.
- **Seen in the game:** villages in all four styles, a desert bridge, a river.

## Recent work (234, characters)

- **New man and woman** on one rig with every finger jointed, mirrored to the last digit; average people by default,
  heroic by the sliders (92 of them, 14 for the nose alone). The body is modelled smooth, without anatomy: the owner
  wants none in the release. The few adult overlay images of earlier deliveries are unchanged and sit behind
  `EntitySetting.APPEARANCE_ADULT_LAYERS_SHOWN`, off.
- **Look:** flat colors, two light tones, drawn eyes. Tattoos, freckles, blemishes, blush, makeup, face, hand and
  muscle lines and beards are images laid over any skin tone.
- **Hair:** 18 styles of strand cards for either body; the long ones hang and swing on springs, resting on the
  shoulders. Gravity acts on a spring only by how far the body leans from the way its hair was modelled.
- **Hats decide the hair** (`feature_swaps`, `docs/CharacterEditorPipeline.md`): each hat names what each style becomes
  beneath it. Hairbands have a slot of their own, which helms take too.
- **Clothes from the start:** a new character wears its template's `outfit`, starts in daylight and somewhere people
  could live, and the creator shows it dressed.
- **Hands close** round what they hold and make fists to fight; five punches and five fist guards. Every humanoid clip
  was redone on the new body.
- **Known, small:** the back of Spiky reads like petals and the Mohawk is large behind; the braid kinks under a coif;
  Pixie shows a gap at one side; a staff is held in one hand.

## Recent work (233, snow and temperature)

- **Snow** (`docs/Snow.md`) is worked out from place, height, season and the last week's weather, never simulated or
  saved. Lasting snow in the arctic, on high peaks and at the poles of Mars and Pluto. Prints, trenches and shovelled
  clearings live in a texture the ground shader sinks to and are **not saved**.
- **Snow shovel, snowballs, Snow blocks that melt** by the warmth where they stand.
- **Temperature:** biomes have their own warmth, air cools with height, full sun adds 15 degrees and any shade takes it
  away. Players bear 2 to 52 degrees undressed, more in clothes with `warmth` and `cooling`. Frost, sweat and flame
  screens; the owner approved their look.
- **Changed for everything:** the sky's light falls slower than the sun's, so shade under a low sun is lighter.
- **Seen in the game:** digging and its piece, picking up and throwing, melting in the desert, both screens, the arctic
  at midsummer, a Mars pole by day, stress in sun against shade. **Not seen:** the puff where a snowball lands, Pluto's
  snow, a residents' town in deep snow, clothes changing the stress by eye.
- **Benchmark base** moved to generation `ec323de7f4e1d7e5` (new blocks and biome fields shift the ids it hashes),
  meshing `eec6086b2a62cf91` until 234 (faces open to the sky are marked for snow). Meshing a chunk takes about 17.4 ms
  against 16.7 before; a flight's median frame is 683.7 ms against 685.0, with no collections (both on one machine
  under the same load).
- **Technique:** depth on terrain is raised in the tessellation stages and prints sink it, as Rise of the Tomb Raider's
  deformable snow does; working the depth out from a climate instead of saving it is this engine's own choice.

## Recent work (234, tools and weapons)

- **Swords, daggers, hatchets, battle axes, pickaxes, shovels, staffs and shields are built from parts** with smooth
  models and real metals, leathers and woods; the owner approved the designs ("Beautiful. Think we are calling that
  good."). Each one found has its own mix, and rarer tiers open finer parts. Code and format: `docs/ItemPipeline.md`;
  editing: `docs/EditorAssets.md`. New kinds and parts are data (`assets/itempatterns/`, `assets/mesh/items/parts/`).
- **Hands:** the pattern's `grip` meets the race's hand anchor with +Z along the handle and an edge toward −X. The off
  hand's anchor must be the main hand's turned half way about the handle, or a one-sided edge points up the arm.
- **Seen in the game:** every kind in both hands, on the ground, one of several lifted, in a pack and in the inventory;
  a look through a save and back; patterns, parts and paint open in the editor. **Not seen:** a being's own weapons in
  a village, a weapon laid on a ship. Weapons and tools have no placement ghost, as before.
- **Saves keep what a character has become:** gear's level, tier, condition and bonuses, and the character's level,
  points, attributes, trades, skills, morality, deeds and professions (`ProgressionArpgBranch`). Checked through a real
  save and load; a character saved before this is refused. Professions granted by the
  world have a flag nothing sets yet: when something does, keep it there too.
- **Reshaping a part:** a blade widened in the Mesh tab, saved, and seen on the sword in the game. With two character
  tabs open the wrong one took Grab, Rotate and Scale and got stuck; `CharacterEditorModeSystem.isWorkedIn` stops it.
- **Repaired on the way:** the mesh tabs refused every model on the item rig since races gained a `species`.

## Recent work (233, editor tools, first half)

- View controls, sculpt brushes (Clay, Grab, Mask), weight heat colors, element picking, Loop Cut, Inset, Bevel, Edge
  Slide, Bridge, typed transforms, and keyboard bone editing with Mirror. Keys are data in
  `shortcuts/CharacterEditor.arpg` and `shortcuts/Tools.arpg`. Meshes can hold hand-set normals (`authored_normals`)
  and name the part each face belongs to (`stamps`, `quad_stamps`); nothing writes parts yet.
- The code guides and the owner's guide (`docs/EditorControls.docx`) for both halves came with the second half.

## Recent work (234, editor tools, second half)

- **A body is made of stamps.** Every face names its part; Body Parts (Tools tab of Mesh and Sculpt) cuts parts into
  stamps and puts stamps back. Aim a stamp at the same part to swap it, or where it is missing to fill the gap. The
  twelve
  Humanoid stamps are cut from the new bodies: save the parts again whenever a body, its rig or its clips change.
- **Animation:** `G` `R` `S` posing with axes and typed numbers, whole-pose key, copy, paste and mirror, ghosts and the
  motion path, stepping between keys.
- **Painting and images:** Ctrl erases, Shift lays a line, Alt picks a colour. **UV Editor:** the whole part shows when
  nothing is selected; `G` `R` `S`. **Hair:** drawing with nothing open starts a groom.
- **World:** placements undo and redo, the selection box works on the globe, Follow and the planners' values are in
  Properties, a position off the world is refused (it crashed).
- **Everywhere:** the last thing a tool said shows whole in the hint bar, typed values replace the old one, a click that
  closes a dialog stays out of the canvas, mouse movement no longer gets lost on a slow frame, panel text no longer
  blinks when a panel refreshes.
- **Seen working in the running editor:** head, arm and torso swaps with undo, saving all parts and updating the body
  from
  them (nothing changes), posing and keying, painting, UV and hair gestures, a new image, placing, turning, deleting and
  undoing in the world. **Not tried by hand:** Shift and Ctrl with the middle button, picking in the flat view, bridging
  loops of different counts, Alt clearing a bone's position or scale, laying a missing part on a cut body.
- **Known and small:** a crowded hint bar runs past its end; the Stamps panel shows one row in a very small dock; the
  Biome Planner's and Ship Viewer's few buttons are still inside their windows; a stamp's mesh reads as raw data in
  Properties; image layers have no blend modes.

## Recent work (234, planets in the editor)

- **Picking a planet no longer crashes.** The map asked for thousands of pictures at once for every planet but
  TerraArcana and ran out of memory (`docs/MapPipeline.md`, Traps). All nine open, in the menu and in a game.
- **No more false red marks** in the Hierarchy: the checker did not know the blocks the game builds from two-sided
  kinds, such as "White Plaster Wall Lined Oak Planks" (`pairs` in a schema, `docs/ARPG.md`). It also refused to save
  the buildings using them.
- **World Map:** opens the planet being played on by itself, follows the player from planet to planet, and zooms out to
  the star system with names, paths and the player; a click on a planet there opens it (`docs/EditorWorld.md`).
- **Globes turn by the ground:** a drag keeps the point pressed under the pointer, the wheel closes on the pointer.
- **Seen in the running editor:** all of it, on TerraArcana, Mars, Jupiter, Saturn and Neptune. A player out in space
  was tried with a stand-in place, not a ship flown there by hand.

## Recent work (233, village fixes)

- A street whose two ends fall in the same routing cell is laid straight (`RoadRouteBranch`); it looped until memory
  ran out.
- A belonging inserted into a home's list no longer leaves the last one marked as held (`NpcLedgerStruct`); it crashed
  the game near towns and left homes without some of their furniture.
- A foundation fills only columns that reach the building's ground layer (`ConstructStampBranch`), so stone no longer
  walls houses in up to their eaves or fills overpasses. Village chunks generate differently, on purpose.

## Recent work (233, the universe)

- **A universe of planets** (`docs/UniversePipeline.md`): `universes/D14Delta.arpg` holds the star, the one scale for
  every size and distance and the comets; `planets/` holds the solar system, TerraArcana in Earth's place, Pluto and
  its moons. Atoms make particles, particles make atmospheres, a species says what it breathes and bears. Code still
  says "world" for a planet.
- **Maps** are six square faces a planet of any side up to 32768, read in the background, kept only while wanted; a
  small overview stands for the rest. The editor's world tools show the planet picked in the Hierarchy, none by
  default.
- **One clock** a computer (`Saves/Universe.arpg`); each planet has its own seasons. Day and year length are shared.
- **Flight between planets:** `docs/Vehicle.md`, 5a; the star drive of then is gone. Flown from TerraArcana to Mars and
  landed, and back. The change of ground took 4 ms on the last crossing, because out in space the old planet's chunks
  and far hills are already let go a few a frame.
- **Benchmark base** moved, for the planets alone, to generation `0828887542e70e93`, meshing `8063acd09669ad1c`: new
  blocks and biomes shift the ids the checksum hashes. Hashed by block and biome name, the corpus is identical to
  232's, at the same speed.
- **Not yet seen on screen:** the comets and meteor showers, and most planets by daylight. Mars and Jupiter were
  walked. Colors of the others may want the owner's eye.
- **Offered to the owner, not decided:** native rocks and soils for the rocky planets (only Metallic Hydrogen and
  Superionic Ice are new), native plants and creatures, moons to land on, saving vehicles (a ship left behind is gone
  when the game closes), longer days on other planets, naming the planet ahead of a ship.

## Recent work (231 and 232)

- **Two-sided blocks:** sided kinds in `blocks/TerraArcanaBlocks.arpg` (`outside`, `inside`, `faces`) expand to one
  `CARDINAL` block per pairing, named `<outside> <Kind> Lined <inside>`; placement orients them; chunk edits save
  orientation.
- **Drawn constructs:** one-octant walls facing open ground, partitions, roofs facing downslope, floors a whole block
  thick (`CONSTRUCT_DRAWING_FLOOR_OCTANTS`), stairs three octants wide. Doors 1.5 by 2.5 blocks; ships use the cabin
  door. Bodies snapped to sixteenths, a human 9/16 by 5/16.
- **Layouts** are steps of `LayoutPart`s, one branch each behind `SettlementStep`: Hamlet, Roadside, Village
  (hillside), Ringed, Waterside, Town, Crypt, CanyonTrial.
- **Paths:** roads routed by `RoadRouteBranch` (bare-land samples only), arched bridges, cut and fill limits;
  rivers' meanders grown by `RiverMeanderUtility`; `PathLineUtility` shared by both.
- **Buildings** redrawn and new, written by an offline generator in the scratchpad (not in the repo): cottage,
  longhouse, townhouse, tavern, watchtower, farm, smithy, chapel, Fachwerk house, burgher's house and inn, cabin, and
  the desert house, courtyard house and tavern. Highland and Desert architectures. Canyon trial passages,
  gate, village, camps and dens in `constructs/canyon/`.

## Next

Nothing of crafting is left to build: all six steps of the approved plan are in (`docs/Crafting.md`).

## Standing decisions

These came out of the cleanup and still hold; the rules themselves are in `CLAUDE.md` and the three always-loaded
files.

- **Testing (owner's decision).** Test what the change needs, never nothing: compile, launch the game and the editor
  once, and run the benchmark before and after where a hot path changed. Keep testing to a minimum otherwise.
- **Bake, but compute terrain (owner's decision).** Noise an image holds without losing quality is baked and read;
  the shape of the terrain, caves and veins is computed from each world's seed. A bake may change generated output;
  that delivery says so and its checksums become the base.
- **Benchmark** (`docs/Build.md`, Benchmark): generation and meshing checksums must not change unless the delivery
  says why. Last flight: 335.8 ms median per frame (cloud container, software rendering, so only allocation and
  collections compare across machines).
- **Kinds are data, formulas are code (owner's decision).** Layout parts, site rules, roof kinds, the two ways a piece
  is carried and the shading models stay code because each is its own formula; everything that only varies by value
  is data.
- **Buildings are drawings** in thin two-sided parts; forts, the well, the windmill and overpasses stay layered.
- **The layout planner keeps its row tables** (`LayoutPlannerNode`, `LayoutPlannerParameter`, `LayoutPlannerRole`):
  they list the format's fields, not content kinds. A schema the planner reads would let a new field appear without
  code; not taken.

## Open findings

- **A canyon site with no room** (409101, 59784 on TerraArcana, 1 of 110) grows nothing; the map still marks it.
- **Generation hot spots:** vein richness reads (`WorldGenerationManager.sampleVeinRichness`), probable patch coverage
  (`BiomeFieldUtility.computeScatterCoverage`; a per-thread patch cache is the next step), the cave and vein lattice
  noise (the C kernels' vector noise, a kernel batch of its own), and meshing's sub-cell and vertex colour reads (a
  per-build vertex colour cache).
- **Load-time garbage left:** ARPG file reads, image decoding, river network arrays, the block storage pool's first
  fills.
- **Streaming:** only textures stream. Sounds load on request; the first sound placed in the world at a distance
  brings in distance tiers (the `TextureStreamBranch` pattern).
- **Retained draws:** every static draw uses the retained path; moving things stay per frame. New static draws join
  it.

## Traps learned

- One loader's `awake()` can run before another's files are read. Whatever a builder names must be requested, never only
  looked up with a `has` check.
- A grid's globe chart is stale from the moment its player is set down elsewhere until the next frame; positions are
  canonical until then (`GridInstance.resolveFrame`).
- Sub-voxel models refuse overlapping boxes; check every new model.
- Drawing cells must be non-negative (generated buildings are shifted one block); roof `cells` are an int32 buffer.
- Furniture in drawings is placed by its corner octant; keep a furnishing table's pieces the same footprint.
- `sampleSurface` lays rivers over the land and can plan rivers; routing and other bulk sampling use `sampleLand`.
- `git rm` stages; never stage. Undo with `git reset -q -- <path>`.
- The development `time month` command moves the calendar on by that many months; it does not set the month.
- A block of snow is checked for melting every 16 seconds at 60 frames a second, so a slow test machine seems to stall.
- `SyntaxLint` does not check line length; keep every line within 120 columns by hand.

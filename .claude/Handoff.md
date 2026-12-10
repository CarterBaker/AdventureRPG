# Handoff — Talk, NPC Life and the World Systems

The owner's design notes for talk, the editor's AI tools and the living world (`AI_Discussion_Editor.rtf`), staged
over several deliveries. Read this first in the session that picks the work up, then `.claude/docs/Dialogue.md` and
`.claude/docs/DialoguePipeline.md`. Strike a stage from this file in the delivery that finishes it, and delete the
file once every stage is done. `.claude/CLAUDE.md` still applies in full.

---

## Done (delivery 209, TalkBoard)

- **Talk board.** One wooden board, two papers: the being's line on top, the player's below, each under its speaker's
  name, nothing earlier shown (the exchange keeps the last turn under the hood).
- **Speech bubbles.** Comic bubbles over residents' heads for greetings, cries when struck and chats between residents.
- **Residents talk to each other** through the same turns as the player (branchless), on topics they know.
- **Eavesdropping.** Facing a chatting resident opens the board on their chat; typing breaks in. A chatting resident
  may catch a player listening (`overheard`, or `overheard_private` on a `private` topic: `smuggling`, `romance`) and
  reply by its traits and regard: shrugging, annoyed, hushing and leaving, denying, cursing, or attacking.
- **Event intents** (`noticed`, `chat`, `overheard`, `overheard_private`, `struck`) and `DialogueManager.react`: the
  base every later "NPC reacts to something" feature (crime witnessed, a gift, a guard's challenge) builds on.

Not yet seen in the running game: the delivery was checked by compiling and by booting the trainer on the new
content. First thing next session: ask the owner how the board, bubbles and chats look and play.

---

## Stage 2 — Quick replies (console-friendly talk)

The owner's notes: a settings page holding dozens to hundreds of default lines "for any occasion"; on the talk
board's lower paper the player moves (UI button or arrow keys) to a list of lines offered for what was just said,
regard and so on; picking one is exactly the same as typing it; then back to the normal board.

- Content: a `QuickReplies` array type (`quickreplies/`, schema, Loader/Builder): each line's text, the intents and
  topics it suits (by name), a `when` (the existing condition), and a stable key. Ship a large starter set.
- Settings page in the game's Settings menu: the player edits, disables and adds lines (saved through `SaveManager`
  in the player's settings, never a file of its own).
- Offering: rank lines by the last heard turn's intent and topic, the being's regard and relation; show the top N on
  the lower paper; arrows or a button flip between typing and the list. Picking sends the text through `say()`.
- Ask the owner: how many offered at once; whether the list replaces the typing paper or slides over it; gamepad
  buttons for it.

## Stage 3 — Editor AI trainer tabs

- **Conversations tab** (the owner's "palette tab lists all conversations by topic"): lessons and logged talks grouped
  by topic in the Palette tab; one picked lists the turns, including rejected replies and the verdict on each, in the
  Properties tab. Needs lessons to record the event intent and topic (see the trap in DialoguePipeline.md).
- **Live trainer tab**: generates a place and an NPC the way the game spawns them (merchant on a cart, villager in the
  square, king, beggar in an alley, bandit in its hole); New in the File menu regenerates. The board is the editor's
  version: type, the being answers, then Accept (and answer again) or Reject with a verdict (nonsense, off topic...).
- **Tags in the trainer.** The Palette lists the dictionary's tags (meaning classes such as `violence`, `romance`,
  `item`, `weapon`, `body`, and parts of speech such as `verb`, `noun`); one clicked writes `{violence}` into the line,
  understood as "any word carrying that tag", so one lesson covers every word of the class. On Send, every typed word
  that carries a tag is offered, word by word, for swapping into its tag. Implementation: a `{tag}` token raises only
  that tag's feature (the same feature a tagged word raises in `DialogueUnderstandBranch.raiseWord`), so live play and
  lessons stay on one feature path.
- Ask the owner: which tags to add first (the dictionary has 69; `body` and `threat` do not exist yet).

## Stage 4 — NPC identity and lifetimes

- Everything that makes a person: personality traits (exist), profession (exists), birthday, age, gender (exists),
  looks (exist), family. Derived from the spawn's identity, noise and the calendar, never saved, so the same world
  always holds the same people: age from birth day and the clock; death when age passes a drawn lifespan; the spot
  refilled by a child of a resident (inheriting looks and traits by draw) or a newcomer, decided by noise per
  generation.
- Nicknames for the player: chosen by regard and relation (friend's nickname, a spouse's "honey"), stored per being
  in its disposition; changeable when the player asks (a `rename_me` intent with the name as its subject).
- Ask the owner: lifespan per race; how fast a game year passes; whether children of the player's spouse are the
  player's.

## Stage 5 — Quests (a framework, not scripts)

- Quest templates as content (find a lost object, repair a house, deliver, escort, drive off a beast), each with
  slots filled from the world at the moment (the giver, an item, a place, a target), conditions and rewards.
- A resident has a chance to offer one when talked to (an `offer_quest` reply action), by its profession and
  troubles; NPCs can take quests from each other the same way (branchless).

## Stage 6 — Crime, guards and jail

- Crime records per being: trespass (entering a home uninvited, judged by the owner's personality and fear),
  harassment (talk the occupant finds creepy: a reply that asks the player to leave, then `call_guards`), assault,
  theft, property damage (owned and public property: every spawned resident owns its home and goods), contraband
  (illegal items per territory), forbidden races in a territory.
- Witnesses: residents who see a crime react through event intents (`witnessed_crime`) and may call the guards.
- Guards: arrest, escort to jail; the player breaks out, talks their way out, or serves the sentence (a game day is
  over an hour in real time; the sentence scales). NPCs commit and are punished for crimes the same way.

## Stage 7 — Affinity in depth

- Regard from looks, profession, faction apparel, race, and how the player treated those the being loves or likes
  (regard flows along relations, as overhearing already does).

## Stage 8 — Factions and territories

- Factions with noted apparel; wearing a hostile faction's apparel in a town may get the player attacked.
- Territories: areas grouped at world start, each with one king and the lords who bow to him. A Territories layer in
  the World Editor whose Palette lists territories instead of biomes, painted like biomes.
- Skirmishes shift borders as the game runs; kingdoms rise and fall. A player who takes a king's place rules the
  territory and leads armies. All reachable through talk (a `usurp`, `swear_fealty`, `declare_war` family of intents).

## Stage 9 — Economy

- Prices from supply and demand per settlement; shops a player opens (a bakery) draw customers who come in, haggle
  through talk and buy; vagrants wander in to be fed or thrown out. Residents trade with each other the same way.

---

## Standing decisions

- **Tags are both meaning classes and parts of speech.** The dictionary already tags every word with both (`kick` is a
  `verb` and `violence`), and every tag of a word is already a feature the understanding model weighs, so a tag
  written in the trainer generalises across all its words. What a sentence means (threat or advance) comes from the
  intent model weighing all its words together and from the topic, not from one tag.
- **Every NPC behaviour goes through the same turns as the player** (`converse`, `react`, `NpcManager.act`), never a
  scripted path of its own.

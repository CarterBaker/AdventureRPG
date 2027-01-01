# Dialogue Pipeline — Instructions for Claude

The generative dialogue pipeline. The design and every rule are in `.claude/docs/Dialogue.md`. This file says where
things live, which method owns each operation, and the traps. `.claude/CLAUDE.md` still applies in full.

---

## Layout

- **`DialoguePipeline`** (`application/bootstrap/dialoguepipeline/`) is registered in `ApplicationBootstrapAssembly`
  after `ProgressionPipeline` (conditions name professions) and `LanguagePipeline` (its model speaks for a being) and
  before `EntityPipeline` (NPCs name traits). It creates, in order: `MoodManager`, `TraitManager`, `RelationManager`,
  `WordManager`, `PhraseManager`, `TopicManager`, `ReplyManager`, `IntentManager`, `QuickReplyManager`,
  `DialogueManager`, `VerdictManager`, `ScenarioManager`.
- **Registries.** Each is a standard Manager/Loader/Builder plus Handle/Data (`x/` and `xmanager/`), array layout,
  loaded in `awake()` with `requestAll()`. Every Data carries `seed`, the 32-bit hash of its name.
  - `WordManager` also owns the form index (`findWordID`: exact, then one letter off), the tag index
    (`getTagIDFromTagName`, `getWordIDsFromTagID`, `getTagSeed`, `getTagName`, `getTagIDCount`).
  - `TopicManager` maps a word to the topic it raises (`getTopicIDFromWordID`).
  - `IntentManager` caches `getConfusedIntentID()`.
  - `TraitManager.areOpposed`.
  - `QuickReplyManager` also owns the lines as the settings leave them (`getLines`, `QuickReplyLineStruct` in
    `quickreply/`, rebuilt by `applySettings`), the occasions in page order (`getOccasions`) and the only edits
    (`turnLine`, `rewordLine`, `addLine`, `restoreLines`).
- **`dialogue/`** (the records a talk is made of; `util/` holds utilities only):

| Class | Owns |
|---|---|
| `DialogueProfileStruct` | The being a turn is held on: name, title, profession, traits, mood levels, affinity, morality, relation |
| `DialogueExchangeInstance` | One talk: profile, heard, said, and everything the last turn worked out; its own roll stream. Made by `DialogueManager.createExchange` |
| `DialogueConditionStruct` | A `when`: `matches()` for words and lines, `permits()` (adds the wordless rule) for replies and topics |
| `DialogueLineStruct` | One line cut into segments, its key, weight and condition |
| `DialogueLeanStruct` | A reply's authored leans, `resolve(profile, tone)` |
| `DialogueWeightStruct` | One model: a flat table, `score` and `shift` |
| `DialogueResolverStruct` | The managers names resolve against, for the parsers |
| `DialogueOfferStruct` | The quick replies offered, best first, their words filled in; `consider` keeps the best |
| `DialogueMatterStruct`, `DialogueMatter` | The business between the two this turn (a bill, an offer, a shut shop) and the words its values are said with, written before every turn by `NpcManager.brief()` |
| `DialogueAction`, `DialogueSegment`, `DialogueTopicState`, `DialogueValue`, `DialogueVoice` | The enums a reply's action, a line's pieces, a topic's standing, a value in angle brackets and how much of a reply the language model words are read as |

- **`util/`:**

| Class | Owns |
|---|---|
| `DialogueArpgUtility` | `parseCondition`, `parseLines` (the one place a line is cut), `parseStrings` |
| `DialogueFeatureUtility` | `hashName`, `mix` (the one way a feature is named) |
| `DialogueMathUtility` | `softmax`, `pick`, `findHighest` |
| `DialogueTextUtility` | `polish`, word walking and hashing, `readValue` / `namesValue` (a value in angle brackets) |

- **`dialoguemanager/`:** `DialogueManager` is the only public entry point; its branches are package-private.

| Branch | Owns |
|---|---|
| `DialogueUnderstandBranch` | `read` (features, tone, topic), `weigh` (intent shares), `hear` |
| `DialogueRespondBranch` | The intent landing, `weigh` (candidates, features, shares), the draw, the reply landing |
| `DialogueWordingBranch` | `word`, line and word draws, `raiseFeatures` |
| `DialogueLearnBranch` | `train` (all three from nothing), `learn` (one lesson), `record` |
| `DialogueBeingBranch` | `dispose`, `relate`, `read` (entity to profile, moods settled), `write` (profile back) |
| `DialogueOfferBranch` | `offer`: the quick replies weighed against the exchange, values filled through `DialogueWordingBranch.appendValue` |
| `DialogueVoiceBranch` | The language model lent to a talk: `open` (the card), `listen` / `collect` (the intent heard), `speak` / `followSpeech` (the brief, the words, `holdsFacts`), the talks kept for reuse |

  `DialogueLoader`/`DialogueBuilder` load the lessons; `LessonStruct` (`lesson/`) writes itself with `toArpg()`.
- **Per being:** `entitypipeline/progression/DispositionHandle` (name, traits, moods and their settle time,
  relations and bonds, the names it was asked to call others by, and the identities of those who gave it their own
  name) and `LifeHandle` (birth and death day, the
  tenure of its line, parent), both reset in `ProgressionManager.resetBeing`.
- **NPCs:** `NpcData` carries `traitIDs`, `traitPoolIDs`, `traitDraws`, `bonds` (`NpcBondStruct`: npc, relation,
  `blocks` between homes, `chance` per pair). `NpcLifeBranch.trace` works out a spot's holder now (`NpcLineageStruct`:
  identity, life, gender, colors, shape offsets, traits drawn through `DialogueManager.drawTraits`) from the spot's
  tenure grid (`resolveTenure`, `resolveTenureStart`, `resolveTenureDays`, `resolveLookback`) and `resolveHolder` the
  identity alone; `NpcManager.raise` gives the entity that holder's identity, gender and life and calls
  `disposeBeing`; `spawnResident` bonds the newcomer with every resident through `NpcPerceptionBranch.bond`. Residents
  are packed component arrays in one `NpcTableStruct` (`npc/`, `NpcManager.getResidents()`), a slot to each, read and
  written by slot (`talker`, `frightened`, `chat`, role, ...); outside the pipeline a resident is its slot, found from
  its body with `NpcManager.findResident` (`NONE` for none). A slot is the resident's while it lives and is reused
  after, so hold the body beside a slot kept across frames and check `findResident(body) == slot`, as `DialogueBranch`
  does. Places: `NpcPlaceBranch` knows every place people live at from the settlement plans (`NpcPlaceTableStruct`,
  packed, an index to each); `NpcHouseholdBranch` works out each home's tenures (`NpcTenureStruct`, `resolveTenure`
  dates only, `resolveDescribedTenure` with every lineage, kept in an LRU cache of `NPC_TENURE_CACHE_MAX`) and reads
  backstories; `NpcStayBranch` works out the stay a day falls in for one who left home (`NpcStayStruct`, kept on its
  lineage until a day past it, over `LivingManager`'s livings, `entitypipeline/livingmanager/`, each `LivingPlace`
  naming its `NpcPlaceKind`); `NpcRoamBranch` answers who roams the world where and when (`collect` into an
  `NpcRoamStruct`, `resolvePosition`, `roam`, `isGone`; a roamer's living, stream, starting point and span end on
  `NpcTableStruct`'s Roam arrays, `isRoaming`); `NpcTripBranch` answers who is away from home on a trip (`visit` lays
  trips over a gathered place, `collectTravellers` who is on the road by a player, `resolvePost` where, `isReady`
  whether a place's visitors are known, all over an `NpcCrossingStruct` a town and period) on the routes
  `NpcRouteBranch` lays on the thread pipeline; `NpcMendBranch` answers who mends a town's buildings on a day, from
  the record of what broke (an `NpcMendLedgerStruct` a town and day, an `NpcMendJobStruct` a hand; `isReady` holds a
  day's stations back until it is gathered); `NpcFrameBranch` carries points between the planned ground and a chunk's
  frame, and measures between planned points; `gatherPlace` (from `NpcManager.spawnPlace` and `renewPlace`) gives an
  `NpcHouseholdStruct` of `NpcLineageStruct`s, all through `NpcLifeBranch`'s draws (`draw`, `drawBeing`, `describe`
  with both parents' identities and the parents it inherits from). The place's `WorldSpawnStruct` (`isHome`) keeps the
  construct, its architecture, its turns and anchor, recorded by `ConstructStampBranch.house` for every construct
  `isLivedIn`. Possessions: `PossessionManager` (`entitypipeline/possessionmanager/`, registered before
  `ActivityManager`, which resolves `uses` tags through its `registerTagName`; `isKept` tells
  `ConstructStampBranch.furnish` which tables a home leaves to its household) and `NpcPossessionBranch`, each home's
  ledger an `NpcLedgerStruct` (`npc/`, packed, kept per place for one tenure, its standing items, holders and seats
  beside the derived entries); a resident's held thing is `NpcTableStruct.getHeldEntry`.
- **Events:** `IntentData.isEvent`; `IntentManager` caches the five event intents' IDs and `getEventIntentIDs()`,
  which `DialogueUnderstandBranch.weigh` shuts out; `DialogueUnderstandBranch.sense` is step 1 of a `react` turn.
  `TopicData.isPrivate` (the field is `secret`: `private` is a keyword).
- **Residents speaking:** `entitypipeline/npcmanager/NpcChatBranch` (chats, `NpcChatStruct` in `npc/`, pointed at by
  `NpcTableStruct.getChat`), `NpcSpeechBranch` (barks and the speech slots, `NpcSpeechStruct`), both advanced at the end
  of `NpcManager.update`; `NpcPerceptionBranch.findPlayer` finds the player a resident greets or catches listening.
- **In game:** `menupipeline/menueventsmanager/menus/dialogue/DialogueBranch` (the board, listening in, breaking in, the
  quick reply columns and their flip), `menus/settings/SettingsQuickReplyBranch` (the Talk tab, which hands itself to
  `SettingsMenuBranch` as it wakes), `menupipeline/textentry/TextEntryInstance` (the line being typed and its caret, in
  both), `entitypipeline/npcmanager/SpeechBubbleSystem` (bubbles) and `assets/menus/Dialogue.arpg` (`Talk`, `Bubble`;
  their words are labels of three lines, `MenuPipeline.md`); sprites under `sprites/menus/dialogue/`.
- **Trainer:** `engine/root/TrainerEngine`, `application/runtime/trainer/TrainerContext` (creates the talk system and
  forwards it the console), `dialoguemanager/TrainerTalkSystem`, `lwjgl3/Lwjgl3LauncherTrainer`, the `trainer` task in
  `lwjgl3/build.gradle`.
- **Dialogue Trainer (editor):** `editor/bootstrap/dialoguetrainerpipeline/` (`DialogueTrainerManager` with
  `DialogueTrainerConversationBranch`, the talks gathered from the lessons, and `DialogueTrainerTagBranch`, the words
  asked about and the line composed; `dialoguetrainer/` holds the conversation, turn, answer and question structs),
  `dialoguetrainermanager/` (`DialogueTrainerPanelSystem`, and `DevDialogueTrainerSystem`, the go-between in the
  Preview), the tab's context `editor/runtime/dialoguetrainer/DialogueTrainerContext`,
  `editormenupipeline/editormenueventsmanager/menus/DialogueTrainerBranch`, `assets/menus/editor/DialogueTrainer.arpg`
  and the icons under `sprites/menus/dialoguetrainer/`. Its constants, its window's included, are
  `DialogueTrainerSetting` beside its pipeline (`EditorToolsPipeline.md`).

---

## Single call sites

| Operation | Method |
|---|---|
| A turn on a profile (trainer, tests) | `DialogueManager.converse(exchange)` |
| A turn with a living being | `DialogueManager.converse(exchange, listener, speaker)` |
| A turn on an event (bark, chat opening, overhearing) | `DialogueManager.react(exchange, listener, speaker, intentID, topicID)` |
| A topic a being knows, drawn | `DialogueManager.drawTopic(exchange, listener, speaker)` |
| The quick replies a speaker may say next | `DialogueManager.offer(exchange, listener, speaker, offer)` |
| A quick reply edited (settings) | `QuickReplyManager.turnLine` / `rewordLine` / `addLine` / `restoreLines` |
| A reply's action carried out | `NpcManager.act(resident, other, action)` (true when the talk ends) |
| A chat broken off | `NpcManager.endChat(chat)`; a resident leaving the world ends its own |
| A line over a being's head | `NpcSpeechBranch.say`; read through `NpcManager.getSpeeches()` |
| A line typed with a caret | `TextEntryInstance.type` / `edit`, shown with `ElementInstance.setCaret` |
| A talk the language model speaks in | `DialogueManager.openVoice` / `closeVoice` (from `DialogueBranch.openMenu` / `closeMenu` only) |
| A turn of it | `listen`, then once `isListening` is false `converse`, then `speak`, then `followSpeech` each frame until it answers false (`DialogueBranch.answer`, `finishAnswer`, `followSpeech`) |
| A talk's exchange | `DialogueManager.createExchange()`, then `exchange.begin(seed)` per talk |
| An answer said in the trainer's words | `DialogueManager.reword(exchange, line)`, only for one the model worded (`isWorded`) |
| A verdict | `DialogueManager.judge(...)`; undo `forgetLesson()`; persist `saveLessons()`; rebuild `retrain()` |
| The last turn answered again | `DialogueManager.answerAgain(exchange, listener, speaker)`; bar a reply `exchange.barReply` |
| A trained talk on the board | `DialogueBranch.beginTrainedTalk`, then `sayPending` / `returnPending`, `acceptAnswer` / `answerAgain`, `typeText` |
| The being a trained talk opens on, and its situation | `NpcManager.chooseResident(entity)`, then `beginSituation` / `endSituation` from `DialogueBranch` only; `PlayerManager.standPlayerBefore` stands the player there |
| A being's nature | `drawTraits` (from `NpcLifeBranch`), `disposeBeing` (from `NpcManager.raise`), `nameBeing` (from `SaveManager`), `relateBeings` |
| Whoever holds a resident's spot now | `NpcLifeBranch.trace` (from `NpcManager.spawnResident` only) |
| Whoever lives at a place now | `NpcHouseholdBranch.gatherPlace` (from `NpcManager.spawnPlace` and `renewPlace` only) |
| A home's tenure, a being's stay | `NpcHouseholdBranch.resolveTenure` / `resolveDescribedTenure`, `NpcStayBranch.resolveStay` (from the day alone) |
| The tenure of a line a day falls in | `NpcLifeBranch.resolveTenure` (start `resolveTenureStart`) |
| Where one from elsewhere was born | `NpcHouseholdBranch.readBackstory` (once, as it is first gathered) |
| What a resident's day has it do in any window | `NpcRoutineBranch.resolveStation` (from `NpcJourneyBranch.enter` and `NpcSpotBranch`'s sharing out only) |
| Where at a place a resident stands, rests or wanders | `NpcSpotBranch.settle` (from `NpcJourneyBranch.settle` only), kept in an `NpcSpotStruct` to a place and slot |
| Who mends which building on a day, and what that has them do | `NpcMendBranch.resolveWork`, `aim` (from `NpcRoutineBranch` only), a day's ledger a town gathered by `advance` (from `NpcManager.update`) |
| A calm resident moved along its day | `NpcJourneyBranch.keep` (from `NpcManager.rest`, and `step` before it is placed) |
| A resident taken off its day by a player's doing | `NpcRoutineBranch.release`; it walks back through `NpcJourneyBranch.keep`, or is stood back by `resync` (from `NpcManager.resync`) |
| A door an NPC goes through | `NpcDoorBranch.open`, shut by `advance` (from `NpcManager.update`) |
| Whether a player sees a resident or a point | `NpcPerceptionBranch.isWatched` / `isWatchedAt` (every coming, going and re-sync) |
| The ground a resident may stand on about a place | `PathfindingManager.collectGround` (from `NpcSpotBranch`; from `NpcJourneyBranch.settle` for who is kept at no place) |
| A draw within a window of game time | `NpcLifeBranch.resolveWindow` and `drawAt` |
| What a home's household keeps | `NpcPossessionBranch.stand` (from `NpcManager.spawnPlace`, `renewPlace` and `standWaiting`), `leave` (from `despawnResidents`) |
| The thing an activity uses | `NpcPossessionBranch.findUsed`, `resolveUse`, `takeUp`; set down only through `putDown` (from `NpcRoutineBranch.release` and `NpcManager.leave` / `fall`) |
| A household's thing taken by a player | `NpcManager.takePossession` (from `ItemBranch.pickUp`), kept through `SaveManager.recordTaken` |
| Furniture stood without a real item yet | `WorldItemPlacementSystem.placeFurniture` (with its loot table) |
| A resident into or out of the table | `NpcTableStruct.add` (from `NpcManager.enter`) / `NpcManager.remove` |
| A being's size, build and growth | `NpcManager.build` and `grow` (drawn by identity, never `getRandomSize`) |
| A resident passing away | `NpcManager.renew` (a spot's holder through `isSucceeded` and `NpcLifeBranch.resolveHolder`; a household's members through `renewPlace`) |
| Who roams near a place on a day | `NpcRoamBranch.collect` (from `NpcManager.renewRoamers` only) |
| Where one who roams stands on a day | `NpcRoamBranch.resolvePosition` (the same way for now and its past), `resolvePost` (the open ground nearest it, for its walk) |
| Who of a home is away, and who visits a place | `NpcTripBranch.visit` (from `NpcHouseholdBranch.gatherPlace` only) |
| Who is on the road near a player | `NpcTripBranch.collectTravellers` (from `NpcManager.renewRoamers` only) |
| A distance or a point between a place and a body | `NpcFrameBranch` (`locate`, `measureBlocks`, `toFrame`, `settleChunk`), never two raw coordinates: past a cube face's edge they differ |
| Where a household's thing stands | `NpcPossessionBranch.layOut`, the whole home at once; `standAgain` puts one back where it stood |
| What a being still remembers of a player | `SaveManager.recallBeing` (`resolveRemembered`, from the day kept); forgotten records dropped by `forgetFaded` as the world is saved |
| What a being calls a speaker | `DialogueBeingBranch.read` (`resolveCalledName`, `DialogueWordingBranch.nickname`); asked names `DialogueManager.callBeing` |
| What a player is shown a being called | `NpcManager.resolveCalled` (a resident) and `DialogueManager.resolveTitle` (by profession alone), never `DispositionHandle.getName` |
| A being giving its name | `DialogueManager.introduceBeing`, from the `introduce` action in `NpcManager.act` only |
| The being the player faces | `PlayerManager.findFacedEntityForWindow` (through `CombatManager.findTarget`) |
| A resident in talk | `NpcManager.beginTalk` / `endTalk`, `confront`, `frighten`, `overhear` |

---

## Settings

`DialogueSetting` beside `DialoguePipeline`, in the shader token list, one label per class in creation order, the
builders the trainer and the content loaders run last. Every key of the mood, trait, relation, word, phrase, topic,
intent, reply, scenario, verdict, lesson and quick reply files is a `<CLASS>_KEY_*` setting. The talk menu's constants
are `MenuSetting`'s (Dialogue labels), the speech bubbles' `EntitySetting`'s and the trainer's `DialogueSetting`'s
(`TRAINER_*`, under Trainer Talk System).

- **Talk.** How a talk is read, answered and worded: the affinity a being's regard is banded at and how far its morality
  and a sentence's tone must lean to count, how sure an intent must be before it is acted on, how deep phrases expand,
  how short a word may be and still be matched one letter off, how long a sentence may be and how many features it and
  a turn may raise, the names the engine reserves (`DIALOGUE_INTENT_*`), the brackets and marks of a line, what a mood
  and a trait default to, how hard kind or harsh words land, how much a repeated wording is marked down, how many
  wordings a reply is tried in, the salts and tries a being's name and traits are drawn from its identity with and the
  chance a child keeps each trait of its parent's, the phrase whose lines are the names a being calls another by and
  the salt one is drawn with, and the tag of the words a name given in talk is taken from when it gives no name the
  dictionary keeps or does not know, once a word that only joins others (the tag of such words) has come before it.
- **Quick replies.** The lines a talk offers its speaker to say instead of typing: how many are offered at once and the
  longest one may run, what a line suited to the occasion and to the topic is worth beside its weight, how far the
  offer is shuffled from one turn to the next, the occasions a line may name besides the intents it follows, the prefix
  of the keys a player's own lines are given, and the salt and shift the shuffle is drawn with.
- **Models.** The three weight tables built at every boot from the content and the lessons: how many feature buckets
  each holds, how fast each learns and how sharply it chooses, how many times the examples are passed over and how many
  steps one new lesson is given at once, the bound no weight passes, the numbers features are hashed with
  (`DIALOGUE_HASH_SHIFT_*`) and the salt of each kind of feature, and the numbers an exchange's rolls are drawn with
  (`DIALOGUE_ROLL_SHIFT_*`, `DIALOGUE_ROLL_OUTPUT_SHIFT`, the xorshift-star stream).

## Structs kept

`DialogueExchangeStruct` became `DialogueExchangeInstance`, made through `DialogueManager.createExchange` (an exchange
is state a talk keeps and changes every turn). The rest stay Structs because the chain cannot hold them: the parse
records inside a reply, topic or line (`DialogueLineStruct`, `DialogueConditionStruct`, `DialogueLeanStruct`), the
model tables the learn branch owns (`DialogueWeightStruct`), the profile a turn is held on and written back from
(`DialogueProfileStruct`), the resolver handed to parsers (`DialogueResolverStruct`), the offer scratch
(`DialogueOfferStruct`), and `LessonStruct` and `QuickReplyLineStruct` (file records).

## Traps

- Answers standing open (`DialogueStandingStruct`) come before every reply of the intent and every other quick line; they
  are brought by the encounters (`EncounterPipeline.md`). `<own>` is the speaker's own name, `<player>` what it is called.
- **The language model never decides.** It names an intent from the list it is given and words a reply already chosen;
  what a reply does is settled the moment it is chosen, before a word is written. Never read a price, a place, a
  promise or an action out of what it wrote.
- **The card and the brief are the training's own words** (`DIALOGUE_CARD_*`, `DIALOGUE_BRIEF_*`, `DIALOGUE_REGARD_*`,
  `EntitySetting.NPC_HOUR_NAMES`, every reply's `description`). Changing how they are laid out makes the model worse
  until it is trained again (`LanguagePipeline.md`).
- **A child is never spoken for by the model,** and `young_refuse` and `stay_with` keep `voice` at `line`.
- **Nothing about a resident is drawn at random.** Its gear and loot (`NpcManager.dress`, `fall`), its bonds
  (`NpcPerceptionBranch.bond`, by home distance and `drawPair`) and its life are drawn by identity (and the world's
  seed for the timeline and bonds). Nothing a resident does is random either: its day (`NpcRoutineBranch`), where it
  wanders, when it chats or greets and with what rolls, when it looks about and when it seeks mending are draws by its
  identity and a window of game time (`NpcLifeBranch.resolveWindow`, `drawAt`). `ThreadLocalRandom` is only for
  combat rolls (owner, 215).
- **On screen a resident does what the formula has (owner, 235, `Population.md`).** Only a player's doing may take it
  off its leg. Never add a check that makes a calm resident do something because of where it happens to be, who else is
  loaded or how long it has been in the world; put it in the station (`NpcRoutineBranch`) as a draw by identity and
  window. A leg depends only on the ground and the furniture, so read neither before they are in: `collectGround` and
  `findWay` answer whether they were, and a leg that came too soon is asked for again, never guessed.
- **A spot belongs to the place, not to the being.** Never pick a column for one resident alone: two would pick the
  same. `NpcSpotBranch` shares a place out to everybody at once, so it waits until everybody who could be there is in
  the world (`NpcManager.isAwaited`); shared out sooner, because nobody was near enough to see, it is marked not whole
  and put right by `NpcJourneyBranch.resync`. Replanned places forget their spots (`NpcSpotBranch.forget`).
- **Nothing is walked from the world's start (owner, 216).** Every answer about a being, a home or a stay is worked
  out from the day asked about: the tenure grid gives the tenure at once, a tenure's facts depend only on its own index
  and the couple of the tenure before (for an heir), and a stay's on the being and its stay's number. Never add a
  loop that steps through time from a fixed start, or a cache whose size grows with the world's age; a new fact about
  a family (a trade, a debt, a horse) is a draw by the member's identity and its tenure or stay, so it is the same on
  every visit and costs the same on any day. Looks and nature pass down at most `NPC_INHERIT_ERA_TENURES` tenures, so
  describing anyone recurses a bounded way.
- **A roamer's way must stay exactly invertible.** `NpcRoamBranch.unwind` undoes `carry` step by step: a uniform
  drift and shears, each sway depending only on the other axis, leaning no more than `NPC_ROAM_SLOPE`. Never add a
  step that cannot be run back in closed form, a sway that leans further (the reach run back would no longer hold
  every point), or a wave that is not whole around the world's wrap (`fitWave`). Land only ever thins roamers
  (`isHabitable`); it never moves them, or the way would stop being invertible.
- **A household is derived, never simulated or stored.** Every member, its mate, children, comings and goings, and
  every stay of one who left, fall out of the place's line, the being's identity, the personality seed and the day.
  Tenures are kept only as a bounded cache of what the formulas gave, let go when the world, its settlement plans or a
  fall change (`NpcHouseholdBranch.forget`). A link between two homes is one look into the other's tenures on that day
  (a backstory's parents, a lodger's home), never a chain through a third: keep it so, or derivation cascades. Never
  draw a household from what is loaded or from `ThreadLocalRandom`. A tenure's struct may be taken up again once it is
  the least recently asked for: never hold one across more than a few hundred other tenures asked about.
- **A possession is derived, never stored.** A home's ledger (`NpcPossessionBranch.walk`) is walked for the tenure a
  day falls in over the days of only the tenures whose people may still live there, and made again once the home
  passes into the next; never save a household's things or cache them beyond the session. A new kind of thing, need
  or use is content (a possession, a furnishing
  table, an activity's `uses` and `use`), never a branch of code keyed to it. Things stand in ledger order, so where
  each stands depends only on what came before it; stand a home only once every chunk its footprint reaches has its
  items (`WorldItemSpaceSystem.isRegionLoaded`), or a thing would be pushed to another spot by a chunk not yet there.
  Only a player's taking is kept (`WorldMemoryInstance.take`), and it is forgotten once the replacement has come.
- **Whatever a resident holds of its household's is set down through `putDown`** before it leaves, falls (or its
  carried items would be dropped as loot), changes activity or does anything else; a ledger let go releases its
  holders first (`clearStanding`).
- **The resident table is swept in place.** `NpcTableStruct.remove` swaps the last live slot into the place removed,
  so loops that remove walk the live slots from the end down, as `NpcManager.update` does.
- **Traces take the world, not its seed.** `NpcLifeBranch.prepare(worldHandle)` (through `trace` and
  `NpcHouseholdBranch.prepare`) salts natures and doings with the personality seed and ends every life on the day the
  world's saves say the being fell (`SaveManager.getFallenDay`). Only `NpcManager.forget` records a fall; only
  `keepBeing` / `recallBeing` keep and lay back a being's regard and called names, and they keep only what concerns
  the characters of the world, with the day kept: what is remembered on return is worked out from the time passed,
  never faded on a tick. Never keep anything beings do among themselves: it is derived.
- **A life is worked out, never stored.** Never save a resident's age, tenure, looks or traits: every one falls out of
  the tenure grid from the identity of the spot's or home's line and the calendar day. A new draw keeps the split:
  who a being is and its family (births, lifespans, marriages, children, handing on, gender, looks) through
  `drawBeing`, its nature and all it does through `draw`, which the universe's personality seed salts. A spot's holder
  of tenure 0 is known by the spot's line.
- **A line is not a place.** `NpcPlaceTableStruct.getLineIdentity` is who holds a place, the same whatever ground the
  settlement is built over; `getIdentity` is the place itself, by its anchor, for what is owned, kept and done there.
  Never draw a family from an anchor, nor keep a thing by a line.
- **`<player>` is what the being calls the speaker,** resolved in `read` before every turn and offer; the speaker's
  own name is only the last fallback. The `nickname` phrase draws by a seed of the two identities, never
  `exchange.roll()`, so naming the speaker never moves a talk's rolls.
- **A name is given by the reply's action, never read out of what was said.** `tell_name` carries `introduce`, and its
  lines must each hold `<name>`. The name shown is the written one, so the model may word the line as it likes.
- **Only a line that gives the name may hold it.** When the written line does not name the being, a wording from the
  model that does is refused (`DialogueVoiceBranch.isFit`), or a shy person's refusal would tell it anyway.
- **A given name never opens a line** of `tell_name`: words are made lower case and the line's first letter upper
  again, so the name reads as an ordinary word there.
- **A naming intent with no name heard falls to `confused`** in `DialogueUnderstandBranch.hear`, so its replies may
  always name `<given>`.

- **Never persist or hash an ID.** Features come from `seed`s and `DialogueFeatureUtility.mix`; lessons hold names.
  A feature built from an ID would train differently on every machine.
- **One feature path.** Live turns and lesson replay must raise identical features. `DialogueLearnBranch` calls the
  same `read`, `weigh` and `raiseFeatures` a live turn runs; never rebuild features anywhere else.
- **The decided profile.** A reply is chosen on, and a lesson records, the profile after the intent landed and before
  the reply did (`exchange.getDecided()`). Conditions and features read that, not the live profile.
- **Event intents carry no lessons yet.** A lesson replays its turn from the heard text, and a `react` turn has none,
  so barks and chat openings are never judged; the Dialogue Trainer judges only lines said to a being. Judging events
  needs the event intent recorded on the lesson and replayed through `sense`.
- **Only a turn with a living being can be answered again.** `converse(exchange, listener, speaker)` keeps the being
  as it stood (`DialogueBeingBranch.keep`) before the turn; `converse(exchange)` keeps nothing, so `answerAgain` refuses
  a profile-only exchange. A turn counts (`countTurn`, which lifts every bar) only in `converse` and `react`, never in
  `answerAgain`, so every answer to one line shares its turn number.
- **A trained talk defers the answer's consequences.** While an answer waits for its verdict nothing is overheard and
  its action is not carried out; `acceptAnswer` does both through `DialogueBranch.settle`, the one place an answer
  stands, trained or not. The pause binding does not close a trained talk.
- **A tag in braces must name a tag.** `{word}` naming no tag the dictionary holds is read as the plain word.
- **A chat holds its residents as talkers.** Each resident's `talker` is the other while they chat; anything that
  takes a resident up (`beginTalk`) breaks the chat, which notices on its next frame.
- **Branch scratch is sized in `awake()`.** `DialogueManager.awake()` builds the weight tables; branch `awake()`s run
  after it, and `DialogueLearnBranch` is created last because its `awake()` trains.
- **Phrases may call each other.** `PhraseBuilder` resolves a called phrase with `registerPhraseName` (no load), and
  `PhraseManager.awake()` catches a name no file declares. Other builders use `getPhraseIDFromPhraseName`.
  Expansion stops at `DIALOGUE_EXPANSION_DEPTH_MAX`.
- **A form belongs to one word, a word raises one topic.** Both are load errors.
- **Wordless content needs a wordless trait in its `when`** at the reply or topic; lines inside need none.
- **Quick replies are offered on the live profile.** `offer` reads the being first, so `exchange.getProfile()` is the
  being as it stands (before any turn as well), never the decided profile a reply was chosen on.
- **The launcher holds no dialogue pipeline.** Nothing the settings menu runs may `get` a dialogue manager directly;
  the Talk tab goes through `SettingsQuickReplyBranch`, created only by the game's `MenuEventsManager`.
- **Every directory must hold a file.** A loader fails on a missing directory, and git keeps no empty one.
  `lessons/Lessons.arpg` ships empty; never ship it again, it is the owner's training.
- **Lessons from other files are read-only.** Only lessons recorded this session or loaded from
  `DIALOGUE_LESSON_FILE` are written by `saveLessons()`.
- **The trainer's console.** The engine's log takes over `System.out`; the launcher hands the real console to
  `TrainerEngine` before it starts.

---

## Recipes

- **New word, intent, reply, phrase, topic, trait, mood, relation, verdict or scenario.** Add the entry to its file
  (or in the editor). An intent needs examples and at least one reply; a reply needs a line. A verdict names its
  trainer `icon` (a 16-pixel white sprite under `sprites/menus/dialoguetrainer/`) and whether it `rejects` the answer.
- **New line feature** (a bracket kind or a value). `DialogueSegment` or `DialogueValue`, cut in
  `DialogueArpgUtility.cutLine`, written in `DialogueWordingBranch.expand` / `appendValue`.
- **New condition key.** `DialogueConditionStruct`, `DialogueArpgUtility.parseCondition`, the `when` object in
  every schema that carries it.
- **New context the response model should weigh** (a crime witnessed, the hour). A value on `DialogueProfileStruct`
  (and on `LessonStruct`, by name), a salt in `DialogueSetting`, one `raise` in `DialogueRespondBranch.raiseFeatures`,
  filled in `DialogueBeingBranch.read`.
- **New matter.** `DialogueMatter`, the `matters` enums of the Phrases, Replies, Topics, QuickReplies and Words
  schemas, and whoever knows of it adding it in `NpcKeeperBranch.brief`, `NpcWardenBranch.brief` or
  `NpcWitnessBranch.brief` (or its like); what is so just then (its age, the hour, what it is busy with, wounds,
  weapons, the dead near, the weather, the day and season) is `NpcMomentBranch`'s. A value it is said with goes in
  `DialogueValue` and is written with `beginWords`. The dialogue pipeline never asks what a matter means; one the
  language model is told of has its name in `DialogueSetting.DIALOGUE_MOMENT_NAMES`, and the model is trained on it.
- **Number words** carry a `"number"` in `assets/words/`; only money reads it (`ShopPurseBranch.readMoney`).
- **What saying a thing trains.** An intent's `deed` names the deed performed the first time it is meant in a talk
  (`DialogueManager.practice`): talking kindly, threatening. Never a deed on a quick reply or a reply.
- **New reply.** Give it a `description` (what the being is doing by saying it, a short phrase the language model
  reads) and a `voice`: leave it out when a line holds any fact, `free` for small talk, `line` when the words matter
  exactly. **New intent:** its examples teach the linear model at once; the language model learns its name only when it
  is trained again.
- **New action.** `DialogueAction`, the `action` enum of the Replies schema, a case in `NpcManager.act`, and the
  one `NpcManager` (or other manager) method that performs it.
- **New event** (something a being reacts to aloud). An intent with `event: true` and its replies, its name in
  `DialogueSetting`, the Intents schema's `required_names`, an ID cached in `IntentManager`, and one
  `DialogueManager.react` call where it happens (through `NpcSpeechBranch.bark` for a line over the head).
- **A quick reply is typed words** (owner's rule). `DialogueBranch.sayReply` puts it in the typed line and calls the
  same `say`; nothing after that knows where a line came from, and nothing may.
- **New quick reply.** An entry in `quickreplies/` (or in the editor): at most `QUICK_REPLY_LENGTH_MAX` characters,
  only values in angle brackets, `after` naming `opening` or intents (never an event). Its `name` is the key players'
  settings know it by: never rename one that shipped, or every player's change to it is lost.
- **Changing content from text.** `.claude/docs/ARPG.md`: decode, edit, encode, verify.

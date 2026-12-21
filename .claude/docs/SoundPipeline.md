# Sound Pipeline (code guide)

How the sound pipeline (`SoundPipeline`) plays audio, where sound files and cues live, which system sounds which
moment, and how the recorder and the Sound Library use it. Read it before playing, loading or mixing any sound, adding
a gameplay sound, or touching the recorder's sound channel. `.claude/CLAUDE.md` still applies in full.

---

## Playing a moment from any system

Systems play **cues**, never sound files. A cue (`assets/soundcues/<name>.arpg`) names the moment; its data decides
which sounds it picks from and how. Get `SoundCueManager` in `get()`, resolve each cue name once in `awake()`, and
play by ID. A cue name is a constant in the Setting of the pipeline that plays it (`WorldSetting`, `PhysicsSetting`,
`CombatSetting`, `VehicleSetting`, ...; `SoundSetting` for those the sound pipeline plays itself), and the ambience a
window hears is `SoundSetting`'s (Ambience Layer, Ambience Sound System).

```java
// Internal
private SoundCueManager soundCueManager;

// Cues
private int chopCueID;

@Override
protected void get() {
    this.soundCueManager = get(SoundCueManager.class);
}

@Override
protected void awake() {

    // Cues
    this.chopCueID = soundCueManager.getCueIDFromCueName(WorldSetting.SOUND_CUE_CHOP);
}

// Placed in the world: fades with distance, heard from its side
soundCueManager.playCueAt(chopCueID, entity.getWorldHandle(), entity.getWorldPositionStruct());

// Heard as it is, wherever the camera stands (menus, music, a window's own moments)
soundCueManager.playCue(chopCueID);
```

- Each play picks one of the cue's sounds at random, never the last one while it has another, and strays from the
  cue's `volume` and `pitch` by up to `volumeVariance` and `pitchVariance`. A volume scale (`playCue(id, scale)`,
  `playCueAt(id, scale, ...)`) sets how hard the moment was: a fall, a blow, a speed.
- A cue ID of `INDEX_NOT_FOUND` plays nothing, so an optional cue (a menu or item action that names none) needs no
  check at the call.
- A cue's sounds resolve the first time it plays. A sound not in `assets/sounds/` yet is left out, and a cue with
  none plays nothing and logs it once: the game runs whole while sounds are still being gathered.
- A placed sound farther from the camera than its `maxDistance` is not begun, so distant footsteps never take a voice.
- `SoundLoopInstance` (`create(SoundLoopInstance.class)`, `constructor(cueID)`) holds a cue as a loop. Call
  `hold(intensity)` or `holdAt(intensity, world, place)` every frame with 0 to 1; it eases toward it over the cue's
  `fadeSeconds`, begins when heard, follows its place, and gives its voice back at 0. Never start a loop by hand.
- `SoundManager` is the layer below (raw sounds, voices, the listener). Use it only for what cues do not cover:
  `stopVoice`, `isVoicePlaying`, `getListenerDistance`, `pinHeardWindow`/`unpinHeardWindow`, the recorder and the
  Sound Library.

## Surfaces

A block (`sound` in `Blocks.arpg`) and a covering (`sound` in a covering file) name a **surface**: a folder
`assets/soundcues/surfaces/<surface>/` holding `Step`, `Dig`, `Break` and `Place`. `SoundCueManager.getSurfaceStruct`
resolves it once into a shared `SoundSurfaceStruct`; `BlockHandle.getSoundSurface()` and
`CoveringHandle.getSoundSurface()` return it, null when silent. Surfaces: `stone`, `dirt`, `sand`, `gravel`, `wood`,
`grass`, `leaves`, `glass`, `ice`. A new surface is a new folder with its four cues; nothing in code changes.

## Who sounds what

Bootstrap code plays for the shared world (no window owns those voices; the recorder takes them when they are placed in
its window's world). Runtime systems play what only their window hears.

| Moment | Where | Cues |
|---|---|---|
| Steps, strokes, climbing, jump, landing, splash | `MovementSoundBranch` (every entity, from `MovementManager.move`) | surface `Step`, `movement/*` |
| Swing, hit, guard, defeat, throw | `AttackBranch`, `DamageBranch`, `ThrowBranch` | `combat/*` |
| Projectile bounce | `ProjectileFlightBranch.bounce` | `combat/ProjectileBounce` |
| Block worked, broken, refused, placed | `BlockBranch` | surface `Dig`/`Break`/`Place`, `combat/Turned` |
| Leaf, chop, refused, fall, landing | `TreeChopBranch`, `TreeFallBranch` | `surfaces/leaves/Dig`, `trees/*`, `combat/Turned` |
| Pick up, set down (world and ship cargo) | `ItemBranch`, `VehicleCargoSystem` | `items/PickUp`, `items/SetDown` |
| Item actions (doors, cannons) | `ItemActionBranch`, from the action's `cue` | `furnishings/*`, `weapons/*` |
| Hull, wake, sails, rigging loops; hoist, set, anchor, helm, door, grounding | `VehicleSoundBranch` (per vehicle, `attach`/`detach` on spawn/despawn) | `ships/*` |
| Drafting table part placed or refused, launch | `ShipwrightEditBranch`, `ShipwrightManager` | `shipwright/*`, `ships/Launch` |
| Level, skill or trade step, profession (players only) | `ProgressionSoundBranch` | `progression/*` |
| Wind, trees, rain, thunder, gusts, sea, shore, birds, crickets, under water | `AmbienceSoundSystem` (`AmbienceLayer` loops) | `ambience/*` |
| Menu theme, day and night pieces | `MusicSoundSystem` | `music/*` |
| Notes played by key, a song part from the Songbook | `PerformanceInstance`, driven by `InstrumentSystem` | none: placed sampler notes at the player |
| Heartbeat near death | `VitalitySystem` | `vitality/Heartbeat` |
| Defeat sting | `DefeatBranch` | `vitality/Defeat` |
| Equip, stow in the inventory | `InventoryDragBranch` | `items/Equip`, `items/Stow` |
| Menu open, close, click | `MenuManager.openMenu/closeMenu`, `ElementHitSystem` | a menu's `open_cue`, `close_cue`, `click_cue` |

- The window that is heard (`SoundListenerSystem.isHeardHere()`) places the listener: the window pinned with
  `SoundManager.pinHeardWindow`, else the one with focus, or any while none has it. Only it holds ambience, music and
  the heartbeat (`isAmbientHere()`), unless it is pinned quiet; others let them fade.
- Ambience reads the place without extra data: a biome with trees is wooded, one with ocean water is sea (a coast makes
  it shore), the camera's height above the sea surface sets how near the water is, and solar elevation sets day.
- To add a moment: write its cue file, add the name constant, resolve it in the owning class's `awake()` and play it
  at the one place the moment happens. Data that names a cue (menus, item actions) resolves it in its Builder.

## Background music from a song

A song becomes a day, night or menu piece with no code. In the editor, open the Music file and run Render: it mixes
the song and writes `assets/sounds/music/<Name>.ogg` with its `music` companion. Then add `music/<Name>` to the
`sounds` of the cue it should play under, `assets/soundcues/music/Day.arpg`, `Night.arpg` or `MainMenu.arpg`.
`MusicSoundSystem` plays those cues, each play picking one of the cue's sounds, never the last while it has another,
so a cue with several pieces rotates through them.

## Files

- Every sound is Ogg Vorbis (`.ogg`, `SOUND_FILE_EXTENSION`), small enough to commit. `SoundLoader` refuses any other
  file under `assets/sounds/` but a companion `.arpg`, and the game will not start until it is converted. The path
  below `sounds/` without the extension is the sound's name. Generate new sounds straight to Ogg Vorbis at 48 kHz.
- Bootstrap only maps sound names to files; a sound loads the first time something asks for it (below), and every
  sound is decoded once at load into 16-bit samples at no more than `SOUND_MAX_SAMPLE_RATE`, uploaded and let
  go; no CPU copy is kept. A sound with a `length` is decoded no further than it needs. A spatial sound, or one
  marked `mono`, is downmixed.
- A companion `.arpg` beside the file (schema `Sounds.arpg`) sets `category` (`music`, `effect`, `ambient`,
  `interface`, `voice`), `volume`, `pitch`, `loop`, `spatial`, `mono`, `length` (seconds kept from the start),
  `loopCrossfade` (seconds of tail faded into the head of a looping sound; 0 for a file already seamless),
  `loopStart` and `loopEnd` (the stretch a held note repeats, in seconds into what is kept, both 0 for none; set on
  the buffer at upload through `AL_SOFT_loop_points`, so a voice looping it repeats that stretch and, let go of the
  loop, plays on through the rest), `referenceDistance`, `maxDistance` and `rolloff`. A companion may stand before its
  sound exists, waiting for it.
- **Sounds load on request.** `SoundLoader.scan` maps every name to its file and queues nothing. A cue asks for its
  sounds as it resolves (`SoundCueManager.resolve` through `SoundManager.requestSoundAsync`): each is read on the main
  thread, decoded on the general thread and uploaded the frame it lands, and a play before then is skipped
  (`SoundCueManager.start` checks `isSoundLoaded`), so the first play of a cue may be silent. Instrument samples in
  `sounds/notes/<Instrument>/` load when their note set plays. The Sound Library asks for every sound at once
  (`SoundManager.requestEverySoundAsync`), so the editor still lists them all. The sound loader persists for that.
- A cue (schema `SoundCues.arpg`) holds `sounds` (one or more sound names), `volume`, `volumeVariance`, `pitch`,
  `pitchVariance` and `fadeSeconds` (for loops).
- Volumes are the player's settings (`Settings.masterVolume` and one per category), shown on the settings menu's Audio
  tab and read by `SoundVoiceBranch` whenever they change.

## The owner's library

Library sounds the game uses are copied from `.claude/catalogue/` into `assets/sounds/` under their engine names,
beside the companions already in place, and converted to Ogg Vorbis before the game runs. To use another library
sound: name its library path and engine name for the owner, write its companion (`length`, `mono` and
`loopCrossfade` keep long or surround recordings small and seamless) and name it in a cue. Library sounds are the
owner's: never catalogue them, only their companions and cues.

## Notes and instruments

Instruments play through the sampler, never through cues. Get `SamplerManager` and `InstrumentManager` in `get()`,
resolve the instrument's name once to its ID, and play notes by ID:

```java
// Heard as it is; the handle lets the note go later, -1 when nothing played
int note = samplerManager.noteOn(instrumentID, pitch, velocity);
samplerManager.noteOff(note);

// Placed in the world, like playCueAt
samplerManager.noteOnAt(instrumentID, pitch, velocity, entity.getWorldHandle(), entity.getWorldPositionStruct());
```

- A pitch is a MIDI note number (60 is middle C), a velocity 1 to 127. A note holds until `noteOff`; a sustained
  sample repeats its loop meanwhile and plays its tail once let go, as its envelope's release fades it.
- The first note of an instrument whose samples have not loaded asks for them and plays nothing; call
  `NoteSetManager.prepare` when an instrument is equipped, laid or previewed so its first note sounds.
- Note sets, the sampler's rules and the traps are in `.claude/docs/MusicPipeline.md`.

## Code map

- `application/bootstrap/soundpipeline/`: `SoundManager` (device, palette, voices, listener), `SoundLoader`
  (persists for on-demand loads), `SoundBuilder` (`read`, `decode`, `finish`; `SoundBuildStruct` carries a sound
  between them), `SoundVoiceBranch`, `SoundDecodeUtility`; `SoundCueManager`, `SoundCueLoader`, `SoundCueBuilder`,
  `SoundCueHandle`/`SoundCueData`, `SoundLoopInstance`, `SoundSurfaceStruct`.
- Per window (created by `RuntimeContext`): `soundmanager/SoundListenerSystem`, `soundmanager/AmbienceSoundSystem` and
  `sound/AmbienceLayer`; the music a window hears is `musicpipeline/songmanager/MusicSoundSystem`.
- `engine/audio/Audio` is the backend interface (`EngineContext.audio`), implemented by `engine/lwjgl3/Lwjgl3Audio`
  over OpenAL and stb_vorbis; opening a device without `AL_SOFT_loop_points` is fatal. Never import `org.lwjgl`
  outside `engine/lwjgl3`. OpenAL constants are in the `// OpenAL Constants` group of `EngineSetting`.

## Recorder and Sound Library

- `RecorderChannel.SOUND`: a take records every sound its Preview tab's systems start, every placed sound the shared
  world starts in that window's world and every unplaced one it starts, while it records (`DevRecorderSoundSystem`),
  into the take's `RecordingSoundTrackStruct`, with how loud and from which side it reached the camera. Sounds already
  playing when the take begins are captured too: a loop (ambience, rain, wind) from the take's start, any other (a
  music piece) at a negative time, so it is heard from as far in as it had played. Unlike every other channel, sounds
  add up: every unmuted clip holding the channel sounds together.
- While a session runs, `RecorderManager.holdSound` pins its Preview tab as the one heard, so clicking into the
  Recorder tab never freezes the listener or fades the ambience a take records; while the timeline plays the sound
  channel the pin is quiet, so live ambience, music and heartbeat never double what the take holds.
- The Keys tab shows the selected clip's take's Sounds layer, picked in the Layers tab
  (`RecorderKeysSystem.injectSounds`): a row per sound name with a bar for every time it is heard. A sound is selected
  by clicking its bar (or its row's name for the first one) and dragged along its row to retime it, and the Tools tab's
  Sounds actions type its volume, pitch and length, move the playhead to it, copy it to the playhead, replace it with
  the Sound Library's selection, or remove it or every one of it; Delete removes the selected sound after selected keys.
  A sound from the Sound Library dropped on the Keys rows, or added with Add Sound, joins the selected clip's take.
- With no Preview tab open, a media file with no picture plays through the Recorder or Timeline tab, whose own
  `DevRecorderSoundSystem` sounds it (`RecorderSoundHost`), every sound unplaced. Edits live in
  `RecorderManager` (`// Sound Layer`) over `RecordingSoundBranch`; each moves `getSoundRevision()`, which stops the
  timeline's voices so they start again as edited.
- A sound dropped from the Sound Library (or added at the playhead) becomes a take holding that sound alone
  (`RecordingTakeStruct.isSoundOf`), reused for every later drop of the same sound, laid as an ordinary clip.
- Exports mix every sound clip offline (`RecordingMixBranch`) into 48 kHz 16-bit stereo PCM, written beside each
  video frame: a PCM track in MP4 and MOV, a second OpenDML stream in AVI.
- A clip plays a take, a nested recording, a song or a notes clip (`RecordingSourceKind`). The sound channel walks down
  into every nested recording at the moment mapped into it (`toChildTime`), each sound told apart by the path of clips
  it was reached by, its fade the product of every transition around it; songs and notes clips follow the playhead
  through `SongPlaybackInstance.follow`/`followTo` from a pool of `RECORDER_MUSIC_PLAYBACK_COUNT`, and their sampler
  voices are never captured back into a take. Exports mix nested sounds the same way and render songs and notes
  through `SamplerMixUtility`. The transport is the Recorder tab, the clips the Timeline tab (`TimelineContext`), and a
  Sound Library row is dropped on the Timeline's lanes.
- The Sound Library tab (`SoundLibraryContext`, state in `SoundLibraryManager`) lists every loaded sound by folder,
  previews the selected one (play, pause, stop, rewind, loop, scrub), and drags rows onto the Timeline's lanes
  through `RecorderBranch.dragSound`.

## Settings

`SoundSetting` beside `SoundPipeline`, in the shader token list, one label per class in creation order. The OpenAL
values and where the backend writes a decoded file's format (`SOUND_VORBIS_FORMAT_*`, `// OpenAL Decoding`) stay in
`EngineSetting`, because `engine/` reads them; `SOUND_PATH` and the other file paths are the engine's too. A cue name or
loop only one other pipeline plays lives in that pipeline's Setting (the movement sounds in `PhysicsSetting`, blows and
throws in `CombatSetting`, the level-up sounds in `ProgressionSetting`, felling in `WorldSetting`, ships in
`VehicleSetting`).

- **Sound.** Every sound is decoded once into 16-bit samples at no more than the sample rate cap, a spatial one
  downmixed to mono so it can be placed, and played through a fixed pool of voices. A voice handle packs its pool slot
  in the low bits and the generation of that slot above them (`SOUND_VOICE_GENERATION_MASK`), so a handle kept after
  its voice ended or was taken never reaches the sound that took its slot.
- **Defaults.** Every optional field of a sound's companion file (`DEFAULT_SOUND_*`) and of a cue (`SOUND_CUE_*`
  defaults); every companion and cue key is a `SOUND_KEY_*` or `SOUND_CUE_KEY_*` setting.
- **Surfaces.** The cue folder a block or covering names, and the four cues every surface folder holds.
- **Listener.** The fallback forward and up of the listener before a camera is placed; the listener's orientation is
  written as the forward vector then the up vector (`SOUND_LISTENER_UP_OFFSET`).

## Structs kept

All stay Structs because the chain cannot hold them: `SoundVoiceStruct` (a pool slot), `SoundBuildStruct` and
`SoundPcmStruct` (one decode handed between threads), `SoundSurfaceStruct` (the four cue IDs of a surface, a record in
the cue manager's table).

## Traps

- **A play can come before its sound.** Since sounds load on request, never assume a cue's sounds are loaded; play
  through the cue, which asks and skips. Code that needs a sound's length or buffer at once checks
  `SoundManager.isSoundLoaded` and waits a frame.
- **Never queue a sound at bootstrap.** A new bootstrap need for a sound is a setting naming it, requested in `awake()`.

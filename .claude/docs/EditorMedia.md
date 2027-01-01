# Editor: Media Tabs

Recording, the timeline, keys, filters, the note library, animation and blend tree editing, and the dialogue
and language trainers.
Shared editor rules are in `Editor.md`; animation data in `AnimationPipeline.md` and `CharacterEditorPipeline.md`.

---

## Recorder and Timeline

- **Recorder.** Transport only: Record, Play, Pause, Stop, Loop (the I to O range or the whole file), the clock and a
  status line. A take records whether or not the game is paused; music plays without a Preview. Back is a Recorder
  shortcut. Stop, as Premiere's, holds the Preview at the playhead (take saved) so Play or Record resumes there and the
  file can be edited meanwhile; Stop again, or opening another file, ends the session and returns the Dev window
  (`RecorderManager.stop`).
- **Timeline.** Premiere-style lanes: five, one more whenever the highest takes a clip, each strip only its number and
  name. Its title names what is open. Zoomed, it scrolls by a left drag on empty lanes or a right drag anywhere. Tools
  Hand, Select, Cut (`ToolCanvas.RECORDER`); with the Hand every left drag only moves the view
  (`RecorderManager.isHanding`). A filter is dropped on a clip as a transition on an edge; the clip's bar names it.
- **Keys and Keys Graph** are Blender's Dope Sheet and Graph Editor. Keys shows the layer picked; for an animation, a
  summary row per bone and morph with a row per value under it. Values also list in Properties at the playhead,
  keyed when changed. One key selection spans every curve (`RecordingKeySelectionStruct`) and shows everywhere: click
  selects alone, Shift adds, Ctrl removes, a left drag on nothing boxes, Ctrl+A selects all. Selected keys drag
  together (in value too on the graph); Properties sets their time, value and mode; Delete, Ctrl+C, Ctrl+V (at the
  playhead, same values). A right drag moves the view. A key clicked twice frees or joins its handles. Media files,
  songs, entity and item animations all use these same tabs, each with its own menu through `RecorderRowSystem`; the
  pane worked in last receives deletes.

## Recording in the shared tabs

- **Palette:** every media file (most recent first, under a folding Media header, open one marked; pressed opens,
  dragged to the Timeline lays it nested), then every take of the open recording (`RecorderManager.buildTakeRows`,
  `dragPaletteRow`). File New, Duplicate, Delete manage media files; none is renamed. There is no Recordings tab.
- **Layers:** the selected clip's take's tracks (camera, player, characters, items, vehicles, weather, clock, sounds),
  the picked one shown in Keys. The Recorder's own layers are channels, eye open while the next take records it. The
  Preview's layers are the hideable channels (`RecorderChannel.HIDEABLE`: Player, Characters, Items, Vehicles,
  Interface, Sound), each eye handed to its system (`DevPreviewLayerSystem`: `PlayerRenderSystem`, `NpcSystem`,
  `ProjectileSystem`, `VehicleSystem`, `SoundListenerSystem.setSilenced`, `DevRecorderOverlaySystem`), live or played
  (`buildChannelLayers`, `getPlayedChannels`). The export renders what the Preview shows.
- **Tools** holds every take, clip, key, sound, transition, filter and node action.
- **Properties:** the export, then the clip's channels, mute, time ramp, filter and mix (Recorder or Timeline on a
  media file; an animation clip has only its layer's name), tempo, meter and key (Recorder), the selected keys (Keys,
  Keys Graph).
- Delete acts on the pane worked in last; Undo and Redo step every edit of the recording (`RecordingHistoryBranch`);
  File, Export exports.

## Filters and notes

- **Filters** (`FiltersContext`, under Transitions). Every photo filter but the plain one, with contrast, vignette and
  grain. Dropped on a clip, or Apply Filter on the selected clip, it lays over everything the clip shows
  (`RecorderManager.placeFilter`); the clip's Filter row changes or removes it. The Preview uses the outermost clip's
  filter, faded with its transitions (`PostEffectsSystem.blendPhotoLook`); the export renders it.
- **Note Library** (under Library, with the Sound Library). Empty until an instrument or note set is picked in the
  Hierarchy, then its notes, each sounded by its button and dragged onto the Timeline as a note clip. A library drag,
  like Record, makes a media file when none is open.

## Animations

- **One timeline.** There is no animation timeline of its own. The Pose Editor (`AnimationEditorContext`, the one tab
  that poses; modelling tabs pose on Mesh and Weights) shows the chosen character posed at the playhead, its race
  opened in the modelling tabs whenever a clip or character changes (`AnimationEditorManager.openCharacterRace`).
- While animations are worked on, the Palette lists the clips on the character's rig by folder
  (`AnimationEditorManager.buildPickRows`) and Properties the open clip's entity, rig, length and looping. A clip
  opened replaces the media file (saved first); each layer (own tracks and morphs, then every stamped part) is a clip
  on its own lane. The layer pressed lists its bones (nested by the rig) and morphs in Layers, each axis a curve in
  Keys. Record (`Ctrl+R`) toggles keying as Blender's button: only while lit does posing key at the playhead, and
  a pose tried without it says so in the hint bar. Media tools never
  list animations, nor animation tools media. One history covers every edit (a pose drag one step); the bone picked is
  shared with the Animation Editor. Clips are never moved, cut or recorded into; they save, revert and delete as
  content.
- **Posing** follows Blender's pose mode: `G`, `R` and `S` start a drag from the keyboard, X, Y and Z hold it to the
  world's axis, again to the bone's own, a typed number sets it. Key Pose keys every bone the clip moves; a pose is
  copied, pasted, pasted mirrored or mirrored in place. The Tools tab lists every pose action with its key.
- **Ghosts and the motion path** (`AnimationEditorGhostSystem`, switches in the Tools tab): the skeleton a few frames
  before (red) and after (green), and the line the picked bone travels with a mark at every key.
- **Blend Tree and Blend Preview.** The layer picked is a state-machine node graph (`AnimationTreeGraphBranch`): Entry
  (each movement state, action and the default), every node (its clip or blend space, linked to its cross-fades), then
  Output and Bone Mask, with a Transitions card. A card clicked opens in Properties. Layers lists the tree's layers,
  topmost first, each grouping its nodes. The Palette lists every entity whose race moves by a tree; one picked opens
  its tree and plays it in the Blend Preview, whose Properties simulate state, parameters and actions
  (`AnimationTreeEditorManager`).

## Dialogue Trainer

`DialogueTrainerContext` (under Training in the Dialogue menu) trains the dialogue models on talks held in the Preview
on the game's talk board. Play stands you before somebody near, drawn by chance, and opens a talk; with nobody near it
takes you to the nearest town at midday first, from the main menu too. The situation is drawn by chance: their mood,
what they think of you, the hour and the weather, whether they are busy, and now and then something that cannot be
overlooked (they are hurt, or you hold a weapon). The status line says who and what it is. Play, Stop and Detect Tags in
the header with the status line; below, the words of a line that may become tags (a button per tag, then Send and Edit)
or, while an answer waits, a button per verdict, accepting ones first. The language model words the answers; while one
waits, a line typed in the Preview is how it should have been said, and is said instead. Palette: tags (clicked or
dragged in to type them), then every talk by topic. Layers: the talk picked, a group per turn holding every answer.
Properties: the answer picked, and for the waiting one `Meant` and `Better Reply`. File, Save writes the lessons
(`DialogueTrainerManager`, `Dialogue.md` §8).

## Language Trainer

`LanguageTrainerContext` (under Training in the Dialogue menu) trains the language model itself and does nothing else.
**Train** teaches it every answer that stood in a talk held in the Dialogue Trainer and every training talk marked
Teach, beside talks it knows, with its progress and the minutes left in the status line and the rest of the editor free
to use; **Stop** calls it off and changes nothing; **Forget** goes back to the model as it came. Below, the talks from
the Dialogue Trainer waiting to be taught. The talks the model was made from are the Hierarchy's Talks, read and changed
in Properties like anything else; new ones go in a file of their own (`LanguagePipeline.md`, Learning in the engine).

## Lore

`LoreEditorContext` (under Writing in the Dialogue menu) is the list of lore written by hand, and its one job is to show
what is written and who knows it. Two sections fold at their headers: **What happened** (`assets/histories/`, the great
secret among it) and **How the world works** (`assets/lores/`). The entry picked is changed in Properties, like any
other content. Each event is an entry of its own. Beside the list, each fact as it is told today, with how many are sure
of it among most people and among the profession that knows most, and how many have at least heard of it; a change of
depth or obscurity moves the figures as it is made. For how the world works it names who knows it. New, Duplicate, Save,
Revert and Delete are the File menu's and have their usual keys (`shortcuts/LoreEditor.arpg`). People in the Preview
know a change the next time they are asked, saved or not. An event dated later than today says that it has not happened
yet. Lore a universe's seed makes is not listed.

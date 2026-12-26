# Recorder Pipeline

Code guide for `core/src/java/editor/bootstrap/recorderpipeline/`: media files (recordings and songs alike), takes and
their tracks, the timeline of clips, curves and keys, sounds, transitions, filters, the undo history, music export
and video export. What the owner sees in the Recorder, Timeline, Keys and Keys Graph tabs is in `EditorMedia.md`; the
music side (songs, lanes, notes clips) is also in `MusicPipeline.md`; the shared editor rules are in `Editor.md` and
the editor core in `EditorCorePipeline.md`.

---

## Shape

- **One manager.** `RecorderPipeline` creates `RecorderManager`, the one owner of the open recording, the transport
  (state, playhead, loop), the selection, the key selection and every revision counter. Its branches each take one
  route; nothing else edits a recording. The tab systems (timeline, keys, graph, rows, filters) live in
  `recordermanager/` and draw the manager's state; the contexts under `editor/runtime/recorder/`, `recorderkeys/`,
  `recorderkeygraph/`, `timeline/` and `filters/` only create, wire and forward. The capture, playback, sound, overlay,
  transition and export systems (`recordermanager/`, their hand-offs in `recording/`) run in the Dev window the
  recorder binds (`RecorderManager.bindSession`).
- **Revisions, not polling.** `revision` (status, transport), `viewRevision` (the timeline's span), `layerRevision`,
  `keysRevision`, `curveRevision` and `documentRevision` move when their part changes; each tab keeps the revision it
  last drew and rebuilds only when it moves.
- **One update.** `RecorderManager.update` runs once a frame: release a crashed Dev window, hold or resume while an
  export waits on a paused clock, advance the playhead (and the loop), resolve the view, follow the selected clip's
  take into Keys, lay one take's curves, write an open animation clip back, hold the world's characters, items,
  vehicles and sound to what the timeline plays, and report a music render's progress. Nothing in it allocates; the
  status line is rebuilt only when it changes.

## Where things live

| Where | What |
|---|---|
| `recordermanager/RecorderManager` | The open recording, transport, sessions, takes, clips, cut, nesting, drag, nodes, music, tempo, mixer, rows, selection, history, keys, sound layer, transitions, filters, export settings, export |
| `RecordingFileBranch` | Writes a media file to its ARPG file and reads one back (version `RECORDER_FILE_VERSION`, every part required); builds the history's trees |
| `RecordingTimelineBranch` | Lays clips and edits them; the one maker of clips (`createTakeClip`, `createRecordingClip`, `createSongClip`, `createNotesClip`) |
| `RecordingSourceBranch` | Binds every clip to what it names at every depth: nested recordings read from their files, songs, notes clips laid out as songs |
| `RecordingCurveBranch` | Lays curves on a take's tracks from its samples, with as few keys as keep each within its kind's tolerance |
| `RecordingNodeBranch` | Movement and gesture nodes of the characters a clip plays |
| `RecordingSoundBranch` | The Keys pane's Sounds layer: reading and editing a take's sounds |
| `RecordingTransitionBranch`, `RecordingFilterBranch` | Transitions on clip edges; the photo filters a clip may hold |
| `RecordingHistoryBranch` | Undo and Redo as whole file trees that share the packed blocks no edit touched |
| `RecordingLayerBranch`, `RecordingRowBranch` | The Layers tab's stack and the Properties tab's rows |
| `RecordingAnimationBranch` | An animation clip opened on the timeline and written back through `InfoManager` |
| `RecordingMusicBranch`, `RecordingRenderBranch`, `RecordingMixBranch` | A media file as a song (song codec), its music rendered offline to a sound, its sounds mixed into a video's audio |
| `recording/RecordingInstance` | One media file: name, world, tempo map, meter, key, lanes, bin of takes, clips, export settings |
| `recording/RecordingClipInstance` | One clip: its source, span, lane, start, channels, mute, time ramp, transitions, filter |
| `recording/RecordingTakeStruct` | One take in the bin and its tracks (camera, bodies, projectiles, vehicles, weather, clock, overlay, sound) |
| `recording/Recording*TrackStruct` | Packed sample columns, one primitive list per field; `RecordingCurveTrackStruct` adds the curves a track carries |
| `recording/RecorderChannel`, `RecorderCurveProperty` | Channels as mask bits; every value a curve can carry. The channel masks and each track's property lists are `RecorderSetting`'s |
| `util/RecordingSampleUtility` | Finding and blending samples; never allocates |
| `util/RecordingCurveUtility` | Reading a value from its curve or its samples; Euler angles through `Quaternion.getYawDegrees` and its siblings |
| `util/RecordingArpgUtility`, `RecordingOverlayUtility` | Packing sample columns and overlay frames into ARPG values |
| `util/VideoFrameUtility`, `video/*VideoEncoderInstance` | GPU readback to video frames; the AVI, MP4 and MOV writers; `FfmpegUtility` on the thread pipeline only |

## Who owns each operation

- **Open, save, new, duplicate, delete** a media file: `RecorderManager` (Recordings section), reading and writing
  through `RecordingFileBranch`. Save writes the open file; every edit records a history step first.
- **Make a clip:** only `RecordingTimelineBranch.create*Clip`. A clip is an Instance
  (`create(RecordingClipInstance.class)` then `constructor(...)`); `copyTo` makes its copy the same way.
- **Read a value at a moment:** `RecordingCurveUtility` (curve where the track has one, samples where it does not).
  Never read sample lists directly for playback.
- **Find what plays a channel:** `RecordingInstance.findPlaying` into a `RecordingPlayingStruct`, walking nested
  recordings; the highest lane wins except for sound, which adds up.
- **Shared math:** Bezier handles through `CurveUtility.toHandleOffset`, Hermite weights through
  `CurveUtility.hermite*Weight`, smoothsteps through `CurveUtility`, Euler angles through `Quaternion`.

## Settings

`RecorderSetting` beside the pipeline holds every constant it owns, one label per class in creation order: the
manager, the file branch (every file key `RECORDER_FILE_KEY_*`), the other branches, the enums (channel masks, curve
property lists), the Structs, the utilities and the encoders, then the Recorder tabs' own constants under one label per
runtime system (`Recorder Row System`, `Recorder Transport System`, `Recorder Timeline System`, `Recorder Keys System`,
`Recorder Key Graph System`), and last the Tools tab's action keys `RECORDER_KEY_*` under `Recorder Branch` (the menu
branch that dispatches them); `ToolCanvas` names this class.
What only the Dev window's recorder systems and the menu events read is still `EditorSetting`'s until the runtime
batch.

## Traps

- **Weather plays by its day.** A take's weather track holds the day the weather ran on, the clouds' drift and the
  gusts; playing it holds all three (`WeatherManager.holdFlow`), and every storm follows from the day.
- **No old files.** A media file of any version but `RECORDER_FILE_VERSION`, or missing any part (world, tempos,
  lanes, states, actions, key modes, takes, clips), is logged and not opened. There is no upgrade path.
- **Movement states and actions are saved by name**, so a recording survives either list changing; a name the game no
  longer has fails the read.
- **Packed blocks are shared.** `RecordingPackCacheStruct` keeps each packed column by its source and revision; a
  track that changes must bump its revision, or the history and the next save write its old block.
- **Curves are laid one take a frame** (`layCurves`), and only while nothing records or exports; a save asked for
  meanwhile waits until they are laid (`saveWhenLaid`).
- **Spans are kept as asked.** A clip's in and out points are clamped to its source's length only when read, so a
  nested recording that grows plays as it now stands.
- **Angles turn the short way.** Yaw and roll blend and fit through `RECORDER_FULL_TURN_DEGREES`; pitch never wraps.

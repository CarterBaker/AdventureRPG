# Editor Shortcuts

How the editor's keyboard shortcuts work and how to add one. Read it before adding, changing or reading a key or a
modifier in any editor tool. `.claude/CLAUDE.md` still applies in full.

---

## 1. Principles

- **Every editor key is data.** A tool's keys live in one file, `assets/shortcuts/<Tool>.arpg`, editable in the
  editor's own Hierarchy and Info Panel (the Shortcuts tab), or rebound on the Settings dialog's Shortcuts page,
  which writes the same file through the Info Panel's save and applies the new keys at once
  (`ShortcutManager.rebindShortcut`). Editor code never reads a key or a modifier with `isKeyClicked`, `isKeyDown`
  or `isKeyHeld` to act on it; it adds a shortcut instead. The only exceptions are text entry (the name dialog, the
  command console), the Settings dialog waiting for a rebind's keys, a dialog's own Enter and Escape, and the keys
  of a modal gesture already under way (a transform's X, Y, Z, Enter and Escape). While one is, its window holds the
  keys (`ShortcutManager.holdGesture` / `releaseGesture`) and none of its shortcuts runs, so `Y` locks an axis
  rather than choosing the Pose tool.
- **One route.** A pressed shortcut runs a `class` and `method` exactly as a menu button does, through
  `ElementHitSystem.executeAction`, on the instance registered in the tool's context, inside its crash boundary. A
  shortcut and its button therefore always do the same thing.
- **Scoped to the active window.** A file names the tool's context class. Its shortcuts work only while that tool's
  window is the editor's active window (`ActiveWindowManager`, see `.claude/docs/Editor.md`), whether or not the
  pointer is over it, and never while the name, export or settings dialog is open. Every tab follows this one rule;
  no tab reads its keys only while hovered. A file may name a base class
  the tool extends; a context's own file wins over its base's. A window with layers has one file for every layer, its
  keys kept to the layers they belong to by `canvases`; its Undo, Redo and Save run `FileMenuBranch.run` (`undo`,
  `redo`, `save`), so they act on whatever the layer picked names in the File and Edit menus
  (`CharacterEditor.arpg`).
- **Exact chords.** A pressed shortcut fires when its key goes down with exactly its modifiers held, so Ctrl+S never
  also runs S. Two pressed shortcuts of one tool on the same chord fail at load.
- **Shared tool keys.** `assets/shortcuts/Tools.arpg` names `ToolsContext` and is marked `"shared": true`: its keys
  choose the editor's generic tools (`V` Select, `B` Brush, `E` Erase, `S` Smooth, `Q` Swirl, `J` Scatter, `G` Fill, `I`
  Pick, `P` Place, `W` Wall, `T` Move, `Shift+T` Rotate, `Ctrl+T` Scale, `C` Cut, `Y` Pose; in sculpt `C` Clay, `G`
  Grab, `M` Mask, `I` Inflate and `P` Pinch; `Shift+C` Crease, `Shift+S` Relax, `Shift+T` Flatten, `N` Nudge, `R` Raise,
  `L` Lower, `D` Topology, `G` Light, `H` Hand, `Shift+E` Flip Edge, `Shift+R` or `Ctrl+R` Loop Cut, `Shift+L` Dissolve
  Loop, `Shift+B` Draw, `Shift+I` IK, `Shift+P` Collider; every tool has one, so each is rebound on the Settings
  dialog), resize the brush, or scale the part on a canvas that places parts (`[` and `]`, `ToolManager.stepSize`), step
  through the brushes (`-` and `=`), pull the brush's size (`F`) and strength (`Shift+F`), and look round a 3D view (the
  numpad, Decimal and Home, `Editor.md`, Viewports). A tool whose key another canvas needs carries `canvases`, so one
  key may name a different tool on each canvas. Besides the Tools tab, they work in every window `ToolManager` counts as
  a tool window — each canvas (World Editor, Item Editor, the character tool tabs, Animation Editor, Timeline), the
  Brushes tab, the Properties and Layers tabs and the character, face and animation docker windows (Timeline), each
  opened there by its `ToolCanvasSystem` — after that window's own keys, so a window's own shortcut wins where both use
  a key (the character Mesh tab's `E` extrudes and `S` scales; the Timeline's `B` keeps its own action). A tool a canvas
  does not take is ignored there. Rebinding one on the Settings dialog's Shortcuts page rebinds it in every editor at
  once. The Sculpt Brush's own `,` and `.` turn the part armed from the Stamps tab, and `/` flips its fur's comb.

---

## 2. The file

```json
{
  "context": "editor.runtime.timeline.TimelineContext",
  "pressed": [
    { "name": "Delete", "key": "Delete",
      "class": "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.RecorderBranch", "method": "deleteSelection" },
    { "name": "AddKey", "key": "K",
      "class": "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.RecorderBranch", "method": "actSetting", "arg": "key_add" },
    { "name": "Save", "key": "S", "modifiers": ["control"],
      "class": "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.RecorderBranch", "method": "saveRecording" }
  ],
  "held": [
    { "name": "ExtendSelection", "modifiers": ["shift"] }
  ]
}
```

- `key` is the key's name as the editor shows it (`InputNameUtility`), ignoring case: `A`, `Num 1`, `Delete`,
  `Space`, `Page Up`, `Bracket Left`, `Numpad Add`.
- `modifiers` are `control`, `shift` and `alt`; either side's key holds a modifier.
- A pressed shortcut's method may take a `String` (the `arg`) and a `WindowInstance` (the tool's window). It gets no
  menu or element. A bad class or method fails at boot, naming the shortcut.
- A held shortcut has no action and needs a key or at least one modifier.
- `hint` is the words the hint bar shows beside the shortcut's keys (`"Ctrl: Invert stroke"`); a shortcut without one is
  not listed. `canvases` (`ToolCanvas` names, `character_sculpt`) and `tools` (`EditorTool` names, `brush`) keep the
  shortcut and its hint to the canvases and tools it applies to; each left out means every one. Pressed and held
  shortcuts both take them, so a gesture's modifiers are listed like its keys.
- `"repeat": true` makes a pressed shortcut run again at the operating system's key repeat while its key stays held
  (`Input.isKeyRepeated`), as the brush size keys `[` and `]` do; every other pressed shortcut runs once per press.
- `"shared": true` makes a file's pressed shortcuts also work in every window `ToolManager` opens, after that
  window's own. Only the tools' own file should be shared.
- A shortcut's registered name is the file's name, a `/`, then its own: `Timeline/ExtendSelection`.
- **Held modifiers survive a slow frame.** A key let go counts as held until the frame that saw it ends
  (`Lwjgl3Input`), so a chord struck within one frame still finds its modifiers.
- A tool reads a held key's press with `ShortcutManager.isPressed(id, window)` and its release with `isHeld` going
  false.

---

## 3. Adding a shortcut

1. **A key that runs something.** Find the public method the tool's menu button already calls and add a `pressed`
   entry naming it. When no method fits, add one to the tool's Branch (or, for a context-local system, to that
   system) that routes into the same manager method the button uses, then add the entry. Guard it the way the
   button's own path is guarded; a shortcut can fire at any moment the tool is focused.
2. **A modifier a gesture reads.** Add a `held` entry, put its registered name in the tool's settings file
   (`EditorSetting.RECORDER_SHORTCUT_*`, `CharacterEditorSetting.SHORTCUT_*`), resolve it once in `start()` with
   `ShortcutManager.getShortcutIDFromShortcutName`, and read it with `ShortcutManager.isHeld(id, window)`.
3. **A new tool.** Add `assets/shortcuts/<Tool>.arpg` naming the tool's context class. Nothing else registers it.
4. **A hint.** Give the entry a `hint`, and `canvases` or `tools` when it applies to only some. The hint bar lists it
   while its window is active; nothing else is needed.
5. Seal the file with the ARPG tool (`.claude/docs/ARPG.md`) and boot the editor once: every action is resolved at
   load.

---

## 4. Selection conventions

Every tool that selects many things follows one gesture set, each modifier a held shortcut of the tool's own:

- **Click** selects one thing alone; a click on nothing clears the selection.
- **Shift** adds: a click toggles the thing in or out, a drag on nothing draws a box whose contents join.
- **Ctrl** removes: a click takes the thing out, a drag on nothing draws a box whose contents leave.
- Dragging anything selected moves everything selected together.
- **A held key means one thing on every painting canvas:** Ctrl erases or inverts, Shift smooths or lays a straight line
  from the last stroke, Alt picks the colour.
- A plain drag on nothing belongs to the view camera in a 3D viewport: left turns the view, right pans it.
- **Delete** removes everything selected as one edit.
- Where the canvas takes a brush, **Select strokes it**: a drag selects what the brush covers, replacing the selection,
  Shift adding and Ctrl taking away, and a press where it covers nothing clears or boxes as above.

The Keys and Keys Graph tabs (keys on a curve's row or graph) and the World Editor's Select tool (hand-placed
settlements and constructs) follow it. The character tabs that select vertices (Mesh, Topology, Weights, UV;
`CharacterEditorSculptSystem`) follow Blender's circle select instead, at the owner's request: every gesture (a Select
stroke, a box, a click, an Alt loop) adds to the selection and Ctrl takes away; Shift toggles a clicked vertex; a click
picks the nearest vertex within Blender's select distance (`CHARACTER_VIEW_CLICK_PICK_RADIUS_PIXELS`), and a click on
nothing with no modifier clears the selection (as does `Alt+A`). The UV Editor and the Hair tab select the same way. The
character Mesh, Topology and UV tabs add Blender's own keys: `A` selects all, `Alt+A` none, `Ctrl+I` inverts,
`Ctrl+Numpad +` and `Ctrl+Numpad -` grow and shrink the selection a ring of faces, `L` takes what is linked, and a click
with `Alt` held takes the edge loop through the edge under the pointer (`CharacterEditor/LoopSelection`,
`CharacterSelectionBranch.selectLoop`). The Mesh tab's `O` turns proportional editing on and off
(`CharacterEditorSculptSystem.cycleMesh`), and while a transform is held with it on, the wheel and `Page Up` / `Page
Down` resize its radius as Blender's do (wheel toward you and Page Up grow it, by
`CHARACTER_EDITOR_MESH_RADIUS_WHEEL_FACTOR` a step), the wheel claimed from the camera (`EditorInputSystem.claimWheel`)
and the radius drawn as a circle about the pivot.

---

## 5. The keys of each tool

The files hold the truth; this is the pattern to keep when adding one. Every transform is `G`, `R`, `S` wherever a thing
is moved, turned or sized (Mesh, Rig, UV Editor, Animation Editor): the pointer drags it with no button held, X, Y, Z
hold an axis, a typed number sets it, Ctrl snaps, a click or Enter keeps it and a right click or Escape puts it back.

- **Mesh:** `1` `2` `3` vertices, edges, faces; `E` extrude, `I` inset, `Ctrl+B` bevel, `Ctrl+R` loop cut, `G` twice
  edge slide, `Ctrl+E` bridge, `Shift+D` duplicate, `X` delete, `O` proportional. **Topology:** `F` make face, `M`
  merge, `Ctrl+T` triangulate, `Alt+J` triangles to quads.
- **Rig:** `G` `R` `S`, `E` extrude a bone, `X` delete. **Hair:** `A`, `Alt+A`, `Ctrl+I`, `X`.
- **UV tab and UV Editor:** `U` unwrap, `Ctrl+E` mark and `Alt+E` clear a seam; in the editor `G` `R` `S`, `Ctrl+P`
  pack, `Ctrl+A` average scale, `Alt+V` stitch, `P` and `Alt+P` pin, Home frame all, `.` frame the selection.
- **Animation Editor:** `Ctrl+R` record; `G` `R` `S` pose, `Alt` with each clears it; `I` key, `Alt+I` delete it, `K`
  key the whole pose; Up and Down step between keys, Alt with Left and Right move one, Left and Right step frames;
  `Ctrl+C`, `Ctrl+V` copy and paste the pose, `Ctrl+Shift+V` paste it mirrored, `Ctrl+M` mirror it.
- **World Editor and planners:** `EditorWorld.md`.

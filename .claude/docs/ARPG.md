# ARPG Data Files

The `.arpg` file format, the code that reads and writes it, the text form, the content types and the ARPG tool.
Read it before reading, writing or producing any `.arpg` file or touching `engine.util.arpg`. `.claude/CLAUDE.md`
still applies in full.

---

## Overview

Every data file the engine reads or writes is an **`.arpg` file**: all content under `assets/` (blocks, biomes,
meshes, menus, materials, editor schemas, ...), world and sprite companions beside their PNGs, and the user files
under `Documents/My Games/AdventureRPG/`, which holds only `Saves`, `Screenshots` and `bin`
(`Saves/Characters/*.arpg`, the world's own `Saves/Worlds/<World>/Placements.arpg`, `Saves/Worlds/<World>/Memory.arpg`,
`Saves/Worlds/<World>/Items.arpg` and `Saves/Worlds/<World>/Edits/<x>_<z>.arpg`, `bin/Settings.arpg`, `bin/EditorSettings.arpg`,
`bin/editorLayout/*.arpg`, and the workspace `bin/Assets/`: `Images/*.arpg`, the Image Editor's layered images, `Items/*.arpg`, the workspace's items,
`Characters/*.arpg`, the workspace's character models; logs go to `bin/Logs`). A launch moves anything an older build
left beside them into `bin` (`EngineSetting.USER_FOLDER_RELOCATIONS`). The engine ignores `.json` files entirely.

## The file on disk

```
offset  size  field
0       4     magic "ARPG" (ASCII)
4       1     format version (EngineSetting.ARPG_FORMAT_VERSION, currently 2)
5       4     CRC32C checksum of the payload, little-endian
9       n     payload (the binary document below), stored unencrypted for speed
```

- The integrity kernel is `ArpgIntegrityUtility`: a hardware-accelerated CRC32C check with no provider to start,
  after which the payload is decoded in place without copying. Speed is the priority; the files are not
  encrypted, only checked.
- Writing is deterministic: identical content always produces identical bytes, so re-saving an unchanged file
  never shows up as a git change.
- Any flipped bit, truncation, or foreign file fails the checksum and is rejected with a clear error. **Never
  hand-write, hex-edit, patch, or concatenate `.arpg` bytes.** The only ways to produce one are the engine
  (`ArpgUtility.writeObject`) and the ARPG tool.
- `.gitattributes` marks `*.arpg binary`. Keep it: text normalisation would corrupt the files.
- Bumping `ARPG_FORMAT_VERSION` makes every existing file unreadable. Before a format change, `export` everything
  with the old build, then `convert` with the new one.
- Payload encoding (`ArpgBinaryUtility`): a varint count of distinct strings, each as varint UTF-8 length plus
  bytes, then the root element. An element is a tag byte (`EngineSetting.ARPG_TAG_*`) followed by its body.
  Objects and arrays carry a varint count; object keys and string values are indices into the string table;
  whole numbers are zigzag varints; decimals are a zigzag varint mantissa plus a power-of-ten scale that
  rebuilds the identical double, or 8 raw IEEE bytes when that is impossible. A bytes value
  (`ARPG_TAG_BYTES`, added without a version change, so every older file reads and re-encodes byte for byte) is
  a varint length and the raw bytes, never entered in the string table. A typed array (`ARPG_TAG_BUFFER`, added
  the same way) is one byte naming its component type (`ArpgBufferType`, in order: float32, int32, uint16, uint8,
  int16, int8; new types only at the end), a varint count of values and the values as raw little-endian bytes. A
  build older than the tag rejects a file holding it as an unknown element.

## Code rules

- **One system.** Every read and write goes through `engine.util.arpg.ArpgUtility`. `ArpgIntegrityUtility`,
  `ArpgBinaryUtility` and `ArpgTextUtility` are package-private; never reach around `ArpgUtility`, and never read
  or write a data file with `Files`/`FileReader` directly.
  - Load: `loadObject(file)` (fatal on failure, for content the game needs), `tryLoadObject(file)` (null on
    failure, for user files such as saves and layouts), `readObject(file)` (throws a catchable
    `InternalException` carrying the reason, for tools).
  - Write: `writeObject(file, object)` (fatal) or `tryWriteObject(file, object)` (logs and returns false). Both
    write a temporary file and move it into place, so a crash mid-write never leaves a broken file.
  - Files: `resolveFile(directory, name)`, `resolveCompanionFile(pngFile)`, `toFileName(name)`,
    `isArpgFile(file)`. Loaders scan with `EngineSetting.ARPG_FILE_EXTENSIONS`. Never build `"." + "arpg"` paths
    by hand.
  - Fields: `validateString/Int/Float/Boolean/Bytes/Buffer/Array/Object` (required, fatal when missing;
    `validateBuffer(object, key, type)` also checks the component type), `getString/Int/Float/Boolean/Enum`
    (optional with default), `getBuffer` (null when absent), `hasString/Number/Boolean/Bytes/Buffer/Object/Array`
    (type checks), `toBuffer(float[], count)` / `toBuffer(type, int[], count)` (a typed array to write, range
    checked), `toEnum` / `toEnumName` (enum names match ignoring case and are written in lower case).
  - Text: `parseText`, `tryParseText`, `formatText` (pretty), `formatCompactText`. Only the editor's raw field,
    the tool and diagnostics use text; the game never loads text.
- **Tree types** (`engine.util.arpg`): `ArpgElementStruct` (base: `isObject/isArray/isValue/isNull`,
  `getAsObject/getAsArray/getAsValue`, `getAsString/Int/Long/Float/Double/Boolean`, `deepCopy`),
  `ArpgObjectStruct` (`has`, `get`, `getAsObject(key)`, `getAsArray(key)`, `getAsValue(key)`, `add`,
  `addProperty`, `remove`, `keySet`, `entrySet`, `size`; keys keep insertion order), `ArpgArrayStruct` (`get`,
  `add`, `set`, `remove`, `size`, iterable), `ArpgValueStruct` (immutable string, boolean, whole number or
  decimal; `isString/isNumber/isBoolean/isInteger`), `ArpgBufferStruct` (a typed array: `getBufferType`, `size`,
  `getFloat(i)`, `getInt(i)`, `getData()` its little-endian bytes; one decoded from a file is a read-only view into
  the file's bytes, never a copy, so it keeps them alive while it is held; `isBuffer` / `getAsBuffer` on the base),
  `ArpgNullStruct.INSTANCE`. A wrong-type read throws a
  catchable `InternalException` naming both types.
- **Bulk numbers go in typed arrays.** Vertex data, indices and any long list of numbers of one kind are stored as
  an `ArpgBufferStruct` in the smallest component type that holds their range, never as an array of number
  values; code that walks a tree generically checks `isBuffer` before `getAsValue`.
- **Naming:** a loaded root is `arpg`; other trees are `<thing>Arpg` (`blockArpg`, `layerArpg`, `meshArpg`).
- **Constants** for the format, tool and text form live in `EngineSetting` under the `// ARPG ...`
  groups.

## The text form (what you write)

The authoring form of an `.arpg` file is **strict JSON** (RFC 8259, UTF-8). The tool turns it into a sealed file,
and turns sealed files back into it.

- The root must be an object. Allowed values: object, array, string, number, `true`, `false`, `null`.
- A bytes value is written as a string of its base64 behind the reserved marker `$bytes:`
  (`EngineSetting.ARPG_TEXT_BYTES_MARKER`), and any string opening with that marker reads back as bytes, so
  `decode`, `encode`, `export`, `convert` and `verify` carry raw data unchanged.
- A typed array is written as an object whose first key is the reserved `$buffer`
  (`EngineSetting.ARPG_TEXT_BUFFER_KEY`) naming its component type, with `values`, a plain number list, as its only
  other key: `{"$buffer": "float32", "values": [0.5, 1.25, -3]}`. Any object opening with `$buffer` reads back as a
  typed array, so no ordinary object may use that key first. Whole types take whole numbers in their range; float32
  takes any number and prints as the shortest decimal that reads back as the same float (`-3` comes back as
  `-3.0`), so `decode` then `encode` reproduces the file byte for byte. A non-finite float cannot be written as text.
- Rejected: comments, trailing commas, single quotes, unquoted keys, a key repeated in one object, `NaN`,
  `Infinity`, numbers too large for a double. Errors report the line and column.
- A number without `.` or an exponent is stored as a whole number; with either it is a decimal. Write integers
  as `3`, not `3.0`, for int fields. Float fields accept both. Decimals keep their exact double value;
  trailing zeros are not kept (`0.90` comes back as `0.9`).
- Key order is kept exactly as written. `export` and `decode` print two-space indentation with arrays of plain
  values on one line.

## Content types

Each editor schema in `assets/schemas/<Type>.arpg` is the authoritative field list for its content type: every
field's `key`, `type` (`string`, `int`, `float`, `boolean`, `enum`, `object`, `array`, `map`, `raw`), `required`,
`default`, enum `values`, and fixed `length`. The type's Builder is the final authority on how fields are read.

Schemas also carry every rule the Builder enforces, so the editor refuses to save content the game would refuse to
load (`InfoValidationBranch` checks, `InfoIntegrityBranch` gates every save and delete). A string names other content
with `reference` (a schema; or `{"by": sibling, "schemas": {value: schema}}`), `resource` (`{"directory", "naming":
"stem"|"file"|"tile"}`) or `local` (a path in the same entry: `a[]` any element, `a[.]` the referring value's own
element, `m{.}` the referring value's own map entry, `m{}` a map's keys), with `allow` listing accepted values such as
`""` for none; a map names content with `key_reference`; a string naming its own schema's entries, one to a file, may be
`acyclic` (no entry reaches itself through it at any depth; the editor names the loop). Numbers take `min`/`max`
(inclusive) or `above`/`below` (exclusive), `at_least_field`, `one_of` (the numbers allowed) and `index_into` (a
top-level array of the entry the int indexes); a number inside array elements may take `ascending_from` (the first
element holds that value, each later one is above the one before). Lists take `min_count`/`max_count`; an int array may
read as `record`s (`{"slots": [{"key", bounds}...], "span": {"start", "length", "within"}}`: whole records only, each
slot in its bounds, each record's start plus length within a sibling number). Fields take `required_unless`,
`required_when` (`{"key", "values"}`), `conflicts_with`, `distinct` (inside array elements) and `unique` (top level).
A schema may set `reference_form: "name"` (entries registered by bare name), `required_names` (entries the game
cannot start without) and `fixed_entries: true` (the game's own entries: edited and deleted, never made or copied in
the Hierarchy). When a Builder gains a rule, add it to the schema in the same change. Keys a schema does not
declare are shown as ignored and never block a save.

| Schema | Directory under `assets/` | Layout |
|---|---|---|
| Activities, AnimationTrees, Animations, Architectures, AwayLives, Behaviors, Biomes, BoneControls, Brushes, Calendars, Clouds, Constructs, Entities, Features, Furnishings, Instruments, Layouts, Livings, Materials, NoteSets, Passes, Possessions, Races, Recipes, Rigs, Schedules, Seasons, Shaders, ShipStyles, Shortcuts, Songs, SoundCues, Sounds, Sprites, Stamps, TextureAliases, UBOs, Vehicles, Weathers, Worlds | the schema's `directory` (e.g. `biomes`, `processingpasses`) | one entry per file; the path relative to the directory, without extension, is the resource name |
| Blocks, FBOs, Items, PhotoFilters, Threads, Tools | `blocks`, `application/fbos`, `items`, `photofilters`, `application/threads`, `tools` | an array (`blocks`, `fbos`, `items`, `photo_filters`, `threads`, `tools`) of entries, each named by its `name` field |
| Words, Intents, Replies, Phrases, Topics, Traits, Moods, Relations, Verdicts, Scenarios | the same name in lower case (`words`, `intents`, ...) | an array under that same key, each entry named by its `name` field (see `.claude/docs/Dialogue.md`) |
| QuickReplies | `quickreplies` | an array `quick_replies`, each entry named by its `name` field (see `.claude/docs/Dialogue.md`) |
| (no schema) Menus, Meshes, Commands | `menus`, `mesh`, `commands` | read the Builder (`MenuBuilder`, `MeshBuilder`, `RiggedMeshArpgUtility`, `MeshLayoutUtility`, `CommandBuilder`, `SubVoxelArpgUtility`) |
| (no schema, baked) Baked textures | `bakedtextures` | written only by the bake tool (`TextureBakeUtility`), never by hand: see Baked textures below |
| (no schema) Lessons | `lessons` | written only by the dialogue trainer (`DialogueManager.saveLessons`), never by hand |
| (no schema, baked) Tree impostors | `bakedimpostors` | written only by the editor's impostor bake (`TreeImpostorArpgUtility`): `source`, `frames`, `frame_texels`, `height`, `center_y`, `radius`, and `albedo` and `normal` as BC7 chains of the atlas |

Sprite and world companions sit beside their PNG with the same stem (`sprites/menus/Button.arpg` next to
`Button.png`; `worlds/TerraArcana.arpg` next to `TerraArcana.png`). Sound companions sit beside their OGG the same
way (`sounds/interface/Click.arpg` next to `Click.ogg`); a sound without one plays with every default.

## Baked textures

The game never reads a texture image. The bake tool turns the source images under `assets/textures/<pack>/`
(`<Tile>_<alias>.png`, the alias naming the map and channel it fills, `assets/texturealiases/`) into the
block-compressed files it streams, under `assets/bakedtextures/`:

- `tiles/<pack>/<Tile>.arpg`, the definition every tile loads at bootstrap: `source` (the CRC32C of the bake
  version and every source file, names and bytes), `size` (the top tier, the power of two nearest the largest
  source side, held to 128..512), `average` (packed albedo average), `reveal` (`shares` per coverage level,
  `color`, `tintable`), `fallback` (the `albedo`, `normal` and `material` mip chains at 16 texels) and, only for a
  tile with growth, roughness, tint or emissive images, `extra` (its 128-texel chain).
- `tier<size>/<pack>/<Tile>.arpg`, one per tier the tile fills (`tier128` always, `tier256` and `tier512` up to its
  size): its `albedo`, `normal` and `material` chains.

Every map value is bytes: BC7 (albedo, material, extra) or BC5 (normal) blocks, levels from the largest down to one
texel, back to back, rows bottom first. The bake re-bakes only tiles whose `source` checksum changed and removes
baked files no current tile owns:

```
gradlew lwjgl3:bake                    bake every tile whose sources changed
gradlew lwjgl3:bake --args="force"     bake every tile
```

Directly, after the direct compile (`.claude/docs/Build.md`): `java -cp "$S/out:$CP" lwjgl3.Lwjgl3LauncherBake`.
Run it after any change under `assets/textures/` or `assets/texturealiases/`, then `verify assets/bakedtextures`,
and deliver the baked files with the sources. The character editor's Paint mode bakes the tile it saves itself.

## The ARPG tool

Run from the project root. Every path is relative to the root; absolute paths also work.

```
gradlew lwjgl3:arpg --args="decode assets/blocks/TerraArcanaBlocks.arpg"           print a file as text
gradlew lwjgl3:arpg --args="decode assets/blocks/TerraArcanaBlocks.arpg out.json"  write it to a text file
gradlew lwjgl3:arpg --args="encode draft.json assets/clouds/standard/Mist.arpg"    seal text (default: same name)
gradlew lwjgl3:arpg --args="convert <directory>"   seal every .json below the directory, then delete the .json
gradlew lwjgl3:arpg --args="export <directory>"    write a .json copy beside every .arpg (for bulk edits)
gradlew lwjgl3:arpg --args="verify <file-or-dir>"  open every .arpg and report failures (non-zero exit on any)
gradlew lwjgl3:arpg --args="compact <directory>"   rewrite every quad-entry mesh below it in the compact layout
```

Wrap a path containing spaces in single quotes inside `--args`
(`--args="convert 'C:\Users\<name>\Documents\My Games\AdventureRPG'"`). `encode` and `convert` read every sealed
file back and compare it with the source before reporting success. `convert` also migrates old user files: point
it at `Documents/My Games/AdventureRPG`.

If Gradle cannot start, run the tool from a direct compile (see `.claude/docs/Build.md`).

## Producing or changing an asset on request

1. **Find the contract.** Decode the type's schema (`assets/schemas/<Type>.arpg`), decode one or two existing
   files of the same type as templates, and read the type's Builder for anything the schema does not cover.
2. **Draft in text.** Write the strict-JSON text to the scratchpad, never into `assets/`. To change an existing
   asset, `decode` it to the scratchpad, edit that text, and keep every field you were not asked to change.
3. **Seal.** `encode <draft.json> assets/<directory>/<Name>.arpg`. The file name, and its path below the type's
   directory, is the resource name other files reference.
4. **Prove it.** `verify` the new file, `decode` it, and compare against the draft. For array-layout types, check
   the entry's `name` is unique across the directory.
5. **Deliver** the sealed `.arpg` exactly as written; zips preserve its bytes. Never deliver a `.json` inside
   `assets/`, and never reproduce `.arpg` bytes by any other means.

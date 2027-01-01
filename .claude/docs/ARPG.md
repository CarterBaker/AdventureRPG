# ARPG Data Files

The `.arpg` format, `ArpgUtility`, the text form, content schemas, baked textures and the ARPG tool.

---

## Where files live

Every data file is `.arpg`: everything under `assets/`, companions beside their PNG or OGG (same stem), and user files
under `Documents/My Games/AdventureRPG/` (only `Saves`, `Screenshots`, `bin`): `Saves/Characters/*.arpg`,
`Saves/Universe.arpg` (the one clock), `Saves/Planets/<Planet>/` (`Placements`, `Memory`, `Items`, `Edits/<x>_<z>`), `bin/Settings.arpg`,
`bin/EditorSettings.arpg`, `bin/editorLayout/*.arpg`, the workspace `bin/Assets/` (`Images`, `Items`, `Characters`,
...), logs in `bin/Logs`. `.json` is ignored by the engine.

## On disk

`"ARPG"` (4 bytes), format version (1 byte, `ARPG_FORMAT_VERSION`, now 2), CRC32C of the payload (4 bytes, little
endian), payload. Unencrypted, checked by `ArpgIntegrityUtility`; any flipped bit or truncation is rejected.

- Writing is deterministic: unchanged content gives identical bytes.
- **Never hand-write, hex-edit, patch or concatenate `.arpg` bytes.** Only the engine (`ArpgUtility.writeObject`) and
  the ARPG tool make them. `.gitattributes` keeps `*.arpg binary`.
- Bumping the version makes every file unreadable: `export` everything with the old build, `convert` with the new.
- Payload (`ArpgBinaryUtility`): a string table (varint count, each varint length plus UTF-8), then the root. An
  element is a tag byte (`ARPG_TAG_*`) and its body; objects and arrays carry a varint count; keys and strings index
  the table; whole numbers are zigzag varints; decimals a zigzag mantissa plus power-of-ten scale (or 8 raw bytes).
  Bytes (`ARPG_TAG_BYTES`): varint length and raw bytes. Typed arrays (`ARPG_TAG_BUFFER`): a component type byte
  (`ArpgBufferType`: float32, int32, uint16, uint8, int16, int8; new ones only at the end), a varint count, raw
  little-endian values.

## Code

- Everything goes through `engine.util.arpg.ArpgUtility`; never `Files` or readers on a data file.
  - Load: `loadObject` (fatal, game content), `tryLoadObject` (null, user files), `readObject` (catchable, tools).
  - Write: `writeObject` (fatal), `tryWriteObject` (false); both write a temp file and move it into place.
  - Files: `resolveFile`, `resolveCompanionFile`, `toFileName`, `isArpgFile`; scan with `ARPG_FILE_EXTENSIONS`.
  - Fields: `validateString/Int/Float/Boolean/Bytes/Buffer/Array/Object` (required), `getString/Int/Float/Boolean/Enum`
    (default), `getBuffer`, `has*`, `toBuffer`, `toEnum`, `toEnumName` (lower case).
  - Text: `parseText`, `tryParseText`, `formatText`, `formatCompactText` (editor raw field, tool, diagnostics only).
- Trees: `ArpgElementStruct` (`isObject/isArray/isValue/isNull/isBuffer`, `getAs*`, `deepCopy`), `ArpgObjectStruct`
  (insertion-ordered keys), `ArpgArrayStruct`, `ArpgValueStruct`, `ArpgBufferStruct` (a decoded one is a read-only view
  into the file's bytes), `ArpgNullStruct.INSTANCE`. A wrong-type read throws a catchable `InternalException`.
- Bulk numbers (vertices, indices, long lists of one kind) are typed arrays in the smallest component type; generic
  tree walkers check `isBuffer` before `getAsValue`.
- Format, tool and text constants live under the `// ARPG` groups of `EngineSetting`.

## Text form

Strict JSON (RFC 8259); the root is an object. No comments, trailing commas, single quotes, unquoted or repeated keys,
`NaN`, `Infinity`. A number without `.` or exponent is whole: write ints as `3`. Key order is kept.

- Bytes: a string `$bytes:<base64>`. Typed arrays: `{"$buffer": "float32", "values": [0.5, 1.25]}` (`$buffer` first,
  reserved). `decode` then `encode` reproduces a file byte for byte.

## Content schemas

`assets/schemas/<Type>.arpg` is each content type's field list and rule set; its Builder is the final authority. A
schema carries every rule the Builder enforces, so the editor refuses what the game would (`InfoValidationBranch`,
`InfoIntegrityBranch`); a Builder that gains a rule adds it to its schema in the same change. Undeclared keys are
shown as ignored.

- Field types: `string`, `int`, `float`, `boolean`, `enum`, `object`, `array`, `map`, `raw`, with `key`, `required`,
  `default`, `values`, `length`.
- References: `reference` (a schema, or `{"by": sibling, "schemas": {...}}`), `resource` (`{"directory", "naming":
  "stem"|"file"|"tile"}`), `local` (`a[]`, `a[.]`, `m{.}`, `m{}`), `key_reference` on maps, `allow` (e.g. `""`),
  `acyclic`.
- Numbers: `min`/`max`, `above`/`below`, `multiple_of`, `at_least_field`, `one_of`, `index_into`, `ascending_from`.
  Lists: `min_count`/`max_count`, `record`s for packed int arrays; a new list is filled to its `length` or `min_count`
  with defaults, so a default that names something must name something real. Maps: those counts, and the `total` their
  numbers add up to. Fields: `required_unless`, `required_when`, `conflicts_with`, `distinct`, `unique`. Schema-wide:
  `reference_form: "name"`, `required_names`, `fixed_entries: true`, `pairs` (`{"first", "second", "name_join",
  "second_join"}`: an entry holding both lists stands for every pairing the game makes of it, as a two-sided block
  kind does), `pieces` (`{"in", "prefix", "field"}`: an entry whose `field` is filled in is also named in the schema
  `in`, its own name behind `prefix`, as a block that breaks is the item `block:<name>`; a pairing breaks as its first).

| Layout | Schemas |
|---|---|
| One entry per file; the path under the directory, without extension, is the name | Activities, AnimationTrees, Animations, Architectures, AwayLives, Behaviors, Biomes, BoneControls, Brushes, BuildMaterials, Calendars, Clouds, Constructs, Entities, Features, Furnishings, Heraldries, Instruments, ItemPatterns, Layouts, Livings, Materials, Namings, NoteSets, Passes, Planets, Possessions, Races, Recipes, Rigs, Schedules, Seasons, Shaders, ShipStyles, Shipyards, Shortcuts, Songs, SoundCues, Sounds, Sprites, Stamps, TextureAliases, Trips, UBOs, Universes, Vehicles, Weathers |
| An array of entries named by `name` | Atoms, Particles, Substances, Species (lower-case directory and key); Blocks (`blocks`), FBOs (`application/fbos`, `fbos`), Items (`items`), PhotoFilters (`photo_filters`), Threads (`application/threads`), Tools (`tools`), Works (`works`); Words, Intents, Replies, Phrases, Topics, Traits, Moods, Relations, Verdicts, Scenarios, Aspects, Lores, Histories, Talks (lower-case directory and key); QuickReplies (`quick_replies`) |
| No schema: read the code | Menus (`MenuBuilder`), Meshes (`MeshBuilder`, `RiggedMeshArpgUtility`, `SubVoxelArpgUtility`), Commands (`CommandBuilder`) |
| Written only by a tool | `bakedtextures` (bake tool), `lessons` and `taught` (dialogue trainer), `books` (`BookConvert.py`, `BookPipeline.md`), `bakedimpostors` (editor impostor bake), `languages` (the packing script of the training kit, `LanguagePipeline.md`) |

## Baked textures

The game never reads a texture image. Sources `assets/textures/<pack>/<Tile>_<alias>.png` (aliases in
`assets/texturealiases/`) bake into `assets/bakedtextures/`:

- `tiles/<pack>/<Tile>.arpg`: `source` (CRC32C of bake version and sources), `size` (128..512), `average`, `reveal`,
  `fallback` (16-texel chains), and `extra` for growth, roughness, tint or emissive maps.
- `tier<size>/<pack>/<Tile>.arpg`: `albedo`, `normal`, `material` chains per tier.

Maps are BC7 (albedo, material, extra) or BC5 (normal) mip chains, largest first, rows bottom first. Only changed
tiles re-bake; orphans are removed. After any change under `textures/` or `texturealiases/`: `gradlew lwjgl3:bake`
(`--args="force"` for all; directly `java -cp "$S/out:$CP" lwjgl3.Lwjgl3LauncherBake`), then `verify
assets/bakedtextures`, and deliver the baked files with the sources.

## The ARPG tool

From the project root (absolute paths work; quote spaced paths with single quotes inside `--args`):

```
gradlew lwjgl3:arpg --args="decode <file> [out.json]"   print or write a file as text
gradlew lwjgl3:arpg --args="encode <draft.json> <out.arpg>"
gradlew lwjgl3:arpg --args="convert <dir>"   seal every .json below, then delete them
gradlew lwjgl3:arpg --args="export <dir>"    a .json beside every .arpg
gradlew lwjgl3:arpg --args="verify <path>"   open every .arpg, non-zero exit on failure
```

Without Gradle, run `lwjgl3.Lwjgl3LauncherArpg` from a direct compile (`Build.md`).

## Making or changing an asset

1. Decode the schema and one or two existing files; read the Builder for the rest.
2. Draft text in the scratchpad, never in `assets/`; to change a file, decode it and keep every untouched field.
3. `encode` to `assets/<directory>/<Name>.arpg` (the path is the resource name).
4. `verify`, `decode` and compare; for array layouts check the `name` is unique.
5. Deliver the sealed file; never a `.json` under `assets/`.

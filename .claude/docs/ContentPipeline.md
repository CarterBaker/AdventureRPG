# Content Pipeline — Instructions for Claude

The ores, rocks and roots whole blocks hold. `.claude/CLAUDE.md` still applies in full.

---

## What it is

`ContentPipeline` creates `ContentManager`, after the world pipeline (its contents name blocks as hosts). A cell's
content and amount live in its subchunk's content palette, never the block palette. A content's host blocks are an
ID bitmask built once (`RegistryUtility.createIDMask`), so generation tests a host with one bit.

## Where everything lives

| Folder | Holds |
|---|---|
| `content/` | `ContentData`, `ContentHandle` |
| `contentmanager/` | `ContentManager`, `ContentLoader`, `ContentBuilder`, `ContentBufferSystem` (the ContentData UBO, seeded once) |
| `util/` | `ContentUtility` (packing a cell's content short, reveal levels) |

## Who owns each operation

- **Packing and unpacking a content short:** only `ContentUtility`. `ContentSetting.CONTENT_NONE` (zero) holds nothing;
  every reader outside names that constant, not a copy.
- **What a content is made of:** `"made_of"`, required of every content with an `item_texture` and handed to its piece
  (`UniversePipeline.md`).
- **The surface shader's table:** `ContentBufferSystem`, each reveal word packed per vec4 component
  (`EngineSetting.AXIS_X` to `AXIS_W`).

## Settings

`ContentSetting` beside `ContentPipeline`: the content builder keys first, then:

- **Contents.** The ore, rock or root a whole block holds and how much of it, its ID above the amount's bits in one
  short per cell, the same word carried in the geometry meta word above the quad's flags, and the table the surface
  shader reads every content's overlay tile and baked approximation from.
- **Content Defaults.** Every optional field of a content file.
- **Content Pieces.** What a whole block hands out in place of its own pieces when the content it holds breaks into
  pieces, named after the content behind a reserved prefix no item file can produce.

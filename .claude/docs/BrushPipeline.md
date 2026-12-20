# Brush Pipeline — Instructions for Claude

The brush tips every stroking tool stamps with, in the editor and at the game's design table. `.claude/CLAUDE.md`
still applies in full.

---

## What it is

`BrushPipeline` creates `BrushManager`, which owns every brush and the one in use. A brush is only a tip (shape,
hardness, density, spacing, angle, ratio); what a stroke does is the tool's.

## Where everything lives

| Folder | Holds |
|---|---|
| `brush/` | `BrushData`, `BrushHandle` (a live edit replaces the Data in place) |
| `brushmanager/` | `BrushManager`, `BrushLoader`, `BrushBuilder`, `BrushThumbnailBranch` (main thread) |
| `util/` | `BrushField`, `BrushShape` (code enums: a field's key and range, a shape's metric), `BrushUtility` (coverage and spacing) |

## Who owns each operation

- **Coverage of an offset:** only `BrushUtility.resolveCoverage` (the edge eases with `CurveUtility.smoothstep`).
- **Thumbnails:** only `BrushThumbnailBranch`, one stroke along a wave, its density noise from
  `RandomUtility.xorshift`.

## Settings

`BrushSetting` beside `BrushPipeline` (moved out of `ImageSetting`'s old Images And Brushes label): Brush Manager (the
default brush), Brush Loader (the folder), Brush Builder keys, Brush Fields (each field's key, default and range),
Brush Shapes (shape names), Brush Thumbnail Branch (strip size, wave, path step, seed). The stroke scale
`IMAGE_BRUSH_RANDOM_SCALE` stays `ImageSetting`'s; the image pipeline strokes with it too.

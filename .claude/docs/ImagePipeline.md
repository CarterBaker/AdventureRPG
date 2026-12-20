# ImagePipeline

Code guide to `application.bootstrap.imagepipeline`, the image editing framework the editor's painting tools and the
game's design table share. How the editor uses it is in `.claude/docs/ImageEditorPipeline.md`. `.claude/CLAUDE.md`
still applies in full.

---

## Where everything lives

| Class | Does |
|---|---|
| `imagemanager/ImageManager` | Owns every image open for editing; the one entry point (open, close, strokes, fills, layers, history, maps, textures) |
| `imagemanager/ImageEditBranch` | Every change to pixels: brush stamps, relief strokes on normal maps, smoothing, fills, picture stamps; cube map images run across face seams |
| `imagemanager/ImageHistoryBranch` | Undo steps: each pixel's colour before its first change, committed as one step |
| `imagemanager/ImageLayeredBranch` | A layered image's layers, each an image document laid flat into its composite |
| `imagemanager/ImageLayerBranch` | Lays layers flat a rectangle at a time, the one way layers combine |
| `imagemanager/ImageLibraryBranch` | Reads and writes images on disk through a temporary file |
| `imagemanager/ImageMapBranch` | Works a map out of an image through `MapGenerateUtility` |
| `imagemanager/ImageTextureBranch` | Keeps each image's GPU texture current, uploading only the rows a change touched |
| `imagedocument/ImageDocumentInstance` | One open image: its pixels, file, stroke state and cube face anchoring |
| `imagelayer/ImageLayerStackInstance`, `ImageLayeredInstance` | A layered image and its open documents |
| `imagebrush/ImageBrushStruct`, `imagehistory/ImageHistoryStruct`, `imageregion/ImageRegionStruct`, `imagemap/MapGenerateScratchStruct` | What a stroke paints with, one undo step, the box a change touched, the scratch maps are worked in |
| `util/` | `ImageColorUtility` (RGBA8888 mixing, red in the top byte), `ImageMap`, `ImageStroke`, `MapPaintRule`, `MapGenerator`, `MapGenerateOption`, `MapGenerateUtility` |

Constants: `ImageSetting` beside `ImagePipeline`, label Images: the layered images, their strokes, history and maps.
The brush tips and their constants are the brush pipeline's (`BrushUtility`, `BrushSetting`, `docs/BrushPipeline.md`).

## Who owns each operation

- **Strokes:** `ImageManager.beginStroke`, `continueStroke`, `endStroke`; each stamp goes through
  `ImageEditBranch`, every changed pixel recorded for undo and grown into the caller's `ImageRegionStruct`.
- **Maps:** `ImageManager.generateMap` takes the image into the scratch once, then each `MapGenerator` writes its map;
  blurs are two passes of a running box, so their cost holds whatever the radius. Easing uses
  `CurveUtility.smoothstep`; the speckle of a brush uses `RandomUtility.xorshift`, the same sequence every time.
- **Painting a map keeps it in range** by its `MapPaintRule`: colour maps take the paint colour, level maps rise or
  fall by the paint's distance from mid grey, relief maps (normals) are bent by the brush's slope.

## Traps

- **Cube map images:** coordinates are read on the plane of the face an edit is anchored on and run on past its edges
  onto the faces beyond; a stroke from one face to another is drawn on the plane of the face it leaves.
- **Pixels are RGBA8888 with red in the top byte;** use `ImageColorUtility` and the `RGBA_*_OFFSET` channels, never
  hand shifts.
- **Nothing allocates per stamp:** scratch arrays live on the branch and are sized once.

# RenderPipeline

Code guide to `application.bootstrap.renderpipeline`: where everything lives, which method owns each operation, the
data it reads and the traps. `.claude/CLAUDE.md` still applies in full.

---

## What it is

Everything between a submission and the screen: cameras and their UBOs (`CameraManager`), framebuffers (`FBOManager`),
pixel readback (`PBOManager`), the render queue and draw phase (`RenderManager`, `RenderSystem`,
`CompositeRenderSystem`, `FBORenderSystem`) and photo mode's colour looks (`PhotoFilterManager`). `RenderPipeline`
creates them after the window pipeline, cameras before the render manager.

## Where everything lives

| Folder | Holds |
|---|---|
| `cameramanager/` | `CameraManager` (makes perspective and orthographic cameras for a window, `pushCamera`), `CameraBufferSystem` (writes the camera and ortho UBOs once per draw pass) |
| `fbomanager/`, `fbo/` | `FBOManager` (registry, canonical instances, per-window clones, resize), `FBOLoader` (scans `application/fbos`), `FBOBuilder` (data from the file, GL objects on first use), `FBOGLSLUtility`; `FBOData`, `FBOInstance`, `AttachmentStruct`, `FBOSizingStrategy`, `FBODestinationStruct`, `FBOStandInStruct` |
| `pbomanager/`, `pbo/` | `PBOManager` (asynchronous readback), `PBOGLSLUtility`; `PBOInstance` (two slots, alternated) |
| `rendermanager/` | `RenderManager` (the draw phase across windows), `RenderSystem` (one window's queue: depth-sorted batches, screen passes, skinned characters), `CompositeRenderSystem` (instanced composite buffers), `FBORenderSystem` (FBOs onto screens), their GL utilities |
| `render/` | `RenderQueueHandle` (a window's frame queue and pools), `RenderCallStruct`, `RenderBatchStruct`, `CompositeBatchStruct`, `SkinnedBatchStruct`, `MaskStruct` |
| `photofiltermanager/`, `photofilter/` | `PhotoFilterManager`, `PhotoFilterLoader`, `PhotoFilterBuilder`; `PhotoFilterData`, `PhotoFilterHandle` |

Constants: `RenderSetting` beside `RenderPipeline` (FBO Builder, Rendering Pipeline, Camera, Post Processing, SSAO,
Photo Filters); `FBO_CATALOG_PATH`, `PHOTO_FILTER_PATH`, the camera limits (`CameraData`, under `engine/`) and the
GL values in `EngineSetting`'s Internal header.

## Who owns each operation

- **Submit:** `RenderManager.pushRenderCall`, `pushScreenCall`, `pushCompositeCall`, `pushSkinnedCall`. Calls come from
  a pool by cursor (`RenderQueueHandle`), rewound each frame, and sort into batches by target FBO, depth and material;
  nothing allocates per call. A mask is copied into the call, since submitters reuse pooled masks.
- **Draw:** `RenderManager.draw` walks windows: a logical window queues into its OS window's blit queue, an OS window
  flushes its whole queue and swaps. `RenderSystem` binds each batch's shader once, then the material's source UBOs
  through `MaterialData.getSourceUBOArray()`.
- **Composite buffers:** `CompositeRenderSystem` uploads instance data and draws every batch after the depth-sorted
  pass. A buffer's VAO belongs to the GL context that made it, so a released buffer's VAOs are retired and deleted only
  once their own window's context is current.
- **FBOs:** an FBO file holds an `fbos` array; each entry names its `attachments` (`type` color or depth, `format` one
  of `FBO_FORMAT_NAMES`: RGBA8, RGBA16F, RGB16F, RGB8, DEPTH32F), `sizingStrategy` (`WINDOW_RELATIVE` scaled by
  `resolutionScale`, or `FIXED` at `width` and `height`), `clearColor` and the blend and blit flags. The loader keeps
  each file's tree from scan to load, so no file is read twice. `FBOManager.getFbo` builds on first use; `cloneFbo`
  gives a window its own; only OS windows resize the global ones.
- **Onto the screen:** `FBORenderSystem.pushFbo` queues an FBO with its layer and destination rectangle; `pushBlits`
  blits them in order through the blit material. `pushFboToTarget` gathers several FBOs into another first.
- **Capture and stand-ins:** a window given a capture target has every layer it pushes gathered into that target, in
  order, just before its OS window draws, so a recording reads exactly what the window shows. A window given a stand-in
  has its layers gathered into a target of its own instead of being shown, and the stand-in, drawn from its model once
  every layer is in, is shown and captured in their place.
- **Readback:** `PBOManager.capture` and `captureFbo` read the slot queued longest ago while queueing the next, so a
  read never stalls the GPU; `tryRetrieve` maps it when ready.
- **Photo filters:** each file lists `photo_filters`, each with `name`, `display_name`, `contrast`, `vignette`, `grain`
  and an optional `matrix` of three rows of red, green, blue and offset, one per output channel (the identity when
  absent). `none` is the plain filter photo mode opens on.

## Traps

- **An unknown attachment format fails loudly** at load; there is no default to RGBA8. Add a format to both
  `FBO_FORMAT_NAMES` and `FBO_FORMAT_VALUES` and to the FBOs schema's enum.
- **Depth attachments are always 32-bit float** (`DEPTH32F`); the format name says so.
- **VAOs and FBO completeness are per context.** Never delete a composite VAO from another window's context.
- **`render()` pushes, `draw()` draws.** Submitting from `draw` is out of phase.

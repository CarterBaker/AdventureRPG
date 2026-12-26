# ShaderPipeline

Code guide to `application.bootstrap.shaderpipeline`: where everything lives, which method owns each operation, the
data it reads and the traps. `.claude/CLAUDE.md` still applies in full. The shaders themselves are under
`assets/shaders/` (see Shaders, below).

---

## What it is

The GPU's raw materials, in the order `ShaderPipeline` creates them: compiled shader programs (`ShaderManager`), the
uniform blocks they read (`UBOManager`), every texture tile and its streaming (`TextureManager`), then what is built on
them: materials (`MaterialManager`), sprites (`SpriteManager`) and full-screen passes (`PassManager`). Every one is a
palette of handles with IDs assigned in registration order (`RegistryUtility`), loaded by its loader at bootstrap or on
request, and handed out as an Instance where each user needs its own copy.

## Where everything lives

| Folder | Holds |
|---|---|
| `shadermanager/` | `ShaderManager` (the palette), `ShaderLoader` (scans `assets/shaders/`, parses every GLSL source, assembles programs a few a frame), `ShaderBuilder` (sources and programs from `.arpg` descriptors), `ShaderGLSLUtility` (GL calls, preprocessing, include stitching), `ShaderParserUtility` (comment and directive stripping, directive parsing) |
| `shader/` | `ShaderData` and `ShaderHandle` (a compiled program, its uniforms and UBO blocks), `ShaderSourceStruct` (bootstrap-only parse record of one GLSL file), `ShaderType` |
| `ubomanager/`, `ubo/` | `UBOManager` (lifetime, binding points, uploads), `UBOLoader`, `UBOBuilder`, `UBOGLSLUtility`; `UBOData`, `UBOHandle`, `UBOInstance` |
| `uniforms/` | `UniformType` (each GLSL type's std140 alignment, size and writer), `UniformUtility` (std140 layout, attribute construction, ARPG value parsing), `ShaderSettingUtility` (the shader token settings indexed by name once, a value read from that index as an int or a GLSL literal), `UniformStruct`, `UniformData`, and the `<GlslType>Uniform` family under `matrices/`, `matrixarrays/`, `samplers/`, `scalararrays/`, `scalars/`, `vectorarrays/`, `vectors/` |
| `texturemanager/`, `texture/` | `TextureManager`, `TextureLoader` (baked packs), `TextureBuilder` (one tile definition), `TextureStreamBranch` (what is resident), `TexturePoolBranch` (the GPU arrays), `TextureBakeUtility` and `TextureCompressionUtility` (the bake tool), `TextureGLSLUtility`; tile records and bootstrap font atlas structs |
| `materialmanager/`, `material/` | `MaterialManager`, `MaterialLoader`, `MaterialBuilder`; `MaterialData`, `MaterialHandle`, `MaterialInstance` |
| `spritemanager/`, `sprite/` | `SpriteManager`, `SpriteLoader`, `SpriteBuilder` (companion file: nine-slice border and stretch), `SpriteGLSLUtility`; `SpriteData`, `SpriteHandle`, `SpriteInstance` |
| `passmanager/`, `pass/` | `PassManager`, `PassLoader`, `PassBuilder` (material plus mesh, `util/PlanarPass` by default); `PassData`, `PassHandle`, `PassInstance` |

Constants: `ShaderSetting` beside `ShaderPipeline`, labels Shader Setting Tokens, Shader Builder, UBO Builder,
Texture Compression, Texture Bake, Texture Streaming, Material Builder, Sprite Builder and Pass Builder. Asset folders
(`SHADER_PATH`, `UBO_PATH`, `MATERIAL_PATH`, `SPRITE_PATH`, `PASS_PATH`, `BAKED_TEXTURE_PATH`) and every GL value are in
`EngineSetting`'s Internal header.

## Who owns each operation

- **Compile a program:** `ShaderLoader` queues every `.arpg` program descriptor (`vert`, `frag`, optional `tcs` and
  `tes`, `SHADER_KEY_*`); `ShaderBuilder.buildProgram` resolves each stage's source, gathers its includes post-order,
  and `ShaderGLSLUtility.preprocessShaderSource` stitches includes once each, joined by
  `SHADER_GLSL_INCLUDE_SEPARATOR`, after a `#define ENGINE_<NAME> <literal>` for every
  `SHADER_GLSL_SETTING_TOKEN_PATTERN` token the program uses (`appendSettingDefines`). Each source file is read once:
  `ShaderBuilder.parseShaderFile` keeps its body on its `ShaderSourceStruct` with comments, `#version` and `#include`
  lines stripped, and every program that includes it stitches that body. Token values come from
  `ShaderManager.getSettingName2SettingValue()`, an index of every field of the token Setting classes that
  `ShaderSettingUtility.indexSettings` builds once at boot (a name two classes hold fails there); a token is a map
  read, never a reflective lookup.
  An include that cannot be found throws, naming the file that asked for it. Uniforms and blocks are found by parsing
  the text with the precompiled `SHADER_GLSL_*_PATTERN`s, never by asking the driver per frame.
- **UBOs:** a block is declared once in `assets/ubos/` (`blockName`, `binding`, `uniforms` of `name`, `type`, `count`;
  an array's `count` names the Setting int that sizes it, read from the settings index by `ShaderSettingUtility.resolveInt`);
  `UBOManager` lays it out in std140 (`STD140_BLOCK_ALIGNMENT`, `UniformUtility`), owns its binding point and uploads.
  `createUBOInstance` gives a user its own buffer. `bindBuffersForCurrentContext` re-asserts every binding when a GL
  context is made current, since bindings are per context.
- **Materials:** `MaterialBuilder` reads `shader`, `ubos` and `uniforms` (each uniform's `value`), the uniforms
  cloned from the compiled shader so a material can set only what it names. `MaterialData` keeps its source UBOs both
  as a map and as the array `getSourceUBOArray()` the render loop walks, built once and shared by every clone, so a
  draw never copies the map. `cloneMaterial` hands out a `MaterialInstance`.
- **Uniform values from data:** `UniformUtility.applyFromArpgObject` sends an array or a single value by the
  uniform's count; elements parse through one `parseElement` switch on `UniformType`, so a new type is one case.
- **Textures:** every baked tile definition loads at bootstrap (`TextureLoader`, one pack a load), its fallback maps
  filling the fallback arrays; tiers stream after (below). `applyTileBake` takes a tile the editor just baked.
- **Baked maps:** a pipeline that bakes a map in code uploads it through `TextureManager.createFloatTexture2D` (32-bit,
  for maps the CPU reads the same way, such as the sea noise) or `createHalfFloatTexture2D` (16-bit, for GPU-only detail
  such as the water detail noise, the caustic phase table and the sky noise), one to four channels.
- **Sprites:** `SpriteLoader` reads each image and its companion once (`SpriteBuilder.loadCompanionArpg`, `parseBorder`
  with `SPRITE_BORDER_*`, `parseStretch`); `cloneSprite` and `releaseSprite` pair.
- **Passes:** `PassBuilder` resolves `material` and `mesh` by name; `clonePass` gives each user its own material and
  model.

## Texture streaming

- **Pools are fixed.** `TexturePoolBranch` allocates one block-compressed array per tier and map once, sized from the
  texture quality setting, never grown. Slot N of a tier holds the same tile in every map's array; layer 0 of each
  array is the reserved sentinel. The lookup texture maps a tile ID to its slots in two words: the base and middle
  tier slots, then the top tier slot, the extra layer and the fallback layer (`TEXTURE_LOOKUP_*`). The layout must
  match `assets/shaders/includes/TileTextures.glsl`.
- **Users register what they need.** A loaded chunk, a spawned entity or an open inventory registers its tiles with
  its bounds (`TEXTURE_USER_BOUNDS_*`) through `TextureStreamBranch`; tiers load by distance under a per-frame budget
  on the thread pipeline (`TextureLoadStruct`, a fixed set reused), and when a tier is full the slot released longest
  ago goes first. Unreferenced base slots are filled so the base tier is never empty; bootstrap fills it. Distance is
  measured from the viewer `PlayerManager` pushes each frame (`TextureManager.pushTextureStreamViewer`: position,
  velocity, field of view and window height); the branch reads no other pipeline, and a frame with no push (the
  launcher, a menu) streams with no viewer.
- **Compression.** BC7 mode 6 for colour and packed maps, BC5 for normal maps, as the GPU reads them
  (`TextureCompressionUtility`, one `TextureCompressionScratchStruct` per caller).
- **The bake** (`TextureBakeUtility`, run by `lwjgl3:bake`) writes under `bakedtextures/` from the sources under
  `textures/`: one definition per tile (its average, reveal, fallback and extra maps) and one file per tier it fills.
  Mips are box-filtered (`TEXTURE_MIP_*`); sources below the base tier are upscaled nearest-neighbour. See
  `.claude/docs/ARPG.md`, Baked textures.

## Shaders

Every value a shader reads has one clear source and passes through clean; no value is typed in two places.

- **A frame or state value from a system** (the camera, the sun, the wind, the weather, the clock) is written by that
  system into its own UBO, grouped by the system that owns it, and read there.
- **A player setting** reaches the GPU in the `SettingsData` UBO.
- **An engine constant shared with Java** (a bit layout, a count, a grid size, a texel layout, a seed) is an
  `ENGINE_<NAME>` token naming the field, injected as a `#define` at compile time; a float use of an int token is
  `float(ENGINE_X)`, an unsigned one `uint(ENGINE_X)`, and an array sized by one is `[ENGINE_X]` in both the GLSL and
  the UBO's `count`. Only the classes in `ShaderSetting.SHADER_TOKEN_SETTING_CLASSES` (`EngineSetting` and the
  pipeline Setting classes) are searched, never a context's settings; a pipeline that moves its constants out adds
  its class there.
- **A GLSL const may be derived from tokens** (a mask from a bit count, a share from a count) but never repeats a value.
- **A tweakable look value the shader alone owns** is a named `const` at the top of the file or include that owns it,
  named for its owner (`WATER_`, `CLOUD_`, `TREE_LEAF_`, `HUD_`).
- **Mathematical identities stay inline:** 0, 1, 0.5, 2, smoothstep's `3 - 2f`, an average's quarter, a quad's four
  corners, bit positions and array indices. A published algorithm's constants (a hash's primes, a phase function, the
  Bayer matrix, Rec. 601 and 709 luma weights) are named consts in the one include that holds the algorithm.
- **Per-material values are material uniforms; per-draw values are loose uniforms,** both set through the material or
  the draw, never through a UBO.
- **A value or a function more than one shader uses lives once,** in the shared include they all read: `Angles` (pi
  and its fractions), `FaceDirection` (face ordinals and normals), `PackedColor`, `OrderedDither`, `Luma`,
  `GlobeFace` (which face and texel of a planet's map a direction falls on), `SpaceGlobes` (the pictures of every
  planet, read by the sky and the editor's star map), `sky/util/StarField` (the stars `StarManager` wrote into
  `u_starSky`), `SpaceFade` (how far a surface on the ground
  has given way to the planet's globe as a ship leaves its sky: anything lying on the ground writes it to its alpha),
  `RotatedGrid`, `MaterialSpecular` (dielectric reflectance and the specular power range), `ScreenPass` (the pass
  depth), `MoonLightData` (the moon's tint), `WindData` (the calm heading), `TileTextures` (the alpha cutoff),
  `CloudShadow` (the sun's visibility through cloud), `NoiseUtility` (hashes, dithering and value noise; noise that
  tiles or never moves is baked and read instead); the character shading models each sit in their own include under
  `characters/shading/` (one formula a file: skin, layers, eye, hair, tint, flat, mouth), and
  `characters/includes/CharacterSevered.glsl` closes a cut with painted flesh and bone where a line of sight passes
  through it, no mesh made; in the editor,
  `editor/includes/` holds `GlobeView`, `BrushTip`, `WorldMapOverlay`, `MarkerShape`, `CanvasBackdrop`,
  `OverlayLine` and `ViewerLight`, the one light every editor viewer draws by.
- **Identical stage files collapse to one** under `util/` (`ScreenPassShader.vsh`, `ViewRectShader.vsh`,
  `VertexColorShader.fsh`, `UniformColorShader.fsh`, `BlitShader`, `PlanarPassShader.vsh`),
  which the descriptors point to; a descriptor may name any stage file, so two programs share a stage by naming it.
- **Layout:** a stage file opens with `#version`, a blank line, then its one `/* */` paragraph saying what it draws;
  an include opens with its paragraph. Then includes, uniforms and inputs, consts, functions and `main`, each group
  set apart by one blank line, 4-space indents and 120 columns, the same blank-line rules as the Java. No other
  comments and no include guards: the stitcher includes each file once.

## Traps

- **A uniform's location of -1 is normal:** the driver dropped it as unused; `push()` does nothing.
- **Program assembly runs a few a frame.** A program asked for before it is built is requested and ready next frame
  (`ShaderManager.request`); never block on it.
- **Bindings are per GL context.** A new or switched context must call `UBOManager.bindBuffersForCurrentContext`.
- **Material uniforms take only `value`.** Type and count come from the shader; there is no override in data.
- **`TileTextures.glsl` and the lookup layout change together,** in the same delivery.
- **GLSL reserves more names than it seems.** `noise1` to `noise4` are built-in functions and `flat`, `smooth`,
  `sample` and `patch` are keywords: a function or variable by one of those names fails to compile.
- **An `ENGINE_` token names a real field.** A token no listed Setting class holds, one two classes hold, or a
  non-finite value throws as the program compiles; rename the field and every token together.
- **Several descriptors may share one stage file.** Changing a shared stage (`util/`) changes every program naming it.
- **The block bevel has two radii and they move together** (`surface/includes/Bevel.glsl`). Vertices stand every quarter
  block, so a bevel has one row of them on its edge and one behind it. `gatherAtFolds` slides that second row to
  `BEVEL_ROW_DISTANCE`, just past `BEVEL_RADIUS` by more than the step the normal is measured over
  (`HEIGHT_FD_EPSILON_BLOCKS`): any nearer and the row's normal tips into the curve, and the whole face shades round
  again. Keep the row over an eighth of a block from the edge, where `SnowGround.glsl` still reads the right column.
  Anything that moves a vertex must read only the sub-blocks around it, never the patch, or seams open.

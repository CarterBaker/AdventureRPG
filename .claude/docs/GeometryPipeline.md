# GeometryPipeline

Code guide to `application.bootstrap.geometrypipeline`: where everything lives, which method owns each operation, the
data it reads and the traps. `.claude/CLAUDE.md` still applies in full.

---

## What it is

The home of every mesh the engine draws: GPU buffers and layouts (VAO, VBO, IBO), loaded meshes and rigs, the rigged
mesh format and its packed vertex data, sub-voxel models and their greedy mesher, the world's generated geometry
(terrain, partial blocks, liquids, trees, distant terrain), the packed quad records terrain and water draw from, and the
instance buffers composites and skinned characters draw through. `GeometryPipeline` creates its managers in dependency
order: VBO, IBO and VAO, then the quad buffers, the rig manager before the mesh manager (rigged meshes need their rig),
sub-voxels, models, dynamic geometry, then the composite and skinned buffers. Every kind of mesh is built here, each a
branch or utility; other pipelines only ask for it and draw it through their own render systems (their bridges).

## Where everything lives

| Folder | Holds |
|---|---|
| `vbomanager/`, `vbo/` | `VBOManager` (registry, runtime VBOs, removal), `VBOBuilder`, `VBOGLSLUtility`; `VBOData`, `VBOHandle`, `VBOInstance` |
| `ibomanager/`, `ibo/` | `IBOManager`, `IBOBuilder`, `IBOGLSLUtility`; `IBOData`, `IBOHandle`, `IBOInstance` |
| `vaomanager/`, `vao/` | `VAOManager` (layout templates, per-window clones: a VAO belongs to the GL context that made it), `VAOBuilder` (the `vao` field: sizes, a named layout, or the rigged layout), `VAOAttributeUtility`, `VAOGLSLUtility`; `VAOData`, `VAOHandle` (layout only), `VAOInstance` (a live GL object) |
| `meshmanager/`, `mesh/` | `MeshManager` (palette, `request`, runtime meshes, rigged mesh parse, build and in-place rebuild), `MeshLoader`, `MeshBuilder` (static quad expansion, rigged and sub-voxel dispatch), `RiggedMeshArpgUtility` (the rigged file format), `RiggedMeshGeometryUtility` (shared packed vertices, smooth normals, morph entries), `RiggedMeshGLSLUtility` (morph texture), `PaintedMeshBranch` (a painted item's or an item part's mesh, its corners shared, its normals smooth and its textures swapped as asked), `PrimitiveMeshBranch` (built-in shapes), `ShapeMeshBranch` (the sphere, cube, cylinder and plane previews pad to a VAO's stride, `createShapeMesh`), `QuadExpansionStruct`, `RiggedMeshScratchStruct`; `MeshData`, `MeshHandle`, `MeshInstance`, `MeshZone`, `RiggedMeshStruct` |
| `rigmanager/`, `rig/` | `RigManager` (palette, `request`, `updateRig`, detached rigs for previews), `RigLoader`, `RigBuilder`; `RigData`, `RigHandle`, `RigBoneStruct`, `RigIkChainStruct`, `RigSpringChainStruct`, `RigColliderStruct`, `RigColliderShape`, `RigPartStruct`, `BoneSliderChannel` |
| `subvoxelmanager/`, `subvoxel/` | `SubVoxelManager` (the one greedy mesher `meshGrid`, item-format meshes, raycasts, the format), `SubVoxelGridMeshUtility` (the mesher), `SubVoxelMeshUtility` (faces into item vertices), `SubVoxelRaycastUtility`, `SubVoxelArpgUtility` (the sub-voxel file format), `SubVoxelMeshAsyncContainer` (per-thread mesher scratch), `VehicleMeshBranch` (a vehicle's hull and parts); `SubVoxelGridStruct`, `SubVoxelModelStruct`, `SubVoxelPartStruct`, `SubVoxelQuadListStruct`, `SubVoxelHitStruct` |
| `dynamicgeometrymanager/`, `dynamicgeometry/` | `DynamicGeometryManager` (entry for world geometry builds), `GeometryBuildManager` (one subchunk's build), `FullGeometryBranch`, `PartialGeometryBranch`, `ComplexGeometryBranch`, `LiquidGeometryBranch`, `SurfaceEmissionBranch`, `SubCellSampleBranch`, `TreeGeometryBranch` (a chunk's trees), `TreeShapeMeshBranch` (one tree whole, for viewers and falling trees), `MacroMeshBranch` (distant terrain tiles), `DynamicGeometryType`, the async containers (`DynamicGeometryAsyncContainer`, `TreeGeometryAsyncContainer`, `TreeShapeMeshAsyncContainer`); `SubCellGridStruct`, `MacroStandInStruct` |
| `util/` | `OverlayMeshUtility` (the editor overlays' dot and line quads: `appendDot`, `appendLine`) |
| `dynamicgeometrymanager/util/` | `TreeMeshUtility` (wood and leaf vertices, hiders), `TreeModelUtility` (coarser tiers as boxes), `TreeRasterUtility` (a tree's nodes onto a sub-voxel grid), `TreeStandInUtility` (macro stand-ins), `VertBlockNeighbor3Vector` |
| `dynamicpacket/`, `dynamicmodel/` | `DynamicPacketInstance` (a subchunk's, chunk's or mega's float vertices per material), `DynamicPacketState`, `DynamicModelHandle` |
| `quadpacket/`, `quadbuffermanager/`, `quadbuffer/` | `QuadPacketInstance` (packed int quad records per material), `QuadRecordUtility` (the record layouts), `QuadBufferManager` (buffer textures the shaders pull records from); `QuadBufferData`, `QuadBufferInstance` |
| `modelmanager/`, `model/` | `ModelManager` (a mesh drawn with a material); `ModelInstance` |
| `compositebuffermanager/`, `compositebuffer/` | `CompositeBufferManager` (instanced buffers), `CompositeBufferGLSLUtility`; `CompositeBufferData`, `CompositeBufferInstance` |
| `skinnedbuffermanager/`, `skinnedbuffer/` | `SkinnedBufferManager` (bone palettes and appearance rows per skinned draw), `SkinnedBufferGLSLUtility`; `SkinnedBufferData`, `SkinnedBufferInstance`, `SkinnedAppearanceStruct`, `SkinnedBoneMaskStruct`, `SkinnedOverlayStruct`, `SkinnedVariantStruct`, `SkinnedVariantUtility`, and the enums `SkinnedColor`, `SkinnedDetail`, `SkinnedMaskMode`, `SkinnedOverlay` |

Shared math the pipeline uses lives in the math library: `TransformUtility` (local and world bone transforms) and
`NormalUtility` (packing normals), `Direction3Vector.LATERAL`, `Matrix4.writeAffineRows`.

Constants: `GeometrySetting` beside `GeometryPipeline`, one label to a class or file kind: Sub-Block, Sub Cell Sample,
Quad Records, Rigged Mesh, Sub-Voxel Model, Mesh Files, Rig Files, Rig IK, Bone Sliders, Skinned Variants, Sub-Voxel
Files, Primitive Mesh, Shape Mesh (`SHAPE_MESH_*`), Overlay Mesh, Macro Mesh, Rendering Pipeline, Mesh Limits. Tree mesh values sit in
`WorldSetting`, as the tree generator reads them too.

## Who owns each operation

- **Load:** `MeshLoader` and `RigLoader` scan; bootstrap loads the names the engine settings list, everything else
  through `MeshManager.request` and `RigManager.request` on first ask. IDs are given at load, in registration order.
- **Static meshes:** a file names its `vao`, `vbo` and `ibo`, and a quad mesh's `mesh` object lists `vertices` once and
  `quads`, four vertex indices each; `MeshBuilder.expandQuads` turns them into vertex and index buffers (`QUAD_INDEX_CORNERS`).
- **Rigged meshes:** `RiggedMeshArpgUtility.parse` reads the `mesh` object into a `RiggedMeshStruct`;
  `RiggedMeshGeometryUtility` shares every identical packed vertex through one hash table and packs it as the rigged
  VAO reads it (`RIGGED_MESH_VERTEX_*` slots: position, UV, bones, weights, normal, morph start and count, zone and
  tile, masks). `MeshManager.updateRiggedMesh` rebuilds a registered handle in place, so every view shows an edit at
  once; `toRiggedMeshArpg` writes it back, keeping every other field and the key order of the source file.
- **Rigs:** `RigBuilder` parses bones parent first, IK handles, spring chains, colliders, parts, poses and `follows`.
  `RigManager.updateRig` replaces a rig's data in place while the bones it loaded with keep their names, order and
  parents; later bones may come and go, counted in the structure revision.
- **Sub-voxels:** every sub-voxel surface (items, vehicles, trees) meshes through `SubVoxelManager.meshGrid`, a greedy
  mesher on per-thread scratch, into a `SubVoxelQuadListStruct` free of any vertex format; the caller lays the quads
  into its own layout. `SubVoxelArpgUtility` reads and writes the `subvoxels` block, merging cubes and walls greedily.
- **World geometry:** `DynamicGeometryManager.buildSubChunk` hands one subchunk to `GeometryBuildManager`, which samples
  its cells and shell (`SubCellSampleBranch`) and routes each cell by `DynamicGeometryType` to its branch. Terrain and
  water write packed quad records (`QuadPacketInstance`); partial and complex blocks write float vertices
  (`DynamicPacketInstance`). `buildTrees` meshes a chunk's trees; `MacroMeshBranch` builds distant terrain tiles.
- **Snow on the ground:** a top face open to the sky carries a flag and how the ground steps at its edges in its record;
  the depth is added on the GPU, so weather never rebuilds a mesh (`WeatherPipeline.md`).
- **Merging:** a chunk or mega merges its children's packets: `QuadPacketInstance.reserve` every source, then
  `commitReserve` once, then `merge` shifts each record's position word with one add. Texture tiles travel with the
  packet so texture streaming knows what to keep.
- **Skinned draws:** `SkinnedBufferInstance` writes each draw's bone palette (`Matrix4.writeAffineRows`) and appearance
  row; `SkinnedBufferManager.upload` sends it once per frame.
- **No world, no air block.** `DynamicGeometryManager.bindBlockManager` caches the air block's geometry type when the
  world pipeline binds its blocks, and `SubCellSampleBranch.start` reads it from there. An engine without a world
  pipeline (the launcher) never binds blocks, so nothing reads a missing air block at startup.

## Structs kept

The Structs here are the chain's exceptions: working models handed between the format, the editors and the builders
and never registered (`RiggedMeshStruct`, `SubVoxelModelStruct`, `SubVoxelGridStruct`), per-thread or per-build
scratch (`RiggedMeshScratchStruct`, `SubCellGridStruct`, `SubVoxelQuadListStruct`, `QuadExpansionStruct`,
`MacroStandInStruct`), immutable records inside a Data (`RigBoneStruct` and the rig's IK, spring, collider and part
records; `SkinnedOverlayStruct`, `SkinnedVariantStruct`), packed per-draw rows (`SkinnedAppearanceStruct`,
`SkinnedBoneMaskStruct`, whose `SEVERED` mode keeps some bones and carries the cuts of a parted body, two texels each
after the spring mask), the two pairs of texture tiles a worn model shows in place of its painted ones
(`SkinnedTileSwapStruct`, one texel in the appearance's variant) and a ray's result (`SubVoxelHitStruct`).

## Setting notes

- **Quad Records.** The packed per-quad records terrain and water draw from, pulled by their shaders from a buffer
  texture with no vertex attributes. Word 0 of every layout is the quad's position in sub-blocks from its draw's
  origin, so merging shifts a record with one add. A solid record carries the geometry meta word, the content its block
  holds above the meta's flags, the coverage word below the tile's ID (`QUAD_RECORD_TILE_SHIFT` up, so a tile ID fits in
  sixteen bits), then one stream of 24-bit words (four corner tints, four low and four high edge words) packed four
  words to three ints. A liquid record carries its face, extents, level and tidal flag in one word. Layouts must match
  `includes/QuadRecord.glsl`.
- **Rigged Mesh.** A face's UV flag in a mesh file: the lowest bit marks the UVs as its own, the four above it its
  pinned corners.

## Traps

- **A half-built ship is one mesh.** `VehicleMeshBranch.buildCourseMeshes` sorts its quads by piece
  (`SubVoxelQuadListStruct.sortByPart`) and hands back where each piece's indices end; the draw stops there
  (`ModelInstance` `drawnIndexLimit`), so a piece going on rebuilds nothing.
- **Sub-voxel meshing allocates nothing.** `SubVoxelModelStruct` lays out each wall axis's base, strides and limits
  once (`layoutWalls`) so a wall lookup is arithmetic; `VehicleMeshBranch` clears and reuses one scratch grid for
  hull and parts (only the solid grid a vehicle keeps is new); `SubVoxelMeshUtility.emitQuads` reserves the exact
  vertex and index count once; the pocket and wall writers fill the manager's scratch arrays.
- **One format each.** Rigged meshes have only the `mesh` layout and static meshes only `vertices` and `quads`; an old
  file fails loudly. There is no conversion path and no ARPG tool command for meshes.
- **The packed vertex slots, the rigged VAO and `includes/` must agree.** Change `RIGGED_MESH_VERTEX_*`,
  `RIGGED_MESH_ATTRIBUTE_*` and the shader's unpacking together.
- **Rigged meshes carry baked `normals`.** All 40 shipped ones do (`RiggedMeshArpgUtility.write` bakes them on every
  save); a file without them still computes them at load, so a mesh written by anything else costs that work.
- **A VAO is per GL context.** Draw through `VAOManager.getVAOForWindow`, never a handle's template.
- **Sub-voxel scratch is per thread.** Call `meshGrid` with the caller's own quad list; never share one across threads.
- **`DynamicGeometryManager` binds world managers late** (`bindBlockManager` and the rest), as the world pipeline is
  created after geometry; never `get` them in its `get()`.
- **Tree wood quads are tested against leaf hiders** with scratch the caller's container owns
  (`getWoodCorners`, `getWoodBounds`, `getWoodCell`), so meshing a tree allocates nothing.

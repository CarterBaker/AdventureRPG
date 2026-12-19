# AnimationPipeline

Code guide to `application.bootstrap.animationpipeline`: where everything lives, which method owns each operation, the
data it reads and the traps. `.claude/CLAUDE.md` still applies in full.

---

## What it is

The animation clip palette. A clip is a self-contained, rig-bound set of curves: one curve to each axis of each bone
channel (position, rotation, scale) and one to each morph target it keys. Playback, blending, IK, springs and the
animation trees live with the entity that plays them (`entitypipeline`, `AnimationStateHandle`); rigs live in the
geometry pipeline (`.claude/docs/GeometryPipeline.md`). `AnimationPipeline` creates `AnimationManager` alone.

## Where everything lives

| Folder | Holds |
|---|---|
| `animationmanager/` | `AnimationManager` (palette, `request`, `updateClip`, `buildPreviewClip`, `collectPoseClips`), `AnimationLoader` (scans `assets/animations/`), `AnimationBuilder` (one clip file into data and a handle) |
| `animation/` | `AnimationClipData`, `AnimationClipHandle`, `AnimationChannel` (position, rotation, scale and their curve slots), `BoneTrackStruct`, `MorphTrackStruct`, `AnimationClipUtility` (sampling) |
| `util/` | `AnimationCurveArpgUtility` (a curve's keys and handles read from and written to a file) |

Constants: `AnimationSetting` beside `AnimationPipeline` (Rig Springs, Spring Wind, Rig Colliders, Rig Parts, Face
Animation, Animation Fields, Animation, Animation Poses). The curve solver's and slerp's tuning, read by the math
library, are `EngineSetting`'s (Mathematics).

## Who owns each operation

- **Load:** `AnimationLoader` scans; clips load on request through `AnimationManager` the first time a name is asked
  for. IDs are given at load.
- **Build:** `AnimationBuilder` validates every bone name against the clip's rig and resolves tracks to bone indices
  once; keys must rise strictly in time. Duration is derived from the latest key, morph curves included, never
  authored. `parts` groups the tracks a joined body part brought; a bone is keyed once, in the clip's own tracks or in
  one part, and a part naming a bone the rig does not hold is left out whole.
- **Sample:** `AnimationClipUtility.sampleClip` writes a bone's position, rotation and scale offsets from the bind pose into
  caller-owned vectors at a phase; `sampleMorph` gives a morph's weight. A looping clip's curves run round their seam,
  a one-shot's ease into their holds; an axis with no curve holds its channel's default.
- **Edit:** `updateClip` rebuilds a registered clip in place; `buildPreviewClip` builds an unregistered clip an editor
  is changing. Cross-fades belong to the animation tree nodes that play a clip, never the clip.
- **Poses:** a clip under a `poses` folder is a still pose; `collectPoseClips` lists those made for one rig.

## Setting notes

- **Rig Springs.** Chains of bones a rig simulates instead of keying, stepped in substeps no longer than the step, at
  most the step count per update and no more time than the delta allows, reset when a body travels farther than the
  reset distance in one update; a joint swings at most the angle whose cosine is given from the way the pose holds its
  bone; their stiffness, damping, gravity, drag and radius stay within these ranges, a chain naming no radius as thick
  as the default.
- **Spring Wind.** The share of the wind's speed the air moving past a body carries into its springs' drag, and the
  gusts it swells and eases in on the wind's own clock (speed, swell, the share of the wind still blowing between
  gusts), as the hair shader's gusts do.
- **Rig Blending.** Turns closer than the angle whose cosine is given are blended straight and normalised, where slerp
  would divide by almost nothing.
- **Rig Colliders.** Spheres and capsules a rig's bones carry for its spring chains to rest against, at most the count
  given per rig, each a radius up to the maximum; a bone's segment is pushed out only where it meets a collider at
  least the share given of the way from its joint above, the rest of the push left to that joint.
- **Rig Parts.** Names the editor keeps for its own layers.
- **Face Animation.** A race's expressions are clips by name: the one named blink plays by itself, once at a
  pseudo-random moment in every interval of a length each character draws between the two given, its clip closing the
  lids fully at the phase given; any other fades in and out over the fade given, a looping clip playing on and any
  other held at its end; the salt seeds each character's blinks.
- **Curves.** Keys closer together than this are one key, and a Bezier segment is solved for a moment in at most this
  many steps, to within this share of a second.
- **Animation Fields.** The keys of a clip, its bone channels' curves, each axis's keys and their handles (a moment
  and a value from the key), and its morph curves.

## Traps

- **Tracks are indexed by bone.** `boneTracks[boneIndex]` is null for a bone the clip does not move, and a bone added
  to the rig after the clip was built has no track; never look a track up by name at run time.
- **Morphs are named, not indexed,** since every mesh numbers its morphs its own way: whoever plays the clip resolves
  the names against its mesh.
- **Sampling never allocates.** Pass the caller's own vectors.

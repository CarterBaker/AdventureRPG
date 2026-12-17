/*
 * Where macro terrain stands: at its own height, sunk a little where it meets the chunk grid's rim, the way a
 * terrain LOD hangs a skirt under its finer neighbour. The macro lattice is coarser than the blocks, so at the rim
 * its ground could stand above the voxel ground it meets and a grazing view would pass under it to the sky as a
 * pale seam. Sunk right at the rim it always meets the rim from below, where the voxel ground hides the step, and
 * it rises back to its own height within a chunk either side. The grid spans the render distance in chunks centred
 * on its origin, so the rim is found from the larger of a grid-relative position's two horizontal distances.
 */

#include "includes/SettingsData.glsl"

const float MACRO_RIM_SINK_BLOCKS = 4.0;
const float MACRO_RIM_BAND_CHUNKS = 1.0;

float resolveMacroRimSink(vec2 position) {
    float rim   = u_renderDistance * 0.5 * float(ENGINE_CHUNK_SIZE);
    float reach = max(abs(position.x), abs(position.y));
    float share = 1.0 - smoothstep(0.0, MACRO_RIM_BAND_CHUNKS * float(ENGINE_CHUNK_SIZE), abs(reach - rim));

    return MACRO_RIM_SINK_BLOCKS * share;
}

vec3 placeOnMacroGround(vec3 position) {
    return position - vec3(0.0, resolveMacroRimSink(position.xz), 0.0);
}

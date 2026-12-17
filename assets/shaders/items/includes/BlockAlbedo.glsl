/*
 * A sub-voxel face's tile read at a model position, for the fragment stage only: its UV repeats once per block and
 * its screen gradients, taken here, pick the tier and mip the read uses. The world passes read its whole surface.
 */

#include "includes/TileTextures.glsl"
#include "items/includes/BlockRepeat.glsl"
#include "items/includes/ItemSurface.glsl"

vec4 sampleBlockAlbedo(int tile, vec3 position, int face) {
    vec2 uv = resolveBlockUV(position, face);
    vec2 dx = dFdx(uv);
    vec2 dy = dFdy(uv);

    return sampleTileAlbedo(resolveTileReadGrad(tile, dx, dy), uv, dx, dy);
}

ItemSurface sampleBlockSurface(int tile, vec3 position, int face, float baseSpecular) {
    return sampleItemSurface(tile, resolveBlockUV(position, face), baseSpecular);
}

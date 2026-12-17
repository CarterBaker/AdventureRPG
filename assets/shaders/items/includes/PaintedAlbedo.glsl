/*
 * A painted item is unwrapped and painted like any mesh, so its faces carry their own UVs into the one tile its
 * maps were baked and painted into, v running up as every engine UV does; its screen gradients pick the tier and
 * mip.
 */

#include "includes/TileTextures.glsl"

vec4 samplePaintedAlbedo(int tile, vec2 uv) {
    vec2 dx = dFdx(uv);
    vec2 dy = dFdy(uv);

    return sampleTileAlbedo(resolveTileReadGrad(tile, dx, dy), uv, dx, dy);
}

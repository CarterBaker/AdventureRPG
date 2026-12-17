/*
 * Every texture tile, streamed into fixed pools: one array per map for each tier, albedo with its cutout, normal
 * and material, a fallback pool holding every tile small, and an extra set for the tiles that carry growth,
 * roughness, tint or emission. The lookup turns a tile ID into its layers. A read takes the tier its footprint
 * calls for from the highest one resident, blends into the next tier where they meet so a tier never pops, and
 * reads the fallback while no tier is resident. Gradients are always explicit, so every read is safe inside any
 * branch.
 */

#include "includes/SettingsData.glsl"

uniform usampler2D     u_tileSlots;
uniform sampler2DArray u_tileAlbedo0;
uniform sampler2DArray u_tileAlbedo1;
uniform sampler2DArray u_tileAlbedo2;
uniform sampler2DArray u_tileAlbedoFallback;
uniform sampler2DArray u_tileNormal0;
uniform sampler2DArray u_tileNormal1;
uniform sampler2DArray u_tileNormal2;
uniform sampler2DArray u_tileNormalFallback;
uniform sampler2DArray u_tileMaterial0;
uniform sampler2DArray u_tileMaterial1;
uniform sampler2DArray u_tileMaterial2;
uniform sampler2DArray u_tileMaterialFallback;
uniform sampler2DArray u_tileExtra;

const uint  TILE_WIDE_MASK           = (1u << ENGINE_TEXTURE_LOOKUP_WIDE_BITS) - 1u;
const uint  TILE_NARROW_MASK         = (1u << ENGINE_TEXTURE_LOOKUP_NARROW_BITS) - 1u;
const float TILE_BASE_SIZE           = float(ENGINE_TEXTURE_TIER_BASE_SIZE);
const float TILE_FALLBACK_LOD_OFFSET = log2(TILE_BASE_SIZE / float(ENGINE_TEXTURE_FALLBACK_SIZE));
const float TILE_TIER_LEAD           = 0.5;
const float TILE_ALPHA_CUTOFF        = 0.01;
const float TILE_TIER_BLEND_RATE     = 2.0;
const float TILE_MIN_FOOTPRINT       = 1e-6;

struct TileRead {
    int   lowTier;
    float lowLayer;
    int   highTier;
    float highLayer;
    float blend;
    float extraLayer;
};

uvec2 fetchTileSlots(int tileID) {
    ivec2 texel = ivec2(tileID % ENGINE_TEXTURE_LOOKUP_WIDTH, tileID / ENGINE_TEXTURE_LOOKUP_WIDTH);

    return texelFetch(u_tileSlots, texel, 0).rg;
}

float resolveTileFootprint(vec2 dx, vec2 dy) {
    float lengthX = length(dx);
    float lengthY = length(dy);
    float major   = max(lengthX, lengthY);
    float minor   = min(lengthX, lengthY);

    return max(major / max(u_textureAnisotropy, 1.0), minor) * TILE_BASE_SIZE;
}

TileRead resolveTileRead(int tileID, float footprint) {
    uvec2 words = fetchTileSlots(tileID);
    float layers[3] = float[3](
        float(words.x & TILE_WIDE_MASK),
        float(words.x >> ENGINE_TEXTURE_LOOKUP_WIDE_BITS),
        float(words.y & TILE_NARROW_MASK));
    int top = layers[2] > 0.0 ? 2 : (layers[1] > 0.0 ? 1 : (layers[0] > 0.0 ? 0 : ENGINE_TEXTURE_TIER_NONE));

    TileRead read;
    read.extraLayer = float((words.y >> ENGINE_TEXTURE_LOOKUP_NARROW_BITS) & TILE_NARROW_MASK);

    if (top == ENGINE_TEXTURE_TIER_NONE) {
        read.lowTier   = ENGINE_TEXTURE_TIER_NONE;
        read.lowLayer  = float(words.y >> ENGINE_TEXTURE_LOOKUP_WIDE_BITS);
        read.highTier  = ENGINE_TEXTURE_TIER_NONE;
        read.highLayer = read.lowLayer;
        read.blend     = 0.0;
        return read;
    }

    float wanted     = -log2(max(footprint, TILE_MIN_FOOTPRINT));
    float coordinate = clamp(wanted + TILE_TIER_LEAD, 0.0, float(top));
    int   low        = min(int(coordinate), top);
    int   high       = min(low + 1, top);

    read.lowTier   = low;
    read.lowLayer  = layers[low];
    read.highTier  = high;
    read.highLayer = layers[high];
    read.blend     = high > low ? clamp((coordinate - float(low)) * TILE_TIER_BLEND_RATE, 0.0, 1.0) : 0.0;
    return read;
}

TileRead resolveTileReadGrad(int tileID, vec2 dx, vec2 dy) {
    return resolveTileRead(tileID, resolveTileFootprint(dx, dy));
}

vec3 decodeTileNormal(vec2 encoded) {
    vec2 xy = encoded * 2.0 - 1.0;
    return vec3(xy, sqrt(max(1.0 - dot(xy, xy), 0.0)));
}

vec4 readTileAlbedo(int tier, float layer, vec2 uv, vec2 dx, vec2 dy) {
    vec3 coordinate = vec3(uv, layer);

    if (tier == 2) return textureGrad(u_tileAlbedo2, coordinate, dx, dy);
    if (tier == 1) return textureGrad(u_tileAlbedo1, coordinate, dx, dy);
    if (tier == 0) return textureGrad(u_tileAlbedo0, coordinate, dx, dy);
    return textureGrad(u_tileAlbedoFallback, coordinate, dx, dy);
}

vec4 sampleTileAlbedo(TileRead read, vec2 uv, vec2 dx, vec2 dy) {
    vec4 albedo = readTileAlbedo(read.lowTier, read.lowLayer, uv, dx, dy);

    if (read.blend > 0.0)
        albedo = mix(albedo, readTileAlbedo(read.highTier, read.highLayer, uv, dx, dy), read.blend);

    return albedo;
}

vec2 readTileNormal(int tier, float layer, vec2 uv, vec2 dx, vec2 dy) {
    vec3 coordinate = vec3(uv, layer);

    if (tier == 2) return textureGrad(u_tileNormal2, coordinate, dx, dy).rg;
    if (tier == 1) return textureGrad(u_tileNormal1, coordinate, dx, dy).rg;
    if (tier == 0) return textureGrad(u_tileNormal0, coordinate, dx, dy).rg;
    return textureGrad(u_tileNormalFallback, coordinate, dx, dy).rg;
}

vec3 sampleTileNormal(TileRead read, vec2 uv, vec2 dx, vec2 dy) {
    vec2 encoded = readTileNormal(read.lowTier, read.lowLayer, uv, dx, dy);

    if (read.blend > 0.0)
        encoded = mix(encoded, readTileNormal(read.highTier, read.highLayer, uv, dx, dy), read.blend);

    return decodeTileNormal(encoded);
}

vec4 readTileMaterial(int tier, float layer, vec2 uv, vec2 dx, vec2 dy) {
    vec3 coordinate = vec3(uv, layer);

    if (tier == 2) return textureGrad(u_tileMaterial2, coordinate, dx, dy);
    if (tier == 1) return textureGrad(u_tileMaterial1, coordinate, dx, dy);
    if (tier == 0) return textureGrad(u_tileMaterial0, coordinate, dx, dy);
    return textureGrad(u_tileMaterialFallback, coordinate, dx, dy);
}

vec4 sampleTileMaterial(TileRead read, vec2 uv, vec2 dx, vec2 dy) {
    vec4 material = readTileMaterial(read.lowTier, read.lowLayer, uv, dx, dy);

    if (read.blend > 0.0)
        material = mix(material, readTileMaterial(read.highTier, read.highLayer, uv, dx, dy), read.blend);

    return material;
}

vec4 readTileMaterialLod(int tier, float layer, vec2 uv, float baseLod) {
    vec3 coordinate = vec3(uv, layer);

    if (tier == 2) return textureLod(u_tileMaterial2, coordinate, baseLod + 2.0);
    if (tier == 1) return textureLod(u_tileMaterial1, coordinate, baseLod + 1.0);
    if (tier == 0) return textureLod(u_tileMaterial0, coordinate, baseLod);
    return textureLod(u_tileMaterialFallback, coordinate, baseLod - TILE_FALLBACK_LOD_OFFSET);
}

vec4 sampleTileMaterialLod(TileRead read, vec2 uv, float baseLod) {
    vec4 material = readTileMaterialLod(read.lowTier, read.lowLayer, uv, baseLod);

    if (read.blend > 0.0)
        material = mix(material, readTileMaterialLod(read.highTier, read.highLayer, uv, baseLod), read.blend);

    return material;
}

vec4 sampleTileExtra(TileRead read, vec2 uv, vec2 dx, vec2 dy) {
    return textureGrad(u_tileExtra, vec3(uv, read.extraLayer), dx, dy);
}

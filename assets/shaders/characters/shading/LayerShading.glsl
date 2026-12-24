/*
 * Layer shading: the painted layers a race lists, laid over the skin in its order, each in its own color and as far
 * as its amount, limited by a channel of the mesh's mask texture where the layer names one. An image layer paints its
 * style's image in the body's UV layout over one region of it, so it stays on the same skin however the body is
 * shaped or posed, its cover the image's alpha; an image with relief rises from the skin through its height map
 * (parallax occlusion) and bends the normal through its normal map, within the Character Detail distance. A spots
 * layer scatters round spots over cells fixed to the bind-pose surface, so they stay put as the face moves, more of
 * its cells holding one the higher its amount, each spot as strong as the layer says. A layer paints its color over
 * the skin, or tints the skin by it.
 */

#include "characters/includes/CharacterAppearance.glsl"
#include "characters/includes/CharacterMaterial.glsl"
#include "characters/includes/CharacterShading.glsl"

const vec3  CHARACTER_HASH_DOT           = vec3(127.1, 311.7, 74.7);
const float CHARACTER_HASH_SCALE         = 43758.5453;
const vec3  CHARACTER_HASH_SALT_B        = vec3(19.19, 7.31, 3.17);
const vec3  CHARACTER_HASH_SALT_C        = vec3(5.71, 23.3, 11.9);
const int   CHARACTER_SPOT_CORNERS       = 8;
const vec3  CHARACTER_SPOT_SALT          = vec3(41.0);
const vec3  CHARACTER_SPOT_SIZE_SALT     = vec3(3.0);
const float CHARACTER_SPOT_MARGIN        = 0.2;
const float CHARACTER_SPOT_RADIUS        = 0.16;
const float CHARACTER_SPOT_RADIUS_SPREAD = 0.14;
const float CHARACTER_SPOT_EDGE          = 0.02;
const float CHARACTER_RELIEF_EPSILON     = 1e-5;
const int   CHARACTER_RELIEF_STEPS_MIN   = 4;
const int   CHARACTER_RELIEF_STEPS_MAX   = 16;

float characterHash(vec3 cell) {
    return fract(sin(dot(cell, CHARACTER_HASH_DOT)) * CHARACTER_HASH_SCALE);
}

vec3 characterHash3(vec3 cell) {
    return vec3(
        characterHash(cell),
        characterHash(cell + CHARACTER_HASH_SALT_B),
        characterHash(cell + CHARACTER_HASH_SALT_C));
}

float characterSpots(vec3 position, float cells, float density) {
    vec3  scaled = position * cells;
    vec3  origin = floor(scaled - 0.5);
    float cover  = 0.0;

    for (int i = 0; i < CHARACTER_SPOT_CORNERS; i++) {
        vec3 cell = origin + vec3(float(i & 1), float((i >> 1) & 1), float((i >> 2) & 1));

        if (characterHash(cell + CHARACTER_SPOT_SALT) > density)
            continue;

        vec3  centre = cell + CHARACTER_SPOT_MARGIN + (1.0 - 2.0 * CHARACTER_SPOT_MARGIN) * characterHash3(cell);
        float radius = CHARACTER_SPOT_RADIUS
            + CHARACTER_SPOT_RADIUS_SPREAD * characterHash(cell + CHARACTER_SPOT_SIZE_SALT);
        float edge   = fwidth(scaled.x) + CHARACTER_SPOT_EDGE;

        cover = max(cover, 1.0 - smoothstep(radius - edge, radius + edge, distance(scaled, centre)));
    }

    return cover;
}

float sampleLayerHeight(TileRead tile, vec2 local, vec2 dx, vec2 dy) {
    return sampleTileMaterial(tile, clamp(local, 0.0, 1.0), dx, dy).a;
}

vec2 marchLayerRelief(TileRead tile, vec2 local, vec2 dx, vec2 dy, vec2 shift, float detail) {
    int   steps  = int(mix(float(CHARACTER_RELIEF_STEPS_MIN), float(CHARACTER_RELIEF_STEPS_MAX), detail));
    float stride = 1.0 / float(steps);
    vec2  entry  = local + shift;
    float ray    = 1.0;
    float height = sampleLayerHeight(tile, entry, dx, dy);
    float above  = ray - height;

    for (int i = 0; i < CHARACTER_RELIEF_STEPS_MAX; i++) {
        if (i >= steps || height >= ray)
            break;

        above  = ray - height;
        ray   -= stride;
        height = sampleLayerHeight(tile, mix(local, entry, ray), dx, dy);
    }

    float below = height - ray;
    float t     = clamp(ray + stride * below / max(above + below, CHARACTER_RELIEF_EPSILON), 0.0, 1.0);

    return mix(local, entry, t);
}

vec4 sampleImageLayer(
    int instance,
    int layer,
    float amount,
    vec2 rawUV,
    vec3 viewTS,
    CharacterFrame frame,
    inout vec3 normal) {
    vec4 region = fetchLayer(instance, layer, ENGINE_SKINNED_LAYER_REGION_TEXEL);
    vec2 size   = region.zw - region.xy;

    if (size.x <= 0.0 || size.y <= 0.0)
        return vec4(0.0);

    vec2 local = (rawUV - region.xy) / size;

    if (any(lessThan(local, vec2(0.0))) || any(greaterThan(local, vec2(1.0))))
        return vec4(0.0);

    vec4     image  = fetchLayer(instance, layer, ENGINE_SKINNED_LAYER_IMAGE_TEXEL);
    float    relief = image[ENGINE_SKINNED_LAYER_RELIEF_CHANNEL] * frame.detail;
    vec2     dx     = frame.uvDx / size;
    vec2     dy     = frame.uvDy / size;
    TileRead tile   = resolveTileReadGrad(int(image[ENGINE_SKINNED_LAYER_TILE_CHANNEL] + 0.5), dx, dy);

    if (relief > 0.0)
        local = marchLayerRelief(tile, local, dx, dy,
            viewTS.xy / max(viewTS.z, CHARACTER_RELIEF_GRAZING) * relief * frame.uvPerMeter / size, frame.detail);

    vec4  albedo = sampleTileAlbedo(tile, clamp(local, 0.0, 1.0), dx, dy);
    float cover  = albedo.a * amount;

    if (relief > 0.0) {
        vec3 mapNormal = sampleTileNormal(tile, clamp(local, 0.0, 1.0), dx, dy);
        normal = normalize(mix(normal, normalize(frame.basis * mapNormal), cover * frame.detail));
    }

    return vec4(albedo.rgb, cover);
}

vec4 sampleSpotsLayer(int instance, int layer, float amount, vec3 surfacePosition) {
    vec4 spots = fetchLayer(instance, layer, ENGINE_SKINNED_LAYER_REGION_TEXEL);

    float density = clamp(amount, 0.0, 1.0) * spots[ENGINE_SKINNED_LAYER_DENSITY_CHANNEL];

    return vec4(vec3(1.0), spots[ENGINE_SKINNED_LAYER_STRENGTH_CHANNEL]
        * characterSpots(surfacePosition, spots[ENGINE_SKINNED_LAYER_CELLS_CHANNEL], density));
}

vec3 shadeLayers(
    int instance,
    vec3 skin,
    vec2 rawUV,
    vec4 masks,
    vec3 surfacePosition,
    vec3 viewPosition,
    CharacterFrame frame,
    inout vec3 normal) {
    vec3 viewDir = normalize(-viewPosition);
    vec3 viewTS  = vec3(dot(viewDir, frame.basis[0]), dot(viewDir, frame.basis[1]), dot(viewDir, frame.basis[2]));
    int  count   = fetchLayerCount(instance);

    for (int i = 0; i < ENGINE_SKINNED_LAYER_MAX; i++) {
        if (i >= count)
            break;

        vec4  kind   = fetchLayer(instance, i, ENGINE_SKINNED_LAYER_KIND_TEXEL);
        vec4  paint  = fetchLayer(instance, i, ENGINE_SKINNED_LAYER_COLOR_TEXEL);
        int   mask   = int(floor(kind[ENGINE_SKINNED_LAYER_MASK_CHANNEL] + 0.5));
        float amount = paint[ENGINE_SKINNED_LAYER_AMOUNT_CHANNEL] * (mask >= 0 ? masks[mask] : 1.0);

        if (amount <= CHARACTER_DETAIL_EPSILON)
            continue;

        vec4 pattern;

        if (int(kind[ENGINE_SKINNED_LAYER_SOURCE_CHANNEL] + 0.5) == ENGINE_SKINNED_LAYER_SOURCE_SPOTS)
            pattern = sampleSpotsLayer(instance, i, amount, surfacePosition);
        else
            pattern = sampleImageLayer(instance, i, amount, rawUV, viewTS, frame, normal);

        vec3 color = paint.rgb * pattern.rgb;
        bool tint  = int(kind[ENGINE_SKINNED_LAYER_BLEND_CHANNEL] + 0.5) == ENGINE_SKINNED_LAYER_BLEND_TINT;

        skin = mix(skin, tint ? skin * color : color, pattern.a);
    }

    return skin;
}

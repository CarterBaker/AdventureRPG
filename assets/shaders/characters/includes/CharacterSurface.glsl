/*
 * A character's surface is shaded by the zone its face is made of, from the colors and amounts in its palette row.
 * Skin takes its tile tinted by the skin color, then blemishes, and freckles where the mesh's freckle mask paints
 * them; freckles and blemishes are cells fixed to the bind-pose surface, so they stay put as the face moves. The
 * lid's lash line is skin too. Over the skin go the overlays the model places, the makeup (blush, eyeshadow, lips,
 * eyeliner), the brows, the nipples and the body hair, each an image painted in the body's UV layout over one
 * region of it, so it stays on the same skin however the body is shaped or posed, tinted by its color and shown as
 * far as its detail amount; an overlay with relief rises from the skin through its height map (parallax occlusion)
 * and bends the normal through its normal map, within the Character Detail distance. The eye is its variant's image
 * laid on its raw corner UVs, the iris sized, the pupil dilated and the iris seen through the cornea (shadeEye).
 * Hair is its cards' strand texture with a root-to-tip grade and a broken band of shine where it faces up toward
 * the light; a card's strand image is laid once across it, never repeated, so it is read clamped to its edges
 * (clampCardUV), as a hair card's texture is sampled clamp-to-edge, and the transparent tip never blends with the
 * opaque root that the texture array's repeat would wrap round beside it. Specular rises for the wet eye and the
 * shining hair.
 */

#include "characters/includes/CharacterMaterial.glsl"
#include "characters/includes/CharacterAppearance.glsl"
#include "characters/includes/CharacterZone.glsl"
#include "includes/Angles.glsl"

struct CharacterSurface {
    vec3  albedo;
    float specular;
    vec3  normal;
};

const float CHARACTER_SKIN_SPECULAR  = 0.08;
const float CHARACTER_EYE_SPECULAR   = 0.95;
const float CHARACTER_HAIR_SPECULAR  = 0.3;
const float CHARACTER_HAIR_ROOT_SHADE = 0.7;
const float CHARACTER_HAIR_TIP_LIGHT  = 1.1;
const float CHARACTER_HAIR_ROOT_REACH = 0.35;
const float CHARACTER_HAIR_TIP_START  = 0.65;
const vec2  CHARACTER_HAIR_JAG        = vec2(0.07, 0.04);
const vec2  CHARACTER_HAIR_JAG_WAVES  = vec2(3.0, 7.0);
const vec4  CHARACTER_HAIR_BAND       = vec4(0.30, 0.36, 0.62, 0.68);
const float CHARACTER_HAIR_SHINE_DARK = 0.5;
const float CHARACTER_HAIR_SHINE_TINT = 0.7;
const vec3  CHARACTER_HAIR_SHINE_LIFT = vec3(0.10);
const float CHARACTER_CARD_EDGE      = 0.5 / 512.0;

const float CHARACTER_DETAIL_EPSILON  = 0.001;
const vec3  CHARACTER_HASH_DOT       = vec3(127.1, 311.7, 74.7);
const float CHARACTER_HASH_SCALE     = 43758.5453;
const vec3  CHARACTER_HASH_SALT_B    = vec3(19.19, 7.31, 3.17);
const vec3  CHARACTER_HASH_SALT_C    = vec3(5.71, 23.3, 11.9);
const int   CHARACTER_SPOT_CORNERS   = 8;
const vec3  CHARACTER_SPOT_SALT      = vec3(41.0);
const vec3  CHARACTER_SPOT_SIZE_SALT = vec3(3.0);
const float CHARACTER_SPOT_MARGIN    = 0.2;
const float CHARACTER_SPOT_RADIUS    = 0.16;
const float CHARACTER_SPOT_RADIUS_SPREAD = 0.14;
const float CHARACTER_SPOT_EDGE      = 0.02;
const float CHARACTER_RELIEF_EPSILON = 1e-5;

const float CHARACTER_FRECKLE_CELLS    = 420.0;
const float CHARACTER_FRECKLE_STRENGTH = 0.75;
const float CHARACTER_FRECKLE_DENSITY  = 0.55;
const float CHARACTER_BLEMISH_CELLS    = 160.0;
const float CHARACTER_BLEMISH_STRENGTH = 0.6;
const float CHARACTER_BLEMISH_DENSITY  = 0.35;
const vec3  CHARACTER_BLEMISH_TINT     = vec3(0.86, 0.68, 0.64);

const vec2  CHARACTER_IRIS_RADIUS    = vec2(0.255, 0.30);
const float CHARACTER_IRIS_SCALE_MIN = 0.05;
const float CHARACTER_IRIS_EDGE      = 0.1;
const float CHARACTER_IRIS_CENTRE_EPSILON = 0.00001;
const float CHARACTER_PUPIL_MIN      = 0.02;
const float CHARACTER_PUPIL_MAX      = 0.95;
const vec2  CHARACTER_IRIS_CENTRE    = vec2(0.5, 0.47);
const float CHARACTER_PUPIL_RATIO    = 0.42;
const float CHARACTER_IRIS_DEPTH     = 0.0015;
const float CHARACTER_EYE_SPECULAR_FAR = 0.55;

const int   CHARACTER_RELIEF_STEPS_MIN = 4;
const int   CHARACTER_RELIEF_STEPS_MAX = 16;
const float CHARACTER_RELIEF_GRAZING   = 0.25;

const float CHARACTER_MOUTH_SHADE    = 0.35;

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

float sampleOverlayHeight(TileRead tile, vec2 local, vec2 dx, vec2 dy) {
    return sampleTileMaterial(tile, clamp(local, 0.0, 1.0), dx, dy).a;
}

vec2 marchOverlayRelief(TileRead tile, vec2 local, vec2 dx, vec2 dy, vec2 shift, float detail) {
    int   steps  = int(mix(float(CHARACTER_RELIEF_STEPS_MIN), float(CHARACTER_RELIEF_STEPS_MAX), detail));
    float stride = 1.0 / float(steps);
    vec2  entry  = local + shift;
    float ray    = 1.0;
    float height = sampleOverlayHeight(tile, entry, dx, dy);
    float above  = ray - height;

    for (int i = 0; i < CHARACTER_RELIEF_STEPS_MAX; i++) {
        if (i >= steps || height >= ray)
            break;

        above  = ray - height;
        ray   -= stride;
        height = sampleOverlayHeight(tile, mix(local, entry, ray), dx, dy);
    }

    float below = height - ray;
    float t     = clamp(ray + stride * below / max(above + below, CHARACTER_RELIEF_EPSILON), 0.0, 1.0);

    return mix(local, entry, t);
}

vec3 shadeOverlays(int instance, vec3 skin, vec2 rawUV, vec3 viewPosition, CharacterFrame frame, inout vec3 normal) {
    vec3 viewDir = normalize(-viewPosition);
    vec3 viewTS  = vec3(dot(viewDir, frame.basis[0]), dot(viewDir, frame.basis[1]), dot(viewDir, frame.basis[2]));

    for (int i = 0; i < ENGINE_SKINNED_OVERLAY_COUNT; i++) {
        float amount = fetchCharacterDetail(instance, CHARACTER_OVERLAY_DETAIL[i]);
        vec4  region = fetchOverlay(instance, i, 1);
        vec2  size   = region.zw - region.xy;

        if (amount <= CHARACTER_DETAIL_EPSILON || size.x <= 0.0 || size.y <= 0.0)
            continue;

        vec2 local = (rawUV - region.xy) / size;

        if (any(lessThan(local, vec2(0.0))) || any(greaterThan(local, vec2(1.0))))
            continue;

        float    relief = fetchOverlay(instance, i, 2).x * frame.detail;
        vec2     dx     = frame.uvDx / size;
        vec2     dy     = frame.uvDy / size;
        TileRead tile   = resolveTileReadGrad(int(fetchOverlay(instance, i, 0).x + 0.5), dx, dy);

        if (relief > 0.0)
            local = marchOverlayRelief(tile, local, dx, dy,
                viewTS.xy / max(viewTS.z, CHARACTER_RELIEF_GRAZING) * relief * frame.uvPerMeter / size, frame.detail);

        vec4  image = sampleTileAlbedo(tile, clamp(local, 0.0, 1.0), dx, dy);
        float cover = image.a * amount;

        skin = mix(skin, fetchCharacterColor(instance, CHARACTER_OVERLAY_COLOR[i]) * image.rgb, cover);

        if (relief > 0.0) {
            vec3 mapNormal = sampleTileNormal(tile, clamp(local, 0.0, 1.0), dx, dy);
            normal = normalize(mix(normal, normalize(frame.basis * mapNormal), cover * frame.detail));
        }
    }

    return skin;
}

vec3 shadeSkin(int instance, vec3 base, vec4 masks, vec3 surfacePosition) {
    vec3 skin = base * fetchCharacterColor(instance, ENGINE_SKINNED_COLOR_SKIN);

    float blemishes = fetchCharacterDetail(instance, ENGINE_SKINNED_DETAIL_BLEMISHES);

    if (blemishes > CHARACTER_DETAIL_EPSILON)
        skin = mix(skin, skin * CHARACTER_BLEMISH_TINT, CHARACTER_BLEMISH_STRENGTH
            * characterSpots(surfacePosition, CHARACTER_BLEMISH_CELLS, blemishes * CHARACTER_BLEMISH_DENSITY));

    float freckles = masks.x * fetchCharacterDetail(instance, ENGINE_SKINNED_DETAIL_FRECKLES);

    if (freckles > CHARACTER_DETAIL_EPSILON)
        skin = mix(skin, fetchCharacterColor(instance, ENGINE_SKINNED_COLOR_FRECKLES), CHARACTER_FRECKLE_STRENGTH
            * characterSpots(surfacePosition, CHARACTER_FRECKLE_CELLS,
                clamp(freckles, 0.0, 1.0) * CHARACTER_FRECKLE_DENSITY));

    return skin;
}

vec3 shadeEye(int instance, vec2 rawUV, vec3 viewPosition, CharacterFrame frame) {
    int variant = int(fetchCharacterVariant(instance).x + 0.5);

    if (variant <= 0)
        return vec3(1.0);

    vec3  viewDir   = normalize(-viewPosition);
    vec3  viewTS    = vec3(dot(viewDir, frame.basis[0]), dot(viewDir, frame.basis[1]), dot(viewDir, frame.basis[2]));
    float irisScale = max(fetchCharacterDetail(instance, ENGINE_SKINNED_DETAIL_IRIS_SIZE), CHARACTER_IRIS_SCALE_MIN);
    vec2  offset    = rawUV - CHARACTER_IRIS_CENTRE;
    float inside    = 1.0 - smoothstep(1.0 - CHARACTER_IRIS_EDGE, 1.0 + CHARACTER_IRIS_EDGE,
        length(offset / (CHARACTER_IRIS_RADIUS * irisScale)));

    offset -= viewTS.xy / max(viewTS.z, CHARACTER_RELIEF_GRAZING) * CHARACTER_IRIS_DEPTH * frame.uvPerMeter * inside
        * frame.detail;

    vec2  local  = offset / irisScale;
    float radius = length(local / CHARACTER_IRIS_RADIUS);
    float pupil  = clamp(CHARACTER_PUPIL_RATIO * fetchCharacterDetail(instance, ENGINE_SKINNED_DETAIL_PUPIL_SIZE),
        CHARACTER_PUPIL_MIN, CHARACTER_PUPIL_MAX);
    float drawn  = radius < pupil
        ? radius * CHARACTER_PUPIL_RATIO / pupil
        : CHARACTER_PUPIL_RATIO + (radius - pupil) * (1.0 - CHARACTER_PUPIL_RATIO) / (1.0 - pupil);

    local *= radius < 1.0 && radius > CHARACTER_IRIS_CENTRE_EPSILON ? drawn / radius : 1.0;

    vec2     uv    = clamp(CHARACTER_IRIS_CENTRE + local, 0.0, 1.0);
    vec2     dx    = frame.uvDx / irisScale;
    vec2     dy    = frame.uvDy / irisScale;
    TileRead tile  = resolveTileReadGrad(variant, dx, dy);
    vec3     image = sampleTileAlbedo(tile, uv, dx, dy).rgb;
    float    tint  = sampleTileExtra(tile, uv, dx, dy).b;

    return mix(image, image * fetchCharacterColor(instance, ENGINE_SKINNED_COLOR_EYES), tint);
}

vec2 clampCardUV(int zone, vec2 uv, vec2 dx, vec2 dy) {
    if (zone != CHARACTER_ZONE_HAIR)
        return uv;

    vec2 margin = 0.5 * max(abs(dx), abs(dy)) + vec2(CHARACTER_CARD_EDGE);
    return clamp(uv, margin, 1.0 - margin);
}

vec3 shadeHair(int instance, vec3 base, vec2 strandUV, vec3 viewNormal) {
    vec3  hair = base * fetchCharacterColor(instance, ENGINE_SKINNED_COLOR_HAIR);
    float root = mix(CHARACTER_HAIR_ROOT_SHADE, 1.0, smoothstep(0.0, CHARACTER_HAIR_ROOT_REACH, strandUV.y));
    float tip  = mix(1.0, CHARACTER_HAIR_TIP_LIGHT, smoothstep(CHARACTER_HAIR_TIP_START, 1.0, strandUV.y));
    hair *= root * tip;

    vec2  waves = sin(strandUV.x * TWO_PI * CHARACTER_HAIR_JAG_WAVES);
    float jag   = dot(CHARACTER_HAIR_JAG, waves);
    float band  = smoothstep(CHARACTER_HAIR_BAND.x + jag, CHARACTER_HAIR_BAND.y + jag, viewNormal.y)
        * (1.0 - smoothstep(CHARACTER_HAIR_BAND.z + jag, CHARACTER_HAIR_BAND.w + jag, viewNormal.y));
    float shine = fetchCharacterDetail(instance, ENGINE_SKINNED_DETAIL_HAIR_SHINE) * band
        * mix(CHARACTER_HAIR_SHINE_DARK, 1.0, base.r);

    return hair + (hair * CHARACTER_HAIR_SHINE_TINT + CHARACTER_HAIR_SHINE_LIFT) * shine;
}

CharacterSurface resolveCharacterSurface(
    int instance,
    int zone,
    vec3 base,
    vec2 rawUV,
    vec4 masks,
    vec3 surfacePosition,
    vec3 viewPosition,
    CharacterFrame frame,
    CharacterMaterial material) {
    vec3 viewNormal = material.normal;
    CharacterSurface surface;
    surface.specular = CHARACTER_SKIN_SPECULAR;
    surface.normal   = viewNormal;

    if (zone == CHARACTER_ZONE_EYE) {
        surface.albedo   = shadeEye(instance, rawUV, viewPosition, frame);
        surface.specular = mix(CHARACTER_EYE_SPECULAR_FAR, CHARACTER_EYE_SPECULAR, frame.detail);
        return surface;
    }

    if (zone == CHARACTER_ZONE_HAIR) {
        surface.albedo   = shadeHair(instance, base, rawUV, viewNormal);
        surface.specular = CHARACTER_HAIR_SPECULAR;
    } else if (zone == CHARACTER_ZONE_BROW) {
        surface.albedo = fetchCharacterColor(instance, ENGINE_SKINNED_COLOR_BROWS);
    } else if (zone == CHARACTER_ZONE_TEETH) {
        surface.albedo = base * fetchCharacterColor(instance, ENGINE_SKINNED_COLOR_TEETH);
    } else if (zone == CHARACTER_ZONE_MOUTH) {
        surface.albedo = fetchCharacterColor(instance, ENGINE_SKINNED_COLOR_LIPS) * CHARACTER_MOUTH_SHADE;
    } else if (zone == CHARACTER_ZONE_CLOTH) {
        surface.albedo = base * fetchCharacterColor(instance, ENGINE_SKINNED_COLOR_CLOTH);
    } else if (zone == CHARACTER_ZONE_GEAR) {
        surface.albedo = base;
    } else {
        surface.albedo = shadeOverlays(instance, shadeSkin(instance, base, masks, surfacePosition), rawUV, viewPosition,
            frame, surface.normal);
    }

    surface.albedo   = resolveCharacterAlbedo(base, surface.albedo, material);
    surface.specular = resolveCharacterSpecular(surface.specular, material);
    return surface;
}

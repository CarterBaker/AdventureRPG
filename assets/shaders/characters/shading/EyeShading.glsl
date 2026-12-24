/*
 * Eye shading: the eye is its variant's image laid on its raw corner UVs, the iris sized by the eye model's iris
 * size input, the pupil dilated by its pupil size input, the iris seen through the cornea (shifted by the view as
 * deep as the cornea stands over it, within the Character Detail distance) and tinted by its color input where the
 * image's extra map allows. The wet eye shines most up close.
 */

#include "characters/includes/CharacterAppearance.glsl"
#include "characters/includes/CharacterMaterial.glsl"
#include "characters/includes/CharacterShading.glsl"

const float CHARACTER_EYE_SPECULAR        = 0.95;
const float CHARACTER_EYE_SPECULAR_FAR    = 0.55;
const vec2  CHARACTER_IRIS_RADIUS         = vec2(0.255, 0.30);
const float CHARACTER_IRIS_SCALE_MIN      = 0.05;
const float CHARACTER_IRIS_EDGE           = 0.1;
const float CHARACTER_IRIS_CENTRE_EPSILON = 0.00001;
const float CHARACTER_PUPIL_MIN           = 0.02;
const float CHARACTER_PUPIL_MAX           = 0.95;
const vec2  CHARACTER_IRIS_CENTRE         = vec2(0.5, 0.47);
const float CHARACTER_PUPIL_RATIO         = 0.42;
const float CHARACTER_IRIS_DEPTH          = 0.0015;

vec3 shadeEye(int instance, vec2 rawUV, vec3 viewPosition, CharacterFrame frame) {
    int variant = int(fetchCharacterVariant(instance).x + 0.5);

    if (variant <= 0)
        return vec3(1.0);

    vec3  viewDir   = normalize(-viewPosition);
    vec3  viewTS    = vec3(dot(viewDir, frame.basis[0]), dot(viewDir, frame.basis[1]), dot(viewDir, frame.basis[2]));
    float irisScale = max(fetchInputAmount(instance, ENGINE_SKINNED_INPUT_AMOUNT_IRIS_SIZE), CHARACTER_IRIS_SCALE_MIN);
    vec2  offset    = rawUV - CHARACTER_IRIS_CENTRE;
    float inside    = 1.0 - smoothstep(1.0 - CHARACTER_IRIS_EDGE, 1.0 + CHARACTER_IRIS_EDGE,
        length(offset / (CHARACTER_IRIS_RADIUS * irisScale)));

    offset -= viewTS.xy / max(viewTS.z, CHARACTER_RELIEF_GRAZING) * CHARACTER_IRIS_DEPTH * frame.uvPerMeter * inside
        * frame.detail;

    vec2  local  = offset / irisScale;
    float radius = length(local / CHARACTER_IRIS_RADIUS);
    float pupil  = clamp(CHARACTER_PUPIL_RATIO * fetchInputAmount(instance, ENGINE_SKINNED_INPUT_AMOUNT_PUPIL_SIZE),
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

    return mix(image, image * fetchInputColor(instance, ENGINE_SKINNED_INPUT_COLOR_EYE), tint);
}

float resolveEyeSpecular(CharacterFrame frame) {
    return mix(CHARACTER_EYE_SPECULAR_FAR, CHARACTER_EYE_SPECULAR, frame.detail);
}

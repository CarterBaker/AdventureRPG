/*
 * Hair shading: a card's strand texture tinted by the hair model's color input, with a root-to-tip grade and a
 * broken band of shine, as strong as its shine input, where it faces up toward the light. A card's strand image is
 * laid once across it, never repeated, so it is read clamped to its edges (clampCardUV), as a hair card's texture is
 * sampled clamp-to-edge, and the transparent tip never blends with the opaque root that the texture array's repeat
 * would wrap round beside it.
 */

#include "characters/includes/CharacterAppearance.glsl"
#include "characters/includes/CharacterZone.glsl"
#include "includes/Angles.glsl"

const float CHARACTER_HAIR_SPECULAR   = 0.3;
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
const float CHARACTER_CARD_EDGE       = 0.5 / 512.0;

vec2 clampCardUV(int zone, vec2 uv, vec2 dx, vec2 dy) {
    if (zone != CHARACTER_ZONE_HAIR)
        return uv;

    vec2 margin = 0.5 * max(abs(dx), abs(dy)) + vec2(CHARACTER_CARD_EDGE);
    return clamp(uv, margin, 1.0 - margin);
}

vec3 shadeHair(int instance, vec3 base, vec2 strandUV, vec3 viewNormal) {
    vec3  hair = base * fetchInputColor(instance, ENGINE_SKINNED_INPUT_COLOR_HAIR);
    float root = mix(CHARACTER_HAIR_ROOT_SHADE, 1.0, smoothstep(0.0, CHARACTER_HAIR_ROOT_REACH, strandUV.y));
    float tip  = mix(1.0, CHARACTER_HAIR_TIP_LIGHT, smoothstep(CHARACTER_HAIR_TIP_START, 1.0, strandUV.y));
    hair *= root * tip;

    vec2  waves = sin(strandUV.x * TWO_PI * CHARACTER_HAIR_JAG_WAVES);
    float jag   = dot(CHARACTER_HAIR_JAG, waves);
    float band  = smoothstep(CHARACTER_HAIR_BAND.x + jag, CHARACTER_HAIR_BAND.y + jag, viewNormal.y)
        * (1.0 - smoothstep(CHARACTER_HAIR_BAND.z + jag, CHARACTER_HAIR_BAND.w + jag, viewNormal.y));
    float shine = fetchInputAmount(instance, ENGINE_SKINNED_INPUT_AMOUNT_HAIR_SHINE) * band
        * mix(CHARACTER_HAIR_SHINE_DARK, 1.0, base.r);

    return hair + (hair * CHARACTER_HAIR_SHINE_TINT + CHARACTER_HAIR_SHINE_LIFT) * shine;
}

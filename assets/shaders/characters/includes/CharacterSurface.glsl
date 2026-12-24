/*
 * A character's surface is shaded by the zone its face is made of, each zone a shading model of its own include under
 * characters/shading/, reading only its own inputs from the palette row: skin (its tile tinted, then the race's
 * painted layers over it), the eye, the hair, the brow cards (flat), the teeth and the cloth (tinted), the inside of
 * the mouth, and gear, which keeps its own color. Specular rises for the wet eye and the shining hair.
 */

#include "characters/includes/CharacterMaterial.glsl"
#include "characters/includes/CharacterShading.glsl"
#include "characters/includes/CharacterZone.glsl"
#include "characters/shading/EyeShading.glsl"
#include "characters/shading/FlatShading.glsl"
#include "characters/shading/HairShading.glsl"
#include "characters/shading/LayerShading.glsl"
#include "characters/shading/MouthShading.glsl"
#include "characters/shading/SkinShading.glsl"
#include "characters/shading/TintShading.glsl"

struct CharacterSurface {
    vec3  albedo;
    float specular;
    vec3  normal;
};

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
        surface.specular = resolveEyeSpecular(frame);
        return surface;
    }

    if (zone == CHARACTER_ZONE_HAIR) {
        surface.albedo   = shadeHair(instance, base, rawUV, viewNormal);
        surface.specular = CHARACTER_HAIR_SPECULAR;
    } else if (zone == CHARACTER_ZONE_BROW) {
        surface.albedo = shadeFlat(instance, ENGINE_SKINNED_INPUT_COLOR_BROW);
    } else if (zone == CHARACTER_ZONE_TEETH) {
        surface.albedo = shadeTint(instance, base, ENGINE_SKINNED_INPUT_COLOR_TEETH);
    } else if (zone == CHARACTER_ZONE_MOUTH) {
        surface.albedo = shadeMouth(instance);
    } else if (zone == CHARACTER_ZONE_CLOTH) {
        surface.albedo = shadeTint(instance, base, ENGINE_SKINNED_INPUT_COLOR_CLOTH);
    } else if (zone == CHARACTER_ZONE_GEAR) {
        surface.albedo = base;
    } else {
        surface.albedo = shadeLayers(instance, shadeSkin(instance, base), rawUV, masks, surfacePosition, viewPosition,
            frame, surface.normal);
    }

    surface.albedo   = resolveCharacterAlbedo(base, surface.albedo, material);
    surface.specular = resolveCharacterSpecular(surface.specular, material);
    return surface;
}

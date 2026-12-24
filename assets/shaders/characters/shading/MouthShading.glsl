/*
 * Mouth shading: the inside of the mouth, the mouth model's color input darkened as far as the cavity is shaded.
 */

#include "characters/includes/CharacterAppearance.glsl"

const float CHARACTER_MOUTH_SHADE = 0.35;

vec3 shadeMouth(int instance) {
    return fetchInputColor(instance, ENGINE_SKINNED_INPUT_COLOR_MOUTH) * CHARACTER_MOUTH_SHADE;
}

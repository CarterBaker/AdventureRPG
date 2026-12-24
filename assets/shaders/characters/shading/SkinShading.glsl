/*
 * Skin shading: the face's tile tinted by the skin model's color input. Everything painted over it is a layer
 * (LayerShading.glsl).
 */

#include "characters/includes/CharacterAppearance.glsl"

vec3 shadeSkin(int instance, vec3 base) {
    return base * fetchInputColor(instance, ENGINE_SKINNED_INPUT_COLOR_SKIN);
}

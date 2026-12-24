/*
 * Tint shading: a part's own tile tinted by one color input, as the teeth and the cloth are.
 */

#include "characters/includes/CharacterAppearance.glsl"

vec3 shadeTint(int instance, vec3 base, int colorInput) {
    return base * fetchInputColor(instance, colorInput);
}

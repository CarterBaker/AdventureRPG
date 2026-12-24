/*
 * Flat shading: a part drawn in one color input alone, its tile's own color ignored, as brow cards are.
 */

#include "characters/includes/CharacterAppearance.glsl"

vec3 shadeFlat(int instance, int colorInput) {
    return fetchInputColor(instance, colorInput);
}

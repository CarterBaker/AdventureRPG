/*
 * Every skinned instance owns one row of the palette texture: its bones, then its appearance from u_appearanceBase, a
 * header texel (x = the mask mode, y = the number of painted layers, z = the number of cuts), one texel per color
 * input of the shading models at its SKINNED_INPUT_COLOR index, their amount inputs four to a texel at their
 * SKINNED_INPUT_AMOUNT index, the bone mask (SKINNED_BONE_MASK_BITS bones to a channel), four texels per painted layer
 * up to SKINNED_LAYER_MAX (how it is drawn, its region or spots, its color and amount, the tile and relief of its
 * style), the tile of the material variant the part drawn shows or the tiles a worn part swaps (two pairs of the tile
 * shown and the painted one it stands in for, 0 for any), the bone mask of every bone a spring chain simulates and the
 * cuts of a severed piece (CharacterSevered.glsl), then its morph weights four to a texel from u_morphBase.
 * The shading models read only their own inputs; which of a race's colors and amounts feed them is the race's.
 */

uniform sampler2D u_bonePalette;
uniform int u_appearanceBase;

int fetchMaskMode(int instance) {
    return int(texelFetch(u_bonePalette, ivec2(u_appearanceBase, instance), 0).x + 0.5);
}

int fetchLayerCount(int instance) {
    vec4 header = texelFetch(u_bonePalette, ivec2(u_appearanceBase, instance), 0);

    return int(header[ENGINE_SKINNED_LAYER_COUNT_CHANNEL] + 0.5);
}

vec3 fetchInputColor(int instance, int slot) {
    int texel = u_appearanceBase + ENGINE_SKINNED_APPEARANCE_HEADER_TEXELS + slot;

    return texelFetch(u_bonePalette, ivec2(texel, instance), 0).rgb;
}

float fetchInputAmount(int instance, int slot) {
    int  column = u_appearanceBase + ENGINE_SKINNED_APPEARANCE_HEADER_TEXELS + ENGINE_SKINNED_INPUT_COLOR_COUNT
        + slot / ENGINE_VECTOR4_COMPONENT_COUNT;
    vec4 texel  = texelFetch(u_bonePalette, ivec2(column, instance), 0);

    return texel[slot % ENGINE_VECTOR4_COMPONENT_COUNT];
}

int characterMaskBase() {
    return u_appearanceBase + ENGINE_SKINNED_APPEARANCE_HEADER_TEXELS + ENGINE_SKINNED_INPUT_COLOR_COUNT
        + ENGINE_SKINNED_INPUT_AMOUNT_TEXELS;
}

bool isMaskedBone(int instance, int bone) {
    int  channel = bone / ENGINE_SKINNED_BONE_MASK_BITS;
    int  column  = characterMaskBase() + channel / ENGINE_VECTOR4_COMPONENT_COUNT;
    vec4 texel   = texelFetch(u_bonePalette, ivec2(column, instance), 0);
    int  bits    = int(texel[channel % ENGINE_VECTOR4_COMPONENT_COUNT] + 0.5);

    return ((bits >> (bone % ENGINE_SKINNED_BONE_MASK_BITS)) & 1) != 0;
}

bool isSpringBone(int instance, int bone) {
    int  base    = characterMaskBase() + ENGINE_SKINNED_BONE_MASK_TEXELS
        + ENGINE_SKINNED_LAYER_MAX * ENGINE_SKINNED_LAYER_TEXELS + ENGINE_SKINNED_VARIANT_TEXELS;
    int  channel = bone / ENGINE_SKINNED_BONE_MASK_BITS;
    vec4 texel   = texelFetch(u_bonePalette, ivec2(base + channel / ENGINE_VECTOR4_COMPONENT_COUNT, instance), 0);
    int  bits    = int(texel[channel % ENGINE_VECTOR4_COMPONENT_COUNT] + 0.5);

    return ((bits >> (bone % ENGINE_SKINNED_BONE_MASK_BITS)) & 1) != 0;
}

vec4 fetchCharacterVariant(int instance) {
    int base = characterMaskBase() + ENGINE_SKINNED_BONE_MASK_TEXELS
        + ENGINE_SKINNED_LAYER_MAX * ENGINE_SKINNED_LAYER_TEXELS;
    return texelFetch(u_bonePalette, ivec2(base, instance), 0);
}

int resolveCharacterTile(int instance, int ownTile) {
    ivec4 swaps = ivec4(fetchCharacterVariant(instance) + 0.5);

    if (swaps.x > 0 && (swaps.y == 0 || swaps.y == ownTile))
        return swaps.x;

    return swaps.z > 0 && swaps.w == ownTile ? swaps.z : ownTile;
}

vec4 fetchLayer(int instance, int layer, int texel) {
    int base = characterMaskBase() + ENGINE_SKINNED_BONE_MASK_TEXELS + layer * ENGINE_SKINNED_LAYER_TEXELS;
    return texelFetch(u_bonePalette, ivec2(base + texel, instance), 0);
}

/*
 * Every skinned instance owns one row of the palette texture: its bones, then its appearance from u_appearanceBase,
 * a header texel (x = the mask mode), one texel per color at its SKINNED_COLOR index, the detail amounts four
 * to a texel at their SKINNED_DETAIL index, the bone mask (SKINNED_BONE_MASK_BITS bones to a channel),
 * three texels per overlay in SkinnedOverlay order, the tile of the material variant the part drawn shows and the
 * bone mask of every bone a spring chain simulates, then its morph weights four to a texel from u_morphBase.
 */

uniform sampler2D u_bonePalette;
uniform int u_appearanceBase;

const int CHARACTER_OVERLAY_COLOR[ENGINE_SKINNED_OVERLAY_COUNT] = int[](
    ENGINE_SKINNED_COLOR_BLUSH, ENGINE_SKINNED_COLOR_EYESHADOW, ENGINE_SKINNED_COLOR_LIPS, ENGINE_SKINNED_COLOR_LINER,
    ENGINE_SKINNED_COLOR_BROWS, ENGINE_SKINNED_COLOR_NIPPLES, ENGINE_SKINNED_COLOR_BODY_HAIR,
    ENGINE_SKINNED_COLOR_BODY_HAIR, ENGINE_SKINNED_COLOR_BODY_HAIR, ENGINE_SKINNED_COLOR_BODY_HAIR,
    ENGINE_SKINNED_COLOR_BODY_HAIR, ENGINE_SKINNED_COLOR_BODY_HAIR);
const int CHARACTER_OVERLAY_DETAIL[ENGINE_SKINNED_OVERLAY_COUNT] = int[](
    ENGINE_SKINNED_DETAIL_BLUSH, ENGINE_SKINNED_DETAIL_EYESHADOW, ENGINE_SKINNED_DETAIL_LIPS,
    ENGINE_SKINNED_DETAIL_LINER, ENGINE_SKINNED_DETAIL_BROWS, ENGINE_SKINNED_DETAIL_NIPPLES,
    ENGINE_SKINNED_DETAIL_CHEST_HAIR, ENGINE_SKINNED_DETAIL_STOMACH_HAIR, ENGINE_SKINNED_DETAIL_PUBIC_HAIR,
    ENGINE_SKINNED_DETAIL_UNDERARM_HAIR, ENGINE_SKINNED_DETAIL_ARM_HAIR, ENGINE_SKINNED_DETAIL_LEG_HAIR);

int fetchMaskMode(int instance) {
    return int(texelFetch(u_bonePalette, ivec2(u_appearanceBase, instance), 0).x + 0.5);
}

vec3 fetchCharacterColor(int instance, int color) {
    int texel = u_appearanceBase + ENGINE_SKINNED_APPEARANCE_HEADER_TEXELS + color;

    return texelFetch(u_bonePalette, ivec2(texel, instance), 0).rgb;
}

float fetchCharacterDetail(int instance, int detail) {
    int  column = u_appearanceBase + ENGINE_SKINNED_APPEARANCE_HEADER_TEXELS + ENGINE_SKINNED_COLOR_COUNT
        + detail / ENGINE_VECTOR4_COMPONENT_COUNT;
    vec4 texel  = texelFetch(u_bonePalette, ivec2(column, instance), 0);

    return texel[detail % ENGINE_VECTOR4_COMPONENT_COUNT];
}

int characterMaskBase() {
    return u_appearanceBase + ENGINE_SKINNED_APPEARANCE_HEADER_TEXELS + ENGINE_SKINNED_COLOR_COUNT
        + ENGINE_SKINNED_APPEARANCE_DETAIL_TEXELS;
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
        + ENGINE_SKINNED_OVERLAY_COUNT * ENGINE_SKINNED_OVERLAY_TEXELS + ENGINE_SKINNED_VARIANT_TEXELS;
    int  channel = bone / ENGINE_SKINNED_BONE_MASK_BITS;
    vec4 texel   = texelFetch(u_bonePalette, ivec2(base + channel / ENGINE_VECTOR4_COMPONENT_COUNT, instance), 0);
    int  bits    = int(texel[channel % ENGINE_VECTOR4_COMPONENT_COUNT] + 0.5);

    return ((bits >> (bone % ENGINE_SKINNED_BONE_MASK_BITS)) & 1) != 0;
}

vec4 fetchCharacterVariant(int instance) {
    int base = characterMaskBase() + ENGINE_SKINNED_BONE_MASK_TEXELS
        + ENGINE_SKINNED_OVERLAY_COUNT * ENGINE_SKINNED_OVERLAY_TEXELS;
    return texelFetch(u_bonePalette, ivec2(base, instance), 0);
}

int resolveCharacterTile(int instance, int ownTile) {
    int variant = int(fetchCharacterVariant(instance).x + 0.5);

    return variant > 0 ? variant : ownTile;
}

vec4 fetchOverlay(int instance, int overlay, int texel) {
    int base = characterMaskBase() + ENGINE_SKINNED_BONE_MASK_TEXELS + overlay * ENGINE_SKINNED_OVERLAY_TEXELS;
    return texelFetch(u_bonePalette, ivec2(base + texel, instance), 0);
}

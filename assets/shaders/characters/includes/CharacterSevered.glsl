/*
 * A piece of a body carries the cuts it was parted by, two texels each after its spring mask: the middle and radius,
 * and the way it faces, where the piece is drawn. A fragment whose line of sight first passes through a cut is the
 * inside of the piece seen through it, and is painted as if the cut were closed by flat flesh about a bone; one on
 * the outside close by is stained with blood.
 */

#include "characters/includes/CharacterAppearance.glsl"
#include "includes/CameraData.glsl"

const vec3  SEVERED_FLESH_COLOR        = vec3(0.34, 0.035, 0.03);
const vec3  SEVERED_DEEP_COLOR         = vec3(0.17, 0.012, 0.012);
const vec3  SEVERED_FAT_COLOR          = vec3(0.62, 0.36, 0.22);
const vec3  SEVERED_BONE_COLOR         = vec3(0.78, 0.71, 0.58);
const vec3  SEVERED_MARROW_COLOR       = vec3(0.45, 0.13, 0.1);
const vec3  SEVERED_BLOOD_COLOR        = vec3(0.2, 0.008, 0.008);
const float SEVERED_BONE_SHARE         = 0.27;
const float SEVERED_MARROW_SHARE       = 0.12;
const float SEVERED_FAT_SHARE          = 0.84;
const float SEVERED_EDGE_SHARE         = 0.03;
const float SEVERED_SIGHT_REACH        = 1.35;
const float SEVERED_STAIN_REACH        = 1.9;
const float SEVERED_STAIN_AMOUNT       = 0.9;
const float SEVERED_GRAIN_SCALE        = 160.0;
const float SEVERED_SPECULAR           = 0.55;
const float SEVERED_FACING_EPSILON     = 0.0001;

struct SeveredView {
    bool  inside;
    vec3  color;
    vec3  normal;
    float stain;
};

vec4 fetchCut(int instance, int cut, int texel) {
    int base = characterMaskBase() + ENGINE_SKINNED_BONE_MASK_TEXELS
        + ENGINE_SKINNED_LAYER_MAX * ENGINE_SKINNED_LAYER_TEXELS + ENGINE_SKINNED_VARIANT_TEXELS
        + ENGINE_SKINNED_BONE_MASK_TEXELS + cut * ENGINE_SKINNED_CUT_TEXELS;

    return texelFetch(u_bonePalette, ivec2(base + texel, instance), 0);
}

float resolveSeveredGrain(vec3 position) {
    vec3 cell = position * SEVERED_GRAIN_SCALE;

    return 0.5 + 0.5 * sin(cell.x + 2.0 * sin(cell.y * 0.7)) * sin(cell.z + 2.0 * sin(cell.x * 0.6));
}

vec3 resolveCutColor(float share, float grain) {
    vec3 flesh = mix(SEVERED_DEEP_COLOR, SEVERED_FLESH_COLOR, grain);
    vec3 color = mix(flesh, SEVERED_FAT_COLOR, smoothstep(SEVERED_FAT_SHARE, 1.0, share) * 0.6);

    color = mix(SEVERED_BONE_COLOR, color,
        smoothstep(SEVERED_BONE_SHARE - SEVERED_EDGE_SHARE, SEVERED_BONE_SHARE + SEVERED_EDGE_SHARE, share));

    return mix(SEVERED_MARROW_COLOR, color,
        smoothstep(SEVERED_MARROW_SHARE - SEVERED_EDGE_SHARE, SEVERED_MARROW_SHARE + SEVERED_EDGE_SHARE, share));
}

SeveredView resolveSeveredView(int instance, vec3 viewPosition, vec3 surfacePosition) {
    SeveredView severed = SeveredView(false, vec3(0.0), vec3(0.0), 0.0);

    if (fetchMaskMode(instance) != ENGINE_SKINNED_MASK_SEVERED)
        return severed;

    vec4  header  = texelFetch(u_bonePalette, ivec2(u_appearanceBase, instance), 0);
    int   count   = int(header[ENGINE_SKINNED_CUT_COUNT_CHANNEL] + 0.5);
    float grain   = resolveSeveredGrain(surfacePosition);
    float nearest = SEVERED_SIGHT_REACH;

    for (int i = 0; i < count; i++) {
        vec4  cut     = fetchCut(instance, i, 0);
        vec3  middle  = (u_view * vec4(cut.xyz, 1.0)).xyz;
        vec3  facing  = mat3(u_view) * fetchCut(instance, i, 1).xyz;
        float radius  = cut[ENGINE_SKINNED_CUT_RADIUS_CHANNEL];
        float toward  = dot(viewPosition, facing);
        float crossed = dot(middle, facing) / min(toward, -SEVERED_FACING_EPSILON);
        float share   = length(viewPosition * crossed - middle) / radius;

        if (toward < -SEVERED_FACING_EPSILON && crossed > 0.0 && crossed < 1.0 && share < nearest) {
            nearest        = share;
            severed.inside = true;
            severed.color  = resolveCutColor(share, grain);
            severed.normal = normalize(facing);
        }

        float reach = length(viewPosition - middle) / radius;

        severed.stain = max(severed.stain, 1.0 - smoothstep(1.0, SEVERED_STAIN_REACH, reach + grain * 0.4));
    }

    return severed;
}

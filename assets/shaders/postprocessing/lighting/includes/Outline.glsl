/*
 * Outline.glsl
 */

#include "includes/CameraData.glsl"
#include "includes/GBufferData.glsl"
#include "includes/GBufferNormal.glsl"
#include "includes/PostProcessData.glsl"
#include "postprocessing/includes/InverseDistance.glsl"

const float OUTLINE_EPSILON           = 0.000001;
const float OUTLINE_SILHOUETTE_START  = 0.012;
const float OUTLINE_SILHOUETTE_END    = 0.030;
const float OUTLINE_CREASE_START      = 0.15;
const float OUTLINE_CREASE_END        = 0.30;
const float OUTLINE_CREASE_WEIGHT     = 1.0;
const float OUTLINE_FADE_START        = 96.0;
const float OUTLINE_FADE_END          = 256.0;
const float OUTLINE_INK_SHADE         = 0.04;
const int   OUTLINE_NEIGHBOUR_COUNT   = 4;

const ivec2 OUTLINE_NEIGHBOURS[OUTLINE_NEIGHBOUR_COUNT] = ivec2[](
    ivec2(1, 0), ivec2(0, 1), ivec2(-1, 0), ivec2(0, -1));

float resolveCrease(vec3 neighbourNormal, vec3 normalView) {
    return 1.0 - dot(normalView, normalize(neighbourNormal));
}

float resolveOutline(ivec2 texel, float rawDepth, vec3 normalView, float fragDistance) {
    if (!u_outlineEnabled)
        return 0.0;

    float fade = 1.0 - smoothstep(OUTLINE_FADE_START, OUTLINE_FADE_END, fragDistance);

    if (fade <= 0.0)
        return 0.0;

    ivec2 limit         = textureSize(u_gDepth, 0) - 1;
    float centerInverse = resolveInverseDistance(rawDepth);
    float aroundInverse = 0.0;
    float crease        = 0.0;
    bool  smoothCenter  = isSmoothNormal(texelFetch(u_gNormal, texel, 0).rgb);

    for (int i = 0; i < OUTLINE_NEIGHBOUR_COUNT; i++) {
        ivec2 neighbour       = clamp(texel + OUTLINE_NEIGHBOURS[i] * u_outlineThickness, ivec2(0), limit);
        float neighbourDepth  = texelFetch(u_gDepth, neighbour, 0).r;
        vec3  neighbourNormal = texelFetch(u_gNormal, neighbour, 0).rgb;
        bool  sky             = neighbourDepth >= 1.0;
        bool  neighbourSmooth = !sky && isSmoothNormal(neighbourNormal);

        aroundInverse += smoothCenter && neighbourSmooth ? centerInverse : resolveInverseDistance(neighbourDepth);

        if (!smoothCenter && !neighbourSmooth && !sky && i < OUTLINE_NEIGHBOUR_COUNT / 2)
            crease = max(crease, resolveCrease(neighbourNormal, normalView));
    }

    float silhouette = float(OUTLINE_NEIGHBOUR_COUNT) - aroundInverse / max(centerInverse, OUTLINE_EPSILON);
    float ink        = max(
        smoothstep(OUTLINE_SILHOUETTE_START, OUTLINE_SILHOUETTE_END, silhouette),
        smoothstep(OUTLINE_CREASE_START, OUTLINE_CREASE_END, crease) * OUTLINE_CREASE_WEIGHT);

    return ink * fade * u_outlineStrength;
}

vec3 applyOutline(vec3 color, float outline) {
    return mix(color, color * OUTLINE_INK_SHADE, outline);
}

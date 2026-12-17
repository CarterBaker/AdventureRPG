/*
 * A leaf cluster is a sheaf of flat leaf cards through its centre: upright cards turned evenly about it and one
 * level card across it, each cut out of a transparent sprig in the fragment stage (see TreeLeafSprig.glsl). Each
 * card draws its own sprigs from the cluster's seed and its index, an upright card reaching as wide and as tall as
 * the cluster with its downward fronds falling short, so the sheaf stands as a half sphere, and the level one as
 * deep as it is wide. The whole cluster sways with the wind as one piece, so a sheaf never tears.
 */

#include "includes/CameraData.glsl"
#include "includes/TimeData.glsl"
#include "includes/WindData.glsl"
#include "trees/includes/TreeShading.glsl"
#include "includes/Angles.glsl"

const float TREE_LEAF_CARD_SEED_STEP  = 0.37;
const float TREE_LEAF_UNDERSIDE_REACH = 0.6;
const float TREE_LEAF_SWAY_BLOCKS     = 0.05;
const float TREE_LEAF_SWAY_SPEED      = 1.7;
const float TREE_LEAF_SWAY_WIND       = 0.15;
const float TREE_LEAF_SWAY_CALM       = 0.2;
const float TREE_LEAF_SWAY_SPREAD     = 0.3;

vec3 resolveTreeLeafSway(vec3 center, float seed) {
    float strength = clamp(u_windSpeed * TREE_LEAF_SWAY_WIND, TREE_LEAF_SWAY_CALM, 1.0);
    float phase    = u_time * TREE_LEAF_SWAY_SPEED + seed * TWO_PI
        + (center.x + center.z) * TREE_LEAF_SWAY_SPREAD;
    vec3  heading  = vec3(u_windDirection.x, 0.0, u_windDirection.z);

    if (dot(heading, heading) < WIND_CALM_HEADING_SQ)
        heading = vec3(1.0, 0.0, 0.0);

    return normalize(heading) * sin(phase) * TREE_LEAF_SWAY_BLOCKS * strength;
}

vec2 resolveTreeLeafCardRadii(int card, vec2 radii) {
    return card == ENGINE_TREE_LEAF_UPRIGHT_CARDS ? vec2(radii.x) : radii;
}

float resolveTreeLeafCardUnderside(int card) {
    return card == ENGINE_TREE_LEAF_UPRIGHT_CARDS ? 1.0 : TREE_LEAF_UNDERSIDE_REACH;
}

float resolveTreeLeafCardSeed(float seed, int card) {
    return fract(seed + float(card) * TREE_LEAF_CARD_SEED_STEP);
}

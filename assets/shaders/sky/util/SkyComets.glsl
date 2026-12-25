/*
 * The comets and meteors on the star sphere, seen as the stars are: only on a dark, clear sky, above the horizon. A
 * comet is a soft bright head, its color deepening outward, with a tail that widens and thins from it toward the point
 * the tail ends at, always away from the sun. A meteor is a thin streak, brightest at its head, dying back along its
 * trail.
 */

#include "includes/CelestialData.glsl"
#include "sky/util/SkyStars.glsl"

const float SKY_COMET_HEAD_RADIUS    = 0.0035;
const float SKY_COMET_HEAD_SWELL     = 0.6;
const float SKY_COMET_HEAD_GAIN      = 0.9;
const float SKY_COMET_HEAD_WHITENESS = 0.7;
const float SKY_COMET_TAIL_WIDTH     = 0.055;
const float SKY_COMET_TAIL_GAIN      = 0.32;
const float SKY_COMET_TAIL_FALLOFF   = 1.6;
const float SKY_COMET_LIGHT_KNEE     = 1.2;
const float SKY_METEOR_GAIN          = 1.5;
const float SKY_METEOR_PIXEL_SHARE   = 0.7;
const float SKY_METEOR_EPSILON       = 1e-8;
const vec3  SKY_METEOR_COLOR         = vec3(0.86, 0.95, 1.0);

vec3 resolveCometLight(vec3 sphereDir, vec4 head, vec3 tailEnd, vec3 tint, float pixelAngle) {
    vec3  offset = sphereDir - head.xyz;
    vec3  axis   = tailEnd - head.xyz;
    float reach  = max(length(axis), SKY_COMET_HEAD_RADIUS);
    vec3  along  = axis / reach;
    float run    = dot(offset, along);
    float aside  = length(offset - along * run);
    float light  = head.w / (head.w + SKY_COMET_LIGHT_KNEE);
    float radius = max(SKY_COMET_HEAD_RADIUS * (SKY_COMET_HEAD_SWELL + light), pixelAngle);
    float glow   = exp(-dot(offset, offset) / (radius * radius));
    float share  = clamp(run / reach, 0.0, 1.0);
    float width  = radius + SKY_COMET_TAIL_WIDTH * reach * share;
    float tail   = run > 0.0 ? pow(1.0 - share, SKY_COMET_TAIL_FALLOFF) * exp(-aside * aside / (width * width)) : 0.0;

    return light * (mix(tint, vec3(1.0), SKY_COMET_HEAD_WHITENESS) * glow * SKY_COMET_HEAD_GAIN
        + tint * tail * SKY_COMET_TAIL_GAIN);
}

vec3 resolveMeteorLight(vec3 sphereDir, vec4 head, vec4 tailEnd, float pixelAngle) {
    vec3  offset = sphereDir - head.xyz;
    vec3  axis   = tailEnd.xyz - head.xyz;
    float share  = clamp(dot(offset, axis) / max(dot(axis, axis), SKY_METEOR_EPSILON), 0.0, 1.0);
    float aside  = length(offset - axis * share);
    float width  = max(tailEnd.w, pixelAngle * SKY_METEOR_PIXEL_SHARE);
    float fade   = (1.0 - share) * (1.0 - share);

    return SKY_METEOR_COLOR * head.w * fade * exp(-aside * aside / (width * width)) * SKY_METEOR_GAIN;
}

vec3 drawComets(vec3 color, vec3 dir, float pixelAngle) {
    if (u_cometCount + u_meteorCount == 0)
        return color;

    float visibility = resolveStarVisibility(dir);

    if (visibility <= 0.0)
        return color;

    vec3 sphereDir = normalize(mat3(u_starRotation) * dir);
    vec3 light     = vec3(0.0);

    for (int i = 0; i < u_cometCount; i++)
        light += resolveCometLight(
            sphereDir, u_cometHeads[i], u_cometTails[i].xyz, u_cometColors[i].rgb, pixelAngle);

    for (int i = 0; i < u_meteorCount; i++)
        light += resolveMeteorLight(sphereDir, u_meteorHeads[i], u_meteorTails[i], pixelAngle);

    return color + light * visibility;
}

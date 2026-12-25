/*
 * The fixed stars behind an editor view of space, from the game's own catalogue: each a small round light no thinner
 * than the view's pixels, dimmed as it is spread, so the World Map's globe and its star map stand among the same stars.
 */

#include "sky/util/StarField.glsl"

uniform float u_pixelAngle;
uniform float u_starGain;

const float STAR_FIELD_RADIUS  = 0.0008;
const float STAR_BRIGHT_RADIUS = 0.0016;
const float STAR_FIELD_FALLOFF = 4.0;
const float STAR_PIXEL_SHARE   = 0.6;

vec3 starLight(vec3 sphereDir, float cells, float density, float salt, float radius) {
    float seed;
    vec4  star = dealStar(resolveStarCubeFace(sphereDir), cells, density, salt, seed);

    if (star.w <= 0.0)
        return vec3(0.0);

    float spread = max(radius, u_pixelAngle * STAR_PIXEL_SHARE);
    float energy = radius / spread;
    float offset = length(sphereDir - star.xyz) / spread;

    return resolveStarColor(seed) * pow(star.w, STAR_FIELD_FALLOFF) * energy * energy * exp(-offset * offset);
}

vec3 drawStarBackdrop(vec3 sphereDir) {
    return (starLight(sphereDir, SKY_STAR_FIELD_CELLS, SKY_STAR_FIELD_DENSITY, SKY_STAR_FIELD_SALT, STAR_FIELD_RADIUS)
        + starLight(sphereDir, SKY_STAR_BRIGHT_CELLS, SKY_STAR_BRIGHT_DENSITY, SKY_STAR_BRIGHT_SALT,
        STAR_BRIGHT_RADIUS)) * u_starGain;
}

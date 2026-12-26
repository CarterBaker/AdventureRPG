/*
 * The stars as a catalogue, read the same by every view of the sky. Every star has its own place in the universe, and
 * StarManager writes the ones seen from where the eye is into one picture, a cube of cells laid over the star sphere,
 * whose +Z is the ecliptic's north: a fine grid of faint points, a cell holding one, and a coarse grid of the bright
 * ones, a cell holding a few. A cell keeps a star's place in it, how it ranks among the stars seen, 0 the faintest and
 * 1 the brightest, and its tone, from hot blue to cool orange. The game's sky, the editor's globes in space and its
 * map of the star system therefore show the very same stars.
 */

#include "includes/Angles.glsl"

uniform sampler2D u_starSky;

const vec3  SKY_STAR_COLOR_HOT          = vec3(0.72, 0.82, 1.00);
const vec3  SKY_STAR_COLOR_MILD         = vec3(1.00, 0.98, 0.92);
const vec3  SKY_STAR_COLOR_COOL         = vec3(1.00, 0.78, 0.55);
const float SKY_STAR_MILD_REACH         = 0.35;
const float SKY_STAR_COOL_START         = 0.65;

vec3 resolveStarColor(float tone) {
    vec3 color = mix(SKY_STAR_COLOR_HOT, SKY_STAR_COLOR_MILD, smoothstep(0.0, SKY_STAR_MILD_REACH, tone));

    return mix(color, SKY_STAR_COLOR_COOL, smoothstep(SKY_STAR_COOL_START, 1.0, tone));
}

vec3 resolveStarCubeFace(vec3 sphereDir) {
    vec3 a = abs(sphereDir);
    vec3 face;

    if (a.x >= a.y && a.x >= a.z)
        face = vec3(sphereDir.yz / a.x, sphereDir.x > 0.0 ? 0.0 : 1.0);
    else if (a.y >= a.z)
        face = vec3(sphereDir.xz / a.y, sphereDir.y > 0.0 ? 2.0 : 3.0);
    else
        face = vec3(sphereDir.xy / a.z, sphereDir.z > 0.0 ? 4.0 : 5.0);

    return vec3(atan(face.xy) * FOUR_OVER_PI, face.z);
}

vec3 resolveStarCubeDirection(vec2 place, float face) {
    vec2  q    = tan(place * QUARTER_PI);
    float side = mod(face, 2.0) < 0.5 ? 1.0 : -1.0;

    if (face < 1.5)
        return normalize(vec3(side, q.x, q.y));

    if (face < 3.5)
        return normalize(vec3(q.x, side, q.y));

    return normalize(vec3(q.x, q.y, side));
}

vec4 readStar(vec3 face, int cells, int firstRow, int slot, out float tone) {
    ivec2 cell  = clamp(ivec2((face.xy * 0.5 + 0.5) * float(cells)), ivec2(0), ivec2(cells - 1));
    ivec2 texel = ivec2((slot * ENGINE_STAR_FACE_COUNT + int(face.z)) * cells + cell.x, firstRow + cell.y);
    vec4  star  = texelFetch(u_starSky, texel, 0);

    tone = star.a;

    if (star.b <= 0.0)
        return vec4(0.0);

    return vec4(resolveStarCubeDirection((vec2(cell) + star.rg) / float(cells) * 2.0 - 1.0, face.z), star.b);
}

vec4 readFieldStar(vec3 face, out float tone) {
    return readStar(face, ENGINE_STAR_FIELD_CELLS, 0, 0, tone);
}

vec4 readBrightStar(vec3 face, int slot, out float tone) {
    return readStar(face, ENGINE_STAR_BRIGHT_CELLS, ENGINE_STAR_FIELD_CELLS, slot, tone);
}

/*
 * The fixed stars as a catalogue, read the same by every view of the sky. Stars are dealt from a cube of cells laid
 * over the star sphere, whose +Z is the north celestial pole: a dense field of faint points and a sparse field of
 * bright ones, each with its own place, brightness and color. It reads no uniform, so the game's sky and the
 * editor's view of a globe from space show the very same stars.
 */

#include "includes/NoiseUtility.glsl"
#include "includes/Angles.glsl"

const float SKY_STAR_CELL_MARGIN        = 0.25;
const float SKY_STAR_FIELD_CELLS        = 80.0;
const float SKY_STAR_FIELD_DENSITY      = 0.34;
const float SKY_STAR_FIELD_SALT         = 0.0;
const float SKY_STAR_BRIGHT_CELLS       = 9.0;
const float SKY_STAR_BRIGHT_DENSITY     = 0.40;
const float SKY_STAR_BRIGHT_SALT        = 977.0;
const vec3  SKY_STAR_COLOR_HOT          = vec3(0.72, 0.82, 1.00);
const vec3  SKY_STAR_COLOR_MILD         = vec3(1.00, 0.98, 0.92);
const vec3  SKY_STAR_COLOR_COOL         = vec3(1.00, 0.78, 0.55);
const float SKY_STAR_TEMPERATURE_SPREAD = 3.71;
const float SKY_STAR_MILD_REACH         = 0.35;
const float SKY_STAR_COOL_START         = 0.65;
const float SKY_STAR_SEED_SALT          = 41.9;
const vec2  SKY_STAR_JITTER_SALT        = vec2(11.3, 23.7);

vec3 resolveStarColor(float seed) {
    float temperature = fract(seed * SKY_STAR_TEMPERATURE_SPREAD);
    vec3  color       = mix(SKY_STAR_COLOR_HOT, SKY_STAR_COLOR_MILD, smoothstep(0.0, SKY_STAR_MILD_REACH, temperature));

    return mix(color, SKY_STAR_COLOR_COOL, smoothstep(SKY_STAR_COOL_START, 1.0, temperature));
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

vec4 dealStar(vec3 face, float cells, float density, float salt, out float seed) {
    vec2  cell = floor((face.xy * 0.5 + 0.5) * cells);
    vec3  key  = vec3(cell, face.z * cells + salt);
    float roll = hash31(key);

    seed = hash31(key + SKY_STAR_SEED_SALT);

    if (roll > density)
        return vec4(0.0);

    vec2 jitter = vec2(hash31(key + SKY_STAR_JITTER_SALT.x), hash31(key + SKY_STAR_JITTER_SALT.y));
    vec2 place  = (cell + SKY_STAR_CELL_MARGIN + (1.0 - 2.0 * SKY_STAR_CELL_MARGIN) * jitter) / cells * 2.0 - 1.0;

    return vec4(resolveStarCubeDirection(place, face.z), roll / density);
}

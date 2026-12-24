/*
 * Light and color for water, shared by the surface and the underwater pass. Everything is lit by the same sun, moon
 * and sky the deferred pass uses, so water follows the time of day: turquoise shallows and deep blue at noon, warm
 * at sunset, dark slate under the moon. Direct light is cel banded into a few flat steps with thin soft edges, the
 * depth palette steps from shallow to mid to deep the same way (running fresh water through a palette of its own,
 * the bright azure of a cartoon river), and light under the surface dims with depth into a fog tinted by what
 * little sky reaches it. Caustics are a drifting cellular pattern on the same world-anchored lattice as the sea
 * noise, kept to bright cartoon lines; each cell's point circles on its own two phases, read as sines and cosines
 * from WaveManager's baked table and turned by the time, so no cell hashes or takes a sine of its own.
 */

#include "includes/SunLightData.glsl"
#include "includes/MoonLightData.glsl"
#include "includes/SkyColorData.glsl"
#include "includes/OceanData.glsl"
#include "includes/Angles.glsl"

uniform sampler2D u_oceanCausticPhases;

const vec3  WATER_SHALLOW_COLOR        = vec3(0.22, 0.80, 0.76);
const vec3  WATER_MID_COLOR            = vec3(0.07, 0.50, 0.66);
const vec3  WATER_DEEP_COLOR           = vec3(0.02, 0.16, 0.36);
const vec3  WATER_FOAM_COLOR           = vec3(0.96, 0.99, 1.00);
const vec3  WATER_RIVER_SHALLOW_COLOR  = vec3(0.36, 0.78, 0.97);
const vec3  WATER_RIVER_MID_COLOR      = vec3(0.17, 0.57, 0.91);
const vec3  WATER_RIVER_DEEP_COLOR     = vec3(0.09, 0.37, 0.76);
const vec3  WATER_ABSORPTION           = vec3(0.42, 0.13, 0.08);
const float WATER_MID_DEPTH_BLOCKS     = 2.5;
const float WATER_DEEP_DEPTH_BLOCKS    = 9.0;
const float WATER_DEPTH_BAND_SOFTNESS  = 0.6;
const float WATER_AMBIENT_ZENITH_SHARE = 0.55;
const float WATER_AMBIENT_SCALE        = 0.75;
const float WATER_AMBIENT_FLOOR        = 0.035;
const float WATER_MOON_MAX_INTENSITY   = 0.18;
const float WATER_CEL_SHADOW           = 0.35;
const float WATER_CEL_MID              = 0.72;
const float WATER_CEL_LOW_EDGE         = 0.08;
const float WATER_CEL_HIGH_EDGE        = 0.55;
const float WATER_CEL_SOFTNESS         = 0.04;

const float UNDERWATER_DENSITY          = 0.045;
const float UNDERWATER_DEPTH_DIMMING    = 0.035;
const float UNDERWATER_MIN_LIGHT        = 0.18;
const vec3  UNDERWATER_TINT             = vec3(0.55, 0.85, 0.95);

const float CAUSTIC_LATTICE_SCALE       = 96.0;
const float CAUSTIC_JITTER              = 0.42;
const float CAUSTIC_SPEED               = 0.6;
const float CAUSTIC_LINE_WIDTH          = 0.09;
const float CAUSTIC_STRENGTH            = 0.55;
const float CAUSTIC_DEPTH_BLOCKS        = 7.0;
const float WATER_CAUSTIC_FAR_SQ        = 8.0;

float resolveWaterCelBand(float lambert) {
    float low  = smoothstep(WATER_CEL_LOW_EDGE - WATER_CEL_SOFTNESS, WATER_CEL_LOW_EDGE + WATER_CEL_SOFTNESS,
        lambert);
    float high = smoothstep(WATER_CEL_HIGH_EDGE - WATER_CEL_SOFTNESS, WATER_CEL_HIGH_EDGE + WATER_CEL_SOFTNESS,
        lambert);

    return mix(WATER_CEL_SHADOW, mix(WATER_CEL_MID, 1.0, high), low);
}

vec3 resolveWaterAmbient() {
    vec3 sky = mix(u_skyHorizonColor, u_skyZenithColor, WATER_AMBIENT_ZENITH_SHARE);

    return sky * WATER_AMBIENT_SCALE + vec3(WATER_AMBIENT_FLOOR);
}

vec3 resolveWaterDirectLight(vec3 normal) {
    vec3  sunDir   = normalize(u_sunDirection);
    vec3  moonDir  = normalize(u_moonDirection);
    float sunBand  = resolveWaterCelBand(max(dot(normal, sunDir), 0.0));
    float moonBand = resolveWaterCelBand(max(dot(normal, moonDir), 0.0));
    float moonInt  = min(u_moonIntensity, WATER_MOON_MAX_INTENSITY);

    return u_sunColor * (u_sunIntensity * sunBand) + u_moonColor * MOON_LIGHT_TINT * (moonInt * moonBand);
}

vec3 resolveWaterLight(vec3 normal) {
    return resolveWaterAmbient() + resolveWaterDirectLight(normal);
}

float resolveWaterLitAmount(vec3 normal) {
    float sunDiff  = max(dot(normal, normalize(u_sunDirection)), 0.0);
    float moonDiff = max(dot(normal, normalize(u_moonDirection)), 0.0);

    return clamp(sunDiff + moonDiff * 0.5, 0.0, 1.0);
}

vec3 resolveWaterPalette(float depthBlocks, vec3 shallow, vec3 middle, vec3 deep) {
    float mid    = smoothstep(WATER_MID_DEPTH_BLOCKS - WATER_DEPTH_BAND_SOFTNESS,
        WATER_MID_DEPTH_BLOCKS + WATER_DEPTH_BAND_SOFTNESS, depthBlocks);
    float bottom = smoothstep(WATER_DEEP_DEPTH_BLOCKS - WATER_DEPTH_BAND_SOFTNESS,
        WATER_DEEP_DEPTH_BLOCKS + WATER_DEPTH_BAND_SOFTNESS, depthBlocks);

    return mix(mix(shallow, middle, mid), deep, bottom);
}

vec3 resolveWaterBodyColor(float depthBlocks) {
    return resolveWaterPalette(depthBlocks, WATER_SHALLOW_COLOR, WATER_MID_COLOR, WATER_DEEP_COLOR);
}

vec3 resolveRiverBodyColor(float depthBlocks) {
    return resolveWaterPalette(depthBlocks, WATER_RIVER_SHALLOW_COLOR, WATER_RIVER_MID_COLOR, WATER_RIVER_DEEP_COLOR);
}

vec3 resolveWaterTransmittance(float thicknessBlocks) {
    return exp(-WATER_ABSORPTION * max(thicknessBlocks, 0.0));
}

float resolveUnderwaterLight(float depthBlocks) {
    return max(exp(-depthBlocks * UNDERWATER_DEPTH_DIMMING), UNDERWATER_MIN_LIGHT);
}

vec3 resolveUnderwaterFogColor(float depthBlocks) {
    vec3 light = resolveWaterAmbient() + u_sunColor * u_sunIntensity * WATER_CEL_MID
        + u_moonColor * MOON_LIGHT_TINT * min(u_moonIntensity, WATER_MOON_MAX_INTENSITY);

    return mix(WATER_MID_COLOR, WATER_DEEP_COLOR, 1.0 - resolveUnderwaterLight(depthBlocks))
        * light * resolveUnderwaterLight(depthBlocks);
}

vec3 applyUnderwaterFog(vec3 color, float distanceBlocks, float depthBlocks) {
    vec3  tinted     = color * UNDERWATER_TINT * resolveUnderwaterLight(depthBlocks);
    float visibility = exp(-distanceBlocks * UNDERWATER_DENSITY);

    return mix(resolveUnderwaterFogColor(depthBlocks), tinted, visibility);
}

float sampleCausticEdge(vec2 lattice, float time) {
    vec2  cell     = floor(lattice);
    vec2  local    = lattice - cell;
    vec2  turn     = vec2(sin(time * CAUSTIC_SPEED), cos(time * CAUSTIC_SPEED));
    float nearest  = WATER_CAUSTIC_FAR_SQ;
    float second   = WATER_CAUSTIC_FAR_SQ;

    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2  offset = vec2(float(x), float(y));
            vec4  phases = texelFetch(u_oceanCausticPhases,
                ivec2(mod(cell + offset, float(ENGINE_OCEAN_CAUSTIC_TILE_CELLS))), 0);
            vec2  swing  = vec2(turn.x * phases.y + turn.y * phases.x, turn.y * phases.w - turn.x * phases.z);
            vec2  point  = offset + 0.5 + swing * CAUSTIC_JITTER - local;
            float dist   = dot(point, point);

            if (dist < nearest) {
                second  = nearest;
                nearest = dist;
            } else if (dist < second) {
                second = dist;
            }
        }
    }

    return sqrt(second) - sqrt(nearest);
}

float sampleWaterCaustics(vec2 lattice, float depthBlocks) {
    float edge  = sampleCausticEdge(lattice * CAUSTIC_LATTICE_SCALE, u_oceanSurface.w);
    float lines = 1.0 - smoothstep(CAUSTIC_LINE_WIDTH * 0.5, CAUSTIC_LINE_WIDTH, edge);
    float reach = 1.0 - smoothstep(0.0, CAUSTIC_DEPTH_BLOCKS, depthBlocks);

    return lines * reach * CAUSTIC_STRENGTH * u_sunIntensity;
}

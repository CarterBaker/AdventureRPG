/*
 * The GPU side of WaveManager, kept formula for formula with OceanWaveUtility so a tessellated vertex and a gameplay
 * query at the same position agree on where the sea stands. Sea state is weather turbulence plus a calm floor, scaled
 * by a drifting periodic noise (how much wave this patch of sea is raising right now) and by the exposure of the water
 * (a pond is never more than glassy). That noise is read, not computed: WaveManager bakes it once into a tiling map,
 * and its four nearest texels are fetched and blended exactly as OceanWaveUtility does. It splits into short chop and
 * long swell, and every wave is a crest-sharpened sine with a zero mean, so peaks are pointed and troughs are broad.
 * Ripples, foam breakup and caustics are visual layers that ride the same world-anchored lattice as the sea noise, an
 * exact multiple of it, so they stay put while the grid's reference chunk moves and close up seamlessly across the
 * world's wrap. They are read too: WaveManager bakes a tile of the same gradient noise holding each texel's value and
 * its slope along both axes, filtered by the hardware, so a ripple's slope is one fetch a layer rather than three
 * noise evaluations, and each use reads the tile at its own offset.
 */

#include "includes/OceanData.glsl"

uniform sampler2D u_oceanSeaNoise;
uniform sampler2D u_oceanDetailNoise;

struct OceanState {
    float seaState;
    float chop;
    float swell;
};

const float OCEAN_RIPPLE_LATTICE_SCALE   = 64.0;
const float OCEAN_RIPPLE_DETAIL_SCALE    = 160.0;
const float OCEAN_RIPPLE_DETAIL_SPEED    = 0.35;
const float OCEAN_RIPPLE_DETAIL_WEIGHT   = 0.5;
const float OCEAN_RIPPLE_CALM_STRENGTH   = 0.12;
const float OCEAN_RIPPLE_STATE_STRENGTH  = 0.06;
const float OCEAN_RIPPLE_STATE_MAX       = 4.0;
const vec2  OCEAN_RIPPLE_OFFSET          = vec2(0.0, 0.0);
const vec2  OCEAN_RIPPLE_DETAIL_OFFSET   = vec2(23.0, 41.0);

float sampleOceanTurbulence(vec2 pos) {
    float weightedStrength = u_oceanSurface.z;
    float totalWeight      = 1.0;
    int   cellCount        = min(u_oceanTurbulenceCount, ENGINE_OCEAN_TURBULENCE_UBO_MAX_ENTRIES);

    for (int i = 0; i < cellCount; i++) {
        vec4  cell = u_oceanTurbulenceCells[i];
        float t    = 1.0 - length(pos - cell.xy) / cell.z;

        if (t <= 0.0)
            continue;

        float influence = t * t * (3.0 - 2.0 * t) * cell.w;
        float strength  = u_oceanTurbulenceStrengths[i / ENGINE_OCEAN_TURBULENCE_STRENGTHS_PER_VECTOR]
            [i % ENGINE_OCEAN_TURBULENCE_STRENGTHS_PER_VECTOR];

        weightedStrength += strength * influence;
        totalWeight      += influence;
    }

    return weightedStrength / totalWeight;
}

float readOceanExposure(int x, int z) {
    int index = z * ENGINE_OCEAN_EXPOSURE_GRID_SIZE + x;
    int vector = index / ENGINE_OCEAN_EXPOSURE_VALUES_PER_VECTOR;

    return u_oceanExposure[vector][index % ENGINE_OCEAN_EXPOSURE_VALUES_PER_VECTOR];
}

float sampleOceanExposure(vec2 pos) {
    float maxCell = float(ENGINE_OCEAN_EXPOSURE_GRID_SIZE - 1);
    vec2  cell    = clamp((pos - u_oceanExposureGrid.xy) / u_oceanExposureGrid.z - 0.5, 0.0, maxCell);
    ivec2 cell0   = ivec2(floor(cell));
    ivec2 cell1   = min(cell0 + 1, ivec2(ENGINE_OCEAN_EXPOSURE_GRID_SIZE - 1));
    vec2  t       = cell - vec2(cell0);

    float top    = mix(readOceanExposure(cell0.x, cell0.y), readOceanExposure(cell1.x, cell0.y), t.x);
    float bottom = mix(readOceanExposure(cell0.x, cell1.y), readOceanExposure(cell1.x, cell1.y), t.x);

    return mix(top, bottom, t.y);
}

vec2 resolveOceanLattice(vec2 pos) {
    return pos * u_oceanNoise.zw + u_oceanNoise.xy;
}

float readOceanSeaNoise(int x, int z) {
    return texelFetch(u_oceanSeaNoise, ivec2(x, z), 0).r;
}

float sampleOceanSeaNoise(vec2 pos) {
    vec2  lattice = resolveOceanLattice(pos);
    vec2  texel   = mod(lattice, float(ENGINE_OCEAN_SEA_NOISE_TILE_CELLS))
        * float(ENGINE_OCEAN_SEA_NOISE_TEXELS_PER_CELL);
    ivec2 cell    = ivec2(texel);
    vec2  t       = texel - vec2(cell);
    ivec2 cell0   = cell % ENGINE_OCEAN_SEA_NOISE_MAP_SIZE;
    ivec2 cell1   = (cell0 + 1) % ENGINE_OCEAN_SEA_NOISE_MAP_SIZE;

    float top     = mix(readOceanSeaNoise(cell0.x, cell0.y), readOceanSeaNoise(cell1.x, cell0.y), t.x);
    float bottom  = mix(readOceanSeaNoise(cell0.x, cell1.y), readOceanSeaNoise(cell1.x, cell1.y), t.x);

    return mix(u_oceanNoiseRange.x, u_oceanNoiseRange.y, mix(top, bottom, t.y));
}

OceanState resolveOceanState(vec2 pos) {
    OceanState state;

    state.seaState = (u_oceanSeaState.x + sampleOceanTurbulence(pos)) * sampleOceanSeaNoise(pos)
        * sampleOceanExposure(pos);
    state.chop     = min(state.seaState * u_oceanWaveScale.x, u_oceanWaveScale.y);
    state.swell    = clamp((state.seaState - u_oceanSeaState.y) * u_oceanWaveScale.z, 0.0, u_oceanWaveScale.w);

    return state;
}

float oceanWaveShape(float theta) {
    return (exp(u_oceanSeaState.z * (sin(theta) - 1.0)) - u_oceanSeaState.w) / (1.0 - u_oceanSeaState.w);
}

float oceanWaveShapeSlope(float theta) {
    return u_oceanSeaState.z * cos(theta) * exp(u_oceanSeaState.z * (sin(theta) - 1.0))
        / (1.0 - u_oceanSeaState.w);
}

float oceanWaveAmplitude(int waveIndex, OceanState state) {
    return (waveIndex < ENGINE_OCEAN_WAVE_SWELL_COUNT ? state.swell : state.chop) * u_oceanWaves[waveIndex].w;
}

float sampleOceanDisplacement(vec2 pos, OceanState state) {
    float displacement = 0.0;

    for (int i = 0; i < ENGINE_OCEAN_WAVE_COUNT; i++) {
        vec4 wave = u_oceanWaves[i];
        displacement += oceanWaveAmplitude(i, state) * oceanWaveShape(dot(wave.xy, pos) + wave.z);
    }

    return displacement;
}

vec2 sampleOceanSlope(vec2 pos, OceanState state) {
    vec2 slope = vec2(0.0);

    for (int i = 0; i < ENGINE_OCEAN_WAVE_COUNT; i++) {
        vec4 wave = u_oceanWaves[i];
        slope += wave.xy * (oceanWaveAmplitude(i, state) * oceanWaveShapeSlope(dot(wave.xy, pos) + wave.z));
    }

    return slope;
}

float resolveOceanWhitecap(OceanState state, float displacement) {
    float crest = displacement / max(state.chop + state.swell, u_oceanWhitecap.w);

    return smoothstep(u_oceanWhitecap.x, u_oceanWhitecap.y, state.seaState)
        * smoothstep(u_oceanWhitecap.z, 1.0, crest);
}

float readOceanHullHalfBeam(int base, int station) {
    int vector = base + ENGINE_OCEAN_HULL_HEADER_VECTORS + station / ENGINE_VECTOR4_COMPONENT_COUNT;

    return u_oceanHulls[vector][station % ENGINE_VECTOR4_COMPONENT_COUNT];
}

bool isInsideOceanHull(vec3 pos) {
    int hullCount = min(u_oceanHullCount, ENGINE_OCEAN_HULL_MAX_ENTRIES);

    for (int i = 0; i < hullCount; i++) {
        int  base   = i * ENGINE_OCEAN_HULL_VECTORS_PER_ENTRY;
        vec4 point  = vec4(pos, 1.0);
        vec3 mask   = vec3(dot(u_oceanHulls[base], point), dot(u_oceanHulls[base + 1], point),
            dot(u_oceanHulls[base + 2], point));
        vec4 extent = u_oceanHulls[base + 3];

        if (mask.x < 0.0 || mask.x > extent.x || mask.y < extent.y || mask.y > extent.z)
            continue;

        float station  = clamp(mask.x / extent.x * float(ENGINE_OCEAN_HULL_STATIONS) - 0.5,
            0.0, float(ENGINE_OCEAN_HULL_STATIONS - 1));
        int   first    = int(floor(station));
        int   second   = min(first + 1, ENGINE_OCEAN_HULL_STATIONS - 1);
        float halfBeam = mix(readOceanHullHalfBeam(base, first), readOceanHullHalfBeam(base, second),
            station - float(first));

        if (abs(mask.z) < halfBeam)
            return true;
    }

    return false;
}

vec3 sampleOceanDetailNoise(vec2 cells) {
    return texture(u_oceanDetailNoise, fract(cells / float(ENGINE_OCEAN_DETAIL_NOISE_TILE_CELLS))).rgb;
}

vec2 sampleOceanRippleSlope(vec2 pos, float seaState) {
    vec2  lattice  = resolveOceanLattice(pos);
    vec2  across   = normalize(vec2(-u_oceanWaves[0].y, u_oceanWaves[0].x));
    vec2  drift    = across * (u_oceanSurface.w * OCEAN_RIPPLE_DETAIL_SPEED);
    vec2  broad    = sampleOceanDetailNoise(lattice * OCEAN_RIPPLE_LATTICE_SCALE + OCEAN_RIPPLE_OFFSET).gb
        * OCEAN_RIPPLE_LATTICE_SCALE;
    vec2  fine     = sampleOceanDetailNoise(lattice * OCEAN_RIPPLE_DETAIL_SCALE + drift + OCEAN_RIPPLE_DETAIL_OFFSET).gb
        * OCEAN_RIPPLE_DETAIL_SCALE;
    float strength = OCEAN_RIPPLE_CALM_STRENGTH
        + OCEAN_RIPPLE_STATE_STRENGTH * min(seaState, OCEAN_RIPPLE_STATE_MAX);

    return (broad + fine * OCEAN_RIPPLE_DETAIL_WEIGHT) * u_oceanNoise.zw * strength;
}

vec3 slopeToNormal(vec2 slope) {
    return normalize(vec3(-slope.x, 1.0, -slope.y));
}

/*
 * The ocean UBO, filled per grid by WaveBufferSystem: the waves with their phases already advanced, the turbulence
 * cells and their strengths, the exposure window, the sea's surface, state, whitecaps, noise and tessellation, and
 * the hulls the sea is kept out of (VehicleHullMaskSystem). Positions are in blocks relative to the grid's
 * reference chunk.
 */

layout(std140) uniform OceanData {
    vec4  u_oceanWaves[ENGINE_OCEAN_WAVE_COUNT];
    vec4  u_oceanTurbulenceCells[ENGINE_OCEAN_TURBULENCE_UBO_MAX_ENTRIES];
    vec4  u_oceanTurbulenceStrengths[ENGINE_OCEAN_TURBULENCE_STRENGTH_VECTORS];
    vec4  u_oceanExposure[ENGINE_OCEAN_EXPOSURE_VECTOR_COUNT];
    vec4  u_oceanSurface;
    vec4  u_oceanWaveScale;
    vec4  u_oceanSeaState;
    vec4  u_oceanWhitecap;
    vec4  u_oceanNoise;
    vec2  u_oceanNoiseRange;
    vec4  u_oceanExposureGrid;
    vec4  u_oceanCamera;
    vec4  u_oceanTessellation;
    vec2  u_oceanNoisePeriod;
    int   u_oceanTurbulenceCount;
    vec4  u_oceanHulls[ENGINE_OCEAN_HULL_VECTOR_COUNT];
    int   u_oceanHullCount;
};

/*
 * The natural noise lattice, baked once by NaturalNoiseSystem exactly as NaturalNoiseUtility stores it, so physics
 * and rendering read the same field: four channels per cell, laid out x times the period plus z. The lattice spans
 * a whole number of chunks that divides every world, and positions relative to the player's chunk are folded onto
 * it, so the field is a pure function of world position and wraps with the world.
 */

#include "includes/PlayerPositionData.glsl"

layout(std140) uniform NaturalNoiseData {
    vec4 u_naturalNoiseLattice[ENGINE_NATURAL_NOISE_LATTICE_PERIOD * ENGINE_NATURAL_NOISE_LATTICE_PERIOD];
};

vec4 fetchNaturalNoise(float cellA, float cellB) {
    int a = int(mod(cellA, float(ENGINE_NATURAL_NOISE_LATTICE_PERIOD)));
    int b = int(mod(cellB, float(ENGINE_NATURAL_NOISE_LATTICE_PERIOD)));
    return u_naturalNoiseLattice[a * ENGINE_NATURAL_NOISE_LATTICE_PERIOD + b];
}

vec4 sampleNaturalNoise(vec2 lattice) {
    vec2 cell = floor(lattice);
    vec2 f    = lattice - cell;
    vec2 w    = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);

    vec4 n00 = fetchNaturalNoise(cell.x,       cell.y);
    vec4 n10 = fetchNaturalNoise(cell.x + 1.0, cell.y);
    vec4 n01 = fetchNaturalNoise(cell.x,       cell.y + 1.0);
    vec4 n11 = fetchNaturalNoise(cell.x + 1.0, cell.y + 1.0);

    return mix(mix(n00, n10, w.x), mix(n01, n11, w.x), w.y);
}

int wrapNaturalNoiseChunk(int chunk) {
    int period = ENGINE_NATURAL_NOISE_PERIOD_CHUNKS;

    return ((chunk % period) + period) % period;
}

vec3 toNaturalNoiseLattice(vec3 position) {
    vec2 origin = vec2(
        float(wrapNaturalNoiseChunk(u_playerChunkX)),
        float(wrapNaturalNoiseChunk(u_playerChunkZ))) * float(ENGINE_CHUNK_SIZE);

    return vec3(position.x + origin.x, position.y, position.z + origin.y) / ENGINE_NATURAL_NOISE_CELL_BLOCKS;
}

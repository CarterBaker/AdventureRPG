/*
 * Lays a face's texture once per block. The face's planar coordinate runs continuously across a merged quad and the
 * tile repeats over it, so its UVs need no wrapping of their own. A natural top or bottom face spins its tile by a
 * hash of the block it belongs to, found a quarter block behind the sampled position, inside the owning sub-block,
 * so a sub-block face inside its block or on either side of a block boundary always resolves to its own block; each
 * face ordinal salts the hash so a block's faces spin apart. The spin turns the UV about each block's centre, and
 * FaceGradient.glsl turns the screen gradients with it.
 */

#include "surface/includes/SurfaceTessellationTier.glsl"

const ivec3 BLOCK_HASH_PRIMES  = ivec3(1619, 31337, 6271);
const ivec3 BLOCK_HASH_SALTS   = ivec3(7, 13, 3);
const int   BLOCK_HASH_MIX     = 1540483477;
const int   BLOCK_HASH_SHIFT_A = 14;
const int   BLOCK_HASH_SHIFT_B = 10;
const int   BLOCK_HASH_SHIFT_C = 24;

int blockPosHash(ivec3 p) {
    ivec3 terms = p * BLOCK_HASH_PRIMES;
    int   h     = terms.x + terms.y + terms.z;

    h ^= (h >> BLOCK_HASH_SHIFT_A);
    h *= BLOCK_HASH_MIX;
    h ^= (h >> BLOCK_HASH_SHIFT_B);
    h ^= (h >> BLOCK_HASH_SHIFT_C);

    return h;
}

int resolveNaturalSpin(vec3 localPos, vec3 normal, int faceOrdinal) {
    ivec3 blockPos = ivec3(floor(localPos - normal * (ENGINE_SUB_BLOCK_SIZE * 0.5)));
    int   hash     = blockPosHash((blockPos & ivec3(ENGINE_CHUNK_SIZE - 1)) + BLOCK_HASH_SALTS * faceOrdinal);

    return abs(hash) & (ENGINE_ENCODED_FACE_SPIN_COUNT - 1);
}

ivec2 resolveFaceLayout(vec3 localPos, vec3 normal, float encodedFaceF) {
    int encodedFace = int(encodedFaceF);

    if (encodedFace >= ENGINE_ENCODED_FACE_NATURAL_FULL_OFFSET)
        return ivec2(0, resolveNaturalSpin(localPos, normal, encodedFace - ENGINE_ENCODED_FACE_NATURAL_FULL_OFFSET));

    vec2 faceData = u_faceOrientations[encodedFace];
    return ivec2(int(faceData.x), int(faceData.y));
}

vec2 resolveFacePlanar(vec3 localPos, int axisMode) {
    if (axisMode == ENGINE_BLOCK_FACE_AXIS_MODE_HORIZONTAL) return localPos.xz;
    if (axisMode == ENGINE_BLOCK_FACE_AXIS_MODE_EAST_WEST) return localPos.zy;
    return localPos.xy;
}

vec2 spinTileVector(vec2 v, int spin) {
    if (spin == 1) return vec2(-v.y,  v.x);
    if (spin == 2) return vec2(-v.x, -v.y);
    if (spin == 3) return vec2( v.y, -v.x);
    return v;
}

vec2 tileUV(vec3 localPos, vec3 normal, float encodedFace) {
    ivec2 faceLayout = resolveFaceLayout(localPos, normal, encodedFace);
    return spinTileVector(resolveFacePlanar(localPos, faceLayout.x) - 0.5, faceLayout.y) + 0.5;
}

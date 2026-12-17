/*
 * Grows a covering over the face it was laid on. The face's coverage word names the covering, whether the face
 * shows its top or its side tile, and the level it has reached. Within the detail radius the covering is drawn in
 * full: its growth map holds, per texel, the share of the full level at which that texel is overgrown, so as the
 * level rises the covering fills in blade by blade exactly where its growth map says. A top tile always takes the
 * spin a natural top face takes from its block, so a covering never repeats block to block; a side tile follows the
 * host's face, so its fringe always hangs from the upper edge. Texels the covering leaves transparent keep the
 * block beneath, and the covering swaps in its own normal, specular and ambient occlusion where it shows. The
 * biome's tint, carried in the vertex color, colors only the covering's unsaturated texels, as far as its tint
 * strength allows, so grey blades take the biome's color while a flower's own hue survives. Beyond the radius the
 * covering is approximated without a texture read: the face blends toward the tinted average CoveringBufferSystem
 * bakes, by exactly the share a full draw would show, with the same cutoff and chroma band.
 */

#include "includes/CoveringData.glsl"
#include "includes/FaceDirection.glsl"

int toCoveringID(int word) {
    return word >> ENGINE_COVERAGE_VERTEX_ID_SHIFT;
}

bool isSideCoverage(int word) {
    return (word & ENGINE_COVERAGE_VERTEX_SIDE_BIT) != 0;
}

bool isGrownAt(float growth, int level) {
    return growth <= float(level) / float(ENGINE_COVERAGE_LEVEL_MAX);
}

float unpackRevealShare(ivec4 shares, int level) {
    int word  = shares[level / ENGINE_COVERAGE_SHARES_PER_WORD];
    int shift = (level % ENGINE_COVERAGE_SHARES_PER_WORD) * ENGINE_COVERAGE_SHARE_BITS;

    return float((word >> shift) & ENGINE_COVERAGE_SHARE_MAX) / float(ENGINE_COVERAGE_SHARE_MAX);
}

vec3 tintCovering(vec3 coverAlbedo, int coveringID, vec3 biomeTint) {
    float chroma     = max(coverAlbedo.r, max(coverAlbedo.g, coverAlbedo.b))
        - min(coverAlbedo.r, min(coverAlbedo.g, coverAlbedo.b));
    float tintWeight = u_coveringStyle[coveringID].x
        * (1.0 - smoothstep(ENGINE_COVERAGE_TINT_CHROMA_LOW, ENGINE_COVERAGE_TINT_CHROMA_HIGH, chroma));
    return coverAlbedo * mix(vec3(1.0), biomeTint, tintWeight);
}

bool sampleCoverageDetail(
    FaceUV face,
    FaceUV topFace,
    float coverageWord,
    vec3 biomeTint,
    vec3 worldNormal,
    mat4 viewMat,
    out vec3 albedo,
    out vec3 normalView,
    out float specular,
    out float ao) {
    int word       = int(coverageWord + 0.5);
    int coveringID = toCoveringID(word);

    albedo     = vec3(0.0);
    normalView = vec3(0.0);
    specular   = 0.0;
    ao         = 1.0;

    if (coveringID == 0)
        return false;

    int  level = word & ENGINE_COVERAGE_LEVEL_MAX;
    vec4 tiles = u_coveringTiles[coveringID];

    bool     side  = isSideCoverage(word);
    FaceUV   cover = side ? face : topFace;
    TileRead tile  = resolveTileReadGrad(int((side ? tiles.z : tiles.x) + 0.5), cover.dx, cover.dy);

    float growth = sampleTileExtra(tile, cover.uv, cover.dx, cover.dy).r;

    if (!isGrownAt(growth, level))
        return false;

    vec4 coverAlbedo = sampleTileAlbedo(tile, cover.uv, cover.dx, cover.dy);

    if (coverAlbedo.a < ENGINE_COVERAGE_ALPHA_CUTOFF)
        return false;

    vec4 material = sampleTileMaterial(tile, cover.uv, cover.dx, cover.dy);

    albedo     = tintCovering(coverAlbedo.rgb, coveringID, biomeTint);
    normalView = toViewSpaceNormal(sampleTileNormal(tile, cover.uv, cover.dx, cover.dy), worldNormal, viewMat);
    specular   = material.g;
    ao         = material.r;
    return true;
}

vec3 approximateCoverage(vec3 baseAlbedo, float coverageWord, vec3 biomeTint) {
    int word       = int(coverageWord + 0.5);
    int coveringID = toCoveringID(word);

    if (coveringID == 0)
        return baseAlbedo;

    int   level = word & ENGINE_COVERAGE_LEVEL_MAX;
    int   face  = coveringID * 2 + (isSideCoverage(word) ? 1 : 0);
    float share = unpackRevealShare(u_coveringRevealShares[face], level);

    vec3 cover = u_coveringRevealColor[face].rgb
        + u_coveringStyle[coveringID].x * u_coveringRevealTintable[face].rgb * (biomeTint - 1.0);

    return mix(baseAlbedo, cover, share);
}

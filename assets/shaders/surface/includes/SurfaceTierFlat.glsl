/*
 * The flat tier: albedo only, the face's own normal and no ambient occlusion or specular read. Every fragment runs
 * it first: it is the whole material beyond the detail radius, and the albedo the detail tier blends from within
 * it. It answers false where the fragment is to be discarded, and the caller discards in main, since a discard
 * inside a function with out parameters is refused by some drivers.
 */

const float FLAT_TIER_SPECULAR = 0.0;
const float FLAT_TIER_AO       = 1.0;

bool shadeSurfaceFlat(
    TileRead tile,
    FaceUV face,
    vec3 worldNormal,
    mat4 viewMat,
    out vec3 outAlbedo,
    out vec3 outNormalView,
    out float outSpecular,
    out float outAO) {
    vec4 albedo = sampleTileAlbedo(tile, face.uv, face.dx, face.dy);

    if (albedo.a < TILE_ALPHA_CUTOFF)
        return false;

    outAlbedo     = albedo.rgb;
    outNormalView = normalize(mat3(viewMat) * worldNormal);
    outSpecular   = FLAT_TIER_SPECULAR;
    outAO         = FLAT_TIER_AO;
    return true;
}

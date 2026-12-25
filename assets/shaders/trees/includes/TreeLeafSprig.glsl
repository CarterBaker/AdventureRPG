/*
 * Every leaf card is cut out of a transparent sprig texture drawn right here: fronds radiate from the card's centre
 * out toward the cluster's rim, each a thin stem with leaves branching out on both sides, angled toward its tip,
 * widest midway along and shrinking to the tip, and on an upright card the fronds reaching down fall short of the
 * rim, so every sheaf stands as a half sphere of foliage. Nothing reaches past the rim. A fragment between the
 * leaves is discarded, so the sheaf reads as layered foliage the branches and sky show through, and nothing is
 * traced and no depth written, so the cards keep the early depth test. The leaves wear the species' leaf texture,
 * repeating once per block across the card, and where that texture leaves a gap so does the leaf, save while the
 * texture streams in and only its blurred fallback can be read, when the traced sprig alone cuts the leaf so a
 * crown never blinks out as its look changes. A texture read from a blurred mip level averages its leaves into its
 * gaps, so its alpha is raised by how many texels the fragment spans before the gap test, the way foliage keeps its
 * coverage across mips, and a crown keeps the same fill whichever level, tier or look reads it. Light rounds the
 * sheaf into a dome: each fragment's normal leans from its card's facing toward the way out from the cluster's
 * centre, and the clump darkens toward its heart and its underside. Far off, where a leaf would shrink below a
 * pixel, leaves and stems widen with the fragment's footprint, so a distant sheaf fills in rather than shimmering
 * away, and a stem thinner than its footprint wears its leaves' shade, so no spokes show from afar. Once the
 * widened leaves of one frond already overlap row on row, the sheaf is read as solid foliage out to each frond's
 * ragged reach, its blades never traced, so a far crown costs a fraction of a near one and looks the same. A card
 * turning edge-on to the camera draws in toward its centre, so no card ever shows as a streak. Fragment stage only.
 */

#include "includes/NoiseUtility.glsl"
#include "includes/TileTextures.glsl"
#include "trees/includes/TreeLeaf.glsl"
#include "includes/Angles.glsl"
#include "includes/SnowDust.glsl"

const float TREE_LEAF_MIN_LENGTH      = 0.0001;
const float TREE_LEAF_FROND_ARC       = 0.7;
const float TREE_LEAF_FROND_MIN       = 6.0;
const float TREE_LEAF_FROND_MAX       = 16.0;
const float TREE_LEAF_FROND_JITTER    = 0.45;
const float TREE_LEAF_FROND_RAGGED    = 0.7;
const float TREE_LEAF_FROND_RISE      = 0.3;
const float TREE_LEAF_STEM_BLOCKS     = 0.024;
const float TREE_LEAF_STEM_TAPER      = 0.7;
const float TREE_LEAF_SPACING_SHARE   = 0.16;
const float TREE_LEAF_SPACING_MIN     = 0.12;
const float TREE_LEAF_SPACING_MAX     = 0.5;
const float TREE_LEAF_ANGLE_SIN       = 0.643;
const float TREE_LEAF_ANGLE_COS       = 0.766;
const float TREE_LEAF_FILL            = 1.45;
const float TREE_LEAF_LENGTH_MIN      = 0.1;
const float TREE_LEAF_LENGTH_MAX      = 1.6;
const float TREE_LEAF_LENGTH_SHARE    = 0.4;
const float TREE_LEAF_LENGTH_JITTER   = 0.3;
const float TREE_LEAF_WIDTH           = 0.38;
const float TREE_LEAF_TIP_POWER       = 3.0;
const float TREE_LEAF_WIDEN           = 0.6;
const float TREE_LEAF_GAP_ALPHA       = 0.5;
const float TREE_LEAF_MIP_ALPHA_SCALE = 0.25;
const float TREE_LEAF_GRAZE_MIN       = 0.06;
const float TREE_LEAF_GRAZE_MAX       = 0.3;
const float TREE_LEAF_STEM_SHADE      = 0.6;
const float TREE_LEAF_RIB_SHADE       = 0.82;
const float TREE_LEAF_RIB_WIDTH       = 0.25;
const float TREE_LEAF_DOME_BLEND      = 0.7;
const float TREE_LEAF_HEART_AO        = 0.5;
const float TREE_LEAF_UNDERSIDE_AO    = 0.55;
const float TREE_LEAF_SPECULAR        = 0.04;
const float TREE_LEAF_SEED_SPREAD     = 37.0;
const float TREE_LEAF_SOLID_SPACING   = 1.0;
const float TREE_LEAF_SOLID_RIB       = 0.16;

const int   TREE_LEAF_MISS            = 0;
const int   TREE_LEAF_BLADE           = 1;
const int   TREE_LEAF_STEM            = 2;

float hashTreeLeaf(float frond, float row, float seed) {
    return hash31(vec3(frond, row, seed * TREE_LEAF_SEED_SPREAD));
}

bool traceTreeLeafBlade(
    float along, float away, float row, float side, float frond, float reach, float halfArcPerBlock,
    float spacing, float longest, float widen, float seed, out float rib) {
    float base = (row + 0.5 + (side > 0.0 ? 0.0 : 0.5)) * spacing;

    rib = 1.0;

    if (base <= 0.0 || base >= reach)
        return false;

    float tip    = 1.0 - pow(base / reach, TREE_LEAF_TIP_POWER);
    float jitter = 1.0 - TREE_LEAF_LENGTH_JITTER * hashTreeLeaf(frond, row * 2.0 + side, seed);
    float extent = clamp(base * halfArcPerBlock * TREE_LEAF_FILL / TREE_LEAF_ANGLE_SIN,
        TREE_LEAF_LENGTH_MIN, longest) * tip * jitter;
    vec2  local  = vec2(along - base, away);
    float u      = local.x * TREE_LEAF_ANGLE_COS + local.y * TREE_LEAF_ANGLE_SIN;
    float v      = local.y * TREE_LEAF_ANGLE_COS - local.x * TREE_LEAF_ANGLE_SIN;

    if (u <= 0.0 || u >= extent + widen)
        return false;

    float halfWidth = extent * TREE_LEAF_WIDTH * sin(PI * clamp(u / extent, 0.0, 1.0)) + widen;

    rib = abs(v) / max(halfWidth, TREE_LEAF_MIN_LENGTH);

    return rib < 1.0;
}

float resolveTreeLeafFrond(float frond, float count, vec2 cardRadii, float underside, float seed, out vec2 axis) {
    float angle = (frond + (hashTreeLeaf(frond, -1.0, seed) - 0.5) * TREE_LEAF_FROND_JITTER) * TWO_PI
        / count + seed * TWO_PI;

    axis = vec2(cos(angle), sin(angle));

    return mix(TREE_LEAF_FROND_RAGGED, 1.0, hashTreeLeaf(frond, -2.0, seed))
        * mix(underside, 1.0, smoothstep(-1.0, TREE_LEAF_FROND_RISE, axis.y)) / length(axis / cardRadii);
}

int traceTreeLeafFrond(
    vec2 point, float frond, float count, vec2 cardRadii, float spacing, float longest, float underside, float widen,
    float seed, out float rib) {
    vec2  axis;
    float reach  = resolveTreeLeafFrond(frond, count, cardRadii, underside, seed, axis);
    float along  = dot(point, axis);
    float across = dot(point, vec2(-axis.y, axis.x));
    float away   = abs(across);
    float side   = across >= 0.0 ? 1.0 : -1.0;

    rib = 1.0;

    if (along <= 0.0 || along >= reach + widen)
        return TREE_LEAF_MISS;

    float stem = TREE_LEAF_STEM_BLOCKS * (1.0 - TREE_LEAF_STEM_TAPER * along / reach);

    if (away < stem + widen)
        return widen < stem ? TREE_LEAF_STEM : TREE_LEAF_BLADE;

    float halfArcPerBlock = PI / count;
    float row = floor((along - away * TREE_LEAF_ANGLE_COS / TREE_LEAF_ANGLE_SIN) / spacing
        - (side > 0.0 ? 0.5 : 1.0));

    if (traceTreeLeafBlade(
        along, away, row, side, frond, reach, halfArcPerBlock, spacing, longest, widen, seed, rib))
        return TREE_LEAF_BLADE;

    if (traceTreeLeafBlade(
        along, away, row + 1.0, side, frond, reach, halfArcPerBlock, spacing, longest, widen, seed, rib))
        return TREE_LEAF_BLADE;

    return TREE_LEAF_MISS;
}

int traceTreeLeafCard(
    vec2 point, vec2 cardRadii, float shown, float underside, float widen, float seed, out float rib) {
    vec2  rim        = point / cardRadii;
    float meanRadius = (cardRadii.x + cardRadii.y) * 0.5;
    float count      = clamp(floor(TWO_PI * meanRadius / TREE_LEAF_FROND_ARC),
        TREE_LEAF_FROND_MIN, TREE_LEAF_FROND_MAX);
    float spacing    = clamp(meanRadius * TREE_LEAF_SPACING_SHARE, TREE_LEAF_SPACING_MIN, TREE_LEAF_SPACING_MAX);
    float longest    = min(TREE_LEAF_LENGTH_MAX, meanRadius * TREE_LEAF_LENGTH_SHARE);
    float sector     = (atan(point.y, point.x) / TWO_PI - seed) * count;
    float nearest    = floor(sector + 0.5);
    float beside     = sector >= nearest ? nearest + 1.0 : nearest - 1.0;

    rib = 1.0;

    if (dot(rim, rim) > shown * shown)
        return TREE_LEAF_MISS;

    if (widen >= spacing * TREE_LEAF_SOLID_SPACING) {
        vec2  axis;
        float reach = resolveTreeLeafFrond(mod(nearest, count), count, cardRadii, underside, seed, axis);
        float along = dot(point, axis);

        rib = TREE_LEAF_SOLID_RIB;

        return along > 0.0 && along < reach + widen ? TREE_LEAF_BLADE : TREE_LEAF_MISS;
    }

    int kind = traceTreeLeafFrond(
        point, mod(nearest, count), count, cardRadii, spacing, longest, underside, widen, seed, rib);

    if (kind != TREE_LEAF_MISS)
        return kind;

    return traceTreeLeafFrond(
        point, mod(beside, count), count, cardRadii, spacing, longest, underside, widen, seed, rib);
}

bool shadeTreeLeaf(
    vec3 worldPos, vec2 card, vec3 center, vec2 radii, vec2 cardRadii, float underside, float seed, int tile,
    vec3 color, mat3 rotation, out vec4 albedoOut, out vec4 normalOut, out vec4 materialOut) {
    vec2  point  = card * cardRadii;
    float widen  = length(fwidth(point)) * TREE_LEAF_WIDEN;
    vec3  facing = normalize(cross(dFdx(worldPos), dFdy(worldPos)));
    vec2  gradX  = dFdx(point);
    vec2  gradY  = dFdy(point);
    vec3  camera = u_inverseView[3].xyz;
    float shown  = smoothstep(TREE_LEAF_GRAZE_MIN, TREE_LEAF_GRAZE_MAX,
        abs(dot(facing, normalize(camera - worldPos))));
    float rib;

    albedoOut   = vec4(0.0);
    normalOut   = vec4(0.0);
    materialOut = vec4(0.0);

    int kind = traceTreeLeafCard(point, cardRadii, shown, underside, widen, seed, rib);

    if (kind == TREE_LEAF_MISS)
        return false;

    float    footprint = resolveTileFootprint(gradX, gradY);
    TileRead read      = resolveTileRead(tile, footprint);
    vec4     albedo    = sampleTileAlbedo(read, point, gradX, gradY);
    float    coverage  = albedo.a * (1.0 + max(log2(footprint), 0.0) * TREE_LEAF_MIP_ALPHA_SCALE);

    if (coverage < TREE_LEAF_GAP_ALPHA && read.lowTier != ENGINE_TEXTURE_TIER_NONE)
        return false;

    if (dot(facing, camera - worldPos) < 0.0)
        facing = -facing;

    vec3  local  = transpose(rotation) * (worldPos - center) / vec3(radii.x, radii.y, radii.x);
    vec3  dome   = rotation * (local / max(length(local), TREE_LEAF_MIN_LENGTH));
    vec3  normal = normalize(mix(facing, dome, TREE_LEAF_DOME_BLEND));
    float shade  = kind == TREE_LEAF_STEM
        ? TREE_LEAF_STEM_SHADE
        : mix(TREE_LEAF_RIB_SHADE, 1.0, smoothstep(0.0, TREE_LEAF_RIB_WIDTH, rib));
    float ao     = mix(TREE_LEAF_HEART_AO, 1.0, clamp(length(local), 0.0, 1.0))
        * mix(TREE_LEAF_UNDERSIDE_AO, 1.0, dome.y * 0.5 + 0.5);

    albedoOut   = vec4(dustWithSnow(albedo.rgb * color, worldPos, dome) * shade, 1.0);
    normalOut   = vec4(normalize(mat3(u_view) * normal), 1.0);
    materialOut = vec4(resolveCloudSunVisibility(worldPos), TREE_LEAF_SPECULAR, ao, 1.0);

    return true;
}

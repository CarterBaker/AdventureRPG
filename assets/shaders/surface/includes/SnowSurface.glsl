/*
 * The snow over one terrain fragment: how much of the ground it hides, its color, normal and hollow, and how far
 * below the drawn surface the eye really lands where the trail is pressed into it. An upper face wears the depth its
 * vertices carry; an upright one shows snow only above its own top edge, where the drift standing on it was raised,
 * and drops what rises beside a block that carries none.
 */

#include "includes/SnowPack.glsl"
#include "includes/SnowLook.glsl"
#include "surface/includes/ColumnCode.glsl"
#include "surface/includes/SnowTrail.glsl"

const float SNOW_HOLLOW_METERS = 0.375;
const float SNOW_HOLLOW_FLOOR  = 0.35;
const float SNOW_HOLLOW_AO     = 0.35;
const float SNOW_EDGE_EPSILON  = 0.001;

struct SnowSurface {
    bool  dropped;
    float cover;
    float ao;
    vec3  albedo;
    vec3  normal;
    vec3  offset;
};

SnowSurface resolveSnowSurface(
    vec3 position, vec3 normal, vec3 ray, float depth, float place, float groundY, vec4 edge, float viewDistance) {
    SnowSurface snow = SnowSurface(false, 0.0, 1.0, vec3(0.0), normal, vec3(0.0));

    bool upright = edge.w > 0.5;

    if (depth <= 0.0 || (upright && position.y <= groundY + SNOW_EDGE_EPSILON))
        return snow;

    vec3 faceNormal = vec3(0.0, 1.0, 0.0);

    if (upright) {
        int entry = toEdgeEntry(int(floor(place)) + 1, int(edge.z + 0.5));

        if (!showsSnowSky(readColumnCode(edge.x, edge.y, entry))) {
            snow.dropped = true;
            return snow;
        }

        depth      = resolveSnowDepth(position);
        faceNormal = abs(normal.x) > abs(normal.z)
            ? vec3(sign(normal.x), 0.0, 0.0)
            : vec3(0.0, 0.0, sign(normal.z));
    }

    float rise   = resolveSnowRise(depth);
    float hollow = 0.0;

    snow.cover = resolveSnowCover(position, depth, viewDistance);

    if (isWithinSnowTrail(position)) {
        SnowTrailHit hit = walkSnowTrail(position, faceNormal, groundY, max(rise, SNOW_SUB_VOXEL), ray);

        if (hit.kind == SNOW_TRAIL_OPEN) {
            snow.dropped = true;
            return snow;
        }

        if (hit.kind != SNOW_TRAIL_SURFACE) {
            float below = max(groundY + rise - position.y - hit.offset.y, 0.0);

            snow.offset = rise > 0.0 ? hit.offset : vec3(0.0);
            snow.normal = hit.normal;
            snow.cover  = min(snow.cover, hit.left > 0.0 ? 1.0 : 0.0);
            hollow      = clamp(below / SNOW_HOLLOW_METERS, 0.0, 1.0 - SNOW_HOLLOW_FLOOR)
                + (hit.kind == SNOW_TRAIL_FLOOR ? SNOW_HOLLOW_FLOOR : 0.0);
        }
    }

    snow.albedo = paintSnow(position + snow.offset - snow.normal * SNOW_EDGE_EPSILON, hollow);
    snow.ao     = 1.0 - hollow * SNOW_HOLLOW_AO;

    return snow;
}

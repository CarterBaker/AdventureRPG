/*
 * Footprints, trodden paths and shovelled ground pressed into the snow, drawn in sub-voxels by relief mapping: the
 * view ray is walked down from the snow's surface through the trail texture, one texel to a sub-voxel column, until
 * it meets a column's floor or the wall of the next one, and no geometry is added anywhere. The texture covers the
 * ground about the player and repeats, so a texel is the sub-voxel column's own position wrapped into it: red holds
 * the snow left standing there, green the snow fallen by the time it was pressed, so what falls afterwards fills it
 * again, and blue the height of the ground it was pressed on, so a ray that crosses onto ground of another height
 * leaves the hollow and the fragment is dropped for what stands behind it.
 */

uniform sampler2D u_snowTrailTexture;

const int   SNOW_TRAIL_STEPS     = 32;
const float SNOW_TRAIL_INSIDE    = 0.001;
const float SNOW_TRAIL_FLAT      = 1e-5;
const float SNOW_TRAIL_FAR       = 1e9;
const int   SNOW_TRAIL_OPEN      = 0;
const int   SNOW_TRAIL_SURFACE   = 1;
const int   SNOW_TRAIL_FLOOR     = 2;
const int   SNOW_TRAIL_WALL      = 3;

struct SnowTrailHit {
    int   kind;
    vec3  offset;
    vec3  normal;
    float left;
};

ivec4 readSnowTrail(ivec2 texel) {
    return ivec4(texelFetch(u_snowTrailTexture, texel & ivec2(ENGINE_SNOW_TRAIL_SIDE - 1), 0) * 255.0 + 0.5);
}

int resolveSnowLevel(float groundY) {
    return int(floor(groundY / ENGINE_SUB_BLOCK_SIZE + 0.5)) % ENGINE_SNOW_TRAIL_LEVEL_WRAP + 1;
}

bool isSnowOnLevel(ivec4 texel, int level) {
    return texel.b == ENGINE_SNOW_TRAIL_LEVEL_NONE || texel.b == level;
}

float resolveSnowLeft(ivec4 texel, float depth) {
    if (texel.r == ENGINE_SNOW_TRAIL_UNTOUCHED)
        return depth;

    int   fallen = (int(u_snowTrail.x) - texel.g) & ENGINE_SNOW_TRAIL_FALL_MASK;
    float left   = float(texel.r - 1) / float(ENGINE_SNOW_TRAIL_LEFT_STEPS) * ENGINE_SNOW_DEPTH_LIMIT_METERS
        + float(fallen) * ENGINE_SNOW_TRAIL_FALL_METERS;

    return left >= depth - SNOW_SUB_VOXEL ? depth : floor(left / SNOW_SUB_VOXEL) * SNOW_SUB_VOXEL;
}

bool isWithinSnowTrail(vec3 position) {
    vec2 away = abs(position.xz - u_playerPosition.xz);

    return max(away.x, away.y) < u_snowTrail.y;
}

SnowTrailHit walkSnowTrail(vec3 position, vec3 faceNormal, float groundY, float depth, vec3 ray) {
    float scale  = float(ENGINE_SUB_VOXEL_RESOLUTION);
    vec2  start  = (position.xz - faceNormal.xz * SNOW_TRAIL_INSIDE) * scale;
    ivec2 cell   = ivec2(floor(start));
    ivec2 anchor = ivec2(u_playerChunkX, u_playerChunkZ) * (ENGINE_CHUNK_SIZE * ENGINE_SUB_VOXEL_RESOLUTION);
    float height = faceNormal.y > 0.0 ? depth : clamp(position.y - groundY, 0.0, depth);
    int   level  = resolveSnowLevel(groundY);
    ivec4 stood  = readSnowTrail(cell + anchor);
    float left   = isSnowOnLevel(stood, level) ? resolveSnowLeft(stood, depth) : depth;

    SnowTrailHit hit = SnowTrailHit(SNOW_TRAIL_SURFACE, vec3(0.0), faceNormal, left);

    if (left >= depth || height <= left)
        return hit;

    vec2  travel  = max(abs(ray.xz), vec2(SNOW_TRAIL_FLAT)) * scale;
    vec2  way     = sign(ray.xz);
    vec2  inCell  = start - vec2(cell);
    vec2  next    = mix(inCell, 1.0 - inCell, step(0.0, ray.xz)) / travel;
    vec2  span    = 1.0 / travel;
    float reached = 0.0;

    hit.kind = SNOW_TRAIL_OPEN;

    for (int i = 0; i < SNOW_TRAIL_STEPS; i++) {
        float toFloor = ray.y < 0.0 ? (left - height) / ray.y : SNOW_TRAIL_FAR;
        float toEdge  = min(next.x, next.y);

        if (toFloor <= toEdge) {
            reached    = toFloor;
            hit.kind   = SNOW_TRAIL_FLOOR;
            hit.normal = vec3(0.0, 1.0, 0.0);
            break;
        }

        bool alongX = next.x < next.y;

        reached = toEdge;

        if (height + ray.y * reached > depth)
            break;

        if (alongX) {
            next.x += span.x;
            cell.x += int(way.x);
        } else {
            next.y += span.y;
            cell.y += int(way.y);
        }

        ivec4 texel = readSnowTrail(cell + anchor);

        if (!isSnowOnLevel(texel, level))
            break;

        left = resolveSnowLeft(texel, depth);

        if (height + ray.y * reached < left) {
            hit.kind   = SNOW_TRAIL_WALL;
            hit.normal = alongX ? vec3(-way.x, 0.0, 0.0) : vec3(0.0, 0.0, -way.y);
            break;
        }
    }

    hit.offset = ray * reached;
    hit.left   = left;

    return hit;
}

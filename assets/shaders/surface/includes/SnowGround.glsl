/*
 * Which vertices the snow raises, and by what share of its depth. An upper face open to the sky is raised whole but
 * for the vertices it shares with ground of its own height lying under a roof, where the snow runs out to nothing at
 * the eaves. An upright face is raised only along its top edge, and only where the block above it is open sky, so
 * the side of a drift stands on the wall beneath it. Where a wall rises beside either, its snow is tucked a little way
 * into it, since the wall's own unevenness would leave a gap along a drift standing against it. All are read from the
 * column codes SubCellSampleBranch writes along a quad's edges, so two faces sharing a vertex agree.
 */

#include "includes/SnowPack.glsl"
#include "surface/includes/ColumnCode.glsl"

const float SNOW_SMOOTHING_METERS = 0.25;
const float SNOW_COLUMN_REACH     = 0.25;
const float SNOW_TUCK_METERS      = 0.25;

float resolveSnowShare(
    vec3 position, vec3 origin,
    vec3 tangentA, vec3 tangentB, vec3 face, float sky,
    int sizeASub, int sizeBSub, int cellsPerEntry,
    vec4 edgeLow, vec4 edgeHigh, out vec3 tuck) {
    tuck = vec3(0.0);

    vec3  fromOrigin = position - origin;
    float placeA     = dot(fromOrigin, tangentA) / ENGINE_SUB_BLOCK_SIZE;
    float placeB     = dot(fromOrigin, tangentB) / ENGINE_SUB_BLOCK_SIZE;
    int   lowA       = int(floor(placeA - SNOW_COLUMN_REACH));
    int   highA      = int(floor(placeA + SNOW_COLUMN_REACH));

    if (face.y == 0.0) {
        if (placeB < float(sizeBSub) - SNOW_COLUMN_REACH)
            return 0.0;

        float share  = 0.0;
        vec2  walled = vec2(0.0);

        for (int columnA = lowA; columnA <= highA; columnA++) {
            int   code  = resolveColumnCode(columnA, sizeBSub, sizeASub, sizeBSub, cellsPerEntry, edgeLow, edgeHigh);
            bool  open  = showsSnowSky(code);
            bool  above = (code & COLUMN_STATE_MASK) != ENGINE_SUB_CELL_COLUMN_BEHIND_EMPTY;
            bool  front = !open && resolveColumnFront(code) != ENGINE_SUB_CELL_COLUMN_FRONT_EMPTY;
            float side  = sign(float(columnA) + 0.5 - placeA);

            if (!open && !above && !front)
                return 0.0;

            if (open)
                share = 1.0;

            if (above)
                walled += vec2(side, -1.0);

            if (front)
                walled += vec2(side, 1.0);
        }

        tuck = (tangentA * sign(walled.x) + face * sign(walled.y)) * SNOW_TUCK_METERS;

        return share;
    }

    if (sky < 0.5)
        return 0.0;

    int lowB  = int(floor(placeB - SNOW_COLUMN_REACH));
    int highB = int(floor(placeB + SNOW_COLUMN_REACH));

    if (lowA >= 0 && lowB >= 0 && highA < sizeASub && highB < sizeBSub)
        return 1.0;

    vec2 walled = vec2(0.0);

    for (int columnB = lowB; columnB <= highB; columnB++)
        for (int columnA = lowA; columnA <= highA; columnA++) {
            int code = resolveColumnCode(columnA, columnB, sizeASub, sizeBSub, cellsPerEntry, edgeLow, edgeHigh);

            if (showsSnowSky(code))
                return 0.0;

            if (resolveColumnFront(code) != ENGINE_SUB_CELL_COLUMN_FRONT_EMPTY)
                walled += sign(vec2(columnA, columnB) + 0.5 - vec2(placeA, placeB));
        }

    tuck = (tangentA * sign(walled.x) + tangentB * sign(walled.y)) * SNOW_TUCK_METERS;

    return 1.0;
}

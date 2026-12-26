/*
 * Rounded-solid solver for natural terrain. Every displacement is a pure function of a position and the eight sub-
 * blocks around its nearest sub-block lattice vertex, never of the patch evaluating it: a patch rebuilds that
 * window from its own edge columns, which carry every sub-block's solidity and naturalness exactly in the column
 * codes SubCellSampleBranch writes, and any other patch touching the same vertex rebuilds the identical window from
 * its own, so two patches can only ever produce the same position for a shared vertex, whatever their sizes,
 * resolutions, orientations or T-junctions. Outer edges and corners fold out and inner ones fold in exactly as a
 * morphological opening and closing would round them: the nearest point of the eroded solid, and of the eroded air,
 * is found among the window's lattice elements (sub-block centres and the edges, faces and cube they span wherever
 * every sub-block spanning them is solid, or air), and the position is reprojected onto the sphere of the bevel
 * radius around it. A window looks the same at every scale, so the solver works in window units, where the radius is
 * half a sub-block, and the bevel's own radius only scales what goes in and what comes out. Where a fold out and a
 * fold in reach the same position each damps the other by its own activation, so a mixed corner closes from every
 * face meeting at it. The bevel is kept tight against its edge and the face behind it flat: gatherAtFolds slides the
 * row of tessellated vertices nearest a fold along the face to just past the bevel, so the whole curve lies between
 * that row and the edge, and all the rest of the face keeps its own normal. A row between two folds stays centred.
 * Each slide reads only the sub-blocks either side of the vertex, so every patch sharing it slides it alike.
 * Artificial blocks never round, never take detail, never draw a row toward them and fade anything natural to flat
 * within half a sub-block of them; natural detail also fades to nothing on any fold and against any other natural
 * block's surface, so neighbouring surfaces always meet on the undisplaced lattice.
 */

#include "surface/includes/SurfaceTessellationTier.glsl"
#include "surface/includes/ColumnCode.glsl"

const float BEVEL_RADIUS           = 0.15;
const float BEVEL_ROW_DISTANCE     = 0.17;
const float WINDOW_HALF_CELL       = ENGINE_SUB_BLOCK_SIZE * 0.5;
const float WINDOW_UNITS_PER_BLOCK = WINDOW_HALF_CELL / BEVEL_RADIUS;
const float WINDOW_EDGE_ACTIVATION = WINDOW_HALF_CELL * (sqrt(2.0) - 1.0);
const float FOLD_ROW_SLIDE         = WINDOW_HALF_CELL - BEVEL_ROW_DISTANCE;
const float ERODED_CORE_SEARCH_START = 1e9;
const int   WINDOW_BIT_X           = 1;
const int   WINDOW_BIT_Y           = 2;
const int   WINDOW_BIT_Z           = 4;
const int   WINDOW_ELEMENT_LOW     = 0;
const int   WINDOW_ELEMENT_HIGH    = 1;
const int   WINDOW_ELEMENT_SPAN    = 2;
const int   WINDOW_ELEMENT_COUNT   = 3;
const int   COLUMN_SOLID_BEHIND    = 1;
const int   COLUMN_SOLID_FRONT     = 2;
const int   COLUMN_ARTIFICIAL      = 4;

struct SurfaceWindow {
    vec3 vertex;
    int  solid;
    int  behind;
    int  artificial;
    int  seam;
};

int toWindowBit(vec3 offset) {
    return (offset.x > 0.0 ? WINDOW_BIT_X : 0) | (offset.y > 0.0 ? WINDOW_BIT_Y : 0)
        | (offset.z > 0.0 ? WINDOW_BIT_Z : 0);
}

SurfaceWindow buildSurfaceWindow(
    vec3 position, vec3 origin,
    vec3 tangentA, vec3 tangentB, vec3 normal,
    int sizeASub, int sizeBSub, int cellsPerEntry,
    vec4 edgeLow, vec4 edgeHigh) {
    SurfaceWindow window;
    window.vertex     = round(position / ENGINE_SUB_BLOCK_SIZE) * ENGINE_SUB_BLOCK_SIZE;
    window.solid      = 0;
    window.behind     = 0;
    window.artificial = 0;
    window.seam       = 0;

    vec3 fromOrigin = window.vertex - origin;
    int  vertexA    = int(round(dot(fromOrigin, tangentA) / ENGINE_SUB_BLOCK_SIZE));
    int  vertexB    = int(round(dot(fromOrigin, tangentB) / ENGINE_SUB_BLOCK_SIZE));

    for (int columnB = 0; columnB < 2; columnB++) {
        for (int columnA = 0; columnA < 2; columnA++) {
            int code = resolveColumnCode(
                vertexA - 1 + columnA, vertexB - 1 + columnB,
                sizeASub, sizeBSub, cellsPerEntry, edgeLow, edgeHigh);

            vec3 columnCenter = tangentA * (columnA == 0 ? -WINDOW_HALF_CELL : WINDOW_HALF_CELL)
                + tangentB * (columnB == 0 ? -WINDOW_HALF_CELL : WINDOW_HALF_CELL);

            int behindBit = 1 << toWindowBit(columnCenter - normal * WINDOW_HALF_CELL);
            int frontBit  = 1 << toWindowBit(columnCenter + normal * WINDOW_HALF_CELL);

            int behindState = code & COLUMN_STATE_MASK;
            int frontState  = (code >> ENGINE_SUB_CELL_COLUMN_FRONT_SHIFT) & COLUMN_STATE_MASK;

            window.behind |= behindBit;

            if (behindState != ENGINE_SUB_CELL_COLUMN_BEHIND_EMPTY)
                window.solid |= behindBit;

            if (behindState == ENGINE_SUB_CELL_COLUMN_BEHIND_ARTIFICIAL)
                window.artificial |= behindBit;

            if (frontState == ENGINE_SUB_CELL_COLUMN_FRONT_SKY)
                frontState = ENGINE_SUB_CELL_COLUMN_FRONT_EMPTY;

            if (behindState == ENGINE_SUB_CELL_COLUMN_BEHIND_NATURAL
                && frontState == ENGINE_SUB_CELL_COLUMN_FRONT_EMPTY)
                window.seam |= behindBit;

            if (frontState != ENGINE_SUB_CELL_COLUMN_FRONT_EMPTY)
                window.solid |= frontBit;

            if (frontState == ENGINE_SUB_CELL_COLUMN_FRONT_ARTIFICIAL)
                window.artificial |= frontBit;
        }
    }

    return window;
}

float elementAxis(int element, float value) {
    if (element == WINDOW_ELEMENT_LOW)
        return -WINDOW_HALF_CELL;

    if (element == WINDOW_ELEMENT_HIGH)
        return WINDOW_HALF_CELL;
    return clamp(value, -WINDOW_HALF_CELL, WINDOW_HALF_CELL);
}

int elementSpan(int elementX, int elementY, int elementZ) {
    int span = 0;

    for (int bit = 0; bit < ENGINE_SUB_BLOCK_OCTANT_COUNT; bit++) {
        int bitX = int((bit & WINDOW_BIT_X) != 0);
        int bitY = int((bit & WINDOW_BIT_Y) != 0);
        int bitZ = int((bit & WINDOW_BIT_Z) != 0);

        if ((elementX == WINDOW_ELEMENT_SPAN || elementX == bitX) &&
            (elementY == WINDOW_ELEMENT_SPAN || elementY == bitY) &&
            (elementZ == WINDOW_ELEMENT_SPAN || elementZ == bitZ))
            span |= 1 << bit;
    }

    return span;
}

bool findErodedCore(int mask, vec3 relative, out vec3 core) {
    float bestDistanceSq = ERODED_CORE_SEARCH_START;
    bool  found          = false;
    core = vec3(0.0);

    for (int elementZ = 0; elementZ < WINDOW_ELEMENT_COUNT; elementZ++) {
        for (int elementY = 0; elementY < WINDOW_ELEMENT_COUNT; elementY++) {
            for (int elementX = 0; elementX < WINDOW_ELEMENT_COUNT; elementX++) {
                if ((elementSpan(elementX, elementY, elementZ) & ~mask) != 0)
                    continue;

                vec3 candidate = vec3(
                    elementAxis(elementX, relative.x),
                    elementAxis(elementY, relative.y),
                    elementAxis(elementZ, relative.z));

                vec3  toCandidate = relative - candidate;
                float distanceSq  = dot(toCandidate, toCandidate);

                if (distanceSq < bestDistanceSq) {
                    bestDistanceSq = distanceSq;
                    core           = candidate;
                    found          = true;
                }
            }
        }
    }

    return found;
}

float fadeFromCells(int mask, vec3 relative) {
    float fade = 1.0;

    for (int bit = 0; bit < ENGINE_SUB_BLOCK_OCTANT_COUNT; bit++) {
        if ((mask & (1 << bit)) == 0)
            continue;

        vec3 low  = vec3(
            ((bit & WINDOW_BIT_X) != 0) ? 0.0 : -ENGINE_SUB_BLOCK_SIZE,
            ((bit & WINDOW_BIT_Y) != 0) ? 0.0 : -ENGINE_SUB_BLOCK_SIZE,
            ((bit & WINDOW_BIT_Z) != 0) ? 0.0 : -ENGINE_SUB_BLOCK_SIZE);
        vec3 high = low + vec3(ENGINE_SUB_BLOCK_SIZE);

        float distanceToCell = length(relative - clamp(relative, low, high));
        fade = min(fade, smoothstep(0.0, WINDOW_HALF_CELL, distanceToCell));
    }

    return fade;
}

void resolveSurfaceShape(
    SurfaceWindow window, vec3 position,
    out vec3 bevelOffset, out float detailWeight, out float naturalWeight) {
    bevelOffset   = vec3(0.0);
    detailWeight  = 1.0;
    naturalWeight = 1.0;

    if (window.solid == window.behind && window.artificial == 0 && window.seam == 0)
        return;

    vec3 relative       = position - window.vertex;
    vec3 windowRelative = clamp(
        relative * WINDOW_UNITS_PER_BLOCK, vec3(-WINDOW_HALF_CELL), vec3(WINDOW_HALF_CELL));

    vec3 solidCore;
    vec3 airCore;
    bool hasSolid = findErodedCore(window.solid, windowRelative, solidCore);
    bool hasAir   = findErodedCore(~window.solid & ENGINE_SUB_BLOCK_MASK_FULL, windowRelative, airCore);

    vec3  toSolid     = windowRelative - solidCore;
    vec3  toAir       = windowRelative - airCore;
    float solidLength = length(toSolid);
    float airLength   = length(toAir);

    float solidActivation = hasSolid ? max(solidLength - WINDOW_HALF_CELL, 0.0) : 0.0;
    float airActivation   = hasAir   ? max(airLength   - WINDOW_HALF_CELL, 0.0) : 0.0;

    vec3 solidOffset = (solidActivation > 0.0) ? toSolid * (WINDOW_HALF_CELL / solidLength - 1.0) : vec3(0.0);
    vec3 airOffset   = (airActivation   > 0.0) ? toAir   * (WINDOW_HALF_CELL / airLength   - 1.0) : vec3(0.0);

    float solidDamp = 1.0 - clamp(airActivation   / WINDOW_EDGE_ACTIVATION, 0.0, 1.0);
    float airDamp   = 1.0 - clamp(solidActivation / WINDOW_EDGE_ACTIVATION, 0.0, 1.0);

    float naturalFade = fadeFromCells(window.artificial, relative);
    float seamFade    = fadeFromCells(window.seam, relative);
    float foldFade    = fadeFromCells(window.solid ^ window.behind, relative);

    bevelOffset   = (solidOffset * solidDamp + airOffset * airDamp) * (naturalFade / WINDOW_UNITS_PER_BLOCK);
    detailWeight  = naturalFade * seamFade * foldFade;
    naturalWeight = naturalFade;
}

int resolveColumnSolidity(int code) {
    int behindState = code & COLUMN_STATE_MASK;
    int frontState  = resolveColumnFront(code);

    if (behindState == ENGINE_SUB_CELL_COLUMN_BEHIND_ARTIFICIAL
        || frontState == ENGINE_SUB_CELL_COLUMN_FRONT_ARTIFICIAL)
        return COLUMN_ARTIFICIAL;
    return (behindState != ENGINE_SUB_CELL_COLUMN_BEHIND_EMPTY ? COLUMN_SOLID_BEHIND : 0)
        | (frontState == ENGINE_SUB_CELL_COLUMN_FRONT_NATURAL ? COLUMN_SOLID_FRONT : 0);
}

float resolveRowSlide(
    ivec2 column, ivec2 along, ivec2 across, int acrossCount,
    int sizeASub, int sizeBSub, int cellsPerEntry,
    vec4 edgeLow, vec4 edgeHigh) {
    int lowStep  = 0;
    int highStep = 0;

    for (int i = 0; i < acrossCount; i++) {
        ivec2 centre = column - across * i;
        ivec2 low    = centre - along;
        ivec2 high   = centre + along;

        int centreSolidity = resolveColumnSolidity(resolveColumnCode(
            centre.x, centre.y, sizeASub, sizeBSub, cellsPerEntry, edgeLow, edgeHigh));
        int lowSolidity = resolveColumnSolidity(resolveColumnCode(
            low.x, low.y, sizeASub, sizeBSub, cellsPerEntry, edgeLow, edgeHigh));
        int highSolidity = resolveColumnSolidity(resolveColumnCode(
            high.x, high.y, sizeASub, sizeBSub, cellsPerEntry, edgeLow, edgeHigh));

        if (((centreSolidity | lowSolidity | highSolidity) & COLUMN_ARTIFICIAL) != 0)
            return 0.0;

        lowStep  |= centreSolidity ^ lowSolidity;
        highStep |= centreSolidity ^ highSolidity;
    }

    return (float(highStep != 0) - float(lowStep != 0)) * FOLD_ROW_SLIDE;
}

vec3 gatherAtFolds(
    vec3 position, vec3 origin,
    vec3 tangentA, vec3 tangentB,
    int sizeASub, int sizeBSub, int cellsPerEntry,
    vec4 edgeLow, vec4 edgeHigh) {
    vec3  fromOrigin = position - origin;
    ivec2 row        = ivec2(round(vec2(dot(fromOrigin, tangentA), dot(fromOrigin, tangentB)) / WINDOW_HALF_CELL));
    ivec2 column     = row / 2;
    ivec2 between    = row - column * 2;

    if (min(column.x, column.y) > 0 && column.x < sizeASub - 1 && column.y < sizeBSub - 1)
        return position;

    if (between.x != 0)
        position += tangentA * resolveRowSlide(
            column, ivec2(1, 0), ivec2(0, 1), 2 - between.y,
            sizeASub, sizeBSub, cellsPerEntry, edgeLow, edgeHigh);

    if (between.y != 0)
        position += tangentB * resolveRowSlide(
            column, ivec2(0, 1), ivec2(1, 0), 2 - between.x,
            sizeASub, sizeBSub, cellsPerEntry, edgeLow, edgeHigh);

    return position;
}

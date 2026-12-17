/*
 * Rounded-solid solver for natural terrain. Every displacement is a pure function of a position and the eight sub-
 * blocks around its nearest sub-block lattice vertex, never of the patch evaluating it: a patch rebuilds that
 * window from its own edge columns, which carry every sub-block's solidity and naturalness exactly in the column
 * codes SubCellSampleBranch writes, and any other patch touching the same vertex rebuilds the identical window from
 * its own, so two patches can only ever produce the same position for a shared vertex, whatever their sizes,
 * resolutions, orientations or T-junctions. The bevel radius is half a sub-block, so everything within reach of a
 * position lies inside its window. Outer edges and corners fold out and inner ones fold in exactly as a
 * morphological opening and closing would round them: the nearest point of the eroded solid, and of the eroded air,
 * is found among the window's lattice elements (sub-block centres and the edges, faces and cube they span wherever
 * every sub-block spanning them is solid, or air), and the position is reprojected onto the sphere of the bevel
 * radius around it. Where a fold out and a fold in reach the same position each damps the other by its own
 * activation, so a mixed corner closes from every face meeting at it. Artificial blocks never round, never take
 * detail and fade anything natural to flat within the bevel radius of them; natural detail also fades to nothing on
 * any fold and against any other natural block's surface, so neighbouring surfaces always meet on the undisplaced
 * lattice.
 */

#include "surface/includes/SurfaceTessellationTier.glsl"

const float BEVEL_RADIUS           = 0.25;
const float WINDOW_HALF_CELL       = ENGINE_SUB_BLOCK_SIZE * 0.5;
const float BEVEL_EDGE_ACTIVATION  = BEVEL_RADIUS * (sqrt(2.0) - 1.0);
const float ERODED_CORE_SEARCH_START = 1e9;
const int   EDGE_ENTRY_MASK        = (1 << ENGINE_GEOMETRY_EDGE_BITS_PER_CELL) - 1;
const int   COLUMN_STATE_MASK      = (1 << ENGINE_SUB_CELL_COLUMN_FRONT_SHIFT) - 1;
const int   WINDOW_BIT_X           = 1;
const int   WINDOW_BIT_Y           = 2;
const int   WINDOW_BIT_Z           = 4;
const int   WINDOW_ELEMENT_LOW     = 0;
const int   WINDOW_ELEMENT_HIGH    = 1;
const int   WINDOW_ELEMENT_SPAN    = 2;
const int   WINDOW_ELEMENT_COUNT   = 3;

struct SurfaceWindow {
    vec3 vertex;
    int  solid;
    int  behind;
    int  artificial;
    int  seam;
};

int toEdgeEntry(int subIndex, int cellsPerEntry) {
    return (cellsPerEntry == 2) ? ((subIndex + 1) >> 1) : subIndex;
}

int readColumnCode(float lowWord, float highWord, int entry) {
    if (entry < ENGINE_GEOMETRY_EDGE_CELLS_PER_WORD)
        return (int(lowWord) >> (entry * ENGINE_GEOMETRY_EDGE_BITS_PER_CELL)) & EDGE_ENTRY_MASK;

    int highEntry = entry - ENGINE_GEOMETRY_EDGE_CELLS_PER_WORD;

    return (int(highWord) >> (highEntry * ENGINE_GEOMETRY_EDGE_BITS_PER_CELL)) & EDGE_ENTRY_MASK;
}

int resolveColumnCode(
    int columnA, int columnB,
    int sizeASub, int sizeBSub, int cellsPerEntry,
    vec4 edgeLow, vec4 edgeHigh) {
    bool insideA = columnA >= 0 && columnA < sizeASub;
    bool insideB = columnB >= 0 && columnB < sizeBSub;

    if (insideA && insideB)
        return ENGINE_SUB_CELL_COLUMN_BEHIND_SAME;

    if (!insideA) {
        bool lowSide = columnA < 0;
        return readColumnCode(
            lowSide ? edgeLow.x : edgeLow.y,
            lowSide ? edgeHigh.x : edgeHigh.y,
            toEdgeEntry(columnB + 1, cellsPerEntry));
    }

    bool lowSide = columnB < 0;
    return readColumnCode(
        lowSide ? edgeLow.z : edgeLow.w,
        lowSide ? edgeHigh.z : edgeHigh.w,
        toEdgeEntry(columnA + 1, cellsPerEntry));
}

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
        fade = min(fade, smoothstep(0.0, BEVEL_RADIUS, distanceToCell));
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

    vec3 relative = position - window.vertex;

    vec3 solidCore;
    vec3 airCore;
    bool hasSolid = findErodedCore(window.solid, relative, solidCore);
    bool hasAir   = findErodedCore(~window.solid & ENGINE_SUB_BLOCK_MASK_FULL, relative, airCore);

    vec3  toSolid     = relative - solidCore;
    vec3  toAir       = relative - airCore;
    float solidLength = length(toSolid);
    float airLength   = length(toAir);

    float solidActivation = hasSolid ? max(solidLength - BEVEL_RADIUS, 0.0) : 0.0;
    float airActivation   = hasAir   ? max(airLength   - BEVEL_RADIUS, 0.0) : 0.0;

    vec3 solidOffset = (solidActivation > 0.0) ? toSolid * (BEVEL_RADIUS / solidLength - 1.0) : vec3(0.0);
    vec3 airOffset   = (airActivation   > 0.0) ? toAir   * (BEVEL_RADIUS / airLength   - 1.0) : vec3(0.0);

    float solidDamp = 1.0 - clamp(airActivation   / BEVEL_EDGE_ACTIVATION, 0.0, 1.0);
    float airDamp   = 1.0 - clamp(solidActivation / BEVEL_EDGE_ACTIVATION, 0.0, 1.0);

    float naturalFade = fadeFromCells(window.artificial, relative);
    float seamFade    = fadeFromCells(window.seam, relative);
    float featureFade = 1.0 - smoothstep(0.0, BEVEL_EDGE_ACTIVATION, max(solidActivation, airActivation));

    bevelOffset   = (solidOffset * solidDamp + airOffset * airDamp) * naturalFade;
    detailWeight  = naturalFade * seamFade * featureFade;
    naturalWeight = naturalFade;
}

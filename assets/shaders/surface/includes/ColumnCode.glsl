/*
 * Reads the column codes SubCellSampleBranch writes along a quad's four edges: for the sub-block column beside any
 * edge or corner, what lies behind the face's plane there and what stands in front of it. A column inside the quad
 * is the quad's own. A front marked as sky says, beside an upper face, that the ground of the same height there lies
 * under a roof, and above an upright face, that the block over its edge is open to the sky.
 */

const int EDGE_ENTRY_MASK   = (1 << ENGINE_GEOMETRY_EDGE_BITS_PER_CELL) - 1;
const int COLUMN_STATE_MASK = (1 << ENGINE_SUB_CELL_COLUMN_FRONT_SHIFT) - 1;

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

int resolveColumnFront(int code) {
    return (code >> ENGINE_SUB_CELL_COLUMN_FRONT_SHIFT) & COLUMN_STATE_MASK;
}

bool showsSnowSky(int code) {
    return resolveColumnFront(code) == ENGINE_SUB_CELL_COLUMN_FRONT_SKY;
}

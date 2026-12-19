package application.bootstrap.worldpipeline.util;

import application.bootstrap.shaderpipeline.texture.TextureRevealStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class CoverageUtility extends EngineUtility {

    /*
     * Packing for coverage, the covering a cell's faces carry and how far it
     * has grown over them. A cell's coverage is one short in its subchunk's
     * coverage palette, the covering's ID above the level's bits, and WorldSetting.COVERAGE_NONE —
     * zero — is bare, since covering ID zero is the registry's reserved
     * sentinel. A level of zero is bare too, so every bare cell packs to the
     * same WorldSetting.COVERAGE_NONE. The vertex word adds whether the face shows the covering's
     * side tiles, and is exact in a float. A tile's reveal shares travel to
     * the surface shader a byte per level, four levels to an int, packed for
     * coverings and contents alike here. Every system that reads or writes
     * coverage resolves it through here.
     */

    // Pack \\

    public static short pack(int coveringID, int level) {

        int clampedLevel = Math.min(Math.max(level, 0), WorldSetting.COVERAGE_LEVEL_MAX);

        if (coveringID == EngineSetting.REGISTRY_RESERVED_ID || clampedLevel == 0)
            return WorldSetting.COVERAGE_NONE;

        return (short) ((coveringID << WorldSetting.COVERAGE_LEVEL_BITS) | clampedLevel);
    }

    public static short addLevels(short coverage, int levels) {
        return pack(getCoveringID(coverage), getLevel(coverage) + levels);
    }

    // Unpack \\

    public static int getCoveringID(short coverage) {
        return (coverage & EngineSetting.UNSIGNED_SHORT_MASK) >>> WorldSetting.COVERAGE_LEVEL_BITS;
    }

    public static int getLevel(short coverage) {
        return coverage & WorldSetting.COVERAGE_LEVEL_MAX;
    }

    public static boolean isCovered(short coverage) {
        return coverage != WorldSetting.COVERAGE_NONE;
    }

    public static boolean isFull(short coverage) {
        return getLevel(coverage) == WorldSetting.COVERAGE_LEVEL_MAX;
    }

    // Vertex \\

    public static int toVertexWord(short coverage, boolean side) {

        if (!isCovered(coverage))
            return WorldSetting.COVERAGE_NONE;

        return (getCoveringID(coverage) << WorldSetting.COVERAGE_VERTEX_ID_SHIFT)
                | (side ? WorldSetting.COVERAGE_VERTEX_SIDE_BIT : 0)
                | getLevel(coverage);
    }

    // Reveal \\

    // One component of a shares row
    public static int packRevealShares(TextureRevealStruct textureRevealStruct, int component) {

        int word = 0;
        int firstLevel = component * WorldSetting.COVERAGE_SHARES_PER_WORD;

        for (int i = 0; i < WorldSetting.COVERAGE_SHARES_PER_WORD; i++) {

            int level = firstLevel + i;

            if (level > WorldSetting.COVERAGE_LEVEL_MAX)
                break;

            int share = Math.round(textureRevealStruct.getLevelShare(level) * WorldSetting.COVERAGE_SHARE_MAX);

            word |= share << (i * WorldSetting.COVERAGE_SHARE_BITS);
        }

        return word;
    }
}

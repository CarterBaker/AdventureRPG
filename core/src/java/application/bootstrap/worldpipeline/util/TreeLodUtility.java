package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.tree.TreeImpostorStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public final class TreeLodUtility extends EngineUtility {

    /*
     * The LOD ladder every tree is drawn by, whichever chunk, mega or macro
     * tile draws it: its own mesh levels, from the full tree on, then one
     * last stage, its species' impostor, from the shared level on. A tree's
     * LOD is its mesh level, or TREE_LOD_IMPOSTOR at that last stage, which
     * falls back to the coarsest mesh level while its species has no impostor
     * or something altered the tree. resolveLevel() is the one place a
     * distance picks a mesh level, holding a tree on its level a margin past
     * either end so a player pacing along a line never has the trees on it
     * redrawn back and forth. The girth a level hides below grows with the
     * distance it starts at, as a limb's width on screen shrinks with
     * distance. writeImpostorInstance() is the one place a tree's impostor
     * instance is laid out, for registered trees and distant terrain's sites
     * alike.
     */

    // Code \\

    public static int resolveLod(int level, int sharedLevel) {
        return level >= sharedLevel ? WorldSetting.TREE_LOD_IMPOSTOR : level;
    }

    public static int toLevel(int lod) {
        return lod == WorldSetting.TREE_LOD_IMPOSTOR ? EngineSetting.TREE_LOD_LEVEL_COUNT - 1 : lod;
    }

    public static boolean isImpostorStage(int lod) {
        return lod == WorldSetting.TREE_LOD_IMPOSTOR;
    }

    // Level \\

    public static int resolveLevel(float distanceBlocks, int currentLevel) {

        if (currentLevel > WorldSetting.TREE_LOD_FULL) {

            float low = WorldSetting.TREE_LOD_START_BLOCKS[currentLevel] - WorldSetting.TREE_LOD_KEEP_BLOCKS;
            float high = currentLevel + 1 < EngineSetting.TREE_LOD_LEVEL_COUNT
                    ? WorldSetting.TREE_LOD_START_BLOCKS[currentLevel + 1] + WorldSetting.TREE_LOD_KEEP_BLOCKS
                    : Float.MAX_VALUE;

            if (distanceBlocks >= low && distanceBlocks < high)
                return currentLevel;
        }

        int level = WorldSetting.TREE_LOD_FULL + 1;

        while (level + 1 < EngineSetting.TREE_LOD_LEVEL_COUNT
                && distanceBlocks >= WorldSetting.TREE_LOD_START_BLOCKS[level + 1])
            level++;

        return level;
    }

    public static float resolveGirth(int level) {
        return Math.max(
                WorldSetting.TREE_LOD_MIN_GIRTH_BLOCKS,
                WorldSetting.TREE_LOD_START_BLOCKS[level] * WorldSetting.TREE_LOD_GIRTH_PER_BLOCK);
    }

    // Impostor \\

    public static boolean isImpostor(TreeHandle treeHandle, int lod, boolean altered) {
        return isImpostorStage(lod) && !altered && treeHandle.getImpostor() != null;
    }

    public static boolean writeImpostorInstance(
            TreeHandle treeHandle,
            long seed,
            float matureHeight,
            float age,
            long anchorX,
            long anchorZ,
            float baseY,
            float[] out,
            int offset) {

        TreeImpostorStruct treeImpostorStruct = treeHandle.getImpostor();

        if (treeImpostorStruct == null)
            return false;

        int chunkSize = EngineSetting.CHUNK_SIZE;
        int chunkX = (int) Math.floorDiv(anchorX, chunkSize);
        int chunkZ = (int) Math.floorDiv(anchorZ, chunkSize);
        float scale = matureHeight * TreeShapeUtility.resolveScale(matureHeight, age) / treeImpostorStruct.getHeight();

        out[offset + WorldSetting.TREE_IMPOSTOR_CHUNK_X_FLOAT] = Float.intBitsToFloat(chunkX);
        out[offset + WorldSetting.TREE_IMPOSTOR_CHUNK_Z_FLOAT] = Float.intBitsToFloat(chunkZ);
        out[offset + WorldSetting.TREE_IMPOSTOR_LOCAL_X_FLOAT] =
                (float) (anchorX - (long) chunkX * chunkSize) + WorldSetting.TREE_ROOT_CENTER_BLOCKS;
        out[offset + WorldSetting.TREE_IMPOSTOR_LOCAL_Z_FLOAT] =
                (float) (anchorZ - (long) chunkZ * chunkSize) + WorldSetting.TREE_ROOT_CENTER_BLOCKS;
        out[offset + WorldSetting.TREE_IMPOSTOR_CENTER_Y_FLOAT] = baseY + treeImpostorStruct.getCenterY() * scale;
        out[offset + WorldSetting.TREE_IMPOSTOR_RADIUS_FLOAT] = treeImpostorStruct.getRadius() * scale;
        out[offset + WorldSetting.TREE_IMPOSTOR_TURN_FLOAT] = BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                seed ^ WorldSetting.TREE_IMPOSTOR_TURN_SALT, 0, 0)) * WorldSetting.TREE_IMPOSTOR_FULL_TURN;
        out[offset + WorldSetting.TREE_IMPOSTOR_LAYER_FLOAT] = treeHandle.getTreeID();

        return true;
    }

    public static long resolveSharedSeed(TreeHandle treeHandle) {
        return ((long) treeHandle.getNameSeed() << Integer.SIZE ^ treeHandle.getLodSeed())
                ^ WorldSetting.TREE_LOD_SHARED_SEED_SALT;
    }
}

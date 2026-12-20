package editor.bootstrap.treeimpostorpipeline;

import application.bootstrap.worldpipeline.WorldSetting;

public class TreeImpostorSetting {

    /*
     * Every constant the tree impostor pipeline owns: impostor baking, its framebuffer and uniforms.
     */

    // Tree Impostor Bake Branch
    public static final String FBO_TREE_IMPOSTOR_BAKE = "TreeImpostorBake";
    public static final String TREE_IMPOSTOR_BAKE_BARK_MATERIAL = "editor/TreeImpostorBakeBarkMaterial";
    public static final String TREE_IMPOSTOR_BAKE_LEAF_MATERIAL = "editor/TreeImpostorBakeLeafMaterial";
    public static final float TREE_IMPOSTOR_MIN_RADIUS_BLOCKS = 1f;
    public static final int TREE_IMPOSTOR_BAKE_VIEWS = WorldSetting.TREE_IMPOSTOR_FRAMES
            * WorldSetting.TREE_IMPOSTOR_FRAMES * 2;
    public static final String UNIFORM_TREE_IMPOSTOR_BAKE_VIEW_PROJECTION = "u_bakeViewProjection";
    public static final String UNIFORM_TREE_IMPOSTOR_BAKE_MAP = "u_bakeMap";
    public static final int TREE_IMPOSTOR_BAKE_DEPTH = 0;
    public static final int TREE_IMPOSTOR_BAKE_MAP_ALBEDO = 0;

    // Tree Impostor Atlas Utility
    public static final float TREE_IMPOSTOR_MIN_ACROSS = 0.0001f;
    public static final int TREE_IMPOSTOR_DILATE_RINGS = 4;
    public static final float TREE_IMPOSTOR_EMPTY_WEIGHT = 0.001f;
}

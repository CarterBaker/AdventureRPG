package editor.bootstrap.layoutplannerpipeline.layoutplanner;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructType;
import editor.bootstrap.layoutplannerpipeline.LayoutPlannerSetting;

public enum LayoutPlannerRole {

    /*
     * Every role a layout names that the Layout Planner edits, a choice row
     * of its node's Properties each: the node it belongs to, its group in the
     * layout's file, empty for the file's own fields, its key, the name it is
     * shown by, the type of construct it draws and whether the layout may
     * name none. A role is chosen from every tag a construct of its type
     * carries, so the layout only ever names one it can draw. Each
     * constant's name opens with the role key prefix, which tells its rows
     * from the numbers'.
     */

    ROLE_CENTER(
            LayoutPlannerNode.LOTS, "", WorldSetting.LAYOUT_KEY_CENTER,
            LayoutPlannerSetting.LAYOUT_PLANNER_LABEL_CENTER, ConstructType.SIMPLE, false),
    ROLE_FILL(
            LayoutPlannerNode.LOTS, WorldSetting.LAYOUT_KEY_LOTS, WorldSetting.LAYOUT_KEY_FILL,
            LayoutPlannerSetting.LAYOUT_PLANNER_LABEL_FILL, ConstructType.SIMPLE, false),
    ROLE_START(
            LayoutPlannerNode.DUNGEON, WorldSetting.LAYOUT_KEY_DUNGEON, WorldSetting.LAYOUT_KEY_START,
            LayoutPlannerSetting.LAYOUT_PLANNER_LABEL_START, ConstructType.PARTIAL, false),
    ROLE_PIECES(
            LayoutPlannerNode.DUNGEON, WorldSetting.LAYOUT_KEY_DUNGEON, WorldSetting.LAYOUT_KEY_FILL,
            LayoutPlannerSetting.LAYOUT_PLANNER_LABEL_PIECES, ConstructType.PARTIAL, false),
    ROLE_END(
            LayoutPlannerNode.DUNGEON, WorldSetting.LAYOUT_KEY_DUNGEON, WorldSetting.LAYOUT_KEY_END,
            LayoutPlannerSetting.LAYOUT_PLANNER_LABEL_END, ConstructType.PARTIAL, true),
    ROLE_CAP(
            LayoutPlannerNode.DUNGEON, WorldSetting.LAYOUT_KEY_DUNGEON, WorldSetting.LAYOUT_KEY_CAP,
            LayoutPlannerSetting.LAYOUT_PLANNER_LABEL_CAP, ConstructType.PARTIAL, true);

    // Node
    public final LayoutPlannerNode node;
    public final String group;
    public final String key;
    public final String label;
    public final ConstructType type;
    public final boolean optional;

    LayoutPlannerRole(
            LayoutPlannerNode node,
            String group,
            String key,
            String label,
            ConstructType type,
            boolean optional) {

        this.node = node;
        this.group = group;
        this.key = key;
        this.label = label;
        this.type = type;
        this.optional = optional;
    }
}

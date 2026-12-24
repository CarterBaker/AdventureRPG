package editor.bootstrap.layoutplannerpipeline.layoutplanner;

import application.bootstrap.worldpipeline.WorldSetting;
import editor.bootstrap.layoutplannerpipeline.LayoutPlannerSetting;

public enum LayoutPlannerRole {

    /*
     * Every role a layout's step names that the Layout Planner edits, a
     * choice row of a Step node's Properties each, shown only where the
     * step's part reads its key: the key in the step and the name it is
     * shown by. A role is chosen from every tag a construct of the type the
     * step's part draws carries, so the layout only ever names one it can
     * draw. Each constant's name opens with the role key prefix, which tells
     * its rows from the numbers'.
     */

    ROLE_ROLE(WorldSetting.LAYOUT_KEY_ROLE, LayoutPlannerSetting.LAYOUT_PLANNER_LABEL_ROLE),
    ROLE_FILL(WorldSetting.LAYOUT_KEY_FILL, LayoutPlannerSetting.LAYOUT_PLANNER_LABEL_FILL);

    // Role
    public final String key;
    public final String label;

    // Constructor \\

    LayoutPlannerRole(String key, String label) {

        this.key = key;
        this.label = label;
    }
}

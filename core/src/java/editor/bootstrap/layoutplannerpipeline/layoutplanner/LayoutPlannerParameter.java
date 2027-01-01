package editor.bootstrap.layoutplannerpipeline.layoutplanner;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutRoadKind;
import application.bootstrap.worldpipeline.layout.LayoutSite;
import application.bootstrap.worldpipeline.passage.PassageStandKind;
import editor.bootstrap.layoutplannerpipeline.LayoutPlannerSetting;
import editor.bootstrap.propertiespipeline.util.PlannerParameter;
import engine.root.EngineSetting;

public enum LayoutPlannerParameter implements PlannerParameter {

    /*
     * Every number and choice of a layout the Layout Planner edits, and of the road construct its Roads node draws, one
     * row of its node's Properties each: the node it belongs to, where it lies in the file — its group, empty for the
     * file's own fields, its key, and for one end of a range which end — the name it is shown by, how far one step
     * moves it, the bounds it is held within, whether it is whole, the value it reads as while the file leaves it out,
     * and for a choice the enum whose names it cycles through. The two ends of a range never cross. A Step node's
     * parameters lie in its step among the layout's steps and show only where the step's part reads their key. A step's
     * leading roles and whether its lots terrace, and a road's blocks, bridge and tunnel, are edited in the Info Panel.
     */

    WEIGHT(LayoutPlannerNode.LAYOUT, "", WorldSetting.LAYOUT_KEY_WEIGHT, EngineSetting.INDEX_NOT_FOUND, "Weight",
            0.1f, 0f, LayoutPlannerSetting.LAYOUT_PLANNER_MAX_WEIGHT, false, 1f, null),
    SEAT(LayoutPlannerNode.LAYOUT, "", WorldSetting.LAYOUT_KEY_SEAT, EngineSetting.INDEX_NOT_FOUND, "Ruler's seat",
            1f, 0f, WorldSetting.SETTLEMENT_SEAT_OF_POWER, true, 0f, null),
    RADIUS(LayoutPlannerNode.LAYOUT, "", WorldSetting.LAYOUT_KEY_RADIUS_BLOCKS, EngineSetting.INDEX_NOT_FOUND, "Radius",
            1f, 1f, LayoutPlannerSetting.LAYOUT_PLANNER_MAX_REACH_BLOCKS, true,
            LayoutPlannerSetting.LAYOUT_PLANNER_DEFAULT_RADIUS_BLOCKS, null),
    LINK(LayoutPlannerNode.LAYOUT, "", WorldSetting.LAYOUT_KEY_LINK, EngineSetting.INDEX_NOT_FOUND, "Link",
            1f, 0f, LayoutRoadKind.values().length - 1, true, LayoutRoadKind.PATH.ordinal(), LayoutRoadKind.class),
    MIN_HEIGHT(
            LayoutPlannerNode.GROUND, WorldSetting.LAYOUT_KEY_GROUND, WorldSetting.LAYOUT_KEY_MIN_HEIGHT_BLOCKS,
            EngineSetting.INDEX_NOT_FOUND, "Lowest ground", 1f, 0f,
            LayoutPlannerSetting.LAYOUT_PLANNER_MAX_HEIGHT_BLOCKS, true,
            WorldSetting.DEFAULT_SETTLEMENT_MIN_GROUND_HEIGHT_BLOCKS, null),
    MAX_HEIGHT(
            LayoutPlannerNode.GROUND, WorldSetting.LAYOUT_KEY_GROUND, WorldSetting.LAYOUT_KEY_MAX_HEIGHT_BLOCKS,
            EngineSetting.INDEX_NOT_FOUND, "Highest ground", 1f, 0f,
            LayoutPlannerSetting.LAYOUT_PLANNER_MAX_HEIGHT_BLOCKS, true,
            LayoutPlannerSetting.LAYOUT_PLANNER_MAX_HEIGHT_BLOCKS, null),
    MAX_SLOPE(
            LayoutPlannerNode.GROUND, WorldSetting.LAYOUT_KEY_GROUND, WorldSetting.LAYOUT_KEY_MAX_SLOPE_BLOCKS,
            EngineSetting.INDEX_NOT_FOUND, "Steepest slope", 1f, 0f,
            LayoutPlannerSetting.LAYOUT_PLANNER_MAX_SLOPE_BLOCKS, true,
            WorldSetting.DEFAULT_SETTLEMENT_MAX_SLOPE_BLOCKS, null),
    ROAD_WIDTH(
            LayoutPlannerNode.ROADS, WorldSetting.CONSTRUCT_KEY_ROAD, WorldSetting.CONSTRUCT_KEY_WIDTH_BLOCKS,
            EngineSetting.INDEX_NOT_FOUND, "Width", 0.5f, 0.5f,
            LayoutPlannerSetting.LAYOUT_PLANNER_MAX_ROAD_WIDTH_BLOCKS, false,
            LayoutPlannerSetting.LAYOUT_PLANNER_DEFAULT_ROAD_WIDTH_BLOCKS, null),
    ROAD_CLEARANCE(
            LayoutPlannerNode.ROADS, WorldSetting.CONSTRUCT_KEY_ROAD, WorldSetting.CONSTRUCT_KEY_CLEARANCE_BLOCKS,
            EngineSetting.INDEX_NOT_FOUND, "Clearance", 1f, 1f,
            LayoutPlannerSetting.LAYOUT_PLANNER_MAX_ROAD_CLEARANCE_BLOCKS, true,
            WorldSetting.DEFAULT_ROAD_CLEARANCE_BLOCKS, null),
    ROAD_GRADE(
            LayoutPlannerNode.ROADS, WorldSetting.CONSTRUCT_KEY_ROAD, WorldSetting.CONSTRUCT_KEY_MAX_GRADE,
            EngineSetting.INDEX_NOT_FOUND, "Steepest grade", 0.01f, 0.01f, 1f, false,
            WorldSetting.DEFAULT_ROAD_MAX_GRADE, null),
    ODDS(
            LayoutPlannerNode.STEP, WorldSetting.LAYOUT_KEY_STEPS, WorldSetting.LAYOUT_KEY_ODDS,
            EngineSetting.INDEX_NOT_FOUND, "Odds", 0.05f, 0f, 1f, false, 1f, null),
    SITE(
            LayoutPlannerNode.STEP, WorldSetting.LAYOUT_KEY_STEPS, WorldSetting.LAYOUT_KEY_SITE,
            EngineSetting.INDEX_NOT_FOUND, "Site", 1f, 0f, LayoutSite.values().length - 1, true,
            LayoutSite.MIDDLE.ordinal(), LayoutSite.class),
    COUNT_LOW(
            LayoutPlannerNode.STEP, WorldSetting.LAYOUT_KEY_STEPS, WorldSetting.LAYOUT_KEY_COUNT, 0,
            "Count (low)", 1f, 0f, LayoutPlannerSetting.LAYOUT_PLANNER_MAX_COUNT, true, 0f, null),
    COUNT_HIGH(
            LayoutPlannerNode.STEP, WorldSetting.LAYOUT_KEY_STEPS, WorldSetting.LAYOUT_KEY_COUNT, 1,
            "Count (high)", 1f, 0f, LayoutPlannerSetting.LAYOUT_PLANNER_MAX_COUNT, true, 0f, null),
    LENGTH_LOW(
            LayoutPlannerNode.STEP, WorldSetting.LAYOUT_KEY_STEPS, WorldSetting.LAYOUT_KEY_LENGTH_BLOCKS, 0,
            "Length (low)", 1f, 0f, LayoutPlannerSetting.LAYOUT_PLANNER_MAX_STREET_BLOCKS, true, 0f, null),
    LENGTH_HIGH(
            LayoutPlannerNode.STEP, WorldSetting.LAYOUT_KEY_STEPS, WorldSetting.LAYOUT_KEY_LENGTH_BLOCKS, 1,
            "Length (high)", 1f, 0f, LayoutPlannerSetting.LAYOUT_PLANNER_MAX_STREET_BLOCKS, true, 0f, null),
    BEND(
            LayoutPlannerNode.STEP, WorldSetting.LAYOUT_KEY_STEPS, WorldSetting.LAYOUT_KEY_BEND,
            EngineSetting.INDEX_NOT_FOUND, "Bend", 0.05f, 0f, 1f, false, WorldSetting.DEFAULT_SETTLEMENT_STREET_BEND,
            null),
    SPREAD(
            LayoutPlannerNode.STEP, WorldSetting.LAYOUT_KEY_STEPS, WorldSetting.LAYOUT_KEY_SPREAD_DEGREES,
            EngineSetting.INDEX_NOT_FOUND, "Spread", LayoutPlannerSetting.LAYOUT_PLANNER_SPREAD_STEP_DEGREES, 0f,
            (float) EngineSetting.DEGREES_PER_FULL_ROTATION, false, (float) EngineSetting.DEGREES_PER_FULL_ROTATION,
            null),
    STEP_RADIUS(
            LayoutPlannerNode.STEP, WorldSetting.LAYOUT_KEY_STEPS, WorldSetting.LAYOUT_KEY_RADIUS_BLOCKS,
            EngineSetting.INDEX_NOT_FOUND, "Radius", 1f, 0f, LayoutPlannerSetting.LAYOUT_PLANNER_MAX_REACH_BLOCKS,
            true, 0f, null),
    SPACING(
            LayoutPlannerNode.STEP, WorldSetting.LAYOUT_KEY_STEPS, WorldSetting.LAYOUT_KEY_SPACING_BLOCKS,
            EngineSetting.INDEX_NOT_FOUND, "Spacing", 1f, 1f, LayoutPlannerSetting.LAYOUT_PLANNER_MAX_SPACING_BLOCKS,
            true, WorldSetting.DEFAULT_SETTLEMENT_TOWER_SPACING_BLOCKS, null),
    SETBACK(
            LayoutPlannerNode.STEP, WorldSetting.LAYOUT_KEY_STEPS, WorldSetting.LAYOUT_KEY_SETBACK_BLOCKS,
            EngineSetting.INDEX_NOT_FOUND, "Setback", 1f, 0f, LayoutPlannerSetting.LAYOUT_PLANNER_MAX_SETBACK_BLOCKS,
            true, WorldSetting.DEFAULT_SETTLEMENT_SETBACK_BLOCKS, null),
    MAX_LOTS(
            LayoutPlannerNode.STEP, WorldSetting.LAYOUT_KEY_STEPS, WorldSetting.LAYOUT_KEY_MAX_LOTS,
            EngineSetting.INDEX_NOT_FOUND, "Most buildings", 1f, 0f, LayoutPlannerSetting.LAYOUT_PLANNER_MAX_LOTS, true,
            0f, null),
    FROM(
            LayoutPlannerNode.STEP, WorldSetting.LAYOUT_KEY_STEPS, WorldSetting.LAYOUT_KEY_FROM_BLOCKS,
            EngineSetting.INDEX_NOT_FOUND, "From distance", 1f, 0f,
            LayoutPlannerSetting.LAYOUT_PLANNER_MAX_REACH_BLOCKS, true, 0f, null),
    TO(
            LayoutPlannerNode.STEP, WorldSetting.LAYOUT_KEY_STEPS, WorldSetting.LAYOUT_KEY_TO_BLOCKS,
            EngineSetting.INDEX_NOT_FOUND, "To distance", 1f, 1f,
            LayoutPlannerSetting.LAYOUT_PLANNER_MAX_REACH_BLOCKS, true,
            LayoutPlannerSetting.LAYOUT_PLANNER_DEFAULT_RADIUS_BLOCKS, null),
    STAND(
            LayoutPlannerNode.STEP, WorldSetting.LAYOUT_KEY_STEPS, WorldSetting.LAYOUT_KEY_STAND,
            EngineSetting.INDEX_NOT_FOUND, "Stand", 1f, 0f, PassageStandKind.values().length - 1, true,
            PassageStandKind.ALCOVE.ordinal(), PassageStandKind.class),
    CHANCE(
            LayoutPlannerNode.STEP, WorldSetting.LAYOUT_KEY_STEPS, WorldSetting.LAYOUT_KEY_CHANCE,
            EngineSetting.INDEX_NOT_FOUND, "Chance", 0.05f, 0f, 1f, false, 1f, null);

    // Node
    public final LayoutPlannerNode node;
    public final String group;
    public final String key;
    public final int end;
    public final String label;
    public final float step;
    public final float min;
    public final float max;
    public final boolean whole;
    public final float fallback;
    public final Class<? extends Enum<?>> choices;

    LayoutPlannerParameter(
            LayoutPlannerNode node,
            String group,
            String key,
            int end,
            String label,
            float step,
            float min,
            float max,
            boolean whole,
            float fallback,
            Class<? extends Enum<?>> choices) {

        this.node = node;
        this.group = group;
        this.key = key;
        this.end = end;
        this.label = label;
        this.step = step;
        this.min = min;
        this.max = max;
        this.whole = whole;
        this.fallback = fallback;
        this.choices = choices;
    }

    // Planner Parameter \\

    @Override
    public String getGroup() {
        return group;
    }

    @Override
    public String getKey() {
        return key;
    }

    @Override
    public int getEnd() {
        return end;
    }

    @Override
    public String getLabel() {
        return label;
    }

    @Override
    public float getStep() {
        return step;
    }

    @Override
    public float getMin() {
        return min;
    }

    @Override
    public float getMax() {
        return max;
    }

    @Override
    public boolean isWhole() {
        return whole;
    }

    @Override
    public float getFallback() {
        return fallback;
    }

    @Override
    public Class<? extends Enum<?>> getChoices() {
        return choices;
    }

    @Override
    public boolean isRangeEnd() {
        return end != EngineSetting.INDEX_NOT_FOUND;
    }
}

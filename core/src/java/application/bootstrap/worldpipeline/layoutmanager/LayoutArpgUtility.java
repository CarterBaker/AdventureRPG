package application.bootstrap.worldpipeline.layoutmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutData;
import application.bootstrap.worldpipeline.layout.LayoutPart;
import application.bootstrap.worldpipeline.layout.LayoutPlacement;
import application.bootstrap.worldpipeline.layout.LayoutRangeStruct;
import application.bootstrap.worldpipeline.layout.LayoutRoadKind;
import application.bootstrap.worldpipeline.layout.LayoutRoleStruct;
import application.bootstrap.worldpipeline.layout.LayoutSite;
import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import application.bootstrap.worldpipeline.passage.PassageStandKind;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class LayoutArpgUtility extends EngineUtility {

    /*
     * The single definition of the layout format. A layout names the "naming" its places are named from, if they are
     * named at all, its "placement", free when it names none, its "weight" among free sites, its "radius_blocks", the
     * "ground" it may stand on, the "link" road it is joined to its neighbours by, and its "steps": each names the
     * "part" it runs, the "odds" it runs at all, and only the settings its part reads, every one its part requires
     * among them. A step may not need what no step before it gives. Every range is two whole numbers, least and most,
     * every chance and odds from 0 to 1, and a layout's reach, its radius or what its steps lay out to past a margin,
     * whichever is the greater, is held within what one settlement cell's neighbours look across. A malformed field
     * throws a catchable InternalException naming the layout, so LayoutBuilder fails the boot on it while a live
     * rebuild from the editor reports it and keeps the layout it already had.
     */

    // Parse \\

    static LayoutData parse(String layoutName, short layoutID, ArpgObjectStruct arpg) {

        float weight = ArpgUtility.getFloat(arpg, WorldSetting.LAYOUT_KEY_WEIGHT, 1f);
        int radiusBlocks = ArpgUtility.validateInt(arpg, WorldSetting.LAYOUT_KEY_RADIUS_BLOCKS);

        ArpgObjectStruct groundArpg = ArpgUtility.hasObject(arpg, WorldSetting.LAYOUT_KEY_GROUND)
                ? arpg.getAsObject(WorldSetting.LAYOUT_KEY_GROUND)
                : new ArpgObjectStruct();
        int minGroundHeightBlocks = ArpgUtility.getInt(
                groundArpg, WorldSetting.LAYOUT_KEY_MIN_HEIGHT_BLOCKS,
                WorldSetting.DEFAULT_SETTLEMENT_MIN_GROUND_HEIGHT_BLOCKS);
        int maxGroundHeightBlocks = ArpgUtility.getInt(
                groundArpg, WorldSetting.LAYOUT_KEY_MAX_HEIGHT_BLOCKS, WorldSetting.TERRAIN_MAX_HEIGHT_BLOCKS);
        int maxSlopeBlocks = ArpgUtility.getInt(
                groundArpg, WorldSetting.LAYOUT_KEY_MAX_SLOPE_BLOCKS, WorldSetting.DEFAULT_SETTLEMENT_MAX_SLOPE_BLOCKS);

        if (weight < 0f || radiusBlocks <= 0)
            throw buildInternalException(layoutName, "needs a weight of at least 0 and a radius greater than 0.");

        ObjectArrayList<LayoutStepStruct> steps = parseSteps(arpg, radiusBlocks, layoutName);
        int reachBlocks = resolveReach(steps, radiusBlocks);

        if (reachBlocks > WorldSetting.SETTLEMENT_MAX_REACH_BLOCKS)
            throw buildInternalException(layoutName, "reaches " + reachBlocks
                    + " blocks from its site through its steps — no layout may reach past "
                    + WorldSetting.SETTLEMENT_MAX_REACH_BLOCKS + ".");

        return new LayoutData(
                layoutName,
                layoutID,
                RegistryUtility.toNameSeed(layoutName),
                ArpgUtility.getString(arpg, WorldSetting.LAYOUT_KEY_DISPLAY_NAME, layoutName),
                parseNamingName(arpg),
                ArpgUtility.getEnum(arpg, WorldSetting.LAYOUT_KEY_PLACEMENT, LayoutPlacement.class,
                        LayoutPlacement.FREE),
                weight,
                ArpgUtility.getInt(arpg, WorldSetting.LAYOUT_KEY_SEAT, 0),
                radiusBlocks,
                minGroundHeightBlocks,
                maxGroundHeightBlocks,
                maxSlopeBlocks,
                steps,
                ArpgUtility.getEnum(arpg, WorldSetting.LAYOUT_KEY_LINK, LayoutRoadKind.class, LayoutRoadKind.PATH),
                reachBlocks);
    }

    private static String parseNamingName(ArpgObjectStruct arpg) {

        String namingName = ArpgUtility.getString(
                arpg, WorldSetting.LAYOUT_KEY_NAMING, WorldSetting.LAYOUT_NAMING_NONE);

        return namingName.equals(WorldSetting.LAYOUT_NAMING_NONE) ? null : namingName;
    }

    // Steps \\

    private static ObjectArrayList<LayoutStepStruct> parseSteps(
            ArpgObjectStruct arpg,
            int radiusBlocks,
            String layoutName) {

        ArpgArrayStruct stepsArpg = ArpgUtility.validateArray(arpg, WorldSetting.LAYOUT_KEY_STEPS);
        ObjectArrayList<LayoutStepStruct> steps = new ObjectArrayList<>(stepsArpg.size());
        int given = 0;

        if (stepsArpg.isEmpty())
            throw buildInternalException(layoutName, "lists no \"steps\" to plan it through.");

        for (int i = 0; i < stepsArpg.size(); i++) {

            ArpgObjectStruct stepArpg = stepsArpg.get(i).getAsObject();
            LayoutPart part = ArpgUtility.toEnum(
                    ArpgUtility.validateString(stepArpg, WorldSetting.LAYOUT_KEY_PART), LayoutPart.class);

            validateKeys(stepArpg, part, i, layoutName);

            if ((part.getNeeds() & ~given) != 0)
                throw buildInternalException(layoutName, "step " + i + " (" + part
                        + ") needs what no step before it lays.");

            given |= part.getGives();
            steps.add(parseStep(stepArpg, part, i, radiusBlocks, layoutName));
        }

        return steps;
    }

    private static void validateKeys(ArpgObjectStruct stepArpg, LayoutPart part, int index, String layoutName) {

        for (String key : stepArpg.keySet())
            if (!key.equals(WorldSetting.LAYOUT_KEY_PART) && !key.equals(WorldSetting.LAYOUT_KEY_ODDS)
                    && !part.readsKey(key))
                throw buildInternalException(layoutName, "step " + index + " (" + part + ") names \"" + key
                        + "\", which its part does not read.");

        for (String key : part.getRequiredKeys())
            if (!stepArpg.has(key))
                throw buildInternalException(layoutName, "step " + index + " (" + part + ") must name \"" + key
                        + "\".");
    }

    private static LayoutStepStruct parseStep(
            ArpgObjectStruct stepArpg,
            LayoutPart part,
            int index,
            int layoutRadiusBlocks,
            String layoutName) {

        float odds = ArpgUtility.getFloat(stepArpg, WorldSetting.LAYOUT_KEY_ODDS, 1f);
        float chance = ArpgUtility.getFloat(stepArpg, WorldSetting.LAYOUT_KEY_CHANCE, 1f);
        int radiusBlocks = ArpgUtility.getInt(stepArpg, WorldSetting.LAYOUT_KEY_RADIUS_BLOCKS, 0);
        int spacingBlocks = ArpgUtility.getInt(stepArpg, WorldSetting.LAYOUT_KEY_SPACING_BLOCKS,
                WorldSetting.DEFAULT_SETTLEMENT_TOWER_SPACING_BLOCKS);
        int maxLots = ArpgUtility.getInt(stepArpg, WorldSetting.LAYOUT_KEY_MAX_LOTS, 0);
        int fromBlocks = ArpgUtility.getInt(stepArpg, WorldSetting.LAYOUT_KEY_FROM_BLOCKS, 0);
        int toBlocks = ArpgUtility.getInt(stepArpg, WorldSetting.LAYOUT_KEY_TO_BLOCKS, layoutRadiusBlocks);

        if (odds < 0f || odds > 1f || chance < 0f || chance > 1f)
            throw buildInternalException(layoutName, "step " + index + " (" + part
                    + ") has \"odds\" or \"chance\" outside 0 to 1.");

        if (radiusBlocks < 0 || spacingBlocks < 1 || maxLots < 0)
            throw buildInternalException(layoutName, "step " + index + " (" + part
                    + ") needs a radius and lot limit of at least 0 and a spacing of at least 1.");

        if (fromBlocks < 0 || toBlocks <= fromBlocks || toBlocks > layoutRadiusBlocks)
            throw buildInternalException(layoutName, "step " + index + " (" + part + ") lines streets from "
                    + fromBlocks + " to " + toBlocks + " blocks — a band runs outward within the layout's radius.");

        return new LayoutStepStruct(
                part,
                odds,
                ArpgUtility.getString(stepArpg, WorldSetting.LAYOUT_KEY_ROLE, ""),
                ArpgUtility.getEnum(stepArpg, WorldSetting.LAYOUT_KEY_SITE, LayoutSite.class, LayoutSite.MIDDLE),
                parseRange(stepArpg, WorldSetting.LAYOUT_KEY_COUNT, layoutName),
                parseRange(stepArpg, WorldSetting.LAYOUT_KEY_LENGTH_BLOCKS, layoutName),
                ArpgUtility.getFloat(stepArpg, WorldSetting.LAYOUT_KEY_BEND,
                        WorldSetting.DEFAULT_SETTLEMENT_STREET_BEND),
                ArpgUtility.getFloat(stepArpg, WorldSetting.LAYOUT_KEY_SPREAD_DEGREES,
                        (float) EngineSetting.DEGREES_PER_FULL_ROTATION),
                radiusBlocks,
                spacingBlocks,
                ArpgUtility.getInt(stepArpg, WorldSetting.LAYOUT_KEY_SETBACK_BLOCKS,
                        WorldSetting.DEFAULT_SETTLEMENT_SETBACK_BLOCKS),
                maxLots,
                ArpgUtility.getString(stepArpg, WorldSetting.LAYOUT_KEY_FILL, ""),
                parseRoles(stepArpg, layoutName),
                ArpgUtility.getBoolean(stepArpg, WorldSetting.LAYOUT_KEY_TERRACE, false),
                ArpgUtility.getEnum(stepArpg, WorldSetting.LAYOUT_KEY_STAND, PassageStandKind.class,
                        PassageStandKind.ALCOVE),
                chance,
                fromBlocks,
                toBlocks,
                ArpgUtility.getBoolean(stepArpg, WorldSetting.LAYOUT_KEY_STRAIGHT, false));
    }

    // Roles \\

    private static ObjectArrayList<LayoutRoleStruct> parseRoles(ArpgObjectStruct stepArpg, String layoutName) {

        ObjectArrayList<LayoutRoleStruct> roles = new ObjectArrayList<>();

        if (!ArpgUtility.hasArray(stepArpg, WorldSetting.LAYOUT_KEY_ROLES))
            return roles;

        ArpgArrayStruct rolesArpg = stepArpg.getAsArray(WorldSetting.LAYOUT_KEY_ROLES);

        for (int i = 0; i < rolesArpg.size(); i++) {

            ArpgObjectStruct roleArpg = rolesArpg.get(i).getAsObject();

            roles.add(new LayoutRoleStruct(
                    ArpgUtility.validateString(roleArpg, WorldSetting.LAYOUT_KEY_ROLE),
                    parseRange(roleArpg, WorldSetting.LAYOUT_KEY_COUNT, layoutName)));
        }

        return roles;
    }

    // Ranges \\

    private static LayoutRangeStruct parseRange(ArpgObjectStruct arpg, String key, String layoutName) {

        if (!ArpgUtility.hasArray(arpg, key))
            return new LayoutRangeStruct(0, 0);

        ArpgArrayStruct rangeArpg = ArpgUtility.validateArray(arpg, key, EngineSetting.RANGE_ENDS);
        int min = rangeArpg.get(0).getAsInt();
        int max = rangeArpg.get(1).getAsInt();

        if (min < 0 || max < min)
            throw buildInternalException(layoutName, "\"" + key + "\" [" + min + ", " + max
                    + "] — a range runs from at least 0 up to no less than its least.");

        return new LayoutRangeStruct(min, max);
    }

    // Reach \\

    private static int resolveReach(ObjectArrayList<LayoutStepStruct> steps, int radiusBlocks) {

        int centerBlocks = 0;
        int streetBlocks = 0;
        int branchBlocks = 0;
        int ringBlocks = 0;

        for (int i = 0; i < steps.size(); i++) {

            LayoutStepStruct layoutStepStruct = steps.get(i);

            switch (layoutStepStruct.getPart()) {
                case CENTER -> centerBlocks += layoutStepStruct.getSite() == LayoutSite.MIDDLE
                        ? 0
                        : (int) Math.ceil(radiusBlocks * WorldSetting.LAYOUT_CENTER_SITE_MAX_FRACTION);
                case RING -> {
                    centerBlocks += layoutStepStruct.getRadiusBlocks() == 0
                            ? WorldSetting.SETTLEMENT_RING_MAX_RADIUS_BLOCKS
                            : 0;
                    ringBlocks = Math.max(ringBlocks, layoutStepStruct.getRadiusBlocks());
                }
                case SPOKES -> streetBlocks = Math.max(streetBlocks, layoutStepStruct.getLengthBlocks().getMax());
                case AXIS, GRID -> streetBlocks = Math.max(streetBlocks,
                        (int) Math.ceil(layoutStepStruct.getLengthBlocks().getMax() * EngineSetting.HALF));
                case LANES, TRAILS -> branchBlocks += layoutStepStruct.getLengthBlocks().getMax();
                case WALL -> ringBlocks = Math.max(ringBlocks, layoutStepStruct.getRadiusBlocks());
                default -> {
                }
            }
        }

        int furthestBlocks = Math.max(ringBlocks, centerBlocks + streetBlocks + branchBlocks);

        return furthestBlocks == 0
                ? radiusBlocks
                : Math.max(radiusBlocks, furthestBlocks + WorldSetting.SETTLEMENT_REACH_MARGIN_BLOCKS);
    }

    private static InternalException buildInternalException(String layoutName, String message) {
        return new InternalException("Layout \"" + layoutName + "\" " + message);
    }
}

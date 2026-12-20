package application.bootstrap.worldpipeline.layoutmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutData;
import application.bootstrap.worldpipeline.layout.LayoutDungeonStruct;
import application.bootstrap.worldpipeline.layout.LayoutKind;
import application.bootstrap.worldpipeline.layout.LayoutRangeStruct;
import application.bootstrap.worldpipeline.layout.LayoutRoadKind;
import application.bootstrap.worldpipeline.layout.LayoutRoleStruct;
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
     * The single definition of the layout format. A layout names its "kind",
     * its "weight" among free sites, its "radius_blocks" and the "ground" it
     * may stand on, the "center" role it grows around, its "streets", its
     * "lots" with their setback, lot limit, fill role and leading "roles", how
     * many "overpasses" bridge its streets, an optional "wall" radius and
     * tower spacing, the "outposts" its trails lead to, and the "link" road
     * it is joined to its neighbours by. A dungeon names its "dungeon"
     * formula in place of every village field: the "start", "fill", "end" and
     * "cap" roles its pieces are drawn for, how many "pieces" it joins on and
     * the "branch_chance" of following a piece's further exits, and reaches
     * no farther than its radius. Every range is two whole numbers,
     * least and most, and its reach is held within what one settlement
     * cell's neighbours look across. A malformed field throws a catchable
     * InternalException naming the layout, so LayoutBuilder fails the boot on
     * it while a live rebuild from the editor reports it and keeps the layout
     * it already had.
     */

    // Parse \\

    static LayoutData parse(String layoutName, short layoutID, ArpgObjectStruct arpg) {

        float weight = ArpgUtility.getFloat(arpg, WorldSetting.LAYOUT_KEY_WEIGHT, 1f);
        int radiusBlocks = ArpgUtility.validateInt(arpg, WorldSetting.LAYOUT_KEY_RADIUS_BLOCKS);

        ArpgObjectStruct groundArpg = resolveGroup(arpg, WorldSetting.LAYOUT_KEY_GROUND);
        int minGroundHeightBlocks = ArpgUtility.getInt(
                groundArpg, WorldSetting.LAYOUT_KEY_MIN_HEIGHT_BLOCKS,
                WorldSetting.DEFAULT_SETTLEMENT_MIN_GROUND_HEIGHT_BLOCKS);
        int maxGroundHeightBlocks = ArpgUtility.getInt(
                groundArpg, WorldSetting.LAYOUT_KEY_MAX_HEIGHT_BLOCKS, WorldSetting.TERRAIN_MAX_HEIGHT_BLOCKS);
        int maxSlopeBlocks = ArpgUtility.getInt(
                groundArpg, WorldSetting.LAYOUT_KEY_MAX_SLOPE_BLOCKS, WorldSetting.DEFAULT_SETTLEMENT_MAX_SLOPE_BLOCKS);

        if (LayoutKind.read(arpg) == LayoutKind.DUNGEON)
            return parseDungeon(layoutName, layoutID, arpg, weight, radiusBlocks,
                    minGroundHeightBlocks, maxGroundHeightBlocks, maxSlopeBlocks);

        ArpgObjectStruct streetsArpg = ArpgUtility.validateObject(arpg, WorldSetting.LAYOUT_KEY_STREETS);
        LayoutRangeStruct spokesLayoutRangeStruct = parseRange(streetsArpg, WorldSetting.LAYOUT_KEY_SPOKES, layoutName);
        LayoutRangeStruct spokeLengthBlocksLayoutRangeStruct = parseRange(streetsArpg,
                WorldSetting.LAYOUT_KEY_SPOKE_LENGTH_BLOCKS, layoutName);
        LayoutRangeStruct branchesLayoutRangeStruct = parseOptionalRange(streetsArpg, WorldSetting.LAYOUT_KEY_BRANCHES,
                layoutName);
        LayoutRangeStruct branchLengthBlocksLayoutRangeStruct = parseOptionalRange(streetsArpg,
                WorldSetting.LAYOUT_KEY_BRANCH_LENGTH_BLOCKS, layoutName);
        float bend = ArpgUtility.getFloat(streetsArpg, WorldSetting.LAYOUT_KEY_BEND,
                WorldSetting.DEFAULT_SETTLEMENT_STREET_BEND);

        ArpgObjectStruct lotsArpg = ArpgUtility.validateObject(arpg, WorldSetting.LAYOUT_KEY_LOTS);
        int setbackBlocks = ArpgUtility.getInt(
                lotsArpg, WorldSetting.LAYOUT_KEY_SETBACK_BLOCKS, WorldSetting.DEFAULT_SETTLEMENT_SETBACK_BLOCKS);
        int maxLots = ArpgUtility.validateInt(lotsArpg, WorldSetting.LAYOUT_KEY_MAX_LOTS);
        String fillRole = ArpgUtility.validateString(lotsArpg, WorldSetting.LAYOUT_KEY_FILL);
        ObjectArrayList<LayoutRoleStruct> roles = parseRoles(lotsArpg, layoutName);

        ArpgObjectStruct wallArpg = resolveGroup(arpg, WorldSetting.LAYOUT_KEY_WALL);
        int wallRadiusBlocks = ArpgUtility.getInt(wallArpg, WorldSetting.LAYOUT_KEY_RADIUS_BLOCKS, 0);
        int towerSpacingBlocks = ArpgUtility.getInt(
                wallArpg, WorldSetting.LAYOUT_KEY_TOWER_SPACING_BLOCKS,
                WorldSetting.DEFAULT_SETTLEMENT_TOWER_SPACING_BLOCKS);

        ArpgObjectStruct outpostsArpg = resolveGroup(arpg, WorldSetting.LAYOUT_KEY_OUTPOSTS);
        LayoutRangeStruct outpostsLayoutRangeStruct = parseOptionalRange(outpostsArpg, WorldSetting.LAYOUT_KEY_COUNT,
                layoutName);
        LayoutRangeStruct trailLengthBlocksLayoutRangeStruct = parseOptionalRange(outpostsArpg,
                WorldSetting.LAYOUT_KEY_TRAIL_LENGTH_BLOCKS, layoutName);
        float outpostChance = ArpgUtility.getFloat(
                outpostsArpg, WorldSetting.LAYOUT_KEY_CHANCE, WorldSetting.DEFAULT_SETTLEMENT_OUTPOST_CHANCE);

        int reachBlocks = Math.max(radiusBlocks, WorldSetting.SETTLEMENT_RING_MAX_RADIUS_BLOCKS
                + spokeLengthBlocksLayoutRangeStruct.getMax() + branchLengthBlocksLayoutRangeStruct.getMax()
                + trailLengthBlocksLayoutRangeStruct.getMax()
                + WorldSetting.SETTLEMENT_REACH_MARGIN_BLOCKS);

        validate(layoutName, weight, radiusBlocks, spokesLayoutRangeStruct, maxLots, wallRadiusBlocks,
                towerSpacingBlocks,
                spokeLengthBlocksLayoutRangeStruct, outpostChance, reachBlocks);

        return new LayoutData(
                layoutName,
                layoutID,
                RegistryUtility.toNameSeed(layoutName),
                ArpgUtility.getString(arpg, WorldSetting.LAYOUT_KEY_DISPLAY_NAME, layoutName),
                LayoutKind.read(arpg),
                weight,
                radiusBlocks,
                minGroundHeightBlocks,
                maxGroundHeightBlocks,
                maxSlopeBlocks,
                ArpgUtility.getString(arpg, WorldSetting.LAYOUT_KEY_CENTER, ""),
                spokesLayoutRangeStruct,
                spokeLengthBlocksLayoutRangeStruct,
                branchesLayoutRangeStruct,
                branchLengthBlocksLayoutRangeStruct,
                bend,
                setbackBlocks,
                maxLots,
                fillRole,
                roles,
                parseOptionalRange(arpg, WorldSetting.LAYOUT_KEY_OVERPASSES, layoutName),
                wallRadiusBlocks,
                towerSpacingBlocks,
                outpostsLayoutRangeStruct,
                trailLengthBlocksLayoutRangeStruct,
                outpostChance,
                ArpgUtility.getEnum(arpg, WorldSetting.LAYOUT_KEY_LINK, LayoutRoadKind.class, LayoutRoadKind.PATH),
                null,
                reachBlocks);
    }

    // Dungeon \\

    private static LayoutData parseDungeon(
            String layoutName,
            short layoutID,
            ArpgObjectStruct arpg,
            float weight,
            int radiusBlocks,
            int minGroundHeightBlocks,
            int maxGroundHeightBlocks,
            int maxSlopeBlocks) {

        ArpgObjectStruct dungeonArpg = ArpgUtility.validateObject(arpg, WorldSetting.LAYOUT_KEY_DUNGEON);
        LayoutDungeonStruct layoutDungeonStruct = new LayoutDungeonStruct(
                ArpgUtility.validateString(dungeonArpg, WorldSetting.LAYOUT_KEY_START),
                ArpgUtility.validateString(dungeonArpg, WorldSetting.LAYOUT_KEY_FILL),
                ArpgUtility.getString(dungeonArpg, WorldSetting.LAYOUT_KEY_END, ""),
                ArpgUtility.getString(dungeonArpg, WorldSetting.LAYOUT_KEY_CAP, ""),
                parseRange(dungeonArpg, WorldSetting.LAYOUT_KEY_PIECES, layoutName),
                ArpgUtility.getFloat(dungeonArpg, WorldSetting.LAYOUT_KEY_BRANCH_CHANCE,
                WorldSetting.DEFAULT_DUNGEON_BRANCH_CHANCE));

        if (weight < 0f || radiusBlocks <= 0)
            throw buildInternalException(layoutName, "needs a weight of at least 0 and a radius greater than 0.");

        if (layoutDungeonStruct.getStartRole().isEmpty() || layoutDungeonStruct.getPieceRole().isEmpty())
            throw buildInternalException(layoutName,
                    "must name the \"start\" and \"fill\" roles its pieces are drawn for.");

        if (layoutDungeonStruct.getBranchChance() < 0f || layoutDungeonStruct.getBranchChance() > 1f)
            throw buildInternalException(layoutName, "dungeon \"branch_chance\" must be from 0 to 1.");

        if (radiusBlocks > WorldSetting.SETTLEMENT_MAX_REACH_BLOCKS)
            throw buildInternalException(layoutName, "reaches " + radiusBlocks
                    + " blocks from its start — no layout may reach past " + WorldSetting.SETTLEMENT_MAX_REACH_BLOCKS
                    + ".");

        LayoutRangeStruct layoutRangeStruct = new LayoutRangeStruct(0, 0);

        return new LayoutData(
                layoutName,
                layoutID,
                RegistryUtility.toNameSeed(layoutName),
                ArpgUtility.getString(arpg, WorldSetting.LAYOUT_KEY_DISPLAY_NAME, layoutName),
                LayoutKind.DUNGEON,
                weight,
                radiusBlocks,
                minGroundHeightBlocks,
                maxGroundHeightBlocks,
                maxSlopeBlocks,
                "",
                layoutRangeStruct,
                layoutRangeStruct,
                layoutRangeStruct,
                layoutRangeStruct,
                0f,
                0,
                0,
                "",
                new ObjectArrayList<>(),
                layoutRangeStruct,
                0,
                WorldSetting.DEFAULT_SETTLEMENT_TOWER_SPACING_BLOCKS,
                layoutRangeStruct,
                layoutRangeStruct,
                0f,
                LayoutRoadKind.PATH,
                layoutDungeonStruct,
                radiusBlocks);
    }

    // Roles \\

    private static ObjectArrayList<LayoutRoleStruct> parseRoles(ArpgObjectStruct lotsArpg, String layoutName) {

        ObjectArrayList<LayoutRoleStruct> roles = new ObjectArrayList<>();

        if (!ArpgUtility.hasArray(lotsArpg, WorldSetting.LAYOUT_KEY_ROLES))
            return roles;

        ArpgArrayStruct rolesArpg = lotsArpg.getAsArray(WorldSetting.LAYOUT_KEY_ROLES);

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

        ArpgArrayStruct rangeArpg = ArpgUtility.validateArray(arpg, key, EngineSetting.RANGE_ENDS);
        int min = rangeArpg.get(0).getAsInt();
        int max = rangeArpg.get(1).getAsInt();

        if (min < 0 || max < min)
            throw buildInternalException(layoutName, "\"" + key + "\" [" + min + ", " + max
                    + "] — a range runs from at least 0 up to no less than its least.");

        return new LayoutRangeStruct(min, max);
    }

    private static LayoutRangeStruct parseOptionalRange(ArpgObjectStruct arpg, String key, String layoutName) {
        return ArpgUtility.hasArray(arpg, key) ? parseRange(arpg, key, layoutName) : new LayoutRangeStruct(0, 0);
    }

    private static ArpgObjectStruct resolveGroup(ArpgObjectStruct arpg, String key) {
        return ArpgUtility.hasObject(arpg, key) ? arpg.getAsObject(key) : new ArpgObjectStruct();
    }

    // Validation \\

    private static void validate(
            String layoutName,
            float weight,
            int radiusBlocks,
            LayoutRangeStruct spokesLayoutRangeStruct,
            int maxLots,
            int wallRadiusBlocks,
            int towerSpacingBlocks,
            LayoutRangeStruct spokeLengthBlocksLayoutRangeStruct,
            float outpostChance,
            int reachBlocks) {

        if (weight < 0f || radiusBlocks <= 0 || maxLots < 0)
            throw buildInternalException(layoutName,
                    "needs a weight and lot limit of at least 0 and a radius greater than 0.");

        if (spokesLayoutRangeStruct.getMin() < 1)
            throw buildInternalException(layoutName, "must lay at least one street from its ring.");

        if (wallRadiusBlocks > 0
                && (wallRadiusBlocks >= spokeLengthBlocksLayoutRangeStruct.getMin() || towerSpacingBlocks < 1))
            throw buildInternalException(layoutName, "wall radius " + wallRadiusBlocks
                    + " must stay inside its shortest street (" + spokeLengthBlocksLayoutRangeStruct.getMin()
                    + ") so every street passes out through a gate, with towers at least 1 block apart.");

        if (outpostChance < 0f || outpostChance > 1f)
            throw buildInternalException(layoutName, "outpost \"chance\" must be from 0 to 1.");

        if (reachBlocks > WorldSetting.SETTLEMENT_MAX_REACH_BLOCKS)
            throw buildInternalException(layoutName, "reaches " + reachBlocks
                    + " blocks from its centre through its ring, streets, lanes and trails — no layout may "
                    + "reach past " + WorldSetting.SETTLEMENT_MAX_REACH_BLOCKS + ".");
    }

    private static InternalException buildInternalException(String layoutName, String message) {
        return new InternalException("Layout \"" + layoutName + "\" " + message);
    }
}

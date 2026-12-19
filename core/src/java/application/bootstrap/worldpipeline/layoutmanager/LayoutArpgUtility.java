package application.bootstrap.worldpipeline.layoutmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutData;
import application.bootstrap.worldpipeline.layout.LayoutDungeonStruct;
import application.bootstrap.worldpipeline.layout.LayoutKind;
import application.bootstrap.worldpipeline.layout.LayoutRangeStruct;
import application.bootstrap.worldpipeline.layout.LayoutRoadKind;
import application.bootstrap.worldpipeline.layout.LayoutRoleStruct;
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

        float weight = ArpgUtility.getFloat(arpg, "weight", 1f);
        int radiusBlocks = ArpgUtility.validateInt(arpg, "radius_blocks");

        ArpgObjectStruct groundArpg = resolveGroup(arpg, "ground");
        int minGroundHeightBlocks = ArpgUtility.getInt(
                groundArpg, "min_height_blocks", WorldSetting.DEFAULT_SETTLEMENT_MIN_GROUND_HEIGHT_BLOCKS);
        int maxGroundHeightBlocks = ArpgUtility.getInt(
                groundArpg, "max_height_blocks", WorldSetting.TERRAIN_MAX_HEIGHT_BLOCKS);
        int maxSlopeBlocks = ArpgUtility.getInt(
                groundArpg, "max_slope_blocks", WorldSetting.DEFAULT_SETTLEMENT_MAX_SLOPE_BLOCKS);

        if (LayoutKind.read(arpg) == LayoutKind.DUNGEON)
            return parseDungeon(layoutName, layoutID, arpg, weight, radiusBlocks,
                    minGroundHeightBlocks, maxGroundHeightBlocks, maxSlopeBlocks);

        ArpgObjectStruct streetsArpg = ArpgUtility.validateObject(arpg, "streets");
        LayoutRangeStruct spokes = parseRange(streetsArpg, "spokes", layoutName);
        LayoutRangeStruct spokeLengthBlocks = parseRange(streetsArpg, "spoke_length_blocks", layoutName);
        LayoutRangeStruct branches = parseOptionalRange(streetsArpg, "branches", layoutName);
        LayoutRangeStruct branchLengthBlocks = parseOptionalRange(streetsArpg, "branch_length_blocks", layoutName);
        float bend = ArpgUtility.getFloat(streetsArpg, "bend", WorldSetting.DEFAULT_SETTLEMENT_STREET_BEND);

        ArpgObjectStruct lotsArpg = ArpgUtility.validateObject(arpg, "lots");
        int setbackBlocks = ArpgUtility.getInt(
                lotsArpg, "setback_blocks", WorldSetting.DEFAULT_SETTLEMENT_SETBACK_BLOCKS);
        int maxLots = ArpgUtility.validateInt(lotsArpg, "max_lots");
        String fillRole = ArpgUtility.validateString(lotsArpg, "fill");
        ObjectArrayList<LayoutRoleStruct> roles = parseRoles(lotsArpg, layoutName);

        ArpgObjectStruct wallArpg = resolveGroup(arpg, "wall");
        int wallRadiusBlocks = ArpgUtility.getInt(wallArpg, "radius_blocks", 0);
        int towerSpacingBlocks = ArpgUtility.getInt(
                wallArpg, "tower_spacing_blocks", WorldSetting.DEFAULT_SETTLEMENT_TOWER_SPACING_BLOCKS);

        ArpgObjectStruct outpostsArpg = resolveGroup(arpg, "outposts");
        LayoutRangeStruct outposts = parseOptionalRange(outpostsArpg, "count", layoutName);
        LayoutRangeStruct trailLengthBlocks = parseOptionalRange(outpostsArpg, "trail_length_blocks", layoutName);
        float outpostChance = ArpgUtility.getFloat(
                outpostsArpg, "chance", WorldSetting.DEFAULT_SETTLEMENT_OUTPOST_CHANCE);

        int reachBlocks = Math.max(radiusBlocks, WorldSetting.SETTLEMENT_RING_MAX_RADIUS_BLOCKS
                + spokeLengthBlocks.getMax() + branchLengthBlocks.getMax() + trailLengthBlocks.getMax()
                + WorldSetting.SETTLEMENT_REACH_MARGIN_BLOCKS);

        validate(layoutName, weight, radiusBlocks, spokes, maxLots, wallRadiusBlocks, towerSpacingBlocks,
                spokeLengthBlocks, outpostChance, reachBlocks);

        return new LayoutData(
                layoutName,
                layoutID,
                RegistryUtility.toNameSeed(layoutName),
                ArpgUtility.getString(arpg, "display_name", layoutName),
                LayoutKind.read(arpg),
                weight,
                radiusBlocks,
                minGroundHeightBlocks,
                maxGroundHeightBlocks,
                maxSlopeBlocks,
                ArpgUtility.getString(arpg, "center", ""),
                spokes,
                spokeLengthBlocks,
                branches,
                branchLengthBlocks,
                bend,
                setbackBlocks,
                maxLots,
                fillRole,
                roles,
                parseOptionalRange(arpg, "overpasses", layoutName),
                wallRadiusBlocks,
                towerSpacingBlocks,
                outposts,
                trailLengthBlocks,
                outpostChance,
                ArpgUtility.getEnum(arpg, "link", LayoutRoadKind.class, LayoutRoadKind.PATH),
                null,
                reachBlocks);
    }

    // Dungeon \\

    // A dungeon's formula and its ground, every village field empty, reaching as far as its radius
    private static LayoutData parseDungeon(
            String layoutName,
            short layoutID,
            ArpgObjectStruct arpg,
            float weight,
            int radiusBlocks,
            int minGroundHeightBlocks,
            int maxGroundHeightBlocks,
            int maxSlopeBlocks) {

        ArpgObjectStruct dungeonArpg = ArpgUtility.validateObject(arpg, "dungeon");
        LayoutDungeonStruct dungeon = new LayoutDungeonStruct(
                ArpgUtility.validateString(dungeonArpg, "start"),
                ArpgUtility.validateString(dungeonArpg, "fill"),
                ArpgUtility.getString(dungeonArpg, "end", ""),
                ArpgUtility.getString(dungeonArpg, "cap", ""),
                parseRange(dungeonArpg, "pieces", layoutName),
                ArpgUtility.getFloat(dungeonArpg, "branch_chance", WorldSetting.DEFAULT_DUNGEON_BRANCH_CHANCE));

        if (weight < 0f || radiusBlocks <= 0)
            throw fail(layoutName, "needs a weight of at least 0 and a radius greater than 0.");

        if (dungeon.getStartRole().isEmpty() || dungeon.getPieceRole().isEmpty())
            throw fail(layoutName, "must name the \"start\" and \"fill\" roles its pieces are drawn for.");

        if (dungeon.getBranchChance() < 0f || dungeon.getBranchChance() > 1f)
            throw fail(layoutName, "dungeon \"branch_chance\" must be from 0 to 1.");

        if (radiusBlocks > WorldSetting.SETTLEMENT_MAX_REACH_BLOCKS)
            throw fail(layoutName, "reaches " + radiusBlocks + " blocks from its start — no layout may reach past "
                    + WorldSetting.SETTLEMENT_MAX_REACH_BLOCKS + ".");

        LayoutRangeStruct none = new LayoutRangeStruct(0, 0);

        return new LayoutData(
                layoutName,
                layoutID,
                RegistryUtility.toNameSeed(layoutName),
                ArpgUtility.getString(arpg, "display_name", layoutName),
                LayoutKind.DUNGEON,
                weight,
                radiusBlocks,
                minGroundHeightBlocks,
                maxGroundHeightBlocks,
                maxSlopeBlocks,
                "",
                none,
                none,
                none,
                none,
                0f,
                0,
                0,
                "",
                new ObjectArrayList<>(),
                none,
                0,
                WorldSetting.DEFAULT_SETTLEMENT_TOWER_SPACING_BLOCKS,
                none,
                none,
                0f,
                LayoutRoadKind.PATH,
                dungeon,
                radiusBlocks);
    }

    // Roles \\

    private static ObjectArrayList<LayoutRoleStruct> parseRoles(ArpgObjectStruct lotsArpg, String layoutName) {

        ObjectArrayList<LayoutRoleStruct> roles = new ObjectArrayList<>();

        if (!ArpgUtility.hasArray(lotsArpg, "roles"))
            return roles;

        ArpgArrayStruct rolesArpg = lotsArpg.getAsArray("roles");

        for (int i = 0; i < rolesArpg.size(); i++) {

            ArpgObjectStruct roleArpg = rolesArpg.get(i).getAsObject();

            roles.add(new LayoutRoleStruct(
                    ArpgUtility.validateString(roleArpg, "role"),
                    parseRange(roleArpg, "count", layoutName)));
        }

        return roles;
    }

    // Ranges \\

    private static LayoutRangeStruct parseRange(ArpgObjectStruct arpg, String key, String layoutName) {

        ArpgArrayStruct rangeArpg = ArpgUtility.validateArray(arpg, key, 2);
        int min = rangeArpg.get(0).getAsInt();
        int max = rangeArpg.get(1).getAsInt();

        if (min < 0 || max < min)
            throw fail(layoutName, "\"" + key + "\" [" + min + ", " + max
                    + "] — a range runs from at least 0 up to no less than its least.");

        return new LayoutRangeStruct(min, max);
    }

    // A range that is none at all when it is not given
    private static LayoutRangeStruct parseOptionalRange(ArpgObjectStruct arpg, String key, String layoutName) {
        return ArpgUtility.hasArray(arpg, key) ? parseRange(arpg, key, layoutName) : new LayoutRangeStruct(0, 0);
    }

    // An optional group, read as empty so every field in it falls back to its default
    private static ArpgObjectStruct resolveGroup(ArpgObjectStruct arpg, String key) {
        return ArpgUtility.hasObject(arpg, key) ? arpg.getAsObject(key) : new ArpgObjectStruct();
    }

    // Validation \\

    private static void validate(
            String layoutName,
            float weight,
            int radiusBlocks,
            LayoutRangeStruct spokes,
            int maxLots,
            int wallRadiusBlocks,
            int towerSpacingBlocks,
            LayoutRangeStruct spokeLengthBlocks,
            float outpostChance,
            int reachBlocks) {

        if (weight < 0f || radiusBlocks <= 0 || maxLots < 0)
            throw fail(layoutName, "needs a weight and lot limit of at least 0 and a radius greater than 0.");

        if (spokes.getMin() < 1)
            throw fail(layoutName, "must lay at least one street from its ring.");

        if (wallRadiusBlocks > 0 && (wallRadiusBlocks >= spokeLengthBlocks.getMin() || towerSpacingBlocks < 1))
            throw fail(layoutName, "wall radius " + wallRadiusBlocks
                    + " must stay inside its shortest street (" + spokeLengthBlocks.getMin()
                    + ") so every street passes out through a gate, with towers at least 1 block apart.");

        if (outpostChance < 0f || outpostChance > 1f)
            throw fail(layoutName, "outpost \"chance\" must be from 0 to 1.");

        if (reachBlocks > WorldSetting.SETTLEMENT_MAX_REACH_BLOCKS)
            throw fail(layoutName, "reaches " + reachBlocks
                    + " blocks from its centre through its ring, streets, lanes and trails — no layout may "
                    + "reach past " + WorldSetting.SETTLEMENT_MAX_REACH_BLOCKS + ".");
    }

    private static InternalException fail(String layoutName, String message) {
        return new InternalException("Layout \"" + layoutName + "\" " + message);
    }
}

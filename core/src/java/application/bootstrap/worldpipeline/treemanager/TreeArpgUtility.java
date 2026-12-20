package application.bootstrap.worldpipeline.treemanager;

import java.util.Arrays;
import java.util.function.ToIntFunction;

import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeBranchStruct;
import application.bootstrap.worldpipeline.tree.TreeData;
import application.bootstrap.worldpipeline.tree.TreeForm;
import application.bootstrap.worldpipeline.tree.TreeGrowthStruct;
import application.bootstrap.worldpipeline.tree.TreeLeafStruct;
import application.bootstrap.worldpipeline.tree.TreeLogStruct;
import application.bootstrap.worldpipeline.tree.TreeTrunkStruct;
import application.bootstrap.worldpipeline.tree.TreeWoodStruct;
import engine.graphics.color.PackedColorUtility;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class TreeArpgUtility extends EngineUtility {

    /*
     * The single definition of the tree species format: display name, form,
     * and the optional trunk, branches, leaves, wood and growth objects, every
     * field falling back to its EngineSetting default. Names the species
     * points at — textures with their average colors, its tool type, its log
     * and seed items — are resolved through the functions the caller hands in,
     * so the parsed species is complete and every lookup happens once, at
     * load. A malformed field throws a catchable InternalException naming the
     * species, so TreeBuilder fails the boot on it while a live rebuild from
     * the editor reports it and keeps the species it already had.
     */

    // Parse \\

    static TreeData parse(
            String treeName,
            short treeID,
            ArpgObjectStruct treeArpg,
            ToIntFunction<String> resolveTextureTile,
            ToIntFunction<String> resolveTextureColor,
            ToIntFunction<String> resolveToolTypeID,
            ToIntFunction<String> resolveItemID) {

        String displayName = parseDisplayName(treeArpg, treeName);
        int lodSeed = parseLodSeed(treeArpg, treeName);
        TreeForm form = parseForm(treeArpg, treeName);
        TreeTrunkStruct treeTrunkStruct = parseTrunk(objectOrEmpty(treeArpg, WorldSetting.TREE_KEY_TRUNK), treeName);
        TreeBranchStruct branchesTreeBranchStruct =
                parseBranches(objectOrEmpty(treeArpg, WorldSetting.TREE_KEY_BRANCHES), treeName);
        TreeLeafStruct leavesTreeLeafStruct =
                parseLeaves(objectOrEmpty(treeArpg, WorldSetting.TREE_KEY_LEAVES), treeName);
        TreeWoodStruct treeWoodStruct = parseWood(objectOrEmpty(treeArpg, WorldSetting.TREE_KEY_WOOD), treeName,
                resolveToolTypeID, resolveItemID);
        TreeGrowthStruct treeGrowthStruct =
                parseGrowth(objectOrEmpty(treeArpg, WorldSetting.TREE_KEY_GROWTH), treeName, resolveItemID);

        return new TreeData(
                treeName, displayName, treeID, RegistryUtility.toNameSeed(treeName), lodSeed,
                form, treeTrunkStruct, branchesTreeBranchStruct, leavesTreeLeafStruct, treeWoodStruct, treeGrowthStruct,
                computeReach(form, treeTrunkStruct, branchesTreeBranchStruct, leavesTreeLeafStruct),
                computeHeightReach(treeTrunkStruct, leavesTreeLeafStruct),
                resolvePartTiles(treeWoodStruct, leavesTreeLeafStruct, resolveTextureTile),
                resolvePartColors(treeWoodStruct, leavesTreeLeafStruct),
                resolvePartAlbedos(treeWoodStruct, leavesTreeLeafStruct, resolveTextureColor),
                resolvePartOpaque(),
                resolvePartSway());
    }

    // Identity \\

    private static String parseDisplayName(ArpgObjectStruct treeArpg, String treeName) {

        String displayName = ArpgUtility.getString(treeArpg, WorldSetting.TREE_KEY_DISPLAY_NAME, "").trim();

        if (displayName.isEmpty())
            return treeName.substring(treeName.lastIndexOf('/') + 1);

        return displayName;
    }

    private static int parseLodSeed(ArpgObjectStruct treeArpg, String treeName) {

        int lodSeed = ArpgUtility.getInt(treeArpg, WorldSetting.TREE_KEY_LOD_SEED, WorldSetting.TREE_DEFAULT_LOD_SEED);

        if (lodSeed < 0 || lodSeed > WorldSetting.TREE_MAX_LOD_SEED)
            throw new InternalException("Tree \"" + treeName + "\" \"lod_seed\" must lie between 0 and "
                    + WorldSetting.TREE_MAX_LOD_SEED + ".");

        return lodSeed;
    }

    private static TreeForm parseForm(ArpgObjectStruct treeArpg, String treeName) {

        String raw = ArpgUtility.getString(treeArpg, WorldSetting.TREE_KEY_FORM, WorldSetting.TREE_DEFAULT_FORM);

        for (TreeForm form : TreeForm.values())
            if (form.name().equalsIgnoreCase(raw))
                return form;

        throw new InternalException("Tree \"" + treeName + "\" has unknown \"form\" \"" + raw + "\".");
    }

    // Trunk \\

    private static TreeTrunkStruct parseTrunk(ArpgObjectStruct trunkArpg, String treeName) {

        float[] height = parseRange(
                trunkArpg, WorldSetting.TREE_KEY_HEIGHT_BLOCKS,
                WorldSetting.TREE_DEFAULT_MIN_HEIGHT_BLOCKS, WorldSetting.TREE_DEFAULT_MAX_HEIGHT_BLOCKS,
                treeName, WorldSetting.TREE_KEY_TRUNK);

        float radiusBlocks = ArpgUtility.getFloat(
                trunkArpg, WorldSetting.TREE_KEY_RADIUS_BLOCKS, WorldSetting.TREE_DEFAULT_TRUNK_RADIUS_BLOCKS);
        float taper =
                ArpgUtility.getFloat(trunkArpg, WorldSetting.TREE_KEY_TAPER, WorldSetting.TREE_DEFAULT_TRUNK_TAPER);
        float flare =
                ArpgUtility.getFloat(trunkArpg, WorldSetting.TREE_KEY_FLARE, WorldSetting.TREE_DEFAULT_TRUNK_FLARE);
        float leader =
                ArpgUtility.getFloat(trunkArpg, WorldSetting.TREE_KEY_LEADER, WorldSetting.TREE_DEFAULT_TRUNK_LEADER);
        float leanDegrees = ArpgUtility.getFloat(
                trunkArpg, WorldSetting.TREE_KEY_LEAN_DEGREES, WorldSetting.TREE_DEFAULT_TRUNK_LEAN_DEGREES);
        float wobble =
                ArpgUtility.getFloat(trunkArpg, WorldSetting.TREE_KEY_WOBBLE, WorldSetting.TREE_DEFAULT_TRUNK_WOBBLE);
        int stems = ArpgUtility.getInt(trunkArpg, WorldSetting.TREE_KEY_STEMS, WorldSetting.TREE_DEFAULT_TRUNK_STEMS);
        float stemSpreadBlocks = ArpgUtility.getFloat(
                trunkArpg, WorldSetting.TREE_KEY_STEM_SPREAD_BLOCKS,
                WorldSetting.TREE_DEFAULT_TRUNK_STEM_SPREAD_BLOCKS);

        if (height[0] <= 0f || height[1] > WorldSetting.TREE_MAX_HEIGHT_BLOCKS)
            throw new InternalException("Tree \"" + treeName + "\" \"trunk\" \"height_blocks\" must lie between 0 and "
                    + WorldSetting.TREE_MAX_HEIGHT_BLOCKS + " blocks.");

        if (radiusBlocks <= 0f || radiusBlocks > WorldSetting.TREE_MAX_TRUNK_RADIUS_BLOCKS)
            throw new InternalException("Tree \"" + treeName + "\" \"trunk\" \"radius_blocks\" must lie between 0 and "
                    + WorldSetting.TREE_MAX_TRUNK_RADIUS_BLOCKS + " blocks.");

        requireUnit(taper, treeName, WorldSetting.TREE_KEY_TRUNK, WorldSetting.TREE_KEY_TAPER);
        requireUnit(leader, treeName, WorldSetting.TREE_KEY_TRUNK, WorldSetting.TREE_KEY_LEADER);

        if (flare < 0f)
            throw new InternalException("Tree \"" + treeName + "\" \"trunk\" \"flare\" must not be negative.");

        if (wobble < 0f)
            throw new InternalException("Tree \"" + treeName + "\" \"trunk\" \"wobble\" must not be negative.");

        if (stems < 1 || stems > WorldSetting.TREE_MAX_STEMS)
            throw new InternalException("Tree \"" + treeName + "\" \"trunk\" \"stems\" must lie between 1 and "
                    + WorldSetting.TREE_MAX_STEMS + ".");

        if (stemSpreadBlocks < 0f)
            throw new InternalException("Tree \"" + treeName
                    + "\" \"trunk\" \"stem_spread_blocks\" must not be negative.");

        return new TreeTrunkStruct(
                height[0], height[1], radiusBlocks, taper, flare, leader,
                leanDegrees, wobble, stems, stemSpreadBlocks);
    }

    // Branches \\

    private static TreeBranchStruct parseBranches(ArpgObjectStruct branchArpg, String treeName) {

        float crownStart = ArpgUtility.getFloat(
                branchArpg, WorldSetting.TREE_KEY_CROWN_START, WorldSetting.TREE_DEFAULT_CROWN_START);
        float[] count = parseRange(
                branchArpg, WorldSetting.TREE_KEY_COUNT,
                WorldSetting.TREE_DEFAULT_MIN_BRANCH_COUNT, WorldSetting.TREE_DEFAULT_MAX_BRANCH_COUNT,
                treeName, WorldSetting.TREE_KEY_BRANCHES);
        float angleDegrees = ArpgUtility.getFloat(
                branchArpg, WorldSetting.TREE_KEY_ANGLE_DEGREES, WorldSetting.TREE_DEFAULT_BRANCH_ANGLE_DEGREES);
        float length =
                ArpgUtility.getFloat(branchArpg, WorldSetting.TREE_KEY_LENGTH, WorldSetting.TREE_DEFAULT_BRANCH_LENGTH);
        int levels =
                ArpgUtility.getInt(branchArpg, WorldSetting.TREE_KEY_LEVELS, WorldSetting.TREE_DEFAULT_BRANCH_LEVELS);
        int children = ArpgUtility.getInt(branchArpg, WorldSetting.TREE_KEY_CHILDREN,
                WorldSetting.TREE_DEFAULT_BRANCH_CHILDREN);
        float childLength = ArpgUtility.getFloat(
                branchArpg, WorldSetting.TREE_KEY_CHILD_LENGTH, WorldSetting.TREE_DEFAULT_BRANCH_CHILD_LENGTH);
        float childAngleDegrees = ArpgUtility.getFloat(
                branchArpg, WorldSetting.TREE_KEY_CHILD_ANGLE_DEGREES,
                WorldSetting.TREE_DEFAULT_BRANCH_CHILD_ANGLE_DEGREES);
        float radiusRatio = ArpgUtility.getFloat(
                branchArpg, WorldSetting.TREE_KEY_RADIUS_RATIO, WorldSetting.TREE_DEFAULT_BRANCH_RADIUS_RATIO);
        float gravity = ArpgUtility.getFloat(branchArpg, WorldSetting.TREE_KEY_GRAVITY,
                WorldSetting.TREE_DEFAULT_BRANCH_GRAVITY);
        float twistDegrees = ArpgUtility.getFloat(
                branchArpg, WorldSetting.TREE_KEY_TWIST_DEGREES, WorldSetting.TREE_DEFAULT_BRANCH_TWIST_DEGREES);
        int segments = ArpgUtility.getInt(branchArpg, WorldSetting.TREE_KEY_SEGMENTS,
                WorldSetting.TREE_DEFAULT_BRANCH_SEGMENTS);

        requireUnit(crownStart, treeName, WorldSetting.TREE_KEY_BRANCHES, WorldSetting.TREE_KEY_CROWN_START);
        requireUnit(childLength, treeName, WorldSetting.TREE_KEY_BRANCHES, WorldSetting.TREE_KEY_CHILD_LENGTH);
        requireUnit(radiusRatio, treeName, WorldSetting.TREE_KEY_BRANCHES, WorldSetting.TREE_KEY_RADIUS_RATIO);

        if (count[0] < 0f || count[1] > WorldSetting.TREE_MAX_BRANCH_COUNT)
            throw new InternalException("Tree \"" + treeName + "\" \"branches\" \"count\" must lie between 0 and "
                    + WorldSetting.TREE_MAX_BRANCH_COUNT + ".");

        if (length < 0f)
            throw new InternalException("Tree \"" + treeName + "\" \"branches\" \"length\" must not be negative.");

        if (levels < 0 || levels > WorldSetting.TREE_MAX_BRANCH_LEVELS)
            throw new InternalException("Tree \"" + treeName + "\" \"branches\" \"levels\" must lie between 0 and "
                    + WorldSetting.TREE_MAX_BRANCH_LEVELS + ".");

        if (children < 0 || children > WorldSetting.TREE_MAX_BRANCH_CHILDREN)
            throw new InternalException("Tree \"" + treeName + "\" \"branches\" \"children\" must lie between 0 and "
                    + WorldSetting.TREE_MAX_BRANCH_CHILDREN + ".");

        if (segments < 1 || segments > WorldSetting.TREE_MAX_BRANCH_SEGMENTS)
            throw new InternalException("Tree \"" + treeName + "\" \"branches\" \"segments\" must lie between 1 and "
                    + WorldSetting.TREE_MAX_BRANCH_SEGMENTS + ".");

        return new TreeBranchStruct(
                crownStart, (int) count[0], (int) count[1], angleDegrees, length, levels, children,
                childLength, childAngleDegrees, radiusRatio, gravity, twistDegrees, segments);
    }

    // Leaves \\

    private static TreeLeafStruct parseLeaves(ArpgObjectStruct leafArpg, String treeName) {

        float radiusBlocks = ArpgUtility.getFloat(
                leafArpg, WorldSetting.TREE_KEY_RADIUS_BLOCKS, WorldSetting.TREE_DEFAULT_LEAF_RADIUS_BLOCKS);
        float squash =
                ArpgUtility.getFloat(leafArpg, WorldSetting.TREE_KEY_SQUASH, WorldSetting.TREE_DEFAULT_LEAF_SQUASH);
        float density =
                ArpgUtility.getFloat(leafArpg, WorldSetting.TREE_KEY_DENSITY, WorldSetting.TREE_DEFAULT_LEAF_DENSITY);
        String textureName = ArpgUtility.getString(
                leafArpg, WorldSetting.TREE_KEY_TEXTURE, WorldSetting.TREE_DEFAULT_LEAF_TEXTURE);
        int color = parseColor(leafArpg, WorldSetting.TREE_KEY_COLOR, WorldSetting.TREE_DEFAULT_LEAF_COLOR, treeName);
        String accentTextureName = ArpgUtility.getString(leafArpg, WorldSetting.TREE_KEY_ACCENT_TEXTURE, "").trim();

        if (accentTextureName.isEmpty())
            accentTextureName = textureName;

        int accentColor = parseColor(leafArpg, WorldSetting.TREE_KEY_ACCENT_COLOR, WorldSetting.TREE_DEFAULT_LEAF_COLOR,
                treeName);
        float accentChance = ArpgUtility.getFloat(leafArpg, WorldSetting.TREE_KEY_ACCENT_CHANCE,
                WorldSetting.TREE_DEFAULT_ACCENT_CHANCE);
        float hangBlocks = ArpgUtility.getFloat(leafArpg, WorldSetting.TREE_KEY_HANG_BLOCKS,
                WorldSetting.TREE_DEFAULT_HANG_BLOCKS);

        if (radiusBlocks < 0f)
            throw new InternalException("Tree \"" + treeName + "\" \"leaves\" \"radius_blocks\" must not be negative.");

        if (squash <= 0f)
            throw new InternalException("Tree \"" + treeName + "\" \"leaves\" \"squash\" must be greater than 0.");

        requireUnit(density, treeName, WorldSetting.TREE_KEY_LEAVES, WorldSetting.TREE_KEY_DENSITY);
        requireUnit(accentChance, treeName, WorldSetting.TREE_KEY_LEAVES, WorldSetting.TREE_KEY_ACCENT_CHANCE);

        if (hangBlocks < 0f)
            throw new InternalException("Tree \"" + treeName + "\" \"leaves\" \"hang_blocks\" must not be negative.");

        return new TreeLeafStruct(
                radiusBlocks, squash, density, textureName, color,
                accentTextureName, accentColor, accentChance, hangBlocks);
    }

    // Wood \\

    private static TreeWoodStruct parseWood(
            ArpgObjectStruct woodArpg,
            String treeName,
            ToIntFunction<String> resolveToolTypeID,
            ToIntFunction<String> resolveItemID) {

        String barkTextureName = ArpgUtility.getString(
                woodArpg, WorldSetting.TREE_KEY_BARK_TEXTURE, WorldSetting.TREE_DEFAULT_BARK_TEXTURE);
        String woodTextureName = ArpgUtility.getString(
                woodArpg, WorldSetting.TREE_KEY_WOOD_TEXTURE, WorldSetting.TREE_DEFAULT_WOOD_TEXTURE);
        int barkColor =
                parseColor(woodArpg, WorldSetting.TREE_KEY_BARK_COLOR, WorldSetting.TREE_DEFAULT_BARK_COLOR, treeName);
        int barkSubVoxels = ArpgUtility.getInt(
                woodArpg, WorldSetting.TREE_KEY_BARK_SUB_VOXELS, WorldSetting.TREE_DEFAULT_BARK_SUB_VOXELS);
        String toolTypeName =
                ArpgUtility.getString(woodArpg, WorldSetting.TREE_KEY_TOOL, WorldSetting.TREE_DEFAULT_TOOL);
        int toolTier = ArpgUtility.getInt(woodArpg, WorldSetting.TREE_KEY_TOOL_TIER, ItemSetting.DEFAULT_TOOL_TIER);

        if (barkSubVoxels < 1)
            throw new InternalException("Tree \"" + treeName + "\" \"wood\" \"bark_sub_voxels\" must be at least 1.");

        if (toolTier < 0)
            throw new InternalException("Tree \"" + treeName + "\" \"wood\" \"tool_tier\" must not be negative.");

        short toolTypeID = (short) resolveToolTypeID.applyAsInt(toolTypeName);
        ObjectArrayList<TreeLogStruct> logs = parseLogs(woodArpg, treeName, resolveItemID);

        return new TreeWoodStruct(
                barkTextureName, woodTextureName, barkColor, barkSubVoxels,
                toolTypeName, toolTypeID, toolTier, logs);
    }

    private static ObjectArrayList<TreeLogStruct> parseLogs(
            ArpgObjectStruct woodArpg,
            String treeName,
            ToIntFunction<String> resolveItemID) {

        ObjectArrayList<TreeLogStruct> logs = new ObjectArrayList<>();

        if (!ArpgUtility.hasArray(woodArpg, WorldSetting.TREE_KEY_LOGS))
            return logs;

        if (woodArpg.getAsArray(WorldSetting.TREE_KEY_LOGS).size() > WorldSetting.TREE_MAX_LOG_KINDS)
            throw new InternalException("Tree \"" + treeName + "\" \"wood\" \"logs\" may list no more than "
                    + WorldSetting.TREE_MAX_LOG_KINDS
                    + " kinds of log.");

        for (ArpgElementStruct element : woodArpg.getAsArray(WorldSetting.TREE_KEY_LOGS)) {

            ArpgObjectStruct logArpg = element.getAsObject();
            String itemName = requireString(logArpg, WorldSetting.TREE_KEY_ITEM, treeName, "wood\" \"logs");
            int minRadiusSubVoxels = ArpgUtility.getInt(logArpg, WorldSetting.TREE_KEY_MIN_RADIUS_SUB_VOXELS, 0);
            float lengthBlocks = ArpgUtility.getFloat(
                    logArpg, WorldSetting.TREE_KEY_LENGTH_BLOCKS, WorldSetting.TREE_DEFAULT_LOG_LENGTH_BLOCKS);

            if (minRadiusSubVoxels < 0)
                throw new InternalException("Tree \"" + treeName + "\" log \"" + itemName
                        + "\" has a negative \"min_radius_sub_voxels\".");

            if (lengthBlocks <= 0f)
                throw new InternalException("Tree \"" + treeName + "\" log \"" + itemName
                        + "\" must have a \"length_blocks\" greater than 0.");

            logs.add(new TreeLogStruct(
                    itemName, resolveItemID.applyAsInt(itemName), minRadiusSubVoxels, lengthBlocks));
        }

        logs.sort((first, second) -> Integer.compare(
                second.getMinRadiusSubVoxels(), first.getMinRadiusSubVoxels()));

        return logs;
    }

    // Growth \\

    private static TreeGrowthStruct parseGrowth(
            ArpgObjectStruct growthArpg,
            String treeName,
            ToIntFunction<String> resolveItemID) {

        float days =
                ArpgUtility.getFloat(growthArpg, WorldSetting.TREE_KEY_DAYS, WorldSetting.TREE_DEFAULT_GROWTH_DAYS);
        float[] wildAge = parseRange(
                growthArpg, WorldSetting.TREE_KEY_WILD_AGE,
                WorldSetting.TREE_DEFAULT_WILD_MIN_AGE, WorldSetting.TREE_DEFAULT_WILD_MAX_AGE,
                treeName, WorldSetting.TREE_KEY_GROWTH);
        String seedItemName = ArpgUtility.getString(growthArpg, WorldSetting.TREE_KEY_SEED, "");
        float seedChance = ArpgUtility.getFloat(growthArpg, WorldSetting.TREE_KEY_SEED_CHANCE,
                WorldSetting.TREE_DEFAULT_SEED_CHANCE);

        if (days <= 0f)
            throw new InternalException("Tree \"" + treeName + "\" \"growth\" \"days\" must be greater than 0.");

        requireUnit(wildAge[0], treeName, WorldSetting.TREE_KEY_GROWTH, WorldSetting.TREE_KEY_WILD_AGE);
        requireUnit(wildAge[1], treeName, WorldSetting.TREE_KEY_GROWTH, WorldSetting.TREE_KEY_WILD_AGE);
        requireUnit(seedChance, treeName, WorldSetting.TREE_KEY_GROWTH, WorldSetting.TREE_KEY_SEED_CHANCE);

        int seedItemID = seedItemName.isEmpty()
                ? EngineSetting.REGISTRY_RESERVED_ID
                : resolveItemID.applyAsInt(seedItemName);

        return new TreeGrowthStruct(days, wildAge[0], wildAge[1], seedItemName, seedItemID, seedChance);
    }

    // Reach \\

    private static float computeReach(
            TreeForm form,
            TreeTrunkStruct treeTrunkStruct,
            TreeBranchStruct branchesTreeBranchStruct,
            TreeLeafStruct leavesTreeLeafStruct) {

        float height = treeTrunkStruct.getMaxHeightBlocks();
        float limb = height * branchesTreeBranchStruct.getLength();
        float chain = limb;
        float twig = limb;

        if (form != TreeForm.PALM)
            for (int level = 1; level <= branchesTreeBranchStruct.getLevels(); level++) {
                twig *= branchesTreeBranchStruct.getChildLength();
                chain += twig;
            }

        float lean = height * (float) Math.sin(Math.toRadians(Math.abs(treeTrunkStruct.getLeanDegrees())))
                + height * treeTrunkStruct.getWobble();

        return lean + treeTrunkStruct.getStemSpreadBlocks()
                + treeTrunkStruct.getRadiusBlocks() * (1f + treeTrunkStruct.getFlare())
                + chain + leavesTreeLeafStruct.getRadiusBlocks() + WorldSetting.TREE_REACH_MARGIN_BLOCKS;
    }

    private static float computeHeightReach(TreeTrunkStruct treeTrunkStruct, TreeLeafStruct leavesTreeLeafStruct) {
        return treeTrunkStruct.getMaxHeightBlocks() + leavesTreeLeafStruct.getRadiusBlocks()
                + WorldSetting.TREE_REACH_MARGIN_BLOCKS;
    }

    // Parts \\

    private static int[] resolvePartTiles(
            TreeWoodStruct treeWoodStruct,
            TreeLeafStruct leavesTreeLeafStruct,
            ToIntFunction<String> resolveTextureTile) {

        int[] tiles = new int[WorldSetting.TREE_PART_COUNT];

        tiles[WorldSetting.TREE_PART_BARK] = resolveTextureTile.applyAsInt(treeWoodStruct.getBarkTextureName());
        tiles[WorldSetting.TREE_PART_WOOD] = resolveTextureTile.applyAsInt(treeWoodStruct.getWoodTextureName());
        tiles[WorldSetting.TREE_PART_LEAF] = resolveTextureTile.applyAsInt(leavesTreeLeafStruct.getTextureName());
        tiles[WorldSetting.TREE_PART_ACCENT] =
                resolveTextureTile.applyAsInt(leavesTreeLeafStruct.getAccentTextureName());

        return tiles;
    }

    private static int[] resolvePartColors(TreeWoodStruct treeWoodStruct, TreeLeafStruct leavesTreeLeafStruct) {

        int[] colors = new int[WorldSetting.TREE_PART_COUNT];

        colors[WorldSetting.TREE_PART_BARK] = treeWoodStruct.getBarkColor();
        colors[WorldSetting.TREE_PART_WOOD] = EngineSetting.PACKED_COLOR_WHITE;
        colors[WorldSetting.TREE_PART_LEAF] = leavesTreeLeafStruct.getColor();
        colors[WorldSetting.TREE_PART_ACCENT] = leavesTreeLeafStruct.getAccentColor();

        return colors;
    }

    private static int[] resolvePartAlbedos(
            TreeWoodStruct treeWoodStruct,
            TreeLeafStruct leavesTreeLeafStruct,
            ToIntFunction<String> resolveTextureColor) {

        int[] colors = resolvePartColors(treeWoodStruct, leavesTreeLeafStruct);
        int[] albedos = new int[WorldSetting.TREE_PART_COUNT];

        albedos[WorldSetting.TREE_PART_BARK] = PackedColorUtility.multiply(
                resolveTextureColor.applyAsInt(treeWoodStruct.getBarkTextureName()),
                colors[WorldSetting.TREE_PART_BARK]);
        albedos[WorldSetting.TREE_PART_WOOD] = PackedColorUtility.multiply(
                resolveTextureColor.applyAsInt(treeWoodStruct.getWoodTextureName()),
                colors[WorldSetting.TREE_PART_WOOD]);
        albedos[WorldSetting.TREE_PART_LEAF] = PackedColorUtility.multiply(
                resolveTextureColor.applyAsInt(leavesTreeLeafStruct.getTextureName()),
                colors[WorldSetting.TREE_PART_LEAF]);
        albedos[WorldSetting.TREE_PART_ACCENT] = PackedColorUtility.multiply(
                resolveTextureColor.applyAsInt(leavesTreeLeafStruct.getAccentTextureName()),
                colors[WorldSetting.TREE_PART_ACCENT]);

        return albedos;
    }

    private static boolean[] resolvePartOpaque() {

        boolean[] opaque = new boolean[WorldSetting.TREE_PART_COUNT];

        Arrays.fill(opaque, true);

        return opaque;
    }

    private static boolean[] resolvePartSway() {

        boolean[] sway = new boolean[WorldSetting.TREE_PART_COUNT];

        sway[WorldSetting.TREE_PART_LEAF] = true;
        sway[WorldSetting.TREE_PART_ACCENT] = true;

        return sway;
    }

    // Values \\

    private static ArpgObjectStruct objectOrEmpty(ArpgObjectStruct arpg, String key) {
        return ArpgUtility.hasObject(arpg, key) ? arpg.getAsObject(key) : new ArpgObjectStruct();
    }

    private static float[] parseRange(
            ArpgObjectStruct arpg,
            String key,
            float defaultMin,
            float defaultMax,
            String treeName,
            String group) {

        if (!arpg.has(key))
            return new float[] { defaultMin, defaultMax };

        if (ArpgUtility.hasNumber(arpg, key)) {
            float value = arpg.get(key).getAsFloat();
            return new float[] { value, value };
        }

        ArpgArrayStruct range = arpg.getAsArray(key);

        if (range.size() != EngineSetting.RANGE_ENDS)
            throw new InternalException("Tree \"" + treeName + "\" \"" + group + "\" \"" + key
                    + "\" must be one number or a [min, max] pair.");

        float min = range.get(0).getAsFloat();
        float max = range.get(1).getAsFloat();

        if (min > max)
            throw new InternalException("Tree \"" + treeName + "\" \"" + group + "\" \"" + key
                    + "\" has its minimum above its maximum.");

        return new float[] { min, max };
    }

    private static int parseColor(ArpgObjectStruct arpg, String key, String fallback, String treeName) {

        String raw = ArpgUtility.getString(arpg, key, fallback);

        if (!PackedColorUtility.isHexColor(raw))
            throw new InternalException("Tree \"" + treeName + "\" has invalid \"" + key + "\" \"" + raw
                    + "\" — expected \"#RRGGBB\".");

        return PackedColorUtility.parseHexColor(raw);
    }

    private static String requireString(ArpgObjectStruct arpg, String key, String treeName, String field) {

        if (!ArpgUtility.hasString(arpg, key))
            throw new InternalException("Tree \"" + treeName + "\" has an entry in \"" + field + "\" without a \"" + key
                    + "\".");

        return arpg.get(key).getAsString();
    }

    private static void requireUnit(float value, String treeName, String group, String key) {
        if (value < 0f || value > 1f)
            throw new InternalException("Tree \"" + treeName + "\" \"" + group + "\" \"" + key
                    + "\" must lie between 0 and 1.");
    }
}

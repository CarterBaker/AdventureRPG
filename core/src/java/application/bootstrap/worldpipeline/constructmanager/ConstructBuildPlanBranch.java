package application.bootstrap.worldpipeline.constructmanager;

import java.util.Arrays;

import application.bootstrap.craftingpipeline.buildmaterial.BuildMaterialHandle;
import application.bootstrap.craftingpipeline.buildmaterialmanager.BuildMaterialManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.possessionmanager.PossessionManager;
import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.construct.ConstructBuildPlanStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructPartStruct;
import application.bootstrap.worldpipeline.construct.ConstructStagesHandle;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ConstructBuildPlanBranch extends BranchPackage {

    /*
     * Cuts a structure into the courses it is built in, for ConstructBuildManager, which lets one thread at it at a
     * time. Its blocks are sorted by stage, height and material and taken so many to a course, more in a great
     * building than in a hut; each piece of furniture is a course of its own, made of timber to a share of the weight
     * of the lightest thing that may stand there. A block cut to part of its cell takes that part of the material.
     */

    // Internal
    private BlockManager blockManager;
    private BuildMaterialManager buildMaterialManager;
    private FurnishingManager furnishingManager;
    private NpcManager npcManager;
    private PossessionManager possessionManager;

    // Courses
    private IntArrayList courseStages;
    private ObjectArrayList<BuildMaterialHandle> courseMaterials;
    private FloatArrayList courseKilograms;
    private LongArrayList sortedBlocks;

    // Internal \\

    @Override
    protected void create() {

        // Courses
        this.courseStages = new IntArrayList();
        this.courseMaterials = new ObjectArrayList<>();
        this.courseKilograms = new FloatArrayList();
        this.sortedBlocks = new LongArrayList();
    }

    @Override
    protected void get() {

        // Internal
        this.blockManager = get(BlockManager.class);
        this.buildMaterialManager = get(BuildMaterialManager.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.npcManager = get(NpcManager.class);
        this.possessionManager = get(PossessionManager.class);
    }

    // Plan \\

    ConstructBuildPlanStruct plan(
            ConstructStagesHandle constructStagesHandle,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            String title,
            long seed,
            long worldX,
            long worldZ) {

        int[] blockCourses = new int[constructHandle.getBlockIDs().length];
        int[] furnishingCourses = new int[constructHandle.getFurnishings().size()];
        ConstructPartStruct[] parts = constructHandle.getParts();
        int certainFurnishings = parts.length > 0 ? parts[0].getFirstFurnishing() : furnishingCourses.length;

        Arrays.fill(blockCourses, Integer.MAX_VALUE);
        Arrays.fill(furnishingCourses, Integer.MAX_VALUE);
        clear();
        addCourse(0, null, 0f);
        sortBlocks(constructStagesHandle, constructHandle, architectureHandle, 0,
                constructHandle.getCertainBlockCount(), blockCourses);

        for (int part = 0; part < parts.length; part++)
            if (ConstructPlacementUtility.isPartLaid(constructHandle, part, seed, worldX, worldZ))
                sortBlocks(constructStagesHandle, constructHandle, architectureHandle, parts[part].getFirstBlock(),
                        parts[part].getEndBlock(), blockCourses);

        cutBlocks(constructHandle, blockCourses);
        addFurniture(constructStagesHandle, constructHandle, 0, certainFurnishings, furnishingCourses);

        for (int part = 0; part < parts.length; part++)
            if (ConstructPlacementUtility.isPartLaid(constructHandle, part, seed, worldX, worldZ))
                addFurniture(constructStagesHandle, constructHandle, parts[part].getFirstFurnishing(),
                        parts[part].getEndFurnishing(), furnishingCourses);

        ConstructBuildPlanStruct constructBuildPlanStruct = new ConstructBuildPlanStruct(
                title,
                constructStagesHandle.getStageTitles(),
                courseStages.toIntArray(),
                courseMaterials.toArray(new BuildMaterialHandle[0]),
                courseKilograms.toFloatArray(),
                constructHandle.getBlockIDs(),
                blockCourses,
                furnishingCourses);

        clear();

        return constructBuildPlanStruct;
    }

    private void clear() {

        courseStages.clear();
        courseMaterials.clear();
        courseKilograms.clear();
        sortedBlocks.clear();
    }

    private void addCourse(int stage, BuildMaterialHandle buildMaterialHandle, float kilograms) {

        courseStages.add(stage);
        courseMaterials.add(buildMaterialHandle);
        courseKilograms.add(kilograms);
    }

    // Blocks \\

    private void sortBlocks(
            ConstructStagesHandle constructStagesHandle,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            int firstBlock,
            int endBlock,
            int[] blockCourses) {

        int[] offsetY = constructHandle.getBlockOffsetY();
        short[] blockIDs = constructHandle.getBlockIDs();
        short[] blockSlotIDs = constructHandle.getBlockSlotIDs();
        DynamicGeometryType[] blockGeometry = constructHandle.getBlockGeometry();

        for (int i = firstBlock; i < endBlock; i++) {

            if (blockGeometry[i] == DynamicGeometryType.NONE || blockGeometry[i] == DynamicGeometryType.LIQUID) {
                blockCourses[i] = 0;
                continue;
            }

            BlockHandle blockHandle = blockManager.getBlockHandleFromBlockID(
                    ConstructPlacementUtility.resolveBlockID(architectureHandle, blockSlotIDs[i], blockIDs[i]));
            long stage = constructStagesHandle.resolveStage(blockHandle.getBlockName(), offsetY[i]);
            long height = offsetY[i] - constructHandle.getMinOffsetY();
            long materialID = buildMaterialManager.getMaterialOfBlock(blockHandle).getMaterialID();

            sortedBlocks.add(stage << WorldSetting.CONSTRUCT_BUILD_STAGE_SHIFT
                    | height << WorldSetting.CONSTRUCT_BUILD_HEIGHT_SHIFT
                    | materialID << WorldSetting.CONSTRUCT_BUILD_MATERIAL_SHIFT
                    | i);
        }
    }

    private void cutBlocks(ConstructHandle constructHandle, int[] blockCourses) {

        byte[] blockMasks = constructHandle.getBlockMasks();
        int blocksPerCourse = Math.max(WorldSetting.CONSTRUCT_BUILD_COURSE_BLOCKS_MIN,
                sortedBlocks.size() / WorldSetting.CONSTRUCT_BUILD_COURSES_WANTED);
        long courseKey = WorldSetting.CONSTRUCT_BUILD_COURSE_NONE;
        int courseBlocks = 0;

        sortedBlocks.sort(null);

        for (int i = 0; i < sortedBlocks.size(); i++) {

            long sorted = sortedBlocks.getLong(i);
            long key = sorted & WorldSetting.CONSTRUCT_BUILD_COURSE_MASK;
            int block = (int) sorted;
            BuildMaterialHandle buildMaterialHandle = buildMaterialManager.getMaterialHandleFromMaterialID(
                    (short) (sorted >>> WorldSetting.CONSTRUCT_BUILD_MATERIAL_SHIFT
                            & EngineSetting.UNSIGNED_BYTE_MASK));

            if (key != courseKey || courseBlocks >= blocksPerCourse) {
                addCourse((int) (sorted >>> WorldSetting.CONSTRUCT_BUILD_STAGE_SHIFT), buildMaterialHandle, 0f);
                courseKey = key;
                courseBlocks = 0;
            }

            int course = courseStages.size() - 1;

            blockCourses[block] = course;
            courseBlocks++;
            courseKilograms.set(course, courseKilograms.getFloat(course) + buildMaterialHandle.getBlockKilograms()
                    * Integer.bitCount(blockMasks[block] & GeometrySetting.SUB_BLOCK_MASK_FULL)
                    / GeometrySetting.SUB_BLOCK_OCTANT_COUNT);
        }
    }

    // Furniture \\

    private void addFurniture(
            ConstructStagesHandle constructStagesHandle,
            ConstructHandle constructHandle,
            int firstSlot,
            int endSlot,
            int[] furnishingCourses) {

        ObjectArrayList<FurnishingSlotStruct> slots = constructHandle.getFurnishings();
        short[] keptIDs = constructHandle.hasHousehold()
                ? npcManager.getNpcHandleFromNpcID(constructHandle.getHouseholdNpcID()).getPossessionIDs()
                : EntitySetting.NPC_POSSESSIONS_NONE;

        for (int i = firstSlot; i < endSlot; i++) {

            short furnishingID = slots.get(i).getFurnishingID();

            if (possessionManager.isKept(keptIDs, furnishingID))
                continue;

            furnishingCourses[i] = courseStages.size();
            addCourse(constructStagesHandle.getFurnishingStage(), buildMaterialManager.getCommonMaterial(),
                    resolveLightest(furnishingID) * constructStagesHandle.getFurnitureShare());
        }
    }

    private float resolveLightest(short furnishingID) {

        float lightest = Float.MAX_VALUE;

        for (ItemDefinitionHandle itemDefinitionHandle
                : furnishingManager.getFurnishingHandleFromFurnishingID(furnishingID).getItems())
            lightest = Math.min(lightest, itemDefinitionHandle.getWeight());

        return lightest;
    }
}

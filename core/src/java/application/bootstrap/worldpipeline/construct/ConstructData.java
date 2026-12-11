package application.bootstrap.worldpipeline.construct;

import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import engine.root.DataPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Direction3Vector;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ConstructData extends DataPackage {

    /*
     * Persistent construct record. Blocks are parallel arrays of
     * origin-relative offsets with names already resolved to ID, orientation,
     * sub-block mask, coverage, content and geometry, so stamping is a straight
     * walk over primitives, each block also naming the architecture block
     * slot it is laid in, if any, so the architecture building it may lay a
     * block of its own there. Unlisted positions are left untouched; listed air
     * carves, and a construct that clears terrain also carves the ground
     * standing inside its footprint. The footprint grid spans the horizontal
     * bounds and holds, per column, whether any block is listed there and the
     * top solid block with the map colors distant terrain draws the column in.
     * The front names the side its entrance faces as authored, so a layout can
     * turn it to face a road. Its furnishings are the places it comes furnished
     * at and its spawns the spots NPCs live at, both measured from its origin,
     * as are its connectors, the doorways a partial construct joins others at.
     * A home names the NPC whose household lives in it, and every construct
     * keeps its floor cells, each a cell to stand in under a roof with a
     * floor below it and headroom above, from its origin, which a household
     * stands about and wanders from. An inn has rooms it lets to those who
     * left their own homes, and a commons is where those without a roof
     * gather.
     * Placement rolls are salted by the name seed, so a construct lands in the
     * same cells whatever order it loads in. Its type says how it is placed,
     * its tags the roles a layout may draw it for, at its weight among the
     * constructs sharing a tag, and a road construct holds its road and lays
     * no blocks of its own.
     */

    // Identity
    private final String constructName;
    private final short constructID;
    private final int nameSeed;

    // Kind
    private final ConstructType type;
    private final String[] tags;
    private final float weight;
    private final ConstructRoadStruct road;

    // Blocks
    private final int[] blockOffsetX;
    private final int[] blockOffsetY;
    private final int[] blockOffsetZ;
    private final short[] blockIDs;
    private final short[] blockOrientations;
    private final byte[] blockMasks;
    private final short[] blockCoverages;
    private final short[] blockContents;
    private final DynamicGeometryType[] blockGeometry;
    private final short[] blockSlotIDs;

    // Bounds
    private final int minOffsetX;
    private final int maxOffsetX;
    private final int minOffsetY;
    private final int maxOffsetY;
    private final int minOffsetZ;
    private final int maxOffsetZ;
    private final int horizontalReachBlocks;

    // Footprint — one entry per column of the horizontal bounds, x innermost
    private final boolean[] footprint;
    private final int[] footprintTopOffsetY;
    private final int[] footprintTopColors;
    private final int[] footprintSideColors;

    // Ground
    private final int yOffsetBlocks;
    private final short foundationBlockID;
    private final boolean foundation;
    private final boolean clearTerrain;

    // Orientation
    private final Direction3Vector front;

    // Furnishing
    private final ObjectArrayList<FurnishingSlotStruct> furnishings;

    // Residents
    private final ObjectArrayList<ConstructSpawnStruct> spawns;

    // Household — the NPC whose family lives in it, the reserved ID for none
    private final String householdNpcName;
    private final short householdNpcID;

    // Lodging — the rooms it lets, none for a construct that lets none, and whether those without a roof gather there
    private final int lodgingRooms;
    private final boolean commons;

    // Floor — the cells to stand in under its roof, from its origin
    private final int[] floorCellX;
    private final int[] floorCellY;
    private final int[] floorCellZ;

    // Connectors — the doorways a partial construct is joined to other pieces through
    private final ConstructConnectorStruct[] connectors;

    // Placement
    private final ConstructRulesStruct rules;
    private final ConstructFrequencyStruct frequency;
    private final ObjectArrayList<ConstructFixedPlacementStruct> fixedPlacements;

    // Constructor \\

    public ConstructData(
            String constructName,
            short constructID,
            int nameSeed,
            ConstructType type,
            String[] tags,
            float weight,
            ConstructRoadStruct road,
            int[] blockOffsetX,
            int[] blockOffsetY,
            int[] blockOffsetZ,
            short[] blockIDs,
            short[] blockOrientations,
            byte[] blockMasks,
            short[] blockCoverages,
            short[] blockContents,
            DynamicGeometryType[] blockGeometry,
            short[] blockSlotIDs,
            int minOffsetX,
            int maxOffsetX,
            int minOffsetY,
            int maxOffsetY,
            int minOffsetZ,
            int maxOffsetZ,
            int horizontalReachBlocks,
            boolean[] footprint,
            int[] footprintTopOffsetY,
            int[] footprintTopColors,
            int[] footprintSideColors,
            int yOffsetBlocks,
            short foundationBlockID,
            boolean foundation,
            boolean clearTerrain,
            Direction3Vector front,
            ObjectArrayList<FurnishingSlotStruct> furnishings,
            ObjectArrayList<ConstructSpawnStruct> spawns,
            String householdNpcName,
            short householdNpcID,
            int lodgingRooms,
            boolean commons,
            int[] floorCellX,
            int[] floorCellY,
            int[] floorCellZ,
            ConstructConnectorStruct[] connectors,
            ConstructRulesStruct rules,
            ConstructFrequencyStruct frequency,
            ObjectArrayList<ConstructFixedPlacementStruct> fixedPlacements) {

        // Identity
        this.constructName = constructName;
        this.constructID = constructID;
        this.nameSeed = nameSeed;

        // Kind
        this.type = type;
        this.tags = tags;
        this.weight = weight;
        this.road = road;

        // Blocks
        this.blockOffsetX = blockOffsetX;
        this.blockOffsetY = blockOffsetY;
        this.blockOffsetZ = blockOffsetZ;
        this.blockIDs = blockIDs;
        this.blockOrientations = blockOrientations;
        this.blockMasks = blockMasks;
        this.blockCoverages = blockCoverages;
        this.blockContents = blockContents;
        this.blockGeometry = blockGeometry;
        this.blockSlotIDs = blockSlotIDs;

        // Bounds
        this.minOffsetX = minOffsetX;
        this.maxOffsetX = maxOffsetX;
        this.minOffsetY = minOffsetY;
        this.maxOffsetY = maxOffsetY;
        this.minOffsetZ = minOffsetZ;
        this.maxOffsetZ = maxOffsetZ;
        this.horizontalReachBlocks = horizontalReachBlocks;

        // Footprint
        this.footprint = footprint;
        this.footprintTopOffsetY = footprintTopOffsetY;
        this.footprintTopColors = footprintTopColors;
        this.footprintSideColors = footprintSideColors;

        // Ground
        this.yOffsetBlocks = yOffsetBlocks;
        this.foundationBlockID = foundationBlockID;
        this.foundation = foundation;
        this.clearTerrain = clearTerrain;

        // Orientation
        this.front = front;

        // Furnishing
        this.furnishings = furnishings;

        // Residents
        this.spawns = spawns;

        // Household
        this.householdNpcName = householdNpcName;
        this.householdNpcID = householdNpcID;

        // Lodging
        this.lodgingRooms = lodgingRooms;
        this.commons = commons;

        // Floor
        this.floorCellX = floorCellX;
        this.floorCellY = floorCellY;
        this.floorCellZ = floorCellZ;

        // Connectors
        this.connectors = connectors;

        // Placement
        this.rules = rules;
        this.frequency = frequency;
        this.fixedPlacements = fixedPlacements;
    }

    // Accessible \\

    public String getConstructName() {
        return constructName;
    }

    public short getConstructID() {
        return constructID;
    }

    public int getNameSeed() {
        return nameSeed;
    }

    public ConstructType getType() {
        return type;
    }

    public String[] getTags() {
        return tags;
    }

    public float getWeight() {
        return weight;
    }

    // The road a road construct lays, null for every other type
    public ConstructRoadStruct getRoad() {
        return road;
    }

    public int getBlockCount() {
        return blockIDs.length;
    }

    public int[] getBlockOffsetX() {
        return blockOffsetX;
    }

    public int[] getBlockOffsetY() {
        return blockOffsetY;
    }

    public int[] getBlockOffsetZ() {
        return blockOffsetZ;
    }

    public short[] getBlockIDs() {
        return blockIDs;
    }

    public short[] getBlockOrientations() {
        return blockOrientations;
    }

    public byte[] getBlockMasks() {
        return blockMasks;
    }

    public short[] getBlockCoverages() {
        return blockCoverages;
    }

    public short[] getBlockContents() {
        return blockContents;
    }

    public DynamicGeometryType[] getBlockGeometry() {
        return blockGeometry;
    }

    // The block slot each block is laid in, RESERVED for a block laid as authored whatever builds it
    public short[] getBlockSlotIDs() {
        return blockSlotIDs;
    }

    public int getMinOffsetX() {
        return minOffsetX;
    }

    public int getMaxOffsetX() {
        return maxOffsetX;
    }

    public int getMinOffsetY() {
        return minOffsetY;
    }

    public int getMaxOffsetY() {
        return maxOffsetY;
    }

    public int getMinOffsetZ() {
        return minOffsetZ;
    }

    public int getMaxOffsetZ() {
        return maxOffsetZ;
    }

    public int getHorizontalReachBlocks() {
        return horizontalReachBlocks;
    }

    public boolean[] getFootprint() {
        return footprint;
    }

    public int[] getFootprintTopOffsetY() {
        return footprintTopOffsetY;
    }

    public int[] getFootprintTopColors() {
        return footprintTopColors;
    }

    public int[] getFootprintSideColors() {
        return footprintSideColors;
    }

    public int getYOffsetBlocks() {
        return yOffsetBlocks;
    }

    public short getFoundationBlockID() {
        return foundationBlockID;
    }

    public boolean hasFoundation() {
        return foundation;
    }

    public boolean isClearTerrain() {
        return clearTerrain;
    }

    public Direction3Vector getFront() {
        return front;
    }

    public ObjectArrayList<FurnishingSlotStruct> getFurnishings() {
        return furnishings;
    }

    public ObjectArrayList<ConstructSpawnStruct> getSpawns() {
        return spawns;
    }

    public String getHouseholdNpcName() {
        return householdNpcName;
    }

    public short getHouseholdNpcID() {
        return householdNpcID;
    }

    public boolean hasHousehold() {
        return householdNpcID != EngineSetting.REGISTRY_RESERVED_ID;
    }

    public int getLodgingRooms() {
        return lodgingRooms;
    }

    public boolean isCommons() {
        return commons;
    }

    // True when anyone lives at it: a household, guests of its rooms or those without a roof
    public boolean isLivedIn() {
        return hasHousehold() || lodgingRooms > 0 || commons;
    }

    public int getFloorCellCount() {
        return floorCellX.length;
    }

    public int getFloorCellX(int index) {
        return floorCellX[index];
    }

    public int getFloorCellY(int index) {
        return floorCellY[index];
    }

    public int getFloorCellZ(int index) {
        return floorCellZ[index];
    }

    public ConstructConnectorStruct[] getConnectors() {
        return connectors;
    }

    public ConstructRulesStruct getRules() {
        return rules;
    }

    public ConstructFrequencyStruct getFrequency() {
        return frequency;
    }

    public boolean hasFrequency() {
        return frequency != null;
    }

    public ObjectArrayList<ConstructFixedPlacementStruct> getFixedPlacements() {
        return fixedPlacements;
    }
}

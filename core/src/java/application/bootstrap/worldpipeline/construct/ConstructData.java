package application.bootstrap.worldpipeline.construct;

import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import engine.root.DataPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate3Long;
import engine.util.mathematics.extras.Direction3Vector;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;

public class ConstructData extends DataPackage {

    /*
     * Persistent construct record. Blocks are parallel arrays of
     * origin-relative offsets with names already resolved to ID, orientation,
     * sub-block mask, coverage, content and geometry, so stamping is a straight
     * walk over primitives, each block also naming the architecture block
     * slot it is laid in, if any, so the architecture building it may lay a
     * block of its own there. The certain blocks come first, laid by every
     * placement, then those of each part only some placements lay; those of
     * the certain ones open to the sky, the tops of its roofs and walls, are
     * listed column by column for the weather to wear. Unlisted
     * positions are left untouched; listed air
     * carves, and a construct that clears terrain also carves the ground
     * standing inside its footprint. The footprint grid spans the horizontal
     * bounds and holds, per column, whether any block is listed there, whether
     * one is listed as low as the ground it stands on, and the
     * top solid block with the map colors distant terrain draws the column in.
     * The front names the side its entrance faces as authored, so a layout can
     * turn it to face a road. Its furnishings are the places it comes furnished
     * at and its spawns the spots NPCs live at, both measured from its origin,
     * as are its connectors, the doorways a partial construct joins others at.
     * Every construct keeps its floor cells, each a cell to stand in under a
     * roof with a floor below it and headroom above, from its origin, sorted
     * by its dwellings, the rooms one household each lives in, stands about
     * and wanders from: one for a cottage, one to a flat for an apartment
     * house. An inn has rooms it lets to those who
     * left their own homes, and a commons is where those without a roof
     * gather.
     * Placement rolls are salted by the name seed, so a construct lands in the
     * same cells whatever order it loads in. Its type says how it is placed,
     * its tags the roles a layout may draw it for, at its weight among the
     * constructs sharing a tag, its architectures the building styles it occurs
     * in, every one when it names none, and a road construct holds its road and
     * lays no blocks of its own.
     */

    // Identity
    private final String constructName;
    private final short constructID;
    private final int nameSeed;

    // Kind
    private final ConstructType type;
    private final String[] tags;
    private final ShortOpenHashSet architectureIDs;
    private final float weight;
    private final ConstructRoadStruct constructRoadStruct;
    private final ConstructPassageStruct constructPassageStruct;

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

    // Parts
    private final int certainBlockCount;
    private final ConstructPartStruct[] parts;

    // Weather
    private final int[] exposedBlocks;

    // Bounds
    private final int minOffsetX;
    private final int maxOffsetX;
    private final int minOffsetY;
    private final int maxOffsetY;
    private final int minOffsetZ;
    private final int maxOffsetZ;
    private final int horizontalReachBlocks;

    // Footprint
    private final boolean[] footprint;
    private final boolean[] footprintGrounded;
    private final int[] footprintTopOffsetY;
    private final int[] footprintTopColors;
    private final int[] footprintSideColors;

    // Ground
    private final int yOffsetBlocks;
    private final short foundationBlockID;
    private final short foundationSlotID;
    private final boolean foundation;
    private final boolean clearTerrain;

    // Orientation
    private final Direction3Vector front;

    // Furnishing
    private final ObjectArrayList<FurnishingSlotStruct> furnishings;

    // Residents
    private final ObjectArrayList<ConstructSpawnStruct> spawns;

    // Dwellings
    private final ConstructDwellingStruct[] dwellings;
    private final short[] shopIDs;

    // Lodging
    private final int lodgingRooms;
    private final boolean commons;

    // Floor
    private final int[] floorCellX;
    private final int[] floorCellY;
    private final int[] floorCellZ;
    private final Long2IntOpenHashMap block2FloorCell;

    // Connectors
    private final ConstructConnectorStruct[] connectors;

    // Placement
    private final ConstructRulesStruct constructRulesStruct;
    private final ConstructFrequencyStruct constructFrequencyStruct;
    private final ObjectArrayList<ConstructFixedPlacementStruct> fixedPlacements;

    // Constructor \\

    public ConstructData(
            String constructName,
            short constructID,
            int nameSeed,
            ConstructType type,
            String[] tags,
            ShortOpenHashSet architectureIDs,
            float weight,
            ConstructRoadStruct constructRoadStruct,
            ConstructPassageStruct constructPassageStruct,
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
            int certainBlockCount,
            ConstructPartStruct[] parts,
            int[] exposedBlocks,
            int minOffsetX,
            int maxOffsetX,
            int minOffsetY,
            int maxOffsetY,
            int minOffsetZ,
            int maxOffsetZ,
            int horizontalReachBlocks,
            boolean[] footprint,
            boolean[] footprintGrounded,
            int[] footprintTopOffsetY,
            int[] footprintTopColors,
            int[] footprintSideColors,
            int yOffsetBlocks,
            short foundationBlockID,
            short foundationSlotID,
            boolean foundation,
            boolean clearTerrain,
            Direction3Vector front,
            ObjectArrayList<FurnishingSlotStruct> furnishings,
            ObjectArrayList<ConstructSpawnStruct> spawns,
            ConstructDwellingStruct[] dwellings,
            short[] shopIDs,
            int lodgingRooms,
            boolean commons,
            int[] floorCellX,
            int[] floorCellY,
            int[] floorCellZ,
            ConstructConnectorStruct[] connectors,
            ConstructRulesStruct constructRulesStruct,
            ConstructFrequencyStruct constructFrequencyStruct,
            ObjectArrayList<ConstructFixedPlacementStruct> fixedPlacements) {

        // Identity
        this.constructName = constructName;
        this.constructID = constructID;
        this.nameSeed = nameSeed;

        // Kind
        this.type = type;
        this.tags = tags;
        this.architectureIDs = architectureIDs;
        this.weight = weight;
        this.constructRoadStruct = constructRoadStruct;
        this.constructPassageStruct = constructPassageStruct;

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

        // Parts
        this.certainBlockCount = certainBlockCount;
        this.parts = parts;

        // Weather
        this.exposedBlocks = exposedBlocks;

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
        this.footprintGrounded = footprintGrounded;
        this.footprintTopOffsetY = footprintTopOffsetY;
        this.footprintTopColors = footprintTopColors;
        this.footprintSideColors = footprintSideColors;

        // Ground
        this.yOffsetBlocks = yOffsetBlocks;
        this.foundationBlockID = foundationBlockID;
        this.foundationSlotID = foundationSlotID;
        this.foundation = foundation;
        this.clearTerrain = clearTerrain;

        // Orientation
        this.front = front;

        // Furnishing
        this.furnishings = furnishings;

        // Residents
        this.spawns = spawns;

        // Dwellings
        this.dwellings = dwellings;
        this.shopIDs = shopIDs;

        // Lodging
        this.lodgingRooms = lodgingRooms;
        this.commons = commons;

        // Floor
        this.floorCellX = floorCellX;
        this.floorCellY = floorCellY;
        this.floorCellZ = floorCellZ;
        this.block2FloorCell = new Long2IntOpenHashMap(floorCellX.length);
        this.block2FloorCell.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);

        for (int i = 0; i < floorCellX.length; i++)
            block2FloorCell.put(Coordinate3Long.pack(floorCellX[i], floorCellY[i], floorCellZ[i]), i);

        // Connectors
        this.connectors = connectors;

        // Placement
        this.constructRulesStruct = constructRulesStruct;
        this.constructFrequencyStruct = constructFrequencyStruct;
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

    public ShortOpenHashSet getArchitectureIDs() {
        return architectureIDs;
    }

    public boolean occursIn(short architectureID) {
        return architectureIDs.isEmpty() || architectureIDs.contains(architectureID);
    }

    public float getWeight() {
        return weight;
    }

    public ConstructRoadStruct getRoad() {
        return constructRoadStruct;
    }

    public ConstructPassageStruct getPassage() {
        return constructPassageStruct;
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

    public short[] getBlockSlotIDs() {
        return blockSlotIDs;
    }

    public int getCertainBlockCount() {
        return certainBlockCount;
    }

    public ConstructPartStruct[] getParts() {
        return parts;
    }

    public int[] getExposedBlocks() {
        return exposedBlocks;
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

    public boolean[] getFootprintGrounded() {
        return footprintGrounded;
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

    public short getFoundationSlotID() {
        return foundationSlotID;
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

    public ConstructDwellingStruct[] getDwellings() {
        return dwellings;
    }

    public ConstructDwellingStruct getMainDwelling() {
        return dwellings[0];
    }

    public short[] getShopIDs() {
        return shopIDs;
    }

    public int getLodgingRooms() {
        return lodgingRooms;
    }

    public boolean isCommons() {
        return commons;
    }

    public int getFloorCellCount() {
        return floorCellX.length;
    }

    public int findFloorCell(int x, int y, int z) {
        return block2FloorCell.get(Coordinate3Long.pack(x, y, z));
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
        return constructRulesStruct;
    }

    public ConstructFrequencyStruct getFrequency() {
        return constructFrequencyStruct;
    }

    public boolean hasFrequency() {
        return constructFrequencyStruct != null;
    }

    public ObjectArrayList<ConstructFixedPlacementStruct> getFixedPlacements() {
        return fixedPlacements;
    }
}

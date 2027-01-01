package application.bootstrap.worldpipeline.construct;

import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import engine.root.HandlePackage;
import engine.util.mathematics.extras.Direction3Vector;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;

public class ConstructHandle extends HandlePackage {

    /*
     * Persistent construct record. Wraps ConstructData and delegates all access
     * through it.
     */

    // Internal
    private ConstructData constructData;

    // Constructor \\

    public void constructor(ConstructData constructData) {
        this.constructData = constructData;
    }

    // Accessible \\

    public String getConstructName() {
        return constructData.getConstructName();
    }

    public short getConstructID() {
        return constructData.getConstructID();
    }

    public int getNameSeed() {
        return constructData.getNameSeed();
    }

    public ConstructType getType() {
        return constructData.getType();
    }

    public String[] getTags() {
        return constructData.getTags();
    }

    public ShortOpenHashSet getArchitectureIDs() {
        return constructData.getArchitectureIDs();
    }

    public boolean occursIn(short architectureID) {
        return constructData.occursIn(architectureID);
    }

    public float getWeight() {
        return constructData.getWeight();
    }

    public ConstructRoadStruct getRoad() {
        return constructData.getRoad();
    }

    public ConstructPassageStruct getPassage() {
        return constructData.getPassage();
    }

    public int getBlockCount() {
        return constructData.getBlockCount();
    }

    public int[] getBlockOffsetX() {
        return constructData.getBlockOffsetX();
    }

    public int[] getBlockOffsetY() {
        return constructData.getBlockOffsetY();
    }

    public int[] getBlockOffsetZ() {
        return constructData.getBlockOffsetZ();
    }

    public short[] getBlockIDs() {
        return constructData.getBlockIDs();
    }

    public short[] getBlockOrientations() {
        return constructData.getBlockOrientations();
    }

    public byte[] getBlockMasks() {
        return constructData.getBlockMasks();
    }

    public short[] getBlockCoverages() {
        return constructData.getBlockCoverages();
    }

    public short[] getBlockContents() {
        return constructData.getBlockContents();
    }

    public DynamicGeometryType[] getBlockGeometry() {
        return constructData.getBlockGeometry();
    }

    public short[] getBlockSlotIDs() {
        return constructData.getBlockSlotIDs();
    }

    public int getCertainBlockCount() {
        return constructData.getCertainBlockCount();
    }

    public ConstructPartStruct[] getParts() {
        return constructData.getParts();
    }

    public int[] getExposedBlocks() {
        return constructData.getExposedBlocks();
    }

    public int getMinOffsetX() {
        return constructData.getMinOffsetX();
    }

    public int getMaxOffsetX() {
        return constructData.getMaxOffsetX();
    }

    public int getMinOffsetY() {
        return constructData.getMinOffsetY();
    }

    public int getMaxOffsetY() {
        return constructData.getMaxOffsetY();
    }

    public int getMinOffsetZ() {
        return constructData.getMinOffsetZ();
    }

    public int getMaxOffsetZ() {
        return constructData.getMaxOffsetZ();
    }

    public int getHorizontalReachBlocks() {
        return constructData.getHorizontalReachBlocks();
    }

    public boolean[] getFootprint() {
        return constructData.getFootprint();
    }

    public boolean[] getFootprintGrounded() {
        return constructData.getFootprintGrounded();
    }

    public int[] getFootprintTopOffsetY() {
        return constructData.getFootprintTopOffsetY();
    }

    public int[] getFootprintTopColors() {
        return constructData.getFootprintTopColors();
    }

    public int[] getFootprintSideColors() {
        return constructData.getFootprintSideColors();
    }

    public int getYOffsetBlocks() {
        return constructData.getYOffsetBlocks();
    }

    public short getFoundationBlockID() {
        return constructData.getFoundationBlockID();
    }

    public short getFoundationSlotID() {
        return constructData.getFoundationSlotID();
    }

    public boolean hasFoundation() {
        return constructData.hasFoundation();
    }

    public boolean isClearTerrain() {
        return constructData.isClearTerrain();
    }

    public Direction3Vector getFront() {
        return constructData.getFront();
    }

    public ObjectArrayList<FurnishingSlotStruct> getFurnishings() {
        return constructData.getFurnishings();
    }

    public ObjectArrayList<ConstructSpawnStruct> getSpawns() {
        return constructData.getSpawns();
    }

    public String getHouseholdNpcName() {
        return constructData.getHouseholdNpcName();
    }

    public short getHouseholdNpcID() {
        return constructData.getHouseholdNpcID();
    }

    public short[] getShopIDs() {
        return constructData.getShopIDs();
    }

    public boolean hasHousehold() {
        return constructData.hasHousehold();
    }

    public int getLodgingRooms() {
        return constructData.getLodgingRooms();
    }

    public boolean isCommons() {
        return constructData.isCommons();
    }

    public boolean isLivedIn() {
        return constructData.isLivedIn();
    }

    public int getFloorCellCount() {
        return constructData.getFloorCellCount();
    }

    public int getFloorCellX(int index) {
        return constructData.getFloorCellX(index);
    }

    public int getFloorCellY(int index) {
        return constructData.getFloorCellY(index);
    }

    public int getFloorCellZ(int index) {
        return constructData.getFloorCellZ(index);
    }

    public ConstructConnectorStruct[] getConnectors() {
        return constructData.getConnectors();
    }

    public ConstructRulesStruct getRules() {
        return constructData.getRules();
    }

    public ConstructFrequencyStruct getFrequency() {
        return constructData.getFrequency();
    }

    public boolean hasFrequency() {
        return constructData.hasFrequency();
    }

    public ObjectArrayList<ConstructFixedPlacementStruct> getFixedPlacements() {
        return constructData.getFixedPlacements();
    }
}

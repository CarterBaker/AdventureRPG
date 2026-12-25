package application.bootstrap.worldpipeline.architecture;

import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import engine.root.HandlePackage;

public class ArchitectureHandle extends HandlePackage {

    /*
     * Persistent architecture. Wraps ArchitectureData and delegates all
     * access through it.
     */

    // Internal
    private ArchitectureData architectureData;

    // Constructor \\

    public void constructor(ArchitectureData architectureData) {
        this.architectureData = architectureData;
    }

    // Accessible \\

    public String getArchitectureName() {
        return architectureData.getArchitectureName();
    }

    public short getArchitectureID() {
        return architectureData.getArchitectureID();
    }

    public int getNameSeed() {
        return architectureData.getNameSeed();
    }

    public String getDisplayName() {
        return architectureData.getDisplayName();
    }

    public boolean buildsLayout(short layoutID) {
        return architectureData.buildsLayout(layoutID);
    }

    public ArchitectureWallStruct getWall() {
        return architectureData.getWall();
    }

    public boolean hasWall() {
        return architectureData.hasWall();
    }

    public short resolveBlockID(short blockSlotID, short authoredBlockID) {
        return architectureData.resolveBlockID(blockSlotID, authoredBlockID);
    }

    public boolean fillsBlockSlot(short blockSlotID) {
        return architectureData.fillsBlockSlot(blockSlotID);
    }

    public ItemDefinitionHandle getFurnitureItem(short furnishingID) {
        return architectureData.getFurnitureItem(furnishingID);
    }

    public String resolveTag(String role) {
        return architectureData.resolveTag(role);
    }
}

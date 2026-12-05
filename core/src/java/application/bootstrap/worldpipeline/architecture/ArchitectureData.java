package application.bootstrap.worldpipeline.architecture;

import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import engine.root.DataPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.shorts.Short2ShortOpenHashMap;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;

public class ArchitectureData extends DataPackage {

    /*
     * Immutable architecture built from ARPG by ArchitectureBuilder: a
     * building style biomes name to say what may grow on them. It holds the
     * village layouts it grows, every layout when it names none, and the
     * curtain wall it rings walled settlements with, if any. As a style
     * blueprint it fills block slots with its own blocks and furniture slots,
     * furnishing tables, with its own piece of furniture, so every construct
     * it builds, roads included, takes its look; a slot it leaves empty keeps
     * what the construct was authored with. Which constructs a layout lays is
     * never the architecture's: any construct may be built in any one.
     */

    // Identity
    private final String architectureName;
    private final short architectureID;
    private final int nameSeed;
    private final String displayName;

    // Settlements — empty builds every type
    private final ShortOpenHashSet layoutIDs;

    // Wall
    private final ArchitectureWallStruct wall;

    // Slots — a block slot's block, RESERVED where unfilled, and a furnishing table's item, absent where unfilled
    private final Short2ShortOpenHashMap blockSlotID2BlockID;
    private final Short2ObjectOpenHashMap<ItemDefinitionHandle> furnishingID2Item;

    // Constructor \\

    public ArchitectureData(
            String architectureName,
            short architectureID,
            int nameSeed,
            String displayName,
            ShortOpenHashSet layoutIDs,
            ArchitectureWallStruct wall,
            Short2ShortOpenHashMap blockSlotID2BlockID,
            Short2ObjectOpenHashMap<ItemDefinitionHandle> furnishingID2Item) {

        // Identity
        this.architectureName = architectureName;
        this.architectureID = architectureID;
        this.nameSeed = nameSeed;
        this.displayName = displayName;

        // Settlements
        this.layoutIDs = layoutIDs;

        // Wall
        this.wall = wall;

        // Slots
        this.blockSlotID2BlockID = blockSlotID2BlockID;
        this.furnishingID2Item = furnishingID2Item;
    }

    // Accessible \\

    public String getArchitectureName() {
        return architectureName;
    }

    public short getArchitectureID() {
        return architectureID;
    }

    public int getNameSeed() {
        return nameSeed;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean buildsLayout(short layoutID) {
        return layoutIDs.isEmpty() || layoutIDs.contains(layoutID);
    }

    public ArchitectureWallStruct getWall() {
        return wall;
    }

    public boolean hasWall() {
        return wall != null;
    }

    // The block a construct lays in a block slot, the one it was authored with where this leaves the slot empty
    public short resolveBlockID(short blockSlotID, short authoredBlockID) {

        short blockID = blockSlotID2BlockID.get(blockSlotID);

        return blockID == EngineSetting.REGISTRY_RESERVED_ID ? authoredBlockID : blockID;
    }

    public boolean fillsBlockSlot(short blockSlotID) {
        return blockSlotID2BlockID.containsKey(blockSlotID);
    }

    // The furniture standing wherever a construct furnishes from a table, null where this leaves the table to draw
    public ItemDefinitionHandle getFurnitureItem(short furnishingID) {
        return furnishingID2Item.get(furnishingID);
    }
}

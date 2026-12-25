package application.bootstrap.worldpipeline.architecture;

import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import engine.root.DataPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.shorts.Short2ShortOpenHashMap;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;

public class ArchitectureData extends DataPackage {

    /*
     * Immutable architecture built from ARPG by ArchitectureBuilder: a building
     * style biomes name to say what may grow on them. It holds the village layouts
     * it grows, every layout when it names none, and the curtain wall it rings
     * walled settlements with, if any. As a style blueprint it fills block slots
     * with its own blocks and furniture slots, furnishing tables, with its own
     * piece of furniture, so every construct it builds, roads included, takes its
     * look; a slot it leaves empty keeps what the construct was authored with.
     * Which constructs a layout lays is never listed by the architecture: any
     * construct may be built in any one, but an architecture may rename a role to
     * a tag of its own, so a desert style draws its flat-roofed houses where a
     * layout asks for a house; a role it does not rename is drawn by its own name.
     */

    // Identity
    private final String architectureName;
    private final short architectureID;
    private final int nameSeed;
    private final String displayName;

    // Settlements
    private final ShortOpenHashSet layoutIDs;

    // Wall
    private final ArchitectureWallStruct architectureWallStruct;

    // Slots
    private final Short2ShortOpenHashMap blockSlotID2BlockID;
    private final Short2ObjectOpenHashMap<ItemDefinitionHandle> furnishingID2Item;

    // Roles
    private final Object2ObjectOpenHashMap<String, String> role2Tag;

    // Constructor \\

    public ArchitectureData(
            String architectureName,
            short architectureID,
            int nameSeed,
            String displayName,
            ShortOpenHashSet layoutIDs,
            ArchitectureWallStruct architectureWallStruct,
            Short2ShortOpenHashMap blockSlotID2BlockID,
            Short2ObjectOpenHashMap<ItemDefinitionHandle> furnishingID2Item,
            Object2ObjectOpenHashMap<String, String> role2Tag) {

        // Identity
        this.architectureName = architectureName;
        this.architectureID = architectureID;
        this.nameSeed = nameSeed;
        this.displayName = displayName;

        // Settlements
        this.layoutIDs = layoutIDs;

        // Wall
        this.architectureWallStruct = architectureWallStruct;

        // Slots
        this.blockSlotID2BlockID = blockSlotID2BlockID;
        this.furnishingID2Item = furnishingID2Item;

        // Roles
        this.role2Tag = role2Tag;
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
        return architectureWallStruct;
    }

    public boolean hasWall() {
        return architectureWallStruct != null;
    }

    public short resolveBlockID(short blockSlotID, short authoredBlockID) {

        short blockID = blockSlotID2BlockID.get(blockSlotID);

        return blockID == EngineSetting.REGISTRY_RESERVED_ID ? authoredBlockID : blockID;
    }

    public boolean fillsBlockSlot(short blockSlotID) {
        return blockSlotID2BlockID.containsKey(blockSlotID);
    }

    public ItemDefinitionHandle getFurnitureItem(short furnishingID) {
        return furnishingID2Item.get(furnishingID);
    }

    public String resolveTag(String role) {
        return role2Tag.getOrDefault(role, role);
    }
}

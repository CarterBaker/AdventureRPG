package application.bootstrap.itempipeline.itemdefinition;

import application.bootstrap.bookpipeline.BookSetting;
import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.geometrypipeline.mesh.MeshData;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.fit.FitHandle;
import application.bootstrap.itempipeline.itempattern.ItemPatternHandle;
import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.graphics.color.Color;
import engine.root.DataPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ItemDefinitionData extends DataPackage {

    /*
     * Immutable item definition payload loaded from ARPG. An item with a pattern is drawn as the parts and finishes its
     * own look takes from it, in place of its one mesh. Holds identity, presentation, physical properties, with the
     * substances it is made of and the share of its weight each makes up, the fit it is worn by (none when it is only
     * ever carried), the statistics it grants, the sub-voxel shape it takes up in a container and in the world, whether
     * its rough box stops whoever walks into it, and render references for one item type, with the models it is worn as
     * on each rig apart from the sub-voxel model it lies in the world as. An item with a container space holds its own
     * container of that space. A container with a lid carries its model without the lid, drawn in the world while it
     * stands open, and a pocket carries the box of walls its space is shown in, drawn only in the inventory's menus. A
     * tool names the tool type it is and the highest break tier it can break; an item names the weapon it is wielded
     * with, fighting with the default item weapon when it names none, and the instrument it is played as; an item names
     * the skill its use trains, and an item that grants stats, has a fit that is gear, is a tool, names its own weapon
     * or is played as an instrument is gear, which carries a level, tier and condition of its own; a stackable item
     * holds up to its stack size in one item; a block piece names the block it builds. An item may carry actions that
     * turn it into another item where it stands, and may be picked up as another item, as an open door is picked up
     * shut. A seed names the tree it grows into once planted. An item may sow a covering over the block it is used on
     * and nurture what covers it by a number of levels, as grass seed sows grass and a moisture pouch feeds moss. An
     * item may be a station, opened where it stands like a container is, as a drafting table opens the shipwright. An
     * item may name the snow it shatters into, and one thrown is gone in a puff of it at the first thing it meets.
     * Every item is worth a number of silver, nothing when nobody deals in it, and one that is coin is money itself;
     * furniture may name the surfaces things are set out on; and a paper may carry the blueprint of a design it
     * copies into the library a drafting table draws from, or be the deed to a square of land so many blocks across,
     * which is claimed where it is used. An item may be a serving, which does whoever eats or drinks it some good,
     * leave another item behind once it is used up, as a flask is left when it is empty, and scoop up a block to become
     * another item, as an empty flask does water. Owned by ItemDefinitionHandle for the engine lifetime.
     */

    // Identity
    private final String itemName;
    private final String localName;
    private final int itemID;

    // Presentation
    private final String displayName;
    private final String description;
    private final short itemCategoryID;

    // Properties
    private final float weight;
    private final ValueMapStruct makeupValueMapStruct;
    private final boolean solid;
    private final String shattersIntoName;

    // Equipment
    private final FitHandle fitHandle;
    private final ObjectArrayList<ItemWornModelStruct> wornModels;
    private final ValueMapStruct statsValueMapStruct;

    // Storage
    private final ItemShapeStruct itemShapeStruct;
    private final ContainerSpaceStruct containerSpaceStruct;

    // Render
    private final MeshHandle meshHandle;
    private final ItemPatternHandle itemPatternHandle;
    private final MeshData openMeshData;
    private final MeshData pocketMeshData;
    private final int materialID;

    // Tool
    private final short toolTypeID;
    private final int toolTier;

    // Combat
    private final short weaponID;

    // Music
    private final short instrumentID;

    // Skill
    private final short skillID;

    // Stacking
    private final int stackSize;

    // Block
    private final short blockID;

    // Actions
    private final ObjectArrayList<ItemActionStruct> actions;
    private final String pickUpAsName;
    private final String plantsTreeName;

    // Coverage
    private final String sowsCoveringName;
    private final int nurtureLevels;

    // Serving
    private final ItemServingStruct itemServingStruct;
    private final String leavingsItemName;
    private final String scoopsBlockName;
    private final String scoopedItemName;

    // Station
    private final ItemStation station;

    // Trade
    private final float value;
    private final String coinName;
    private final ObjectArrayList<ItemSurfaceStruct> surfaces;
    private final boolean spined;
    private final ItemBlueprintStruct itemBlueprintStruct;
    private final int claimBlocks;
    private final String taughtRecipeName;

    // Disguise
    private final float concealment;

    // Book
    private final int bookID;
    private final boolean journal;
    private final Color coverColor;

    // Constructor \\

    public ItemDefinitionData(
            String itemName,
            String localName,
            int itemID,
            String displayName,
            String description,
            short itemCategoryID,
            float weight,
            ValueMapStruct makeupValueMapStruct,
            boolean solid,
            String shattersIntoName,
            FitHandle fitHandle,
            ObjectArrayList<ItemWornModelStruct> wornModels,
            ValueMapStruct statsValueMapStruct,
            ItemShapeStruct itemShapeStruct,
            ContainerSpaceStruct containerSpaceStruct,
            MeshHandle meshHandle,
            ItemPatternHandle itemPatternHandle,
            MeshData openMeshData,
            MeshData pocketMeshData,
            int materialID,
            short toolTypeID,
            int toolTier,
            short weaponID,
            short instrumentID,
            short skillID,
            int stackSize,
            short blockID,
            ObjectArrayList<ItemActionStruct> actions,
            String pickUpAsName,
            String plantsTreeName,
            String sowsCoveringName,
            int nurtureLevels,
            ItemServingStruct itemServingStruct,
            String leavingsItemName,
            String scoopsBlockName,
            String scoopedItemName,
            ItemStation station,
            float value,
            String coinName,
            ObjectArrayList<ItemSurfaceStruct> surfaces,
            boolean spined,
            ItemBlueprintStruct itemBlueprintStruct,
            int claimBlocks,
            String taughtRecipeName,
            float concealment,
            int bookID,
            boolean journal,
            Color coverColor) {

        // Identity
        this.itemName = itemName;
        this.localName = localName;
        this.itemID = itemID;

        // Presentation
        this.displayName = displayName;
        this.description = description;
        this.itemCategoryID = itemCategoryID;

        // Properties
        this.weight = weight;
        this.makeupValueMapStruct = makeupValueMapStruct;
        this.solid = solid;
        this.shattersIntoName = shattersIntoName;

        // Equipment
        this.fitHandle = fitHandle;
        this.wornModels = wornModels;
        this.statsValueMapStruct = statsValueMapStruct;

        // Storage
        this.itemShapeStruct = itemShapeStruct;
        this.containerSpaceStruct = containerSpaceStruct;

        // Render
        this.meshHandle = meshHandle;
        this.itemPatternHandle = itemPatternHandle;
        this.openMeshData = openMeshData;
        this.pocketMeshData = pocketMeshData;
        this.materialID = materialID;

        // Tool
        this.toolTypeID = toolTypeID;
        this.toolTier = toolTier;

        // Combat
        this.weaponID = weaponID;

        // Music
        this.instrumentID = instrumentID;

        // Skill
        this.skillID = skillID;

        // Stacking
        this.stackSize = stackSize;

        // Block
        this.blockID = blockID;

        // Actions
        this.actions = actions;
        this.pickUpAsName = pickUpAsName;
        this.plantsTreeName = plantsTreeName;

        // Coverage
        this.sowsCoveringName = sowsCoveringName;
        this.nurtureLevels = nurtureLevels;

        // Serving
        this.itemServingStruct = itemServingStruct;
        this.leavingsItemName = leavingsItemName;
        this.scoopsBlockName = scoopsBlockName;
        this.scoopedItemName = scoopedItemName;

        // Station
        this.station = station;

        // Trade
        this.value = value;
        this.coinName = coinName;
        this.surfaces = surfaces;
        this.spined = spined;
        this.itemBlueprintStruct = itemBlueprintStruct;
        this.claimBlocks = claimBlocks;
        this.taughtRecipeName = taughtRecipeName;

        // Disguise
        this.concealment = concealment;

        // Book
        this.bookID = bookID;
        this.journal = journal;
        this.coverColor = coverColor;
    }

    // Accessible \\

    public String getItemName() {
        return itemName;
    }

    public String getLocalName() {
        return localName;
    }

    public int getItemID() {
        return itemID;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public short getItemCategoryID() {
        return itemCategoryID;
    }

    public float getWeight() {
        return weight;
    }

    public ValueMapStruct getMakeup() {
        return makeupValueMapStruct;
    }

    public boolean isSolid() {
        return solid;
    }

    public String getShattersIntoName() {
        return shattersIntoName;
    }

    public boolean shatters() {
        return !shattersIntoName.equals(ItemSetting.ITEM_SHATTERS_NONE);
    }

    public FitHandle getFitHandle() {
        return fitHandle;
    }

    public boolean hasFit() {
        return fitHandle != null;
    }

    public ItemWornModelStruct getWornModel(RigHandle rigHandle, short genderID, EquipmentSide equipmentSide) {

        ItemWornModelStruct matchItemWornModelStruct = null;
        int matchFit = EngineSetting.INDEX_NOT_FOUND;

        for (int i = 0; i < wornModels.size(); i++) {

            ItemWornModelStruct itemWornModelStruct = wornModels.get(i);

            if (!itemWornModelStruct.fits(rigHandle) || !itemWornModelStruct.suits(equipmentSide)
                    || !itemWornModelStruct.isFittedTo(genderID) && !itemWornModelStruct.isFittedToAny())
                continue;

            int fit = (itemWornModelStruct.isFittedTo(genderID) ? ItemSetting.ITEM_WORN_GENDER_FIT : 0)
                    + (itemWornModelStruct.isOnSide(equipmentSide) ? ItemSetting.ITEM_WORN_SIDE_FIT : 0);

            if (fit > matchFit) {
                matchItemWornModelStruct = itemWornModelStruct;
                matchFit = fit;
            }
        }

        return matchItemWornModelStruct;
    }

    public float getStat(short statID) {
        return statsValueMapStruct.find(statID, 0f);
    }

    public ValueMapStruct getStats() {
        return statsValueMapStruct;
    }

    public boolean isGear() {
        return !statsValueMapStruct.isEmpty()
                || fitHandle != null && fitHandle.isGear()
                || toolTypeID != ItemSetting.TOOL_NONE
                || weaponID != CombatSetting.WEAPON_NONE
                || instrumentID != MusicSetting.INSTRUMENT_NONE;
    }

    public ItemShapeStruct getShape() {
        return itemShapeStruct;
    }

    public boolean isContainer() {
        return containerSpaceStruct != null;
    }

    public ContainerSpaceStruct getContainerSpace() {
        return containerSpaceStruct;
    }

    public MeshHandle getMeshHandle() {
        return meshHandle;
    }

    public ItemPatternHandle getItemPatternHandle() {
        return itemPatternHandle;
    }

    public boolean hasItemPattern() {
        return itemPatternHandle != null;
    }

    public boolean hasOpenMesh() {
        return openMeshData != null;
    }

    public MeshData getOpenMeshData() {
        return openMeshData;
    }

    public MeshData getPocketMeshData() {
        return pocketMeshData;
    }

    public int getMaterialID() {
        return materialID;
    }

    public short getToolTypeID() {
        return toolTypeID;
    }

    public boolean isTool() {
        return toolTypeID != ItemSetting.TOOL_NONE;
    }

    public int getToolTier() {
        return toolTier;
    }

    public short getWeaponID() {
        return weaponID;
    }

    public short getSkillID() {
        return skillID;
    }

    public boolean hasSkill() {
        return skillID != ProgressionSetting.SKILL_NONE;
    }

    public boolean hasWeapon() {
        return weaponID != CombatSetting.WEAPON_NONE;
    }

    public short getInstrumentID() {
        return instrumentID;
    }

    public boolean hasInstrument() {
        return instrumentID != MusicSetting.INSTRUMENT_NONE;
    }

    public int getStackSize() {
        return stackSize;
    }

    public boolean isStackable() {
        return stackSize > 1;
    }

    public short getBlockID() {
        return blockID;
    }

    public boolean isBlockPiece() {
        return blockID != ItemSetting.BLOCK_PIECE_NONE;
    }

    public ObjectArrayList<ItemActionStruct> getActions() {
        return actions;
    }

    public boolean isPickedUpAsOther() {
        return !pickUpAsName.equals(ItemSetting.ITEM_PICK_UP_AS_SELF);
    }

    public String getPickUpAsName() {
        return pickUpAsName;
    }

    public boolean isSeed() {
        return !plantsTreeName.equals(ItemSetting.ITEM_PLANTS_NONE);
    }

    public String getPlantsTreeName() {
        return plantsTreeName;
    }

    public boolean isSower() {
        return !sowsCoveringName.equals(ItemSetting.ITEM_SOWS_NONE);
    }

    public String getSowsCoveringName() {
        return sowsCoveringName;
    }

    public boolean isNurturer() {
        return nurtureLevels != ItemSetting.ITEM_NURTURES_NONE;
    }

    public int getNurtureLevels() {
        return nurtureLevels;
    }

    public boolean isServing() {
        return itemServingStruct != null;
    }

    public ItemServingStruct getServing() {
        return itemServingStruct;
    }

    public boolean hasLeavings() {
        return !leavingsItemName.equals(ItemSetting.ITEM_LEAVES_NONE);
    }

    public String getLeavingsItemName() {
        return leavingsItemName;
    }

    public boolean isScoop() {
        return !scoopsBlockName.equals(ItemSetting.ITEM_SCOOPS_NONE);
    }

    public String getScoopsBlockName() {
        return scoopsBlockName;
    }

    public String getScoopedItemName() {
        return scoopedItemName;
    }

    public ItemStation getStation() {
        return station;
    }

    public boolean isStation() {
        return station != ItemStation.NONE;
    }

    public float getValue() {
        return value;
    }

    public String getCoinName() {
        return coinName;
    }

    public boolean isCoin() {
        return !coinName.isEmpty();
    }

    public ObjectArrayList<ItemSurfaceStruct> getSurfaces() {
        return surfaces;
    }

    public boolean isSpined() {
        return spined;
    }

    public ItemBlueprintStruct getBlueprint() {
        return itemBlueprintStruct;
    }

    public boolean isBlueprint() {
        return itemBlueprintStruct != null;
    }

    public int getClaimBlocks() {
        return claimBlocks;
    }

    public boolean isLandDeed() {
        return claimBlocks > ItemSetting.ITEM_CLAIM_NONE;
    }

    public String getTaughtRecipeName() {
        return taughtRecipeName;
    }

    public boolean isRecipePaper() {
        return !taughtRecipeName.equals(ItemSetting.ITEM_TEACHES_NONE);
    }

    public float getConcealment() {
        return concealment;
    }

    public int getBookID() {
        return bookID;
    }

    public boolean isBook() {
        return bookID != BookSetting.BOOK_NONE;
    }

    public boolean isJournal() {
        return journal;
    }

    public boolean isReadable() {
        return journal || isBook();
    }

    public Color getCoverColor() {
        return coverColor;
    }
}

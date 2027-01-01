package application.bootstrap.itempipeline.itemdefinition;

import application.bootstrap.geometrypipeline.mesh.MeshData;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.itempipeline.fit.FitHandle;
import application.bootstrap.itempipeline.itempattern.ItemPatternHandle;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.graphics.color.Color;
import engine.root.HandlePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ItemDefinitionHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded item definition. Registered and owned by ItemDefinitionManager. Delegates all
     * accessors through ItemDefinitionData.
     */

    // Internal
    private ItemDefinitionData itemDefinitionData;

    // Constructor \\

    public void constructor(ItemDefinitionData itemDefinitionData) {

        // Internal
        this.itemDefinitionData = itemDefinitionData;
    }

    // Accessible \\

    public String getItemName() {
        return itemDefinitionData.getItemName();
    }

    public String getLocalName() {
        return itemDefinitionData.getLocalName();
    }

    public int getItemID() {
        return itemDefinitionData.getItemID();
    }

    public String getDisplayName() {
        return itemDefinitionData.getDisplayName();
    }

    public String getDescription() {
        return itemDefinitionData.getDescription();
    }

    public short getItemCategoryID() {
        return itemDefinitionData.getItemCategoryID();
    }

    public float getWeight() {
        return itemDefinitionData.getWeight();
    }

    public ValueMapStruct getMakeup() {
        return itemDefinitionData.getMakeup();
    }

    public boolean isSolid() {
        return itemDefinitionData.isSolid();
    }

    public String getShattersIntoName() {
        return itemDefinitionData.getShattersIntoName();
    }

    public boolean shatters() {
        return itemDefinitionData.shatters();
    }

    public FitHandle getFitHandle() {
        return itemDefinitionData.getFitHandle();
    }

    public boolean hasFit() {
        return itemDefinitionData.hasFit();
    }

    public ItemWornModelStruct getWornModel(RigHandle rigHandle, short genderID, EquipmentSide equipmentSide) {
        return itemDefinitionData.getWornModel(rigHandle, genderID, equipmentSide);
    }

    public float getStat(short statID) {
        return itemDefinitionData.getStat(statID);
    }

    public ValueMapStruct getStats() {
        return itemDefinitionData.getStats();
    }

    public boolean isGear() {
        return itemDefinitionData.isGear();
    }

    public ItemShapeStruct getShape() {
        return itemDefinitionData.getShape();
    }

    public boolean isContainer() {
        return itemDefinitionData.isContainer();
    }

    public ContainerSpaceStruct getContainerSpace() {
        return itemDefinitionData.getContainerSpace();
    }

    public MeshHandle getMeshHandle() {
        return itemDefinitionData.getMeshHandle();
    }

    public ItemPatternHandle getItemPatternHandle() {
        return itemDefinitionData.getItemPatternHandle();
    }

    public boolean hasItemPattern() {
        return itemDefinitionData.hasItemPattern();
    }

    public boolean hasOpenMesh() {
        return itemDefinitionData.hasOpenMesh();
    }

    public MeshData getOpenMeshData() {
        return itemDefinitionData.getOpenMeshData();
    }

    public MeshData getPocketMeshData() {
        return itemDefinitionData.getPocketMeshData();
    }

    public int getMaterialID() {
        return itemDefinitionData.getMaterialID();
    }

    public short getToolTypeID() {
        return itemDefinitionData.getToolTypeID();
    }

    public boolean isTool() {
        return itemDefinitionData.isTool();
    }

    public int getToolTier() {
        return itemDefinitionData.getToolTier();
    }

    public short getWeaponID() {
        return itemDefinitionData.getWeaponID();
    }

    public boolean hasWeapon() {
        return itemDefinitionData.hasWeapon();
    }

    public short getInstrumentID() {
        return itemDefinitionData.getInstrumentID();
    }

    public boolean hasInstrument() {
        return itemDefinitionData.hasInstrument();
    }

    public short getSkillID() {
        return itemDefinitionData.getSkillID();
    }

    public boolean hasSkill() {
        return itemDefinitionData.hasSkill();
    }

    public int getStackSize() {
        return itemDefinitionData.getStackSize();
    }

    public boolean isStackable() {
        return itemDefinitionData.isStackable();
    }

    public short getBlockID() {
        return itemDefinitionData.getBlockID();
    }

    public boolean isBlockPiece() {
        return itemDefinitionData.isBlockPiece();
    }

    public ItemActionStruct findAction(ItemActionTrigger trigger, String heldName, int gridX, int gridY, int gridZ) {

        ObjectArrayList<ItemActionStruct> actions = itemDefinitionData.getActions();

        for (int i = 0; i < actions.size(); i++)
            if (actions.get(i).matches(trigger, heldName, gridX, gridY, gridZ))
                return actions.get(i);

        return null;
    }

    public ItemActionStruct getHandAction() {

        ObjectArrayList<ItemActionStruct> actions = itemDefinitionData.getActions();

        for (int i = 0; i < actions.size(); i++)
            if (actions.get(i).isByHand())
                return actions.get(i);

        return null;
    }

    public boolean hasActions() {
        return !itemDefinitionData.getActions().isEmpty();
    }

    public boolean isPickedUpAsOther() {
        return itemDefinitionData.isPickedUpAsOther();
    }

    public String getPickUpAsName() {
        return itemDefinitionData.getPickUpAsName();
    }

    public boolean isSeed() {
        return itemDefinitionData.isSeed();
    }

    public String getPlantsTreeName() {
        return itemDefinitionData.getPlantsTreeName();
    }

    public boolean isSower() {
        return itemDefinitionData.isSower();
    }

    public String getSowsCoveringName() {
        return itemDefinitionData.getSowsCoveringName();
    }

    public boolean isNurturer() {
        return itemDefinitionData.isNurturer();
    }

    public int getNurtureLevels() {
        return itemDefinitionData.getNurtureLevels();
    }

    public boolean isServing() {
        return itemDefinitionData.isServing();
    }

    public ItemServingStruct getServing() {
        return itemDefinitionData.getServing();
    }

    public boolean hasLeavings() {
        return itemDefinitionData.hasLeavings();
    }

    public String getLeavingsItemName() {
        return itemDefinitionData.getLeavingsItemName();
    }

    public boolean isScoop() {
        return itemDefinitionData.isScoop();
    }

    public String getScoopsBlockName() {
        return itemDefinitionData.getScoopsBlockName();
    }

    public String getScoopedItemName() {
        return itemDefinitionData.getScoopedItemName();
    }

    public ItemStation getStation() {
        return itemDefinitionData.getStation();
    }

    public boolean isStation() {
        return itemDefinitionData.isStation();
    }

    public float getValue() {
        return itemDefinitionData.getValue();
    }

    public String getCoinName() {
        return itemDefinitionData.getCoinName();
    }

    public boolean isCoin() {
        return itemDefinitionData.isCoin();
    }

    public ObjectArrayList<ItemSurfaceStruct> getSurfaces() {
        return itemDefinitionData.getSurfaces();
    }

    public boolean hasSurfaces() {
        return !itemDefinitionData.getSurfaces().isEmpty();
    }

    public boolean isSpined() {
        return itemDefinitionData.isSpined();
    }

    public ItemBlueprintStruct getBlueprint() {
        return itemDefinitionData.getBlueprint();
    }

    public boolean isBlueprint() {
        return itemDefinitionData.isBlueprint();
    }

    public int getClaimBlocks() {
        return itemDefinitionData.getClaimBlocks();
    }

    public boolean isLandDeed() {
        return itemDefinitionData.isLandDeed();
    }

    public String getTaughtRecipeName() {
        return itemDefinitionData.getTaughtRecipeName();
    }

    public float getConcealment() {
        return itemDefinitionData.getConcealment();
    }

    public boolean isRecipePaper() {
        return itemDefinitionData.isRecipePaper();
    }

    public int getBookID() {
        return itemDefinitionData.getBookID();
    }

    public boolean isBook() {
        return itemDefinitionData.isBook();
    }

    public boolean isJournal() {
        return itemDefinitionData.isJournal();
    }

    public boolean isReadable() {
        return itemDefinitionData.isReadable();
    }

    public Color getCoverColor() {
        return itemDefinitionData.getCoverColor();
    }
}

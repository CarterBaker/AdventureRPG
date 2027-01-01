package application.bootstrap.menupipeline.menueventsmanager.menus.inventory;

import java.util.function.IntFunction;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemcategorymanager.ItemCategoryManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemServingStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.itempipeline.tooltypemanager.ToolTypeManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menueventsmanager.menus.ProgressionDisplayBranch;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.attribute.AttributeHandle;
import application.bootstrap.progressionpipeline.attributemanager.AttributeManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.skillmanager.SkillManager;
import application.bootstrap.progressionpipeline.stat.StatHandle;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.progressionpipeline.tier.TierHandle;
import application.bootstrap.progressionpipeline.tiermanager.TierManager;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import application.bootstrap.universepipeline.atommanager.AtomManager;
import application.bootstrap.universepipeline.substance.SubstanceHandle;
import application.bootstrap.universepipeline.substancemanager.SubstanceManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.InputNameUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.settings.KeyBindings;
import engine.util.mathematics.vectors.Vector3Int;

public class InventoryEquipmentBranch extends BranchPackage {

    /*
     * Fills and keeps the equipment board from the body's equipment boxes, each where its board says, in the body's
     * order: a column down each side of the preview window set into it, the pack spot under the first, the small boxes
     * in rows under the preview, and the statistics box beside them; a box of no board is never shown. The character
     * faces out of its preview, so a body names the boxes for its right side to the screen's left column. Every
     * hideable box carries an eye that shows or hides its piece on the character, and an empty box shows its label.
     * Boxes are redrawn only when the inventory or the pack's contents change, and the statistics — level, experience
     * and profession, every attribute, every stat the character page shows, and the load carried — only when the
     * character or its progress through its level does; the details under the statistics follow whatever item the
     * cursor points at, its name tinted by its tier, its category and fit, with its level, condition, skill, every stat
     * it lends at its own level, the substances it is made of and the atoms those come to. A container opened where it
     * lies shows no board.
     */

    // Internal
    private MenuManager menuManager;
    private InventoryBranch inventoryBranch;
    private InventoryDragBranch inventoryDragBranch;
    private ToolTypeManager toolTypeManager;
    private ItemCategoryManager itemCategoryManager;
    private ProgressionManager progressionManager;
    private AttributeManager attributeManager;
    private StatManager statManager;
    private SkillManager skillManager;
    private TierManager tierManager;
    private SubstanceManager substanceManager;
    private AtomManager atomManager;
    private ProgressionDisplayBranch progressionDisplayBranch;

    // Colors
    private MenuColorStruct eyeShownMenuColorStruct;
    private MenuColorStruct eyeHiddenMenuColorStruct;
    private MenuColorStruct lockedMenuColorStruct;

    // Layout
    private DimensionVector2Struct fillSizeDimensionVector2Struct;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.eyeShownMenuColorStruct = new MenuColorStruct(ItemSetting.INVENTORY_EYE_SHOWN_COLOR);
        this.eyeHiddenMenuColorStruct = new MenuColorStruct(ItemSetting.INVENTORY_EYE_HIDDEN_COLOR);
        this.lockedMenuColorStruct = new MenuColorStruct(ItemSetting.INVENTORY_LOCKED_COLOR);

        // Layout
        this.fillSizeDimensionVector2Struct = new DimensionVector2Struct(
                DimensionValueStruct.ofPercent(EngineSetting.PERCENT_MAX),
                DimensionValueStruct.ofPercent(EngineSetting.PERCENT_MAX));
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.inventoryBranch = get(InventoryBranch.class);
        this.inventoryDragBranch = get(InventoryDragBranch.class);
        this.toolTypeManager = get(ToolTypeManager.class);
        this.itemCategoryManager = get(ItemCategoryManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.attributeManager = get(AttributeManager.class);
        this.statManager = get(StatManager.class);
        this.skillManager = get(SkillManager.class);
        this.tierManager = get(TierManager.class);
        this.substanceManager = get(SubstanceManager.class);
        this.atomManager = get(AtomManager.class);
        this.progressionDisplayBranch = get(ProgressionDisplayBranch.class);
    }

    // Populate \\

    void populate(InventorySessionInstance inventorySessionInstance) {

        inventorySessionInstance.getEquipmentMenu().getEntryPoint(
                MenuSetting.ENTRY_INVENTORY_CLOSE_HINT).setFontText(String.format(
                        MenuSetting.INVENTORY_FORMAT_CLOSE_HINT, InputNameUtility.getName(KeyBindings.INVENTORY),
                        InputNameUtility.getName(KeyBindings.PAUSE)));

        EquipmentBoxStruct[] equipmentBoxes = inventorySessionInstance.getInventory().getEquipmentBoxes();
        int rowCount = 0;

        inventorySessionInstance.prepareSlotElements(equipmentBoxes.length);

        for (EquipmentBoxStruct equipmentBoxStruct : equipmentBoxes)
            switch (equipmentBoxStruct.getEquipmentBoard()) {
                case PACK -> injectSlot(
                        inventorySessionInstance, MenuSetting.ENTRY_INVENTORY_BACKPACK_SLOT,
                        MenuSetting.MENU_INVENTORY_EQUIPMENT_SLOT,
                        equipmentBoxStruct).setSizeOverride(fillSizeDimensionVector2Struct);
                case LEFT -> injectSlot(inventorySessionInstance, MenuSetting.ENTRY_INVENTORY_SLOT_COLUMN_A,
                        MenuSetting.MENU_INVENTORY_EQUIPMENT_SLOT, equipmentBoxStruct);
                case RIGHT -> injectSlot(inventorySessionInstance, MenuSetting.ENTRY_INVENTORY_SLOT_COLUMN_B,
                        MenuSetting.MENU_INVENTORY_EQUIPMENT_SLOT, equipmentBoxStruct);
                case ROWS -> injectSlot(inventorySessionInstance, rowCount++ < ItemSetting.INVENTORY_BOX_ROW_LENGTH
                        ? MenuSetting.ENTRY_INVENTORY_RING_ROW_A
                        : MenuSetting.ENTRY_INVENTORY_RING_ROW_B,
                        MenuSetting.MENU_INVENTORY_RING_SLOT, equipmentBoxStruct);
                case NONE -> {
                }
            }
    }

    private ElementInstance injectSlot(
            InventorySessionInstance inventorySessionInstance,
            int entryPoint,
            String masterKey,
            EquipmentBoxStruct equipmentBoxStruct) {

        ElementInstance slotElementInstance = menuManager.inject(
                inventorySessionInstance.getEquipmentMenu(), entryPoint, masterKey,
                slot -> {
                    slot.setOnDragArgOverride(equipmentBoxStruct.getBoxName());

                    ElementInstance eyeElementInstance = slot.findChildById(MenuSetting.ELEMENT_INVENTORY_SLOT_EYE);

                    if (eyeElementInstance != null)
                        eyeElementInstance.setActionArgOverride(equipmentBoxStruct.getBoxName());
                });

        inventorySessionInstance.setSlotElement(equipmentBoxStruct, slotElementInstance);

        return slotElementInstance;
    }

    // Update \\

    void update(InventorySessionInstance inventorySessionInstance) {

        if (!inventorySessionInstance.hasEquipment())
            return;

        InventoryHandle inventoryHandle = inventorySessionInstance.getInventory();
        ContainerInstance backpackContainerInstance = inventoryHandle.getBackpackContainer();
        int contentRevision =
                backpackContainerInstance != null
                        ? backpackContainerInstance.getRevision()
                        : EngineSetting.INDEX_NOT_FOUND;

        if (inventoryHandle.getRevision() != inventorySessionInstance.getShownRevision()
                || contentRevision != inventorySessionInstance.getShownContentRevision()) {

            refreshSlots(inventorySessionInstance);
            inventorySessionInstance.setShownRevision(inventoryHandle.getRevision());
            inventorySessionInstance.setShownContentRevision(contentRevision);
            inventorySessionInstance.invalidateDetails();
        }

        EntityInstance playerEntityInstance = inventorySessionInstance.getPlayer();
        int statRevision = progressionDisplayBranch.getDisplayRevision(playerEntityInstance);
        double progress = playerEntityInstance.getProgressionHandle().getProgress();

        if (statRevision != inventorySessionInstance.getShownStatRevision()
                || progress != inventorySessionInstance.getShownProgress()) {
            refreshStats(inventorySessionInstance);
            inventorySessionInstance.setShownStatRevision(statRevision);
            inventorySessionInstance.setShownProgress(progress);
        }

        if (!inventorySessionInstance.isDetailsShown()
                || inventorySessionInstance.getHoveredItem() != inventorySessionInstance.getDetailedItem())
            showDetails(inventorySessionInstance, inventorySessionInstance.getHoveredItem());
    }

    // Slots \\

    private void refreshSlots(InventorySessionInstance inventorySessionInstance) {

        InventoryHandle inventoryHandle = inventorySessionInstance.getInventory();

        for (EquipmentBoxStruct equipmentBoxStruct : inventoryHandle.getEquipmentBoxes()) {

            ElementInstance slotElementInstance = inventorySessionInstance.getSlotElement(equipmentBoxStruct);

            if (slotElementInstance == null)
                continue;

            slotElementInstance.findChildById(
                    MenuSetting.ELEMENT_INVENTORY_SLOT_LABEL).setFontText(inventoryHandle.hasItem(equipmentBoxStruct)
                            ? MenuSetting.INVENTORY_TEXT_NONE
                            : equipmentBoxStruct.getLabel());

            if (!equipmentBoxStruct.isHideable())
                continue;

            boolean hidden = inventoryHandle.isHidden(equipmentBoxStruct);

            slotElementInstance.findChildById(MenuSetting.ELEMENT_INVENTORY_EYE_OPEN)
                    .setColorOverride(hidden ? eyeHiddenMenuColorStruct : eyeShownMenuColorStruct);
            slotElementInstance.findChildById(MenuSetting.ELEMENT_INVENTORY_EYE_CLOSED)
                    .setColorOverride(hidden ? eyeShownMenuColorStruct : eyeHiddenMenuColorStruct);
        }
    }

    public void dragSlot(String boxName, WindowInstance windowInstance) {

        InventorySessionInstance inventorySessionInstance = inventoryBranch.getSession(windowInstance);

        if (inventorySessionInstance == null || !inventorySessionInstance.hasEquipment()
                || inventorySessionInstance.getDragMode() != InventoryDragMode.NONE)
            return;

        EquipmentBoxStruct equipmentBoxStruct = inventorySessionInstance.getInventory().findBox(boxName);

        if (equipmentBoxStruct != null)
            inventoryDragBranch.pickUpFromBox(inventorySessionInstance, equipmentBoxStruct);
    }

    public void toggleSlot(String boxName, WindowInstance windowInstance) {

        InventorySessionInstance inventorySessionInstance = inventoryBranch.getSession(windowInstance);

        if (inventorySessionInstance == null || !inventorySessionInstance.hasEquipment())
            return;

        InventoryHandle inventoryHandle = inventorySessionInstance.getInventory();
        EquipmentBoxStruct equipmentBoxStruct = inventoryHandle.findBox(boxName);

        if (equipmentBoxStruct != null)
            inventoryHandle.setHidden(equipmentBoxStruct, !inventoryHandle.isHidden(equipmentBoxStruct));
    }

    // Statistics \\

    private void refreshStats(InventorySessionInstance inventorySessionInstance) {

        MenuInstance menuInstance = inventorySessionInstance.getEquipmentMenu();
        EntityInstance playerEntityInstance = inventorySessionInstance.getPlayer();
        InventoryHandle inventoryHandle = inventorySessionInstance.getInventory();

        menuManager.ejectAll(menuInstance, MenuSetting.ENTRY_INVENTORY_STATS);

        injectStatHeader(menuInstance, MenuSetting.INVENTORY_STAT_SECTION_CHARACTER);
        injectStatRow(
                menuInstance, MenuSetting.INVENTORY_STAT_LEVEL, String.valueOf(playerEntityInstance.getLevel()));
        injectStatRow(menuInstance, MenuSetting.INVENTORY_STAT_EXPERIENCE,
                progressionDisplayBranch.formatExperience(playerEntityInstance));
        injectStatRow(menuInstance, MenuSetting.INVENTORY_STAT_PROFESSION,
                progressionDisplayBranch.formatProfession(playerEntityInstance));

        if (playerEntityInstance.getProgressionHandle().getUnspentPoints() > 0)
            injectStatRow(menuInstance, MenuSetting.INVENTORY_STAT_UNSPENT,
                    String.valueOf(playerEntityInstance.getProgressionHandle().getUnspentPoints()));

        injectStatHeader(menuInstance, MenuSetting.INVENTORY_STAT_SECTION_ATTRIBUTES);

        for (short attributeID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                attributeID < attributeManager.getAttributeIDCount();
                attributeID++) {

            AttributeHandle attributeHandle = attributeManager.getAttributeHandleFromAttributeID(attributeID);

            injectStatRow(menuInstance, attributeHandle.getDisplayName(),
                    String.valueOf(playerEntityInstance.getProgressionHandle().getAttribute(attributeID)));
        }

        injectStatHeader(menuInstance, MenuSetting.INVENTORY_STAT_SECTION_COMBAT);

        for (short statID = EngineSetting.REGISTRY_RESERVED_ID + 1; statID < statManager.getStatIDCount(); statID++) {

            StatHandle statHandle = statManager.getStatHandleFromStatID(statID);

            if (statHandle.isShown())
                injectStatRow(
                        menuInstance, statHandle.getDisplayName(),
                        progressionDisplayBranch.formatStat(playerEntityInstance, statID));
        }

        injectStatHeader(menuInstance, MenuSetting.INVENTORY_STAT_SECTION_LOAD);
        injectStatRow(menuInstance, MenuSetting.INVENTORY_STAT_CARRIED, String.format(
                MenuSetting.INVENTORY_FORMAT_LOAD,
                inventoryHandle.getCarriedWeight(),
                playerEntityInstance.getStat(statManager.getCarryCapacityStatID())));
        injectStatRow(
                menuInstance, MenuSetting.INVENTORY_STAT_ITEMS_WORN, String.valueOf(countWorn(inventoryHandle)));
    }

    private void injectStatHeader(MenuInstance menuInstance, String title) {
        menuManager.inject(
                menuInstance, MenuSetting.ENTRY_INVENTORY_STATS, MenuSetting.MENU_INVENTORY_STAT_HEADER,
                header -> header.setFontText(title));
    }

    private void injectStatRow(MenuInstance menuInstance, String name, String value) {
        menuManager.inject(
                menuInstance, MenuSetting.ENTRY_INVENTORY_STATS, MenuSetting.MENU_INVENTORY_STAT_ROW,
                row -> {
                    row.findChildById(MenuSetting.ELEMENT_INVENTORY_STAT_NAME).setFontText(name);
                    row.findChildById(MenuSetting.ELEMENT_INVENTORY_STAT_VALUE).setFontText(value);
                });
    }

    private int countWorn(InventoryHandle inventoryHandle) {

        int count = 0;

        for (EquipmentBoxStruct equipmentBoxStruct : inventoryHandle.getEquipmentBoxes())
            if (inventoryHandle.hasItem(equipmentBoxStruct))
                count++;

        return count;
    }

    // Details \\

    private void showDetails(InventorySessionInstance inventorySessionInstance, ItemInstance itemInstance) {

        MenuInstance menuInstance = inventorySessionInstance.getEquipmentMenu();

        menuManager.ejectAll(menuInstance, MenuSetting.ENTRY_INVENTORY_DETAILS);
        inventorySessionInstance.setDetailedItem(itemInstance);

        if (itemInstance == null) {
            injectDetail(
                    menuInstance, MenuSetting.MENU_INVENTORY_DETAIL_LINE,
                    MenuSetting.INVENTORY_TEXT_NO_SELECTION);
            return;
        }

        ItemDefinitionHandle itemDefinitionHandle = itemInstance.getItemDefinitionHandle();
        ItemShapeStruct itemShapeStruct = itemDefinitionHandle.getShape();

        menuManager.inject(
                menuInstance, MenuSetting.ENTRY_INVENTORY_DETAILS, MenuSetting.MENU_INVENTORY_DETAIL_TITLE,
                title -> {
                    MenuColorStruct tierMenuColorStruct =
                            progressionDisplayBranch.getTierColor(itemInstance.getTierID());

                    title.setFontText(itemDefinitionHandle.getDisplayName());

                    if (tierMenuColorStruct != null)
                        title.setColorOverride(tierMenuColorStruct);
                });
        injectDetail(menuInstance, MenuSetting.MENU_INVENTORY_DETAIL_LINE, toKindText(itemDefinitionHandle));

        if (itemDefinitionHandle.isGear())
            injectGearDetails(inventorySessionInstance, itemInstance);

        injectDetail(menuInstance, MenuSetting.MENU_INVENTORY_DETAIL_LINE, String.format(
                MenuSetting.INVENTORY_FORMAT_ITEM_WEIGHT, itemInstance.getTotalWeight(),
                itemShapeStruct.getSizeX(), itemShapeStruct.getSizeY(), itemShapeStruct.getSizeZ()));

        if (itemDefinitionHandle.isContainer()) {

            Vector3Int space = itemDefinitionHandle.getContainerSpace().getSize();

            injectDetail(menuInstance, MenuSetting.MENU_INVENTORY_DETAIL_LINE, String.format(
                    MenuSetting.INVENTORY_FORMAT_ITEM_SPACE, space.x, space.y, space.z));
        }

        if (itemDefinitionHandle.isStackable())
            injectDetail(
                    menuInstance, MenuSetting.MENU_INVENTORY_DETAIL_LINE,
                    String.format(
                            MenuSetting.INVENTORY_FORMAT_ITEM_STACK, itemInstance.getStackCount(),
                            itemDefinitionHandle.getStackSize()));

        if (itemDefinitionHandle.isTool())
            injectDetail(
                    menuInstance, MenuSetting.MENU_INVENTORY_DETAIL_LINE,
                    String.format(
                            MenuSetting.INVENTORY_FORMAT_ITEM_TOOL,
                            toolTypeManager.getToolTypeHandleFromToolTypeID(
                                    itemDefinitionHandle.getToolTypeID()).getLocalName(),
                            itemDefinitionHandle.getToolTier()));

        ValueMapStruct statsValueMapStruct = itemDefinitionHandle.getStats();

        for (int i = 0; i < statsValueMapStruct.size(); i++)
            injectItemStat(
                    menuInstance, itemInstance, statsValueMapStruct.getID(i),
                    MenuSetting.INVENTORY_FORMAT_ITEM_STAT);

        for (int i = 0; i < itemInstance.getBonusCount(); i++)
            injectItemStat(
                    menuInstance, itemInstance, itemInstance.getBonusStatID(i),
                    MenuSetting.INVENTORY_FORMAT_ITEM_BONUS);

        if (itemDefinitionHandle.isServing())
            injectServingDetails(menuInstance, itemDefinitionHandle.getServing());

        injectMakeupDetails(menuInstance, itemDefinitionHandle.getMakeup());

        if (!itemDefinitionHandle.getDescription().isEmpty())
            injectDetail(
                    menuInstance, MenuSetting.MENU_INVENTORY_DETAIL_TEXT, itemDefinitionHandle.getDescription());
    }

    private void injectGearDetails(InventorySessionInstance inventorySessionInstance, ItemInstance itemInstance) {

        MenuInstance menuInstance = inventorySessionInstance.getEquipmentMenu();
        ItemDefinitionHandle itemDefinitionHandle = itemInstance.getItemDefinitionHandle();
        boolean wieldable = !inventorySessionInstance.getInventory().isAboveWieldLevel(itemInstance);

        if (itemInstance.getTierID() != ProgressionSetting.TIER_NONE) {

            TierHandle tierHandle = tierManager.getTierHandleFromTierID(itemInstance.getTierID());

            injectDetail(menuInstance, MenuSetting.MENU_INVENTORY_DETAIL_LINE, String.format(
                    MenuSetting.INVENTORY_FORMAT_ITEM_TIER, tierHandle.getDisplayName()));
        }

        menuManager.inject(
                menuInstance, MenuSetting.ENTRY_INVENTORY_DETAILS, MenuSetting.MENU_INVENTORY_DETAIL_LINE,
                line -> {
                    line.setFontText(wieldable
                            ? String.format(MenuSetting.INVENTORY_FORMAT_ITEM_LEVEL, itemInstance.getLevel())
                            : String.format(
                                    MenuSetting.INVENTORY_FORMAT_ITEM_LEVEL_LOCKED,
                                    itemInstance.getLevel(),
                                    progressionManager.getRequiredLevel(itemInstance.getLevel())));

                    if (!wieldable)
                        line.setColorOverride(lockedMenuColorStruct);
                });
        injectDetail(menuInstance, MenuSetting.MENU_INVENTORY_DETAIL_LINE, String.format(
                MenuSetting.INVENTORY_FORMAT_ITEM_CONDITION,
                itemInstance.getCondition() * EngineSetting.PERCENT_MAX,
                progressionDisplayBranch.resolveConditionWord(itemInstance.getCondition())));

        if (itemDefinitionHandle.hasSkill())
            injectDetail(menuInstance, MenuSetting.MENU_INVENTORY_DETAIL_LINE, String.format(
                    MenuSetting.INVENTORY_FORMAT_ITEM_SKILL,
                    skillManager.getSkillHandleFromSkillID(itemDefinitionHandle.getSkillID()).getDisplayName()));
    }

    private void injectServingDetails(MenuInstance menuInstance, ItemServingStruct itemServingStruct) {

        ValueMapStruct statsValueMapStruct = itemServingStruct.getStats();

        if (itemServingStruct.getHealthShare() > 0f)
            injectDetail(menuInstance, MenuSetting.MENU_INVENTORY_DETAIL_LINE, String.format(
                    MenuSetting.INVENTORY_FORMAT_ITEM_HEALTH,
                    itemServingStruct.getHealthShare() * EngineSetting.PERCENT_MAX,
                    itemServingStruct.getHealthSeconds()));

        for (int i = 0; i < statsValueMapStruct.size(); i++)
            injectDetail(menuInstance, MenuSetting.MENU_INVENTORY_DETAIL_LINE, String.format(
                    MenuSetting.INVENTORY_FORMAT_ITEM_LENDS,
                    statManager.getStatHandleFromStatID(statsValueMapStruct.getID(i)).getDisplayName(),
                    progressionDisplayBranch.formatStatValue(
                            statsValueMapStruct.getID(i), statsValueMapStruct.getValue(i), 1),
                    itemServingStruct.getLastingSeconds() / EngineSetting.SECONDS_PER_MINUTE));
    }

    private void injectMakeupDetails(MenuInstance menuInstance, ValueMapStruct makeupValueMapStruct) {

        ValueMapStruct atomsValueMapStruct = substanceManager.resolveAtoms(makeupValueMapStruct);

        injectShares(
                menuInstance, MenuSetting.INVENTORY_FORMAT_ITEM_MAKEUP, makeupValueMapStruct,
                makeupValueMapStruct.size() == 1
                        ? toPureText(makeupValueMapStruct.getID(0))
                        : toSharesText(makeupValueMapStruct, this::toSubstanceText));

        if (atomsValueMapStruct.size() > 1)
            injectShares(
                    menuInstance, MenuSetting.INVENTORY_FORMAT_ITEM_ATOMS, atomsValueMapStruct,
                    toSharesText(atomsValueMapStruct, this::toAtomText));
    }

    private void injectShares(
            MenuInstance menuInstance,
            String format,
            ValueMapStruct sharesValueMapStruct,
            String sharesText) {
        injectDetail(
                menuInstance,
                sharesValueMapStruct.size() < MenuSetting.INVENTORY_ITEM_SHARES_LISTED
                        ? MenuSetting.MENU_INVENTORY_DETAIL_LINE
                        : MenuSetting.MENU_INVENTORY_DETAIL_TEXT,
                String.format(format, sharesText));
    }

    private void injectItemStat(MenuInstance menuInstance, ItemInstance itemInstance, short statID, String format) {
        injectDetail(menuInstance, MenuSetting.MENU_INVENTORY_DETAIL_LINE, String.format(
                format,
                statManager.getStatHandleFromStatID(statID).getDisplayName(),
                progressionDisplayBranch.formatItemStat(itemInstance, statID)));
    }

    private void injectDetail(MenuInstance menuInstance, String masterKey, String text) {
        menuManager.inject(
                menuInstance, MenuSetting.ENTRY_INVENTORY_DETAILS, masterKey,
                line -> line.setFontText(text));
    }

    // Text \\

    private String toKindText(ItemDefinitionHandle itemDefinitionHandle) {

        String categoryText = itemCategoryManager.getItemCategoryHandleFromItemCategoryID(
                itemDefinitionHandle.getItemCategoryID()).getDisplayName();

        if (!itemDefinitionHandle.hasFit() || itemDefinitionHandle.getFitHandle().getDisplayName().isEmpty())
            return categoryText;

        return String.format(
                MenuSetting.INVENTORY_FORMAT_ITEM_KIND, categoryText,
                itemDefinitionHandle.getFitHandle().getDisplayName());
    }

    private String toPureText(short substanceID) {

        SubstanceHandle substanceHandle = substanceManager.getSubstanceHandleFromSubstanceID(substanceID);

        return substanceHandle.hasFormula()
                ? String.format(
                        MenuSetting.INVENTORY_FORMAT_ITEM_PURE, substanceHandle.getDisplayName(),
                        substanceHandle.getFormula())
                : substanceHandle.getDisplayName();
    }

    private String toSharesText(ValueMapStruct sharesValueMapStruct, IntFunction<String> nameResolver) {

        StringBuilder stringBuilder = new StringBuilder();
        int listedCount = Math.min(sharesValueMapStruct.size(), MenuSetting.INVENTORY_ITEM_SHARES_LISTED);

        for (int i = 0; i < listedCount; i++) {

            if (i > 0)
                stringBuilder.append(MenuSetting.INVENTORY_ITEM_SHARE_SEPARATOR);

            stringBuilder.append(String.format(
                    MenuSetting.INVENTORY_FORMAT_ITEM_SHARE,
                    sharesValueMapStruct.getValue(i) * EngineSetting.PERCENT_MAX,
                    nameResolver.apply(sharesValueMapStruct.getID(i))));
        }

        return stringBuilder.toString();
    }

    private String toSubstanceText(int substanceID) {
        return substanceManager.getSubstanceHandleFromSubstanceID((short) substanceID).getDisplayName();
    }

    private String toAtomText(int atomID) {
        return atomManager.getAtomHandleFromAtomID((short) atomID).getAtomName();
    }
}

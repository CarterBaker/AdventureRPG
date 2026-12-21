package application.bootstrap.menupipeline.menueventsmanager.menus.inventory;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.EquipmentType;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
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
import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.InputNameUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.settings.KeyBindings;
import engine.util.mathematics.vectors.Vector3Int;

public class InventoryEquipmentBranch extends BranchPackage {

    /*
     * Fills and keeps the equipment board: a column of slots down each side of
     * the preview window set into it, the backpack slot under the first, the
     * ten ring slots in two rows of five under the preview, and the statistics
     * box beside them. The character faces out of its preview, so the slots
     * for its right side stand in the screen's left column. Every slot but a
     * ring carries an eye that shows or hides its item on the character. Slots
     * are redrawn only when the inventory or the backpack's contents change,
     * and the statistics — level, experience and profession, every attribute,
     * every stat the character page shows, and the load carried — only when
     * the character or its progress through its level does; the details under
     * the statistics follow whatever item the cursor points at, its name
     * tinted by its tier, with its level, condition, skill and every stat it
     * lends at its own level. A container opened where it lies shows no board.
     */

    // Internal
    private MenuManager menuManager;
    private InventoryBranch inventoryBranch;
    private InventoryDragBranch inventoryDragBranch;
    private ToolTypeManager toolTypeManager;
    private ProgressionManager progressionManager;
    private AttributeManager attributeManager;
    private StatManager statManager;
    private SkillManager skillManager;
    private TierManager tierManager;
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
        this.progressionManager = get(ProgressionManager.class);
        this.attributeManager = get(AttributeManager.class);
        this.statManager = get(StatManager.class);
        this.skillManager = get(SkillManager.class);
        this.tierManager = get(TierManager.class);
        this.progressionDisplayBranch = get(ProgressionDisplayBranch.class);
    }

    // Populate \\

    void populate(InventorySessionInstance inventorySessionInstance) {

        inventorySessionInstance.getEquipmentMenu().getEntryPoint(
                MenuSetting.ENTRY_INVENTORY_CLOSE_HINT).setFontText(String.format(
                        MenuSetting.INVENTORY_FORMAT_CLOSE_HINT, InputNameUtility.getName(KeyBindings.INVENTORY),
                        InputNameUtility.getName(KeyBindings.PAUSE)));

        injectSlot(
                inventorySessionInstance, MenuSetting.ENTRY_INVENTORY_BACKPACK_SLOT,
                MenuSetting.MENU_INVENTORY_EQUIPMENT_SLOT,
                EquipmentSlot.BACKPACK).setSizeOverride(fillSizeDimensionVector2Struct);

        for (EquipmentSlot equipmentSlot : MenuSetting.INVENTORY_EQUIPMENT_COLUMN_A)
            injectSlot(inventorySessionInstance, MenuSetting.ENTRY_INVENTORY_SLOT_COLUMN_A,
                    MenuSetting.MENU_INVENTORY_EQUIPMENT_SLOT, equipmentSlot);

        for (EquipmentSlot equipmentSlot : MenuSetting.INVENTORY_EQUIPMENT_COLUMN_B)
            injectSlot(inventorySessionInstance, MenuSetting.ENTRY_INVENTORY_SLOT_COLUMN_B,
                    MenuSetting.MENU_INVENTORY_EQUIPMENT_SLOT, equipmentSlot);

        int ringCount = 0;

        for (EquipmentSlot equipmentSlot : EquipmentSlot.VALUES)
            if (equipmentSlot.getEquipmentType() == EquipmentType.RING)
                injectSlot(inventorySessionInstance, ringCount++ < ItemSetting.INVENTORY_RING_ROW_LENGTH
                        ? MenuSetting.ENTRY_INVENTORY_RING_ROW_A
                        : MenuSetting.ENTRY_INVENTORY_RING_ROW_B,
                        MenuSetting.MENU_INVENTORY_RING_SLOT, equipmentSlot);
    }

    private ElementInstance injectSlot(
            InventorySessionInstance inventorySessionInstance,
            int entryPoint,
            String masterKey,
            EquipmentSlot equipmentSlot) {

        ElementInstance slotElementInstance = menuManager.inject(
                inventorySessionInstance.getEquipmentMenu(), entryPoint, masterKey,
                slot -> {
                    slot.setOnDragArgOverride(equipmentSlot.name());

                    ElementInstance eyeElementInstance = slot.findChildById(MenuSetting.ELEMENT_INVENTORY_SLOT_EYE);

                    if (eyeElementInstance != null)
                        eyeElementInstance.setActionArgOverride(equipmentSlot.name());
                });

        inventorySessionInstance.setSlotElement(equipmentSlot, slotElementInstance);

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

        for (EquipmentSlot equipmentSlot : EquipmentSlot.VALUES) {

            ElementInstance slotElementInstance = inventorySessionInstance.getSlotElement(equipmentSlot);

            slotElementInstance.findChildById(
                    MenuSetting.ELEMENT_INVENTORY_SLOT_LABEL).setFontText(inventoryHandle.hasItem(equipmentSlot)
                            ? MenuSetting.INVENTORY_TEXT_NONE
                            : toSlotTitle(equipmentSlot));

            if (!equipmentSlot.isHideable())
                continue;

            boolean hidden = inventoryHandle.isHidden(equipmentSlot);

            slotElementInstance.findChildById(MenuSetting.ELEMENT_INVENTORY_EYE_OPEN)
                    .setColorOverride(hidden ? eyeHiddenMenuColorStruct : eyeShownMenuColorStruct);
            slotElementInstance.findChildById(MenuSetting.ELEMENT_INVENTORY_EYE_CLOSED)
                    .setColorOverride(hidden ? eyeShownMenuColorStruct : eyeHiddenMenuColorStruct);
        }
    }

    public void dragSlot(String equipmentSlotName, WindowInstance windowInstance) {

        InventorySessionInstance inventorySessionInstance = inventoryBranch.getSession(windowInstance);

        if (inventorySessionInstance == null || !inventorySessionInstance.hasEquipment()
                || inventorySessionInstance.getDragMode() != InventoryDragMode.NONE)
            return;

        inventoryDragBranch.pickUpFromSlot(inventorySessionInstance, EquipmentSlot.valueOf(equipmentSlotName));
    }

    public void toggleSlot(String equipmentSlotName, WindowInstance windowInstance) {

        InventorySessionInstance inventorySessionInstance = inventoryBranch.getSession(windowInstance);

        if (inventorySessionInstance == null || !inventorySessionInstance.hasEquipment())
            return;

        EquipmentSlot equipmentSlot = EquipmentSlot.valueOf(equipmentSlotName);
        InventoryHandle inventoryHandle = inventorySessionInstance.getInventory();

        inventoryHandle.setHidden(equipmentSlot, !inventoryHandle.isHidden(equipmentSlot));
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

        for (EquipmentSlot equipmentSlot : EquipmentSlot.VALUES)
            if (inventoryHandle.hasItem(equipmentSlot))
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

        injectDetail(menuInstance, MenuSetting.MENU_INVENTORY_DETAIL_LINE,
                String.format(MenuSetting.INVENTORY_FORMAT_ITEM_WEIGHT, itemInstance.getTotalWeight()));
        injectDetail(
                menuInstance, MenuSetting.MENU_INVENTORY_DETAIL_LINE,
                String.format(
                        MenuSetting.INVENTORY_FORMAT_ITEM_SIZE, itemShapeStruct.getSizeX(),
                        itemShapeStruct.getSizeY(), itemShapeStruct.getSizeZ()));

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

        if (itemDefinitionHandle.isTwoHanded())
            injectDetail(
                    menuInstance, MenuSetting.MENU_INVENTORY_DETAIL_LINE, MenuSetting.INVENTORY_TEXT_TWO_HANDED);

        ValueMapStruct statsValueMapStruct = itemDefinitionHandle.getStats();

        for (int i = 0; i < statsValueMapStruct.size(); i++)
            injectItemStat(
                    menuInstance, itemInstance, statsValueMapStruct.getID(i),
                    MenuSetting.INVENTORY_FORMAT_ITEM_STAT);

        for (int i = 0; i < itemInstance.getBonusCount(); i++)
            injectItemStat(
                    menuInstance, itemInstance, itemInstance.getBonusStatID(i),
                    MenuSetting.INVENTORY_FORMAT_ITEM_BONUS);

        if (!itemDefinitionHandle.getDescription().isEmpty())
            injectDetail(
                    menuInstance, MenuSetting.MENU_INVENTORY_DETAIL_LINE, itemDefinitionHandle.getDescription());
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

        if (itemDefinitionHandle.getEquipmentType() == EquipmentType.NONE)
            return itemDefinitionHandle.getCategory().getTitle();

        return String.format(
                MenuSetting.INVENTORY_FORMAT_ITEM_KIND,
                itemDefinitionHandle.getCategory().getTitle(),
                toTitle(itemDefinitionHandle.getEquipmentType().name()));
    }

    private String toTitle(String enumName) {
        return enumName.charAt(0) + enumName.substring(1).toLowerCase();
    }

    private String toSlotTitle(EquipmentSlot equipmentSlot) {
        return switch (equipmentSlot) {
            case BACKPACK -> MenuSetting.INVENTORY_SLOT_BACKPACK;
            case HEAD -> MenuSetting.INVENTORY_SLOT_HEAD;
            case CLOAK -> MenuSetting.INVENTORY_SLOT_CLOAK;
            case CHEST -> MenuSetting.INVENTORY_SLOT_CHEST;
            case SHIRT -> MenuSetting.INVENTORY_SLOT_SHIRT;
            case BELT -> MenuSetting.INVENTORY_SLOT_BELT;
            case PANTS -> MenuSetting.INVENTORY_SLOT_PANTS;
            case RIGHT_SHOULDER -> MenuSetting.INVENTORY_SLOT_RIGHT_SHOULDER;
            case LEFT_SHOULDER -> MenuSetting.INVENTORY_SLOT_LEFT_SHOULDER;
            case RIGHT_ARM -> MenuSetting.INVENTORY_SLOT_RIGHT_ARM;
            case LEFT_ARM -> MenuSetting.INVENTORY_SLOT_LEFT_ARM;
            case RIGHT_GLOVE -> MenuSetting.INVENTORY_SLOT_RIGHT_GLOVE;
            case LEFT_GLOVE -> MenuSetting.INVENTORY_SLOT_LEFT_GLOVE;
            case RIGHT_LEG -> MenuSetting.INVENTORY_SLOT_RIGHT_LEG;
            case LEFT_LEG -> MenuSetting.INVENTORY_SLOT_LEFT_LEG;
            case RIGHT_FOOT -> MenuSetting.INVENTORY_SLOT_RIGHT_FOOT;
            case LEFT_FOOT -> MenuSetting.INVENTORY_SLOT_LEFT_FOOT;
            case MAIN_HAND -> MenuSetting.INVENTORY_SLOT_MAIN_HAND;
            case OFF_HAND -> MenuSetting.INVENTORY_SLOT_OFF_HAND;
            default -> MenuSetting.INVENTORY_SLOT_RING;
        };
    }
}

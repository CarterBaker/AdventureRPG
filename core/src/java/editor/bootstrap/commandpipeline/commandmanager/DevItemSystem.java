package editor.bootstrap.commandpipeline.commandmanager;

import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.itempipeline.itempattern.ItemPatternHandle;
import application.bootstrap.menupipeline.menueventsmanager.menus.inventory.InventoryBranch;
import application.bootstrap.progressionpipeline.tiermanager.TierManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.commandpipeline.CommandSetting;
import engine.root.SystemPackage;

public class DevItemSystem extends SystemPackage {

    /*
     * Hands items to this Dev window's player for testing. Driven by the
     * command console's give command, which names an item by its full name
     * or by a local or display name only one item carries. While the cursor
     * is over this window's open inventory the new item lands where it
     * points — a bag view, a slot, or a list — exactly as if it had been
     * carried there, which is what dropping an item tile from the command
     * console does. An item
     * made to a pattern comes in a look of any gear tier, so each one given shows
     * another. Otherwise it is packed into a worn backpack when it has
     * room and held in a free hand, exactly as picking it up would; a
     * free-flying window has no character to receive it.
     */

    // Internal
    private PlayerManager playerManager;
    private ItemDefinitionManager itemDefinitionManager;
    private ItemManager itemManager;
    private TierManager tierManager;
    private InventoryBranch inventoryBranch;

    // Internal \\

    @Override
    protected void get() {

        this.playerManager = get(PlayerManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.itemManager = get(ItemManager.class);
        this.tierManager = get(TierManager.class);
        this.inventoryBranch = get(InventoryBranch.class);
    }

    // Management \\

    public void giveItem(String itemQuery) {

        WindowInstance windowInstance = context.getWindow();
        int windowID = windowInstance.getWindowID();
        ItemDefinitionHandle itemDefinitionHandle = itemDefinitionManager.findItemHandle(itemQuery);

        if (itemDefinitionHandle == null) {
            errorLog(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_ITEM_UNKNOWN + itemQuery);
            return;
        }

        if (!playerManager.hasPlayerForWindow(windowID) || playerManager.isFreeCameraForWindow(windowID)) {
            errorLog(
                    windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_ITEM_NO_CHARACTER
                    + itemDefinitionHandle.getDisplayName());
            return;
        }

        InventoryHandle inventoryHandle = playerManager.getPlayerForWindow(windowID).getInventoryHandle();
        ItemInstance itemInstance = itemManager.createItem(itemDefinitionHandle);

        if (itemDefinitionHandle.hasItemPattern())
            itemInstance.setLook(rollLook(itemDefinitionHandle.getItemPatternHandle()));

        if (inventoryBranch.receiveItem(windowInstance, itemInstance) || inventoryHandle.give(itemInstance))
            log(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_ITEM_GIVEN
            + itemDefinitionHandle.getDisplayName());
        else
            errorLog(
            windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_ITEM_NO_ROOM
            + itemDefinitionHandle.getDisplayName());
    }

    private long rollLook(ItemPatternHandle itemPatternHandle) {

        ThreadLocalRandom threadLocalRandom = ThreadLocalRandom.current();

        return itemPatternHandle.rollLook(
                threadLocalRandom.nextLong(),
                (short) threadLocalRandom.nextInt(tierManager.getTierIDCount()));
    }
}

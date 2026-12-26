package application.bootstrap.menupipeline.menueventsmanager.menus;

import application.bootstrap.craftingpipeline.craftingmanager.CraftingManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menueventsmanager.menus.dialogue.DialogueBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.inventory.InventoryBranch;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.questpipeline.questmanager.QuestManager;
import application.bootstrap.rankpipeline.holding.LandVerdict;
import application.bootstrap.rankpipeline.holdingmanager.HoldingManager;
import application.bootstrap.shoppipeline.shop.ShopInstance;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.InputNameUtility;
import engine.root.BranchPackage;
import engine.settings.KeyBindings;

public class HUDBranch extends BranchPackage {

    /*
     * Runs the play HUD for this context's window: a small cursor at the centre of the screen for as long as the player
     * is in play, and under it the activate key cap while the player faces something the activate binding acts on — a
     * container it can open where it lies, as InventoryBranch decides, a resident it can talk to, as DialogueBranch
     * decides, or a vehicle's helm, sails or anchor, or while it holds a helm it can let go. The key cap carries the
     * binding's current name, so a rebound key shows at once. While the player faces a shop's good, on its shelf or
     * wherever it was left, what it is and what the shop asks for it stand under the cursor, and while it holds a
     * blueprint, whether its design is on the drafting table yet, or a deed to land, whether the ground it stands on
     * may be claimed, each written once as it changes. For a while after something new was written in the notebook it
     * says which key opens it, and after land was claimed that it is the player's. None of the menus ever takes input.
     */

    // Internal
    private MenuManager menuManager;
    private PlayerManager playerManager;
    private InventoryBranch inventoryBranch;
    private DialogueBranch dialogueBranch;
    private ShopManager shopManager;
    private CraftingManager craftingManager;
    private QuestManager questManager;
    private HoldingManager holdingManager;
    private NpcManager npcManager;

    // State
    private MenuInstance crosshairMenuInstance;
    private MenuInstance activateMenuInstance;
    private String keyName;
    private MenuInstance noteMenuInstance;
    private ItemInstance notedItemInstance;
    private int notedCopiedCount;
    private LandVerdict notedLandVerdict;
    private String notedNews;
    private String news;
    private float newsSeconds;

    // Scratch
    private StringBuilder stringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.stringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        // Internal
        this.menuManager = get(MenuManager.class);
        this.playerManager = get(PlayerManager.class);
        this.inventoryBranch = get(InventoryBranch.class);
        this.dialogueBranch = get(DialogueBranch.class);
        this.shopManager = get(ShopManager.class);
        this.craftingManager = get(CraftingManager.class);
        this.questManager = get(QuestManager.class);
        this.holdingManager = get(HoldingManager.class);
        this.npcManager = get(NpcManager.class);
    }

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();
        boolean playing = playerManager.isPlayingForWindow(windowInstance.getWindowID());
        boolean activatable = playing && (inventoryBranch.findOpenableContainer(windowInstance)
                || dialogueBranch.findPartner(windowInstance) != EntitySetting.NPC_TABLE_SLOT_NONE
                || playerManager.isFacingVehicleControlForWindow(windowInstance.getWindowID()));

        this.crosshairMenuInstance =
                showMenu(crosshairMenuInstance, MenuSetting.MENU_HUD_CROSSHAIR, playing, windowInstance);
        this.activateMenuInstance =
                showMenu(activateMenuInstance, MenuSetting.MENU_HUD_ACTIVATE, activatable, windowInstance);

        refreshNote(windowInstance, playing);

        if (activateMenuInstance == null) {
            this.keyName = null;
            return;
        }

        refreshKey();
    }

    // Open / Close \\

    private MenuInstance showMenu(
            MenuInstance menuInstance,
            String menuName,
            boolean shown,
            WindowInstance windowInstance) {

        if (!shown)
            return menuManager.closeMenu(menuInstance);

        return menuInstance != null ? menuInstance : menuManager.openMenu(menuName, windowInstance);
    }

    // Key \\

    private void refreshKey() {

        String name = InputNameUtility.getName(KeyBindings.ACTIVATE);

        if (name.equals(keyName))
            return;

        this.keyName = name;
        activateMenuInstance.getEntryPoint(MenuSetting.ENTRY_HUD_ACTIVATE_KEY).setFontText(name);
    }

    // Note \\

    private void refreshNote(WindowInstance windowInstance, boolean playing) {

        EntityInstance playerEntityInstance =
                playing ? playerManager.getPlayerForWindow(windowInstance.getWindowID()) : null;
        WorldItemInstance worldItemInstance =
                playing ? playerManager.getTargetItemForWindow(windowInstance.getWindowID()) : null;
        ShopInstance shopInstance = worldItemInstance != null && worldItemInstance.hasItemInstance()
                && worldItemInstance.getItemInstance().isUnpaid()
                ? shopManager.findShop(worldItemInstance.getItemInstance().getOwnerIdentity())
                : null;
        ItemInstance itemInstance = shopInstance != null
                ? worldItemInstance.getItemInstance()
                : findHeldPaper(playerEntityInstance);
        LandVerdict landVerdict = shopInstance == null && itemInstance != null
                && itemInstance.getItemDefinitionHandle().isLandDeed()
                ? npcManager.surveyLand(playerEntityInstance, itemInstance.getItemDefinitionHandle().getClaimBlocks())
                : null;
        String shownNews = playing ? findNews(playerEntityInstance) : null;

        if (itemInstance != null)
            shownNews = null;

        this.noteMenuInstance = showMenu(
                noteMenuInstance, MenuSetting.MENU_HUD_NOTE, itemInstance != null || shownNews != null,
                windowInstance);

        if (itemInstance == notedItemInstance && craftingManager.getCopiedCount() == notedCopiedCount
                && landVerdict == notedLandVerdict && shownNews == notedNews)
            return;

        this.notedItemInstance = itemInstance;
        this.notedCopiedCount = craftingManager.getCopiedCount();
        this.notedLandVerdict = landVerdict;
        this.notedNews = shownNews;

        if (noteMenuInstance != null)
            noteMenuInstance.getEntryPoint(MenuSetting.ENTRY_HUD_NOTE).setFontText(
                    describeNote(shopInstance, itemInstance, landVerdict, shownNews, playerEntityInstance));
    }

    private String describeNote(
            ShopInstance shopInstance,
            ItemInstance itemInstance,
            LandVerdict landVerdict,
            String shownNews,
            EntityInstance playerEntityInstance) {

        if (shownNews != null)
            return shownNews;

        if (shopInstance != null)
            return describePrice(shopInstance, itemInstance, playerEntityInstance);

        return landVerdict != null
                ? String.format(landVerdict.getText(), InputNameUtility.getName(KeyBindings.ACTIVATE))
                : describeBlueprint(itemInstance);
    }

    private String findNews(EntityInstance playerEntityInstance) {

        this.newsSeconds = Math.max(0f, newsSeconds - internal.getDeltaTime());

        if (questManager.resolveNotebook(playerEntityInstance).takeWritten())
            tell(String.format(MenuSetting.HUD_WRITTEN_FORMAT, InputNameUtility.getName(KeyBindings.NOTEBOOK)));

        if (holdingManager.takeClaimed())
            tell(MenuSetting.HUD_LAND_CLAIMED);

        return newsSeconds > 0f ? news : null;
    }

    private void tell(String text) {

        this.news = text;
        this.newsSeconds = MenuSetting.HUD_NEWS_SECONDS;
    }

    private ItemInstance findHeldPaper(EntityInstance playerEntityInstance) {

        ItemInstance itemInstance =
                playerEntityInstance != null ? playerEntityInstance.getInventoryHandle().getMainHand() : null;

        return itemInstance != null && !itemInstance.isUnpaid() && (itemInstance.getItemDefinitionHandle().isBlueprint()
                || itemInstance.getItemDefinitionHandle().isLandDeed()) ? itemInstance : null;
    }

    private String describePrice(
            ShopInstance shopInstance,
            ItemInstance itemInstance,
            EntityInstance playerEntityInstance) {

        stringBuilder.setLength(0);
        stringBuilder.append(itemInstance.getItemDefinitionHandle().getDisplayName())
                .append(MenuSetting.HUD_PRICE_SEPARATOR);
        shopManager.appendMoney(
                shopManager.resolvePrice(shopInstance, itemInstance, playerEntityInstance), stringBuilder);

        return stringBuilder.toString();
    }

    private String describeBlueprint(ItemInstance itemInstance) {
        return craftingManager.hasBlueprint(itemInstance.getItemDefinitionHandle().getBlueprint())
                ? MenuSetting.HUD_BLUEPRINT_COPIED
                : String.format(
                        MenuSetting.HUD_BLUEPRINT_FORMAT, InputNameUtility.getName(KeyBindings.ACTIVATE));
    }
}

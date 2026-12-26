package application.bootstrap.menupipeline.menueventsmanager.menus.shop;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.shoppipeline.shop.ShopGoodStruct;
import application.bootstrap.shoppipeline.shop.ShopInstance;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShopBranch extends BranchPackage {

    /*
     * Handles a keeper's list of goods, opened over a talk by DialogueBranch. It lists everything the shop has now, on
     * its shelves or in the back, with what it asks of this customer for each, and what the customer carries to pay
     * with; whatever the customer cannot pay for is written in the colour of a price out of reach. Choosing a good buys
     * it on the spot. Back returns to the talk.
     */

    // Internal
    private MenuManager menuManager;
    private PlayerManager playerManager;
    private ShopManager shopManager;

    // Session
    private MenuInstance shopMenuInstance;
    private ShopInstance shopInstance;

    // Values
    private MenuColorStruct dearMenuColorStruct;

    // Scratch
    private StringBuilder stringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Values
        this.dearMenuColorStruct = new MenuColorStruct(MenuSetting.SHOP_DEAR_COLOR);

        // Scratch
        this.stringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        // Internal
        this.menuManager = get(MenuManager.class);
        this.playerManager = get(PlayerManager.class);
        this.shopManager = get(ShopManager.class);
    }

    // Open / Close \\

    public void openMenu(WindowInstance windowInstance, ShopInstance shopInstance) {

        if (shopMenuInstance != null || shopInstance == null)
            return;

        this.shopInstance = shopInstance;
        this.shopMenuInstance = menuManager.openMenu(MenuSetting.MENU_SHOP, windowInstance);
        shopMenuInstance.getEntryPoint(MenuSetting.ENTRY_SHOP_TITLE)
                .setFontText(shopInstance.getShopHandle().getDisplayName());
        populateGoods();
    }

    public void closeMenu() {

        if (shopMenuInstance == null)
            return;

        this.shopMenuInstance = menuManager.closeMenu(shopMenuInstance);
        this.shopInstance = null;
    }

    // Goods \\

    public void buyGood(String index) {
        if (shopManager.buy(shopInstance, Integer.parseInt(index), getCustomer()))
            populateGoods();
    }

    private void populateGoods() {

        ObjectArrayList<ShopGoodStruct> goods = shopInstance.getGoods();
        int money = shopManager.countMoney(getCustomer());
        boolean empty = true;

        menuManager.ejectAll(shopMenuInstance, MenuSetting.ENTRY_SHOP_LIST);

        for (int i = 0; i < goods.size(); i++) {

            if (goods.get(i).isSold())
                continue;

            injectGood(i, goods.get(i).getItemInstance(), money);
            empty = false;
        }

        if (empty)
            menuManager.inject(shopMenuInstance, MenuSetting.ENTRY_SHOP_LIST, MenuSetting.MENU_SHOP_EMPTY_NOTICE);

        stringBuilder.setLength(0);
        stringBuilder.append(MenuSetting.SHOP_PURSE_PREFIX);
        shopManager.appendMoney(money, stringBuilder);
        shopMenuInstance.getEntryPoint(MenuSetting.ENTRY_SHOP_PURSE).setFontText(stringBuilder.toString());
    }

    private void injectGood(int index, ItemInstance itemInstance, int money) {

        int price = shopManager.resolvePrice(shopInstance, itemInstance, getCustomer());

        stringBuilder.setLength(0);
        stringBuilder.append(itemInstance.getItemDefinitionHandle().getDisplayName());

        if (itemInstance.getStackCount() > 1)
            stringBuilder.append(MenuSetting.SHOP_STACK_PREFIX).append(itemInstance.getStackCount());

        String name = stringBuilder.toString();

        stringBuilder.setLength(0);
        shopManager.appendMoney(price, stringBuilder);

        String asked = stringBuilder.toString();

        menuManager.inject(shopMenuInstance, MenuSetting.ENTRY_SHOP_LIST, MenuSetting.MENU_SHOP_GOOD_ROW, row -> {

            ElementInstance priceElementInstance = row.findChildById(MenuSetting.ELEMENT_SHOP_GOOD_PRICE);

            row.setActionArgOverride(Integer.toString(index));
            row.findChildById(MenuSetting.ELEMENT_SHOP_GOOD_NAME).setFontText(name);
            priceElementInstance.setFontText(asked);

            if (price > money)
                priceElementInstance.setColorOverride(dearMenuColorStruct);
        });
    }

    private EntityInstance getCustomer() {
        return playerManager.getPlayerForWindow(shopMenuInstance.getWindowID());
    }

    // Accessible \\

    public boolean isOpen() {
        return shopMenuInstance != null;
    }
}

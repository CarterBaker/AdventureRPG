package application.bootstrap.shoppipeline.shopmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.kingdompipeline.kingdommanager.KingdomManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.savepipeline.SaveSetting;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.shoppipeline.ShopSetting;
import application.bootstrap.shoppipeline.shop.ShopGoodStruct;
import application.bootstrap.shoppipeline.shop.ShopHandle;
import application.bootstrap.shoppipeline.shop.ShopInstance;
import application.bootstrap.shoppipeline.shop.ShopLineStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;

class ShopStockBranch extends BranchPackage {

    /*
     * What a shop has to sell and to spend, for ShopManager. Each line of a shop's stock has its places, and each place
     * is filled anew every so many days, by its own phase of them, with a good drawn from the shop's identity, the
     * place and the span — so a shop holds the same goods for everyone until they change, and nothing of it is kept.
     * Only a good that was sold or taken is remembered in the world's saves, until the day its place is filled again.
     * The till is drawn the same way, and only what play added to it or took from it is kept, until it is filled again.
     * Shelves and tills are fuller the better off the province was on the day they were filled.
     */

    // Internal
    private ClockManager clockManager;
    private KingdomManager kingdomManager;
    private SaveManager saveManager;
    private ItemManager itemManager;
    private ProgressionManager progressionManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.kingdomManager = get(KingdomManager.class);
        this.saveManager = get(SaveManager.class);
        this.itemManager = get(ItemManager.class);
        this.progressionManager = get(ProgressionManager.class);
    }

    // Stock \\

    void stock(ShopInstance shopInstance) {

        ShopLineStruct[] lines = shopInstance.getShopHandle().getLines();
        double day = clockManager.getCalendarDay();
        double changeDay = Double.POSITIVE_INFINITY;

        shopInstance.getGoods().clear();

        for (int i = 0; i < lines.length; i++)
            for (int place = 0; place < lines[i].getCountMax(); place++)
                changeDay = Math.min(changeDay, stockPlace(shopInstance, lines[i], place, day));

        shopInstance.setChangeDay(changeDay);
    }

    private double stockPlace(ShopInstance shopInstance, ShopLineStruct shopLineStruct, int place, double day) {

        long identity = IdentityUtility.fromPossession(
                shopInstance.getIdentity(), shopLineStruct.getNameSeed(), place);
        double phase = resolvePhase(identity, shopLineStruct.getDays());
        long span = (long) Math.floor((day + phase) / shopLineStruct.getDays());
        double replacedDay = (span + 1) * (double) shopLineStruct.getDays() - phase;
        long seed = resolveSpanSeed(identity, span, ShopSetting.SHOP_STOCK_SALT);

        if (place >= shopLineStruct.getCountMin()
                && BiomeFieldUtility.hash01(seed ^ ShopSetting.SHOP_CHANCE_SALT) >= shopLineStruct.getChance()
                        * resolvePlenty(shopInstance, replacedDay - shopLineStruct.getDays()))
            return replacedDay;

        ItemDefinitionHandle itemDefinitionHandle = shopLineStruct.drawItem(
                BiomeFieldUtility.hash01(seed ^ ShopSetting.SHOP_GOOD_SALT));

        shopInstance.getGoods().add(new ShopGoodStruct(
                identity,
                replacedDay,
                itemDefinitionHandle,
                isGone(shopInstance.getWorldHandle(), identity, day)
                        ? null
                        : createGood(shopInstance, itemDefinitionHandle, shopLineStruct.getStack(), seed)));

        return replacedDay;
    }

    private boolean isGone(WorldHandle worldHandle, long identity, double day) {

        double replacedDay = saveManager.getReplacedDay(worldHandle, identity);

        if (replacedDay == SaveSetting.WORLD_MEMORY_NEVER_TAKEN)
            return false;

        if (day < replacedDay)
            return true;

        saveManager.forgetTaken(worldHandle, identity);

        return false;
    }

    private ItemInstance createGood(
            ShopInstance shopInstance,
            ItemDefinitionHandle itemDefinitionHandle,
            int stack,
            long seed) {

        ShopHandle shopHandle = shopInstance.getShopHandle();
        ItemInstance itemInstance = itemManager.createStack(itemDefinitionHandle, stack);

        progressionManager.forgeGear(
                itemInstance,
                draw(shopHandle.getLevelMin(), shopHandle.getLevelMax(), seed ^ ShopSetting.SHOP_LEVEL_SALT),
                0f,
                shopHandle.getTierBias(),
                seed);
        itemInstance.setOwnerIdentity(shopInstance.getIdentity());

        return itemInstance;
    }

    void take(ShopInstance shopInstance, ShopGoodStruct shopGoodStruct) {

        saveManager.recordTaken(
                shopInstance.getWorldHandle(),
                shopGoodStruct.getIdentity(),
                clockManager.getCalendarDay(),
                shopGoodStruct.getReplacedDay());
        shopGoodStruct.sell();
    }

    // Till \\

    int getTill(ShopInstance shopInstance) {

        ShopHandle shopHandle = shopInstance.getShopHandle();
        double day = clockManager.getCalendarDay();
        double phase = resolvePhase(shopInstance.getIdentity(), shopHandle.getTillDays());
        long span = (long) Math.floor((day + phase) / shopHandle.getTillDays());

        return Math.max(0, Math.round(draw(
                shopHandle.getTillMin(),
                shopHandle.getTillMax(),
                resolveSpanSeed(shopInstance.getIdentity(), span, ShopSetting.SHOP_TILL_SALT))
                * resolvePlenty(shopInstance, span * (double) shopHandle.getTillDays() - phase))
                + saveManager.getTillChange(shopInstance.getWorldHandle(), shopInstance.getIdentity(), day));
    }

    void changeTill(ShopInstance shopInstance, int silver) {

        float tillDays = shopInstance.getShopHandle().getTillDays();
        double phase = resolvePhase(shopInstance.getIdentity(), tillDays);
        double day = clockManager.getCalendarDay();

        saveManager.recordTill(
                shopInstance.getWorldHandle(),
                shopInstance.getIdentity(),
                saveManager.getTillChange(shopInstance.getWorldHandle(), shopInstance.getIdentity(), day) + silver,
                (Math.floor((day + phase) / tillDays) + 1.0) * tillDays - phase);
    }

    // Hours \\

    boolean isOpen(ShopInstance shopInstance) {

        ShopHandle shopHandle = shopInstance.getShopHandle();
        long chunkCoordinate = shopInstance.isBuilding()
                ? shopInstance.getFrameChunk()
                : shopInstance.getKeeper().getWorldPositionStruct().getChunkCoordinate();
        double hour = clockManager.computeLocalTimeOfDay(shopInstance.getWorldHandle(), chunkCoordinate)
                * clockManager.getCalendarHandle().getHoursPerDay();

        return hour >= shopHandle.getOpens() && hour < shopHandle.getCloses();
    }

    // Utility \\

    private float resolvePlenty(ShopInstance shopInstance, double day) {
        return ShopSetting.SHOP_PLENTY_BASE + kingdomManager.findLife(
                shopInstance.getWorldHandle(), shopInstance.getProvinceID(), day).getProsperity();
    }

    private static double resolvePhase(long identity, float days) {
        return BiomeFieldUtility.hash01(identity ^ ShopSetting.SHOP_PHASE_SALT) * (double) days;
    }

    private static long resolveSpanSeed(long identity, long span, long salt) {
        return BiomeFieldUtility.hashCell(identity ^ salt, (int) span, (int) (span >>> Integer.SIZE));
    }

    private static int draw(int min, int max, long seed) {

        int span = max - min + 1;

        return min + Math.min(span - 1, (int) (BiomeFieldUtility.hash01(seed) * span));
    }
}

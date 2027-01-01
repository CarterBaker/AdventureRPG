package application.bootstrap.kingdompipeline.economymanager;

import java.io.File;

import application.bootstrap.itempipeline.itemcategorymanager.ItemCategoryManager;
import application.bootstrap.kingdompipeline.KingdomSetting;
import application.bootstrap.kingdompipeline.economy.EconomyData;
import application.bootstrap.kingdompipeline.economy.EconomyHandle;
import application.bootstrap.kingdompipeline.economy.LandMeasure;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class EconomyBuilder extends BuilderPackage {

    /*
     * Parses economy ARPG files and builds EconomyHandle instances. Each file lists its economies under an "economies"
     * array, each named by its "name": how somebody living that way says so under "told", how well it "suits" any
     * ground, what each measure of the "land" adds to that, how hard good and bad years "swing" it, and the "prices" of
     * item categories as so many times their usual. Bootstrap-only.
     */

    // Internal
    private EconomyManager economyManager;
    private ItemCategoryManager itemCategoryManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.economyManager = get(EconomyManager.class);
        this.itemCategoryManager = get(ItemCategoryManager.class);
    }

    // Build \\

    ObjectArrayList<EconomyHandle> build(File arpgFile) {

        ArpgArrayStruct economyArray = ArpgUtility.validateArray(
                ArpgUtility.loadObject(arpgFile), KingdomSetting.ECONOMY_KEY_ECONOMIES);
        ObjectArrayList<EconomyHandle> economies = new ObjectArrayList<>(economyArray.size());

        for (int i = 0; i < economyArray.size(); i++)
            economies.add(parseEconomy(economyArray.get(i).getAsObject(), arpgFile));

        return economies;
    }

    // Parse \\

    private EconomyHandle parseEconomy(ArpgObjectStruct economyArpg, File arpgFile) {

        String economyName = ArpgUtility.validateString(economyArpg, KingdomSetting.ECONOMY_KEY_NAME);
        EconomyHandle economyHandle = create(EconomyHandle.class);

        economyHandle.constructor(new EconomyData(
                economyName,
                economyManager.registerEconomyName(economyName),
                ArpgUtility.getString(economyArpg, KingdomSetting.ECONOMY_KEY_DISPLAY_NAME, economyName),
                ArpgUtility.validateString(economyArpg, KingdomSetting.ECONOMY_KEY_TOLD),
                ArpgUtility.getFloat(economyArpg, KingdomSetting.ECONOMY_KEY_SUITS, 0f),
                parseLand(economyArpg),
                ArpgUtility.getFloat(economyArpg, KingdomSetting.ECONOMY_KEY_SWING, 1f),
                ProgressionArpgUtility.parseValueMap(
                        economyArpg, KingdomSetting.ECONOMY_KEY_PRICES,
                        itemCategoryManager::getItemCategoryIDFromItemCategoryName,
                        "Economy '" + economyName + "' in " + arpgFile.getPath())));

        return economyHandle;
    }

    private float[] parseLand(ArpgObjectStruct economyArpg) {

        float[] landShares = new float[LandMeasure.VALUES.length];

        if (!ArpgUtility.hasObject(economyArpg, KingdomSetting.ECONOMY_KEY_LAND))
            return landShares;

        ArpgObjectStruct landArpg = economyArpg.getAsObject(KingdomSetting.ECONOMY_KEY_LAND);

        for (String measureName : landArpg.keySet())
            landShares[ArpgUtility.toEnum(measureName, LandMeasure.class).ordinal()] =
                    ArpgUtility.validateFloat(landArpg, measureName);

        return landShares;
    }
}

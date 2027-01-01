package application.bootstrap.kingdompipeline.economymanager;

import application.bootstrap.kingdompipeline.KingdomSetting;
import application.bootstrap.kingdompipeline.economy.EconomyHandle;
import application.bootstrap.kingdompipeline.government.GovernmentHandle;
import application.bootstrap.kingdompipeline.kingdom.KingdomAtlasStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class EconomyManager extends ManagerPackage {

    /*
     * Owns the economy palette for the engine lifetime: every way the people of a province can live. Drives
     * EconomyLoader at bootstrap. draw() picks the one that suits a province best, strayed a little by the province's
     * own seed, so neighbors on the same ground need not all live alike.
     */

    // Palette
    private Object2IntOpenHashMap<String> economyName2EconomyID;
    private ObjectArrayList<EconomyHandle> economyID2EconomyHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.economyName2EconomyID = RegistryUtility.createNameIndex();
        this.economyID2EconomyHandle = RegistryUtility.createPalette();
        create(EconomyLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerEconomyName(String economyName) {
        return (short) RegistryUtility.registerID(
                economyName2EconomyID, economyID2EconomyHandle, economyName, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addEconomyHandle(EconomyHandle economyHandle) {

        short economyID = economyHandle.getEconomyID();

        if (economyID2EconomyHandle.get(economyID) != null)
            throwException("Duplicate economy name: '" + economyHandle.getEconomyName()
                    + "' is declared more than once — every economy name must be unique");

        economyID2EconomyHandle.set(economyID, economyHandle);
    }

    // Draw \\

    public EconomyHandle draw(
            KingdomAtlasStruct kingdomAtlasStruct,
            int province,
            GovernmentHandle governmentHandle,
            long seed) {

        EconomyHandle bestEconomyHandle = null;
        float bestSuits = Float.NEGATIVE_INFINITY;

        for (int economyID = EngineSetting.REGISTRY_RESERVED_ID + 1; economyID < economyID2EconomyHandle.size();
                economyID++) {

            EconomyHandle economyHandle = economyID2EconomyHandle.get(economyID);
            float suits = economyHandle.weigh(kingdomAtlasStruct, province)
                    + governmentHandle.resolveLeaning((short) economyID)
                    + BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                            seed, RegistryUtility.toNameSeed(economyHandle.getEconomyName()), province))
                            * KingdomSetting.ECONOMY_STRAY;

            if (suits <= bestSuits)
                continue;

            bestEconomyHandle = economyHandle;
            bestSuits = suits;
        }

        return bestEconomyHandle;
    }

    // Accessible \\

    public boolean hasEconomy(String economyName) {
        return RegistryUtility.getHandle(economyName2EconomyID, economyID2EconomyHandle, economyName) != null;
    }

    public short getEconomyIDFromEconomyName(String economyName) {

        if (!hasEconomy(economyName))
            ((EconomyLoader) internalLoader).request(economyName);

        if (!hasEconomy(economyName))
            throwException("Economy not found after load: \"" + economyName + "\"");

        return (short) economyName2EconomyID.getInt(economyName);
    }

    public EconomyHandle getEconomyHandleFromEconomyName(String economyName) {
        return economyID2EconomyHandle.get(getEconomyIDFromEconomyName(economyName));
    }
}

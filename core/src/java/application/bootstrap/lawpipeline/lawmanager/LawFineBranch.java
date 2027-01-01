package application.bootstrap.lawpipeline.lawmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.kingdompipeline.government.GovernmentHandle;
import application.bootstrap.kingdompipeline.kingdommanager.KingdomManager;
import application.bootstrap.lawpipeline.LawSetting;
import application.bootstrap.lawpipeline.crime.CrimeHandle;
import application.bootstrap.lawpipeline.crime.CrimeRecordStruct;
import application.bootstrap.lawpipeline.crimemanager.CrimeManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class LawFineBranch extends BranchPackage {

    /*
     * What the wrongs an observer has heard of come to, for LawManager. The fine for each is the sum its kind names and
     * a share of the worth of whatever was taken, as many times over as the government of the land the offender stands
     * on holds that kind of wrong for, with the worth of any of it no longer in the offender's bag on top; what is
     * still there is handed back. A banished being may buy its way back at LAW_BANISHED_FINE_SCALE times as much. A
     * mere suspicion may be talked away, by a draw for the pair and the day it came up, likelier the better the talker
     * and the better it is liked. Refusing to pay banishes, which is a deed of its own.
     */

    // Internal
    private SaveManager saveManager;
    private ShopManager shopManager;
    private CrimeManager crimeManager;
    private DeedManager deedManager;
    private TradeManager tradeManager;
    private ProgressionManager progressionManager;
    private KingdomManager kingdomManager;

    // Trades
    private short beliefTradeID;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.saveManager = get(SaveManager.class);
        this.shopManager = get(ShopManager.class);
        this.crimeManager = get(CrimeManager.class);
        this.deedManager = get(DeedManager.class);
        this.tradeManager = get(TradeManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.kingdomManager = get(KingdomManager.class);
    }

    @Override
    protected void awake() {

        // Trades
        this.beliefTradeID = tradeManager.getTradeIDFromTradeName(LawSetting.LAW_BELIEF_TRADE);
    }

    // Standing \\

    boolean isBanished(ObjectArrayList<CrimeRecordStruct> records) {

        for (int i = 0; i < records.size(); i++)
            if (records.get(i).isBanished())
                return true;

        return false;
    }

    boolean isWronged(ObjectArrayList<CrimeRecordStruct> records, long identity, long home) {

        for (int i = 0; i < records.size(); i++)
            if (records.get(i).getWrongedIdentity() == identity || records.get(i).getWrongedIdentity() == home)
                return true;

        return false;
    }

    boolean isCertain(ObjectArrayList<CrimeRecordStruct> records) {

        for (int i = 0; i < records.size(); i++)
            if (records.get(i).isCertain())
                return true;

        return false;
    }

    boolean isBelieved(
            ObjectArrayList<CrimeRecordStruct> records,
            EntityInstance offenderEntityInstance,
            EntityInstance observerEntityInstance) {

        if (records.isEmpty() || isCertain(records))
            return false;

        float skill = offenderEntityInstance.getProficiencyHandle().getTrade(beliefTradeID).getValue()
                / tradeManager.getTradeHandleFromTradeID(beliefTradeID).getMax();
        float regard = progressionManager.getOpinion(observerEntityInstance, offenderEntityInstance)
                / ProgressionSetting.AFFINITY_MAX;

        return BiomeFieldUtility.hash01(offenderEntityInstance.getConductHandle().getIdentity()
                ^ observerEntityInstance.getConductHandle().getIdentity()
                ^ Double.doubleToLongBits(records.get(0).getDay()) ^ LawSetting.LAW_BELIEF_SALT)
                < LawSetting.LAW_BELIEF_BASE + skill * LawSetting.LAW_BELIEF_SKILL_SHARE
                        + regard * LawSetting.LAW_BELIEF_REGARD_SHARE;
    }

    String describe(ObjectArrayList<CrimeRecordStruct> records) {
        return crimeManager.getCrimeHandleFromCrimeID(records.get(records.size() - 1).getCrimeID()).getCharge();
    }

    // Fine \\

    int resolveFine(ObjectArrayList<CrimeRecordStruct> records, EntityInstance offenderEntityInstance) {

        GovernmentHandle governmentHandle = kingdomManager.findGovernment(
                offenderEntityInstance.getWorldHandle(), kingdomManager.locateProvince(offenderEntityInstance));
        float fine = 0f;

        for (int i = 0; i < records.size(); i++) {

            CrimeRecordStruct crimeRecordStruct = records.get(i);
            CrimeHandle crimeHandle = crimeManager.getCrimeHandleFromCrimeID(crimeRecordStruct.getCrimeID());

            fine += (crimeHandle.getFine() + crimeRecordStruct.getWorth() * crimeHandle.getWorthShare())
                    * governmentHandle.resolveFineScale(crimeHandle.getCrimeID())
                    + Math.max(0f, crimeRecordStruct.getWorth() - shopManager.countOwnedWorth(
                            offenderEntityInstance, crimeRecordStruct.getWrongedIdentity()));
        }

        return (int) Math.ceil(isBanished(records) ? fine * LawSetting.LAW_BANISHED_FINE_SCALE : fine);
    }

    boolean atone(ObjectArrayList<CrimeRecordStruct> records, EntityInstance offenderEntityInstance) {

        int fine = resolveFine(records, offenderEntityInstance);

        if (records.isEmpty() || shopManager.countMoney(offenderEntityInstance) < fine)
            return false;

        shopManager.payMoney(offenderEntityInstance, fine);

        for (int i = 0; i < records.size(); i++)
            shopManager.takeBack(offenderEntityInstance, records.get(i).getWrongedIdentity());

        dismiss(records, offenderEntityInstance);

        return true;
    }

    void dismiss(ObjectArrayList<CrimeRecordStruct> records, EntityInstance offenderEntityInstance) {
        saveManager.getCrimes(offenderEntityInstance.getWorldHandle()).removeAll(records);
    }

    void defy(ObjectArrayList<CrimeRecordStruct> records, EntityInstance offenderEntityInstance) {

        if (records.isEmpty())
            return;

        if (!isBanished(records))
            progressionManager.perform(offenderEntityInstance, deedManager.getBanishedDeedID(), 1f);

        for (int i = 0; i < records.size(); i++)
            records.get(i).banish();
    }
}

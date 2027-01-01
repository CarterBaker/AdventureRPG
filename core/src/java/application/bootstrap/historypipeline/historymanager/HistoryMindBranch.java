package application.bootstrap.historypipeline.historymanager;

import application.bootstrap.historypipeline.HistorySetting;
import application.bootstrap.historypipeline.history.HistoryHandle;
import application.bootstrap.lorepipeline.lore.LoreHearerStruct;
import application.bootstrap.lorepipeline.lore.LoreSureness;
import application.bootstrap.progressionpipeline.attributemanager.AttributeManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import application.bootstrap.universepipeline.universemanager.UniverseManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.RandomUtility;

class HistoryMindBranch extends BranchPackage {

    /*
     * Works out how surely a being knows a fact of the past, for HistoryManager. A being's intellect is drawn from its
     * identity, most of them middling and few of them very quick or very slow, and raised by a trade that asks for
     * understanding. A fact lies as deep as its history is obscure in this universe, by the draw of its seed, deeper by
     * its own depth, and deeper still with every year since. A mind that reaches it is sure of it, one that falls a
     * little short half remembers it, and one that falls further short has only heard talk. Each being strays a little
     * from its intellect over each fact, so two alike do not know all the same. All of it is a formula, so a being
     * answers the same whenever it is asked and nothing is stored. resolveShare() works the other way: out of everybody
     * of a profession, the share whose draws reach that deep, which is how much of the range of their sum lies past the
     * depth.
     */

    // Internal
    private UniverseManager universeManager;
    private AttributeManager attributeManager;
    private ProfessionManager professionManager;

    // Intellect
    private short intellectAttributeID;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.universeManager = get(UniverseManager.class);
        this.attributeManager = get(AttributeManager.class);
        this.professionManager = get(ProfessionManager.class);
    }

    @Override
    protected void start() {
        this.intellectAttributeID =
                attributeManager.getAttributeIDFromAttributeName(HistorySetting.HISTORY_INTELLECT_ATTRIBUTE);
    }

    // Sureness \\

    LoreSureness resolveSureness(
            HistoryHandle historyHandle,
            int fact,
            int yearsAgo,
            LoreHearerStruct loreHearerStruct) {

        float depth = resolveDepth(historyHandle, fact, yearsAgo);
        float reach = resolveIntellect(loreHearerStruct) + resolveStray(historyHandle, fact, loreHearerStruct);
        int sureness = LoreSureness.SURE.ordinal();

        while (sureness > 0 && reach < depth - HistorySetting.HISTORY_SHORTFALLS[sureness])
            sureness--;

        return LoreSureness.VALUES[sureness];
    }

    private float resolveDepth(HistoryHandle historyHandle, int fact, int yearsAgo) {
        return resolveObscurity(historyHandle) + historyHandle.getFacts()[fact].getDepth()
                + yearsAgo * HistorySetting.HISTORY_FADE_PER_YEAR;
    }

    private float resolveObscurity(HistoryHandle historyHandle) {

        float share = RandomUtility.toUnitFloat(RandomUtility.mix64(
                universeManager.getWorldSeed() ^ historyHandle.getSeed() ^ HistorySetting.HISTORY_OBSCURITY_SALT));

        return historyHandle.getObscurityMin()
                + (historyHandle.getObscurityMax() - historyHandle.getObscurityMin()) * share;
    }

    private float resolveIntellect(LoreHearerStruct loreHearerStruct) {

        long hash = loreHearerStruct.getIdentity() ^ HistorySetting.HISTORY_INTELLECT_SALT
                ^ RandomUtility.mix64(universeManager.getPersonalitySeed());
        float nature = 0f;

        for (int i = 0; i < HistorySetting.HISTORY_INTELLECT_DRAWS; i++) {
            hash = RandomUtility.mix64(hash);
            nature += RandomUtility.toUnitFloat(hash);
        }

        return nature / HistorySetting.HISTORY_INTELLECT_DRAWS
                + resolveTradeShare(loreHearerStruct.getProfessionID()) * HistorySetting.HISTORY_INTELLECT_TRADE;
    }

    private float resolveTradeShare(short professionID) {

        if (professionID == EngineSetting.REGISTRY_RESERVED_ID)
            return 0f;

        ValueMapStruct attributeWeightsValueMapStruct =
                professionManager.getProfessionHandleFromProfessionID(professionID).getAttributeWeights();
        float total = attributeWeightsValueMapStruct.getTotal();

        return total > 0f ? attributeWeightsValueMapStruct.find(intellectAttributeID, 0f) / total : 0f;
    }

    private float resolveStray(HistoryHandle historyHandle, int fact, LoreHearerStruct loreHearerStruct) {

        long hash = RandomUtility.mix64(loreHearerStruct.getIdentity()
                ^ RandomUtility.mix64(((long) historyHandle.getSeed() << Integer.SIZE) + fact));

        return (RandomUtility.toUnitFloat(hash) - EngineSetting.HALF) * HistorySetting.HISTORY_STRAY;
    }

    // Share \\

    float resolveShare(
            HistoryHandle historyHandle,
            int fact,
            int yearsAgo,
            short professionID,
            LoreSureness loreSureness) {

        double slack = HistorySetting.HISTORY_REACH_SPAN - HistorySetting.HISTORY_STRAY * EngineSetting.HALF
                + resolveTradeShare(professionID) * HistorySetting.HISTORY_INTELLECT_TRADE
                + HistorySetting.HISTORY_SHORTFALLS[loreSureness.ordinal()]
                - resolveDepth(historyHandle, fact, yearsAgo);

        if (slack <= 0.0)
            return 0f;

        return slack >= HistorySetting.HISTORY_REACH_SPAN ? 1f : (float) resolveSumShare(slack);
    }

    private double resolveSumShare(double slack) {

        int drawCount = HistorySetting.HISTORY_INTELLECT_DRAWS + 1;
        double volume = 1.0;
        double share = 0.0;

        for (int draw = 0; draw < drawCount; draw++)
            volume *= resolveDrawWidth(draw) * (draw + 1);

        for (int drawMask = 0; drawMask < 1 << drawCount; drawMask++) {

            double left = slack;

            for (int draw = 0; draw < drawCount; draw++)
                if ((drawMask >> draw & 1) != 0)
                    left -= resolveDrawWidth(draw);

            if (left > 0.0)
                share += (Integer.bitCount(drawMask) & 1) == 0 ? Math.pow(left, drawCount) : -Math.pow(left, drawCount);
        }

        return share / volume;
    }

    private double resolveDrawWidth(int draw) {
        return draw < HistorySetting.HISTORY_INTELLECT_DRAWS
                ? 1.0 / HistorySetting.HISTORY_INTELLECT_DRAWS
                : HistorySetting.HISTORY_STRAY;
    }

    short findKeenestProfessionID() {

        short keenestProfessionID = EngineSetting.REGISTRY_RESERVED_ID;

        for (short professionID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                professionID < professionManager.getProfessionIDCount(); professionID++)
            if (resolveTradeShare(professionID) > resolveTradeShare(keenestProfessionID))
                keenestProfessionID = professionID;

        return keenestProfessionID;
    }
}

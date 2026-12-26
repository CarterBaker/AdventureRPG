package application.bootstrap.rankpipeline.rankmanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.skillmanager.SkillManager;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import application.bootstrap.rankpipeline.RankSetting;
import application.bootstrap.rankpipeline.rank.RankData;
import application.bootstrap.rankpipeline.rank.RankHandle;
import application.bootstrap.rankpipeline.rank.RankTestStruct;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RankBuilder extends BuilderPackage {

    /*
     * Parses rank ARPG files and builds RankHandle instances. Each file lists its ranks under a "ranks" array, each
     * named by its "name": what it is "called", the words it is "asked" for by, the "deed" being raised to it is, the
     * "profession" it hands over when it hands one over, whether "each" giver may give it anew, the "regard_min" a
     * giver must hold whoever seeks it in and what is said to be wanting without it ("trust"), and the "tests" it sets,
     * each written as a requirement of a profession is, with what is said to be "wanting" while it is not met.
     * Bootstrap-only.
     */

    // Internal
    private RankManager rankManager;
    private DeedManager deedManager;
    private ProfessionManager professionManager;
    private TradeManager tradeManager;
    private SkillManager skillManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.rankManager = get(RankManager.class);
        this.deedManager = get(DeedManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.tradeManager = get(TradeManager.class);
        this.skillManager = get(SkillManager.class);
    }

    // Build \\

    ObjectArrayList<RankHandle> build(File arpgFile) {

        ArpgArrayStruct rankArray = ArpgUtility.validateArray(
                ArpgUtility.loadObject(arpgFile), RankSetting.RANK_KEY_RANKS);
        ObjectArrayList<RankHandle> ranks = new ObjectArrayList<>();

        for (int i = 0; i < rankArray.size(); i++)
            ranks.add(parseRank(rankArray.get(i).getAsObject(), arpgFile));

        return ranks;
    }

    // Parse \\

    private RankHandle parseRank(ArpgObjectStruct rankArpg, File arpgFile) {

        String rankName = ArpgUtility.validateString(rankArpg, RankSetting.RANK_KEY_NAME);
        String owner = "Rank '" + rankName + "' in " + arpgFile.getPath();
        ArpgArrayStruct askedArray = ArpgUtility.validateArray(rankArpg, RankSetting.RANK_KEY_ASKED);
        RankHandle rankHandle = create(RankHandle.class);

        rankHandle.constructor(new RankData(
                rankName,
                rankManager.registerRankName(rankName),
                RegistryUtility.toNameSeed(rankName),
                ArpgUtility.validateString(rankArpg, RankSetting.RANK_KEY_CALLED),
                deedManager.getDeedIDFromDeedName(ArpgUtility.validateString(rankArpg, RankSetting.RANK_KEY_DEED)),
                ArpgUtility.hasString(rankArpg, RankSetting.RANK_KEY_PROFESSION)
                        ? professionManager.getProfessionIDFromProfessionName(
                                rankArpg.get(RankSetting.RANK_KEY_PROFESSION).getAsString())
                        : EngineSetting.REGISTRY_RESERVED_ID,
                ArpgUtility.getBoolean(rankArpg, RankSetting.RANK_KEY_EACH, false),
                ArpgUtility.validateFloat(rankArpg, RankSetting.RANK_KEY_REGARD_MIN),
                ArpgUtility.validateString(rankArpg, RankSetting.RANK_KEY_TRUST),
                parseTests(rankArpg, owner)));

        for (int i = 0; i < askedArray.size(); i++) {

            String asked = askedArray.get(i).getAsString();

            rankManager.mapAsked(DialogueTextUtility.hashWord(asked, 0, asked.length()), rankHandle);
        }

        return rankHandle;
    }

    private RankTestStruct[] parseTests(ArpgObjectStruct rankArpg, String owner) {

        if (!ArpgUtility.hasArray(rankArpg, RankSetting.RANK_KEY_TESTS))
            return new RankTestStruct[0];

        ArpgArrayStruct testArray = rankArpg.getAsArray(RankSetting.RANK_KEY_TESTS);
        RankTestStruct[] tests = new RankTestStruct[testArray.size()];

        for (int i = 0; i < tests.length; i++) {

            ArpgObjectStruct testArpg = testArray.get(i).getAsObject();

            tests[i] = new RankTestStruct(
                    ProgressionArpgUtility.parseRequirement(
                            testArpg, owner,
                            tradeManager::getTradeIDFromTradeName,
                            skillManager::getSkillIDFromSkillName,
                            deedManager::getDeedIDFromDeedName,
                            professionManager::getProfessionIDFromProfessionName),
                    ArpgUtility.validateString(testArpg, RankSetting.RANK_KEY_WANTING));
        }

        return tests;
    }
}

package application.bootstrap.rankpipeline.rankmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.rankpipeline.rank.RankHandle;
import application.bootstrap.rankpipeline.rank.RankTestStruct;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RankManager extends ManagerPackage {

    /*
     * Owns the rank palette for the engine lifetime: every standing one being can raise another to. Drives RankLoader
     * at bootstrap. Rank IDs are assigned in registration order. findAsked() answers which rank a word asks for,
     * findWanting() what a being still lacks for one, and raise() gives it: the deed is done, the profession handed
     * over when the rank hands one over, and the being keeps the honor, by the rank and, where every giver may give it
     * anew, by whoever gave it.
     */

    // Internal
    private ProgressionManager progressionManager;

    // Palette
    private Object2IntOpenHashMap<String> rankName2RankID;
    private ObjectArrayList<RankHandle> rankID2RankHandle;

    // Asked
    private Int2ObjectOpenHashMap<RankHandle> wordHash2RankHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.rankName2RankID = RegistryUtility.createNameIndex();
        this.rankID2RankHandle = RegistryUtility.createPalette();

        // Asked
        this.wordHash2RankHandle = new Int2ObjectOpenHashMap<>();
        create(RankLoader.class);
    }

    @Override
    protected void get() {
        this.progressionManager = get(ProgressionManager.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerRankName(String rankName) {
        return (short) RegistryUtility.registerID(
                rankName2RankID, rankID2RankHandle, rankName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addRankHandle(RankHandle rankHandle) {

        short rankID = rankHandle.getRankID();

        if (rankID2RankHandle.get(rankID) != null)
            throwException("Duplicate rank name: '" + rankHandle.getRankName()
                    + "' is declared more than once — every rank name must be unique");

        rankID2RankHandle.set(rankID, rankHandle);
    }

    void mapAsked(int wordHash, RankHandle rankHandle) {

        RankHandle claimedRankHandle = wordHash2RankHandle.put(wordHash, rankHandle);

        if (claimedRankHandle != null)
            throwException("Ranks '" + claimedRankHandle.getRankName() + "' and '" + rankHandle.getRankName()
                    + "' are asked for by the same word — a word may ask for only one.");
    }

    // Raise \\

    public boolean isRaised(EntityInstance entityInstance, RankHandle rankHandle, long giverIdentity) {
        return entityInstance.getCareerHandle().hasHonor(resolveHonor(rankHandle, giverIdentity));
    }

    public String findWanting(EntityInstance entityInstance, RankHandle rankHandle, float regard) {

        RankTestStruct[] tests = rankHandle.getTests();

        for (int i = 0; i < tests.length; i++)
            if (!progressionManager.isRequirementMet(
                    entityInstance, EngineSetting.REGISTRY_RESERVED_ID, tests[i].getRequirement()))
                return tests[i].getWanting();

        return regard < rankHandle.getRegardMin() ? rankHandle.getTrust() : null;
    }

    public void raise(EntityInstance entityInstance, RankHandle rankHandle, long giverIdentity) {

        entityInstance.getCareerHandle().addHonor(resolveHonor(rankHandle, giverIdentity));

        if (rankHandle.hasProfession())
            progressionManager.grantProfession(entityInstance, rankHandle.getProfessionID());

        progressionManager.perform(entityInstance, rankHandle.getDeedID(), 1f);
    }

    private static long resolveHonor(RankHandle rankHandle, long giverIdentity) {

        long honor = (EngineSetting.FNV64_OFFSET_BASIS ^ rankHandle.getSeed()) * EngineSetting.FNV64_PRIME;

        return rankHandle.isEach() ? honor ^ giverIdentity : honor;
    }

    // Accessible \\

    public RankHandle findAsked(int wordHash) {
        return wordHash2RankHandle.get(wordHash);
    }

    public boolean hasRank(String rankName) {
        return RegistryUtility.getHandle(rankName2RankID, rankID2RankHandle, rankName) != null;
    }

    public short getRankIDFromRankName(String rankName) {

        if (!hasRank(rankName))
            throwException("Rank not found: \"" + rankName + "\"");

        return (short) rankName2RankID.getInt(rankName);
    }

    public RankHandle getRankHandleFromRankID(short rankID) {

        RankHandle rankHandle = RegistryUtility.getHandle(rankID2RankHandle, rankID);

        if (rankHandle == null)
            throwException("No handle registered for rank ID: " + rankID);

        return rankHandle;
    }
}

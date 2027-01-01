package application.bootstrap.reputepipeline.reputemanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.lawpipeline.lawmanager.LawManager;
import application.bootstrap.reputepipeline.ReputeSetting;
import application.bootstrap.reputepipeline.repute.BountyRecordStruct;
import application.bootstrap.reputepipeline.repute.PortraitStruct;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.graphics.color.Color;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ReputeBountyBranch extends BranchPackage {

    /*
     * Who is wanted where and for how much, for ReputeManager. A player is worth what it owes for everything word has
     * come of, once that is enough to print a poster over, whether its face was seen or only what hid it; where no
     * player is, the poster shows the worst outlaw whose way runs near there these days. findWanted() draws whoever it
     * is for a poster. earn() keeps what an outlaw felled was worth until somebody pays it out.
     */

    // Internal
    private LawManager lawManager;
    private SaveManager saveManager;
    private ShopManager shopManager;
    private NpcManager npcManager;

    // Scratch
    private ObjectArrayList<EntityInstance> playerScratch;
    private PortraitStruct portraitStruct;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.playerScratch = new ObjectArrayList<>();
        this.portraitStruct = new PortraitStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.lawManager = get(LawManager.class);
        this.saveManager = get(SaveManager.class);
        this.shopManager = get(ShopManager.class);
        this.npcManager = get(NpcManager.class);
    }

    // Bounty \\

    int getBounty(EntityInstance playerEntityInstance, EntityInstance observerEntityInstance) {
        return resolveBounty(
                playerEntityInstance, observerEntityInstance.getWorldHandle(),
                WorldPositionUtility.resolveWorldX(observerEntityInstance.getWorldPositionStruct()),
                WorldPositionUtility.resolveWorldZ(observerEntityInstance.getWorldPositionStruct()), false);
    }

    private int resolveBounty(
            EntityInstance playerEntityInstance,
            WorldHandle worldHandle,
            double worldX,
            double worldZ,
            boolean covered) {

        int fine = lawManager.getPostedFine(playerEntityInstance, worldHandle, worldX, worldZ, covered);

        return fine >= ReputeSetting.BOUNTY_FINE_MIN ? fine : 0;
    }

    // Poster \\

    PortraitStruct findWanted(WorldHandle worldHandle, double worldX, double worldZ) {

        PortraitStruct foundPortraitStruct = null;
        int silver = 0;

        npcManager.collectPlayers(playerScratch);

        for (int i = 0; i < playerScratch.size(); i++) {

            EntityInstance playerEntityInstance = playerScratch.get(i);

            if (playerEntityInstance.getWorldHandle() != worldHandle)
                continue;

            int seen = resolveBounty(playerEntityInstance, worldHandle, worldX, worldZ, false);
            int covered = resolveBounty(playerEntityInstance, worldHandle, worldX, worldZ, true);

            if (Math.max(seen, covered) <= silver)
                continue;

            silver = Math.max(seen, covered);
            foundPortraitStruct = portray(
                    playerEntityInstance.getGenderID(),
                    playerEntityInstance.getAppearanceHandle().getColor(playerEntityInstance.getRaceData()
                            .getAppearanceData().findColor(ReputeSetting.POSTER_HAIR_COLOR)),
                    covered > seen, silver);
        }

        return foundPortraitStruct != null ? foundPortraitStruct
                : npcManager.findOutlaw(worldHandle, worldX, worldZ);
    }

    PortraitStruct portray(short genderID, Color hairColor, boolean covered, int silver) {
        return portraitStruct.set(
                ReputeSetting.POSTER_FACES[Math.min(genderID, ReputeSetting.POSTER_FACES.length) - 1],
                covered ? ReputeSetting.POSTER_COVERED : ReputeSetting.POSTER_BARE,
                resolveHair(hairColor),
                resolveSum(silver),
                silver);
    }

    private static String resolveHair(Color color) {

        float light = Math.max(color.r, Math.max(color.g, color.b));

        for (int i = 0; i < ReputeSetting.POSTER_HAIR_LIGHTS.length; i++)
            if (light < ReputeSetting.POSTER_HAIR_LIGHTS[i])
                return ReputeSetting.POSTER_HAIRS[i];

        return ReputeSetting.POSTER_HAIRS[ReputeSetting.POSTER_HAIRS.length - 1];
    }

    private static String resolveSum(int silver) {

        for (int i = 0; i < ReputeSetting.POSTER_SUM_SILVERS.length; i++)
            if (silver < ReputeSetting.POSTER_SUM_SILVERS[i])
                return ReputeSetting.POSTER_SUMS[i];

        return ReputeSetting.POSTER_SUMS[ReputeSetting.POSTER_SUMS.length - 1];
    }

    // Reward \\

    void earn(EntityInstance playerEntityInstance, long outlawIdentity, int silver) {
        saveManager.getBounties(playerEntityInstance.getWorldHandle()).add(new BountyRecordStruct(
                playerEntityInstance.getConductHandle().getIdentity(), outlawIdentity, silver));
    }

    int getDue(EntityInstance playerEntityInstance) {

        ObjectArrayList<BountyRecordStruct> records = saveManager.getBounties(playerEntityInstance.getWorldHandle());
        long playerIdentity = playerEntityInstance.getConductHandle().getIdentity();
        int silver = 0;

        for (int i = 0; i < records.size(); i++)
            if (records.get(i).getPlayerIdentity() == playerIdentity)
                silver += records.get(i).getSilver();

        return silver;
    }

    void pay(EntityInstance playerEntityInstance, float share) {

        ObjectArrayList<BountyRecordStruct> records = saveManager.getBounties(playerEntityInstance.getWorldHandle());
        long playerIdentity = playerEntityInstance.getConductHandle().getIdentity();

        shopManager.giveMoney(playerEntityInstance, Math.round(getDue(playerEntityInstance) * share));

        for (int i = records.size() - 1; i >= 0; i--)
            if (records.get(i).getPlayerIdentity() == playerIdentity)
                records.remove(i);
    }
}

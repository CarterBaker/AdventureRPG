package application.bootstrap.reputepipeline.reputemanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.lawpipeline.util.LawNewsUtility;
import application.bootstrap.reputepipeline.ReputeSetting;
import application.bootstrap.reputepipeline.repute.RenownRecordStruct;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ReputeRenownBranch extends BranchPackage {

    /*
     * What people have heard of a player, for ReputeManager. spread() keeps a deed worth talking of with the place it
     * was done, one record to a place, to which every later deed there adds while the talk of the earlier ones fades.
     * Word of it travels as word of a crime does, the farther the more there is to tell, so getFame() works out how
     * well known a player is to whoever asks from where they stand and the day, and nothing else is kept.
     */

    // Internal
    private ClockManager clockManager;
    private SaveManager saveManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.saveManager = get(SaveManager.class);
    }

    // Spread \\

    void spread(EntityInstance playerEntityInstance, float renown) {

        ObjectArrayList<RenownRecordStruct> records = saveManager.getRenowns(playerEntityInstance.getWorldHandle());
        long playerIdentity = playerEntityInstance.getConductHandle().getIdentity();
        double worldX = WorldPositionUtility.resolveWorldX(playerEntityInstance.getWorldPositionStruct());
        double worldZ = WorldPositionUtility.resolveWorldZ(playerEntityInstance.getWorldPositionStruct());
        double day = clockManager.getCalendarDay();

        for (int i = records.size() - 1; i >= 0; i--) {

            RenownRecordStruct renownRecordStruct = records.get(i);

            if (renownRecordStruct.getPlayerIdentity() == playerIdentity && LawNewsUtility.resolveDistance(
                    playerEntityInstance.getWorldHandle(), renownRecordStruct.getWorldX(),
                    renownRecordStruct.getWorldZ(), worldX, worldZ) <= ReputeSetting.RENOWN_PLACE_BLOCKS) {
                renownRecordStruct.add(day, resolveKept(renownRecordStruct, day), renown);
                return;
            }

            if (resolveKept(renownRecordStruct, day) <= 0f)
                records.remove(i);
        }

        records.add(new RenownRecordStruct(playerIdentity, worldX, worldZ, day, renown));
    }

    private static float resolveKept(RenownRecordStruct renownRecordStruct, double day) {
        return (float) Math.max(0.0, 1.0 - (day - renownRecordStruct.getDay()) / ReputeSetting.RENOWN_DAYS);
    }

    // Fame \\

    float getFame(EntityInstance playerEntityInstance, EntityInstance observerEntityInstance) {

        ObjectArrayList<RenownRecordStruct> records = saveManager.getRenowns(observerEntityInstance.getWorldHandle());
        long playerIdentity = playerEntityInstance.getConductHandle().getIdentity();
        float heard = 0f;

        for (int i = 0; i < records.size(); i++)
            if (records.get(i).getPlayerIdentity() == playerIdentity)
                heard += records.get(i).getRenown() * resolveNews(records.get(i), observerEntityInstance);

        return heard / (heard + ReputeSetting.RENOWN_HALF_KNOWN);
    }

    private float resolveNews(RenownRecordStruct renownRecordStruct, EntityInstance observerEntityInstance) {
        return Math.max(0f, LawNewsUtility.resolveNews(
                LawNewsUtility.resolveDistance(
                        observerEntityInstance.getWorldHandle(), renownRecordStruct.getWorldX(),
                        renownRecordStruct.getWorldZ(),
                        WorldPositionUtility.resolveWorldX(observerEntityInstance.getWorldPositionStruct()),
                        WorldPositionUtility.resolveWorldZ(observerEntityInstance.getWorldPositionStruct())),
                clockManager.getCalendarDay() - renownRecordStruct.getDay(),
                ReputeSetting.RENOWN_REACH_BLOCKS + renownRecordStruct.getRenown() * ReputeSetting.RENOWN_REACH_SCALE,
                ReputeSetting.RENOWN_DAYS));
    }
}

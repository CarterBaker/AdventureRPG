package application.bootstrap.kingdompipeline.kingdommanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.kingdompipeline.KingdomSetting;
import application.bootstrap.kingdompipeline.heraldry.ArmsStruct;
import application.bootstrap.kingdompipeline.kingdom.KingdomAtlasStruct;
import application.bootstrap.kingdompipeline.kingdom.KingdomStruct;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.placemanager.PlaceManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;

public class KingdomManager extends ManagerPackage {

    /*
     * Knows who holds the land. Every province of a globe where people live is held by a kingdom or by nobody, and
     * kingdoms rise, take land from each other and fall whether anyone plays or not: who holds what follows from the
     * place, the day and the universe's seed each time it is asked, so nothing is saved and no day is walked through to
     * reach another. A kingdom has its crown in one province, and that one is a capital as long as the kingdom holds
     * its own ground. Land no kingdom holds bears arms of its own. Whoever asks has the world's map in memory first.
     * Any thread may ask.
     */

    // Internal
    private ClockManager clockManager;
    private PlaceManager placeManager;
    private KingdomAtlasBranch kingdomAtlasBranch;
    private KingdomClaimBranch kingdomClaimBranch;
    private KingdomHouseBranch kingdomHouseBranch;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.kingdomAtlasBranch = create(KingdomAtlasBranch.class);
        this.kingdomClaimBranch = create(KingdomClaimBranch.class);
        this.kingdomHouseBranch = create(KingdomHouseBranch.class);
    }

    @Override
    protected void get() {

        this.clockManager = get(ClockManager.class);
        this.placeManager = get(PlaceManager.class);
    }

    // Kingdoms \\

    public KingdomStruct findKingdom(WorldHandle worldHandle, long provinceID) {

        if (!isSettled(worldHandle))
            return null;

        KingdomAtlasStruct kingdomAtlasStruct = kingdomAtlasBranch.getAtlas(worldHandle);
        double calendarDay = clockManager.getCalendarDay();
        int daysPerYear = clockManager.getDaysPerYear();
        int seat = kingdomClaimBranch.resolveHolder(
                kingdomAtlasStruct, kingdomAtlasStruct.toProvince(provinceID), calendarDay, daysPerYear);

        return seat == KingdomSetting.KINGDOM_SEAT_NONE
                ? null
                : kingdomHouseBranch.resolveKingdom(kingdomAtlasStruct, seat, calendarDay / daysPerYear);
    }

    public ArmsStruct findArms(ChunkInstance chunkInstance) {

        WorldHandle worldHandle = chunkInstance.getWorldHandle();
        long canonicalCoordinate = chunkInstance.getCanonicalCoordinate();
        long provinceID = worldHandle.isGlobe()
                ? placeManager.resolveProvince(
                        worldHandle,
                        (Coordinate2Long.unpackX(canonicalCoordinate) + EngineSetting.HALF_DOUBLE)
                                * EngineSetting.CHUNK_SIZE,
                        (Coordinate2Long.unpackY(canonicalCoordinate) + EngineSetting.HALF_DOUBLE)
                                * EngineSetting.CHUNK_SIZE).getPlaceID()
                : KingdomSetting.KINGDOM_PROVINCE_NONE;
        KingdomStruct kingdomStruct = findKingdom(worldHandle, provinceID);

        return kingdomStruct != null
                ? kingdomStruct.getArms()
                : kingdomHouseBranch.drawFreeArms(worldHandle, provinceID);
    }

    public boolean isSeatOfPower(WorldHandle worldHandle, long provinceID) {

        KingdomAtlasStruct kingdomAtlasStruct = kingdomAtlasBranch.getAtlas(worldHandle);

        return kingdomAtlasStruct.getProvinceSeat(kingdomAtlasStruct.toProvince(provinceID))
                != KingdomSetting.KINGDOM_SEAT_NONE;
    }

    private boolean isSettled(WorldHandle worldHandle) {
        return worldHandle.isGlobe() && worldHandle.hasNaturalSettlements();
    }
}

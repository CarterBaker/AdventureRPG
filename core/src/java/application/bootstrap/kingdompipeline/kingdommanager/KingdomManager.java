package application.bootstrap.kingdompipeline.kingdommanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.kingdompipeline.KingdomSetting;
import application.bootstrap.kingdompipeline.government.GovernmentHandle;
import application.bootstrap.kingdompipeline.heraldry.ArmsStruct;
import application.bootstrap.kingdompipeline.kingdom.KingdomAtlasStruct;
import application.bootstrap.kingdompipeline.kingdom.KingdomStruct;
import application.bootstrap.kingdompipeline.kingdom.ProvinceLifeStruct;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.placemanager.PlaceManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class KingdomManager extends ManagerPackage {

    /*
     * Knows who holds the land. Every province of a globe where people live is held by a kingdom or by nobody, and
     * kingdoms rise, take land from each other and fall whether anyone plays or not: who holds what follows from the
     * place, the day and the universe's seed each time it is asked, so nothing is saved and no day is walked through to
     * reach another. A kingdom has its crown in one province, and that one is a capital as long as the kingdom holds
     * its own ground. Land no kingdom holds bears arms and looks after itself in a way of its own. How people live in a
     * province, what by, how well and under what taxes, follows from the same things. Whoever asks has the world's map
     * in memory first. Any thread may ask but for a being's
     * province, which only the main thread knows.
     */

    // Internal
    private ClockManager clockManager;
    private PlaceManager placeManager;
    private WorldStreamManager worldStreamManager;
    private KingdomAtlasBranch kingdomAtlasBranch;
    private KingdomClaimBranch kingdomClaimBranch;
    private KingdomHouseBranch kingdomHouseBranch;
    private KingdomLifeBranch kingdomLifeBranch;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.kingdomAtlasBranch = create(KingdomAtlasBranch.class);
        this.kingdomClaimBranch = create(KingdomClaimBranch.class);
        this.kingdomHouseBranch = create(KingdomHouseBranch.class);
        this.kingdomLifeBranch = create(KingdomLifeBranch.class);
    }

    @Override
    protected void get() {

        this.clockManager = get(ClockManager.class);
        this.placeManager = get(PlaceManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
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

    public void collectKingdoms(WorldHandle worldHandle, ObjectArrayList<KingdomStruct> out) {

        out.clear();

        if (!isSettled(worldHandle))
            return;

        KingdomAtlasStruct kingdomAtlasStruct = kingdomAtlasBranch.getAtlas(worldHandle);

        for (int i = 0; i < kingdomAtlasStruct.getSeatCount(); i++) {

            long provinceID = kingdomAtlasStruct.toProvinceID(kingdomAtlasStruct.getSeatProvince(i));
            KingdomStruct kingdomStruct = findKingdom(worldHandle, provinceID);

            if (kingdomStruct != null && kingdomStruct.getCapitalProvinceID() == provinceID)
                out.add(kingdomStruct);
        }
    }

    public ArmsStruct findArms(ChunkInstance chunkInstance) {

        WorldHandle worldHandle = chunkInstance.getWorldHandle();
        long provinceID = locateProvince(chunkInstance);
        KingdomStruct kingdomStruct = findKingdom(worldHandle, provinceID);

        return kingdomStruct != null
                ? kingdomStruct.getArms()
                : kingdomHouseBranch.drawFreeArms(worldHandle, provinceID);
    }

    public GovernmentHandle findGovernment(WorldHandle worldHandle, long provinceID) {

        KingdomStruct kingdomStruct = findKingdom(worldHandle, provinceID);

        return kingdomStruct != null
                ? kingdomStruct.getGovernment()
                : kingdomHouseBranch.drawFreeGovernment(worldHandle, provinceID);
    }

    public boolean isSeatOfPower(WorldHandle worldHandle, long provinceID) {

        KingdomAtlasStruct kingdomAtlasStruct = kingdomAtlasBranch.getAtlas(worldHandle);

        return kingdomAtlasStruct.getProvinceSeat(kingdomAtlasStruct.toProvince(provinceID))
                != KingdomSetting.KINGDOM_SEAT_NONE;
    }

    private boolean isSettled(WorldHandle worldHandle) {
        return worldHandle.isGlobe() && worldHandle.hasNaturalSettlements();
    }

    // Provinces \\

    public long locateProvince(EntityInstance entityInstance) {
        return locateProvince(
                entityInstance.getWorldHandle(),
                worldStreamManager.toCanonicalChunk(entityInstance.getWorldPositionStruct().getChunkCoordinate()));
    }

    public long locateProvince(ChunkInstance chunkInstance) {
        return locateProvince(chunkInstance.getWorldHandle(), chunkInstance.getCanonicalCoordinate());
    }

    private long locateProvince(WorldHandle worldHandle, long canonicalCoordinate) {
        return locateProvince(
                worldHandle,
                (Coordinate2Long.unpackX(canonicalCoordinate) + EngineSetting.HALF_DOUBLE) * EngineSetting.CHUNK_SIZE,
                (Coordinate2Long.unpackY(canonicalCoordinate) + EngineSetting.HALF_DOUBLE) * EngineSetting.CHUNK_SIZE);
    }

    public long locateProvince(WorldHandle worldHandle, double canonicalX, double canonicalZ) {
        return worldHandle.isGlobe()
                ? placeManager.resolveProvince(worldHandle, canonicalX, canonicalZ).getPlaceID()
                : KingdomSetting.KINGDOM_PROVINCE_NONE;
    }

    // Life \\

    public ProvinceLifeStruct findLife(WorldHandle worldHandle, long provinceID) {
        return findLife(worldHandle, provinceID, clockManager.getCalendarDay());
    }

    public ProvinceLifeStruct findLife(WorldHandle worldHandle, long provinceID, double calendarDay) {

        if (!isSettled(worldHandle))
            return kingdomLifeBranch.getUnsettledLife();

        KingdomAtlasStruct kingdomAtlasStruct = kingdomAtlasBranch.getAtlas(worldHandle);

        return kingdomLifeBranch.resolveLife(
                kingdomAtlasStruct, kingdomAtlasStruct.toProvince(provinceID),
                calendarDay / clockManager.getDaysPerYear());
    }
}

package application.bootstrap.kingdompipeline.kingdommanager;

import application.bootstrap.kingdompipeline.KingdomSetting;
import application.bootstrap.kingdompipeline.government.GovernmentHandle;
import application.bootstrap.kingdompipeline.governmentmanager.GovernmentManager;
import application.bootstrap.kingdompipeline.heraldry.ArmsStruct;
import application.bootstrap.kingdompipeline.heraldry.HeraldryHandle;
import application.bootstrap.kingdompipeline.heraldrymanager.HeraldryManager;
import application.bootstrap.kingdompipeline.kingdom.KingdomAtlasStruct;
import application.bootstrap.kingdompipeline.kingdom.KingdomStruct;
import application.bootstrap.namingpipeline.namingmanager.NamingManager;
import application.bootstrap.worldpipeline.place.PlaceHeartStruct;
import application.bootstrap.worldpipeline.placemanager.PlaceManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.RandomUtility;

class KingdomHouseBranch extends BranchPackage {

    /*
     * Any thread — says what the kingdom of a seat is called, how it is ruled and whose arms it bears on a day. The
     * houses that rule a kingdom come and go, each for a span of years that starts when a draw says, and every house
     * bears arms and sets taxes of its own. Most rule as the house before them did, and some bring another form of
     * government. A kingdom is named in the tongue of the ground its seat stands on, and only what goes before or after
     * that name follows the government. A province no kingdom holds has arms, a government and taxes to itself. All of
     * it follows from the place, the day and the universe's seed.
     */

    // Internal
    private PlaceManager placeManager;
    private NamingManager namingManager;
    private HeraldryManager heraldryManager;
    private GovernmentManager governmentManager;

    // Heraldry
    private HeraldryHandle heraldryHandle;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.placeManager = get(PlaceManager.class);
        this.namingManager = get(NamingManager.class);
        this.heraldryManager = get(HeraldryManager.class);
        this.governmentManager = get(GovernmentManager.class);
    }

    @Override
    protected void awake() {

        // Heraldry
        this.heraldryHandle = heraldryManager.getHeraldryHandleFromHeraldryName(KingdomSetting.KINGDOM_HERALDRY);
    }

    // Kingdom \\

    KingdomStruct resolveKingdom(KingdomAtlasStruct kingdomAtlasStruct, int seat, double year) {

        long seed = resolveSeatSeed(kingdomAtlasStruct, seat);
        int house = resolveHouse(seed, year);
        KingdomStruct kingdomStruct = kingdomAtlasStruct.getSeatKingdoms().get(seat);

        if (kingdomStruct != null && kingdomStruct.getHouse() == house)
            return kingdomStruct;

        long provinceID = kingdomAtlasStruct.toProvinceID(kingdomAtlasStruct.getSeatProvince(seat));
        GovernmentHandle governmentHandle = drawGovernment(seed, house);

        kingdomStruct = new KingdomStruct(
                provinceID,
                drawName(kingdomAtlasStruct, provinceID, governmentHandle, seed),
                governmentHandle,
                heraldryHandle.drawArms(RandomUtility.mix64(seed + house)),
                house);
        kingdomAtlasStruct.getSeatKingdoms().set(seat, kingdomStruct);

        return kingdomStruct;
    }

    private long resolveSeatSeed(KingdomAtlasStruct kingdomAtlasStruct, int seat) {

        long provinceID = kingdomAtlasStruct.toProvinceID(kingdomAtlasStruct.getSeatProvince(seat));

        return RandomUtility.mix64(BiomeFieldUtility.hashCell(
                kingdomAtlasStruct.getWorldHandle().getPersonalitySeed() ^ KingdomSetting.KINGDOM_HOUSE_SALT,
                Coordinate2Long.unpackX(provinceID), Coordinate2Long.unpackY(provinceID)));
    }

    private int resolveHouse(long seed, double year) {

        double houses = year / KingdomSetting.KINGDOM_HOUSE_YEARS + RandomUtility.toUnitFloat(seed);
        int house = (int) Math.floor(houses);

        return houses - house < BiomeFieldUtility.hash01(seed ^ house) * KingdomSetting.KINGDOM_HOUSE_STRAY
                ? house - 1
                : house;
    }

    private String drawName(
            KingdomAtlasStruct kingdomAtlasStruct,
            long provinceID,
            GovernmentHandle governmentHandle,
            long seed) {

        PlaceHeartStruct placeHeartStruct = new PlaceHeartStruct();

        placeManager.locateProvinceHeart(kingdomAtlasStruct.getWorldHandle(), provinceID, placeHeartStruct);

        return namingManager.drawName(
                namingManager.getNamingIDFromNamingName(governmentHandle.getNamingName()),
                namingManager.getNamingIDFromNamingName(placeHeartStruct.getBiome().getTongueName()),
                seed ^ KingdomSetting.KINGDOM_NAME_SALT);
    }

    // Government \\

    GovernmentHandle resolveGovernment(KingdomAtlasStruct kingdomAtlasStruct, int seat, double year) {

        long seed = resolveSeatSeed(kingdomAtlasStruct, seat);

        return drawGovernment(seed, resolveHouse(seed, year));
    }

    private GovernmentHandle drawGovernment(long seed, int house) {

        int firstHouse = house;

        while (firstHouse > house - KingdomSetting.KINGDOM_GOVERNMENT_HOUSES_MAX
                && BiomeFieldUtility.hash01(seed + firstHouse ^ KingdomSetting.KINGDOM_GOVERNMENT_CHANGE_SALT)
                        >= KingdomSetting.KINGDOM_GOVERNMENT_CHANGE_CHANCE)
            firstHouse--;

        return governmentManager.drawCrowned(seed + firstHouse ^ KingdomSetting.KINGDOM_GOVERNMENT_SALT);
    }

    float resolveTax(KingdomAtlasStruct kingdomAtlasStruct, int seat, double year) {

        long seed = resolveSeatSeed(kingdomAtlasStruct, seat);
        int house = resolveHouse(seed, year);

        return drawGovernment(seed, house).drawTax(seed + house);
    }

    // Free \\

    long resolveFreeSeed(WorldHandle worldHandle, long provinceID) {
        return RandomUtility.mix64(BiomeFieldUtility.hashCell(
                worldHandle.getPersonalitySeed() ^ KingdomSetting.KINGDOM_FREE_SALT,
                Coordinate2Long.unpackX(provinceID), Coordinate2Long.unpackY(provinceID)));
    }

    ArmsStruct drawFreeArms(WorldHandle worldHandle, long provinceID) {
        return heraldryHandle.drawArms(resolveFreeSeed(worldHandle, provinceID));
    }

    GovernmentHandle drawFreeGovernment(WorldHandle worldHandle, long provinceID) {
        return governmentManager.drawFree(resolveFreeSeed(worldHandle, provinceID));
    }

    float drawFreeTax(WorldHandle worldHandle, long provinceID) {
        return drawFreeGovernment(worldHandle, provinceID).drawTax(resolveFreeSeed(worldHandle, provinceID));
    }
}

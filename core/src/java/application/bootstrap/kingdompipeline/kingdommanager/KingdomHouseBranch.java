package application.bootstrap.kingdompipeline.kingdommanager;

import application.bootstrap.kingdompipeline.KingdomSetting;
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
     * Any thread — says what the kingdom of a seat is called and whose arms it bears on a day. A kingdom keeps its
     * name, drawn in the tongue of the ground its seat stands on, while the houses that rule it come and go, each
     * holding the crown for a span of years that starts when a draw says. Every house bears arms of its own, and so
     * does every province no kingdom holds. All of it follows from the seat, the day and the universe's seed.
     */

    // Internal
    private PlaceManager placeManager;
    private NamingManager namingManager;
    private HeraldryManager heraldryManager;

    // Naming
    private short kingdomNamingID;
    private HeraldryHandle heraldryHandle;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.placeManager = get(PlaceManager.class);
        this.namingManager = get(NamingManager.class);
        this.heraldryManager = get(HeraldryManager.class);
    }

    @Override
    protected void awake() {

        // Naming
        this.kingdomNamingID = namingManager.getNamingIDFromNamingName(KingdomSetting.KINGDOM_NAMING);
        this.heraldryHandle = heraldryManager.getHeraldryHandleFromHeraldryName(KingdomSetting.KINGDOM_HERALDRY);
    }

    // Kingdom \\

    KingdomStruct resolveKingdom(KingdomAtlasStruct kingdomAtlasStruct, int seat, double year) {

        long provinceID = kingdomAtlasStruct.toProvinceID(kingdomAtlasStruct.getSeatProvince(seat));
        long seed = RandomUtility.mix64(BiomeFieldUtility.hashCell(
                kingdomAtlasStruct.getWorldHandle().getPersonalitySeed() ^ KingdomSetting.KINGDOM_HOUSE_SALT,
                Coordinate2Long.unpackX(provinceID), Coordinate2Long.unpackY(provinceID)));
        int house = resolveHouse(seed, year);
        KingdomStruct kingdomStruct = kingdomAtlasStruct.getSeatKingdoms().get(seat);

        if (kingdomStruct != null && kingdomStruct.getHouse() == house)
            return kingdomStruct;

        kingdomStruct = new KingdomStruct(
                provinceID,
                kingdomStruct != null
                        ? kingdomStruct.getKingdomName()
                        : drawName(kingdomAtlasStruct, provinceID, seed),
                heraldryHandle.drawArms(RandomUtility.mix64(seed + house)),
                house);
        kingdomAtlasStruct.getSeatKingdoms().set(seat, kingdomStruct);

        return kingdomStruct;
    }

    private int resolveHouse(long seed, double year) {

        double houses = year / KingdomSetting.KINGDOM_HOUSE_YEARS + RandomUtility.toUnitFloat(seed);
        int house = (int) Math.floor(houses);

        return houses - house < BiomeFieldUtility.hash01(seed ^ house) * KingdomSetting.KINGDOM_HOUSE_STRAY
                ? house - 1
                : house;
    }

    ArmsStruct drawFreeArms(WorldHandle worldHandle, long provinceID) {
        return heraldryHandle.drawArms(RandomUtility.mix64(BiomeFieldUtility.hashCell(
                worldHandle.getPersonalitySeed() ^ KingdomSetting.KINGDOM_FREE_ARMS_SALT,
                Coordinate2Long.unpackX(provinceID), Coordinate2Long.unpackY(provinceID))));
    }

    private String drawName(KingdomAtlasStruct kingdomAtlasStruct, long provinceID, long seed) {

        PlaceHeartStruct placeHeartStruct = new PlaceHeartStruct();

        placeManager.locateProvinceHeart(kingdomAtlasStruct.getWorldHandle(), provinceID, placeHeartStruct);

        return namingManager.drawName(
                kingdomNamingID,
                namingManager.getNamingIDFromNamingName(placeHeartStruct.getBiome().getTongueName()),
                seed ^ KingdomSetting.KINGDOM_NAME_SALT);
    }
}

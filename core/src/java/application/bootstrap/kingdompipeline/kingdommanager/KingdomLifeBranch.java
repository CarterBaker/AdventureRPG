package application.bootstrap.kingdompipeline.kingdommanager;

import java.util.concurrent.atomic.AtomicReferenceArray;

import application.bootstrap.kingdompipeline.KingdomSetting;
import application.bootstrap.kingdompipeline.economy.EconomyHandle;
import application.bootstrap.kingdompipeline.economymanager.EconomyManager;
import application.bootstrap.kingdompipeline.government.GovernmentHandle;
import application.bootstrap.kingdompipeline.kingdom.KingdomAtlasStruct;
import application.bootstrap.kingdompipeline.kingdom.ProvinceLifeStruct;
import application.bootstrap.kingdompipeline.util.KingdomWaveUtility;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;

class KingdomLifeBranch extends BranchPackage {

    /*
     * Any thread — works out how the people of a province live in a turn of the year, from the place, the turn and the
     * universe's seed alone. What they live by is what suits the ground best under whoever holds it. How well off they
     * are starts from what the land is worth and rises and sinks with good and bad years, which whole stretches of
     * country share, felt harder by some economies than by others; taxes take from it, some governments leave people
     * better off than others, and land that changed hands lately is poorer until the years since have healed it. The
     * turn now and the one before are kept for every province, since shops ask for both.
     */

    // Internal
    private EconomyManager economyManager;
    private KingdomClaimBranch kingdomClaimBranch;
    private KingdomHouseBranch kingdomHouseBranch;

    // Unsettled
    private ProvinceLifeStruct unsettledProvinceLifeStruct;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.economyManager = get(EconomyManager.class);
        this.kingdomClaimBranch = get(KingdomClaimBranch.class);
        this.kingdomHouseBranch = get(KingdomHouseBranch.class);
    }

    @Override
    protected void awake() {

        // Unsettled
        this.unsettledProvinceLifeStruct = new ProvinceLifeStruct(
                0L, economyManager.getEconomyHandleFromEconomyName(KingdomSetting.LIFE_UNSETTLED_ECONOMY), 0f,
                KingdomSetting.LIFE_UNSETTLED_PROSPERITY, KingdomSetting.LIFE_TAKEN_YEARS);
    }

    // Life \\

    ProvinceLifeStruct getUnsettledLife() {
        return unsettledProvinceLifeStruct;
    }

    ProvinceLifeStruct resolveLife(KingdomAtlasStruct kingdomAtlasStruct, int province, double year) {

        long turn = (long) Math.floor(year * KingdomSetting.LIFE_TURNS_PER_YEAR);
        AtomicReferenceArray<ProvinceLifeStruct> provinceLives = kingdomAtlasStruct.getProvinceLives();
        int slot = province * KingdomSetting.LIFE_TURNS_KEPT + (int) Math.floorMod(
                turn, (long) KingdomSetting.LIFE_TURNS_KEPT);
        ProvinceLifeStruct provinceLifeStruct = provinceLives.get(slot);

        if (provinceLifeStruct != null && provinceLifeStruct.getTurn() == turn)
            return provinceLifeStruct;

        provinceLifeStruct = live(kingdomAtlasStruct, province, turn);
        provinceLives.set(slot, provinceLifeStruct);

        return provinceLifeStruct;
    }

    private ProvinceLifeStruct live(KingdomAtlasStruct kingdomAtlasStruct, int province, long turn) {

        double year = (double) turn / KingdomSetting.LIFE_TURNS_PER_YEAR;
        int seat = kingdomClaimBranch.traceHolder(kingdomAtlasStruct, province, year);
        WorldHandle worldHandle = kingdomAtlasStruct.getWorldHandle();
        long provinceID = kingdomAtlasStruct.toProvinceID(province);
        boolean free = seat == KingdomSetting.KINGDOM_SEAT_NONE;
        GovernmentHandle governmentHandle = free
                ? kingdomHouseBranch.drawFreeGovernment(worldHandle, provinceID)
                : kingdomHouseBranch.resolveGovernment(kingdomAtlasStruct, seat, year);
        float tax = free
                ? kingdomHouseBranch.drawFreeTax(worldHandle, provinceID)
                : kingdomHouseBranch.resolveTax(kingdomAtlasStruct, seat, year);
        EconomyHandle economyHandle = economyManager.draw(
                kingdomAtlasStruct, province, governmentHandle,
                worldHandle.getPersonalitySeed() ^ KingdomSetting.ECONOMY_SALT);
        float heldYears = measureHeldYears(kingdomAtlasStruct, province, seat, year);
        float prosperity = KingdomSetting.LIFE_PROSPERITY_BASE
                + (kingdomAtlasStruct.getWorth(province) - KingdomSetting.LIFE_WORTH_MEAN)
                        * KingdomSetting.LIFE_WORTH_SHARE
                + harvest(kingdomAtlasStruct, province, year) * economyHandle.getSwing()
                - tax * KingdomSetting.LIFE_TAX_SHARE
                + governmentHandle.getEase()
                - Math.max(0f, 1f - heldYears / KingdomSetting.LIFE_TAKEN_YEARS) * KingdomSetting.LIFE_TAKEN_LOSS;

        return new ProvinceLifeStruct(turn, economyHandle, tax, Math.clamp(prosperity, 0f, 1f), heldYears);
    }

    // Years \\

    private float harvest(KingdomAtlasStruct kingdomAtlasStruct, int province, double year) {

        int cellX = province % kingdomAtlasStruct.getProvincesPerRow();
        int cellZ = province / kingdomAtlasStruct.getProvincesPerRow();
        double harvest = 0.0;

        for (int wave = 0; wave < KingdomSetting.LIFE_WAVE_YEARS.length; wave++) {

            int span = KingdomSetting.LIFE_WAVE_PROVINCES[wave];

            harvest += KingdomSetting.LIFE_WAVE_STRENGTHS[wave] * KingdomWaveUtility.sample(
                    BiomeFieldUtility.hashCell(
                            kingdomAtlasStruct.getWorldHandle().getPersonalitySeed()
                                    ^ (KingdomSetting.LIFE_WAVE_SALT + wave),
                            cellX / span, cellZ / span),
                    year, KingdomSetting.LIFE_WAVE_YEARS[wave]);
        }

        return (float) harvest;
    }

    private float measureHeldYears(KingdomAtlasStruct kingdomAtlasStruct, int province, int seat, double year) {

        for (int step = 1; step <= KingdomSetting.LIFE_TAKEN_STEPS; step++) {

            float yearsAgo = step * KingdomSetting.LIFE_TAKEN_YEARS / KingdomSetting.LIFE_TAKEN_STEPS;

            if (kingdomClaimBranch.traceHolder(kingdomAtlasStruct, province, year - yearsAgo) != seat)
                return yearsAgo - KingdomSetting.LIFE_TAKEN_YEARS / KingdomSetting.LIFE_TAKEN_STEPS;
        }

        return KingdomSetting.LIFE_TAKEN_YEARS;
    }
}

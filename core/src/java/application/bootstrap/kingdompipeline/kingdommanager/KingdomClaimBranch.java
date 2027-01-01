package application.bootstrap.kingdompipeline.kingdommanager;

import java.util.concurrent.atomic.AtomicLongArray;

import application.bootstrap.kingdompipeline.KingdomSetting;
import application.bootstrap.kingdompipeline.kingdom.KingdomAtlasStruct;
import application.bootstrap.kingdompipeline.util.KingdomWaveUtility;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.BranchPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.RandomUtility;

class KingdomClaimBranch extends BranchPackage {

    /*
     * Any thread — works out which seat holds a province on a day, from the place, the day and the universe's seed
     * alone, never from the day before, so any day can be asked for in any order. The might of a seat is what its land
     * is worth, what the form of government gives it and three slow waves of luck, and its claim on a province its
     * might less what the way there costs. The strongest claim holds the province, or nobody does where every claim is
     * weaker than the land asks for: good ground is taken by whoever can reach it, and a barren rock far out by nobody.
     * A seat a stronger claim reaches answers to it, and so on up, and might only grows along the way, so it always
     * ends. The land changes hands in wars: each theatre, a part of a cube face, settles who holds what every few
     * years, and the provinces that change then fall one after another. Since theatres settle at different times, the
     * seat found is asked who holds its own ground until one does hold its own, so every kingdom holds its capital.
     */

    // Internal
    private KingdomHouseBranch kingdomHouseBranch;

    // Internal \\

    @Override
    protected void get() {
        this.kingdomHouseBranch = get(KingdomHouseBranch.class);
    }

    // Hold \\

    int resolveHolder(KingdomAtlasStruct kingdomAtlasStruct, int province, double calendarDay, int daysPerYear) {

        AtomicLongArray provinceHolders = kingdomAtlasStruct.getProvinceHolders();
        int day = (int) Math.floor(calendarDay);
        long settled = provinceHolders.get(province);

        if (settled != 0L && Coordinate2Long.unpackX(settled) == day)
            return Coordinate2Long.unpackY(settled) - 1;

        int seat = traceHolder(kingdomAtlasStruct, province, (double) day / daysPerYear);

        provinceHolders.set(province, Coordinate2Long.pack(day, seat + 1));

        return seat;
    }

    int traceHolder(KingdomAtlasStruct kingdomAtlasStruct, int province, double year) {

        int seat = resolveLocal(kingdomAtlasStruct, province, year);

        for (int i = 0; i < KingdomSetting.KINGDOM_CLAIM_CHAIN_MAX && seat != KingdomSetting.KINGDOM_SEAT_NONE; i++) {

            int above = resolveLocal(kingdomAtlasStruct, kingdomAtlasStruct.getSeatProvince(seat), year);

            if (above == seat)
                return seat;

            seat = above;
        }

        int lowest = seat;

        for (int i = 0; i < KingdomSetting.KINGDOM_CLAIM_CHAIN_MAX && seat != KingdomSetting.KINGDOM_SEAT_NONE; i++) {
            seat = resolveLocal(kingdomAtlasStruct, kingdomAtlasStruct.getSeatProvince(seat), year);
            lowest = Math.min(lowest, seat);
        }

        return lowest;
    }

    private int resolveLocal(KingdomAtlasStruct kingdomAtlasStruct, int province, double year) {

        double settledYear = resolveSettledYear(kingdomAtlasStruct, province, year);
        int seat = findStrongestClaim(kingdomAtlasStruct, province, settledYear, KingdomSetting.KINGDOM_SEAT_NONE,
                resolveLeastClaim(kingdomAtlasStruct, province));

        for (int i = 0; i < KingdomSetting.KINGDOM_CLAIM_CHAIN_MAX && seat != KingdomSetting.KINGDOM_SEAT_NONE; i++) {

            int above = findStrongestClaim(
                    kingdomAtlasStruct, kingdomAtlasStruct.getSeatProvince(seat), settledYear, seat,
                    resolveMight(kingdomAtlasStruct, seat, settledYear) + KingdomSetting.KINGDOM_CLAIM_OWN_GROUND);

            if (above == seat)
                return seat;

            seat = above;
        }

        return seat;
    }

    private double resolveLeastClaim(KingdomAtlasStruct kingdomAtlasStruct, int province) {
        return KingdomSetting.KINGDOM_CLAIM_FREE + KingdomSetting.KINGDOM_CLAIM_UNWANTED * Math.max(0.0,
                1.0 - kingdomAtlasStruct.getWorth(province) / KingdomSetting.KINGDOM_CLAIM_WANTED_WORTH);
    }

    private int findStrongestClaim(
            KingdomAtlasStruct kingdomAtlasStruct,
            int province,
            double year,
            int ownSeat,
            double leastClaim) {

        int strongest = ownSeat;
        double strongestClaim = leastClaim;

        for (int way = kingdomAtlasStruct.getWayStart(province); way < kingdomAtlasStruct.getWayEnd(province); way++) {

            int seat = kingdomAtlasStruct.getWaySeat(way);

            if (seat == ownSeat)
                continue;

            double claim = resolveMight(kingdomAtlasStruct, seat, year) - kingdomAtlasStruct.getWayCost(way);

            if (claim <= strongestClaim)
                continue;

            strongest = seat;
            strongestClaim = claim;
        }

        return strongest;
    }

    // Might \\

    private double resolveMight(KingdomAtlasStruct kingdomAtlasStruct, int seat, double year) {

        long seed = kingdomAtlasStruct.getWorldHandle().getPersonalitySeed() ^ KingdomSetting.KINGDOM_MIGHT_SALT;
        double might = KingdomSetting.KINGDOM_MIGHT_BASE
                + KingdomSetting.KINGDOM_MIGHT_WORTH
                * kingdomAtlasStruct.getWorth(kingdomAtlasStruct.getSeatProvince(seat))
                + kingdomHouseBranch.resolveGovernment(kingdomAtlasStruct, seat, year).getMight();

        for (int wave = 0; wave < KingdomSetting.KINGDOM_MIGHT_WAVE_YEARS.length; wave++)
            might += KingdomSetting.KINGDOM_MIGHT_WAVE_STRENGTHS[wave] * KingdomWaveUtility.sample(
                    BiomeFieldUtility.hashCell(seed, kingdomAtlasStruct.getSeatProvince(seat), wave), year,
                    KingdomSetting.KINGDOM_MIGHT_WAVE_YEARS[wave]);

        return might;
    }

    // War \\

    private double resolveSettledYear(KingdomAtlasStruct kingdomAtlasStruct, int province, double year) {

        int provincesPerFace = kingdomAtlasStruct.getProvincesPerFace();
        int theatresPerFace = KingdomSetting.KINGDOM_THEATRES_PER_FACE;
        int cellX = province % kingdomAtlasStruct.getProvincesPerRow();
        int cellZ = province / kingdomAtlasStruct.getProvincesPerRow();
        int theatreX = cellX / provincesPerFace * theatresPerFace
                + cellX % provincesPerFace * theatresPerFace / provincesPerFace;
        long seed = RandomUtility.mix64(BiomeFieldUtility.hashCell(
                kingdomAtlasStruct.getWorldHandle().getPersonalitySeed() ^ KingdomSetting.KINGDOM_BEAT_SALT,
                theatreX, cellZ * theatresPerFace / provincesPerFace));
        double beats = year / KingdomSetting.KINGDOM_BEAT_YEARS + RandomUtility.toUnitFloat(seed);
        long beat = (long) Math.floor(beats);
        double turn = BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                seed + beat ^ KingdomSetting.KINGDOM_BEAT_TURN_SALT, cellX, cellZ));

        return (beats - beat < turn * KingdomSetting.KINGDOM_BEAT_WAR_SHARE ? beat - 1L : beat)
                * KingdomSetting.KINGDOM_BEAT_YEARS;
    }
}

package application.bootstrap.rankpipeline.rank;

import engine.root.DataPackage;

public class RankData extends DataPackage {

    /*
     * Immutable rank loaded from ARPG: what it is called, the deed being raised to it is, the profession it hands over
     * (none when the deed alone opens one), whether every giver may give it anew, how well a giver must think of
     * whoever seeks it, what is said to be wanting when it does not, and what else it asks.
     */

    // Identity
    private final String rankName;
    private final short rankID;
    private final int seed;
    private final String called;

    // Gift
    private final short deedID;
    private final short professionID;
    private final boolean each;

    // Tests
    private final float regardMin;
    private final String trust;
    private final RankTestStruct[] tests;

    // Constructor \\

    public RankData(
            String rankName,
            short rankID,
            int seed,
            String called,
            short deedID,
            short professionID,
            boolean each,
            float regardMin,
            String trust,
            RankTestStruct[] tests) {

        // Identity
        this.rankName = rankName;
        this.rankID = rankID;
        this.seed = seed;
        this.called = called;

        // Gift
        this.deedID = deedID;
        this.professionID = professionID;
        this.each = each;

        // Tests
        this.regardMin = regardMin;
        this.trust = trust;
        this.tests = tests;
    }

    // Accessible \\

    public String getRankName() {
        return rankName;
    }

    public short getRankID() {
        return rankID;
    }

    public int getSeed() {
        return seed;
    }

    public String getCalled() {
        return called;
    }

    public short getDeedID() {
        return deedID;
    }

    public short getProfessionID() {
        return professionID;
    }

    public boolean isEach() {
        return each;
    }

    public float getRegardMin() {
        return regardMin;
    }

    public String getTrust() {
        return trust;
    }

    public RankTestStruct[] getTests() {
        return tests;
    }
}

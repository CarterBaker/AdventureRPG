package application.bootstrap.rankpipeline.rank;

import engine.root.EngineSetting;
import engine.root.HandlePackage;

public class RankHandle extends HandlePackage {

    /*
     * Runtime reference to a loaded rank, delegating to its RankData.
     */

    // Internal
    private RankData rankData;

    // Constructor \\

    public void constructor(RankData rankData) {
        this.rankData = rankData;
    }

    // Accessible \\

    public String getRankName() {
        return rankData.getRankName();
    }

    public short getRankID() {
        return rankData.getRankID();
    }

    public int getSeed() {
        return rankData.getSeed();
    }

    public String getCalled() {
        return rankData.getCalled();
    }

    public short getDeedID() {
        return rankData.getDeedID();
    }

    public boolean hasProfession() {
        return rankData.getProfessionID() != EngineSetting.REGISTRY_RESERVED_ID;
    }

    public short getProfessionID() {
        return rankData.getProfessionID();
    }

    public boolean isEach() {
        return rankData.isEach();
    }

    public float getRegardMin() {
        return rankData.getRegardMin();
    }

    public String getTrust() {
        return rankData.getTrust();
    }

    public RankTestStruct[] getTests() {
        return rankData.getTests();
    }
}

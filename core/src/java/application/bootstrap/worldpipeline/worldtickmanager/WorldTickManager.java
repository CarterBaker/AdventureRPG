package application.bootstrap.worldpipeline.worldtickmanager;

import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.ManagerPackage;

public class WorldTickManager extends ManagerPackage {

    /*
     * Drives the world's per-block-type tick cycle and the growth of its
     * coverings. FULL, PARTIAL, COMPLEX, LIQUID, coverage and melting each own their
     * own frame interval and counter rather than sharing one cycle length,
     * so a branch that must run often (liquid) and branches that can run
     * rarely are both just their own WorldSetting interval. The subchunk
     * rebuilds liquid and coverage queue drain every frame within their own
     * budget. Every branch is held rather than advanced on any frame
     * WorldStreamManager reports as a player-wrap frame, so no tick ever
     * competes with that rebuild for the same frame.
     */

    // Internal
    private WorldStreamManager worldStreamManager;

    // Branches
    private FullTickBranch fullTickBranch;
    private PartialTickBranch partialTickBranch;
    private ComplexTickBranch complexTickBranch;
    private LiquidTickBranch liquidTickBranch;
    private CoverageTickBranch coverageTickBranch;
    private MeltTickBranch meltTickBranch;
    private SubChunkRebuildBranch subChunkRebuildBranch;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.fullTickBranch = create(FullTickBranch.class);
        this.partialTickBranch = create(PartialTickBranch.class);
        this.complexTickBranch = create(ComplexTickBranch.class);
        this.liquidTickBranch = create(LiquidTickBranch.class);
        this.coverageTickBranch = create(CoverageTickBranch.class);
        this.meltTickBranch = create(MeltTickBranch.class);
        this.subChunkRebuildBranch = create(SubChunkRebuildBranch.class);
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    // Tick Dispatch \\

    @Override
    protected void update() {

        if (worldStreamManager.isWrappingPlayer())
            return;

        if (fullTickBranch.advance())
            fullTickBranch.tick();

        if (partialTickBranch.advance())
            partialTickBranch.tick();

        if (complexTickBranch.advance())
            complexTickBranch.tick();

        if (liquidTickBranch.advance())
            liquidTickBranch.tick();

        if (coverageTickBranch.advance())
            coverageTickBranch.tick();

        if (meltTickBranch.advance())
            meltTickBranch.tick();

        subChunkRebuildBranch.rebuildPending();
    }
}
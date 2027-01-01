package application.bootstrap.worldpipeline;

import application.bootstrap.worldpipeline.architecturemanager.ArchitectureManager;
import application.bootstrap.worldpipeline.awaylifemanager.AwayLifeManager;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.cavebiomemanager.CaveBiomeManager;
import application.bootstrap.worldpipeline.constructdraftmanager.ConstructDraftManager;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.coveringmanager.CoveringManager;
import application.bootstrap.worldpipeline.gridmanager.GridManager;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.liquidmanager.LiquidManager;
import application.bootstrap.worldpipeline.particlemanager.PuffManager;
import application.bootstrap.worldpipeline.passagemanager.PassageManager;
import application.bootstrap.worldpipeline.placemanager.PlaceManager;
import application.bootstrap.worldpipeline.rivermanager.RiverManager;
import application.bootstrap.worldpipeline.roadmanager.RoadManager;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemManager;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldrendermanager.WorldRenderManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import application.bootstrap.worldpipeline.worldtickmanager.WorldTickManager;
import engine.root.PipelinePackage;

public class WorldPipeline extends PipelinePackage {

    /*
     * Registers all world pipeline managers in dependency order. Cross-system references resolve in each manager's
     * get() phase after all managers are created. CoveringManager follows BlockManager, whose blocks its coverings name
     * as hosts, and CaveBiomeManager follows both, since a cave biome lines its caves with blocks and coverings, ahead
     * of the biomes that hold cave biomes beneath them. PlaceManager follows BiomeManager, whose stretches and patches
     * it names. WorldStreamManager must update before WorldRenderManager each frame so the render queue is current when
     * rendering runs. WorldTickManager is registered immediately after WorldStreamManager so its update() runs later in
     * the same frame, after that frame's wrap state is known. RiverManager follows WorldGenerationManager, whose bare
     * land it plans rivers against and which carves them into every column, and its update restreams whatever a
     * background drainage rebuild changed. ConstructManager follows WorldGenerationManager, whose terrain probe it
     * anchors constructs against, and ConstructDraftManager, the structure drafting table that draws constructs,
     * follows it; the settlement managers follow it in the order they resolve one another: roads, laid by road
     * constructs, passages, cut by passage constructs, the architectures that fill every construct's block slots, the
     * layouts constructs are laid as, and the settlements built from them all. AwayLifeManager follows the settlements,
     * whose ground the structures a player stands while away keep clear of, and resolves the constructs every away life
     * stands. TreeManager follows in turn, so the game day it publishes each frame is current before the world streams.
     */

    // Internal \\

    @Override
    protected void create() {

        create(WorldManager.class);
        create(BlockManager.class);
        create(CoveringManager.class);
        create(CaveBiomeManager.class);
        create(BiomeManager.class);
        create(PlaceManager.class);
        create(LiquidManager.class);
        create(WorldGenerationManager.class);
        create(RiverManager.class);
        create(ConstructManager.class);
        create(ConstructDraftManager.class);
        create(RoadManager.class);
        create(PassageManager.class);
        create(ArchitectureManager.class);
        create(LayoutManager.class);
        create(SettlementManager.class);
        create(AwayLifeManager.class);
        create(TreeManager.class);
        create(GridManager.class);
        create(WorldStreamManager.class);
        create(WorldTickManager.class);
        create(WorldRenderManager.class);
        create(WorldItemManager.class);
        create(PuffManager.class);
    }
}
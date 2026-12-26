package application.bootstrap.universepipeline;

import application.bootstrap.universepipeline.atommanager.AtomManager;
import application.bootstrap.universepipeline.particlemanager.ParticleManager;
import application.bootstrap.universepipeline.spacemanager.SpaceManager;
import application.bootstrap.universepipeline.starmanager.StarManager;
import application.bootstrap.universepipeline.substancemanager.SubstanceManager;
import application.bootstrap.universepipeline.universemanager.UniverseManager;
import engine.root.PipelinePackage;

public class UniversePipeline extends PipelinePackage {

    /*
     * Registers the atoms everything is made of, the particles built from them
     * that every atmosphere is mixed from and the substances everything solid
     * is made of, then the universe itself: its stars and the planets that
     * circle them, the stars as they are seen from anywhere, and where each
     * planet stands. The pipeline is created ahead of the entity pipeline,
     * whose species name particles, and of the world pipeline, whose planets
     * do. The items made before it ask for the substances they name on demand.
     */

    // Internal \\

    @Override
    protected void create() {

        create(AtomManager.class);
        create(ParticleManager.class);
        create(SubstanceManager.class);
        create(UniverseManager.class);
        create(StarManager.class);
        create(SpaceManager.class);
    }
}

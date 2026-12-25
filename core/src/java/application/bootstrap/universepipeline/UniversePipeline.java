package application.bootstrap.universepipeline;

import application.bootstrap.universepipeline.atommanager.AtomManager;
import application.bootstrap.universepipeline.particlemanager.ParticleManager;
import application.bootstrap.universepipeline.spacemanager.SpaceManager;
import application.bootstrap.universepipeline.universemanager.UniverseManager;
import engine.root.PipelinePackage;

public class UniversePipeline extends PipelinePackage {

    /*
     * Registers the atoms everything is made of, the particles built from them
     * that every atmosphere is mixed from, then the universe itself: its stars
     * and the planets that circle them, and where each of them stands. The
     * pipeline is created ahead of the entity pipeline, whose species name
     * particles, and of the world pipeline, whose planets do.
     */

    // Internal \\

    @Override
    protected void create() {

        create(AtomManager.class);
        create(ParticleManager.class);
        create(UniverseManager.class);
        create(SpaceManager.class);
    }
}

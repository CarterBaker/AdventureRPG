package application.bootstrap.historypipeline;

import application.bootstrap.historypipeline.historymanager.HistoryManager;
import engine.root.PipelinePackage;

public class HistoryPipeline extends PipelinePackage {

    /*
     * Registers the history pipeline: what happened before today, and who still knows of it. HistoryManager owns what
     * is true of a universe's past, hides each thing as deep as the universe's seed draws it, and answers what a being
     * knows of it and how surely. The pipeline is created after the lore pipeline, whose aspects its facts answer, and
     * the universe and calendar pipelines, whose seed and day it is worked out from.
     */

    // Internal \\

    @Override
    protected void create() {
        create(HistoryManager.class);
    }
}

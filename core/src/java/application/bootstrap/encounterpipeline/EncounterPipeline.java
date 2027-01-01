package application.bootstrap.encounterpipeline;

import application.bootstrap.encounterpipeline.effectmanager.EffectManager;
import application.bootstrap.encounterpipeline.encountermanager.EncounterManager;
import application.bootstrap.encounterpipeline.factmanager.FactManager;
import engine.root.PipelinePackage;

public class EncounterPipeline extends PipelinePackage {

    /*
     * Registers the encounter pipeline: everything that can come up between a person and a player. FactManager holds
     * every fact an encounter may ask about, EffectManager everything one may bring about, each read and carried out by
     * small branches any pipeline can add to, and EncounterManager the encounters themselves, which are data. The
     * pipeline is created ahead of the dialogue pipeline, whose models are sized by the replies encounters add.
     */

    // Internal \\

    @Override
    protected void create() {

        create(FactManager.class);
        create(EffectManager.class);
        create(EncounterManager.class);
    }
}

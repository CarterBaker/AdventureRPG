package application.bootstrap.progressionpipeline.progressionmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.NourishmentHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemServingStruct;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.BranchPackage;

class NourishmentBranch extends BranchPackage {

    /*
     * What food, drink and draughts do for ProgressionManager. consume() takes one in the place of the last of its
     * kind, digest() gives back its health bit by bit, wounded or not, and lets go of it once it has nothing more to
     * give, and accumulate() adds what every one still lasting lends to a being's stats.
     */

    // Internal
    private VitalityBranch vitalityBranch;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.vitalityBranch = get(VitalityBranch.class);
    }

    // Consume \\

    boolean consume(EntityInstance entityInstance, ItemDefinitionHandle itemDefinitionHandle, float age) {

        if (entityInstance.getStatisticsHandle().isDefeated())
            return false;

        NourishmentHandle nourishmentHandle = entityInstance.getNourishmentHandle();
        String kind = itemDefinitionHandle.getServing().getKind();

        for (int i = nourishmentHandle.getServingCount() - 1; i >= 0; i--)
            if (nourishmentHandle.getServing(i).getServing().getKind().equals(kind))
                nourishmentHandle.remove(i);

        nourishmentHandle.add(itemDefinitionHandle, age);

        return true;
    }

    // Digest \\

    void digest(EntityInstance entityInstance, float deltaTime) {

        NourishmentHandle nourishmentHandle = entityInstance.getNourishmentHandle();

        for (int i = nourishmentHandle.getServingCount() - 1; i >= 0; i--) {

            ItemServingStruct itemServingStruct = nourishmentHandle.getServing(i).getServing();
            float priorAge = nourishmentHandle.getAge(i);
            float age = priorAge + deltaTime;
            float healthSeconds = itemServingStruct.getHealthSeconds();
            float lastingSeconds = itemServingStruct.getLastingSeconds();

            nourishmentHandle.setAge(i, age);

            if (priorAge < healthSeconds)
                vitalityBranch.heal(entityInstance, itemServingStruct.getHealthShare()
                        * (Math.min(age, healthSeconds) - priorAge) / healthSeconds);

            if (age >= healthSeconds && age >= lastingSeconds)
                nourishmentHandle.remove(i);
            else if (priorAge < lastingSeconds && age >= lastingSeconds)
                nourishmentHandle.markChanged();
        }
    }

    // Accumulate \\

    void accumulate(EntityInstance entityInstance, float[] totals) {

        NourishmentHandle nourishmentHandle = entityInstance.getNourishmentHandle();

        for (int i = 0; i < nourishmentHandle.getServingCount(); i++) {

            ItemServingStruct itemServingStruct = nourishmentHandle.getServing(i).getServing();
            ValueMapStruct statsValueMapStruct = itemServingStruct.getStats();

            if (nourishmentHandle.getAge(i) >= itemServingStruct.getLastingSeconds())
                continue;

            for (int j = 0; j < statsValueMapStruct.size(); j++)
                totals[statsValueMapStruct.getID(j)] += statsValueMapStruct.getValue(j);
        }
    }
}

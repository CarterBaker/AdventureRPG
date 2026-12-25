package application.bootstrap.progressionpipeline.progressionmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.ProgressionHandle;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class AttributeBranch extends BranchPackage {

    /*
     * Attribute points for ProgressionManager. Points are staged first —
     * placed against a being's unspent points, never past them, and never
     * below nothing in any attribute — and count for nothing until confirm()
     * spends them into the attributes for good; clear() lets a staging go
     * without spending anything. Nothing ever takes a confirmed point back. A
     * cap holds every attribute at most so high while staging, as character
     * creation caps them. spendByWeights() spends every unspent point at once
     * the way an NPC grows: each point to whichever weighted attribute lags
     * furthest behind its share, so the spread follows the weights however
     * many points there are, or evenly when no weights are given. restore()
     * puts back an attribute as a save kept it.
     */

    // Stage \\

    boolean stage(EntityInstance entityInstance, short attributeID, int points, int cap) {

        ProgressionHandle progressionHandle = entityInstance.getProgressionHandle();
        int staged = progressionHandle.getStaged(attributeID) + points;

        if (staged < 0)
            return false;

        if (points > 0 && progressionHandle.getStagedTotal() + points > progressionHandle.getUnspentPoints())
            return false;

        if (progressionHandle.getAttribute(attributeID) + staged > cap)
            return false;

        progressionHandle.setStaged(attributeID, staged);

        return true;
    }

    void clear(EntityInstance entityInstance) {

        ProgressionHandle progressionHandle = entityInstance.getProgressionHandle();

        for (short attributeID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                attributeID < progressionHandle.getAttributeCount();
                attributeID++)
            progressionHandle.setStaged(attributeID, 0);
    }

    boolean confirm(EntityInstance entityInstance) {

        ProgressionHandle progressionHandle = entityInstance.getProgressionHandle();
        int stagedTotal = progressionHandle.getStagedTotal();

        if (stagedTotal == 0)
            return false;

        for (short attributeID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                attributeID < progressionHandle.getAttributeCount();
                attributeID++) {

            progressionHandle.setAttribute(
                    attributeID,
                    progressionHandle.getAttribute(attributeID) + progressionHandle.getStaged(attributeID));
            progressionHandle.setStaged(attributeID, 0);
        }

        progressionHandle.setUnspentPoints(progressionHandle.getUnspentPoints() - stagedTotal);
        progressionHandle.markChanged();

        return true;
    }

    // Restore \\

    void restore(EntityInstance entityInstance, short attributeID, int value) {

        ProgressionHandle progressionHandle = entityInstance.getProgressionHandle();

        progressionHandle.setAttribute(attributeID, Math.max(ProgressionSetting.ATTRIBUTE_START, value));
        progressionHandle.markChanged();
    }

    // Spend \\

    void spendByWeights(EntityInstance entityInstance, ValueMapStruct valueMapStruct) {

        ProgressionHandle progressionHandle = entityInstance.getProgressionHandle();
        float totalWeight = valueMapStruct.getTotal();

        clear(entityInstance);

        while (progressionHandle.getUnspentPoints() > 0) {

            short attributeID = totalWeight > 0f
                    ? findLaggingAttribute(progressionHandle, valueMapStruct, totalWeight)
                    : findLowestAttribute(progressionHandle);

            progressionHandle.setAttribute(attributeID, progressionHandle.getAttribute(attributeID) + 1);
            progressionHandle.setUnspentPoints(progressionHandle.getUnspentPoints() - 1);
        }

        progressionHandle.markChanged();
    }

    private short findLaggingAttribute(
            ProgressionHandle progressionHandle,
            ValueMapStruct valueMapStruct,
            float totalWeight) {

        int spent = 0;

        for (int i = 0; i < valueMapStruct.size(); i++)
            spent += progressionHandle.getAttribute(valueMapStruct.getID(i)) - ProgressionSetting.ATTRIBUTE_START;

        short lagging = valueMapStruct.getID(0);
        float largestLag = -Float.MAX_VALUE;

        for (int i = 0; i < valueMapStruct.size(); i++) {

            float share = (spent + 1) * valueMapStruct.getValue(i) / totalWeight;
            float lag = share
                    - (progressionHandle.getAttribute(valueMapStruct.getID(i)) - ProgressionSetting.ATTRIBUTE_START);

            if (lag > largestLag) {
                largestLag = lag;
                lagging = valueMapStruct.getID(i);
            }
        }

        return lagging;
    }

    private short findLowestAttribute(ProgressionHandle progressionHandle) {

        short lowest = EngineSetting.REGISTRY_RESERVED_ID + 1;

        for (short attributeID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                attributeID < progressionHandle.getAttributeCount();
                attributeID++)
            if (progressionHandle.getAttribute(attributeID) < progressionHandle.getAttribute(lowest))
                lowest = attributeID;

        return lowest;
    }
}

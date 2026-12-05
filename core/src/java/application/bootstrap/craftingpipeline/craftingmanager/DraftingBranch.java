package application.bootstrap.craftingpipeline.craftingmanager;

import application.bootstrap.craftingpipeline.drafting.DraftBlueprintStruct;
import application.bootstrap.craftingpipeline.drafting.DraftSessionInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class DraftingBranch extends BranchPackage {

    /*
     * The operations every drafting table shares, for CraftingManager:
     * stepping the history back and forth and renaming the blueprint on the
     * sheet. Each table builds what changed afterwards in its own way.
     */

    // History \\

    // The last change taken back, its status shown — false when there was none
    <B extends DraftBlueprintStruct<B>> boolean undo(DraftSessionInstance<B> session) {

        if (!session.undo())
            return false;

        session.setStatus(EngineSetting.DRAFTING_STATUS_UNDONE);

        return true;
    }

    <B extends DraftBlueprintStruct<B>> boolean redo(DraftSessionInstance<B> session) {

        if (!session.redo())
            return false;

        session.setStatus(EngineSetting.DRAFTING_STATUS_REDONE);

        return true;
    }

    // Naming \\

    // The name typed put on the blueprint, the naming ended; the blueprint as it stood before, for the table to keep
    // in its history, or null when the name was empty or unchanged
    <B extends DraftBlueprintStruct<B>> B rename(DraftSessionInstance<B> session, String displayName) {

        session.endNaming();

        B blueprint = session.getBlueprint();

        if (displayName.isEmpty() || displayName.equals(blueprint.getDisplayName()))
            return null;

        B before = blueprint.copy();
        blueprint.setDisplayName(displayName);

        return before;
    }
}

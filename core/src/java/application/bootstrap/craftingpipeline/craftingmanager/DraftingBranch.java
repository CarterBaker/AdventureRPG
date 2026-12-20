package application.bootstrap.craftingpipeline.craftingmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.drafting.DraftBlueprintStruct;
import application.bootstrap.craftingpipeline.drafting.DraftSessionInstance;
import engine.root.BranchPackage;

class DraftingBranch extends BranchPackage {

    /*
     * The operations every drafting table shares, for CraftingManager:
     * stepping the history back and forth and renaming the blueprint on the
     * sheet. Each table builds what changed afterwards in its own way.
     */

    // History \\

    <B extends DraftBlueprintStruct<B>> boolean undo(DraftSessionInstance<B> session) {

        if (!session.undo())
            return false;

        session.setStatus(CraftingSetting.DRAFTING_STATUS_UNDONE);

        return true;
    }

    <B extends DraftBlueprintStruct<B>> boolean redo(DraftSessionInstance<B> session) {

        if (!session.redo())
            return false;

        session.setStatus(CraftingSetting.DRAFTING_STATUS_REDONE);

        return true;
    }

    // Naming \\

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

package application.bootstrap.lorepipeline.loremanager;

import application.bootstrap.lorepipeline.lore.LoreHearerStruct;
import application.bootstrap.lorepipeline.lore.LoreTellingStruct;
import engine.root.BranchPackage;

abstract class LoreSourceBranch extends BranchPackage {

    /*
     * One part of the game's own data that people can be asked about, such as its items. gather() names everything the
     * source holds to LoreIndexBranch, under numbers of the source's own, and tell() puts what the being asked knows of
     * one of them into facts, leaving the telling empty when it knows nothing of it.
     */

    // Gather \\

    abstract void gather(LoreIndexBranch loreIndexBranch);

    // Tell \\

    abstract void tell(int subjectID, LoreHearerStruct loreHearerStruct, LoreTellingStruct loreTellingStruct);
}

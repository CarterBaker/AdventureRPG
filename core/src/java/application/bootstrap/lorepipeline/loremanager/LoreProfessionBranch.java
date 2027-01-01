package application.bootstrap.lorepipeline.loremanager;

import application.bootstrap.lorepipeline.LoreSetting;
import application.bootstrap.lorepipeline.aspectmanager.AspectManager;
import application.bootstrap.lorepipeline.lore.LoreHearerStruct;
import application.bootstrap.lorepipeline.lore.LoreTellingStruct;
import application.bootstrap.lorepipeline.util.LoreWordUtility;
import application.bootstrap.progressionpipeline.profession.ProfessionHandle;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import engine.root.EngineSetting;

class LoreProfessionBranch extends LoreSourceBranch {

    /*
     * Tells what each profession is, for LoreManager, in the words of its own description. Everybody knows as much.
     */

    // Internal
    private ProfessionManager professionManager;
    private AspectManager aspectManager;

    // Aspects
    private short whatAspectID;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.professionManager = get(ProfessionManager.class);
        this.aspectManager = get(AspectManager.class);
    }

    // Gather \\

    @Override
    void gather(LoreIndexBranch loreIndexBranch) {

        // Aspects
        this.whatAspectID = aspectManager.getAspectIDFromAspectName(LoreSetting.LORE_ASPECT_WHAT);

        for (short professionID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                professionID < professionManager.getProfessionIDCount(); professionID++)
            loreIndexBranch.add(
                    professionManager.getProfessionHandleFromProfessionID(professionID).getDisplayName(),
                    LoreSetting.LORE_SOURCE_PROFESSIONS, professionID);
    }

    // Tell \\

    @Override
    void tell(int subjectID, LoreHearerStruct loreHearerStruct, LoreTellingStruct loreTellingStruct) {

        ProfessionHandle professionHandle = professionManager.getProfessionHandleFromProfessionID((short) subjectID);

        LoreWordUtility.appendDescribed(
                loreTellingStruct.beginFact(whatAspectID),
                professionHandle.getDisplayName(), professionHandle.getDescription());
    }
}

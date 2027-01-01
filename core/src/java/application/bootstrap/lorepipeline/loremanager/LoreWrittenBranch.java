package application.bootstrap.lorepipeline.loremanager;

import application.bootstrap.lawpipeline.crime.CrimeHandle;
import application.bootstrap.lorepipeline.LoreSetting;
import application.bootstrap.lorepipeline.aspectmanager.AspectManager;
import application.bootstrap.lorepipeline.lore.LoreHandle;
import application.bootstrap.lorepipeline.lore.LoreHearerStruct;
import application.bootstrap.lorepipeline.lore.LoreTellingStruct;
import engine.root.EngineSetting;

class LoreWrittenBranch extends LoreSourceBranch {

    /*
     * Tells what is written of how the world works, for LoreManager, to those whose profession knows of it. Lore about
     * a crime opens with the law on it, read from the crime itself. It is named to the index ahead of everything the
     * other sources hold.
     */

    // Internal
    private LoreManager loreManager;
    private AspectManager aspectManager;

    // Aspects
    private short dangerAspectID;
    private short howAspectID;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.loreManager = get(LoreManager.class);
        this.aspectManager = get(AspectManager.class);
    }

    // Gather \\

    @Override
    void gather(LoreIndexBranch loreIndexBranch) {

        // Aspects
        this.dangerAspectID = aspectManager.getAspectIDFromAspectName(LoreSetting.LORE_ASPECT_DANGER);
        this.howAspectID = aspectManager.getAspectIDFromAspectName(LoreSetting.LORE_ASPECT_HOW);

        for (short loreID = EngineSetting.REGISTRY_RESERVED_ID + 1; loreID < loreManager.getLoreIDCount(); loreID++) {

            if (!loreManager.hasLore(loreID))
                continue;

            for (String phrase : loreManager.getLoreHandleFromLoreID(loreID).getRaisedBy())
                loreIndexBranch.add(phrase, LoreSetting.LORE_SOURCE_WRITTEN, loreID);
        }
    }

    // Tell \\

    @Override
    void tell(int subjectID, LoreHearerStruct loreHearerStruct, LoreTellingStruct loreTellingStruct) {

        if (!loreManager.hasLore((short) subjectID))
            return;

        LoreHandle loreHandle = loreManager.getLoreHandleFromLoreID((short) subjectID);

        if (!loreHandle.isKnownBy(loreHearerStruct.getProfessionID()))
            return;

        if (loreHandle.getCrimeHandle() != null)
            tellCrime(loreHandle.getCrimeHandle(), loreHearerStruct, loreTellingStruct);

        for (int i = 0; i < loreHandle.getFactCount(); i++)
            loreTellingStruct.beginFact(loreHandle.getFactAspectID(i)).append(loreHandle.getFact(i));
    }

    private void tellCrime(
            CrimeHandle crimeHandle,
            LoreHearerStruct loreHearerStruct,
            LoreTellingStruct loreTellingStruct) {

        float fineScale = loreHearerStruct.getGovernment() != null
                ? loreHearerStruct.getGovernment().resolveFineScale(crimeHandle.getCrimeID())
                : 1f;

        StringBuilder stringBuilder = loreTellingStruct.beginFact(dangerAspectID)
                .append(LoreSetting.LORE_CRIME_CHARGE).append(crimeHandle.getCharge())
                .append(LoreSetting.LORE_CRIME_FINE).append((int) Math.ceil(crimeHandle.getFine() * fineScale))
                .append(LoreSetting.LORE_CRIME_COIN);

        if (crimeHandle.getWorthShare() > 0f)
            stringBuilder.append(LoreSetting.LORE_CRIME_WORTH);

        stringBuilder.append(LoreSetting.LORE_FACT_CLOSE);
        loreTellingStruct.beginFact(howAspectID)
                .append(LoreSetting.LORE_CRIME_REMEMBERED).append(Math.round(crimeHandle.getRememberedDays()))
                .append(LoreSetting.LORE_CRIME_DAYS);
    }
}

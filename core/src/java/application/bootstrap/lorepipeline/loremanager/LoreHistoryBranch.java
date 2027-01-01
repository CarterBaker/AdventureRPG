package application.bootstrap.lorepipeline.loremanager;

import application.bootstrap.historypipeline.history.HistoryHandle;
import application.bootstrap.historypipeline.historymanager.HistoryManager;
import application.bootstrap.lorepipeline.LoreSetting;
import application.bootstrap.lorepipeline.lore.LoreHearerStruct;
import application.bootstrap.lorepipeline.lore.LoreTellingStruct;
import engine.root.EngineSetting;

class LoreHistoryBranch extends LoreSourceBranch {

    /*
     * Tells of what happened before today, for LoreManager. HistoryManager holds all of it and weighs who still knows
     * of it, and how surely.
     */

    // Internal
    private HistoryManager historyManager;

    // Internal \\

    @Override
    protected void get() {
        this.historyManager = get(HistoryManager.class);
    }

    // Gather \\

    @Override
    void gather(LoreIndexBranch loreIndexBranch) {
        for (short historyID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                historyID < historyManager.getHistoryIDCount(); historyID++) {

            if (!historyManager.hasHistory(historyID))
                continue;

            HistoryHandle historyHandle = historyManager.getHistoryHandleFromHistoryID(historyID);

            for (String phrase : historyHandle.getRaisedBy())
                loreIndexBranch.add(phrase, LoreSetting.LORE_SOURCE_HISTORY, historyID);
        }
    }

    // Tell \\

    @Override
    void tell(int subjectID, LoreHearerStruct loreHearerStruct, LoreTellingStruct loreTellingStruct) {
        historyManager.tell((short) subjectID, loreHearerStruct, loreTellingStruct);
    }
}

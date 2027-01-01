package application.bootstrap.historypipeline.historymanager;

import java.io.File;

import application.bootstrap.historypipeline.HistorySetting;
import application.bootstrap.historypipeline.history.HistoryData;
import application.bootstrap.historypipeline.history.HistoryFactStruct;
import application.bootstrap.historypipeline.history.HistoryHandle;
import application.bootstrap.lorepipeline.aspectmanager.AspectManager;
import application.bootstrap.lorepipeline.lore.LoreSureness;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class HistoryBuilder extends BuilderPackage {

    /*
     * Parses history ARPG files and builds HistoryHandle instances. Each file lists what happened under a "histories"
     * array, each named by its "name": the words it is "raised_by", the "age" of the calendar it happened in and the
     * "year" of that age, the "obscurity_min" and "obscurity_max" each universe draws how well it is hidden between,
     * and its "facts" from the plainest to the deepest. A fact names the "aspects" it answers, the "depth" it lies
     * below the rest, the "trust" somebody must have earned to be told it, nobody being refused when it gives none, and
     * its lines: the "fact" itself, and the "half" remembered of it and the "hearsay" that goes round of it where those
     * differ. A line may hold "<ago>", the years since in round hundreds.
     */

    // Internal
    private HistoryManager historyManager;
    private AspectManager aspectManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.historyManager = get(HistoryManager.class);
        this.aspectManager = get(AspectManager.class);
    }

    // Build \\

    ObjectArrayList<HistoryHandle> build(File arpgFile) {

        ArpgArrayStruct historyArray = ArpgUtility.validateArray(
                ArpgUtility.loadObject(arpgFile), HistorySetting.HISTORY_KEY_HISTORIES);
        ObjectArrayList<HistoryHandle> histories = new ObjectArrayList<>();

        for (int i = 0; i < historyArray.size(); i++)
            histories.add(parseHistory(historyArray.get(i).getAsObject()));

        return histories;
    }

    // Parse \\

    HistoryHandle parseHistory(ArpgObjectStruct historyArpg) {

        String historyName = ArpgUtility.validateString(historyArpg, HistorySetting.HISTORY_KEY_NAME);
        ArpgArrayStruct raisedByArray = ArpgUtility.validateArray(historyArpg, HistorySetting.HISTORY_KEY_RAISED_BY);
        ArpgArrayStruct factArray = ArpgUtility.validateArray(historyArpg, HistorySetting.HISTORY_KEY_FACTS);
        float obscurityMin = ArpgUtility.validateFloat(historyArpg, HistorySetting.HISTORY_KEY_OBSCURITY_MIN);
        float obscurityMax = ArpgUtility.validateFloat(historyArpg, HistorySetting.HISTORY_KEY_OBSCURITY_MAX);
        String[] raisedBy = new String[raisedByArray.size()];
        HistoryFactStruct[] historyFactStructs = new HistoryFactStruct[factArray.size()];
        HistoryHandle historyHandle = create(HistoryHandle.class);

        if (obscurityMin > obscurityMax)
            throwException("History '" + historyName + "' has an \"obscurity_min\" above its \"obscurity_max\".");

        for (int i = 0; i < raisedBy.length; i++)
            raisedBy[i] = raisedByArray.get(i).getAsString();

        for (int i = 0; i < historyFactStructs.length; i++)
            historyFactStructs[i] = parseFact(historyName, factArray.get(i).getAsObject());

        historyHandle.constructor(new HistoryData(
                historyName,
                historyManager.registerHistoryName(historyName),
                RegistryUtility.toNameSeed(historyName),
                raisedBy,
                ArpgUtility.validateInt(historyArpg, HistorySetting.HISTORY_KEY_AGE),
                ArpgUtility.validateInt(historyArpg, HistorySetting.HISTORY_KEY_YEAR),
                obscurityMin,
                obscurityMax,
                historyFactStructs));

        return historyHandle;
    }

    private HistoryFactStruct parseFact(String historyName, ArpgObjectStruct factArpg) {

        ArpgArrayStruct aspectArray = ArpgUtility.validateArray(factArpg, HistorySetting.HISTORY_KEY_ASPECTS);
        short[] aspectIDs = new short[aspectArray.size()];
        String fact = ArpgUtility.validateString(factArpg, HistorySetting.HISTORY_KEY_FACT);
        String[] lines = new String[LoreSureness.VALUES.length];

        if (aspectIDs.length == 0)
            throwException("History '" + historyName + "' holds a fact that answers no aspect.");

        for (int i = 0; i < aspectIDs.length; i++)
            aspectIDs[i] = aspectManager.getAspectIDFromAspectName(aspectArray.get(i).getAsString());

        lines[LoreSureness.SURE.ordinal()] = fact;
        lines[LoreSureness.HALF.ordinal()] =
                ArpgUtility.getString(factArpg, HistorySetting.HISTORY_KEY_HALF, fact);
        lines[LoreSureness.HEARSAY.ordinal()] =
                ArpgUtility.getString(factArpg, HistorySetting.HISTORY_KEY_HEARSAY, fact);

        return new HistoryFactStruct(
                aspectIDs,
                ArpgUtility.validateFloat(factArpg, HistorySetting.HISTORY_KEY_DEPTH),
                ArpgUtility.getFloat(
                        factArpg, HistorySetting.HISTORY_KEY_TRUST, -ProgressionSetting.AFFINITY_MAX),
                lines);
    }
}

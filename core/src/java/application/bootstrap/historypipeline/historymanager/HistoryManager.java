package application.bootstrap.historypipeline.historymanager;

import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.historypipeline.HistorySetting;
import application.bootstrap.historypipeline.history.HistoryFactStruct;
import application.bootstrap.historypipeline.history.HistoryHandle;
import application.bootstrap.lorepipeline.lore.LoreHearerStruct;
import application.bootstrap.lorepipeline.lore.LoreSureness;
import application.bootstrap.lorepipeline.lore.LoreTellingStruct;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class HistoryManager extends ManagerPackage {

    /*
     * Owns the history palette for the engine lifetime, what is true of the past of every universe, and tells what a
     * being knows of it. Drives HistoryLoader at bootstrap. tell() weighs each fact against the being's mind through
     * HistoryMindBranch and answers with the deepest it knows of what was asked, in the way it knows it best, then adds
     * the facts it knows as well. A fact the being is sure of but would not tell somebody it likes so little is kept
     * back, and said to be, and what has not happened yet nobody knows. resolveShare() says how many out of everybody
     * of a profession know a fact so surely, for the editor, where an edited history is retired with the rest and all
     * of them built again. History IDs are assigned in registration order.
     */

    // Internal
    private ClockManager clockManager;
    private HistoryMindBranch historyMindBranch;

    // Palette
    private Object2IntOpenHashMap<String> historyName2HistoryID;
    private ObjectArrayList<HistoryHandle> historyID2HistoryHandle;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.historyMindBranch = create(HistoryMindBranch.class);

        // Palette
        this.historyName2HistoryID = RegistryUtility.createNameIndex();
        this.historyID2HistoryHandle = RegistryUtility.createPalette();
        create(HistoryLoader.class);
    }

    @Override
    protected void get() {
        this.clockManager = get(ClockManager.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerHistoryName(String historyName) {
        return (short) RegistryUtility.registerID(
                historyName2HistoryID, historyID2HistoryHandle, historyName, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addHistoryHandle(HistoryHandle historyHandle) {

        short historyID = historyHandle.getHistoryID();

        if (historyID2HistoryHandle.get(historyID) != null)
            throwException("Duplicate history name: '" + historyHandle.getHistoryName()
                    + "' is declared more than once — every history name must be unique");

        historyID2HistoryHandle.set(historyID, historyHandle);
    }

    // Live Edit \\

    public void retireHistories() {
        for (int i = EngineSetting.REGISTRY_RESERVED_ID + 1; i < historyID2HistoryHandle.size(); i++)
            historyID2HistoryHandle.set(i, null);
    }

    public void rebuildHistory(ArpgObjectStruct historyArpg) {
        ((HistoryLoader) internalLoader).build(historyArpg);
    }

    // Tell \\

    public void tell(
            short historyID,
            LoreHearerStruct loreHearerStruct,
            LoreTellingStruct loreTellingStruct) {

        short askedAspectID = loreTellingStruct.getAskedAspectID();
        HistoryHandle historyHandle = RegistryUtility.getHandle(historyID2HistoryHandle, historyID);

        if (historyHandle == null)
            return;

        HistoryFactStruct[] historyFactStructs = historyHandle.getFacts();
        int yearsAgo = resolveYearsAgo(historyHandle);

        if (yearsAgo < 0)
            return;

        int answer = findAnswer(historyHandle, yearsAgo, loreHearerStruct, askedAspectID);

        if (answer == EngineSetting.INDEX_NOT_FOUND)
            return;

        LoreSureness loreSureness =
                historyMindBranch.resolveSureness(historyHandle, answer, yearsAgo, loreHearerStruct);

        loreTellingStruct.requireAsked();
        loreTellingStruct.setSureness(loreSureness);

        if (isKeptBack(historyFactStructs[answer], loreSureness, loreHearerStruct)) {
            loreTellingStruct.keepBack();
            return;
        }

        writeFact(historyFactStructs[answer], loreSureness, yearsAgo, askedAspectID, loreTellingStruct);

        for (int fact = 0; fact < historyFactStructs.length; fact++)
            if (fact != answer
                    && historyMindBranch.resolveSureness(historyHandle, fact, yearsAgo, loreHearerStruct)
                            == loreSureness
                    && !isKeptBack(historyFactStructs[fact], loreSureness, loreHearerStruct))
                writeFact(historyFactStructs[fact], loreSureness, yearsAgo, askedAspectID, loreTellingStruct);
    }

    private int findAnswer(
            HistoryHandle historyHandle,
            int yearsAgo,
            LoreHearerStruct loreHearerStruct,
            short askedAspectID) {

        HistoryFactStruct[] historyFactStructs = historyHandle.getFacts();
        LoreSureness answerLoreSureness = LoreSureness.NONE;
        boolean answerAsked = false;
        int answer = EngineSetting.INDEX_NOT_FOUND;

        for (int fact = 0; fact < historyFactStructs.length; fact++) {

            LoreSureness loreSureness =
                    historyMindBranch.resolveSureness(historyHandle, fact, yearsAgo, loreHearerStruct);
            boolean asked = historyFactStructs[fact].resolveAspectID(askedAspectID) == askedAspectID;

            if (loreSureness == LoreSureness.NONE || answerAsked && !asked)
                continue;

            if (answerAsked == asked && loreSureness.ordinal() < answerLoreSureness.ordinal())
                continue;

            answerLoreSureness = loreSureness;
            answerAsked = asked;
            answer = fact;
        }

        return answer;
    }

    private boolean isKeptBack(
            HistoryFactStruct historyFactStruct,
            LoreSureness loreSureness,
            LoreHearerStruct loreHearerStruct) {
        return loreSureness == LoreSureness.SURE && loreHearerStruct.getAffinity() < historyFactStruct.getTrust();
    }

    private void writeFact(
            HistoryFactStruct historyFactStruct,
            LoreSureness loreSureness,
            int yearsAgo,
            short askedAspectID,
            LoreTellingStruct loreTellingStruct) {
        loreTellingStruct.beginFact(historyFactStruct.resolveAspectID(askedAspectID))
                .append(resolveLine(historyFactStruct, loreSureness, yearsAgo));
    }

    private String resolveLine(HistoryFactStruct historyFactStruct, LoreSureness loreSureness, int yearsAgo) {
        return historyFactStruct.getLine(loreSureness).replace(
                HistorySetting.HISTORY_VALUE_AGO, Integer.toString(roundYears(yearsAgo)));
    }

    // Share \\

    public float resolveShare(short historyID, int fact, short professionID, LoreSureness loreSureness) {

        HistoryHandle historyHandle = getHistoryHandleFromHistoryID(historyID);

        return historyMindBranch.resolveShare(
                historyHandle, fact, resolveYearsAgo(historyHandle), professionID, loreSureness);
    }

    public short findKeenestProfessionID() {
        return historyMindBranch.findKeenestProfessionID();
    }

    // Utility \\

    private int resolveYearsAgo(HistoryHandle historyHandle) {

        CalendarHandle calendarHandle = clockManager.getCalendarHandle();
        long calendarDay = (long) Math.floor(clockManager.getCalendarDay());

        return clockManager.getCalendarYearOfDay(calendarDay)
                - calendarHandle.getFirstYearOfAge(historyHandle.getAge()) - historyHandle.getYear();
    }

    private int roundYears(int years) {
        return Math.round((float) years / HistorySetting.HISTORY_AGO_ROUNDED_YEARS)
                * HistorySetting.HISTORY_AGO_ROUNDED_YEARS;
    }

    // Accessible \\

    public boolean isPast(short historyID) {
        return resolveYearsAgo(getHistoryHandleFromHistoryID(historyID)) >= 0;
    }

    public String getFactLine(short historyID, int fact) {

        HistoryHandle historyHandle = getHistoryHandleFromHistoryID(historyID);

        return resolveLine(historyHandle.getFacts()[fact], LoreSureness.SURE, resolveYearsAgo(historyHandle));
    }

    public int getHistoryIDCount() {
        return historyID2HistoryHandle.size();
    }

    public boolean hasHistory(short historyID) {
        return RegistryUtility.getHandle(historyID2HistoryHandle, historyID) != null;
    }

    public short getHistoryIDFromHistoryName(String historyName) {
        return (short) historyName2HistoryID.getInt(historyName);
    }

    public HistoryHandle getHistoryHandleFromHistoryID(short historyID) {

        HistoryHandle historyHandle = RegistryUtility.getHandle(historyID2HistoryHandle, historyID);

        if (historyHandle == null)
            throwException("No handle registered for history ID: " + historyID);

        return historyHandle;
    }
}

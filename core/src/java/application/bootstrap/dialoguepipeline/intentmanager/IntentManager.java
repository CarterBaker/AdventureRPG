package application.bootstrap.dialoguepipeline.intentmanager;

import java.util.function.Predicate;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.intent.IntentHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class IntentManager extends ManagerPackage {

    /*
     * Owns the intent palette: everything a speaker can mean. IDs are assigned in registration order, and a name
     * declared twice is rejected. Every intent is resolved in awake(), so the understanding model holds one weight per
     * intent ID, and the intents the engine names itself are cached by ID there: the one it falls back on when it
     * cannot tell what was meant, and the events it hands a turn when a being is seen, struck, opens a chat or is
     * listened in on. Every event intent's ID is also kept, so understanding never settles on one from words, and every
     * grave one's, so understanding looks for the signs of no other.
     */

    // Palette
    private Object2IntOpenHashMap<String> intentName2IntentID;
    private ObjectArrayList<IntentHandle> intentID2IntentHandle;

    // Engine Intents
    private short confusedIntentID;
    private short noticedIntentID;
    private short chatIntentID;
    private short overheardIntentID;
    private short overheardPrivateIntentID;
    private short struckIntentID;
    private short appraisedIntentID;
    private short chargedIntentID;
    private short caughtIntentID;
    private short witnessedIntentID;
    private short corneredIntentID;
    private short reportedIntentID;
    private short foundBodyIntentID;
    private short examinedIntentID;

    // Events
    private short[] eventIntentIDs;

    // Grave Intents
    private short[] graveIntentIDs;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.intentName2IntentID = RegistryUtility.createNameIndex();
        this.intentID2IntentHandle = RegistryUtility.createPalette();
        create(IntentLoader.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();

        // Engine Intents
        this.confusedIntentID = getIntentIDFromIntentName(DialogueSetting.DIALOGUE_INTENT_CONFUSED);
        this.noticedIntentID = getIntentIDFromIntentName(DialogueSetting.DIALOGUE_INTENT_NOTICED);
        this.chatIntentID = getIntentIDFromIntentName(DialogueSetting.DIALOGUE_INTENT_CHAT);
        this.overheardIntentID = getIntentIDFromIntentName(DialogueSetting.DIALOGUE_INTENT_OVERHEARD);
        this.overheardPrivateIntentID = getIntentIDFromIntentName(DialogueSetting.DIALOGUE_INTENT_OVERHEARD_PRIVATE);
        this.struckIntentID = getIntentIDFromIntentName(DialogueSetting.DIALOGUE_INTENT_STRUCK);
        this.appraisedIntentID = getIntentIDFromIntentName(DialogueSetting.DIALOGUE_INTENT_APPRAISED);
        this.chargedIntentID = getIntentIDFromIntentName(DialogueSetting.DIALOGUE_INTENT_CHARGED);
        this.caughtIntentID = getIntentIDFromIntentName(DialogueSetting.DIALOGUE_INTENT_CAUGHT);
        this.witnessedIntentID = getIntentIDFromIntentName(DialogueSetting.DIALOGUE_INTENT_WITNESSED);
        this.corneredIntentID = getIntentIDFromIntentName(DialogueSetting.DIALOGUE_INTENT_CORNERED);
        this.reportedIntentID = getIntentIDFromIntentName(DialogueSetting.DIALOGUE_INTENT_REPORTED);
        this.foundBodyIntentID = getIntentIDFromIntentName(DialogueSetting.DIALOGUE_INTENT_FOUND_BODY);
        this.examinedIntentID = getIntentIDFromIntentName(DialogueSetting.DIALOGUE_INTENT_EXAMINED);

        // Events
        this.eventIntentIDs = collectIntentIDs(IntentHandle::isEvent);

        // Grave Intents
        this.graveIntentIDs = collectIntentIDs(IntentHandle::isGrave);
    }

    private short[] collectIntentIDs(Predicate<IntentHandle> kind) {

        ShortArrayList intentIDs = new ShortArrayList();

        for (int intentID = 1; intentID < intentID2IntentHandle.size(); intentID++)
            if (kind.test(intentID2IntentHandle.get(intentID)))
                intentIDs.add((short) intentID);

        return intentIDs.toShortArray();
    }

    // Management \\

    short registerIntentName(String intentName) {
        return (short) RegistryUtility.registerID(
                intentName2IntentID, intentID2IntentHandle, intentName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addIntentHandle(IntentHandle intentHandle) {

        short intentID = intentHandle.getIntentID();

        if (intentID2IntentHandle.get(intentID) != null)
            throwException("Duplicate intent name: '" + intentHandle.getIntentName()
                    + "' is declared more than once — every intent name must be unique");

        intentID2IntentHandle.set(intentID, intentHandle);
    }

    // Engine Intents \\

    public short getConfusedIntentID() {
        return confusedIntentID;
    }

    public short getNoticedIntentID() {
        return noticedIntentID;
    }

    public short getChatIntentID() {
        return chatIntentID;
    }

    public short getOverheardIntentID(boolean secret) {
        return secret ? overheardPrivateIntentID : overheardIntentID;
    }

    public short getAppraisedIntentID() {
        return appraisedIntentID;
    }

    public short getStruckIntentID() {
        return struckIntentID;
    }

    public short getCaughtIntentID() {
        return caughtIntentID;
    }

    public short getChargedIntentID() {
        return chargedIntentID;
    }

    public short getWitnessedIntentID() {
        return witnessedIntentID;
    }

    public short getCorneredIntentID() {
        return corneredIntentID;
    }

    public short getReportedIntentID() {
        return reportedIntentID;
    }

    public short getFoundBodyIntentID() {
        return foundBodyIntentID;
    }

    public short getExaminedIntentID() {
        return examinedIntentID;
    }

    public short[] getEventIntentIDs() {
        return eventIntentIDs;
    }

    public short[] getGraveIntentIDs() {
        return graveIntentIDs;
    }

    // Accessible \\

    public boolean hasIntent(String intentName) {
        return RegistryUtility.getHandle(intentName2IntentID, intentID2IntentHandle, intentName) != null;
    }

    public short getIntentIDFromIntentName(String intentName) {

        if (!hasIntent(intentName) && internalLoader != null)
            ((IntentLoader) internalLoader).request(intentName);

        if (!hasIntent(intentName))
            throwException("Intent not found after load: \"" + intentName + "\"");

        return (short) intentName2IntentID.getInt(intentName);
    }

    public IntentHandle getIntentHandleFromIntentID(short intentID) {

        IntentHandle intentHandle = RegistryUtility.getHandle(intentID2IntentHandle, intentID);

        if (intentHandle == null)
            throwException("Intent ID not found: " + intentID);

        return intentHandle;
    }

    public IntentHandle getIntentHandleFromIntentName(String intentName) {
        return getIntentHandleFromIntentID(getIntentIDFromIntentName(intentName));
    }

    public int getIntentIDCount() {
        return intentID2IntentHandle.size();
    }
}

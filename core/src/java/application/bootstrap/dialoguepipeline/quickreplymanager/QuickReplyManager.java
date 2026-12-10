package application.bootstrap.dialoguepipeline.quickreplymanager;

import java.util.Arrays;

import application.bootstrap.dialoguepipeline.intent.IntentHandle;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.quickreply.QuickReplyHandle;
import application.bootstrap.dialoguepipeline.quickreply.QuickReplyLineStruct;
import application.bootstrap.dialoguepipeline.util.DialogueConditionStruct;
import application.bootstrap.dialoguepipeline.util.DialogueFeatureUtility;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class QuickReplyManager extends ManagerPackage {

    /*
     * Owns the quick reply palette and the lines a talk offers, as the
     * player's settings leave them. IDs are assigned in registration order,
     * and a name declared twice is rejected; every quick reply is resolved in
     * awake(). The lines are the content's quick replies, each turned off or
     * reworded as the settings say, followed by the lines the player wrote,
     * each for the occasion it was written for. The settings keep only what
     * the player changed, by key — the lines turned off, and every line the
     * player wrote or reworded with its words and, for the player's own, its
     * occasion — so content added later reaches every player. turnLine(),
     * rewordLine(), addLine() and restoreLines() are the only edits; each
     * writes the settings and rebuilds the lines. The occasions are listed
     * in the order a settings page shows them: the opening of a talk, every
     * intent a speaker may mean, and any turn.
     */

    // Internal
    private IntentManager intentManager;

    // Palette
    private Object2IntOpenHashMap<String> quickReplyName2QuickReplyID;
    private ObjectArrayList<QuickReplyHandle> quickReplyID2QuickReplyHandle;

    // Occasions
    private ObjectArrayList<String> occasions;

    // Lines
    private ObjectArrayList<QuickReplyLineStruct> lines;
    private int revision;

    // Base \\

    @Override
    protected void create() {

        // Palette
        this.quickReplyName2QuickReplyID = RegistryUtility.createNameIndex();
        this.quickReplyID2QuickReplyHandle = RegistryUtility.createPalette();
        create(QuickReplyLoader.class);

        // Occasions
        this.occasions = new ObjectArrayList<>();

        // Lines
        this.lines = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.intentManager = get(IntentManager.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();

        collectOccasions();
        applySettings();
    }

    // Management \\

    short registerQuickReplyName(String quickReplyName) {
        return (short) RegistryUtility.registerID(
                quickReplyName2QuickReplyID, quickReplyID2QuickReplyHandle, quickReplyName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addQuickReplyHandle(QuickReplyHandle quickReplyHandle) {

        short quickReplyID = quickReplyHandle.getQuickReplyID();

        if (quickReplyID2QuickReplyHandle.get(quickReplyID) != null)
            throwException("Duplicate quick reply name: '" + quickReplyHandle.getQuickReplyName()
                    + "' is declared more than once — every quick reply name must be unique");

        quickReplyID2QuickReplyHandle.set(quickReplyID, quickReplyHandle);
    }

    // Occasions \\

    // The opening, every intent a speaker may mean — never an event, which no speaker says — and any turn
    private void collectOccasions() {

        occasions.add(EngineSetting.QUICK_REPLY_OCCASION_OPENING);

        for (int intentID = EngineSetting.REGISTRY_RESERVED_ID + 1; intentID < intentManager.getIntentIDCount();
                intentID++) {

            IntentHandle intentHandle = intentManager.getIntentHandleFromIntentID((short) intentID);

            if (!intentHandle.isEvent())
                occasions.add(intentHandle.getIntentName());
        }

        occasions.add(EngineSetting.QUICK_REPLY_OCCASION_ANY);
    }

    // An occasion the content still knows, any turn for one it no longer does
    private String resolveOccasion(String occasion) {
        return occasions.contains(occasion) ? occasion : EngineSetting.QUICK_REPLY_OCCASION_ANY;
    }

    // Lines \\

    // Every line built again as the settings now leave it
    public void applySettings() {

        lines.clear();

        for (int quickReplyID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                quickReplyID < quickReplyID2QuickReplyHandle.size(); quickReplyID++)
            lines.add(buildLine(quickReplyID2QuickReplyHandle.get(quickReplyID)));

        for (int i = 0; i < settings.quickReplyKeys.length; i++)
            if (settings.quickReplyKeys[i].startsWith(EngineSetting.QUICK_REPLY_OWN_PREFIX))
                lines.add(buildOwnLine(i));

        revision++;
    }

    private QuickReplyLineStruct buildLine(QuickReplyHandle quickReplyHandle) {

        String key = quickReplyHandle.getQuickReplyName();
        int wording = findWording(key);
        String text = wording != EngineSetting.INDEX_NOT_FOUND
                ? settings.quickReplyTexts[wording]
                : quickReplyHandle.getText();

        return new QuickReplyLineStruct(
                key,
                quickReplyHandle.getSeed(),
                false,
                text,
                quickReplyHandle.getText(),
                quickReplyHandle.getOccasion(),
                quickReplyHandle.isOpening(),
                quickReplyHandle.getAfterIntentIDs(),
                quickReplyHandle.getTopicIDs(),
                quickReplyHandle.getWeight(),
                quickReplyHandle.getCondition(),
                !isOff(key));
    }

    // A line of the player's own, offered on its occasion to every being and on every topic
    private QuickReplyLineStruct buildOwnLine(int wording) {

        String key = settings.quickReplyKeys[wording];
        String occasion = resolveOccasion(settings.quickReplyOccasions[wording]);
        boolean opening = occasion.equals(EngineSetting.QUICK_REPLY_OCCASION_OPENING);
        boolean any = occasion.equals(EngineSetting.QUICK_REPLY_OCCASION_ANY);

        return new QuickReplyLineStruct(
                key,
                DialogueFeatureUtility.hashName(key),
                true,
                settings.quickReplyTexts[wording],
                EngineSetting.DIALOGUE_TEXT_NONE,
                occasion,
                opening,
                opening || any ? new short[0] : new short[] { intentManager.getIntentIDFromIntentName(occasion) },
                new short[0],
                EngineSetting.DIALOGUE_LINE_WEIGHT_DEFAULT,
                DialogueConditionStruct.ALWAYS,
                !isOff(key));
    }

    // Edits \\

    // A line turned off when it was on, on when it was off
    public void turnLine(String key) {

        settings.quickRepliesOff = isOff(key)
                ? removeString(settings.quickRepliesOff, indexOf(settings.quickRepliesOff, key))
                : appendString(settings.quickRepliesOff, key);

        applySettings();
    }

    // A line given new words, trimmed to the length a line may run. Words left empty, or a quick reply's own,
    // give a quick reply back its words, and take a line of the player's own away
    public void rewordLine(String key, String text) {

        QuickReplyLineStruct line = findLine(key);

        if (line == null)
            return;

        String words = trimWords(text);
        int wording = findWording(key);
        boolean restored = words.isEmpty() || words.equals(line.getDefaultText());

        if (restored && wording != EngineSetting.INDEX_NOT_FOUND)
            removeWording(wording);
        else if (!restored && wording != EngineSetting.INDEX_NOT_FOUND)
            settings.quickReplyTexts[wording] = words;
        else if (!restored)
            appendWording(key, words, EngineSetting.DIALOGUE_TEXT_NONE);

        if (restored && line.isOwn() && isOff(key))
            settings.quickRepliesOff = removeString(settings.quickRepliesOff, indexOf(settings.quickRepliesOff, key));

        applySettings();
    }

    // A line of the player's own for the occasion, its words trimmed, answering its key; none is added, and none
    // answered, when no words are left
    public String addLine(String occasion, String text) {

        String words = trimWords(text);

        if (words.isEmpty())
            return null;

        String key = createOwnKey();

        appendWording(key, words, resolveOccasion(occasion));
        applySettings();

        return key;
    }

    // Every line as the content has it: none turned off, none reworded and none of the player's own
    public void restoreLines() {

        settings.quickRepliesOff = new String[0];
        settings.quickReplyKeys = new String[0];
        settings.quickReplyTexts = new String[0];
        settings.quickReplyOccasions = new String[0];

        applySettings();
    }

    private String trimWords(String text) {

        String words = text.strip();

        return words.length() > EngineSetting.QUICK_REPLY_LENGTH_MAX
                ? words.substring(0, EngineSetting.QUICK_REPLY_LENGTH_MAX).strip()
                : words;
    }

    // The first key of the player's own no line holds
    private String createOwnKey() {

        int number = 0;

        while (findWording(EngineSetting.QUICK_REPLY_OWN_PREFIX + number) != EngineSetting.INDEX_NOT_FOUND)
            number++;

        return EngineSetting.QUICK_REPLY_OWN_PREFIX + number;
    }

    // Settings \\

    private boolean isOff(String key) {
        return indexOf(settings.quickRepliesOff, key) != EngineSetting.INDEX_NOT_FOUND;
    }

    // Where the player's words for the line lie in the three lists, which hold one entry to each line written or
    // reworded, not found when the player left the line as it was
    private int findWording(String key) {
        return indexOf(settings.quickReplyKeys, key);
    }

    private void appendWording(String key, String text, String occasion) {
        settings.quickReplyKeys = appendString(settings.quickReplyKeys, key);
        settings.quickReplyTexts = appendString(settings.quickReplyTexts, text);
        settings.quickReplyOccasions = appendString(settings.quickReplyOccasions, occasion);
    }

    private void removeWording(int wording) {
        settings.quickReplyKeys = removeString(settings.quickReplyKeys, wording);
        settings.quickReplyTexts = removeString(settings.quickReplyTexts, wording);
        settings.quickReplyOccasions = removeString(settings.quickReplyOccasions, wording);
    }

    private static int indexOf(String[] strings, String string) {

        for (int i = 0; i < strings.length; i++)
            if (strings[i].equals(string))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private static String[] appendString(String[] strings, String string) {

        String[] appended = Arrays.copyOf(strings, strings.length + 1);
        appended[strings.length] = string;

        return appended;
    }

    private static String[] removeString(String[] strings, int index) {

        String[] removed = new String[strings.length - 1];

        System.arraycopy(strings, 0, removed, 0, index);
        System.arraycopy(strings, index + 1, removed, index, strings.length - index - 1);

        return removed;
    }

    // Accessible \\

    public boolean hasQuickReply(String quickReplyName) {
        return RegistryUtility.getHandle(
                quickReplyName2QuickReplyID, quickReplyID2QuickReplyHandle, quickReplyName) != null;
    }

    public short getQuickReplyIDFromQuickReplyName(String quickReplyName) {

        if (!hasQuickReply(quickReplyName) && internalLoader != null)
            ((QuickReplyLoader) internalLoader).request(quickReplyName);

        if (!hasQuickReply(quickReplyName))
            throwException("Quick reply not found after load: \"" + quickReplyName + "\"");

        return (short) quickReplyName2QuickReplyID.getInt(quickReplyName);
    }

    public QuickReplyHandle getQuickReplyHandleFromQuickReplyID(short quickReplyID) {

        QuickReplyHandle handle = RegistryUtility.getHandle(quickReplyID2QuickReplyHandle, quickReplyID);

        if (handle == null)
            throwException("Quick reply ID not found: " + quickReplyID);

        return handle;
    }

    // Every quick reply ID lies below this — the length of an array indexed by quick reply ID
    public int getQuickReplyIDCount() {
        return quickReplyID2QuickReplyHandle.size();
    }

    public ObjectArrayList<QuickReplyLineStruct> getLines() {
        return lines;
    }

    // The line holding the key, none when no line does
    public QuickReplyLineStruct findLine(String key) {

        for (int i = 0; i < lines.size(); i++)
            if (lines.get(i).getKey().equals(key))
                return lines.get(i);

        return null;
    }

    public ObjectArrayList<String> getOccasions() {
        return occasions;
    }

    // Raised every time the lines are built again
    public int getRevision() {
        return revision;
    }
}

package application.bootstrap.dialoguepipeline.quickreplymanager;

import java.util.Arrays;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialogue.DialogueConditionStruct;
import application.bootstrap.dialoguepipeline.intent.IntentHandle;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.quickreply.QuickReplyHandle;
import application.bootstrap.dialoguepipeline.quickreply.QuickReplyLineStruct;
import application.bootstrap.dialoguepipeline.util.DialogueFeatureUtility;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class QuickReplyManager extends ManagerPackage {

    /*
     * Owns the quick reply palette and the lines a talk offers, as the player's settings leave them. IDs are assigned
     * in registration order, and a name declared twice is rejected; every quick reply is resolved in awake(). The lines
     * are the content's quick replies, each turned off or reworded as the settings say, followed by the lines the
     * player wrote, each for the occasion it was written for. The settings keep only what the player changed, by key —
     * the lines turned off, and every line the player wrote or reworded with its words and, for the player's own, its
     * occasion — so content added later reaches every player. turnLine(), rewordLine(), addLine() and restoreLines()
     * are the only edits; each writes the settings and rebuilds the lines. The occasions are listed in the order a
     * settings page shows them: the opening of a talk, every intent a speaker may mean, and any turn.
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

    // Internal \\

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

    private void collectOccasions() {

        occasions.add(DialogueSetting.QUICK_REPLY_OCCASION_OPENING);

        for (int intentID = EngineSetting.REGISTRY_RESERVED_ID + 1; intentID < intentManager.getIntentIDCount();
                intentID++) {

            IntentHandle intentHandle = intentManager.getIntentHandleFromIntentID((short) intentID);

            if (!intentHandle.isEvent())
                occasions.add(intentHandle.getIntentName());
        }

        occasions.add(DialogueSetting.QUICK_REPLY_OCCASION_ANY);
    }

    private String resolveOccasion(String occasion) {
        return occasions.contains(occasion) ? occasion : DialogueSetting.QUICK_REPLY_OCCASION_ANY;
    }

    // Lines \\

    public void applySettings() {

        lines.clear();

        for (int quickReplyID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                quickReplyID < quickReplyID2QuickReplyHandle.size(); quickReplyID++)
            lines.add(buildLine(quickReplyID2QuickReplyHandle.get(quickReplyID)));

        for (int i = 0; i < settings.quickReplyKeys.length; i++)
            if (settings.quickReplyKeys[i].startsWith(DialogueSetting.QUICK_REPLY_OWN_PREFIX))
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

    private QuickReplyLineStruct buildOwnLine(int wording) {

        String key = settings.quickReplyKeys[wording];
        String occasion = resolveOccasion(settings.quickReplyOccasions[wording]);
        boolean opening = occasion.equals(DialogueSetting.QUICK_REPLY_OCCASION_OPENING);
        boolean any = occasion.equals(DialogueSetting.QUICK_REPLY_OCCASION_ANY);

        return new QuickReplyLineStruct(
                key,
                DialogueFeatureUtility.hashName(key),
                true,
                settings.quickReplyTexts[wording],
                DialogueSetting.DIALOGUE_TEXT_NONE,
                occasion,
                opening,
                opening || any ? new short[0] : new short[] { intentManager.getIntentIDFromIntentName(occasion) },
                new short[0],
                DialogueSetting.DIALOGUE_LINE_WEIGHT_DEFAULT,
                DialogueConditionStruct.ALWAYS,
                !isOff(key));
    }

    // Edits \\

    public void turnLine(String key) {

        settings.quickRepliesOff = isOff(key)
                ? removeString(settings.quickRepliesOff, indexOf(settings.quickRepliesOff, key))
                : appendString(settings.quickRepliesOff, key);

        applySettings();
    }

    public void rewordLine(String key, String text) {

        QuickReplyLineStruct quickReplyLineStruct = findLine(key);

        if (quickReplyLineStruct == null)
            return;

        String words = trimWords(text);
        int wording = findWording(key);
        boolean restored = words.isEmpty() || words.equals(quickReplyLineStruct.getDefaultText());

        if (restored && wording != EngineSetting.INDEX_NOT_FOUND)
            removeWording(wording);
        else if (!restored && wording != EngineSetting.INDEX_NOT_FOUND)
            settings.quickReplyTexts[wording] = words;
        else if (!restored)
            appendWording(key, words, DialogueSetting.DIALOGUE_TEXT_NONE);

        if (restored && quickReplyLineStruct.isOwn() && isOff(key))
            settings.quickRepliesOff = removeString(settings.quickRepliesOff, indexOf(settings.quickRepliesOff, key));

        applySettings();
    }

    public String addLine(String occasion, String text) {

        String words = trimWords(text);

        if (words.isEmpty())
            return null;

        String key = createOwnKey();

        appendWording(key, words, resolveOccasion(occasion));
        applySettings();

        return key;
    }

    public void restoreLines() {

        settings.quickRepliesOff = new String[0];
        settings.quickReplyKeys = new String[0];
        settings.quickReplyTexts = new String[0];
        settings.quickReplyOccasions = new String[0];

        applySettings();
    }

    private String trimWords(String text) {

        String words = text.strip();

        return words.length() > DialogueSetting.QUICK_REPLY_LENGTH_MAX
                ? words.substring(0, DialogueSetting.QUICK_REPLY_LENGTH_MAX).strip()
                : words;
    }

    private String createOwnKey() {

        int number = 0;

        while (findWording(DialogueSetting.QUICK_REPLY_OWN_PREFIX + number) != EngineSetting.INDEX_NOT_FOUND)
            number++;

        return DialogueSetting.QUICK_REPLY_OWN_PREFIX + number;
    }

    // Settings \\

    private boolean isOff(String key) {
        return indexOf(settings.quickRepliesOff, key) != EngineSetting.INDEX_NOT_FOUND;
    }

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

    public ObjectArrayList<QuickReplyLineStruct> getLines() {
        return lines;
    }

    public QuickReplyLineStruct findLine(String key) {

        for (int i = 0; i < lines.size(); i++)
            if (lines.get(i).getKey().equals(key))
                return lines.get(i);

        return null;
    }

    public ObjectArrayList<String> getOccasions() {
        return occasions;
    }

    public int getRevision() {
        return revision;
    }
}

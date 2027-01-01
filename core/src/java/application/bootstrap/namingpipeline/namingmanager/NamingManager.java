package application.bootstrap.namingpipeline.namingmanager;

import application.bootstrap.namingpipeline.NamingSetting;
import application.bootstrap.namingpipeline.naming.NamingFormStruct;
import application.bootstrap.namingpipeline.naming.NamingHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.RandomUtility;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NamingManager extends ManagerPackage {

    /*
     * Owns the naming palette and draws names from it. A name is drawn from a naming, which says how names of one kind
     * of thing are built, in a tongue, which supplies the words of one corner of the world, so any kind of thing can be
     * named in any tongue. A naming that explains no "name" of its own is a tongue. A draw is a pure function of the
     * naming, the tongue and a seed: the same three always give the same name, on any thread, and nothing is ever
     * saved. Every pair is proved once the files are in: no word is left unexplained and no rule leads back to itself,
     * so a draw can never fail.
     */

    // Internal
    private NamingDrawAsyncContainer namingDrawAsyncContainer;

    // Palette
    private Object2IntOpenHashMap<String> namingName2NamingID;
    private ObjectArrayList<NamingHandle> namingID2NamingHandle;

    // Words
    private Object2IntOpenHashMap<String> word2WordID;
    private ObjectArrayList<String> wordID2Word;
    private short nameWordID;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.namingDrawAsyncContainer = create(NamingDrawAsyncContainer.class);

        // Palette
        this.namingName2NamingID = RegistryUtility.createNameIndex();
        this.namingID2NamingHandle = RegistryUtility.createPalette();

        // Words
        this.word2WordID = RegistryUtility.createNameIndex();
        this.wordID2Word = RegistryUtility.createPalette();
        this.nameWordID = registerWord(NamingSetting.NAMING_RULE_NAME);
        create(NamingLoader.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();
        validateNamings();
    }

    // Management \\

    short registerNamingName(String namingName) {
        return (short) RegistryUtility.registerID(
                namingName2NamingID, namingID2NamingHandle, namingName, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    short registerWord(String word) {
        return (short) RegistryUtility.registerHandle(
                word2WordID, wordID2Word, word, word, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addNamingHandle(NamingHandle namingHandle) {
        namingID2NamingHandle.set(namingHandle.getNamingID(), namingHandle);
    }

    // Validation \\

    private void validateNamings() {
        for (int i = 1; i < namingID2NamingHandle.size(); i++) {

            NamingHandle namingHandle = namingID2NamingHandle.get(i);

            if (isTongue(namingHandle)) {
                validateWords(namingHandle, namingHandle);
                continue;
            }

            for (int j = 1; j < namingID2NamingHandle.size(); j++)
                if (isTongue(namingID2NamingHandle.get(j)))
                    validateWords(namingHandle, namingID2NamingHandle.get(j));
        }
    }

    private void validateWords(NamingHandle namingHandle, NamingHandle tongueNamingHandle) {
        for (short wordID : namingHandle.getWordID2Forms().keySet())
            validateWord(namingHandle, tongueNamingHandle, wordID, 0);
    }

    private void validateWord(NamingHandle namingHandle, NamingHandle tongueNamingHandle, short wordID, int depth) {

        NamingHandle sourceNamingHandle = resolveSource(namingHandle, tongueNamingHandle, wordID);
        NamingFormStruct[] forms = sourceNamingHandle.getForms(wordID);

        if (forms == null)
            throwException("Naming \"" + namingHandle.getNamingName() + "\" uses the word \"" + wordID2Word.get(wordID)
                    + "\", which neither it nor the tongue \"" + tongueNamingHandle.getNamingName() + "\" explains.");

        if (depth > wordID2Word.size())
            throwException("Naming \"" + sourceNamingHandle.getNamingName() + "\" explains the word \""
                    + wordID2Word.get(wordID) + "\" by itself.");

        for (int i = 0; i < forms.length; i++)
            for (int j = 0; j < forms[i].getWordCount(); j++)
                validateWord(sourceNamingHandle, tongueNamingHandle, forms[i].getWordID(j), depth + 1);
    }

    private NamingHandle resolveSource(NamingHandle namingHandle, NamingHandle tongueNamingHandle, short wordID) {
        return namingHandle.getForms(wordID) != null ? namingHandle : tongueNamingHandle;
    }

    // Draw \\

    // Any thread
    public String drawName(short namingID, short tongueID, long seed) {

        NamingDrawAsyncContainer namingDrawAsyncContainer = this.namingDrawAsyncContainer.getInstance();

        namingDrawAsyncContainer.stringBuilder.setLength(0);
        namingDrawAsyncContainer.seed = seed;

        appendWord(
                namingID2NamingHandle.get(namingID), namingID2NamingHandle.get(tongueID), nameWordID,
                namingDrawAsyncContainer);

        return namingDrawAsyncContainer.stringBuilder.toString();
    }

    private void appendWord(
            NamingHandle namingHandle,
            NamingHandle tongueNamingHandle,
            short wordID,
            NamingDrawAsyncContainer namingDrawAsyncContainer) {

        NamingHandle sourceNamingHandle = resolveSource(namingHandle, tongueNamingHandle, wordID);
        NamingFormStruct[] forms = sourceNamingHandle.getForms(wordID);

        namingDrawAsyncContainer.seed += NamingSetting.NAMING_SEED_STEP;

        NamingFormStruct namingFormStruct = forms[(int) Long.remainderUnsigned(
                RandomUtility.mix64(namingDrawAsyncContainer.seed), forms.length)];

        for (int i = 0; i < namingFormStruct.getWordCount(); i++) {
            namingDrawAsyncContainer.stringBuilder.append(namingFormStruct.getText(i));
            appendWord(
                    sourceNamingHandle, tongueNamingHandle, namingFormStruct.getWordID(i), namingDrawAsyncContainer);
        }

        namingDrawAsyncContainer.stringBuilder.append(namingFormStruct.getText(namingFormStruct.getWordCount()));
    }

    // Accessible \\

    public short getNamingIDFromNamingName(String namingName) {

        if (RegistryUtility.getHandle(namingName2NamingID, namingID2NamingHandle, namingName) == null)
            throwException("Naming not found: \"" + namingName + "\"");

        return (short) namingName2NamingID.getInt(namingName);
    }

    public void requireNaming(String owner, String namingName, boolean tongue) {

        if (namingName == null)
            return;

        NamingHandle namingHandle = RegistryUtility.getHandle(
                namingName2NamingID, namingID2NamingHandle, namingName);

        if (namingHandle == null)
            throwException(owner + " names unknown naming \"" + namingName + "\".");

        if (isTongue(namingHandle) != tongue)
            throwException(owner + " names \"" + namingName + (tongue
                    ? "\" as its tongue, which builds names of its own and is none."
                    : "\" to build names with, which is a tongue and builds none."));
    }

    private boolean isTongue(NamingHandle namingHandle) {
        return namingHandle.getForms(nameWordID) == null;
    }
}

package application.bootstrap.languagepipeline.languagemanager;

import application.bootstrap.languagepipeline.LanguageSetting;
import application.bootstrap.languagepipeline.language.LanguageChoiceStruct;
import application.bootstrap.languagepipeline.language.LanguageHandle;
import application.bootstrap.languagepipeline.language.LanguageLearningInstance;
import application.bootstrap.languagepipeline.language.LanguageLessonStruct;
import application.bootstrap.languagepipeline.language.LanguageTalkInstance;
import application.bootstrap.languagepipeline.language.LanguageTalkState;
import application.kernel.threadpipeline.thread.ThreadHandle;
import application.kernel.threadpipeline.threadmanager.ThreadManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LanguageManager extends ManagerPackage {

    /*
     * Owns the language models — small transformer networks that read a line and write the next — and runs every
     * conversation held with one, on this machine and nowhere else. createTalk() makes a conversation, open() begins it
     * with who the model is to speak as, understand() asks which of a list of names a line comes under, and speak()
     * gives it what to say and has it say so in words of its own. recite() has it remember a line it was never asked to
     * word, amend() one said in place of what it wrote, and reconsider() forget its last answer and take the line it
     * answered as meaning what it is told. Each returns at once: LanguageThinkBranch does the work on the one language
     * thread, in the order asked, and the conversation's state tells when it is done and how sure of its speech the
     * model was. close() drops whatever is still being worked on. learn() teaches a model, from lessons beside talks it
     * knows, on threads of its own while conversations go on, and forget() has it lose all it was taught; what it
     * learned is kept in a file of its own and put back whenever the model is loaded. A model asked for by name before
     * the bootstrap batch has reached it is loaded there and then, and the language thread reads the weights of every
     * model in as soon as it is loaded, so the first conversation never waits on the disk.
     */

    // Internal
    private ThreadManager threadManager;
    private ThreadHandle threadHandle;

    // Palette
    private Object2IntOpenHashMap<String> languageName2LanguageID;
    private ObjectArrayList<LanguageHandle> languageID2LanguageHandle;

    // Branches
    private LanguageTokenBranch languageTokenBranch;
    private LanguageThinkBranch languageThinkBranch;
    private LanguageTaughtBranch languageTaughtBranch;
    private LanguageLearnBranch languageLearnBranch;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.languageName2LanguageID = RegistryUtility.createNameIndex();
        this.languageID2LanguageHandle = RegistryUtility.createPalette();
        create(LanguageLoader.class);

        // Branches
        this.languageTokenBranch = create(LanguageTokenBranch.class);
        create(LanguagePassBranch.class);
        this.languageThinkBranch = create(LanguageThinkBranch.class);
        this.languageTaughtBranch = create(LanguageTaughtBranch.class);
        this.languageLearnBranch = create(LanguageLearnBranch.class);
    }

    @Override
    protected void get() {

        // Internal
        this.threadManager = get(ThreadManager.class);
        this.threadHandle = threadManager.getThreadHandleFromThreadName(LanguageSetting.LANGUAGE_THREAD_NAME);
    }

    // Management \\

    int registerLanguageName(String languageName) {
        return RegistryUtility.registerID(
                languageName2LanguageID, languageID2LanguageHandle, languageName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addLanguageHandle(LanguageHandle languageHandle) {

        int languageID = languageHandle.getLanguageID();

        if (languageID2LanguageHandle.get(languageID) != null)
            throwException("Duplicate language name: '" + languageHandle.getLanguageName()
                    + "' is declared more than once — every language name must be unique");

        languageID2LanguageHandle.set(languageID, languageHandle);
        threadManager.executeAsync(threadHandle, languageHandle::readWeights);
        threadManager.executeAsync(threadHandle, () -> languageTaughtBranch.recall(languageHandle));
    }

    // Talk \\

    public LanguageTalkInstance createTalk(int languageID) {

        LanguageTalkInstance languageTalkInstance = create(LanguageTalkInstance.class);

        languageTalkInstance.constructor(getLanguageHandleFromLanguageID(languageID));

        return languageTalkInstance;
    }

    public LanguageChoiceStruct createChoices(int languageID, String[] names) {

        LanguageHandle languageHandle = getLanguageHandleFromLanguageID(languageID);
        int[][] nameTokenIDs = new int[names.length][];
        IntArrayList tokenIDs = new IntArrayList();

        for (int i = 0; i < names.length; i++) {
            languageTokenBranch.appendName(languageHandle, names[i], tokenIDs);
            nameTokenIDs[i] = tokenIDs.toIntArray();
            tokenIDs.clear();
        }

        return new LanguageChoiceStruct(nameTokenIDs);
    }

    public void open(LanguageTalkInstance languageTalkInstance, String card, long seed) {

        languageTalkInstance.begin();

        int revision = languageTalkInstance.getRevision();

        threadManager.executeAsync(
                threadHandle, () -> languageThinkBranch.open(languageTalkInstance, revision, card, seed));
    }

    public void understand(
            LanguageTalkInstance languageTalkInstance,
            LanguageChoiceStruct languageChoiceStruct,
            String line) {

        int revision = languageTalkInstance.getRevision();

        languageTalkInstance.setState(LanguageTalkState.THINKING);
        threadManager.executeAsync(
                threadHandle,
                () -> languageThinkBranch.understand(languageTalkInstance, revision, languageChoiceStruct, line));
    }

    public void reconsider(
            LanguageTalkInstance languageTalkInstance,
            LanguageChoiceStruct languageChoiceStruct,
            int choice) {

        int revision = languageTalkInstance.getRevision();

        threadManager.executeAsync(
                threadHandle,
                () -> languageThinkBranch.reconsider(languageTalkInstance, revision, languageChoiceStruct, choice));
    }

    public void speak(LanguageTalkInstance languageTalkInstance, String brief) {

        int revision = languageTalkInstance.getRevision();

        languageTalkInstance.clearSpeech();
        languageTalkInstance.setState(LanguageTalkState.SPEAKING);
        threadManager.executeAsync(
                threadHandle, () -> languageThinkBranch.speak(languageTalkInstance, revision, brief));
    }

    public void recite(LanguageTalkInstance languageTalkInstance, String brief, String line) {

        int revision = languageTalkInstance.getRevision();

        threadManager.executeAsync(
                threadHandle, () -> languageThinkBranch.recite(languageTalkInstance, revision, brief, line));
    }

    public void amend(LanguageTalkInstance languageTalkInstance, String line) {

        int revision = languageTalkInstance.getRevision();

        threadManager.executeAsync(
                threadHandle, () -> languageThinkBranch.amend(languageTalkInstance, revision, line));
    }

    public void close(LanguageTalkInstance languageTalkInstance) {
        languageTalkInstance.begin();
    }

    // Learn \\

    public LanguageLearningInstance learn(
            int languageID,
            ObjectArrayList<LanguageLessonStruct> lessons,
            ObjectArrayList<LanguageLessonStruct> knownTalks) {

        LanguageLearningInstance languageLearningInstance =
                languageLearnBranch.plan(getLanguageHandleFromLanguageID(languageID), lessons, knownTalks);

        languageLearnBranch.openStep(languageLearningInstance);

        return languageLearningInstance;
    }

    public void forget(int languageID) {
        languageTaughtBranch.forget(getLanguageHandleFromLanguageID(languageID));
    }

    // Accessible \\

    public boolean hasLanguage(String languageName) {
        return RegistryUtility.getHandle(languageName2LanguageID, languageID2LanguageHandle, languageName) != null;
    }

    public int getLanguageIDFromLanguageName(String languageName) {

        if (!hasLanguage(languageName) && internalLoader != null)
            ((LanguageLoader) internalLoader).request(languageName);

        if (!hasLanguage(languageName))
            throwException("Language not found after load: \"" + languageName + "\"");

        return languageName2LanguageID.getInt(languageName);
    }

    public LanguageHandle getLanguageHandleFromLanguageID(int languageID) {

        LanguageHandle languageHandle = RegistryUtility.getHandle(languageID2LanguageHandle, languageID);

        if (languageHandle == null)
            throwException("Language ID not found: " + languageID);

        return languageHandle;
    }
}

package application.bootstrap.lorepipeline.aspectmanager;

import application.bootstrap.lorepipeline.LoreSetting;
import application.bootstrap.lorepipeline.aspect.AspectHandle;
import application.bootstrap.lorepipeline.lore.LorePhraseStruct;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class AspectManager extends ManagerPackage {

    /*
     * Owns the aspect palette for the engine lifetime: what can be asked of a thing, how it is made, what it is worth,
     * where it is found. Drives AspectLoader at bootstrap. Aspect IDs are assigned in registration order, and
     * findAsked() answers which aspect a line asks about: every run of its words that raises one is taken at its
     * longest, the words that name the thing itself left out, and of those raised the aspect listed first is the one
     * asked.
     */

    // Palette
    private Object2IntOpenHashMap<String> aspectName2AspectID;
    private ObjectArrayList<AspectHandle> aspectID2AspectHandle;

    // Raised
    private Int2IntOpenHashMap phraseHash2AspectID;

    // Scratch
    private LorePhraseStruct phraseScratchLorePhraseStruct;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.aspectName2AspectID = RegistryUtility.createNameIndex();
        this.aspectID2AspectHandle = RegistryUtility.createPalette();

        // Raised
        this.phraseHash2AspectID = new Int2IntOpenHashMap();

        // Scratch
        this.phraseScratchLorePhraseStruct = new LorePhraseStruct();
        create(AspectLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerAspectName(String aspectName) {
        return (short) RegistryUtility.registerID(
                aspectName2AspectID, aspectID2AspectHandle, aspectName, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addAspectHandle(AspectHandle aspectHandle) {

        short aspectID = aspectHandle.getAspectID();

        if (aspectID2AspectHandle.get(aspectID) != null)
            throwException("Duplicate aspect name: '" + aspectHandle.getAspectName()
                    + "' is declared more than once — every aspect name must be unique");

        aspectID2AspectHandle.set(aspectID, aspectHandle);
    }

    void mapPhrase(String phrase, short aspectID) {

        phraseScratchLorePhraseStruct.read(phrase);

        int claimedAspectID = phraseHash2AspectID.put(phraseScratchLorePhraseStruct.hashAll(), aspectID);

        if (claimedAspectID != EngineSetting.REGISTRY_RESERVED_ID)
            throwException("The words \"" + phrase + "\" raise more than one aspect — they may raise only one.");
    }

    // Asked \\

    public short findAsked(LorePhraseStruct lorePhraseStruct, int namedWord, int namedWordCount) {

        int found = EngineSetting.REGISTRY_RESERVED_ID;

        for (int word = 0; word < lorePhraseStruct.getWordCount();) {

            if (word == namedWord && namedWordCount > 0) {
                word += namedWordCount;
                continue;
            }

            int limit = word < namedWord ? namedWord : lorePhraseStruct.getWordCount();
            int wordCount = Math.min(limit - word, LoreSetting.LORE_PHRASE_MAX_WORDS);

            while (wordCount > 1 && !phraseHash2AspectID.containsKey(lorePhraseStruct.hash(word, wordCount)))
                wordCount--;

            int aspectID = phraseHash2AspectID.get(lorePhraseStruct.hash(word, wordCount));

            if (aspectID != EngineSetting.REGISTRY_RESERVED_ID
                    && (found == EngineSetting.REGISTRY_RESERVED_ID || aspectID < found))
                found = aspectID;

            word += wordCount;
        }

        return (short) found;
    }

    // Accessible \\

    public short getAspectIDFromAspectName(String aspectName) {

        int aspectID = aspectName2AspectID.getInt(aspectName);

        if (RegistryUtility.getHandle(aspectID2AspectHandle, aspectID) == null)
            throwException("Aspect not found: \"" + aspectName + "\"");

        return (short) aspectID;
    }
}

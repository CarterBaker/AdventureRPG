package application.bootstrap.lorepipeline.loremanager;

import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatterStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import application.bootstrap.lorepipeline.LoreSetting;
import application.bootstrap.lorepipeline.aspectmanager.AspectManager;
import application.bootstrap.lorepipeline.lore.LoreHandle;
import application.bootstrap.lorepipeline.lore.LoreHearerStruct;
import application.bootstrap.lorepipeline.lore.LorePhraseStruct;
import application.bootstrap.lorepipeline.lore.LoreTellingStruct;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LoreManager extends ManagerPackage {

    /*
     * Owns the lore palette for the engine lifetime, what people know of how the world works, and answers what a being
     * can tell of anything a line asks about. Drives LoreLoader at bootstrap. Everything that can be asked about is
     * gathered into LoreIndexBranch from its source, the lore written for it first, then the items, professions and
     * worlds the game holds and what happened in the past, so a thing added to any of them is known of without being
     * written again. brief() finds the thing a line names, or the one named before it, and writes the facts its hearer
     * knows, and how surely, into the matters of the talk. A child is taken to know nothing of any of it. Lore edited
     * in the editor is retired whole and built again, then gatherSubjects() names everything anew. Lore IDs are
     * assigned in registration order.
     */

    // Internal
    private AspectManager aspectManager;
    private LoreIndexBranch loreIndexBranch;
    private LoreSourceBranch[] loreSourceBranches;

    // Palette
    private Object2IntOpenHashMap<String> loreName2LoreID;
    private ObjectArrayList<LoreHandle> loreID2LoreHandle;

    // Scratch
    private LorePhraseStruct heardScratchLorePhraseStruct;
    private LoreTellingStruct scratchLoreTellingStruct;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.loreIndexBranch = create(LoreIndexBranch.class);
        this.loreSourceBranches = new LoreSourceBranch[LoreSetting.LORE_SOURCE_COUNT];

        loreSourceBranches[LoreSetting.LORE_SOURCE_WRITTEN] = create(LoreWrittenBranch.class);
        loreSourceBranches[LoreSetting.LORE_SOURCE_ITEMS] = create(LoreItemBranch.class);
        loreSourceBranches[LoreSetting.LORE_SOURCE_PROFESSIONS] = create(LoreProfessionBranch.class);
        loreSourceBranches[LoreSetting.LORE_SOURCE_WORLDS] = create(LoreWorldBranch.class);
        loreSourceBranches[LoreSetting.LORE_SOURCE_HISTORY] = create(LoreHistoryBranch.class);

        // Palette
        this.loreName2LoreID = RegistryUtility.createNameIndex();
        this.loreID2LoreHandle = RegistryUtility.createPalette();
        create(LoreLoader.class);

        // Scratch
        this.heardScratchLorePhraseStruct = new LorePhraseStruct();
        this.scratchLoreTellingStruct = new LoreTellingStruct();
    }

    @Override
    protected void get() {
        this.aspectManager = get(AspectManager.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    @Override
    protected void start() {
        gatherSubjects();
    }

    public void gatherSubjects() {

        loreIndexBranch.clear();

        for (int source = 0; source < loreSourceBranches.length; source++)
            loreSourceBranches[source].gather(loreIndexBranch);
    }

    // Management \\

    short registerLoreName(String loreName) {
        return (short) RegistryUtility.registerID(
                loreName2LoreID, loreID2LoreHandle, loreName, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addLoreHandle(LoreHandle loreHandle) {

        short loreID = loreHandle.getLoreID();

        if (loreID2LoreHandle.get(loreID) != null)
            throwException("Duplicate lore name: '" + loreHandle.getLoreName()
                    + "' is declared more than once — every lore name must be unique");

        loreID2LoreHandle.set(loreID, loreHandle);
    }

    // Live Edit \\

    public void retireLores() {
        for (int i = EngineSetting.REGISTRY_RESERVED_ID + 1; i < loreID2LoreHandle.size(); i++)
            loreID2LoreHandle.set(i, null);
    }

    public void rebuildLore(ArpgObjectStruct loreArpg) {
        ((LoreLoader) internalLoader).build(loreArpg);
    }

    // Brief \\

    public void brief(DialogueExchangeInstance dialogueExchangeInstance, LoreHearerStruct loreHearerStruct) {

        heardScratchLorePhraseStruct.read(dialogueExchangeInstance.getHeard());

        long subject = loreIndexBranch.find(heardScratchLorePhraseStruct);
        short aspectID = aspectManager.findAsked(
                heardScratchLorePhraseStruct, loreIndexBranch.getFoundWord(), loreIndexBranch.getFoundWordCount());

        if (subject == LoreSetting.LORE_SUBJECT_NONE && aspectID == EngineSetting.REGISTRY_RESERVED_ID)
            return;

        if (subject == LoreSetting.LORE_SUBJECT_NONE && loreIndexBranch.refersBack(heardScratchLorePhraseStruct))
            subject = dialogueExchangeInstance.getSubject();

        dialogueExchangeInstance.setSubject(subject);
        tell(dialogueExchangeInstance.getMatters(), subject, aspectID, loreHearerStruct);
    }

    private void tell(
            DialogueMatterStruct dialogueMatterStruct,
            long subject,
            short aspectID,
            LoreHearerStruct loreHearerStruct) {

        scratchLoreTellingStruct.begin(aspectID);

        if (subject != LoreSetting.LORE_SUBJECT_NONE
                && (dialogueMatterStruct.getMask() & DialogueMatter.YOUNG.toMask()) == 0)
            loreSourceBranches[(int) (subject >> LoreSetting.LORE_SUBJECT_SOURCE_SHIFT)]
                    .tell((int) subject, loreHearerStruct, scratchLoreTellingStruct);

        scratchLoreTellingStruct.endFacts();

        if (scratchLoreTellingStruct.isKeptBack()) {
            dialogueMatterStruct.add(DialogueMatter.GUARDED);
            return;
        }

        if (!scratchLoreTellingStruct.hasFacts()) {
            dialogueMatterStruct.add(DialogueMatter.UNTAUGHT);
            return;
        }

        dialogueMatterStruct.add(scratchLoreTellingStruct.isShort()
                ? DialogueMatter.PARTLY
                : scratchLoreTellingStruct.getSureness().getDialogueMatter());
        scratchLoreTellingStruct.appendFacts(dialogueMatterStruct.beginWords(DialogueValue.KNOWN));
        scratchLoreTellingStruct.appendAnswer(dialogueMatterStruct.beginWords(DialogueValue.LORE));
    }

    // Accessible \\

    public int getLoreIDCount() {
        return loreID2LoreHandle.size();
    }

    public boolean hasLore(short loreID) {
        return RegistryUtility.getHandle(loreID2LoreHandle, loreID) != null;
    }

    public LoreHandle getLoreHandleFromLoreID(short loreID) {

        LoreHandle loreHandle = RegistryUtility.getHandle(loreID2LoreHandle, loreID);

        if (loreHandle == null)
            throwException("No handle registered for lore ID: " + loreID);

        return loreHandle;
    }

    public boolean isLoreKnownBy(String loreName, short professionID) {

        LoreHandle loreHandle = RegistryUtility.getHandle(loreName2LoreID, loreID2LoreHandle, loreName);

        return loreHandle != null && loreHandle.isKnownBy(professionID);
    }
}

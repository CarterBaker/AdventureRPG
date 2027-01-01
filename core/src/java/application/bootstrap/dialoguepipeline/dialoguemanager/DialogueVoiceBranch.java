package application.bootstrap.dialoguepipeline.dialoguemanager;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatterStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueProfileStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import application.bootstrap.dialoguepipeline.dialogue.DialogueVoice;
import application.bootstrap.dialoguepipeline.intent.IntentHandle;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.moodmanager.MoodManager;
import application.bootstrap.dialoguepipeline.relationmanager.RelationManager;
import application.bootstrap.dialoguepipeline.reply.ReplyHandle;
import application.bootstrap.dialoguepipeline.replymanager.ReplyManager;
import application.bootstrap.dialoguepipeline.traitmanager.TraitManager;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.languagepipeline.language.LanguageChoiceStruct;
import application.bootstrap.languagepipeline.language.LanguageTalkInstance;
import application.bootstrap.languagepipeline.language.LanguageTalkState;
import application.bootstrap.languagepipeline.languagemanager.LanguageManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class DialogueVoiceBranch extends BranchPackage {

    /*
     * Lends a being the language model for a talk, for DialogueManager. open() tells the model who it is to be: the
     * being's name, age, trade and nature. listen() has it work out which intent the line heard comes under, and
     * collect() hands that to the exchange. What the being answers with is never the model's to decide: the reply is
     * chosen as ever, and speak() only gives the model the being's mood, its regard for the speaker, the part of the
     * day, what the reply is and the line built for it, to say in words of its own, built on the whole talk so far. The
     * words are shown once they are whole, and dropped for the line built when the model was not sure enough of them,
     * or when they hold a number, a name or a direction that neither the line nor the speaker gave. A reply told must
     * also keep every one the line has and may not turn a no into a yes, and one answered out of what the being knows
     * is held to those facts, each number to the thing it counts. A reply kept to its line, and everything a being not
     * yet of age says, is said as it was built, and the model only remembers it. A wordless being is left as it is. In
     * a trained talk correct() settles what was meant, reconsider() has the model forget the answer turned down before
     * another is given, and reword() puts the trainer's own words in the place of the model's. A talk's memory is
     * large, so one closed is kept for the next.
     */

    // Internal
    private LanguageManager languageManager;
    private IntentManager intentManager;
    private ReplyManager replyManager;
    private TraitManager traitManager;
    private MoodManager moodManager;
    private RelationManager relationManager;
    private ProfessionManager professionManager;

    // Language
    private int languageID;

    // Intents
    private LanguageChoiceStruct intentLanguageChoiceStruct;
    private short[] choice2IntentID;

    // Regard
    private short mateRelationID;

    // Facts
    private int[] directionHashes;
    private int[] denialHashes;

    // Talks
    private ObjectArrayList<LanguageTalkInstance> idleLanguageTalkInstances;

    // Scratch
    private StringBuilder textScratchStringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Facts
        this.directionHashes = hashWords(DialogueSetting.DIALOGUE_DIRECTION_WORDS);
        this.denialHashes = hashWords(DialogueSetting.DIALOGUE_DENIAL_WORDS);

        // Talks
        this.idleLanguageTalkInstances = new ObjectArrayList<>();

        // Scratch
        this.textScratchStringBuilder = new StringBuilder();
    }

    private int[] hashWords(String[] words) {

        int[] wordHashes = new int[words.length];

        for (int i = 0; i < words.length; i++)
            wordHashes[i] = DialogueTextUtility.hashWord(words[i], 0, words[i].length());

        return wordHashes;
    }

    @Override
    protected void get() {

        // Internal
        this.languageManager = get(LanguageManager.class);
        this.intentManager = get(IntentManager.class);
        this.replyManager = get(ReplyManager.class);
        this.traitManager = get(TraitManager.class);
        this.moodManager = get(MoodManager.class);
        this.relationManager = get(RelationManager.class);
        this.professionManager = get(ProfessionManager.class);
    }

    @Override
    protected void awake() {

        // Language
        this.languageID = languageManager.getLanguageIDFromLanguageName(DialogueSetting.DIALOGUE_LANGUAGE);

        // Intents
        gatherIntents();

        // Regard
        this.mateRelationID = relationManager.getRelationIDFromRelationName(DialogueSetting.DIALOGUE_REGARD_MATE);
    }

    private void gatherIntents() {

        ObjectArrayList<String> intentNames = new ObjectArrayList<>();

        this.choice2IntentID = new short[intentManager.getIntentIDCount()];

        for (short intentID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                intentID < intentManager.getIntentIDCount(); intentID++) {

            IntentHandle intentHandle = intentManager.getIntentHandleFromIntentID(intentID);

            if (intentHandle.isEvent())
                continue;

            choice2IntentID[intentNames.size()] = intentID;
            intentNames.add(intentHandle.getIntentName());
        }

        this.intentLanguageChoiceStruct = languageManager.createChoices(
                languageID, intentNames.toArray(new String[0]));
    }

    // Open \\

    void open(DialogueExchangeInstance dialogueExchangeInstance) {

        if (dialogueExchangeInstance.getProfile().isWordless()) {
            close(dialogueExchangeInstance);
            return;
        }

        LanguageTalkInstance languageTalkInstance = dialogueExchangeInstance.getTalk();

        if (languageTalkInstance == null)
            languageTalkInstance = idleLanguageTalkInstances.isEmpty()
                    ? languageManager.createTalk(languageID)
                    : idleLanguageTalkInstances.pop();

        dialogueExchangeInstance.bindTalk(languageTalkInstance, describe(dialogueExchangeInstance));
        languageManager.open(
                languageTalkInstance, dialogueExchangeInstance.getCard(), dialogueExchangeInstance.getSeed());
    }

    void close(DialogueExchangeInstance dialogueExchangeInstance) {

        if (dialogueExchangeInstance.getTalk() == null)
            return;

        languageManager.close(dialogueExchangeInstance.getTalk());
        idleLanguageTalkInstances.push(dialogueExchangeInstance.getTalk());
        dialogueExchangeInstance.bindTalk(null, DialogueSetting.DIALOGUE_TEXT_NONE);
    }

    private String describe(DialogueExchangeInstance dialogueExchangeInstance) {

        DialogueProfileStruct dialogueProfileStruct = dialogueExchangeInstance.getProfile();
        DialogueMatterStruct dialogueMatterStruct = dialogueExchangeInstance.getMatters();

        textScratchStringBuilder.setLength(0);
        textScratchStringBuilder.append(DialogueSetting.DIALOGUE_CARD_OPENING);
        DialogueTextUtility.appendCapitalised(textScratchStringBuilder, dialogueProfileStruct.getName());
        textScratchStringBuilder
                .append(DialogueSetting.DIALOGUE_CARD_SEPARATOR)
                .append(dialogueMatterStruct.getWords(DialogueValue.AGE))
                .append(DialogueSetting.DIALOGUE_CARD_TRADE)
                .append(isYoung(dialogueExchangeInstance)
                        ? DialogueSetting.DIALOGUE_CARD_CHILD
                        : resolveTrade(dialogueProfileStruct))
                .append(DialogueSetting.DIALOGUE_SENTENCE_CLOSE);

        for (int i = 0; i < dialogueProfileStruct.getTraitCount(); i++) {

            String traitName = traitManager.getTraitHandleFromTraitID(dialogueProfileStruct.getTraitID(i))
                    .getTraitName().replace('_', ' ');

            textScratchStringBuilder.append(i == 0 ? " " : DialogueSetting.DIALOGUE_CARD_SEPARATOR)
                    .append(i == 0 ? DialogueTextUtility.toName(traitName) : traitName);
        }

        if (dialogueProfileStruct.getTraitCount() > 0)
            textScratchStringBuilder.append(DialogueSetting.DIALOGUE_SENTENCE_CLOSE);

        return textScratchStringBuilder.toString();
    }

    private boolean isYoung(DialogueExchangeInstance dialogueExchangeInstance) {
        return (dialogueExchangeInstance.getMatters().getMask() & DialogueMatter.YOUNG.toMask()) != 0;
    }

    private String resolveTrade(DialogueProfileStruct dialogueProfileStruct) {
        return dialogueProfileStruct.getProfessionID() == EngineSetting.REGISTRY_RESERVED_ID
                ? DialogueSetting.DIALOGUE_CARD_TRADELESS
                : professionManager.getProfessionHandleFromProfessionID(dialogueProfileStruct.getProfessionID())
                        .getProfessionName();
    }

    // Listen \\

    boolean listen(DialogueExchangeInstance dialogueExchangeInstance) {

        if (dialogueExchangeInstance.getTalk() == null)
            return false;

        languageManager.understand(
                dialogueExchangeInstance.getTalk(), intentLanguageChoiceStruct,
                dialogueExchangeInstance.getHeard().toString());

        return true;
    }

    boolean isListening(DialogueExchangeInstance dialogueExchangeInstance) {
        return dialogueExchangeInstance.getTalk().getState() == LanguageTalkState.THINKING;
    }

    void collect(DialogueExchangeInstance dialogueExchangeInstance) {

        LanguageTalkInstance languageTalkInstance = dialogueExchangeInstance.getTalk();

        if (languageTalkInstance != null && languageTalkInstance.getState() == LanguageTalkState.UNDERSTOOD)
            dialogueExchangeInstance.senseIntent(
                    choice2IntentID[languageTalkInstance.getChoice()], languageTalkInstance.getChoiceShare());
    }

    // Correct \\

    void correct(DialogueExchangeInstance dialogueExchangeInstance, short intentID) {
        if (dialogueExchangeInstance.getTalk() != null)
            dialogueExchangeInstance.senseIntent(intentID, 1f);
    }

    void reconsider(DialogueExchangeInstance dialogueExchangeInstance) {

        if (dialogueExchangeInstance.getTalk() == null)
            return;

        int choice = 0;

        while (choice2IntentID[choice] != dialogueExchangeInstance.getSensedIntentID())
            choice++;

        languageManager.reconsider(dialogueExchangeInstance.getTalk(), intentLanguageChoiceStruct, choice);
    }

    boolean reword(DialogueExchangeInstance dialogueExchangeInstance, String line) {

        if (!dialogueExchangeInstance.isWorded())
            return false;

        dialogueExchangeInstance.replaceSaid(line);
        languageManager.amend(dialogueExchangeInstance.getTalk(), line);

        return true;
    }

    // Speak \\

    boolean speak(DialogueExchangeInstance dialogueExchangeInstance) {

        if (dialogueExchangeInstance.getTalk() == null || !dialogueExchangeInstance.hasReply())
            return false;

        ReplyHandle replyHandle = replyManager.getReplyHandleFromReplyID(dialogueExchangeInstance.getReplyID());

        String brief = brief(dialogueExchangeInstance, replyHandle);

        if (replyHandle.getVoice() == DialogueVoice.LINE || isYoung(dialogueExchangeInstance)) {
            recite(dialogueExchangeInstance, brief);
            return false;
        }

        languageManager.speak(dialogueExchangeInstance.getTalk(), brief);
        dialogueExchangeInstance.withholdSaid(brief);

        return true;
    }

    void recite(DialogueExchangeInstance dialogueExchangeInstance) {
        if (dialogueExchangeInstance.getTalk() != null && dialogueExchangeInstance.hasReply())
            recite(dialogueExchangeInstance, brief(dialogueExchangeInstance,
                    replyManager.getReplyHandleFromReplyID(dialogueExchangeInstance.getReplyID())));
    }

    private void recite(DialogueExchangeInstance dialogueExchangeInstance, String brief) {
        languageManager.recite(
                dialogueExchangeInstance.getTalk(), brief, dialogueExchangeInstance.getSaid().toString());
    }

    private String brief(DialogueExchangeInstance dialogueExchangeInstance, ReplyHandle replyHandle) {

        textScratchStringBuilder.setLength(0);
        textScratchStringBuilder.append(DialogueSetting.DIALOGUE_BRIEF_OPENING);
        appendState(
                dialogueExchangeInstance.getDecided(), dialogueExchangeInstance.getMatters(),
                DialogueSetting.DIALOGUE_MOMENT_NAMES);
        textScratchStringBuilder.append(DialogueSetting.DIALOGUE_BRIEF_CLOSING);

        if (!replyHandle.getDescription().isEmpty())
            textScratchStringBuilder.append(' ').append(replyHandle.getDescription());

        if (replyHandle.getVoice() == DialogueVoice.KNOWN)
            textScratchStringBuilder
                    .append(DialogueSetting.DIALOGUE_BRIEF_KNOWN)
                    .append(dialogueExchangeInstance.getMatters().getWords(DialogueValue.KNOWN));

        textScratchStringBuilder
                .append(DialogueSetting.DIALOGUE_BRIEF_TOLD).append(dialogueExchangeInstance.getSaid());

        return textScratchStringBuilder.toString();
    }

    String describeSituation(DialogueExchangeInstance dialogueExchangeInstance) {

        textScratchStringBuilder.setLength(0);
        appendState(
                dialogueExchangeInstance.getProfile(), dialogueExchangeInstance.getMatters(),
                DialogueSetting.DIALOGUE_SITUATION_NAMES);

        return textScratchStringBuilder.toString();
    }

    private void appendState(
            DialogueProfileStruct dialogueProfileStruct,
            DialogueMatterStruct dialogueMatterStruct,
            String[] momentNames) {

        short moodID = dialogueProfileStruct.getDominantMoodID();

        textScratchStringBuilder
                .append(moodID == EngineSetting.REGISTRY_RESERVED_ID
                        ? DialogueSetting.DIALOGUE_MOOD_CALM
                        : moodManager.getMoodHandleFromMoodID(moodID).getMoodName())
                .append(DialogueSetting.DIALOGUE_CARD_SEPARATOR)
                .append(resolveRegard(dialogueProfileStruct))
                .append(DialogueSetting.DIALOGUE_CARD_SEPARATOR)
                .append(dialogueMatterStruct.getWords(DialogueValue.HOUR));
        appendMoment(dialogueMatterStruct, momentNames);
    }

    private void appendMoment(DialogueMatterStruct dialogueMatterStruct, String[] momentNames) {

        if ((dialogueMatterStruct.getMask() & DialogueMatter.BUSY.toMask()) != 0)
            textScratchStringBuilder
                    .append(DialogueSetting.DIALOGUE_CARD_SEPARATOR)
                    .append(dialogueMatterStruct.getWords(DialogueValue.DOING));

        for (int i = 0; i < DialogueSetting.DIALOGUE_MOMENT_MATTERS.length; i++)
            if ((dialogueMatterStruct.getMask() & DialogueSetting.DIALOGUE_MOMENT_MATTERS[i].toMask()) != 0)
                textScratchStringBuilder
                        .append(DialogueSetting.DIALOGUE_CARD_SEPARATOR)
                        .append(momentNames[i]);
    }

    private String resolveRegard(DialogueProfileStruct dialogueProfileStruct) {

        float affinity = dialogueProfileStruct.getAffinity();

        if (dialogueProfileStruct.getRelationID() == mateRelationID)
            return DialogueSetting.DIALOGUE_REGARD_MATE;

        if (affinity <= DialogueSetting.DIALOGUE_REGARD_ENEMY_MAX)
            return DialogueSetting.DIALOGUE_REGARD_ENEMY;

        if (affinity >= DialogueSetting.DIALOGUE_REGARD_FRIEND_MIN)
            return DialogueSetting.DIALOGUE_REGARD_FRIEND;

        return Math.abs(affinity) >= DialogueSetting.DIALOGUE_MET_AFFINITY
                ? DialogueSetting.DIALOGUE_REGARD_KNOWN
                : DialogueSetting.DIALOGUE_REGARD_STRANGER;
    }

    boolean followSpeech(DialogueExchangeInstance dialogueExchangeInstance) {

        LanguageTalkInstance languageTalkInstance = dialogueExchangeInstance.getTalk();

        if (languageTalkInstance.getState() == LanguageTalkState.SPEAKING)
            return true;

        gatherSpeech(languageTalkInstance);

        if (isFit(dialogueExchangeInstance)) {
            dialogueExchangeInstance.replaceSaid(textScratchStringBuilder);
            return false;
        }

        dialogueExchangeInstance.replaceSaid(dialogueExchangeInstance.getBuilt());
        languageManager.amend(languageTalkInstance, dialogueExchangeInstance.getBuilt().toString());

        return false;
    }

    private void gatherSpeech(LanguageTalkInstance languageTalkInstance) {

        int length = languageTalkInstance.getSpeechLength();

        textScratchStringBuilder.setLength(0);

        for (int i = 0; i < length; i++)
            textScratchStringBuilder.append(languageTalkInstance.getSpeechLetter(i));
    }

    // Facts \\

    private boolean isFit(DialogueExchangeInstance dialogueExchangeInstance) {

        DialogueVoice voice = replyManager.getReplyHandleFromReplyID(dialogueExchangeInstance.getReplyID()).getVoice();
        StringBuilder stringBuilder = voice == DialogueVoice.KNOWN
                ? dialogueExchangeInstance.getMatters().getWords(DialogueValue.KNOWN)
                : dialogueExchangeInstance.getBuilt();

        return !textScratchStringBuilder.isEmpty()
                && dialogueExchangeInstance.getTalk().getSpeechShare() >= DialogueSetting.DIALOGUE_SPEECH_SHARE_MIN
                && !givesName(dialogueExchangeInstance)
                && (voice != DialogueVoice.TOLD || holdsMeaning(stringBuilder, textScratchStringBuilder))
                && (voice != DialogueVoice.KNOWN || holdsCounts(textScratchStringBuilder, stringBuilder))
                && holdsFacts(textScratchStringBuilder, stringBuilder, dialogueExchangeInstance.getHeard());
    }

    private boolean givesName(DialogueExchangeInstance dialogueExchangeInstance) {

        String name = dialogueExchangeInstance.getProfile().getName();

        return holdsWord(textScratchStringBuilder, name, 0, name.length())
                && !holdsWord(dialogueExchangeInstance.getBuilt(), name, 0, name.length());
    }

    private boolean holdsMeaning(CharSequence line, CharSequence said) {
        return holdsFacts(line, said, said) && denies(line) == denies(said);
    }

    private boolean denies(CharSequence text) {

        for (int start = DialogueTextUtility.findWordStart(text, 0); start < text.length();) {

            int end = DialogueTextUtility.findWordEnd(text, start);

            if (isAmong(denialHashes, DialogueTextUtility.hashWord(text, start, end)))
                return true;

            start = DialogueTextUtility.findWordStart(text, end);
        }

        return false;
    }

    private boolean holdsCounts(CharSequence facts, CharSequence text) {

        for (int start = DialogueTextUtility.findWordStart(facts, 0); start < facts.length();) {

            int end = DialogueTextUtility.findWordEnd(facts, start);
            int next = DialogueTextUtility.findWordStart(facts, end);

            if (Character.isDigit(facts.charAt(start)) && !holdsCount(
                    text, DialogueTextUtility.hashWord(facts, start, end),
                    DialogueTextUtility.hashWord(facts, next, DialogueTextUtility.findWordEnd(facts, next))))
                return false;

            start = next;
        }

        return true;
    }

    private boolean holdsCount(CharSequence text, int countHash, int countedHash) {

        for (int start = DialogueTextUtility.findWordStart(text, 0); start < text.length();) {

            int end = DialogueTextUtility.findWordEnd(text, start);
            int next = DialogueTextUtility.findWordStart(text, end);

            if (DialogueTextUtility.hashWord(text, start, end) == countHash && DialogueTextUtility
                    .hashWord(text, next, DialogueTextUtility.findWordEnd(text, next)) == countedHash)
                return true;

            start = next;
        }

        return false;
    }

    private boolean holdsFacts(CharSequence facts, CharSequence text, CharSequence otherText) {

        boolean opening = true;

        for (int start = DialogueTextUtility.findWordStart(facts, 0); start < facts.length();) {

            int end = DialogueTextUtility.findWordEnd(facts, start);
            boolean named = !opening && end - start > 1 && Character.isUpperCase(facts.charAt(start));

            if ((named || isFact(facts, start, end))
                    && !holdsWord(text, facts, start, end) && !holdsWord(otherText, facts, start, end))
                return false;

            opening = end < facts.length()
                    && DialogueSetting.DIALOGUE_SENTENCE_ENDS.indexOf(facts.charAt(end))
                            != EngineSetting.INDEX_NOT_FOUND;
            start = DialogueTextUtility.findWordStart(facts, end);
        }

        return true;
    }

    private boolean isFact(CharSequence text, int start, int end) {
        return Character.isDigit(text.charAt(start))
                || isAmong(directionHashes, DialogueTextUtility.hashWord(text, start, end));
    }

    private boolean isAmong(int[] wordHashes, int wordHash) {

        for (int i = 0; i < wordHashes.length; i++)
            if (wordHashes[i] == wordHash)
                return true;

        return false;
    }

    private boolean holdsWord(CharSequence text, CharSequence sought, int soughtStart, int soughtEnd) {

        int hash = DialogueTextUtility.hashWord(sought, soughtStart, soughtEnd);

        for (int start = DialogueTextUtility.findWordStart(text, 0); start < text.length();) {

            int end = DialogueTextUtility.findWordEnd(text, start);

            if (DialogueTextUtility.hashWord(text, start, end) == hash)
                return true;

            start = DialogueTextUtility.findWordStart(text, end);
        }

        return false;
    }
}

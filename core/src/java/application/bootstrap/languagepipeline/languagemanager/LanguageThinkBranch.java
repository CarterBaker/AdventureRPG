package application.bootstrap.languagepipeline.languagemanager;

import java.nio.FloatBuffer;

import application.bootstrap.languagepipeline.LanguageSetting;
import application.bootstrap.languagepipeline.language.LanguageChoiceStruct;
import application.bootstrap.languagepipeline.language.LanguageHandle;
import application.bootstrap.languagepipeline.language.LanguageTalkInstance;
import application.bootstrap.languagepipeline.language.LanguageTalkState;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class LanguageThinkBranch extends BranchPackage {

    /*
     * Async — holds the language thread's side of a conversation, for LanguageManager. open() reads in who the model
     * speaks as, understand() reads a line and settles on the name it comes under, and speak() reads what is to be said
     * and writes it. Text is only gathered as unread tokens until the model must answer, then read LANGUAGE_PASS_TOKENS
     * at a time through LanguagePassBranch, and a conversation closed meanwhile is dropped between two passes.
     * A choice is walked token by token among the names still open, each taking the share the model gives it against
     * the others, and ends as soon as one name is left. Speech is drawn token by token at LANGUAGE_TEMPERATURE from
     * those at least LANGUAGE_SHARE_MIN as likely as the likeliest, tokens already said in it made less likely and one
     * that would say a phrase of this talk over again, by either of the two, far less, and only from tokens the game's
     * letters can write, and the share the model gave each one drawn is kept with it. reconsider() takes back
     * everything since the last choice and puts another in its place. recite() reads in a line said without it, and
     * amend() takes back what it wrote and reads in the line said instead, so it remembers the talk as it was held. A
     * conversation without room for another turn first goes back to its opening, and what a turn holds past the end of
     * its memory is never read.
     */

    // Internal
    private LanguageTokenBranch languageTokenBranch;
    private LanguagePassBranch languagePassBranch;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.languageTokenBranch = get(LanguageTokenBranch.class);
        this.languagePassBranch = get(LanguagePassBranch.class);
    }

    // Open \\

    void open(LanguageTalkInstance languageTalkInstance, int revision, String card, long seed) {

        LanguageHandle languageHandle = languageTalkInstance.getLanguageHandle();
        IntArrayList unreadTokenIDs = languageTalkInstance.getUnreadTokenIDs();

        languageTalkInstance.open(seed);
        languageTokenBranch.appendOpening(languageHandle, LanguageSetting.LANGUAGE_ROLE_SYSTEM, unreadTokenIDs);
        languageTokenBranch.encode(languageHandle, card, unreadTokenIDs);
        languageTokenBranch.appendClosing(languageHandle, unreadTokenIDs);

        if (readIn(languageTalkInstance, revision))
            languageTalkInstance.closeOpening();
    }

    // Understand \\

    void understand(
            LanguageTalkInstance languageTalkInstance,
            int revision,
            LanguageChoiceStruct languageChoiceStruct,
            String line) {

        LanguageHandle languageHandle = languageTalkInstance.getLanguageHandle();
        IntArrayList unreadTokenIDs = languageTalkInstance.getUnreadTokenIDs();

        if (languageTalkInstance.getPosition() + LanguageSetting.LANGUAGE_TURN_TOKENS_RESERVED
                > LanguageSetting.LANGUAGE_CONTEXT_TOKENS)
            languageTalkInstance.returnToOpening();

        languageTokenBranch.appendOpening(languageHandle, LanguageSetting.LANGUAGE_ROLE_USER, unreadTokenIDs);

        int lineStart = unreadTokenIDs.size();

        languageTokenBranch.encode(languageHandle, line, unreadTokenIDs);

        for (int i = lineStart; i < unreadTokenIDs.size(); i++)
            languageTalkInstance.getSaidTokenIDs().add(unreadTokenIDs.getInt(i));

        languageTalkInstance.getSaidTokenIDs().add(languageHandle.getTurnCloseTokenID());
        languageTokenBranch.appendClosing(languageHandle, unreadTokenIDs);
        languageTokenBranch.appendOpening(languageHandle, LanguageSetting.LANGUAGE_ROLE_ASSISTANT, unreadTokenIDs);
        languageTalkInstance.markChoice();

        choose(languageTalkInstance, revision, languageChoiceStruct);
    }

    private void choose(
            LanguageTalkInstance languageTalkInstance,
            int revision,
            LanguageChoiceStruct languageChoiceStruct) {

        boolean[] open = languagePassBranch.openChoices(languageChoiceStruct.getCount());
        int openCount = languageChoiceStruct.getCount();
        int place = 0;
        float share = 1f;

        while (openCount > 1) {

            if (!readIn(languageTalkInstance, revision))
                return;

            FloatBuffer likelihoods = languagePassBranch.getLikelihoods();
            int tokenID = findLikeliest(languageChoiceStruct, open, place, likelihoods);

            share *= resolveShare(languageChoiceStruct, open, place, tokenID, likelihoods);
            openCount = keepOpen(languageChoiceStruct, open, place, tokenID);
            languageTalkInstance.getUnreadTokenIDs().add(tokenID);
            place++;
        }

        int choice = findOpen(open);

        appendChoice(languageTalkInstance, languageChoiceStruct, choice, place);
        languageTalkInstance.choose(choice, share);
        finish(languageTalkInstance, revision, LanguageTalkState.UNDERSTOOD);
    }

    private void appendChoice(
            LanguageTalkInstance languageTalkInstance,
            LanguageChoiceStruct languageChoiceStruct,
            int choice,
            int start) {
        for (int place = start; place < languageChoiceStruct.getLength(choice); place++)
            languageTalkInstance.getUnreadTokenIDs().add(languageChoiceStruct.getTokenID(choice, place));
    }

    void reconsider(
            LanguageTalkInstance languageTalkInstance,
            int revision,
            LanguageChoiceStruct languageChoiceStruct,
            int choice) {

        if (languageTalkInstance.getRevision() != revision)
            return;

        languageTalkInstance.returnToChoice();
        appendChoice(languageTalkInstance, languageChoiceStruct, choice, 0);
    }

    private int findLikeliest(
            LanguageChoiceStruct languageChoiceStruct,
            boolean[] open,
            int place,
            FloatBuffer likelihoods) {

        int likeliest = EngineSetting.INDEX_NOT_FOUND;

        for (int choice = 0; choice < languageChoiceStruct.getCount(); choice++)
            if (open[choice] && (likeliest == EngineSetting.INDEX_NOT_FOUND
                    || likelihoods.get(languageChoiceStruct.getTokenID(choice, place)) > likelihoods.get(likeliest)))
                likeliest = languageChoiceStruct.getTokenID(choice, place);

        return likeliest;
    }

    private float resolveShare(
            LanguageChoiceStruct languageChoiceStruct,
            boolean[] open,
            int place,
            int likeliestTokenID,
            FloatBuffer likelihoods) {

        float total = 0f;

        for (int choice = 0; choice < languageChoiceStruct.getCount(); choice++) {

            if (!open[choice] || isCounted(languageChoiceStruct, open, place, choice))
                continue;

            total += (float) Math.exp(likelihoods.get(languageChoiceStruct.getTokenID(choice, place))
                    - likelihoods.get(likeliestTokenID));
        }

        return 1f / total;
    }

    private boolean isCounted(LanguageChoiceStruct languageChoiceStruct, boolean[] open, int place, int choice) {

        int tokenID = languageChoiceStruct.getTokenID(choice, place);

        for (int earlier = 0; earlier < choice; earlier++)
            if (open[earlier] && languageChoiceStruct.getTokenID(earlier, place) == tokenID)
                return true;

        return false;
    }

    private int keepOpen(LanguageChoiceStruct languageChoiceStruct, boolean[] open, int place, int tokenID) {

        int openCount = 0;

        for (int choice = 0; choice < languageChoiceStruct.getCount(); choice++) {

            open[choice] = open[choice] && languageChoiceStruct.getTokenID(choice, place) == tokenID;

            if (open[choice])
                openCount++;
        }

        return openCount;
    }

    private int findOpen(boolean[] open) {

        int choice = 0;

        while (!open[choice])
            choice++;

        return choice;
    }

    // Speak \\

    void speak(LanguageTalkInstance languageTalkInstance, int revision, String brief) {

        LanguageHandle languageHandle = languageTalkInstance.getLanguageHandle();
        IntArrayList unreadTokenIDs = languageTalkInstance.getUnreadTokenIDs();
        IntArrayList saidTokenIDs = languageTalkInstance.getSaidTokenIDs();
        int sentenceStart = saidTokenIDs.size();

        languageTokenBranch.appendBrief(
                languageTalkInstance.getLanguageHandle(), brief, languageTalkInstance.getUnreadTokenIDs());

        if (!readIn(languageTalkInstance, revision))
            return;

        languageTalkInstance.markSpeech();

        while (saidTokenIDs.size() < sentenceStart + LanguageSetting.LANGUAGE_REPLY_TOKENS_MAX
                && languageTalkInstance.getPosition() < LanguageSetting.LANGUAGE_CONTEXT_TOKENS) {

            weaken(languageTalkInstance, sentenceStart);

            int tokenID = drawToken(languageTalkInstance);

            if (tokenID == languageHandle.getTurnCloseTokenID() || !languageTalkInstance.addSpeech(
                    languageHandle.getTokenBytes(), languageHandle.getTokenStart(tokenID),
                    languageHandle.getTokenEnd(tokenID)))
                break;

            saidTokenIDs.add(tokenID);
            unreadTokenIDs.add(tokenID);

            if (!readIn(languageTalkInstance, revision))
                return;
        }

        saidTokenIDs.add(languageHandle.getTurnCloseTokenID());
        languageTokenBranch.appendClosing(languageHandle, unreadTokenIDs);
        languageTalkInstance.trimSpeech();
        finish(languageTalkInstance, revision, LanguageTalkState.SPOKEN);
    }

    private void weaken(LanguageTalkInstance languageTalkInstance, int sentenceStart) {

        IntArrayList saidTokenIDs = languageTalkInstance.getSaidTokenIDs();
        FloatBuffer likelihoods = languagePassBranch.getLikelihoods();

        for (int i = sentenceStart; i < saidTokenIDs.size(); i++)
            weaken(likelihoods, saidTokenIDs.getInt(i), LanguageSetting.LANGUAGE_REPEAT_COST);

        for (int i = LanguageSetting.LANGUAGE_PHRASE_TOKENS; i < saidTokenIDs.size(); i++)
            if (repeatsPhrase(saidTokenIDs, i))
                weaken(likelihoods, saidTokenIDs.getInt(i), LanguageSetting.LANGUAGE_PHRASE_COST);
    }

    private void weaken(FloatBuffer likelihoods, int tokenID, float cost) {
        likelihoods.put(tokenID, likelihoods.get(tokenID) - cost);
    }

    private boolean repeatsPhrase(IntArrayList saidTokenIDs, int place) {

        for (int i = 1; i <= LanguageSetting.LANGUAGE_PHRASE_TOKENS; i++)
            if (saidTokenIDs.getInt(place - i) != saidTokenIDs.getInt(saidTokenIDs.size() - i))
                return false;

        return true;
    }

    private int drawToken(LanguageTalkInstance languageTalkInstance) {

        LanguageHandle languageHandle = languageTalkInstance.getLanguageHandle();
        FloatBuffer likelihoods = languagePassBranch.getLikelihoods();
        float highest = Float.NEGATIVE_INFINITY;

        for (int tokenID = 0; tokenID < languageHandle.getTokenCount(); tokenID++)
            if (languageHandle.isSayable(tokenID))
                highest = Math.max(highest, likelihoods.get(tokenID));

        return drawToken(languageTalkInstance, likelihoods, highest);
    }

    private int drawToken(LanguageTalkInstance languageTalkInstance, FloatBuffer likelihoods, float highest) {

        LanguageHandle languageHandle = languageTalkInstance.getLanguageHandle();
        float lowest = highest
                + LanguageSetting.LANGUAGE_TEMPERATURE * (float) Math.log(LanguageSetting.LANGUAGE_SHARE_MIN);
        float total = 0f;
        float spread = 0f;
        int drawnTokenID = languageHandle.getTurnCloseTokenID();

        for (int tokenID = 0; tokenID < languageHandle.getTokenCount(); tokenID++) {

            float likelihood = likelihoods.get(tokenID);

            if (likelihood < highest - LanguageSetting.LANGUAGE_SPREAD_DEPTH || !languageHandle.isSayable(tokenID))
                continue;

            spread += (float) Math.exp(likelihood - highest);

            if (likelihood < lowest)
                continue;

            float weight = (float) Math.exp((likelihood - highest) / LanguageSetting.LANGUAGE_TEMPERATURE);

            total += weight;

            if (languageTalkInstance.roll() * total < weight)
                drawnTokenID = tokenID;
        }

        languageTalkInstance.weighSpeech(likelihoods.get(drawnTokenID) - highest - (float) Math.log(spread));

        return drawnTokenID;
    }

    // Recite \\

    void recite(LanguageTalkInstance languageTalkInstance, int revision, String brief, String line) {

        languageTokenBranch.appendBrief(
                languageTalkInstance.getLanguageHandle(), brief, languageTalkInstance.getUnreadTokenIDs());
        remember(languageTalkInstance, revision, line);
    }

    void amend(LanguageTalkInstance languageTalkInstance, int revision, String line) {

        languageTalkInstance.returnToSpeech();
        remember(languageTalkInstance, revision, line);
    }

    private void remember(LanguageTalkInstance languageTalkInstance, int revision, String line) {

        languageTokenBranch.encode(
                languageTalkInstance.getLanguageHandle(), line, languageTalkInstance.getUnreadTokenIDs());
        languageTokenBranch.appendClosing(
                languageTalkInstance.getLanguageHandle(), languageTalkInstance.getUnreadTokenIDs());
        readIn(languageTalkInstance, revision);
    }

    // Read \\

    private boolean readIn(LanguageTalkInstance languageTalkInstance, int revision) {

        IntArrayList unreadTokenIDs = languageTalkInstance.getUnreadTokenIDs();
        int fitting = Math.min(
                unreadTokenIDs.size(), LanguageSetting.LANGUAGE_CONTEXT_TOKENS - languageTalkInstance.getPosition());

        for (int start = 0; start < fitting;) {

            if (languageTalkInstance.getRevision() != revision)
                return false;

            int count = Math.min(fitting - start, LanguageSetting.LANGUAGE_PASS_TOKENS);

            languagePassBranch.pass(
                    languageTalkInstance.getLanguageHandle(), languageTalkInstance.getMemory(), unreadTokenIDs, start,
                    count, languageTalkInstance.getPosition(),
                    languageTalkInstance.getLanguageHandle().getLayerCount());
            languageTalkInstance.advance(count);
            start += count;
        }

        unreadTokenIDs.clear();

        return languageTalkInstance.getRevision() == revision;
    }

    private void finish(
            LanguageTalkInstance languageTalkInstance,
            int revision,
            LanguageTalkState languageTalkState) {
        if (languageTalkInstance.getRevision() == revision)
            languageTalkInstance.setState(languageTalkState);
    }
}

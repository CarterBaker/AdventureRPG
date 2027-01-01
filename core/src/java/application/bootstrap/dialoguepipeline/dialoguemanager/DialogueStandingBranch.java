package application.bootstrap.dialoguepipeline.dialoguemanager;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialogue.DialogueStandingStruct;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class DialogueStandingBranch extends BranchPackage {

    /*
     * Hears whether what was said is one of the answers standing open in a talk, for DialogueManager. A line is held
     * against every wording of every answer by the words the two share, and the answer whose wording is nearest is
     * taken when it is near enough; a line that says no where the wording says yes, or the other way about, is held to
     * be far from it. When none is near, the first answer the intent understood stands for is taken. A grave thing
     * said is never taken for an answer.
     */

    // Internal
    private IntentManager intentManager;
    private DialogueOfferBranch dialogueOfferBranch;

    // Scratch
    private IntArrayList heardWordScratch;
    private IntArrayList lineWordScratch;
    private StringBuilder lineScratchStringBuilder;

    // Negations
    private IntArrayList negationHashes;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.heardWordScratch = new IntArrayList();
        this.lineWordScratch = new IntArrayList();
        this.lineScratchStringBuilder = new StringBuilder();

        // Negations
        this.negationHashes = new IntArrayList();

        for (String negation : DialogueSetting.DIALOGUE_STANDING_NEGATIONS)
            negationHashes.add(DialogueTextUtility.hashWord(negation, 0, negation.length()));
    }

    @Override
    protected void get() {

        // Internal
        this.intentManager = get(IntentManager.class);
        this.dialogueOfferBranch = get(DialogueOfferBranch.class);
    }

    // Find \\

    DialogueStandingStruct find(DialogueExchangeInstance dialogueExchangeInstance) {

        ObjectArrayList<DialogueStandingStruct> standings = dialogueExchangeInstance.getStandings();
        short intentID = dialogueExchangeInstance.getIntentID();

        if (standings.isEmpty() || dialogueExchangeInstance.getHeard().isEmpty()
                || intentManager.getIntentHandleFromIntentID(intentID).isGrave())
            return null;

        DialogueStandingStruct nearestDialogueStandingStruct = findNearest(dialogueExchangeInstance, standings);

        if (nearestDialogueStandingStruct != null)
            return nearestDialogueStandingStruct;

        for (int i = 0; i < standings.size(); i++)
            if (standings.get(i).isMeantBy(intentID))
                return standings.get(i);

        return null;
    }

    private DialogueStandingStruct findNearest(
            DialogueExchangeInstance dialogueExchangeInstance,
            ObjectArrayList<DialogueStandingStruct> standings) {

        DialogueStandingStruct nearestDialogueStandingStruct = null;
        float nearest = DialogueSetting.DIALOGUE_STANDING_SHARE_MIN;

        readWords(dialogueExchangeInstance.getHeard(), heardWordScratch);

        for (int i = 0; i < standings.size(); i++) {

            String[] lines = standings.get(i).getLines();

            for (int line = 0; line < lines.length; line++) {

                dialogueOfferBranch.fill(lines[line], dialogueExchangeInstance, lineScratchStringBuilder);
                readWords(lineScratchStringBuilder, lineWordScratch);

                float share = resolveShare();

                if (share < nearest || share == nearest && nearestDialogueStandingStruct != null)
                    continue;

                nearest = share;
                nearestDialogueStandingStruct = standings.get(i);
            }
        }

        return nearestDialogueStandingStruct;
    }

    // Words \\

    private static void readWords(CharSequence text, IntArrayList out) {

        out.clear();

        for (int start = DialogueTextUtility.findWordStart(text, 0); start < text.length();) {

            int end = DialogueTextUtility.findWordEnd(text, start);

            out.add(DialogueTextUtility.hashWord(text, start, end));
            start = DialogueTextUtility.findWordStart(text, end);
        }
    }

    private float resolveShare() {

        int total = heardWordScratch.size() + lineWordScratch.size();
        int shared = 0;

        if (total == 0)
            return 0f;

        boolean opposed = isNegated(heardWordScratch) != isNegated(lineWordScratch);

        for (int i = 0; i < heardWordScratch.size(); i++) {

            int found = lineWordScratch.indexOf(heardWordScratch.getInt(i));

            if (found == EngineSetting.INDEX_NOT_FOUND)
                continue;

            lineWordScratch.removeInt(found);
            shared++;
        }

        return (shared + shared) / (float) total * (opposed ? DialogueSetting.DIALOGUE_STANDING_OPPOSED_SCALE : 1f);
    }

    private boolean isNegated(IntArrayList wordHashes) {

        for (int i = 0; i < wordHashes.size(); i++)
            if (negationHashes.contains(wordHashes.getInt(i)))
                return true;

        return false;
    }
}

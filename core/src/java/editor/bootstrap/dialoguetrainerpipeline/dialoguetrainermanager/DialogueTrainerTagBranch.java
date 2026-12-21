package editor.bootstrap.dialoguetrainerpipeline.dialoguetrainermanager;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.dialoguepipeline.word.WordHandle;
import application.bootstrap.dialoguepipeline.wordmanager.WordManager;
import editor.bootstrap.dialoguetrainerpipeline.DialogueTrainerSetting;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerQuestionStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class DialogueTrainerTagBranch extends BranchPackage {

    /*
     * Finds the words of a line that may be swapped for a tag, for
     * DialogueTrainerManager. ask() walks the line word by word through the
     * dictionary as understanding does, and every word it knows that carries
     * a tag besides those never offered is asked about, with each tag it
     * carries as a choice; a tag already written in braces is passed over.
     * compose() writes the line again with every word whose tag was chosen
     * replaced by that tag in braces, the rest left exactly as typed.
     */

    // Internal
    private WordManager wordManager;

    // Scratch
    private StringBuilder tokenScratchStringBuilder;
    private StringBuilder lineScratchStringBuilder;
    private ObjectArrayList<String> tagScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.tokenScratchStringBuilder = new StringBuilder();
        this.lineScratchStringBuilder = new StringBuilder();
        this.tagScratch = new ObjectArrayList<>();
    }

    @Override
    protected void get() {
        this.wordManager = get(WordManager.class);
    }

    // Ask \\

    void ask(String line, ObjectArrayList<DialogueTrainerQuestionStruct> questions) {

        questions.clear();

        for (int start = DialogueTextUtility.findWordStart(line, 0); start < line.length();) {

            int end = DialogueTextUtility.findWordEnd(line, start);

            if (!isTagged(line, start, end))
                addQuestion(line, start, end, questions);

            start = DialogueTextUtility.findWordStart(line, end);
        }
    }

    private boolean isTagged(String line, int start, int end) {
        return start > 0 && line.charAt(start - 1) == DialogueSetting.DIALOGUE_HEARD_TAG_OPEN
                && end < line.length() && line.charAt(end) == DialogueSetting.DIALOGUE_HEARD_TAG_CLOSE;
    }

    private void addQuestion(
            String line,
            int start,
            int end,
            ObjectArrayList<DialogueTrainerQuestionStruct> questions) {

        tokenScratchStringBuilder.setLength(0);

        for (int i = start; i < end; i++)
            tokenScratchStringBuilder.append(Character.toLowerCase(line.charAt(i)));

        int wordID = wordManager.findWordID(tokenScratchStringBuilder.toString());

        if (wordID == EngineSetting.REGISTRY_RESERVED_ID)
            return;

        WordHandle wordHandle = wordManager.getWordHandleFromWordID(wordID);
        int[] tagIDs = wordHandle.getTagIDs();

        tagScratch.clear();

        for (int i = 0; i < tagIDs.length; i++) {

            String tagName = wordManager.getTagName(tagIDs[i]);

            if (isNeverOffered(tagName))
                return;

            tagScratch.add(tagName);
        }

        if (!tagScratch.isEmpty())
            questions.add(new DialogueTrainerQuestionStruct(
                    start, end, line.substring(start, end), tagScratch.toArray(new String[0])));
    }

    private boolean isNeverOffered(String tagName) {

        for (int i = 0; i < DialogueTrainerSetting.DIALOGUE_TRAINER_UNOFFERED_TAGS.length; i++)
            if (DialogueTrainerSetting.DIALOGUE_TRAINER_UNOFFERED_TAGS[i].equals(tagName))
                return true;

        return false;
    }

    // Compose \\

    String compose(String line, ObjectArrayList<DialogueTrainerQuestionStruct> questions) {

        int from = 0;

        lineScratchStringBuilder.setLength(0);

        for (int i = 0; i < questions.size(); i++) {

            DialogueTrainerQuestionStruct dialogueTrainerQuestionStruct = questions.get(i);

            if (!dialogueTrainerQuestionStruct.isSwapped())
                continue;

            lineScratchStringBuilder.append(line, from, dialogueTrainerQuestionStruct.getStart());
            lineScratchStringBuilder.append(DialogueSetting.DIALOGUE_HEARD_TAG_OPEN);
            lineScratchStringBuilder.append(
                    dialogueTrainerQuestionStruct.getTagNames()[dialogueTrainerQuestionStruct.getChosen()]);
            lineScratchStringBuilder.append(DialogueSetting.DIALOGUE_HEARD_TAG_CLOSE);
            from = dialogueTrainerQuestionStruct.getEnd();
        }

        lineScratchStringBuilder.append(line, from, line.length());

        return lineScratchStringBuilder.toString();
    }

    String writeTag(String tagName) {
        return DialogueSetting.DIALOGUE_HEARD_TAG_OPEN + tagName + DialogueSetting.DIALOGUE_HEARD_TAG_CLOSE;
    }
}

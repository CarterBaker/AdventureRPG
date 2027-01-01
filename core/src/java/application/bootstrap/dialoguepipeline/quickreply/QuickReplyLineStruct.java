package application.bootstrap.dialoguepipeline.quickreply;

import application.bootstrap.dialoguepipeline.dialogue.DialogueConditionStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import engine.root.StructPackage;

public class QuickReplyLineStruct extends StructPackage {

    /*
     * One line as a player's settings leave it, the one a talk offers: a quick reply of the content, turned off or
     * reworded, or a line the player wrote, offered on the occasion it was written for. The key is the content's name
     * or the player's own key, the seed its stable number, and the default text what the content says, none for a
     * player's own. Rebuilt by QuickReplyManager whenever the settings change, never in play.
     */

    // Identity
    private final String key;
    private final int seed;
    private final boolean own;

    // Words
    private final String text;
    private final String defaultText;
    private final boolean subjectNamed;
    private final boolean beingNamed;

    // Occasion
    private final String occasion;
    private final boolean opening;
    private final short[] afterIntentIDs;
    private final short[] topicIDs;

    // Choice
    private final float weight;
    private final DialogueConditionStruct conditionDialogueConditionStruct;
    private final boolean on;

    // Constructor \\

    public QuickReplyLineStruct(
            String key,
            int seed,
            boolean own,
            String text,
            String defaultText,
            String occasion,
            boolean opening,
            short[] afterIntentIDs,
            short[] topicIDs,
            float weight,
            DialogueConditionStruct dialogueConditionStruct,
            boolean on) {

        // Identity
        this.key = key;
        this.seed = seed;
        this.own = own;

        // Words
        this.text = text;
        this.defaultText = defaultText;
        this.subjectNamed = DialogueTextUtility.namesValue(text, DialogueValue.SUBJECT);
        this.beingNamed = DialogueTextUtility.namesValue(text, DialogueValue.NAME);

        // Occasion
        this.occasion = occasion;
        this.opening = opening;
        this.afterIntentIDs = afterIntentIDs;
        this.topicIDs = topicIDs;

        // Choice
        this.weight = weight;
        this.conditionDialogueConditionStruct = dialogueConditionStruct;
        this.on = on;
    }

    // Accessible \\

    public String getKey() {
        return key;
    }

    public int getSeed() {
        return seed;
    }

    public boolean isOwn() {
        return own;
    }

    public String getText() {
        return text;
    }

    public String getDefaultText() {
        return defaultText;
    }

    public boolean isSubjectNamed() {
        return subjectNamed;
    }

    public boolean isBeingNamed() {
        return beingNamed;
    }

    public String getOccasion() {
        return occasion;
    }

    public boolean isOpening() {
        return opening;
    }

    public short[] getAfterIntentIDs() {
        return afterIntentIDs;
    }

    public short[] getTopicIDs() {
        return topicIDs;
    }

    public float getWeight() {
        return weight;
    }

    public DialogueConditionStruct getCondition() {
        return conditionDialogueConditionStruct;
    }

    public boolean isOn() {
        return on;
    }
}

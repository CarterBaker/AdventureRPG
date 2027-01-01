package application.bootstrap.dialoguepipeline.dialogue;

import application.bootstrap.progressionpipeline.ProgressionSetting;
import engine.root.StructPackage;

public class DialogueConditionStruct extends StructPackage {

    /*
     * Immutable test of who may use a word, a line, a reply or a topic, written under "when": the traits a being must
     * all have and the ones it must not, the moods its dominant mood must be one of, the professions and relations it
     * must be one of, the classes of people it and the speaker must be of, the span its affinity for the speaker must
     * lie in, where the talk must stand on a topic, and the matters that must and must not stand between the two. An
     * empty list asks nothing. matches() tests a word or a line. permits() tests a reply or a topic, and adds one rule:
     * a wordless being — a beast — is only ever permitted one whose condition names a wordless trait, so nothing
     * written for speech is ever put in its mouth.
     */

    // Values
    public static final DialogueConditionStruct ALWAYS = new DialogueConditionStruct(
            new short[0], new short[0], new short[0], new short[0], new short[0], new short[0], new short[0],
            -ProgressionSetting.AFFINITY_MAX, ProgressionSetting.AFFINITY_MAX, DialogueTopicState.ANY, 0L, 0L, false);

    // Traits
    private final short[] traitIDs;
    private final short[] excludedTraitIDs;
    private final boolean wordless;

    // State
    private final short[] moodIDs;
    private final short[] professionIDs;
    private final short[] relationIDs;

    // Standing
    private final short[] socialClassIDs;
    private final short[] speakerSocialClassIDs;

    // Regard
    private final float affinityMin;
    private final float affinityMax;

    // Topic
    private final DialogueTopicState topicState;

    // Matters
    private final long matters;
    private final long excludedMatters;

    // Constructor \\

    public DialogueConditionStruct(
            short[] traitIDs,
            short[] excludedTraitIDs,
            short[] moodIDs,
            short[] professionIDs,
            short[] relationIDs,
            short[] socialClassIDs,
            short[] speakerSocialClassIDs,
            float affinityMin,
            float affinityMax,
            DialogueTopicState topicState,
            long matters,
            long excludedMatters,
            boolean wordless) {

        // Traits
        this.traitIDs = traitIDs;
        this.excludedTraitIDs = excludedTraitIDs;
        this.wordless = wordless;

        // State
        this.moodIDs = moodIDs;
        this.professionIDs = professionIDs;
        this.relationIDs = relationIDs;

        // Standing
        this.socialClassIDs = socialClassIDs;
        this.speakerSocialClassIDs = speakerSocialClassIDs;

        // Regard
        this.affinityMin = affinityMin;
        this.affinityMax = affinityMax;

        // Topic
        this.topicState = topicState;

        // Matters
        this.matters = matters;
        this.excludedMatters = excludedMatters;
    }

    // Match \\

    public boolean permits(DialogueProfileStruct dialogueProfileStruct, DialogueTopicState talkState) {
        return (!dialogueProfileStruct.isWordless() || wordless) && matches(dialogueProfileStruct, talkState);
    }

    public boolean matches(DialogueProfileStruct dialogueProfileStruct, DialogueTopicState talkState) {

        if (topicState != DialogueTopicState.ANY && topicState != talkState)
            return false;

        if ((dialogueProfileStruct.getMatters() & matters) != matters
                || (dialogueProfileStruct.getMatters() & excludedMatters) != 0)
            return false;

        if (dialogueProfileStruct.getAffinity() < affinityMin || dialogueProfileStruct.getAffinity() > affinityMax)
            return false;

        for (int i = 0; i < traitIDs.length; i++)
            if (!dialogueProfileStruct.hasTrait(traitIDs[i]))
                return false;

        for (int i = 0; i < excludedTraitIDs.length; i++)
            if (dialogueProfileStruct.hasTrait(excludedTraitIDs[i]))
                return false;

        return isOneOf(moodIDs, dialogueProfileStruct.getDominantMoodID())
                && isOneOf(professionIDs, dialogueProfileStruct.getProfessionID())
                && isOneOf(relationIDs, dialogueProfileStruct.getRelationID())
                && isOneOf(socialClassIDs, dialogueProfileStruct.getSocialClassID())
                && isOneOf(speakerSocialClassIDs, dialogueProfileStruct.getSpeakerSocialClassID());
    }

    private boolean isOneOf(short[] ids, short id) {

        if (ids.length == 0)
            return true;

        for (int i = 0; i < ids.length; i++)
            if (ids[i] == id)
                return true;

        return false;
    }
}

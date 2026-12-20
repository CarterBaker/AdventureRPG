package application.bootstrap.dialoguepipeline.dialogue;

import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.StructPackage;

public class DialogueLeanStruct extends StructPackage {

    /*
     * Immutable account of who a reply comes naturally to, written under a reply's "leans" and added to what training
     * has taught: a weight for the reply itself, one for each trait a being has, one for each mood scaled by how
     * strongly it is felt, one for what the speaker is to it, and one each scaled by its affinity for the speaker, its
     * own morality and the tone it was spoken to in, each of those running from -1 to 1.
     */

    // Values
    public static final DialogueLeanStruct NONE = new DialogueLeanStruct(
            0f, ValueMapStruct.EMPTY, ValueMapStruct.EMPTY, ValueMapStruct.EMPTY, 0f, 0f, 0f);

    // Weights
    private final float weight;
    private final ValueMapStruct traitValueMapStruct;
    private final ValueMapStruct moodValueMapStruct;
    private final ValueMapStruct relationValueMapStruct;
    private final float affinity;
    private final float morality;
    private final float tone;

    // Constructor \\

    public DialogueLeanStruct(
            float weight,
            ValueMapStruct traitsValueMapStruct,
            ValueMapStruct moodsValueMapStruct,
            ValueMapStruct relationsValueMapStruct,
            float affinity,
            float morality,
            float tone) {

        // Weights
        this.weight = weight;
        this.traitValueMapStruct = traitsValueMapStruct;
        this.moodValueMapStruct = moodsValueMapStruct;
        this.relationValueMapStruct = relationsValueMapStruct;
        this.affinity = affinity;
        this.morality = morality;
        this.tone = tone;
    }

    // Resolve \\

    public float resolve(DialogueProfileStruct dialogueProfileStruct, float talkTone) {

        float total = weight
                + affinity * dialogueProfileStruct.getAffinity() / ProgressionSetting.AFFINITY_MAX
                + morality * dialogueProfileStruct.getMorality()
                + tone * talkTone
                + relationValueMapStruct.find(dialogueProfileStruct.getRelationID(), 0f);

        for (int i = 0; i < traitValueMapStruct.size(); i++)
            if (dialogueProfileStruct.hasTrait(traitValueMapStruct.getID(i)))
                total += traitValueMapStruct.getValue(i);

        for (int i = 0; i < moodValueMapStruct.size(); i++)
            total += moodValueMapStruct.getValue(i) * dialogueProfileStruct.getMoodLevel(moodValueMapStruct.getID(i));

        return total;
    }
}

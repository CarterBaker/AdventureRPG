package application.bootstrap.dialoguepipeline.dialogue;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class DialogueProfileStruct extends StructPackage {

    /*
     * The one being a talk is held with, as the dialogue models see it: its name, title and profession, the traits it
     * was made with, how strongly it feels each mood right now, what it thinks of whoever is speaking, where its own
     * morality stands, what the speaker is to it and which matters stand between the two. A resident is copied into one
     * before every turn and what the turn changed is written back; a trainer scenario is one outright. Mood levels are
     * indexed by mood ID, and the mood it feels most, once past the threshold, is its dominant mood; none at all leaves
     * it calm.
     */

    // Self
    private String name;
    private String title;
    private short professionID;
    private short socialClassID;

    // Traits
    private final short[] traitIDs;
    private int traitCount;
    private boolean wordless;

    // Mood
    private final float[] moodLevels;

    // Regard
    private float affinity;
    private float morality;
    private short relationID;
    private long matters;

    // Speaker
    private String speakerName;
    private short speakerSocialClassID;

    // Constructor \\

    public DialogueProfileStruct(int moodIDCount) {

        // Self
        this.name = DialogueSetting.DIALOGUE_TEXT_NONE;
        this.title = DialogueSetting.DIALOGUE_TEXT_NONE;

        // Traits
        this.traitIDs = new short[DialogueSetting.DIALOGUE_TRAIT_MAX];

        // Mood
        this.moodLevels = new float[moodIDCount];

        // Speaker
        this.speakerName = DialogueSetting.DIALOGUE_TEXT_NONE;
    }

    // Management \\

    public void clear() {

        // Self
        this.name = DialogueSetting.DIALOGUE_TEXT_NONE;
        this.title = DialogueSetting.DIALOGUE_TEXT_NONE;
        this.professionID = EngineSetting.REGISTRY_RESERVED_ID;
        this.socialClassID = EngineSetting.REGISTRY_RESERVED_ID;

        // Traits
        this.traitCount = 0;
        this.wordless = false;

        // Mood
        for (int moodID = 0; moodID < moodLevels.length; moodID++)
            moodLevels[moodID] = 0f;

        // Regard
        this.affinity = 0f;
        this.morality = 0f;
        this.relationID = EngineSetting.REGISTRY_RESERVED_ID;
        this.matters = 0L;

        // Speaker
        this.speakerName = DialogueSetting.DIALOGUE_TEXT_NONE;
        this.speakerSocialClassID = EngineSetting.REGISTRY_RESERVED_ID;
    }

    public void copy(DialogueProfileStruct otherDialogueProfileStruct) {

        // Self
        this.name = otherDialogueProfileStruct.name;
        this.title = otherDialogueProfileStruct.title;
        this.professionID = otherDialogueProfileStruct.professionID;
        this.socialClassID = otherDialogueProfileStruct.socialClassID;

        // Traits
        this.traitCount = otherDialogueProfileStruct.traitCount;
        this.wordless = otherDialogueProfileStruct.wordless;
        System.arraycopy(otherDialogueProfileStruct.traitIDs, 0, traitIDs, 0, traitCount);

        // Mood
        System.arraycopy(otherDialogueProfileStruct.moodLevels, 0, moodLevels, 0, moodLevels.length);

        // Regard
        this.affinity = otherDialogueProfileStruct.affinity;
        this.morality = otherDialogueProfileStruct.morality;
        this.relationID = otherDialogueProfileStruct.relationID;
        this.matters = otherDialogueProfileStruct.matters;

        // Speaker
        this.speakerName = otherDialogueProfileStruct.speakerName;
        this.speakerSocialClassID = otherDialogueProfileStruct.speakerSocialClassID;
    }

    // Traits \\

    public void addTrait(short traitID, boolean wordless) {

        if (traitCount >= traitIDs.length || hasTrait(traitID))
            return;

        traitIDs[traitCount++] = traitID;
        this.wordless |= wordless;
    }

    public boolean hasTrait(short traitID) {

        for (int i = 0; i < traitCount; i++)
            if (traitIDs[i] == traitID)
                return true;

        return false;
    }

    // Mood \\

    public void setMoodLevel(short moodID, float level) {
        moodLevels[moodID] = clampShare(level);
    }

    public void shiftMood(short moodID, float amount) {
        moodLevels[moodID] = clampShare(moodLevels[moodID] + amount);
    }

    public short getDominantMoodID() {

        short dominantMoodID = EngineSetting.REGISTRY_RESERVED_ID;
        float highest = DialogueSetting.DIALOGUE_MOOD_THRESHOLD;

        for (short moodID = EngineSetting.REGISTRY_RESERVED_ID + 1; moodID < moodLevels.length; moodID++) {

            if (moodLevels[moodID] < highest)
                continue;

            highest = moodLevels[moodID];
            dominantMoodID = moodID;
        }

        return dominantMoodID;
    }

    private float clampShare(float share) {
        return Math.max(0f, Math.min(1f, share));
    }

    // Regard \\

    public float shiftAffinity(float amount) {

        float shifted =
                Math
                .max(-ProgressionSetting.AFFINITY_MAX, Math.min(ProgressionSetting.AFFINITY_MAX, affinity + amount));
        float applied = shifted - affinity;

        this.affinity = shifted;

        return applied;
    }

    public int getAffinityBand() {

        int band = 0;

        for (int i = 0; i < DialogueSetting.DIALOGUE_AFFINITY_BANDS.length; i++)
            if (affinity >= DialogueSetting.DIALOGUE_AFFINITY_BANDS[i])
                band++;

        return band;
    }

    public int getMoralityBand() {

        if (morality <= -DialogueSetting.DIALOGUE_MORALITY_BAND)
            return -1;

        return morality >= DialogueSetting.DIALOGUE_MORALITY_BAND ? 1 : 0;
    }

    // Accessible \\

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public short getProfessionID() {
        return professionID;
    }

    public void setProfessionID(short professionID) {
        this.professionID = professionID;
    }

    public short getSocialClassID() {
        return socialClassID;
    }

    public void setSocialClassID(short socialClassID) {
        this.socialClassID = socialClassID;
    }

    public int getTraitCount() {
        return traitCount;
    }

    public short getTraitID(int index) {
        return traitIDs[index];
    }

    public boolean isWordless() {
        return wordless;
    }

    public int getMoodIDCount() {
        return moodLevels.length;
    }

    public float getMoodLevel(short moodID) {
        return moodLevels[moodID];
    }

    public float getAffinity() {
        return affinity;
    }

    public void setAffinity(float affinity) {
        this.affinity = Math.max(-ProgressionSetting.AFFINITY_MAX, Math.min(ProgressionSetting.AFFINITY_MAX, affinity));
    }

    public float getMorality() {
        return morality;
    }

    public void setMorality(float morality) {
        this.morality = Math.max(-1f, Math.min(1f, morality));
    }

    public short getRelationID() {
        return relationID;
    }

    public void setRelationID(short relationID) {
        this.relationID = relationID;
    }

    public long getMatters() {
        return matters;
    }

    public void setMatters(long matters) {
        this.matters = matters;
    }

    public String getSpeakerName() {
        return speakerName;
    }

    public void setSpeakerName(String speakerName) {
        this.speakerName = speakerName;
    }

    public short getSpeakerSocialClassID() {
        return speakerSocialClassID;
    }

    public void setSpeakerSocialClassID(short speakerSocialClassID) {
        this.speakerSocialClassID = speakerSocialClassID;
    }
}

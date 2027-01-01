package application.bootstrap.entitypipeline.progression;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.moodmanager.MoodManager;
import engine.root.HandlePackage;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ShortOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

public class DispositionHandle extends HandlePackage {

    /*
     * Per-being nature and temper, which every talk with it is held on: the
     * name it goes by, the traits it was made with, how strongly it feels
     * each mood and the game time those levels were last settled at, and
     * what each other being it is bound to is to it, by identity, with the
     * regard that bond starts from, and the name it calls each other being
     * that asked to be called by one, by identity; any other it calls by a
     * nickname its regard and bond draw, or by name; and which others have
     * given it their own name, by identity. Mood levels are indexed by mood
     * ID. Only DialogueManager changes it. Lives on EntityInstance.
     */

    // Internal
    private MoodManager moodManager;

    // Identity
    private String name;

    // Traits
    private short[] traitIDs;
    private int traitCount;

    // Moods
    private float[] moodLevels;
    private double moodTime;

    // Relations
    private Long2ShortOpenHashMap identity2RelationID;
    private Long2FloatOpenHashMap identity2Bond;

    // Called
    private Long2ObjectOpenHashMap<String> identity2CalledName;

    // Known
    private LongOpenHashSet knownIdentities;

    // Internal \\

    @Override
    protected void create() {

        // Identity
        this.name = DialogueSetting.DIALOGUE_TEXT_NONE;

        // Traits
        this.traitIDs = new short[DialogueSetting.DIALOGUE_TRAIT_MAX];

        // Relations
        this.identity2RelationID = new Long2ShortOpenHashMap();
        this.identity2Bond = new Long2FloatOpenHashMap();

        // Called
        this.identity2CalledName = new Long2ObjectOpenHashMap<>();

        // Known
        this.knownIdentities = new LongOpenHashSet();
    }

    @Override
    protected void get() {

        // Internal
        this.moodManager = get(MoodManager.class);
    }

    @Override
    protected void awake() {

        // Moods
        this.moodLevels = new float[moodManager.getMoodIDCount()];
    }

    // Management \\

    public void reset(double time) {

        // Identity
        this.name = DialogueSetting.DIALOGUE_TEXT_NONE;

        // Traits
        this.traitCount = 0;

        // Moods
        for (int moodID = 0; moodID < moodLevels.length; moodID++)
            moodLevels[moodID] = 0f;

        this.moodTime = time;

        // Relations
        identity2RelationID.clear();
        identity2Bond.clear();

        // Called
        identity2CalledName.clear();

        // Known
        knownIdentities.clear();
    }

    public void addTrait(short traitID) {

        if (traitCount >= traitIDs.length || hasTrait(traitID))
            return;

        traitIDs[traitCount++] = traitID;
    }

    public boolean hasTrait(short traitID) {

        for (int i = 0; i < traitCount; i++)
            if (traitIDs[i] == traitID)
                return true;

        return false;
    }

    public void setRelation(long otherIdentity, short relationID, float bond) {

        identity2RelationID.put(otherIdentity, relationID);
        identity2Bond.put(otherIdentity, bond);
    }

    public void call(long otherIdentity, String name) {
        identity2CalledName.put(otherIdentity, name);
    }

    public void learnName(long otherIdentity) {
        knownIdentities.add(otherIdentity);
    }

    // Accessible \\

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getTraitCount() {
        return traitCount;
    }

    public short getTraitID(int index) {
        return traitIDs[index];
    }

    public int getMoodIDCount() {
        return moodLevels.length;
    }

    public float getMoodLevel(short moodID) {
        return moodLevels[moodID];
    }

    public void setMoodLevel(short moodID, float level) {
        moodLevels[moodID] = level;
    }

    public double getMoodTime() {
        return moodTime;
    }

    public void setMoodTime(double moodTime) {
        this.moodTime = moodTime;
    }

    public short getRelationID(long otherIdentity) {
        return identity2RelationID.get(otherIdentity);
    }

    public float getBond(long otherIdentity) {
        return identity2Bond.get(otherIdentity);
    }

    public String getCalledName(long otherIdentity) {
        return identity2CalledName.get(otherIdentity);
    }

    public Long2ObjectOpenHashMap<String> getCalledNames() {
        return identity2CalledName;
    }

    public boolean knowsName(long otherIdentity) {
        return knownIdentities.contains(otherIdentity);
    }

    public LongOpenHashSet getKnownIdentities() {
        return knownIdentities;
    }
}

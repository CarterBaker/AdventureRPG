package application.bootstrap.dialoguepipeline.dialoguemanager;

import application.bootstrap.dialoguepipeline.mood.MoodHandle;
import application.bootstrap.dialoguepipeline.moodmanager.MoodManager;
import application.bootstrap.dialoguepipeline.relation.RelationHandle;
import application.bootstrap.dialoguepipeline.relationmanager.RelationManager;
import application.bootstrap.dialoguepipeline.trait.TraitHandle;
import application.bootstrap.dialoguepipeline.traitmanager.TraitManager;
import application.bootstrap.dialoguepipeline.util.DialogueExchangeStruct;
import application.bootstrap.dialoguepipeline.util.DialogueProfileStruct;
import application.bootstrap.dialoguepipeline.wordmanager.WordManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.DispositionHandle;
import application.bootstrap.progressionpipeline.gendermanager.GenderManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class DialogueBeingBranch extends BranchPackage {

    /*
     * Joins a living being to the talks held with it, for DialogueManager.
     * drawTraits() draws a being's nature by its identity: the traits its
     * definition always has, then each of its parent's that its pool holds
     * kept by a draw of its own, then as many more drawn from its pool as it
     * draws — never one it has or one opposed to one it has. dispose() gives
     * a being those traits as it enters the world, a name drawn from the
     * dictionary's names for its gender by its identity, and every mood
     * resting where its traits lean it. relate() binds two beings, each
     * holding what the other is to it. read() copies a being into an
     * exchange's profile as it stands toward a speaker, its moods first
     * faded toward rest for the game time since they were last settled, in
     * one step however long that was, and the speaker named as the being
     * calls it: by the name it asked to be called, else by a nickname the
     * being's regard and bond draw, else by its own name. keep() has the
     * exchange remember how the being stands toward the speaker before a
     * turn, and restore() puts it back there, so a turn turned down is
     * answered again from the same place. write() takes back what a turn changed: the regard it moved,
     * through ProgressionManager, and the moods it left. call() has a being
     * call another by the name it gave from then on.
     */

    // Internal
    private ProgressionManager progressionManager;
    private ProfessionManager professionManager;
    private GenderManager genderManager;
    private TraitManager traitManager;
    private MoodManager moodManager;
    private RelationManager relationManager;
    private WordManager wordManager;
    private DialogueWordingBranch dialogueWordingBranch;

    // Scratch
    private IntArrayList nameScratch;
    private StringBuilder nicknameScratch;

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.nameScratch = new IntArrayList();
        this.nicknameScratch = new StringBuilder();
    }

    @Override
    protected void get() {

        // Internal
        this.progressionManager = get(ProgressionManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.genderManager = get(GenderManager.class);
        this.traitManager = get(TraitManager.class);
        this.moodManager = get(MoodManager.class);
        this.relationManager = get(RelationManager.class);
        this.wordManager = get(WordManager.class);
        this.dialogueWordingBranch = get(DialogueWordingBranch.class);
    }

    // Traits \\

    // The traits a being of an identity is drawn with written into the drawn array, answering how many: the ones it
    // always has, then each of its parent's its pool holds kept by a draw, then fresh draws from the pool, each try a
    // fresh roll, until it holds as many as it draws or the tries run out
    int drawTraits(
            short[] traitIDs,
            short[] traitPoolIDs,
            int traitDraws,
            long identity,
            short[] parentTraitIDs,
            int parentTraitCount,
            short[] drawn) {

        int count = 0;
        int held = 0;

        for (int i = 0; i < traitIDs.length && count < drawn.length; i++)
            if (!holds(drawn, count, traitIDs[i]))
                drawn[count++] = traitIDs[i];

        for (int i = 0; held < traitDraws && i < parentTraitCount && count < drawn.length; i++) {

            short traitID = parentTraitIDs[i];

            if (!holds(traitPoolIDs, traitPoolIDs.length, traitID)
                    || BiomeFieldUtility.hash01(identity ^ (EngineSetting.DIALOGUE_TRAIT_INHERIT_SALT + i))
                            >= EngineSetting.DIALOGUE_TRAIT_INHERIT_CHANCE
                    || holds(drawn, count, traitID) || isOpposed(drawn, count, traitID))
                continue;

            drawn[count++] = traitID;
            held++;
        }

        for (int i = 0; held < traitDraws && count < drawn.length
                && i < traitPoolIDs.length * EngineSetting.DIALOGUE_TRAIT_DRAW_TRIES; i++) {

            short traitID = traitPoolIDs[Math.min(
                    traitPoolIDs.length - 1,
                    (int) (BiomeFieldUtility.hash01(identity ^ (EngineSetting.DIALOGUE_TRAIT_SALT + i))
                            * traitPoolIDs.length))];

            if (holds(drawn, count, traitID) || isOpposed(drawn, count, traitID))
                continue;

            drawn[count++] = traitID;
            held++;
        }

        return count;
    }

    private boolean holds(short[] traitIDs, int count, short traitID) {

        for (int i = 0; i < count; i++)
            if (traitIDs[i] == traitID)
                return true;

        return false;
    }

    private boolean isOpposed(short[] traitIDs, int count, short traitID) {

        for (int i = 0; i < count; i++)
            if (traitManager.areOpposed(traitIDs[i], traitID))
                return true;

        return false;
    }

    // Dispose \\

    void dispose(EntityInstance entity, short[] traitIDs, int traitCount, long identity) {

        DispositionHandle dispositionHandle = entity.getDispositionHandle();

        for (int i = 0; i < traitCount; i++)
            dispositionHandle.addTrait(traitIDs[i]);

        dispositionHandle.setName(drawName(entity, identity));
        dispositionHandle.setMoodTime(progressionManager.getTime());

        for (short moodID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                moodID < dispositionHandle.getMoodIDCount(); moodID++)
            dispositionHandle.setMoodLevel(moodID, resolveMoodRest(dispositionHandle, moodID));
    }

    // A dictionary name for the being's gender, drawn by its identity — any name when none is kept for its gender,
    // none at all when the dictionary keeps no names
    private String drawName(EntityInstance entity, long identity) {

        if (!wordManager.hasTag(EngineSetting.DIALOGUE_TAG_NAME))
            return EngineSetting.DIALOGUE_TEXT_NONE;

        IntArrayList nameIDs = wordManager.getWordIDsFromTagID(
                wordManager.getTagIDFromTagName(EngineSetting.DIALOGUE_TAG_NAME));
        String genderName = genderManager.getGenderHandleFromGenderID(entity.getGenderID()).getGenderName();

        nameScratch.clear();

        for (int i = 0; i < nameIDs.size(); i++)
            if (wordManager.carriesTag(nameIDs.getInt(i), genderName))
                nameScratch.add(nameIDs.getInt(i));

        IntArrayList pool = nameScratch.isEmpty() ? nameIDs : nameScratch;

        if (pool.isEmpty())
            return EngineSetting.DIALOGUE_TEXT_NONE;

        return wordManager.getWordHandleFromWordID(pool.getInt(Math.min(
                pool.size() - 1,
                (int) (BiomeFieldUtility.hash01(identity ^ EngineSetting.DIALOGUE_NAME_SALT) * pool.size()))))
                .getWordName();
    }

    // Relate \\

    // The other becomes the relation to the being, and the being the relation's inverse to the other
    void relate(EntityInstance entity, EntityInstance other, short relationID) {

        RelationHandle relationHandle = relationManager.getRelationHandleFromRelationID(relationID);
        RelationHandle inverseHandle = relationManager.getRelationHandleFromRelationID(relationHandle.getInverseID());

        entity.getDispositionHandle().setRelation(
                other.getConductHandle().getIdentity(), relationID, relationHandle.getBond());
        other.getDispositionHandle().setRelation(
                entity.getConductHandle().getIdentity(), inverseHandle.getRelationID(), inverseHandle.getBond());
    }

    // Read \\

    // The listener as it stands toward the speaker right now, copied into the exchange's profile
    void read(DialogueExchangeStruct exchange, EntityInstance listener, EntityInstance speaker) {

        DialogueProfileStruct profile = exchange.getProfile();
        DispositionHandle dispositionHandle = listener.getDispositionHandle();
        short professionID = listener.getCareerHandle().getActiveProfessionID();
        String speakerName = speaker.getDispositionHandle().getName();

        settle(dispositionHandle);
        profile.clear();
        profile.setName(dispositionHandle.getName());
        profile.setSpeakerName(speakerName.isEmpty() ? EngineSetting.DIALOGUE_SPEAKER_NAME_DEFAULT : speakerName);
        profile.setProfessionID(professionID);
        profile.setAffinity(progressionManager.getOpinion(listener, speaker));
        profile.setMorality(progressionManager.getMoralityShade(listener));
        profile.setRelationID(dispositionHandle.getRelationID(speaker.getConductHandle().getIdentity()));

        if (professionID != EngineSetting.REGISTRY_RESERVED_ID)
            profile.setTitle(professionManager.getProfessionHandleFromProfessionID(professionID)
                    .getTitle(listener.getGenderID()));

        for (int i = 0; i < dispositionHandle.getTraitCount(); i++) {

            TraitHandle traitHandle = traitManager.getTraitHandleFromTraitID(dispositionHandle.getTraitID(i));

            profile.addTrait(traitHandle.getTraitID(), traitHandle.isWordless());
        }

        for (short moodID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                moodID < dispositionHandle.getMoodIDCount(); moodID++)
            profile.setMoodLevel(moodID, dispositionHandle.getMoodLevel(moodID));

        profile.setSpeakerName(resolveCalledName(listener, speaker, profile));
    }

    // What the listener calls the speaker as the profile holds it: the name the speaker asked for, else a nickname
    // drawn from what the listener may call it by a seed the two share, else the speaker's own name
    private String resolveCalledName(EntityInstance listener, EntityInstance speaker, DialogueProfileStruct profile) {

        long listenerIdentity = listener.getConductHandle().getIdentity();
        long speakerIdentity = speaker.getConductHandle().getIdentity();
        String calledName = listener.getDispositionHandle().getCalledName(speakerIdentity);

        if (calledName != null)
            return calledName;

        nicknameScratch.setLength(0);

        if (!dialogueWordingBranch.nickname(
                profile,
                ((listenerIdentity ^ EngineSetting.DIALOGUE_NICKNAME_SALT) * EngineSetting.FNV64_PRIME)
                        ^ speakerIdentity,
                nicknameScratch))
            return profile.getSpeakerName();

        return nicknameScratch.toString();
    }

    // Call \\

    // The being calls the other by the name it gave from now on
    void call(EntityInstance entity, EntityInstance other, CharSequence name) {
        entity.getDispositionHandle().call(other.getConductHandle().getIdentity(), name.toString());
    }

    // Every mood faded toward where the being's traits rest it, by the game time since it was last settled
    private void settle(DispositionHandle dispositionHandle) {

        double time = progressionManager.getTime();
        double elapsed = time - dispositionHandle.getMoodTime();

        dispositionHandle.setMoodTime(time);

        if (elapsed <= 0.0)
            return;

        for (short moodID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                moodID < dispositionHandle.getMoodIDCount(); moodID++) {

            MoodHandle moodHandle = moodManager.getMoodHandleFromMoodID(moodID);
            float rest = resolveMoodRest(dispositionHandle, moodID);
            float kept = (float) Math.pow(0.5, elapsed / moodHandle.getHalfLifeSeconds());

            dispositionHandle.setMoodLevel(moodID, rest + (dispositionHandle.getMoodLevel(moodID) - rest) * kept);
        }
    }

    // The level a mood rests at in a being, the sum of what its traits lean it to, never past full
    private float resolveMoodRest(DispositionHandle dispositionHandle, short moodID) {

        float rest = 0f;

        for (int i = 0; i < dispositionHandle.getTraitCount(); i++)
            rest += traitManager.getTraitHandleFromTraitID(dispositionHandle.getTraitID(i))
                    .getMoodLeans().find(moodID, 0f);

        return Math.min(1f, rest);
    }

    // Keep \\

    // The listener's own regard for the speaker and its moods, as just read, kept by the exchange
    void keep(DialogueExchangeStruct exchange, EntityInstance listener, EntityInstance speaker) {
        exchange.keep(
                listener.getConductHandle().getAffinity(speaker.getConductHandle().getIdentity()),
                exchange.getProfile());
    }

    // The listener put back as the exchange kept it, its moods settled as of now
    void restore(DialogueExchangeStruct exchange, EntityInstance listener, EntityInstance speaker) {

        DispositionHandle dispositionHandle = listener.getDispositionHandle();

        listener.getConductHandle().setAffinity(speaker.getConductHandle().getIdentity(), exchange.getKeptRegard());
        dispositionHandle.setMoodTime(progressionManager.getTime());

        for (short moodID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                moodID < dispositionHandle.getMoodIDCount(); moodID++)
            dispositionHandle.setMoodLevel(moodID, exchange.getKeptMoodLevel(moodID));
    }

    // Write \\

    // What the turn changed in the exchange's profile taken back by the listener
    void write(DialogueExchangeStruct exchange, EntityInstance listener, EntityInstance speaker) {

        DialogueProfileStruct profile = exchange.getProfile();
        DispositionHandle dispositionHandle = listener.getDispositionHandle();

        progressionManager.shiftAffinity(listener, speaker, exchange.getAffinityShift());
        dispositionHandle.setMoodTime(progressionManager.getTime());

        for (short moodID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                moodID < dispositionHandle.getMoodIDCount(); moodID++)
            dispositionHandle.setMoodLevel(moodID, profile.getMoodLevel(moodID));
    }
}

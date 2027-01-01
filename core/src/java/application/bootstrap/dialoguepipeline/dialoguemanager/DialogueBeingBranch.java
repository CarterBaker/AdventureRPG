package application.bootstrap.dialoguepipeline.dialoguemanager;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatterStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueProfileStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import application.bootstrap.dialoguepipeline.mood.MoodHandle;
import application.bootstrap.dialoguepipeline.moodmanager.MoodManager;
import application.bootstrap.dialoguepipeline.relation.RelationHandle;
import application.bootstrap.dialoguepipeline.relationmanager.RelationManager;
import application.bootstrap.dialoguepipeline.trait.TraitHandle;
import application.bootstrap.dialoguepipeline.traitmanager.TraitManager;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.dialoguepipeline.wordmanager.WordManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.DispositionHandle;
import application.bootstrap.progressionpipeline.gendermanager.GenderManager;
import application.bootstrap.progressionpipeline.profession.ProfessionHandle;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.socialclassmanager.SocialClassManager;
import application.bootstrap.reputepipeline.reputemanager.ReputeManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class DialogueBeingBranch extends BranchPackage {

    /*
     * Joins a living being to the talks held with it, for DialogueManager. drawTraits() draws a being's nature by its
     * identity: the traits its definition always has, then each of its parent's that its pool holds kept by a draw of
     * its own, then as many more drawn from its pool as it draws — never one it has or one opposed to one it has.
     * dispose() gives a being those traits as it enters the world, a mature one only once it is of age, a name drawn
     * from the dictionary's names for its gender by its identity, and every mood resting where its traits lean it.
     * relate() binds two beings, each holding what the other is to it. read() copies a being into an exchange's profile
     * as it stands toward a speaker, its moods first faded toward rest for the game time since they were last settled,
     * in one step however long that was, and the speaker named as the being calls it: by the name it asked to be
     * called, else by a nickname the being's regard and bond draw, else by its own name, after its title when its
     * profession gives it one, with whether it knows the speaker, whether the speaker was given its name and what it
     * said last among the matters. keep() has the exchange remember how the being stands toward the speaker before a
     * turn, and restore() puts it back there, so a turn turned down is answered again from the same place. write()
     * takes back what a turn changed: the regard it moved, through ProgressionManager, and the moods it left. call()
     * has a being call another by the name it gave from then on, introduce() has one know another's name from then on,
     * and resolveTitle() is what a being is called by its profession, for whoever was never given its name.
     */

    // Internal
    private ProgressionManager progressionManager;
    private ProfessionManager professionManager;
    private GenderManager genderManager;
    private SocialClassManager socialClassManager;
    private TraitManager traitManager;
    private MoodManager moodManager;
    private RelationManager relationManager;
    private ReputeManager reputeManager;
    private WordManager wordManager;
    private DialogueWordingBranch dialogueWordingBranch;

    // Scratch
    private IntArrayList nameScratch;
    private StringBuilder nicknameScratchStringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.nameScratch = new IntArrayList();
        this.nicknameScratchStringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        // Internal
        this.progressionManager = get(ProgressionManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.genderManager = get(GenderManager.class);
        this.socialClassManager = get(SocialClassManager.class);
        this.traitManager = get(TraitManager.class);
        this.moodManager = get(MoodManager.class);
        this.relationManager = get(RelationManager.class);
        this.reputeManager = get(ReputeManager.class);
        this.wordManager = get(WordManager.class);
        this.dialogueWordingBranch = get(DialogueWordingBranch.class);
    }

    // Traits \\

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
                    || BiomeFieldUtility.hash01(identity ^ (DialogueSetting.DIALOGUE_TRAIT_INHERIT_SALT + i))
                            >= DialogueSetting.DIALOGUE_TRAIT_INHERIT_CHANCE
                    || holds(drawn, count, traitID) || isOpposed(drawn, count, traitID))
                continue;

            drawn[count++] = traitID;
            held++;
        }

        for (int i = 0; held < traitDraws && count < drawn.length
                && i < traitPoolIDs.length * DialogueSetting.DIALOGUE_TRAIT_DRAW_TRIES; i++) {

            short traitID = traitPoolIDs[Math.min(
                    traitPoolIDs.length - 1,
                    (int) (BiomeFieldUtility.hash01(identity ^ (DialogueSetting.DIALOGUE_TRAIT_SALT + i))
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

    void dispose(EntityInstance entityInstance, short[] traitIDs, int traitCount, boolean young, long identity) {

        DispositionHandle dispositionHandle = entityInstance.getDispositionHandle();

        for (int i = 0; i < traitCount; i++)
            if (!young || !traitManager.getTraitHandleFromTraitID(traitIDs[i]).isMature())
                dispositionHandle.addTrait(traitIDs[i]);

        dispositionHandle.setName(drawName(entityInstance.getGenderID(), identity));
        dispositionHandle.setMoodTime(progressionManager.getTime());

        for (short moodID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                moodID < dispositionHandle.getMoodIDCount(); moodID++)
            dispositionHandle.setMoodLevel(moodID, resolveMoodRest(dispositionHandle, moodID));
    }

    String drawName(short genderID, long identity) {

        if (!wordManager.hasTag(DialogueSetting.DIALOGUE_TAG_NAME))
            return DialogueSetting.DIALOGUE_TEXT_NONE;

        IntArrayList nameIDs = wordManager.getWordIDsFromTagID(
                wordManager.getTagIDFromTagName(DialogueSetting.DIALOGUE_TAG_NAME));
        String genderName = genderManager.getGenderHandleFromGenderID(genderID).getGenderName();

        nameScratch.clear();

        for (int i = 0; i < nameIDs.size(); i++)
            if (wordManager.carriesTag(nameIDs.getInt(i), genderName))
                nameScratch.add(nameIDs.getInt(i));

        IntArrayList pool = nameScratch.isEmpty() ? nameIDs : nameScratch;

        if (pool.isEmpty())
            return DialogueSetting.DIALOGUE_TEXT_NONE;

        return wordManager.getWordHandleFromWordID(pool.getInt(Math.min(
                pool.size() - 1,
                (int) (BiomeFieldUtility.hash01(identity ^ DialogueSetting.DIALOGUE_NAME_SALT) * pool.size()))))
                .getWordName();
    }

    // Relate \\

    void relate(EntityInstance entityInstance, EntityInstance otherEntityInstance, short relationID) {

        RelationHandle relationHandle = relationManager.getRelationHandleFromRelationID(relationID);
        RelationHandle inverseRelationHandle =
                relationManager.getRelationHandleFromRelationID(relationHandle.getInverseID());

        entityInstance.getDispositionHandle().setRelation(
                otherEntityInstance.getConductHandle().getIdentity(), relationID, relationHandle.getBond());
        otherEntityInstance.getDispositionHandle().setRelation(
                entityInstance.getConductHandle().getIdentity(), inverseRelationHandle.getRelationID(),
                inverseRelationHandle.getBond());
    }

    // Read \\

    void read(
            DialogueExchangeInstance dialogueExchangeInstance,
            EntityInstance listenerEntityInstance,
            EntityInstance speakerEntityInstance) {

        DialogueProfileStruct dialogueProfileStruct = dialogueExchangeInstance.getProfile();
        DispositionHandle dispositionHandle = listenerEntityInstance.getDispositionHandle();
        short professionID = listenerEntityInstance.getCareerHandle().getActiveProfessionID();
        float opinion = progressionManager.getOpinion(listenerEntityInstance, speakerEntityInstance);
        boolean stranger = reputeManager.isStranger(speakerEntityInstance, listenerEntityInstance);
        String speakerName = stranger
                ? reputeManager.resolveGuiseTitle(speakerEntityInstance, listenerEntityInstance)
                : resolveAddress(speakerEntityInstance);

        settle(dispositionHandle);
        brief(dialogueExchangeInstance, listenerEntityInstance, speakerEntityInstance, opinion);
        dialogueProfileStruct.clear();
        dialogueProfileStruct.setName(dispositionHandle.getName());
        dialogueProfileStruct
                .setSpeakerName(speakerName.isEmpty() ? DialogueSetting.DIALOGUE_SPEAKER_NAME_DEFAULT : speakerName);
        dialogueProfileStruct.setProfessionID(professionID);
        dialogueProfileStruct.setSocialClassID(socialClassManager.resolveSocialClassID(listenerEntityInstance));
        dialogueProfileStruct.setSpeakerSocialClassID(socialClassManager.resolveSocialClassID(speakerEntityInstance));
        dialogueProfileStruct.setAffinity(opinion);
        dialogueProfileStruct.setMorality(progressionManager.getMoralityShade(listenerEntityInstance));
        dialogueProfileStruct.setMatters(dialogueExchangeInstance.getMatters().getMask());
        dialogueProfileStruct
                .setRelationID(dispositionHandle.getRelationID(speakerEntityInstance.getConductHandle().getIdentity()));

        dialogueProfileStruct.setTitle(resolveTitle(listenerEntityInstance));

        for (int i = 0; i < dispositionHandle.getTraitCount(); i++) {

            TraitHandle traitHandle = traitManager.getTraitHandleFromTraitID(dispositionHandle.getTraitID(i));

            dialogueProfileStruct.addTrait(traitHandle.getTraitID(), traitHandle.isWordless());
        }

        for (short moodID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                moodID < dispositionHandle.getMoodIDCount(); moodID++)
            dialogueProfileStruct.setMoodLevel(moodID, dispositionHandle.getMoodLevel(moodID));

        if (!stranger || speakerName.isEmpty())
            dialogueProfileStruct.setSpeakerName(resolveCalledName(
                    listenerEntityInstance, speakerEntityInstance, dialogueProfileStruct, stranger));
    }

    private void brief(
            DialogueExchangeInstance dialogueExchangeInstance,
            EntityInstance listenerEntityInstance,
            EntityInstance speakerEntityInstance,
            float opinion) {

        DialogueMatterStruct dialogueMatterStruct = dialogueExchangeInstance.getMatters();

        if (Math.abs(opinion) >= DialogueSetting.DIALOGUE_MET_AFFINITY)
            dialogueMatterStruct.add(DialogueMatter.MET);

        if (speakerEntityInstance.getDispositionHandle()
                .knowsName(listenerEntityInstance.getConductHandle().getIdentity()))
            dialogueMatterStruct.add(DialogueMatter.NAMED);

        short speakerSocialClassID = socialClassManager.resolveSocialClassID(speakerEntityInstance);

        if (speakerSocialClassID != EngineSetting.REGISTRY_RESERVED_ID)
            dialogueMatterStruct.beginWords(DialogueValue.CALLING).append(
                    socialClassManager.getSocialClassHandleFromSocialClassID(speakerSocialClassID)
                            .getCalling(speakerEntityInstance.getGenderID()));

        DialogueTextUtility.appendCapitalised(
                dialogueMatterStruct.beginWords(DialogueValue.OWN),
                speakerEntityInstance.getDispositionHandle().getName().isEmpty()
                        ? DialogueSetting.DIALOGUE_SPEAKER_NAME_DEFAULT
                        : speakerEntityInstance.getDispositionHandle().getName());

        if (dialogueExchangeInstance.getSaid().isEmpty())
            return;

        dialogueMatterStruct.add(DialogueMatter.ANSWERED);
        dialogueMatterStruct.beginWords(DialogueValue.SAID).append(dialogueExchangeInstance.getSaid());
    }

    private String resolveAddress(EntityInstance entityInstance) {

        String name = entityInstance.getDispositionHandle().getName();
        short professionID = entityInstance.getCareerHandle().getActiveProfessionID();

        if (name.isEmpty() || professionID == EngineSetting.REGISTRY_RESERVED_ID)
            return name;

        ProfessionHandle professionHandle = professionManager.getProfessionHandleFromProfessionID(professionID);

        return professionHandle.hasTitle(entityInstance.getGenderID())
                ? professionHandle.getTitle(entityInstance.getGenderID()) + DialogueSetting.DIALOGUE_TITLE_SEPARATOR
                        + DialogueTextUtility.toName(name)
                : name;
    }

    private String resolveCalledName(
            EntityInstance listenerEntityInstance,
            EntityInstance speakerEntityInstance,
            DialogueProfileStruct dialogueProfileStruct,
            boolean stranger) {

        long listenerIdentity = listenerEntityInstance.getConductHandle().getIdentity();
        long speakerIdentity = speakerEntityInstance.getConductHandle().getIdentity();
        String calledName = listenerEntityInstance.getDispositionHandle().getCalledName(speakerIdentity);

        if (calledName != null && !stranger)
            return calledName;

        nicknameScratchStringBuilder.setLength(0);

        if (!dialogueWordingBranch.nickname(
                dialogueProfileStruct,
                ((listenerIdentity ^ DialogueSetting.DIALOGUE_NICKNAME_SALT) * EngineSetting.FNV64_PRIME)
                        ^ speakerIdentity,
                nicknameScratchStringBuilder))
            return dialogueProfileStruct.getSpeakerName();

        return nicknameScratchStringBuilder.toString();
    }

    // Call \\

    void call(EntityInstance entityInstance, EntityInstance otherEntityInstance, CharSequence name) {
        entityInstance.getDispositionHandle()
                .call(otherEntityInstance.getConductHandle().getIdentity(), name.toString());
    }

    // Introduce \\

    void introduce(EntityInstance entityInstance, EntityInstance otherEntityInstance) {
        otherEntityInstance.getDispositionHandle().learnName(entityInstance.getConductHandle().getIdentity());
    }

    String resolveTitle(EntityInstance entityInstance) {

        short professionID = entityInstance.getCareerHandle().getActiveProfessionID();

        return professionID != EngineSetting.REGISTRY_RESERVED_ID
                ? professionManager.getProfessionHandleFromProfessionID(professionID)
                        .getTitle(entityInstance.getGenderID())
                : DialogueSetting.DIALOGUE_TEXT_NONE;
    }

    // Settle \\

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
            float kept = (float) Math.pow(EngineSetting.HALF_DOUBLE, elapsed / moodHandle.getHalfLifeSeconds());

            dispositionHandle.setMoodLevel(moodID, rest + (dispositionHandle.getMoodLevel(moodID) - rest) * kept);
        }
    }

    private float resolveMoodRest(DispositionHandle dispositionHandle, short moodID) {

        float rest = 0f;

        for (int i = 0; i < dispositionHandle.getTraitCount(); i++)
            rest += traitManager.getTraitHandleFromTraitID(dispositionHandle.getTraitID(i))
                    .getMoodLeans().find(moodID, 0f);

        return Math.min(1f, rest);
    }

    // Keep \\

    void keep(
            DialogueExchangeInstance dialogueExchangeInstance,
            EntityInstance listenerEntityInstance,
            EntityInstance speakerEntityInstance) {
        dialogueExchangeInstance.keep(
                listenerEntityInstance.getConductHandle()
                .getAffinity(speakerEntityInstance.getConductHandle().getIdentity()),
                dialogueExchangeInstance.getProfile());
    }

    void restore(
            DialogueExchangeInstance dialogueExchangeInstance,
            EntityInstance listenerEntityInstance,
            EntityInstance speakerEntityInstance) {

        DispositionHandle dispositionHandle = listenerEntityInstance.getDispositionHandle();

        listenerEntityInstance.getConductHandle()
                .setAffinity(speakerEntityInstance.getConductHandle().getIdentity(),
                dialogueExchangeInstance.getKeptRegard());
        dispositionHandle.setMoodTime(progressionManager.getTime());

        for (short moodID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                moodID < dispositionHandle.getMoodIDCount(); moodID++)
            dispositionHandle.setMoodLevel(moodID, dialogueExchangeInstance.getKeptMoodLevel(moodID));
    }

    // Write \\

    void write(
            DialogueExchangeInstance dialogueExchangeInstance,
            EntityInstance listenerEntityInstance,
            EntityInstance speakerEntityInstance) {

        DialogueProfileStruct dialogueProfileStruct = dialogueExchangeInstance.getProfile();
        DispositionHandle dispositionHandle = listenerEntityInstance.getDispositionHandle();

        progressionManager
                .shiftAffinity(listenerEntityInstance, speakerEntityInstance,
                dialogueExchangeInstance.getAffinityShift());
        dispositionHandle.setMoodTime(progressionManager.getTime());

        for (short moodID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                moodID < dispositionHandle.getMoodIDCount(); moodID++)
            dispositionHandle.setMoodLevel(moodID, dialogueProfileStruct.getMoodLevel(moodID));
    }
}

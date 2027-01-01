package application.bootstrap.encounterpipeline.encountermanager;

import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.encounterpipeline.encounter.EncounterHandle;
import application.bootstrap.encounterpipeline.encounter.EncounterMeetingInstance;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class EncounterManager extends ManagerPackage {

    /*
     * Owns the encounter palette for the engine lifetime and every encounter going on. An encounter is data: who it may
     * come of, how likely, everything that must be so, what is said and answered, and what comes of it, asked through
     * FactManager and carried out through EffectManager, so a new one is a new file and nothing here knows any by name.
     * EncounterDrawBranch says whether a being is minded to any, by its identity and the day; EncounterMemoryBranch
     * what came up between whom before, kept in the world's saves; and EncounterMeetingBranch holds those going on,
     * through the talk they are answered in. The NPC pipeline walks a being to the player a meeting is with and hangs
     * what it says over its head. Encounter IDs are assigned in registration order, and what an encounter names
     * elsewhere is looked up in start(), once every registry has loaded.
     */

    // Palette
    private Object2IntOpenHashMap<String> encounterName2EncounterID;
    private ObjectArrayList<EncounterHandle> encounterID2EncounterHandle;

    // Branches
    private EncounterMeetingBranch encounterMeetingBranch;
    private EncounterMemoryBranch encounterMemoryBranch;
    private EncounterLinkBranch encounterLinkBranch;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.encounterName2EncounterID = RegistryUtility.createNameIndex();
        this.encounterID2EncounterHandle = RegistryUtility.createPalette();
        create(EncounterLoader.class);

        // Branches
        create(EncounterDrawBranch.class);
        this.encounterMeetingBranch = create(EncounterMeetingBranch.class);
        this.encounterMemoryBranch = create(EncounterMemoryBranch.class);
        this.encounterLinkBranch = create(EncounterLinkBranch.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    @Override
    protected void start() {
        encounterLinkBranch.link();
    }

    // Management \\

    short registerEncounterName(String encounterName) {
        return (short) RegistryUtility.registerID(
                encounterName2EncounterID, encounterID2EncounterHandle, encounterName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addEncounterHandle(EncounterHandle encounterHandle) {
        encounterID2EncounterHandle.set(encounterHandle.getEncounterID(), encounterHandle);
    }

    // Meet \\

    public boolean isMinded(
            int resident,
            EntityInstance beingEntityInstance,
            EntityInstance playerEntityInstance,
            float distance) {
        return encounterMeetingBranch.isMinded(resident, beingEntityInstance, playerEntityInstance, distance);
    }

    public boolean meet(
            int resident,
            EntityInstance beingEntityInstance,
            EntityInstance playerEntityInstance,
            float distance) {
        return encounterMeetingBranch.meet(resident, beingEntityInstance, playerEntityInstance, distance);
    }

    public EncounterMeetingInstance findMeeting(EntityInstance beingEntityInstance) {
        return encounterMeetingBranch.find(beingEntityInstance);
    }

    public boolean isMet(EntityInstance playerEntityInstance) {
        return encounterMeetingBranch.isMet(playerEntityInstance);
    }

    public boolean isApproaching(EncounterMeetingInstance encounterMeetingInstance) {
        return encounterMeetingInstance.isOpened()
                && getEncounterHandleFromEncounterID(encounterMeetingInstance.getOpenedEncounterID()).isApproaching();
    }

    public CharSequence speak(int resident, EncounterMeetingInstance encounterMeetingInstance) {
        return encounterMeetingBranch.speak(resident, encounterMeetingInstance);
    }

    public void part(int resident, EncounterMeetingInstance encounterMeetingInstance) {
        encounterMeetingBranch.part(resident, encounterMeetingInstance);
    }

    public void drop(EntityInstance beingEntityInstance) {
        encounterMeetingBranch.drop(beingEntityInstance);
    }

    // Talk \\

    public boolean openTalk(
            int resident,
            EntityInstance beingEntityInstance,
            EntityInstance playerEntityInstance,
            DialogueExchangeInstance dialogueExchangeInstance) {
        return encounterMeetingBranch.openTalk(
                resident, beingEntityInstance, playerEntityInstance, dialogueExchangeInstance);
    }

    public void brief(
            int resident,
            EntityInstance beingEntityInstance,
            EntityInstance playerEntityInstance,
            DialogueExchangeInstance dialogueExchangeInstance) {
        encounterMeetingBranch.brief(resident, beingEntityInstance, playerEntityInstance, dialogueExchangeInstance);
    }

    public boolean settle(
            int resident,
            EntityInstance beingEntityInstance,
            EntityInstance playerEntityInstance,
            DialogueExchangeInstance dialogueExchangeInstance) {
        return encounterMeetingBranch.settle(
                resident, beingEntityInstance, playerEntityInstance, dialogueExchangeInstance);
    }

    public void closeTalk(int resident, EntityInstance beingEntityInstance) {
        encounterMeetingBranch.closeTalk(resident, beingEntityInstance);
    }

    // Memory \\

    public double getDaysSince(EntityInstance beingEntityInstance, long playerIdentity, short encounterID) {
        return encounterMemoryBranch.getDaysSince(beingEntityInstance, playerIdentity, encounterID);
    }

    public int getAnswerReference(String reference) {
        return encounterMemoryBranch.getAnswerReference(reference);
    }

    public boolean isAnswered(WorldHandle worldHandle, long beingIdentity, long playerIdentity, int answerReference) {
        return encounterMemoryBranch.isAnswered(worldHandle, beingIdentity, playerIdentity, answerReference);
    }

    public int countAnswered(WorldHandle worldHandle, long playerIdentity, int answerReference) {
        return encounterMemoryBranch.countAnswered(worldHandle, playerIdentity, answerReference);
    }

    // Accessible \\

    public boolean hasEncounter(String encounterName) {
        return RegistryUtility.getHandle(encounterName2EncounterID, encounterID2EncounterHandle, encounterName)
                != null;
    }

    public short getEncounterIDFromEncounterName(String encounterName) {

        if (!hasEncounter(encounterName))
            throwException("No encounter is called \"" + encounterName + "\" — check the name against its file's path "
                    + "below the encounters folder");

        return (short) encounterName2EncounterID.getInt(encounterName);
    }

    public EncounterHandle getEncounterHandleFromEncounterID(short encounterID) {

        EncounterHandle encounterHandle = RegistryUtility.getHandle(encounterID2EncounterHandle, encounterID);

        if (encounterHandle == null)
            throwException("No handle registered for encounter ID: " + encounterID);

        return encounterHandle;
    }

    public int getEncounterIDCount() {
        return encounterID2EncounterHandle.size();
    }
}

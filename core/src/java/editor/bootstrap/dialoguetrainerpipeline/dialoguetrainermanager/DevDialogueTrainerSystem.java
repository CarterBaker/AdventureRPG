package editor.bootstrap.dialoguetrainerpipeline.dialoguetrainermanager;

import application.bootstrap.calendarpipeline.CalendarSetting;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.verdict.VerdictHandle;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.menueventsmanager.menus.dialogue.DialogueBranch;
import application.bootstrap.menupipeline.menumanager.MainMenuSystem;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.commandpipeline.commandmanager.DevTimeSystem;
import editor.bootstrap.dialoguetrainerpipeline.DialogueTrainerSetting;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.runtime.dev.DevContext;
import engine.root.SystemPackage;

public class DevDialogueTrainerSystem extends SystemPackage {

    /*
     * Carries out the Dialogue Trainer's talk in this Dev window. Play is taken by the Dev window worked in last: it
     * opens a trained talk on its talk board with anybody at all at peace near there, drawn by chance and put in a
     * situation drawn by chance too (NpcManager.beginSituation), with the player stood before them. With nobody near,
     * it takes the player to the nearest town at midday and waits for its people first, and at the main menu it closes
     * the menu, with no character loaded. While the talk lasts, every request the trainer holds is carried to the board
     * — tags typed into the line, a line said as composed or handed back, a verdict judged and the answer then let
     * stand or answered again, and Stop closing the board as leaving the talk would — and the board's own news is
     * carried back: a line said waiting to be asked about, and each answer given. The talk is over when the board
     * closes, by Stop or by the talk's own end.
     */

    // Internal
    private DialogueTrainerManager dialogueTrainerManager;
    private ActiveWindowManager activeWindowManager;
    private PlayerManager playerManager;
    private NpcManager npcManager;
    private DialogueManager dialogueManager;
    private DialogueBranch dialogueBranch;
    private SettlementManager settlementManager;
    private MainMenuSystem mainMenuSystem;
    private DevTimeSystem devTimeSystem;
    private ClockManager clockManager;

    // State
    private int shownAnswerRevision;
    private boolean travelling;
    private long arrivalEndNanos;

    // Internal \\

    @Override
    protected void get() {

        this.dialogueTrainerManager = get(DialogueTrainerManager.class);
        this.activeWindowManager = get(ActiveWindowManager.class);
        this.playerManager = get(PlayerManager.class);
        this.npcManager = get(NpcManager.class);
        this.dialogueManager = get(DialogueManager.class);
        this.dialogueBranch = get(DialogueBranch.class);
        this.settlementManager = get(SettlementManager.class);
        this.mainMenuSystem = get(MainMenuSystem.class);
        this.devTimeSystem = get(DevTimeSystem.class);
        this.clockManager = get(ClockManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        if (dialogueTrainerManager.isSessionWindow(windowInstance.getWindowID())) {
            carrySession();
            return;
        }

        if (!dialogueTrainerManager.isPlaying()
                && activeWindowManager.findRecent(DevContext.class, DevContext.class) == windowInstance
                && dialogueTrainerManager.takePlay())
            play(windowInstance);

        if (travelling)
            arrive(windowInstance);
    }

    private void carrySession() {

        boolean stopping = dialogueTrainerManager.takeStop();

        if (!stopping && dialogueBranch.isOpen() && dialogueBranch.isTrained()) {
            carryRequests();
            carryNews();
            return;
        }

        if (stopping)
            dialogueBranch.closeMenu();

        dialogueTrainerManager.endSession();
    }

    private void play(WindowInstance windowInstance) {

        EntityInstance entityInstance = playerManager.getPlayerForWindow(windowInstance.getWindowID());

        if (entityInstance == null) {
            dialogueTrainerManager.refusePlay(DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_NO_PLAYER);
            return;
        }

        if (playerManager.isMenuViewForWindow(windowInstance.getWindowID()))
            mainMenuSystem.closeMenu();

        int resident = npcManager.chooseResident(entityInstance);

        if (resident == EntitySetting.NPC_TABLE_SLOT_NONE)
            travel(windowInstance, entityInstance);
        else
            talk(windowInstance, resident);
    }

    private void travel(WindowInstance windowInstance, EntityInstance entityInstance) {

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        LayoutPlanStruct layoutPlanStruct = settlementManager.findNearestTown(
                entityInstance.getWorldHandle(), (long) WorldPositionUtility.resolveWorldX(worldPositionStruct),
                (long) WorldPositionUtility.resolveWorldZ(worldPositionStruct));

        if (layoutPlanStruct == null) {
            dialogueTrainerManager.refusePlay(DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_NO_ONE);
            return;
        }

        this.travelling = true;
        this.arrivalEndNanos = System.nanoTime() + DialogueTrainerSetting.DIALOGUE_TRAINER_ARRIVAL_NANOS;
        playerManager.teleportPlayerToColumn(
                windowInstance.getWindowID(), (long) layoutPlanStruct.getReferenceX(),
                (long) layoutPlanStruct.getReferenceZ());
        devTimeSystem.skipToTimeOfDay(clockManager.getClockHandle().getRawTimeOfDay() + CalendarSetting.CLOCK_NOON
                - clockManager.computeLocalTimeOfDay(
                        entityInstance.getWorldHandle(), worldPositionStruct.getChunkCoordinate()));
        dialogueTrainerManager.refusePlay(DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_TRAVELLING);
    }

    private void arrive(WindowInstance windowInstance) {

        int resident = npcManager.chooseResident(
                playerManager.getPlayerForWindow(windowInstance.getWindowID()));

        if (resident != EntitySetting.NPC_TABLE_SLOT_NONE) {
            this.travelling = false;
            talk(windowInstance, resident);
            return;
        }

        if (System.nanoTime() < arrivalEndNanos)
            return;

        this.travelling = false;
        dialogueTrainerManager.refusePlay(DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_NO_ONE);
    }

    private void talk(WindowInstance windowInstance, int resident) {

        playerManager.standPlayerBefore(
                windowInstance.getWindowID(), npcManager.getResidents().getEntityInstance(resident));

        if (!dialogueBranch.beginTrainedTalk(windowInstance, resident)) {
            dialogueTrainerManager.refusePlay(DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_BUSY);
            return;
        }

        this.shownAnswerRevision = dialogueBranch.getAnswerRevision();
        dialogueTrainerManager.beginSession(
                windowInstance.getWindowID(),
                dialogueBranch.getExchange().getTalkName(),
                npcManager.getResidents().getEntityInstance(resident).getDispositionHandle().getName(),
                dialogueManager.describeSituation(dialogueBranch.getExchange()));
    }

    private void carryRequests() {

        String typedText = dialogueTrainerManager.takeTypedText();

        if (typedText != null)
            dialogueBranch.typeText(typedText);

        String approvedLine = dialogueTrainerManager.takeApprovedLine();

        if (approvedLine != null)
            dialogueBranch.sayPending(approvedLine);

        if (dialogueTrainerManager.takeReturnedLine())
            dialogueBranch.returnPending();

        VerdictHandle verdictHandle = dialogueTrainerManager.takeVerdict();

        if (verdictHandle == null || !dialogueBranch.isAwaiting())
            return;

        dialogueTrainerManager.judge(dialogueBranch.getExchange(), verdictHandle);

        if (verdictHandle.isRejecting())
            dialogueBranch.answerAgain();
        else
            dialogueBranch.acceptAnswer();
    }

    private void carryNews() {

        if (dialogueBranch.isLinePending() && dialogueTrainerManager.getWaitingLine() == null)
            dialogueTrainerManager.receiveLine(dialogueBranch.getExchange().getHeard().toString());

        if (dialogueBranch.getAnswerRevision() == shownAnswerRevision)
            return;

        this.shownAnswerRevision = dialogueBranch.getAnswerRevision();

        if (dialogueBranch.isAwaiting())
            dialogueTrainerManager.receiveAnswer(dialogueBranch.getExchange());
    }
}

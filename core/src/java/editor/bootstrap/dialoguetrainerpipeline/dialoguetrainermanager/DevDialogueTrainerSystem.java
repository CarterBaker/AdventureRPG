package editor.bootstrap.dialoguetrainerpipeline.dialoguetrainermanager;

import application.bootstrap.dialoguepipeline.verdict.VerdictHandle;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.menueventsmanager.menus.dialogue.DialogueBranch;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.dialoguetrainerpipeline.DialogueTrainerSetting;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.runtime.dev.DevContext;
import engine.root.SystemPackage;

public class DevDialogueTrainerSystem extends SystemPackage {

    /*
     * Carries out the Dialogue Trainer's talk in this Dev window. Play is
     * taken by the Dev window worked in last: it opens a trained talk on its
     * talk board with the nearest being at peace, of whatever kind, wherever
     * it stands. While the talk lasts, every request the trainer holds is
     * carried to the board — tags typed into the line, a line said as
     * composed or handed back, a verdict judged and the answer then let
     * stand or answered again, and Stop closing the board as leaving the
     * talk would — and the board's own news is carried back: a line said
     * waiting to be asked about, and each answer given. The talk is over
     * when the board closes, by Stop or by the talk's own end.
     */

    // Internal
    private DialogueTrainerManager dialogueTrainerManager;
    private ActiveWindowManager activeWindowManager;
    private PlayerManager playerManager;
    private NpcManager npcManager;
    private DialogueBranch dialogueBranch;

    // State
    private int shownAnswerRevision;

    // Internal \\

    @Override
    protected void get() {

        this.dialogueTrainerManager = get(DialogueTrainerManager.class);
        this.activeWindowManager = get(ActiveWindowManager.class);
        this.playerManager = get(PlayerManager.class);
        this.npcManager = get(NpcManager.class);
        this.dialogueBranch = get(DialogueBranch.class);
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        if (activeWindowManager.findRecent(DevContext.class, DevContext.class) == windowInstance
                && dialogueTrainerManager.takePlay())
            play(windowInstance);

        if (!dialogueTrainerManager.isSessionWindow(windowInstance.getWindowID()))
            return;

        if (!dialogueBranch.isOpen() || !dialogueBranch.isTrained()) {
            dialogueTrainerManager.endSession();
            return;
        }

        if (dialogueTrainerManager.takeStop()) {
            dialogueBranch.closeMenu();
            dialogueTrainerManager.endSession();
            return;
        }

        carryRequests();
        carryNews();
    }

    private void play(WindowInstance windowInstance) {

        EntityInstance entityInstance = playerManager.getPlayerForWindow(windowInstance.getWindowID());

        if (entityInstance == null) {
            dialogueTrainerManager.refusePlay(DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_NO_PLAYER);
            return;
        }

        int resident = npcManager.findNearestResident(entityInstance);

        if (resident == EntitySetting.NPC_TABLE_SLOT_NONE) {
            dialogueTrainerManager.refusePlay(DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_NO_ONE);
            return;
        }

        dialogueBranch.closeMenu();

        if (!dialogueBranch.beginTrainedTalk(windowInstance, resident)) {
            dialogueTrainerManager.refusePlay(DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_BUSY);
            return;
        }

        this.shownAnswerRevision = dialogueBranch.getAnswerRevision();
        dialogueTrainerManager.beginSession(
                windowInstance.getWindowID(),
                dialogueBranch.getExchange().getTalkName(),
                npcManager.getResidents().getEntityInstance(resident).getDispositionHandle().getName());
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

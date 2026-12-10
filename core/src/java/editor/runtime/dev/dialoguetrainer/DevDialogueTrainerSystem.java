package editor.runtime.dev.dialoguetrainer;

import application.bootstrap.dialoguepipeline.verdict.VerdictHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.runtime.menueventsmanager.menus.dialogue.DialogueBranch;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainermanager.DialogueTrainerManager;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.runtime.EditorSetting;
import editor.runtime.dev.DevContext;
import engine.root.EngineSetting;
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

    // State — the board's answers already handed to the trainer
    private int shownAnswerRevision;

    // Base \\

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

        WindowInstance window = context.getWindow();

        if (activeWindowManager.findRecent(DevContext.class, DevContext.class) == window
                && dialogueTrainerManager.takePlay())
            play(window);

        if (!dialogueTrainerManager.isSessionWindow(window.getWindowID()))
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

    // A trained talk opened with the nearest being at peace, any talk this window held first left behind
    private void play(WindowInstance window) {

        EntityInstance player = playerManager.getPlayerForWindow(window.getWindowID());

        if (player == null) {
            dialogueTrainerManager.refusePlay(EditorSetting.DIALOGUE_TRAINER_STATUS_NO_PLAYER);
            return;
        }

        int resident = npcManager.findNearestResident(player);

        if (resident == NpcTableStruct.NONE) {
            dialogueTrainerManager.refusePlay(EditorSetting.DIALOGUE_TRAINER_STATUS_NO_ONE);
            return;
        }

        dialogueBranch.closeMenu();

        if (!dialogueBranch.beginTrainedTalk(window, resident)) {
            dialogueTrainerManager.refusePlay(EditorSetting.DIALOGUE_TRAINER_STATUS_BUSY);
            return;
        }

        this.shownAnswerRevision = dialogueBranch.getAnswerRevision();
        dialogueTrainerManager.beginSession(
                window.getWindowID(),
                dialogueBranch.getExchange().getTalkName(),
                npcManager.getResidents().getEntityInstance(resident).getDispositionHandle().getName());
    }

    // What the trainer asked of the board
    private void carryRequests() {

        String typedText = dialogueTrainerManager.takeTypedText();

        if (typedText != null)
            dialogueBranch.typeText(typedText);

        String approvedLine = dialogueTrainerManager.takeApprovedLine();

        if (approvedLine != null)
            dialogueBranch.sayPending(approvedLine);

        if (dialogueTrainerManager.takeReturnedLine())
            dialogueBranch.returnPending();

        VerdictHandle verdict = dialogueTrainerManager.takeVerdict();

        if (verdict == null || !dialogueBranch.isAwaiting())
            return;

        dialogueTrainerManager.judge(dialogueBranch.getExchange(), verdict);

        if (verdict.isRejecting())
            dialogueBranch.answerAgain();
        else
            dialogueBranch.acceptAnswer();
    }

    // What the board did: a line said waits to be asked about, and an answer given waits for its verdict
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

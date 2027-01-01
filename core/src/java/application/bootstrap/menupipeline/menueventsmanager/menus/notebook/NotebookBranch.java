package application.bootstrap.menupipeline.menueventsmanager.menus.notebook;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.entitypipeline.progression.DispositionHandle;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.questpipeline.quest.QuestRecordStruct;
import application.bootstrap.questpipeline.questmanager.QuestManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;
import engine.settings.KeyBindings;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NotebookBranch extends BranchPackage {

    /*
     * Handles the player's notebook, opened and closed by its own binding while the player is in play. It lays out
     * everything the player was asked for, what was written last at the top and whatever is over and done with below:
     * who asked, by name once they gave it and by their profession until then, and how long ago, then what they said in
     * their own words, broken into the lines of the page, and under whatever has come further, how far. It names no
     * place and marks no map; the words are all there is.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private PlayerManager playerManager;
    private ClockManager clockManager;
    private QuestManager questManager;

    // Session
    private MenuInstance notebookMenuInstance;

    // Scratch
    private StringBuilder stringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.stringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        // Internal
        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.playerManager = get(PlayerManager.class);
        this.clockManager = get(ClockManager.class);
        this.questManager = get(QuestManager.class);
    }

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();
        boolean pressed = inputManager.bindingClicked(KeyBindings.NOTEBOOK, windowInstance);

        if (notebookMenuInstance != null) {

            if (pressed || inputManager.bindingClicked(KeyBindings.PAUSE, windowInstance))
                closeMenu();
        }
        else if (pressed && playerManager.isPlayingForWindow(windowInstance.getWindowID()))
            openMenu(windowInstance);
    }

    // Open / Close \\

    private void openMenu(WindowInstance windowInstance) {

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(windowInstance.getWindowID());
        ObjectArrayList<QuestRecordStruct> records =
                questManager.resolveNotebook(playerEntityInstance).getRecords();
        DispositionHandle dispositionHandle = playerEntityInstance.getDispositionHandle();

        this.notebookMenuInstance = menuManager.openMenu(MenuSetting.MENU_NOTEBOOK, windowInstance);

        if (records.isEmpty()) {
            menuManager.inject(
                    notebookMenuInstance, MenuSetting.ENTRY_NOTEBOOK_LIST, MenuSetting.MENU_NOTEBOOK_EMPTY);
            return;
        }

        populateRecords(records, dispositionHandle, false);
        populateRecords(records, dispositionHandle, true);
    }

    public void closeMenu() {
        this.notebookMenuInstance = menuManager.closeMenu(notebookMenuInstance);
    }

    // Records \\

    private void populateRecords(
            ObjectArrayList<QuestRecordStruct> records,
            DispositionHandle dispositionHandle,
            boolean closed) {
        for (int i = records.size() - 1; i >= 0; i--)
            if (records.get(i).getState().isClosed() == closed)
                populateRecord(records.get(i), dispositionHandle, closed);
    }

    private void populateRecord(
            QuestRecordStruct questRecordStruct,
            DispositionHandle dispositionHandle,
            boolean closed) {

        injectLine(MenuSetting.MENU_NOTEBOOK_ASKER, describeAsker(questRecordStruct, dispositionHandle));

        String said = questRecordStruct.getSaid();
        int start = 0;

        while (!closed && start < said.length()) {

            int end = findBreak(said, start);

            injectLine(MenuSetting.MENU_NOTEBOOK_LINE, said.substring(start, end));
            start = end < said.length() && said.charAt(end) == ' ' ? end + 1 : end;
        }

        switch (questRecordStruct.getState()) {
            case MET -> injectLine(MenuSetting.MENU_NOTEBOOK_OUTCOME, MenuSetting.NOTEBOOK_TEXT_MET);
            case DONE -> injectLine(MenuSetting.MENU_NOTEBOOK_OUTCOME, describeDone(questRecordStruct));
            case LATE -> injectLine(MenuSetting.MENU_NOTEBOOK_OUTCOME, MenuSetting.NOTEBOOK_TEXT_LATE);
            case OPEN -> {
            }
        }
    }

    private int findBreak(String said, int start) {

        int end = start + MenuSetting.NOTEBOOK_LINE_LENGTH;

        if (end >= said.length())
            return said.length();

        int space = said.lastIndexOf(' ', end);

        return space > start ? space : end;
    }

    private String describeAsker(QuestRecordStruct questRecordStruct, DispositionHandle dispositionHandle) {

        long days = (long) (Math.floor(clockManager.getCalendarDay()) - Math.floor(questRecordStruct.getSaidDay()));

        stringBuilder.setLength(0);
        stringBuilder
                .append(dispositionHandle.knowsName(questRecordStruct.getAskerIdentity())
                        ? questRecordStruct.getAskerName()
                        : questRecordStruct.getAskerTitle())
                .append(MenuSetting.NOTEBOOK_SEPARATOR);

        if (days <= 0)
            stringBuilder.append(MenuSetting.NOTEBOOK_TEXT_TODAY);
        else if (days == 1)
            stringBuilder.append(MenuSetting.NOTEBOOK_TEXT_YESTERDAY);
        else
            stringBuilder.append(days).append(MenuSetting.NOTEBOOK_TEXT_DAYS_AGO);

        return stringBuilder.toString();
    }

    private String describeDone(QuestRecordStruct questRecordStruct) {

        stringBuilder.setLength(0);
        DialogueTextUtility.appendCapitalised(stringBuilder, questRecordStruct.getCalled().isEmpty()
                ? questRecordStruct.getSubjectName()
                : questRecordStruct.getCalled());
        stringBuilder.append(MenuSetting.NOTEBOOK_TEXT_DONE);

        return stringBuilder.toString();
    }

    private void injectLine(String template, String text) {
        menuManager.inject(
                notebookMenuInstance, MenuSetting.ENTRY_NOTEBOOK_LIST, template, line -> line.setFontText(text));
    }
}

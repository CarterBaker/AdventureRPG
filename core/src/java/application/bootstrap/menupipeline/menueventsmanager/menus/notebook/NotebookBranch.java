package application.bootstrap.menupipeline.menueventsmanager.menus.notebook;

import application.bootstrap.bookpipeline.book.BookInstance;
import application.bootstrap.bookpipeline.bookmanager.BookManager;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.DispositionHandle;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.questpipeline.quest.QuestRecordStruct;
import application.bootstrap.questpipeline.questmanager.QuestManager;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NotebookBranch extends BranchPackage {

    /*
     * Handles what stands in a journal. takeUp() opens the one the player carries, once whatever it was lately asked
     * for is written in it, and does nothing when there is none. writeOut() makes the book BookBranch then opens: a
     * page for every time somebody asked for something, the last at the front, headed by who it was, by name once they
     * gave it and by their profession until then, and how long ago, then what they said in their own words, and how
     * far it has come. It names no place and marks no map; the words are all there is.
     */

    // Internal
    private BookManager bookManager;
    private ClockManager clockManager;
    private QuestManager questManager;

    // State
    private boolean written;

    // Scratch
    private StringBuilder stringBuilder;
    private ObjectArrayList<QuestRecordStruct> recordScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.stringBuilder = new StringBuilder();
        this.recordScratch = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.bookManager = get(BookManager.class);
        this.clockManager = get(ClockManager.class);
        this.questManager = get(QuestManager.class);
    }

    // Open \\

    public void takeUp(EntityInstance playerEntityInstance) {

        ItemInstance journalItemInstance = questManager.findJournal(playerEntityInstance);

        if (journalItemInstance == null)
            return;

        this.written = questManager.writeDown(playerEntityInstance, journalItemInstance);
        bookManager.open(playerEntityInstance.getConductHandle().getIdentity(), journalItemInstance);
    }

    public boolean takeWritten() {

        boolean taken = written;

        this.written = false;

        return taken;
    }

    // Write \\

    public BookInstance writeOut(EntityInstance playerEntityInstance, long journalIdentity) {

        ObjectArrayList<QuestRecordStruct> records =
                questManager.resolveNotebook(playerEntityInstance).getRecords();

        recordScratch.clear();

        for (int i = records.size() - 1; i >= 0; i--)
            if (records.get(i).isWrittenDown() && records.get(i).getJournalIdentity() == journalIdentity)
                recordScratch.add(records.get(i));

        String[] titles = new String[recordScratch.size()];
        String[] texts = new String[recordScratch.size()];

        for (int i = 0; i < titles.length; i++) {
            titles[i] = describeAsker(recordScratch.get(i), playerEntityInstance.getDispositionHandle());
            texts[i] = describeRecord(recordScratch.get(i), titles[i]);
        }

        recordScratch.clear();

        return bookManager.createWrittenBook(
                MenuSetting.NOTEBOOK_TITLE, titles.length == 0 ? MenuSetting.NOTEBOOK_TEXT_EMPTY : "", titles, texts);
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

    private String describeRecord(QuestRecordStruct questRecordStruct, String title) {

        String told = String.format(MenuSetting.NOTEBOOK_HEADING_FORMAT, title, questRecordStruct.getSaid());

        return switch (questRecordStruct.getState()) {
            case OPEN -> told;
            case MET -> told + describeOutcome(MenuSetting.NOTEBOOK_TEXT_MET);
            case DONE -> told + describeOutcome(describeDone(questRecordStruct));
            case LATE -> told + describeOutcome(MenuSetting.NOTEBOOK_TEXT_LATE);
        };
    }

    private String describeOutcome(String outcome) {
        return String.format(MenuSetting.NOTEBOOK_OUTCOME_FORMAT, outcome);
    }

    private String describeDone(QuestRecordStruct questRecordStruct) {

        stringBuilder.setLength(0);
        DialogueTextUtility.appendCapitalised(stringBuilder, questRecordStruct.getCalled().isEmpty()
                ? questRecordStruct.getSubjectName()
                : questRecordStruct.getCalled());
        stringBuilder.append(MenuSetting.NOTEBOOK_TEXT_DONE);

        return stringBuilder.toString();
    }
}

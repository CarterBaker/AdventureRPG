package application.bootstrap.questpipeline.quest;

import application.bootstrap.questpipeline.QuestSetting;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NotebookInstance extends InstancePackage {

    /*
     * One player's notebook: everything it was asked for, in the order it was written down, what is done and what came
     * too late among it. Only so many of the closed ones are kept, the oldest torn out first. takeWritten() hands out
     * once that something new was written, so the player can be told where to find it.
     */

    // Records
    private ObjectArrayList<QuestRecordStruct> records;

    // Written
    private boolean written;

    // Internal \\

    @Override
    protected void create() {

        // Records
        this.records = new ObjectArrayList<>();
    }

    // Management \\

    public void write(QuestRecordStruct questRecordStruct) {

        records.add(questRecordStruct);
        this.written = true;
    }

    public void restore(QuestRecordStruct questRecordStruct) {
        records.add(questRecordStruct);
    }

    public void clear() {

        records.clear();
        this.written = false;
    }

    public void close(QuestRecordStruct questRecordStruct, QuestState state) {

        questRecordStruct.setState(state);
        trim();
    }

    private void trim() {

        int closed = 0;

        for (int i = records.size() - 1; i >= 0; i--)
            if (records.get(i).getState().isClosed() && ++closed > QuestSetting.QUEST_CLOSED_MAX)
                records.remove(i);
    }

    public boolean takeWritten() {

        boolean taken = written;

        this.written = false;

        return taken;
    }

    // Accessible \\

    public boolean holds(long key) {

        for (int i = 0; i < records.size(); i++)
            if (records.get(i).getKey() == key)
                return true;

        return false;
    }

    public ObjectArrayList<QuestRecordStruct> getRecords() {
        return records;
    }
}

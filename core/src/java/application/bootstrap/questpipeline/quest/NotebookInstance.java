package application.bootstrap.questpipeline.quest;

import application.bootstrap.questpipeline.QuestSetting;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NotebookInstance extends InstancePackage {

    /*
     * Everything one player was ever asked for, in the order it was asked, what is done and what came too late among
     * it: what the player would know if it forgot nothing, and what people go by. Only what was written into a journal
     * can be read again, and each record names the one it stands in. Only so many of the closed ones are kept, the
     * oldest dropped first. takeHeard() hands out once that something new was asked, so the player can be told to write
     * it down.
     */

    // Records
    private ObjectArrayList<QuestRecordStruct> records;

    // Heard
    private boolean heard;

    // Internal \\

    @Override
    protected void create() {

        // Records
        this.records = new ObjectArrayList<>();
    }

    // Management \\

    public void write(QuestRecordStruct questRecordStruct) {

        records.add(questRecordStruct);
        this.heard = true;
    }

    public void restore(QuestRecordStruct questRecordStruct) {
        records.add(questRecordStruct);
    }

    public void clear() {

        records.clear();
        this.heard = false;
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

    public boolean takeHeard() {

        boolean taken = heard;

        this.heard = false;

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

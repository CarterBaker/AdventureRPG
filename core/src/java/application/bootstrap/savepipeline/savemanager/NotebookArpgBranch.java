package application.bootstrap.savepipeline.savemanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.questpipeline.QuestSetting;
import application.bootstrap.questpipeline.needmanager.NeedManager;
import application.bootstrap.questpipeline.quest.NotebookInstance;
import application.bootstrap.questpipeline.quest.QuestRecordStruct;
import application.bootstrap.questpipeline.quest.QuestState;
import application.bootstrap.questpipeline.questmanager.QuestManager;
import application.bootstrap.savepipeline.SaveSetting;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NotebookArpgBranch extends BranchPackage {

    /*
     * Turns a player's notebook into ARPG and back, for the save and the restore of a character. Every record goes in
     * whole: who asked and where it lives, what it wants, whom it is about and where that one was last known to be, the
     * pay, the days it was written and will be too late, the words it was told in, how far it has come, and the journal
     * it was written in. A record whose need no longer exists is left out.
     */

    // Internal
    private NeedManager needManager;
    private QuestManager questManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.needManager = get(NeedManager.class);
        this.questManager = get(QuestManager.class);
    }

    // Build \\

    ArpgArrayStruct build(EntityInstance playerEntityInstance) {

        ArpgArrayStruct notebookArpg = new ArpgArrayStruct();
        ObjectArrayList<QuestRecordStruct> records =
                questManager.resolveNotebook(playerEntityInstance).getRecords();

        for (int i = 0; i < records.size(); i++)
            notebookArpg.add(buildRecord(records.get(i)));

        return notebookArpg;
    }

    private ArpgObjectStruct buildRecord(QuestRecordStruct questRecordStruct) {

        ArpgObjectStruct recordArpg = new ArpgObjectStruct();

        recordArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_NEED, questRecordStruct.getNeedName());
        recordArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_KEY, questRecordStruct.getKey());
        recordArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_WORLD, questRecordStruct.getWorldName());
        recordArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_STATE, questRecordStruct.getState().name());
        recordArpg.add(SaveSetting.NOTEBOOK_ARPG_KEY_ASKER, buildAsker(questRecordStruct));
        recordArpg.add(SaveSetting.NOTEBOOK_ARPG_KEY_SUBJECT, buildPerson(
                questRecordStruct.getSubjectIdentity(), questRecordStruct.getSubjectHome(),
                questRecordStruct.getSubjectName(), questRecordStruct.getSubjectX(),
                questRecordStruct.getSubjectZ()));
        recordArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_CALLED, questRecordStruct.getCalled());
        recordArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_ITEM, questRecordStruct.getItemName());
        recordArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_FURNISHING, questRecordStruct.getFurnishingName());
        recordArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_PAY, questRecordStruct.getPay());
        recordArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_SAID, questRecordStruct.getSaid());
        recordArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_SAID_DAY, questRecordStruct.getSaidDay());

        if (questRecordStruct.getDueDay() < QuestSetting.QUEST_DAY_NEVER)
            recordArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_DUE_DAY, questRecordStruct.getDueDay());

        recordArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_JOURNAL, questRecordStruct.getJournalIdentity());

        return recordArpg;
    }

    private ArpgObjectStruct buildAsker(QuestRecordStruct questRecordStruct) {

        ArpgObjectStruct askerArpg = buildPerson(
                questRecordStruct.getAskerIdentity(), questRecordStruct.getAskerHome(),
                questRecordStruct.getAskerName(), questRecordStruct.getAskerX(), questRecordStruct.getAskerZ());

        askerArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_TITLE, questRecordStruct.getAskerTitle());

        return askerArpg;
    }

    private ArpgObjectStruct buildPerson(long identity, long home, String name, double x, double z) {

        ArpgObjectStruct personArpg = new ArpgObjectStruct();

        personArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_IDENTITY, identity);
        personArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_HOME, home);
        personArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_NAME, name);
        personArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_X, x);
        personArpg.addProperty(SaveSetting.NOTEBOOK_ARPG_KEY_Z, z);

        return personArpg;
    }

    // Restore \\

    void restore(ArpgObjectStruct playerArpg, EntityInstance playerEntityInstance) {

        NotebookInstance notebookInstance = questManager.resolveNotebook(playerEntityInstance);

        notebookInstance.clear();

        ArpgArrayStruct notebookArpg = playerArpg.getAsArray(SaveSetting.PLAYER_SAVE_KEY_NOTEBOOK);

        for (int i = 0; i < notebookArpg.size(); i++) {

            ArpgObjectStruct recordArpg = notebookArpg.get(i).getAsObject();

            if (needManager.hasNeed(ArpgUtility.validateString(recordArpg, SaveSetting.NOTEBOOK_ARPG_KEY_NEED)))
                notebookInstance.restore(restoreRecord(recordArpg));
        }
    }

    private QuestRecordStruct restoreRecord(ArpgObjectStruct recordArpg) {

        QuestRecordStruct questRecordStruct = new QuestRecordStruct(
                ArpgUtility.validateString(recordArpg, SaveSetting.NOTEBOOK_ARPG_KEY_NEED),
                recordArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_KEY).getAsLong(),
                ArpgUtility.validateString(recordArpg, SaveSetting.NOTEBOOK_ARPG_KEY_WORLD));
        ArpgObjectStruct askerArpg = ArpgUtility.validateObject(recordArpg, SaveSetting.NOTEBOOK_ARPG_KEY_ASKER);
        ArpgObjectStruct subjectArpg = ArpgUtility.validateObject(recordArpg, SaveSetting.NOTEBOOK_ARPG_KEY_SUBJECT);

        questRecordStruct.ask(
                askerArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_IDENTITY).getAsLong(),
                askerArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_HOME).getAsLong(),
                askerArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_NAME).getAsString(),
                askerArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_TITLE).getAsString(),
                askerArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_X).getAsDouble(),
                askerArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_Z).getAsDouble());
        questRecordStruct.want(
                recordArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_CALLED).getAsString(),
                recordArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_ITEM).getAsString(),
                recordArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_FURNISHING).getAsString());
        questRecordStruct.concern(
                subjectArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_IDENTITY).getAsLong(),
                subjectArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_HOME).getAsLong(),
                subjectArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_NAME).getAsString());
        questRecordStruct.locate(
                subjectArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_X).getAsDouble(),
                subjectArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_Z).getAsDouble());
        questRecordStruct.promise(
                ArpgUtility.validateInt(recordArpg, SaveSetting.NOTEBOOK_ARPG_KEY_PAY),
                recordArpg.has(SaveSetting.NOTEBOOK_ARPG_KEY_DUE_DAY)
                        ? recordArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_DUE_DAY).getAsDouble()
                        : QuestSetting.QUEST_DAY_NEVER);
        questRecordStruct.write(
                recordArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_SAID).getAsString(),
                recordArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_SAID_DAY).getAsDouble());
        questRecordStruct.setState(ArpgUtility.toEnum(
                recordArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_STATE).getAsString(), QuestState.class));
        questRecordStruct.enter(recordArpg.get(SaveSetting.NOTEBOOK_ARPG_KEY_JOURNAL).getAsLong());

        return questRecordStruct;
    }
}

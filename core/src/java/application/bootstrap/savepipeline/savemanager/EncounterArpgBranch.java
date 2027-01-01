package application.bootstrap.savepipeline.savemanager;

import application.bootstrap.encounterpipeline.encounter.EncounterRecordStruct;
import application.bootstrap.savepipeline.SaveSetting;
import application.bootstrap.savepipeline.worldmemory.WorldMemoryInstance;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class EncounterArpgBranch extends BranchPackage {

    /*
     * Encounters as a world's saves hold them, for WorldMemoryBranch: which one it was, between whom, on what day, and
     * what the player answered. An entry that cannot be read is passed over.
     */

    // Read \\

    void read(ArpgArrayStruct encountersArpg, WorldMemoryInstance worldMemoryInstance) {
        for (int i = 0; i < encountersArpg.size(); i++) {

            if (!encountersArpg.get(i).isObject())
                continue;

            ArpgObjectStruct entryArpg = encountersArpg.get(i).getAsObject();

            if (ArpgUtility.hasString(entryArpg, SaveSetting.ENCOUNTER_RECORD_KEY_ENCOUNTER)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.ENCOUNTER_RECORD_KEY_BEING)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.ENCOUNTER_RECORD_KEY_PLAYER)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.ENCOUNTER_RECORD_KEY_DAY)
                    && ArpgUtility.hasString(entryArpg, SaveSetting.ENCOUNTER_RECORD_KEY_ANSWER))
                worldMemoryInstance.getEncounters().add(new EncounterRecordStruct(
                        entryArpg.get(SaveSetting.ENCOUNTER_RECORD_KEY_ENCOUNTER).getAsString(),
                        entryArpg.get(SaveSetting.ENCOUNTER_RECORD_KEY_BEING).getAsLong(),
                        entryArpg.get(SaveSetting.ENCOUNTER_RECORD_KEY_PLAYER).getAsLong(),
                        entryArpg.get(SaveSetting.ENCOUNTER_RECORD_KEY_DAY).getAsDouble(),
                        entryArpg.get(SaveSetting.ENCOUNTER_RECORD_KEY_ANSWER).getAsString()));
        }
    }

    // Write \\

    ArpgArrayStruct build(WorldMemoryInstance worldMemoryInstance) {

        ArpgArrayStruct encountersArpg = new ArpgArrayStruct();
        ObjectArrayList<EncounterRecordStruct> encounters = worldMemoryInstance.getEncounters();

        for (int i = 0; i < encounters.size(); i++) {

            EncounterRecordStruct encounterRecordStruct = encounters.get(i);
            ArpgObjectStruct entryArpg = new ArpgObjectStruct();

            entryArpg.addProperty(
                    SaveSetting.ENCOUNTER_RECORD_KEY_ENCOUNTER, encounterRecordStruct.getEncounterName());
            entryArpg.addProperty(SaveSetting.ENCOUNTER_RECORD_KEY_BEING, encounterRecordStruct.getBeingIdentity());
            entryArpg.addProperty(SaveSetting.ENCOUNTER_RECORD_KEY_PLAYER, encounterRecordStruct.getPlayerIdentity());
            entryArpg.addProperty(SaveSetting.ENCOUNTER_RECORD_KEY_DAY, encounterRecordStruct.getDay());
            entryArpg.addProperty(SaveSetting.ENCOUNTER_RECORD_KEY_ANSWER, encounterRecordStruct.getAnswerName());
            encountersArpg.add(entryArpg);
        }

        return encountersArpg;
    }
}

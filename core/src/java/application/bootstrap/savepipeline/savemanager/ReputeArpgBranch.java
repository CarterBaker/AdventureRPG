package application.bootstrap.savepipeline.savemanager;

import application.bootstrap.reputepipeline.repute.BountyRecordStruct;
import application.bootstrap.reputepipeline.repute.RenownRecordStruct;
import application.bootstrap.savepipeline.SaveSetting;
import application.bootstrap.savepipeline.worldmemory.WorldMemoryInstance;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ReputeArpgBranch extends BranchPackage {

    /*
     * Repute as a world's saves hold it, for WorldMemoryBranch: what is told of every player and where it began, and
     * the reward every one of them is still owed for the outlaws it felled. An entry that cannot be read is passed
     * over.
     */

    // Read \\

    void readRenowns(ArpgArrayStruct renownsArpg, WorldMemoryInstance worldMemoryInstance) {
        for (int i = 0; i < renownsArpg.size(); i++) {

            if (!renownsArpg.get(i).isObject())
                continue;

            ArpgObjectStruct entryArpg = renownsArpg.get(i).getAsObject();

            if (ArpgUtility.hasNumber(entryArpg, SaveSetting.REPUTE_KEY_PLAYER)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.REPUTE_KEY_X)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.REPUTE_KEY_Z)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.REPUTE_KEY_DAY)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.REPUTE_KEY_RENOWN))
                worldMemoryInstance.getRenowns().add(new RenownRecordStruct(
                        entryArpg.get(SaveSetting.REPUTE_KEY_PLAYER).getAsLong(),
                        entryArpg.get(SaveSetting.REPUTE_KEY_X).getAsDouble(),
                        entryArpg.get(SaveSetting.REPUTE_KEY_Z).getAsDouble(),
                        entryArpg.get(SaveSetting.REPUTE_KEY_DAY).getAsDouble(),
                        entryArpg.get(SaveSetting.REPUTE_KEY_RENOWN).getAsFloat()));
        }
    }

    void readBounties(ArpgArrayStruct bountiesArpg, WorldMemoryInstance worldMemoryInstance) {
        for (int i = 0; i < bountiesArpg.size(); i++) {

            if (!bountiesArpg.get(i).isObject())
                continue;

            ArpgObjectStruct entryArpg = bountiesArpg.get(i).getAsObject();

            if (ArpgUtility.hasNumber(entryArpg, SaveSetting.REPUTE_KEY_PLAYER)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.REPUTE_KEY_OUTLAW)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.REPUTE_KEY_SILVER))
                worldMemoryInstance.getBounties().add(new BountyRecordStruct(
                        entryArpg.get(SaveSetting.REPUTE_KEY_PLAYER).getAsLong(),
                        entryArpg.get(SaveSetting.REPUTE_KEY_OUTLAW).getAsLong(),
                        entryArpg.get(SaveSetting.REPUTE_KEY_SILVER).getAsInt()));
        }
    }

    // Write \\

    ArpgArrayStruct buildRenowns(WorldMemoryInstance worldMemoryInstance) {

        ArpgArrayStruct renownsArpg = new ArpgArrayStruct();
        ObjectArrayList<RenownRecordStruct> renowns = worldMemoryInstance.getRenowns();

        for (int i = 0; i < renowns.size(); i++) {

            RenownRecordStruct renownRecordStruct = renowns.get(i);
            ArpgObjectStruct entryArpg = new ArpgObjectStruct();

            entryArpg.addProperty(SaveSetting.REPUTE_KEY_PLAYER, renownRecordStruct.getPlayerIdentity());
            entryArpg.addProperty(SaveSetting.REPUTE_KEY_X, renownRecordStruct.getWorldX());
            entryArpg.addProperty(SaveSetting.REPUTE_KEY_Z, renownRecordStruct.getWorldZ());
            entryArpg.addProperty(SaveSetting.REPUTE_KEY_DAY, renownRecordStruct.getDay());
            entryArpg.addProperty(SaveSetting.REPUTE_KEY_RENOWN, renownRecordStruct.getRenown());
            renownsArpg.add(entryArpg);
        }

        return renownsArpg;
    }

    ArpgArrayStruct buildBounties(WorldMemoryInstance worldMemoryInstance) {

        ArpgArrayStruct bountiesArpg = new ArpgArrayStruct();
        ObjectArrayList<BountyRecordStruct> bounties = worldMemoryInstance.getBounties();

        for (int i = 0; i < bounties.size(); i++) {

            BountyRecordStruct bountyRecordStruct = bounties.get(i);
            ArpgObjectStruct entryArpg = new ArpgObjectStruct();

            entryArpg.addProperty(SaveSetting.REPUTE_KEY_PLAYER, bountyRecordStruct.getPlayerIdentity());
            entryArpg.addProperty(SaveSetting.REPUTE_KEY_OUTLAW, bountyRecordStruct.getOutlawIdentity());
            entryArpg.addProperty(SaveSetting.REPUTE_KEY_SILVER, bountyRecordStruct.getSilver());
            bountiesArpg.add(entryArpg);
        }

        return bountiesArpg;
    }
}

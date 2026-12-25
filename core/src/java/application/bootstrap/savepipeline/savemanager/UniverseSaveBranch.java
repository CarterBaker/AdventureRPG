package application.bootstrap.savepipeline.savemanager;

import java.io.File;

import application.bootstrap.savepipeline.SaveSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class UniverseSaveBranch extends BranchPackage {

    /*
     * Keeps what the whole universe shares in one file beside the planets' own
     * saves: the moment of real time its clock counts from, which every date
     * on every planet is worked out from. A universe never saved, or whose
     * file cannot be read, has none yet.
     */

    // Internal
    private File file;

    // Internal \\

    @Override
    protected void create() {
        this.file = ArpgUtility.resolveFile(
                new File(internal.path, EngineSetting.SAVE_DIRECTORY), EngineSetting.UNIVERSE_SAVE_FILE);
    }

    // Read \\

    long readEpoch() {

        ArpgObjectStruct universeArpg = file.isFile() ? ArpgUtility.tryLoadObject(file) : null;

        if (universeArpg == null || !ArpgUtility.hasNumber(universeArpg, SaveSetting.UNIVERSE_SAVE_KEY_EPOCH))
            return SaveSetting.EPOCH_NONE;

        return universeArpg.get(SaveSetting.UNIVERSE_SAVE_KEY_EPOCH).getAsLong();
    }

    // Write \\

    boolean writeEpoch(long epoch) {

        ArpgObjectStruct universeArpg = new ArpgObjectStruct();

        universeArpg.addProperty(SaveSetting.UNIVERSE_SAVE_KEY_EPOCH, epoch);
        file.getParentFile().mkdirs();

        return ArpgUtility.tryWriteObject(file, universeArpg);
    }
}

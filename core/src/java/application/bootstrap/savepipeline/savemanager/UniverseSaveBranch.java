package application.bootstrap.savepipeline.savemanager;

import java.io.File;

import application.bootstrap.savepipeline.SaveSetting;
import application.bootstrap.universepipeline.universemanager.UniverseManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class UniverseSaveBranch extends BranchPackage {

    /*
     * Keeps what the whole universe shares in one file beside the planets' own
     * saves: the moment of real time its clock counts from, which every date
     * on every planet is worked out from, and the seeds the universe had. A
     * universe never saved, or whose file cannot be read, has none yet. Saves
     * made in a universe of other seeds are refused, since what players did
     * there would be laid over ground and people that are not the same; a seed
     * the file does not name is 0.
     */

    // Internal
    private UniverseManager universeManager;
    private File file;

    // Internal \\

    @Override
    protected void create() {
        this.file = ArpgUtility.resolveFile(
                new File(internal.path, EngineSetting.SAVE_DIRECTORY), EngineSetting.UNIVERSE_SAVE_FILE);
    }

    @Override
    protected void get() {
        this.universeManager = get(UniverseManager.class);
    }

    // Read \\

    long readEpoch() {

        ArpgObjectStruct universeArpg = file.isFile() ? ArpgUtility.tryLoadObject(file) : null;

        if (universeArpg == null || !ArpgUtility.hasNumber(universeArpg, SaveSetting.UNIVERSE_SAVE_KEY_EPOCH))
            return SaveSetting.EPOCH_NONE;

        requireSeed(universeArpg, SaveSetting.UNIVERSE_SAVE_KEY_SEED, universeManager.getSeed());
        requireSeed(universeArpg, SaveSetting.UNIVERSE_SAVE_KEY_HISTORY_SEED, universeManager.getHistorySeed());

        return universeArpg.get(SaveSetting.UNIVERSE_SAVE_KEY_EPOCH).getAsLong();
    }

    private void requireSeed(ArpgObjectStruct universeArpg, String key, long seed) {

        long savedSeed = universeArpg.has(key) ? universeArpg.get(key).getAsLong() : 0L;

        if (savedSeed != seed)
            throwException("The saves in \"" + file.getParent() + "\" were made in a universe whose " + key + " is "
                    + savedSeed + ", and this universe's is " + seed + ". Put the seed back to play them, or move that"
                    + " folder away to begin the new universe");
    }

    // Write \\

    boolean writeEpoch(long epoch) {

        ArpgObjectStruct universeArpg = new ArpgObjectStruct();

        universeArpg.addProperty(SaveSetting.UNIVERSE_SAVE_KEY_EPOCH, epoch);
        universeArpg.addProperty(SaveSetting.UNIVERSE_SAVE_KEY_SEED, universeManager.getSeed());
        universeArpg.addProperty(SaveSetting.UNIVERSE_SAVE_KEY_HISTORY_SEED, universeManager.getHistorySeed());
        file.getParentFile().mkdirs();

        return ArpgUtility.tryWriteObject(file, universeArpg);
    }
}

package application.bootstrap.savepipeline.savemanager;

import java.io.File;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.savepipeline.SaveSetting;
import application.bootstrap.universepipeline.universemanager.UniverseManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class UniverseSaveBranch extends BranchPackage {

    /*
     * Keeps what the whole universe shares in one file beside the planets' own saves: the moment of real time its clock
     * counts from, which every date on every planet is worked out from, the format everything under the saves was
     * written in, the universe the saves were made in and the seeds its ground, its people's natures and their
     * bloodlines were drawn from. A universe never saved has no such moment yet. The saves are current only while all
     * of it is there and is what is being played, since what players did elsewhere would be laid over ground and people
     * that are not the same.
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

    boolean isCurrent() {

        ArpgObjectStruct universeArpg = file.isFile() ? ArpgUtility.tryLoadObject(file) : null;

        return universeArpg != null
                && ArpgUtility.hasNumber(universeArpg, SaveSetting.UNIVERSE_SAVE_KEY_EPOCH)
                && holds(universeArpg, SaveSetting.UNIVERSE_SAVE_KEY_FORMAT, SaveSetting.SAVE_FORMAT)
                && ArpgUtility.hasString(universeArpg, SaveSetting.UNIVERSE_SAVE_KEY_UNIVERSE)
                && universeArpg.get(SaveSetting.UNIVERSE_SAVE_KEY_UNIVERSE).getAsString()
                        .equals(universeManager.getUniverseName())
                && holds(universeArpg, SaveSetting.UNIVERSE_SAVE_KEY_WORLD_SEED, universeManager.getWorldSeed())
                && holds(
                        universeArpg,
                        SaveSetting.UNIVERSE_SAVE_KEY_PERSONALITY_SEED,
                        universeManager.getPersonalitySeed())
                && holds(
                        universeArpg, SaveSetting.UNIVERSE_SAVE_KEY_BLOODLINE_SEED, EntitySetting.NPC_BLOODLINE_SEED);
    }

    private boolean holds(ArpgObjectStruct universeArpg, String key, long value) {
        return ArpgUtility.hasNumber(universeArpg, key) && universeArpg.get(key).getAsLong() == value;
    }

    long readEpoch() {
        return file.isFile()
                ? ArpgUtility.validateLong(ArpgUtility.loadObject(file), SaveSetting.UNIVERSE_SAVE_KEY_EPOCH)
                : SaveSetting.EPOCH_NONE;
    }

    // Write \\

    void write(long epoch) {

        ArpgObjectStruct universeArpg = new ArpgObjectStruct();

        universeArpg.addProperty(SaveSetting.UNIVERSE_SAVE_KEY_EPOCH, epoch);
        universeArpg.addProperty(SaveSetting.UNIVERSE_SAVE_KEY_FORMAT, SaveSetting.SAVE_FORMAT);
        universeArpg.addProperty(SaveSetting.UNIVERSE_SAVE_KEY_UNIVERSE, universeManager.getUniverseName());
        universeArpg.addProperty(SaveSetting.UNIVERSE_SAVE_KEY_WORLD_SEED, universeManager.getWorldSeed());
        universeArpg.addProperty(SaveSetting.UNIVERSE_SAVE_KEY_PERSONALITY_SEED, universeManager.getPersonalitySeed());
        universeArpg.addProperty(SaveSetting.UNIVERSE_SAVE_KEY_BLOODLINE_SEED, EntitySetting.NPC_BLOODLINE_SEED);
        file.getParentFile().mkdirs();

        ArpgUtility.tryWriteObject(file, universeArpg);
    }
}

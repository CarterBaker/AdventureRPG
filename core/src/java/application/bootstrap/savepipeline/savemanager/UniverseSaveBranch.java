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
     * Keeps what the whole universe shares in one file beside the planets' own
     * saves: the moment of real time its clock counts from, which every date
     * on every planet is worked out from, the universe the saves were made in
     * and the seeds its ground, its people's natures and their bloodlines were
     * drawn from. A universe never saved has no such moment yet. Saves made in
     * another universe or under another seed are refused, since what players
     * did there would be laid over ground and people that are not the same.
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

        if (!file.isFile())
            return SaveSetting.EPOCH_NONE;

        ArpgObjectStruct universeArpg = ArpgUtility.loadObject(file);
        String universeName = ArpgUtility.validateString(universeArpg, SaveSetting.UNIVERSE_SAVE_KEY_UNIVERSE);

        if (!universeName.equals(universeManager.getUniverseName()))
            refuse(SaveSetting.UNIVERSE_SAVE_KEY_UNIVERSE, universeName, universeManager.getUniverseName());

        requireSeed(universeArpg, SaveSetting.UNIVERSE_SAVE_KEY_WORLD_SEED, universeManager.getWorldSeed());
        requireSeed(universeArpg, SaveSetting.UNIVERSE_SAVE_KEY_PERSONALITY_SEED, universeManager.getPersonalitySeed());
        requireSeed(universeArpg, SaveSetting.UNIVERSE_SAVE_KEY_BLOODLINE_SEED, EntitySetting.NPC_BLOODLINE_SEED);

        return ArpgUtility.validateLong(universeArpg, SaveSetting.UNIVERSE_SAVE_KEY_EPOCH);
    }

    private void requireSeed(ArpgObjectStruct universeArpg, String key, long seed) {

        long savedSeed = ArpgUtility.validateLong(universeArpg, key);

        if (savedSeed != seed)
            refuse(key, String.valueOf(savedSeed), String.valueOf(seed));
    }

    private void refuse(String key, String saved, String played) {
        throwException("The saves in \"" + file.getParent() + "\" were made with the " + key + " \"" + saved
                + "\", and the one being played is \"" + played + "\" — move that folder away to begin anew");
    }

    // Write \\

    void writeEpoch(long epoch) {

        ArpgObjectStruct universeArpg = new ArpgObjectStruct();

        universeArpg.addProperty(SaveSetting.UNIVERSE_SAVE_KEY_EPOCH, epoch);
        universeArpg.addProperty(SaveSetting.UNIVERSE_SAVE_KEY_UNIVERSE, universeManager.getUniverseName());
        universeArpg.addProperty(SaveSetting.UNIVERSE_SAVE_KEY_WORLD_SEED, universeManager.getWorldSeed());
        universeArpg.addProperty(SaveSetting.UNIVERSE_SAVE_KEY_PERSONALITY_SEED, universeManager.getPersonalitySeed());
        universeArpg.addProperty(SaveSetting.UNIVERSE_SAVE_KEY_BLOODLINE_SEED, EntitySetting.NPC_BLOODLINE_SEED);
        file.getParentFile().mkdirs();

        ArpgUtility.tryWriteObject(file, universeArpg);
    }
}

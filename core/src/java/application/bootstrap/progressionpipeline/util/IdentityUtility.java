package application.bootstrap.progressionpipeline.util;

import application.bootstrap.progressionpipeline.ProgressionSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class IdentityUtility extends EngineUtility {

    /*
     * Builds the stable identities beings remember one another by. A player's
     * comes from its character name, an NPC's from the world spawn it came
     * from — its home chunk and spot — so a resident unloaded with its chunk
     * and loaded again is the same being to everyone who knew it. A spot
     * holds one being a generation: its first holder is known by the spot's
     * identity, every later one by that identity and its generation. A home
     * is known by its anchor, and each member of its household by the home,
     * the generation keeping it and its place in that family, and each thing
     * its household keeps by the home, the kind of thing and its place among
     * those of its kind. A being who roams the world is known by the point of
     * a roaming living's spread it starts from and the span of years it holds
     * that point. Identities
     * are 64-bit FNV-1a hashes, salted apart so a name and a spawn never
     * collide by kind. IDENTITY_NONE marks a being nothing remembers.
     */

    // Identity \\

    public static long fromName(String name) {

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ ProgressionSetting.IDENTITY_NAME_SALT;

        for (int i = 0; i < name.length(); i++) {
            hash ^= name.charAt(i);
            hash *= EngineSetting.FNV64_PRIME;
        }

        return finish(hash);
    }

    public static long fromSpawn(long chunkCoordinate, int blockX, int blockY, int blockZ) {

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ ProgressionSetting.IDENTITY_SPAWN_SALT;

        hash = (hash ^ chunkCoordinate) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ blockX) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ blockY) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ blockZ) * EngineSetting.FNV64_PRIME;

        return finish(hash);
    }

    public static long fromLineage(long spawnIdentity, int generation) {

        if (generation == 0)
            return spawnIdentity;

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ ProgressionSetting.IDENTITY_LINEAGE_SALT;

        hash = (hash ^ spawnIdentity) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ generation) * EngineSetting.FNV64_PRIME;

        return finish(hash);
    }

    public static long fromHome(long anchorX, int anchorY, long anchorZ) {

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ ProgressionSetting.IDENTITY_HOME_SALT;

        hash = (hash ^ anchorX) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ anchorY) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ anchorZ) * EngineSetting.FNV64_PRIME;

        return finish(hash);
    }

    public static long fromMember(long homeIdentity, int generation, int member) {

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ ProgressionSetting.IDENTITY_MEMBER_SALT;

        hash = (hash ^ homeIdentity) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ generation) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ member) * EngineSetting.FNV64_PRIME;

        return finish(hash);
    }

    public static long fromPossession(long homeIdentity, int possessionNameSeed, int unit) {

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ ProgressionSetting.IDENTITY_POSSESSION_SALT;

        hash = (hash ^ homeIdentity) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ possessionNameSeed) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ unit) * EngineSetting.FNV64_PRIME;

        return finish(hash);
    }

    public static long fromRoam(long streamSeed, long pointX, long pointZ) {

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ ProgressionSetting.IDENTITY_ROAM_SALT;

        hash = (hash ^ streamSeed) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ pointX) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ pointZ) * EngineSetting.FNV64_PRIME;

        return finish(hash);
    }

    private static long finish(long hash) {
        return hash == ProgressionSetting.IDENTITY_NONE ? hash + 1L : hash;
    }
}

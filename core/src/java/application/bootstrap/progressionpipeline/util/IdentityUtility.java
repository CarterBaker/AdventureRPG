package application.bootstrap.progressionpipeline.util;

import application.bootstrap.progressionpipeline.ProgressionSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class IdentityUtility extends EngineUtility {

    /*
     * Builds the stable identities beings remember one another by. A player's
     * comes from its character name. Every other being belongs to a line, and
     * a line to a place: a place's line is known by its planet's bloodline
     * seed, the ground it was given, a settlement's cell or its own column
     * outside one, what lives there and its number among its like on that
     * ground, never by the block it stands on, so the same families live in a
     * settlement whatever ground it is built over. A member of a household is
     * known by the line of its home, the generation keeping it and its place
     * in that family. A spot set by hand in a construct has a line of its own,
     * known by the construct's and the spot's number in it, and holds one
     * being a generation: its first holder is known by the spot's line, every
     * later one by that and its generation. A home is known by its anchor and
     * its number among the dwellings there, and
     * each thing its household keeps by the home, the kind of thing and its
     * place among those of its kind. A being who roams the world is known by
     * the point of a roaming living's spread it starts from and the span of
     * years it holds that point. Identities are 64-bit FNV-1a hashes, salted
     * apart so a name and a line never collide by kind. IDENTITY_NONE marks a
     * being nothing remembers.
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

    public static long fromGround(long bloodlineSeed, long groundKey, int dwellerNameSeed, int number) {

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ ProgressionSetting.IDENTITY_LINE_SALT;

        hash = (hash ^ bloodlineSeed) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ groundKey) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ dwellerNameSeed) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ number) * EngineSetting.FNV64_PRIME;

        return finish(hash);
    }

    public static long fromSpawn(long lineIdentity, int spawnIndex) {

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ ProgressionSetting.IDENTITY_SPAWN_SALT;

        hash = (hash ^ lineIdentity) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ spawnIndex) * EngineSetting.FNV64_PRIME;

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

    public static long fromHome(long anchorX, int anchorY, long anchorZ, int dwelling) {

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ ProgressionSetting.IDENTITY_HOME_SALT;

        hash = (hash ^ anchorX) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ anchorY) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ anchorZ) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ dwelling) * EngineSetting.FNV64_PRIME;

        return finish(hash);
    }

    public static long fromMember(long lineIdentity, int generation, int member) {

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ ProgressionSetting.IDENTITY_MEMBER_SALT;

        hash = (hash ^ lineIdentity) * EngineSetting.FNV64_PRIME;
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

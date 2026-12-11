package application.bootstrap.progressionpipeline.util;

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

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ EngineSetting.IDENTITY_NAME_SALT;

        for (int i = 0; i < name.length(); i++) {
            hash ^= name.charAt(i);
            hash *= EngineSetting.FNV64_PRIME;
        }

        return finish(hash);
    }

    public static long fromSpawn(long chunkCoordinate, int blockX, int blockY, int blockZ) {

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ EngineSetting.IDENTITY_SPAWN_SALT;

        hash = (hash ^ chunkCoordinate) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ blockX) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ blockY) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ blockZ) * EngineSetting.FNV64_PRIME;

        return finish(hash);
    }

    // The holder of a spot in a generation, the spot's own identity for its first
    public static long fromLineage(long spawnIdentity, int generation) {

        if (generation == 0)
            return spawnIdentity;

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ EngineSetting.IDENTITY_LINEAGE_SALT;

        hash = (hash ^ spawnIdentity) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ generation) * EngineSetting.FNV64_PRIME;

        return finish(hash);
    }

    // A home, by its anchor as a wrapped world block, so it is the same home whichever chunk asks
    public static long fromHome(long anchorX, int anchorY, long anchorZ) {

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ EngineSetting.IDENTITY_HOME_SALT;

        hash = (hash ^ anchorX) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ anchorY) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ anchorZ) * EngineSetting.FNV64_PRIME;

        return finish(hash);
    }

    // A member of a home's household: the generation that kept it and its place in that generation's family
    public static long fromMember(long homeIdentity, int generation, int member) {

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ EngineSetting.IDENTITY_MEMBER_SALT;

        hash = (hash ^ homeIdentity) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ generation) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ member) * EngineSetting.FNV64_PRIME;

        return finish(hash);
    }

    // One thing a home's household keeps: the kind it is, by its name's seed, and its place among those of its kind
    public static long fromPossession(long homeIdentity, int possessionNameSeed, int unit) {

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ EngineSetting.IDENTITY_POSSESSION_SALT;

        hash = (hash ^ homeIdentity) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ possessionNameSeed) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ unit) * EngineSetting.FNV64_PRIME;

        return finish(hash);
    }

    // A point of a roaming living's spread: the stream of the living, by its seed, and the point's place in it; the
    // being of each span of years it is held is known by this and the span, as a spot's holders are
    public static long fromRoam(long streamSeed, long pointX, long pointZ) {

        long hash = EngineSetting.FNV64_OFFSET_BASIS ^ EngineSetting.IDENTITY_ROAM_SALT;

        hash = (hash ^ streamSeed) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ pointX) * EngineSetting.FNV64_PRIME;
        hash = (hash ^ pointZ) * EngineSetting.FNV64_PRIME;

        return finish(hash);
    }

    // A hash never lands on the none marker
    private static long finish(long hash) {
        return hash == EngineSetting.IDENTITY_NONE ? hash + 1L : hash;
    }
}

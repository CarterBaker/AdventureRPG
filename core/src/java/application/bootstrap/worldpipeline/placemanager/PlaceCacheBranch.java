package application.bootstrap.worldpipeline.placemanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.place.PlaceStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import engine.root.BranchPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;

class PlaceCacheBranch extends BranchPackage {

    /*
     * Async — every place and province named so far under whatever key its branch gives it, the least recently used let
     * go once the cache is full. Two threads naming the same place at once both name it alike, so the last one in
     * simply stands. Painting a map or changing a biome moves the revision, which empties the cache, since a name
     * follows from both.
     */

    // Internal
    private WorldManager worldManager;
    private BiomeManager biomeManager;

    // Places
    private Long2ObjectLinkedOpenHashMap<PlaceStruct> key2Place;
    private long cachedRevision;

    // Internal \\

    @Override
    protected void create() {
        this.key2Place = new Long2ObjectLinkedOpenHashMap<>();
    }

    @Override
    protected void get() {

        this.worldManager = get(WorldManager.class);
        this.biomeManager = get(BiomeManager.class);
    }

    // Places \\

    PlaceStruct find(long key) {

        long revision = Coordinate2Long.pack(worldManager.getGenerationRevision(), biomeManager.getRevision());

        synchronized (key2Place) {

            if (revision != cachedRevision) {
                key2Place.clear();
                this.cachedRevision = revision;
            }

            return key2Place.getAndMoveToLast(key);
        }
    }

    void store(long key, PlaceStruct placeStruct) {
        synchronized (key2Place) {

            key2Place.putAndMoveToLast(key, placeStruct);

            while (key2Place.size() > WorldSetting.PLACE_CACHE_CAPACITY)
                key2Place.removeFirst();
        }
    }
}

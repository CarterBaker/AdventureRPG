package application.bootstrap.entitypipeline.progression;

import engine.root.HandlePackage;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

public class DiscoveryHandle extends HandlePackage {

    /*
     * Per-being discoveries: every name a being has found, as a path
     * (construct/Tower, layout/Castle/Hall, layout/Castle/plans), in the order
     * found so a save writes it the same way each time, and how many
     * discoveries lie at or under every path, so a requirement asking for
     * several of a layout's rooms is answered by one lookup. Names are kept,
     * never IDs, so saves survive content changing. The revision counts every
     * discovery. Only ProgressionManager changes it. Lives on EntityInstance.
     */

    // Discoveries
    private ObjectArrayList<String> discoveries;
    private ObjectOpenHashSet<String> discovered;

    // Counts — discoveries at or under every path
    private Object2IntOpenHashMap<String> path2Count;

    // Revision
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Discoveries
        this.discoveries = new ObjectArrayList<>();
        this.discovered = new ObjectOpenHashSet<>();

        // Counts
        this.path2Count = new Object2IntOpenHashMap<>();
    }

    // Management \\

    public void reset() {

        discoveries.clear();
        discovered.clear();
        path2Count.clear();

        markChanged();
    }

    public void markChanged() {
        revision++;
    }

    // Records a name found, false when it was already
    public boolean addDiscovery(String name) {

        if (!discovered.add(name))
            return false;

        discoveries.add(name);

        return true;
    }

    public void addToPath(String path) {
        path2Count.addTo(path, 1);
    }

    // Accessible \\

    public boolean hasDiscovered(String name) {
        return discovered.contains(name);
    }

    public int getPathCount(String path) {
        return path2Count.getInt(path);
    }

    public ObjectArrayList<String> getDiscoveries() {
        return discoveries;
    }

    public int getRevision() {
        return revision;
    }
}

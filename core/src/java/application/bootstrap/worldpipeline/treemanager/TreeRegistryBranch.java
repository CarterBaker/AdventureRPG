package application.bootstrap.worldpipeline.treemanager;

import application.bootstrap.worldpipeline.tree.TreeInstance;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class TreeRegistryBranch extends BranchPackage {

    /*
     * Every tree standing in the loaded world, one instance per species and
     * root column however many chunks it reaches. Each chunk holding a tree
     * counts once; a wild tree leaves the registry when the last of them lets
     * it go, so a wild tree that comes back into reach regrows from its seed.
     * A tree a hand planted stays for the whole session, held or not, so
     * every chunk that later reaches it finds it again. Chunks generate on the
     * streaming threads and are released on the main thread, so every change
     * is made under the registry's lock, and moves the revision whatever is
     * drawn from the whole registry is built again by.
     */

    // Registry
    private Long2ObjectOpenHashMap<TreeInstance> key2Tree;
    private ObjectArrayList<TreeInstance> plantedTrees;

    // Revision
    private volatile int revision;

    // Internal \\

    @Override
    protected void create() {

        this.key2Tree = new Long2ObjectOpenHashMap<>();
        this.plantedTrees = new ObjectArrayList<>();
    }

    // Management \\

    TreeInstance acquire(long key) {
        synchronized (key2Tree) {

            TreeInstance treeInstance = key2Tree.get(key);

            if (treeInstance != null)
                treeInstance.setReferences(treeInstance.getReferences() + 1);

            return treeInstance;
        }
    }

    TreeInstance register(TreeInstance treeInstance) {
        synchronized (key2Tree) {

            TreeInstance existingTreeInstance = key2Tree.get(treeInstance.getRegistryKey());

            if (existingTreeInstance != null) {
                existingTreeInstance.setReferences(existingTreeInstance.getReferences() + 1);
                return existingTreeInstance;
            }

            treeInstance.setReferences(1);
            key2Tree.put(treeInstance.getRegistryKey(), treeInstance);
            revision++;
            return treeInstance;
        }
    }

    void hold(TreeInstance treeInstance) {
        synchronized (key2Tree) {
            treeInstance.setReferences(treeInstance.getReferences() + 1);
        }
    }

    void release(TreeInstance treeInstance) {
        synchronized (key2Tree) {

            int references = treeInstance.getReferences() - 1;

            treeInstance.setReferences(references);

            if (references <= 0 && !treeInstance.isPlanted()
                    && key2Tree.get(treeInstance.getRegistryKey()) == treeInstance) {
                key2Tree.remove(treeInstance.getRegistryKey());
                revision++;
            }
        }
    }

    boolean plant(TreeInstance treeInstance) {
        synchronized (key2Tree) {

            if (key2Tree.containsKey(treeInstance.getRegistryKey()))
                return false;

            treeInstance.setReferences(0);
            key2Tree.put(treeInstance.getRegistryKey(), treeInstance);
            plantedTrees.add(treeInstance);
            revision++;
            return true;
        }
    }

    // Accessible \\

    TreeInstance find(long key) {
        synchronized (key2Tree) {
            return key2Tree.get(key);
        }
    }

    void collectTrees(ObjectArrayList<TreeInstance> out) {

        out.clear();

        synchronized (key2Tree) {
            out.addAll(key2Tree.values());
        }
    }

    // Every planted tree copied out
    void collectPlanted(ObjectArrayList<TreeInstance> out) {

        out.clear();

        synchronized (key2Tree) {
            out.addAll(plantedTrees);
        }
    }

    int getRevision() {
        return revision;
    }
}

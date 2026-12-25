package application.bootstrap.itempipeline.itempatternmanager;

import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.itempipeline.itempattern.ItemPatternHandle;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

public class ItemPatternManager extends ManagerPackage {

    /*
     * Owns the item patterns for the engine lifetime, one to a file, each loaded when an item first names it. A
     * pattern says how a held item is put together from parts and finishes; getMeshHandle() is the mesh one part of
     * it is drawn with under a look, built by ItemPatternMeshBranch the first time a look needs it.
     */

    // Internal
    private ItemPatternMeshBranch itemPatternMeshBranch;

    // Palette
    private Object2ObjectOpenHashMap<String, ItemPatternHandle> itemPatternName2ItemPatternHandle;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.itemPatternMeshBranch = create(ItemPatternMeshBranch.class);

        // Palette
        this.itemPatternName2ItemPatternHandle = new Object2ObjectOpenHashMap<>();
        create(ItemPatternLoader.class);
    }

    // Management \\

    void addItemPatternHandle(ItemPatternHandle itemPatternHandle) {
        itemPatternName2ItemPatternHandle.put(itemPatternHandle.getItemPatternName(), itemPatternHandle);
    }

    // Accessible \\

    boolean hasItemPattern(String itemPatternName) {
        return itemPatternName2ItemPatternHandle.containsKey(itemPatternName);
    }

    public ItemPatternHandle getItemPatternHandleFromItemPatternName(String itemPatternName) {

        if (!hasItemPattern(itemPatternName))
            ((ItemPatternLoader) internalLoader).request(itemPatternName);

        return itemPatternName2ItemPatternHandle.get(itemPatternName);
    }

    public MeshHandle getMeshHandle(ItemPatternHandle itemPatternHandle, int part, long look) {

        MeshHandle meshHandle = itemPatternHandle.findMeshHandle(part, look);

        return meshHandle != null ? meshHandle : itemPatternMeshBranch.build(itemPatternHandle, part, look);
    }
}

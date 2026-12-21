package application.bootstrap.worldpipeline.worlditem;

import engine.root.HandlePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldItemPaletteHandle extends HandlePackage {

    /*
     * A subchunk's persistent list of world item structs, the source every
     * runtime item palette is rebuilt from.
     */

    // Items
    private ObjectArrayList<WorldItemStruct> items;

    // Constructor \\

    public void constructor() {
        this.items = new ObjectArrayList<>();
    }

    // Management \\

    public void addItem(WorldItemStruct worldItemStruct) {
        items.add(worldItemStruct);
    }

    public void removeItem(WorldItemStruct worldItemStruct) {
        items.remove(worldItemStruct);
    }

    public void clear() {
        items.clear();
    }

    // Accessible \\

    public ObjectArrayList<WorldItemStruct> getItems() {
        return items;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public int size() {
        return items.size();
    }
}
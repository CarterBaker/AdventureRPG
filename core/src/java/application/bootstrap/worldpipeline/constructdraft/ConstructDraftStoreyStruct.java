package application.bootstrap.worldpipeline.constructdraft;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ConstructDraftStoreyStruct extends StructPackage {

    /*
     * One storey of a drawn structure: every layer's packed cells (u in the
     * low bits, v above) with the byte each keeps — a stair's turn, how worn
     * a cell is, none for the rest — the roofs raised from its top and the
     * furniture set down on its floor. A cell is packed and read only here.
     */

    // Layers
    private final Int2IntOpenHashMap[] layers;

    // Roofs and Furniture
    private final ObjectArrayList<ConstructDraftRoofStruct> roofs;
    private final ObjectArrayList<ConstructDraftFurnitureStruct> furniture;

    // Constructor \\

    public ConstructDraftStoreyStruct() {

        // Layers
        this.layers = new Int2IntOpenHashMap[ConstructDraftLayer.VALUES.length];

        for (int i = 0; i < layers.length; i++)
            layers[i] = new Int2IntOpenHashMap();

        // Roofs and Furniture
        this.roofs = new ObjectArrayList<>();
        this.furniture = new ObjectArrayList<>();
    }

    public ConstructDraftStoreyStruct copy() {

        ConstructDraftStoreyStruct constructDraftStoreyStruct = new ConstructDraftStoreyStruct();

        for (int i = 0; i < layers.length; i++)
            constructDraftStoreyStruct.layers[i].putAll(layers[i]);

        for (int i = 0; i < roofs.size(); i++)
            constructDraftStoreyStruct.roofs.add(roofs.get(i).copy());

        constructDraftStoreyStruct.furniture.addAll(furniture);

        return constructDraftStoreyStruct;
    }

    // Management \\

    public void shift(int stepU, int stepV) {

        for (int i = 0; i < layers.length; i++) {

            Int2IntOpenHashMap shifted = new Int2IntOpenHashMap(layers[i].size());

            for (Int2IntMap.Entry entry : layers[i].int2IntEntrySet())
                shifted.put(shiftCell(entry.getIntKey(), stepU, stepV), entry.getIntValue());

            layers[i].clear();
            layers[i].putAll(shifted);
        }

        for (int i = 0; i < roofs.size(); i++) {

            IntOpenHashSet cells = roofs.get(i).getCells();
            int[] shifted = cells.toIntArray();

            cells.clear();

            for (int cell : shifted)
                cells.add(shiftCell(cell, stepU, stepV));
        }

        for (int i = 0; i < furniture.size(); i++) {

            ConstructDraftFurnitureStruct constructDraftFurnitureStruct = furniture.get(i);

            furniture.set(i, new ConstructDraftFurnitureStruct(constructDraftFurnitureStruct.getFurnishingName(),
                    shiftCell(constructDraftFurnitureStruct.getCell(), stepU, stepV),
                    constructDraftFurnitureStruct.getSpin(), constructDraftFurnitureStruct.getChance(),
                    constructDraftFurnitureStruct.getLootName(), constructDraftFurnitureStruct.getFillingName()));
        }
    }

    private static int shiftCell(int cell, int stepU, int stepV) {
        return packCell(toU(cell) + stepU, toV(cell) + stepV);
    }

    public void includeBounds(int[] bounds) {

        for (int i = 0; i < layers.length; i++) {
            IntIterator cells = layers[i].keySet().iterator();

            while (cells.hasNext())
                include(bounds, cells.nextInt());
        }

        for (int i = 0; i < roofs.size(); i++) {
            IntIterator cells = roofs.get(i).getCells().iterator();

            while (cells.hasNext())
                include(bounds, cells.nextInt());
        }

        for (int i = 0; i < furniture.size(); i++)
            include(bounds, furniture.get(i).getCell());
    }

    private static void include(int[] bounds, int cell) {

        int u = toU(cell);
        int v = toV(cell);

        bounds[WorldSetting.DRAFT_BOUND_MIN_U] = Math.min(bounds[WorldSetting.DRAFT_BOUND_MIN_U], u);
        bounds[WorldSetting.DRAFT_BOUND_MIN_V] = Math.min(bounds[WorldSetting.DRAFT_BOUND_MIN_V], v);
        bounds[WorldSetting.DRAFT_BOUND_MAX_U] = Math.max(bounds[WorldSetting.DRAFT_BOUND_MAX_U], u);
        bounds[WorldSetting.DRAFT_BOUND_MAX_V] = Math.max(bounds[WorldSetting.DRAFT_BOUND_MAX_V], v);
    }

    public int findFurniture(int cell) {

        for (int i = 0; i < furniture.size(); i++)
            if (furniture.get(i).getCell() == cell)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public boolean removeRoofCell(int cell) {

        boolean removed = false;

        for (int i = roofs.size() - 1; i >= 0; i--) {

            if (!roofs.get(i).getCells().remove(cell))
                continue;

            removed = true;

            if (roofs.get(i).getCells().isEmpty())
                roofs.remove(i);
        }

        return removed;
    }

    // Cells \\

    public static int packCell(int u, int v) {
        return u | v << WorldSetting.CONSTRUCT_DRAWING_CELL_BITS;
    }

    public static int toU(int cell) {
        return cell & WorldSetting.CONSTRUCT_DRAWING_CELL_MASK;
    }

    public static int toV(int cell) {
        return cell >>> WorldSetting.CONSTRUCT_DRAWING_CELL_BITS & WorldSetting.CONSTRUCT_DRAWING_CELL_MASK;
    }

    // Accessible \\

    public Int2IntOpenHashMap getLayer(ConstructDraftLayer layer) {
        return layers[layer.ordinal()];
    }

    public ObjectArrayList<ConstructDraftRoofStruct> getRoofs() {
        return roofs;
    }

    public ObjectArrayList<ConstructDraftFurnitureStruct> getFurniture() {
        return furniture;
    }

    public boolean isEmpty() {

        for (int i = 0; i < layers.length; i++)
            if (!layers[i].isEmpty())
                return false;

        return roofs.isEmpty() && furniture.isEmpty();
    }
}

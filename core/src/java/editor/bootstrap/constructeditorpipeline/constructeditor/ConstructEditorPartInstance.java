package editor.bootstrap.constructeditorpipeline.constructeditor;

import engine.root.InstancePackage;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ConstructEditorPartInstance extends InstancePackage {

    /*
     * One layer of a construct as the Construct Editor stacks them, a floor,
     * a roof or any alteration: its name, the chance a placement lays it, the
     * cells it lays keyed from the construct's corner, the places it comes
     * furnished at and the spots its NPCs live at, each kept as the entry the
     * file holds, and whether the editor shows it, which is the editor's alone
     * and never written. Entries are never changed in place, so a copy for the
     * editor's history shares them.
     */

    // Identity
    private String name;

    // Placement
    private float chance;

    // Contents
    private Long2ObjectOpenHashMap<ArpgObjectStruct> cells;
    private ObjectArrayList<ArpgObjectStruct> furnishings;
    private ObjectArrayList<ArpgObjectStruct> spawns;

    // View
    private boolean shown;

    // Internal \\

    @Override
    protected void create() {

        // Contents
        this.cells = new Long2ObjectOpenHashMap<>();
        this.furnishings = new ObjectArrayList<>();
        this.spawns = new ObjectArrayList<>();
    }

    // Constructor \\

    public void constructor(String name, float chance) {

        // Identity
        this.name = name;

        // Placement
        this.chance = chance;

        // View
        this.shown = true;
    }

    // History \\

    public ConstructEditorPartInstance copy() {

        ConstructEditorPartInstance copyConstructEditorPartInstance = create(ConstructEditorPartInstance.class);

        copyConstructEditorPartInstance.constructor(name, chance);
        copyConstructEditorPartInstance.cells.putAll(cells);
        copyConstructEditorPartInstance.furnishings.addAll(furnishings);
        copyConstructEditorPartInstance.spawns.addAll(spawns);
        copyConstructEditorPartInstance.shown = shown;

        return copyConstructEditorPartInstance;
    }

    // Accessible \\

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public float getChance() {
        return chance;
    }

    public Long2ObjectOpenHashMap<ArpgObjectStruct> getCells() {
        return cells;
    }

    public ObjectArrayList<ArpgObjectStruct> getFurnishings() {
        return furnishings;
    }

    public ObjectArrayList<ArpgObjectStruct> getSpawns() {
        return spawns;
    }

    public boolean isShown() {
        return shown;
    }

    public void setShown(boolean shown) {
        this.shown = shown;
    }
}

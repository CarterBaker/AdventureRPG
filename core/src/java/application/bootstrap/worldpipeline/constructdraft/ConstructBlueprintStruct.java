package application.bootstrap.worldpipeline.constructdraft;

import application.bootstrap.craftingpipeline.drafting.DraftBlueprintStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructDrawingRole;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ConstructBlueprintStruct extends DraftBlueprintStruct<ConstructBlueprintStruct> {

    /*
     * A structure on the drafting table's sheet, the drawing a construct is
     * built from as it loads: its resource name and the name shown for it,
     * the block and architecture slot each ConstructDrawingRole is built in,
     * and its storeys from the ground up, never fewer than one. Nothing in
     * it is required or mirrored, so ruins and uneven wings are drawn as
     * they are.
     */

    // Identity
    private String constructName;
    private String displayName;

    // Materials — block and slot by ConstructDrawingRole
    private final String[] blocks;
    private final String[] slots;

    // Storeys
    private final ObjectArrayList<ConstructDraftStoreyStruct> storeys;

    // Constructor \\

    public ConstructBlueprintStruct() {

        // Identity
        this.constructName = EngineSetting.DRAFTING_NAME_NONE;
        this.displayName = EngineSetting.DRAFTING_NAME_NONE;

        // Materials
        this.blocks = WorldSetting.CONSTRUCT_DRAFT_DEFAULT_BLOCKS.clone();
        this.slots = WorldSetting.CONSTRUCT_DRAFT_DEFAULT_SLOTS.clone();

        // Storeys
        this.storeys = new ObjectArrayList<>();
        storeys.add(new ConstructDraftStoreyStruct());
    }

    @Override
    public ConstructBlueprintStruct copy() {

        ConstructBlueprintStruct copy = new ConstructBlueprintStruct();
        copy.set(this);

        return copy;
    }

    @Override
    public void set(ConstructBlueprintStruct other) {

        // Identity
        this.constructName = other.constructName;
        this.displayName = other.displayName;

        // Materials
        System.arraycopy(other.blocks, 0, blocks, 0, blocks.length);
        System.arraycopy(other.slots, 0, slots, 0, slots.length);

        // Storeys
        storeys.clear();

        for (int i = 0; i < other.storeys.size(); i++)
            storeys.add(other.storeys.get(i).copy());
    }

    // Management \\

    public void setConstructName(String constructName) {
        this.constructName = constructName;
    }

    @Override
    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public void setMaterial(ConstructDrawingRole role, String block, String slot) {
        blocks[role.ordinal()] = block;
        slots[role.ordinal()] = slot;
    }

    // A storey added above the one given, false when no more fit
    public boolean addStorey(int below) {

        if (storeys.size() >= WorldSetting.CONSTRUCT_DRAFT_MAX_STOREYS)
            return false;

        storeys.add(below + 1, new ConstructDraftStoreyStruct());

        return true;
    }

    // A storey taken away, false for the last one left
    public boolean removeStorey(int storey) {

        if (storeys.size() <= 1)
            return false;

        storeys.remove(storey);

        return true;
    }

    // Moves every storey by whole cells
    public void shift(int stepU, int stepV) {
        for (int i = 0; i < storeys.size(); i++)
            storeys.get(i).shift(stepU, stepV);
    }

    // The bounds of everything drawn (min u, min v, max u, max v), false when nothing is
    public boolean resolveBounds(int[] bounds) {

        bounds[0] = Integer.MAX_VALUE;
        bounds[1] = Integer.MAX_VALUE;
        bounds[2] = Integer.MIN_VALUE;
        bounds[3] = Integer.MIN_VALUE;

        for (int i = 0; i < storeys.size(); i++)
            storeys.get(i).includeBounds(bounds);

        return bounds[0] != Integer.MAX_VALUE;
    }

    // Accessible \\

    public String getConstructName() {
        return constructName;
    }

    public boolean isNamed() {
        return !constructName.isEmpty();
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    public String getBlock(ConstructDrawingRole role) {
        return blocks[role.ordinal()];
    }

    public String getSlot(ConstructDrawingRole role) {
        return slots[role.ordinal()];
    }

    public int getStoreyCount() {
        return storeys.size();
    }

    public ConstructDraftStoreyStruct getStorey(int storey) {
        return storeys.get(storey);
    }

    public boolean isEmpty() {

        for (int i = 0; i < storeys.size(); i++)
            if (!storeys.get(i).isEmpty())
                return false;

        return true;
    }
}

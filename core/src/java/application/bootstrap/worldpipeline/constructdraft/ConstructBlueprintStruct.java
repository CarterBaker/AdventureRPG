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

    // Materials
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

        ConstructBlueprintStruct constructBlueprintStruct = new ConstructBlueprintStruct();

        constructBlueprintStruct.set(this);

        return constructBlueprintStruct;
    }

    @Override
    public void set(ConstructBlueprintStruct constructBlueprintStruct) {

        // Identity
        this.constructName = constructBlueprintStruct.constructName;
        this.displayName = constructBlueprintStruct.displayName;

        // Materials
        System.arraycopy(constructBlueprintStruct.blocks, 0, blocks, 0, blocks.length);
        System.arraycopy(constructBlueprintStruct.slots, 0, slots, 0, slots.length);

        // Storeys
        storeys.clear();

        for (int i = 0; i < constructBlueprintStruct.storeys.size(); i++)
            storeys.add(constructBlueprintStruct.storeys.get(i).copy());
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

    public boolean addStorey(int below) {

        if (storeys.size() >= WorldSetting.CONSTRUCT_DRAFT_MAX_STOREYS)
            return false;

        storeys.add(below + 1, new ConstructDraftStoreyStruct());

        return true;
    }

    public boolean removeStorey(int storey) {

        if (storeys.size() <= 1)
            return false;

        storeys.remove(storey);

        return true;
    }

    public void shift(int stepU, int stepV) {
        for (int i = 0; i < storeys.size(); i++)
            storeys.get(i).shift(stepU, stepV);
    }

    public boolean resolveBounds(int[] bounds) {

        bounds[WorldSetting.DRAFT_BOUND_MIN_U] = Integer.MAX_VALUE;
        bounds[WorldSetting.DRAFT_BOUND_MIN_V] = Integer.MAX_VALUE;
        bounds[WorldSetting.DRAFT_BOUND_MAX_U] = Integer.MIN_VALUE;
        bounds[WorldSetting.DRAFT_BOUND_MAX_V] = Integer.MIN_VALUE;

        for (int i = 0; i < storeys.size(); i++)
            storeys.get(i).includeBounds(bounds);

        return bounds[WorldSetting.DRAFT_BOUND_MIN_U] != Integer.MAX_VALUE;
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

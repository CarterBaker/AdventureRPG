package application.bootstrap.worldpipeline.constructdraftmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.craftingmanager.CraftingManager;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.furnishingpipeline.FurnishingSetting;
import application.bootstrap.lootpipeline.LootSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructRoofKind;
import application.bootstrap.worldpipeline.constructdraft.ConstructBlueprintStruct;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftFurnitureStruct;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftRoofStruct;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftSessionInstance;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftStoreyStruct;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftTool;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;

class ConstructDraftEditBranch extends BranchPackage {

    /*
     * Every change made at the structure drafting table, for
     * ConstructDraftManager. A stroke keeps the blueprint as it stood when it
     * began and becomes one step of the shared history once it ends: a
     * painted tool lays the cell a click strikes and, dragged, every cell
     * between the last it laid and the next, so a click never draws a line;
     * a placed tool sets one thing down where the stroke begins. Erasing
     * takes away what the tool in hand lays. Nothing drawn is checked against
     * any rule but the shared unlocks, so anything, ruins included, can be
     * drawn. After every change the drawing is moved clear of the sheet's
     * low edges by the border, the cursor moving with it, so drawing in the
     * border grows the sheet.
     */

    // Internal
    private ConstructDraftManager constructDraftManager;
    private ConstructDraftSheetBranch constructDraftSheetBranch;
    private CraftingManager craftingManager;

    // Unlocks
    private String[] toolUnlockNames;

    // Scratch
    private int[] bounds;

    // Internal \\

    @Override
    protected void create() {

        // Unlocks
        this.toolUnlockNames = new String[ConstructDraftTool.VALUES.length];

        for (ConstructDraftTool tool : ConstructDraftTool.VALUES)
            toolUnlockNames[tool.ordinal()] = WorldSetting.CONSTRUCT_DRAFT_UNLOCK_PREFIX + tool.name().toLowerCase();

        // Scratch
        this.bounds = new int[WorldSetting.DRAFT_BOUNDS];
    }

    @Override
    protected void get() {

        this.constructDraftManager = get(ConstructDraftManager.class);
        this.constructDraftSheetBranch = get(ConstructDraftSheetBranch.class);
        this.craftingManager = get(CraftingManager.class);
    }

    // Stroke \\

    void beginStroke(ConstructDraftSessionInstance constructDraftSessionInstance, boolean erasing) {

        if (constructDraftSessionInstance.isStroking())
            return;

        constructDraftSessionInstance.beginStroke(erasing, false);
        constructDraftSessionInstance.setLastCell(EngineSetting.INDEX_NOT_FOUND);
        constructDraftSessionInstance.setStrokeRoof(null);
        constructDraftSessionInstance.setStatus(CraftingSetting.DRAFTING_STATUS_NONE);
    }

    void strokeAt(ConstructDraftSessionInstance constructDraftSessionInstance, int u, int v) {

        if (!constructDraftSessionInstance.isStroking() || !constructDraftSessionInstance.moveStroke(u, v))
            return;

        int cell = ConstructDraftStoreyStruct.packCell(u, v);
        boolean changed;

        if (!constructDraftSessionInstance.getTool().isPainted())
            changed = constructDraftSessionInstance.isStrokeStart() && apply(constructDraftSessionInstance, cell);
        else if (constructDraftSessionInstance.getLastCell() == EngineSetting.INDEX_NOT_FOUND)
            changed = apply(constructDraftSessionInstance, cell);
        else
            changed = applyLine(constructDraftSessionInstance, constructDraftSessionInstance.getLastCell(), cell);

        constructDraftSessionInstance.setLastCell(cell);

        if (changed)
            constructDraftSessionInstance.markStrokeChanged();
    }

    void endStroke(ConstructDraftSessionInstance constructDraftSessionInstance) {

        if (!constructDraftSessionInstance.isStroking())
            return;

        boolean changed = constructDraftSessionInstance.isStrokeChanged();
        ConstructBlueprintStruct constructBlueprintStruct = constructDraftSessionInstance.endStroke();

        constructDraftSessionInstance.setStrokeRoof(null);

        if (changed)
            commit(constructDraftSessionInstance, constructBlueprintStruct);
    }

    private boolean applyLine(ConstructDraftSessionInstance constructDraftSessionInstance, int fromCell, int toCell) {

        int u = ConstructDraftStoreyStruct.toU(fromCell);
        int v = ConstructDraftStoreyStruct.toV(fromCell);
        int endU = ConstructDraftStoreyStruct.toU(toCell);
        int endV = ConstructDraftStoreyStruct.toV(toCell);
        int spanU = Math.abs(endU - u);
        int spanV = -Math.abs(endV - v);
        int stepU = u < endU ? 1 : -1;
        int stepV = v < endV ? 1 : -1;
        int error = spanU + spanV;
        boolean changed = false;

        while (u != endU || v != endV) {

            int doubled = EngineSetting.HALVES_PER_WHOLE * error;

            if (doubled >= spanV) {
                error += spanV;
                u += stepU;
            }

            if (doubled <= spanU) {
                error += spanU;
                v += stepV;
            }

            changed |= apply(constructDraftSessionInstance, ConstructDraftStoreyStruct.packCell(u, v));
        }

        return changed;
    }

    private boolean apply(ConstructDraftSessionInstance constructDraftSessionInstance, int cell) {

        boolean erasing = constructDraftSessionInstance.isStrokeErasing();

        if (!erasing && !refuse(constructDraftSessionInstance, findProblem(constructDraftSessionInstance, cell)))
            return false;

        ConstructDraftStoreyStruct constructDraftStoreyStruct = constructDraftSessionInstance.getDrawnStorey();

        return switch (constructDraftSessionInstance.getTool()) {
            case ROOF -> erasing ? constructDraftStoreyStruct.removeRoofCell(cell)
                    : paintRoof(constructDraftSessionInstance, constructDraftStoreyStruct, cell);
            case FURNITURE -> erasing ? removeFurniture(constructDraftStoreyStruct, cell)
                    : placeFurniture(constructDraftSessionInstance, constructDraftStoreyStruct, cell);
            case FILL -> markFilling(constructDraftStoreyStruct, cell, erasing ? FurnishingSetting.FILLING_NAME_NONE
                    : constructDraftManager.getFillingName(constructDraftSessionInstance.getFillingIndex()));
            default -> paintLayer(constructDraftStoreyStruct.getLayer(
                    constructDraftSessionInstance.getTool().getLayer()), cell,
                    resolveData(constructDraftSessionInstance), erasing);
        };
    }

    private static boolean paintLayer(Int2IntOpenHashMap layer, int cell, int data, boolean erasing) {

        if (erasing) {

            if (!layer.containsKey(cell))
                return false;

            layer.remove(cell);
            return true;
        }

        boolean changed = !layer.containsKey(cell) || layer.get(cell) != data;

        layer.put(cell, data);

        return changed;
    }

    private static int resolveData(ConstructDraftSessionInstance constructDraftSessionInstance) {
        return switch (constructDraftSessionInstance.getTool()) {
            case STAIR -> constructDraftSessionInstance.getSpin();
            case WEAR -> constructDraftSessionInstance.getWear();
            default -> 0;
        };
    }

    private static boolean paintRoof(
            ConstructDraftSessionInstance constructDraftSessionInstance,
            ConstructDraftStoreyStruct constructDraftStoreyStruct,
            int cell) {

        ConstructDraftRoofStruct constructDraftRoofStruct = constructDraftSessionInstance.getStrokeRoof();

        if (constructDraftRoofStruct == null) {
            constructDraftRoofStruct = new ConstructDraftRoofStruct(constructDraftSessionInstance.getRoofKind(),
                    constructDraftSessionInstance.getRoofPitch(), constructDraftSessionInstance.getSpin());
            constructDraftStoreyStruct.getRoofs().add(constructDraftRoofStruct);
            constructDraftSessionInstance.setStrokeRoof(constructDraftRoofStruct);
        }

        if (constructDraftRoofStruct.getCells().contains(cell))
            return false;

        constructDraftStoreyStruct.removeRoofCell(cell);

        return constructDraftRoofStruct.getCells().add(cell);
    }

    private boolean placeFurniture(
            ConstructDraftSessionInstance constructDraftSessionInstance,
            ConstructDraftStoreyStruct constructDraftStoreyStruct,
            int cell) {

        constructDraftStoreyStruct.getFurniture().add(new ConstructDraftFurnitureStruct(
                constructDraftManager.getFurnishingName(constructDraftSessionInstance.getFurnitureIndex()), cell,
                constructDraftSessionInstance.getSpin(),
                WorldSetting.CONSTRUCT_DRAFT_DEFAULT_CHANCE, LootSetting.LOOT_TABLE_NAME_NONE,
                FurnishingSetting.FILLING_NAME_NONE));

        return true;
    }

    private static boolean removeFurniture(ConstructDraftStoreyStruct constructDraftStoreyStruct, int cell) {

        int index = constructDraftStoreyStruct.findFurniture(cell);

        if (index == EngineSetting.INDEX_NOT_FOUND)
            return false;

        constructDraftStoreyStruct.getFurniture().remove(index);

        return true;
    }

    private static boolean markFilling(
            ConstructDraftStoreyStruct constructDraftStoreyStruct,
            int cell,
            String fillingName) {

        int index = constructDraftStoreyStruct.findFurniture(cell);

        if (index == EngineSetting.INDEX_NOT_FOUND)
            return false;

        ConstructDraftFurnitureStruct constructDraftFurnitureStruct =
                constructDraftStoreyStruct.getFurniture().get(index);

        if (constructDraftFurnitureStruct.getFillingName().equals(fillingName))
            return false;

        constructDraftStoreyStruct.getFurniture().set(index, new ConstructDraftFurnitureStruct(
                constructDraftFurnitureStruct.getFurnishingName(), cell, constructDraftFurnitureStruct.getSpin(),
                constructDraftFurnitureStruct.getChance(), constructDraftFurnitureStruct.getLootName(), fillingName));

        return true;
    }

    // Inspect \\

    String findProblem(ConstructDraftSessionInstance constructDraftSessionInstance, int cell) {

        ConstructDraftTool tool = constructDraftSessionInstance.getTool();

        if (ConstructDraftStoreyStruct.toU(cell) > WorldSetting.CONSTRUCT_DRAFT_MAX_CELL
                || ConstructDraftStoreyStruct.toV(cell) > WorldSetting.CONSTRUCT_DRAFT_MAX_CELL)
            return WorldSetting.CONSTRUCT_DRAFT_REFUSAL_EDGE;

        String locked = findLockProblem(constructDraftSessionInstance, toolUnlockNames[tool.ordinal()]);

        if (!locked.isEmpty())
            return locked;

        if (tool == ConstructDraftTool.FILL)
            return findFillProblem(constructDraftSessionInstance, cell);

        if (tool != ConstructDraftTool.FURNITURE)
            return CraftingSetting.DRAFTING_PROBLEM_NONE;

        if (constructDraftManager.getFurnitureCount() == 0)
            return WorldSetting.CONSTRUCT_DRAFT_PROBLEM_NO_FURNITURE;

        if (constructDraftSessionInstance.getDrawnStorey().findFurniture(cell) != EngineSetting.INDEX_NOT_FOUND)
            return WorldSetting.CONSTRUCT_DRAFT_PROBLEM_OCCUPIED;

        return findLockProblem(constructDraftSessionInstance, WorldSetting.CONSTRUCT_DRAFT_UNLOCK_FURNITURE
                + constructDraftManager.getFurnishingName(constructDraftSessionInstance.getFurnitureIndex()));
    }

    private String findFillProblem(ConstructDraftSessionInstance constructDraftSessionInstance, int cell) {

        if (constructDraftManager.getFillingCount() == 0)
            return WorldSetting.CONSTRUCT_DRAFT_PROBLEM_NO_FILLING;

        return constructDraftSessionInstance.getDrawnStorey().findFurniture(cell) == EngineSetting.INDEX_NOT_FOUND
                ? WorldSetting.CONSTRUCT_DRAFT_PROBLEM_NOTHING_TO_FILL
                : CraftingSetting.DRAFTING_PROBLEM_NONE;
    }

    private String findLockProblem(ConstructDraftSessionInstance constructDraftSessionInstance, String unlockName) {
        return craftingManager.isLocked(constructDraftSessionInstance.getCrafter(), unlockName)
                ? WorldSetting.CONSTRUCT_DRAFT_PROBLEM_LOCKED + craftingManager.describeLock(unlockName)
                : CraftingSetting.DRAFTING_PROBLEM_NONE;
    }

    private static boolean refuse(ConstructDraftSessionInstance constructDraftSessionInstance, String problem) {

        if (problem.isEmpty())
            return true;

        constructDraftSessionInstance.setStatus(problem);

        return false;
    }

    // Storeys \\

    void stepStorey(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {
        constructDraftSessionInstance.setStorey(Math.max(0,
                Math.min(constructDraftSessionInstance.getBlueprint().getStoreyCount() - 1,
                constructDraftSessionInstance.getStorey() + step)));
    }

    void addStorey(ConstructDraftSessionInstance constructDraftSessionInstance) {

        ConstructBlueprintStruct constructBlueprintStruct = constructDraftSessionInstance.getBlueprint().copy();

        if (!constructDraftSessionInstance.getBlueprint().addStorey(constructDraftSessionInstance.getStorey())) {
            constructDraftSessionInstance.setStatus(WorldSetting.CONSTRUCT_DRAFT_REFUSAL_STOREYS);
            return;
        }

        commit(constructDraftSessionInstance, constructBlueprintStruct);
        stepStorey(constructDraftSessionInstance, 1);
    }

    void removeStorey(ConstructDraftSessionInstance constructDraftSessionInstance) {

        ConstructBlueprintStruct constructBlueprintStruct = constructDraftSessionInstance.getBlueprint().copy();

        if (!constructDraftSessionInstance.getBlueprint().removeStorey(constructDraftSessionInstance.getStorey())) {
            constructDraftSessionInstance.setStatus(WorldSetting.CONSTRUCT_DRAFT_REFUSAL_LAST_STOREY);
            return;
        }

        commit(constructDraftSessionInstance, constructBlueprintStruct);
        stepStorey(constructDraftSessionInstance, 0);
    }

    // Options \\

    void selectTool(ConstructDraftSessionInstance constructDraftSessionInstance, ConstructDraftTool tool) {

        if (!isToolOffered(constructDraftSessionInstance, tool)) {
            constructDraftSessionInstance.setStatus(WorldSetting.CONSTRUCT_DRAFT_REFUSAL_EDITOR_ONLY);
            return;
        }

        constructDraftSessionInstance.setTool(tool);
    }

    void stepTool(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {

        int count = ConstructDraftTool.VALUES.length;
        int index = constructDraftSessionInstance.getTool().ordinal();

        do
            index = Math.floorMod(index + step, count);

        while (!isToolOffered(constructDraftSessionInstance, ConstructDraftTool.VALUES[index]));

        constructDraftSessionInstance.setTool(ConstructDraftTool.VALUES[index]);
    }

    boolean isToolOffered(ConstructDraftSessionInstance constructDraftSessionInstance, ConstructDraftTool tool) {
        return !tool.isAuthoring() || constructDraftSessionInstance.getStorage() == DraftStorage.ASSETS;
    }

    void turn(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {
        constructDraftSessionInstance.setSpin(Math.floorMod(constructDraftSessionInstance.getSpin() + step,
                WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT));
    }

    void stepOption(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {
        switch (constructDraftSessionInstance.getTool()) {
            case ROOF -> stepRoofKind(constructDraftSessionInstance, step);
            case FURNITURE -> stepFurniture(constructDraftSessionInstance, step);
            case WEAR -> stepWear(constructDraftSessionInstance, step);
            case FILL -> stepFilling(constructDraftSessionInstance, step);
            default -> {
            }
        }
    }

    void stepRoofKind(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {
        constructDraftSessionInstance.setRoofKind(ConstructRoofKind.VALUES[Math.floorMod(
                constructDraftSessionInstance.getRoofKind().ordinal() + step, ConstructRoofKind.VALUES.length)]);
    }

    void stepRoofPitch(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {
        constructDraftSessionInstance.setRoofPitch(Math.max(WorldSetting.CONSTRUCT_DRAWING_MIN_PITCH,
                Math.min(WorldSetting.CONSTRUCT_DRAWING_MAX_PITCH,
                        constructDraftSessionInstance.getRoofPitch() + step
                        * WorldSetting.CONSTRUCT_DRAFT_PITCH_STEP)));
    }

    void stepWear(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {
        constructDraftSessionInstance.setWear(Math.max(1, Math.min(WorldSetting.CONSTRUCT_DRAWING_WEAR_MAX,
                constructDraftSessionInstance.getWear() + step * WorldSetting.CONSTRUCT_DRAFT_WEAR_STEP)));
    }

    void stepFurniture(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {

        int count = constructDraftManager.getFurnitureCount();

        if (count > 0)
            constructDraftSessionInstance.setFurnitureIndex(
                    Math.floorMod(constructDraftSessionInstance.getFurnitureIndex() + step, count));
    }

    private void stepFilling(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {

        int count = constructDraftManager.getFillingCount();

        if (count > 0)
            constructDraftSessionInstance.setFillingIndex(
                    Math.floorMod(constructDraftSessionInstance.getFillingIndex() + step, count));
    }

    // Naming \\

    void confirmName(ConstructDraftSessionInstance constructDraftSessionInstance, String displayName) {

        ConstructBlueprintStruct constructBlueprintStruct = craftingManager.renameDraft(constructDraftSessionInstance,
                displayName);

        if (constructBlueprintStruct != null)
            commit(constructDraftSessionInstance, constructBlueprintStruct);
    }

    // History \\

    void undo(ConstructDraftSessionInstance constructDraftSessionInstance) {
        if (craftingManager.undoDraft(constructDraftSessionInstance))
            constructDraftSheetBranch.refresh(constructDraftSessionInstance);
    }

    void redo(ConstructDraftSessionInstance constructDraftSessionInstance) {
        if (craftingManager.redoDraft(constructDraftSessionInstance))
            constructDraftSheetBranch.refresh(constructDraftSessionInstance);
    }

    // Commit \\

    private void commit(
            ConstructDraftSessionInstance constructDraftSessionInstance,
            ConstructBlueprintStruct constructBlueprintStruct) {

        constructDraftSessionInstance.pushUndo(constructBlueprintStruct);
        constructDraftSessionInstance.markDirty();
        keepBorder(constructDraftSessionInstance);
        constructDraftSheetBranch.refresh(constructDraftSessionInstance);
    }

    private void keepBorder(ConstructDraftSessionInstance constructDraftSessionInstance) {

        ConstructBlueprintStruct constructBlueprintStruct = constructDraftSessionInstance.getBlueprint();

        if (!constructBlueprintStruct.resolveBounds(bounds))
            return;

        int stepU = Math.max(0, WorldSetting.CONSTRUCT_DRAFT_BORDER_CELLS - bounds[WorldSetting.DRAFT_BOUND_MIN_U]);
        int stepV = Math.max(0, WorldSetting.CONSTRUCT_DRAFT_BORDER_CELLS - bounds[WorldSetting.DRAFT_BOUND_MIN_V]);

        if (stepU == 0 && stepV == 0)
            return;

        constructBlueprintStruct.shift(stepU, stepV);
        constructDraftSessionInstance.moveCursor(constructDraftSessionInstance.getCursorU() + stepU,
                constructDraftSessionInstance.getCursorV() + stepV);
    }
}

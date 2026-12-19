package application.bootstrap.worldpipeline.constructdraftmanager;

import application.bootstrap.craftingpipeline.craftingmanager.CraftingManager;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructRoofKind;
import application.bootstrap.worldpipeline.constructdraft.ConstructBlueprintStruct;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftFurnitureStruct;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftLayer;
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

    // Unlocks — the name each tool is unlocked by, by ConstructDraftTool
    private String[] toolUnlockNames;

    // Scratch
    private int[] bounds;

    // Base \\

    @Override
    protected void create() {

        // Unlocks
        this.toolUnlockNames = new String[ConstructDraftTool.VALUES.length];

        for (ConstructDraftTool tool : ConstructDraftTool.VALUES)
            toolUnlockNames[tool.ordinal()] = WorldSetting.CONSTRUCT_DRAFT_UNLOCK_PREFIX + tool.name().toLowerCase();

        // Scratch
        this.bounds = new int[4];
    }

    @Override
    protected void get() {
        this.constructDraftManager = get(ConstructDraftManager.class);
        this.constructDraftSheetBranch = get(ConstructDraftSheetBranch.class);
        this.craftingManager = get(CraftingManager.class);
    }

    // Stroke \\

    void beginStroke(ConstructDraftSessionInstance session, boolean erasing) {

        if (session.isStroking())
            return;

        session.beginStroke(erasing, false);
        session.setLastCell(EngineSetting.INDEX_NOT_FOUND);
        session.setStrokeRoof(null);
        session.setStatus(EngineSetting.DRAFTING_STATUS_NONE);
    }

    // Works the cell under the cursor: a painted tool every cell from the last it laid, a placed tool only the first
    void strokeAt(ConstructDraftSessionInstance session, int u, int v) {

        if (!session.isStroking() || !session.moveStroke(u, v))
            return;

        int cell = ConstructDraftStoreyStruct.packCell(u, v);
        boolean changed;

        if (!session.getTool().isPainted())
            changed = session.isStrokeStart() && apply(session, cell);
        else if (session.getLastCell() == EngineSetting.INDEX_NOT_FOUND)
            changed = apply(session, cell);
        else
            changed = applyLine(session, session.getLastCell(), cell);

        session.setLastCell(cell);

        if (changed)
            session.markStrokeChanged();
    }

    void endStroke(ConstructDraftSessionInstance session) {

        if (!session.isStroking())
            return;

        boolean changed = session.isStrokeChanged();
        ConstructBlueprintStruct before = session.endStroke();

        session.setStrokeRoof(null);

        if (changed)
            commit(session, before);
    }

    // Every cell on the line past the one laid last up to the one given, true when any changed
    private boolean applyLine(ConstructDraftSessionInstance session, int fromCell, int toCell) {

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

            int doubled = 2 * error;

            if (doubled >= spanV) {
                error += spanV;
                u += stepU;
            }

            if (doubled <= spanU) {
                error += spanU;
                v += stepV;
            }

            changed |= apply(session, ConstructDraftStoreyStruct.packCell(u, v));
        }

        return changed;
    }

    // One cell worked by the tool in hand, true when the blueprint changed
    private boolean apply(ConstructDraftSessionInstance session, int cell) {

        boolean erasing = session.isStrokeErasing();

        if (!erasing && !refuse(session, findProblem(session, cell)))
            return false;

        ConstructDraftStoreyStruct storey = session.getDrawnStorey();

        return switch (session.getTool()) {
            case ROOF -> erasing ? storey.removeRoofCell(cell) : paintRoof(session, storey, cell);
            case FURNITURE -> erasing ? removeFurniture(storey, cell) : placeFurniture(session, storey, cell);
            default -> paintLayer(storey.getLayer(session.getTool().getLayer()), cell, resolveData(session), erasing);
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

    // The byte a cell of the tool's layer keeps: a stair's turn, how worn a cell is, none for the rest
    private static int resolveData(ConstructDraftSessionInstance session) {
        return switch (session.getTool()) {
            case STAIR -> session.getSpin();
            case WEAR -> session.getWear();
            default -> 0;
        };
    }

    // A cell laid in the roof this stroke paints, made as the stroke's first cell lands; a roof holds a cell alone
    private static boolean paintRoof(
            ConstructDraftSessionInstance session,
            ConstructDraftStoreyStruct storey,
            int cell) {

        ConstructDraftRoofStruct roof = session.getStrokeRoof();

        if (roof == null) {
            roof = new ConstructDraftRoofStruct(session.getRoofKind(), session.getRoofPitch(), session.getSpin());
            storey.getRoofs().add(roof);
            session.setStrokeRoof(roof);
        }

        if (roof.getCells().contains(cell))
            return false;

        storey.removeRoofCell(cell);

        return roof.getCells().add(cell);
    }

    private boolean placeFurniture(
            ConstructDraftSessionInstance session,
            ConstructDraftStoreyStruct storey,
            int cell) {

        storey.getFurniture().add(new ConstructDraftFurnitureStruct(
                constructDraftManager.getFurnishingName(session.getFurnitureIndex()), cell, session.getSpin(),
                WorldSetting.CONSTRUCT_DRAFT_DEFAULT_CHANCE, EngineSetting.LOOT_TABLE_NAME_NONE));

        return true;
    }

    private static boolean removeFurniture(ConstructDraftStoreyStruct storey, int cell) {

        int index = storey.findFurniture(cell);

        if (index == EngineSetting.INDEX_NOT_FOUND)
            return false;

        storey.getFurniture().remove(index);

        return true;
    }

    // Inspect \\

    // Why the tool in hand could not set down on a cell, DRAFTING_PROBLEM_NONE when it could
    String findProblem(ConstructDraftSessionInstance session, int cell) {

        ConstructDraftTool tool = session.getTool();

        if (ConstructDraftStoreyStruct.toU(cell) > WorldSetting.CONSTRUCT_DRAFT_MAX_CELL
                || ConstructDraftStoreyStruct.toV(cell) > WorldSetting.CONSTRUCT_DRAFT_MAX_CELL)
            return WorldSetting.CONSTRUCT_DRAFT_REFUSAL_EDGE;

        String locked = findLockProblem(session, toolUnlockNames[tool.ordinal()]);

        if (!locked.isEmpty() || tool != ConstructDraftTool.FURNITURE)
            return locked;

        if (constructDraftManager.getFurnitureCount() == 0)
            return WorldSetting.CONSTRUCT_DRAFT_PROBLEM_NO_FURNITURE;

        if (session.getDrawnStorey().findFurniture(cell) != EngineSetting.INDEX_NOT_FOUND)
            return WorldSetting.CONSTRUCT_DRAFT_PROBLEM_OCCUPIED;

        return findLockProblem(session, WorldSetting.CONSTRUCT_DRAFT_UNLOCK_FURNITURE
                + constructDraftManager.getFurnishingName(session.getFurnitureIndex()));
    }

    private String findLockProblem(ConstructDraftSessionInstance session, String unlockName) {
        return craftingManager.isLocked(session.getCrafter(), unlockName)
                ? WorldSetting.CONSTRUCT_DRAFT_PROBLEM_LOCKED + craftingManager.describeLock(unlockName)
                : EngineSetting.DRAFTING_PROBLEM_NONE;
    }

    // Shows a problem in the status, true when there was none
    private static boolean refuse(ConstructDraftSessionInstance session, String problem) {

        if (problem.isEmpty())
            return true;

        session.setStatus(problem);

        return false;
    }

    // Storeys \\

    void stepStorey(ConstructDraftSessionInstance session, int step) {
        session.setStorey(Math.max(0, Math.min(session.getBlueprint().getStoreyCount() - 1,
                session.getStorey() + step)));
    }

    void addStorey(ConstructDraftSessionInstance session) {

        ConstructBlueprintStruct before = session.getBlueprint().copy();

        if (!session.getBlueprint().addStorey(session.getStorey())) {
            session.setStatus(WorldSetting.CONSTRUCT_DRAFT_REFUSAL_STOREYS);
            return;
        }

        commit(session, before);
        stepStorey(session, 1);
    }

    void removeStorey(ConstructDraftSessionInstance session) {

        ConstructBlueprintStruct before = session.getBlueprint().copy();

        if (!session.getBlueprint().removeStorey(session.getStorey())) {
            session.setStatus(WorldSetting.CONSTRUCT_DRAFT_REFUSAL_LAST_STOREY);
            return;
        }

        commit(session, before);
        stepStorey(session, 0);
    }

    // Options \\

    void selectTool(ConstructDraftSessionInstance session, ConstructDraftTool tool) {

        if (!isToolOffered(session, tool)) {
            session.setStatus(WorldSetting.CONSTRUCT_DRAFT_REFUSAL_EDITOR_ONLY);
            return;
        }

        session.setTool(tool);
    }

    // The next tool the table offers either way round, as the activate binding steps through them
    void stepTool(ConstructDraftSessionInstance session, int step) {

        int count = ConstructDraftTool.VALUES.length;
        int index = session.getTool().ordinal();

        do
            index = Math.floorMod(index + step, count);
        while (!isToolOffered(session, ConstructDraftTool.VALUES[index]));

        session.setTool(ConstructDraftTool.VALUES[index]);
    }

    // The player's table offers no authoring tool: what the player draws is built exactly as drawn
    boolean isToolOffered(ConstructDraftSessionInstance session, ConstructDraftTool tool) {
        return !tool.isAuthoring() || session.getStorage() == DraftStorage.ASSETS;
    }

    // Turns what is set down next, a stair, furniture or the ridge of a roof, a quarter turn either way
    void turn(ConstructDraftSessionInstance session, int step) {
        session.setSpin(Math.floorMod(session.getSpin() + step, WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT));
    }

    // Steps what the tool in hand lays: the roof's kind, the furniture or how worn wear leaves a cell
    void stepOption(ConstructDraftSessionInstance session, int step) {
        switch (session.getTool()) {
            case ROOF -> stepRoofKind(session, step);
            case FURNITURE -> stepFurniture(session, step);
            case WEAR -> stepWear(session, step);
            default -> {
            }
        }
    }

    void stepRoofKind(ConstructDraftSessionInstance session, int step) {
        session.setRoofKind(ConstructRoofKind.VALUES[Math.floorMod(
                session.getRoofKind().ordinal() + step, ConstructRoofKind.VALUES.length)]);
    }

    void stepRoofPitch(ConstructDraftSessionInstance session, int step) {
        session.setRoofPitch(Math.max(WorldSetting.CONSTRUCT_DRAWING_MIN_PITCH,
                Math.min(WorldSetting.CONSTRUCT_DRAWING_MAX_PITCH,
                        session.getRoofPitch() + step * WorldSetting.CONSTRUCT_DRAFT_PITCH_STEP)));
    }

    void stepWear(ConstructDraftSessionInstance session, int step) {
        session.setWear(Math.max(1, Math.min(WorldSetting.CONSTRUCT_DRAWING_WEAR_MAX,
                session.getWear() + step * WorldSetting.CONSTRUCT_DRAFT_WEAR_STEP)));
    }

    void stepFurniture(ConstructDraftSessionInstance session, int step) {

        int count = constructDraftManager.getFurnitureCount();

        if (count > 0)
            session.setFurnitureIndex(Math.floorMod(session.getFurnitureIndex() + step, count));
    }

    // Naming \\

    void confirmName(ConstructDraftSessionInstance session, String displayName) {

        ConstructBlueprintStruct before = craftingManager.renameDraft(session, displayName);

        if (before != null)
            commit(session, before);
    }

    // History \\

    void undo(ConstructDraftSessionInstance session) {
        if (craftingManager.undoDraft(session))
            constructDraftSheetBranch.refresh(session);
    }

    void redo(ConstructDraftSessionInstance session) {
        if (craftingManager.redoDraft(session))
            constructDraftSheetBranch.refresh(session);
    }

    // Commit \\

    // Keeps a change as one step of the history, the drawing moved clear of the sheet's low edges by the border
    private void commit(ConstructDraftSessionInstance session, ConstructBlueprintStruct before) {

        session.pushUndo(before);
        session.markDirty();
        keepBorder(session);
        constructDraftSheetBranch.refresh(session);
    }

    private void keepBorder(ConstructDraftSessionInstance session) {

        ConstructBlueprintStruct blueprint = session.getBlueprint();

        if (!blueprint.resolveBounds(bounds))
            return;

        int stepU = Math.max(0, WorldSetting.CONSTRUCT_DRAFT_BORDER_CELLS - bounds[0]);
        int stepV = Math.max(0, WorldSetting.CONSTRUCT_DRAFT_BORDER_CELLS - bounds[1]);

        if (stepU == 0 && stepV == 0)
            return;

        blueprint.shift(stepU, stepV);
        session.moveCursor(session.getCursorU() + stepU, session.getCursorV() + stepV);
    }
}

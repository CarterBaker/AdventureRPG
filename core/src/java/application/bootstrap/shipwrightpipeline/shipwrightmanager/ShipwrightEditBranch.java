package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.craftingmanager.CraftingManager;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipstyle.ShipStyleHandle;
import application.bootstrap.shipwrightpipeline.shipstylemanager.ShipStyleManager;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipClimb;
import application.bootstrap.shipwrightpipeline.shipwright.ShipDesignTarget;
import application.bootstrap.shipwrightpipeline.shipwright.ShipFurnitureStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipMachine;
import application.bootstrap.shipwrightpipeline.shipwright.ShipMastStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipOpening;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPickStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPiece;
import application.bootstrap.shipwrightpipeline.shipwright.ShipWall;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightSessionInstance;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightTab;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightTool;
import application.bootstrap.shipwrightpipeline.util.ShipCellUtility;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCategory;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class ShipwrightEditBranch extends BranchPackage {

    /*
     * Works every change a drafting table makes to its blueprint, always on the deck picked. Holding draw or erase
     * starts a stroke at the cursor: a deck's outline is drawn out to the cursor at every octant along the sheet it
     * crosses, mirrored either side of the centre line; the waist is cut through the open floor it passes over,
     * mirrored too, erase filling it back in and taking up any cover laid there, and every octant of the bottom deck's
     * waist a stroke cuts, or uncovers, is glazed over with a glass floor so the sea shows below — one taken up
     * afterwards leaves a diving bay open to the sea; and walls, half walls, railings and lips are painted alike on the
     * open floor it passes over, in place of the waist's rail or a bulwark standing there, and all but a full wall in
     * place of the ship's side, opening it right through, above the waterline wherever they open the ship to the sea;
     * erase takes any of them down and so puts the side or bulwark back. Every other tool works the octant the stroke
     * began on once, the same way for everything: erase takes away whatever stands there, found over its whole
     * footprint; draw over something already set down picks it up into the hand — the tool, the option and the quarter
     * turn that set it down — so the next draw sets it down again wherever it is wanted, but a cannon in hand drawn
     * over a gun platform with none on it is set down on it, where the platform stands and facing its way; draw
     * anywhere else sets the thing in hand down, or refuses with the reason when it cannot stand there. Why the thing
     * in hand could not stand at an octant is one rule per kind, asked for the ghost under the cursor and again before
     * anything is set down, and enforced once more by the compile. Only the outline and the waist are mirrored. A mast
     * is only stepped or taken down; its height, sails and rigging are worked out from the hull. A door or a window is
     * set on the wall or side it is cut through and turns itself to face across it, a boarding ladder faces outboard,
     * and taking a wall down takes every door and window in it along. The catalogue is four tabs, each listing the
     * options of several tools, picked by index or stepped through, every option taken into the hand opening the tab it
     * is listed in and kept as the one that tab hands back. Every stroke, and every option worked from the menu, is one
     * change: the blueprint as it stood is kept to undo and the blueprint is compiled. Redrawing a deck takes up
     * whatever no longer stands on it and is always kept, its shape's problems only shown; any other change that leaves
     * something built with no room to stand when nothing was is taken back and the reason shown. Sheet octants arrive
     * as texels, the plan's starboard drawn down.
     */

    // Internal
    private ShipwrightManager shipwrightManager;
    private ShipwrightHullBranch shipwrightHullBranch;
    private ShipwrightFittingBranch shipwrightFittingBranch;
    private ShipwrightDriveBranch shipwrightDriveBranch;
    private ShipwrightInspectBranch shipwrightInspectBranch;
    private ShipStyleManager shipStyleManager;
    private CraftingManager craftingManager;
    private SoundCueManager soundCueManager;

    // Cues
    private int placeCueID;
    private int refusedCueID;

    // Scratch
    private ShipPickStruct pickScratchShipPickStruct;
    private ShipPickStruct footprintScratchShipPickStruct;
    private IntArrayList glazedScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.pickScratchShipPickStruct = new ShipPickStruct();
        this.footprintScratchShipPickStruct = new ShipPickStruct();
        this.glazedScratch = new IntArrayList();
    }

    @Override
    protected void get() {

        this.shipwrightManager = get(ShipwrightManager.class);
        this.shipwrightHullBranch = get(ShipwrightHullBranch.class);
        this.shipwrightFittingBranch = get(ShipwrightFittingBranch.class);
        this.shipwrightDriveBranch = get(ShipwrightDriveBranch.class);
        this.shipwrightInspectBranch = get(ShipwrightInspectBranch.class);
        this.shipStyleManager = get(ShipStyleManager.class);
        this.craftingManager = get(CraftingManager.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.placeCueID = soundCueManager.getCueIDFromCueName(ShipwrightSetting.SOUND_CUE_SHIPWRIGHT_PLACE);
        this.refusedCueID = soundCueManager.getCueIDFromCueName(ShipwrightSetting.SOUND_CUE_SHIPWRIGHT_REFUSED);
    }

    // Stroke \\

    void beginStroke(ShipwrightSessionInstance shipwrightSessionInstance, boolean erasing) {

        if (shipwrightSessionInstance.isStroking())
            return;

        shipwrightSessionInstance.beginStroke(erasing, shipwrightSessionInstance.getLayout().hasBuildProblem());
        shipwrightSessionInstance.setStatus(CraftingSetting.DRAFTING_STATUS_NONE);

        if (isGlazing(shipwrightSessionInstance))
            collectGlazed(shipwrightSessionInstance, shipwrightSessionInstance.getBlueprint());
    }

    void strokeAt(ShipwrightSessionInstance shipwrightSessionInstance, int u, int v) {

        if (!shipwrightSessionInstance.isStroking() || !shipwrightSessionInstance.moveStroke(u, v))
            return;

        if (!shipwrightSessionInstance.isStrokeStart() && !isPaintedHand(shipwrightSessionInstance))
            return;

        if (!apply(shipwrightSessionInstance, u, v, shipwrightSessionInstance.isStrokeErasing()))
            return;

        shipwrightSessionInstance.markStrokeChanged();

        if (shipwrightSessionInstance.getTool() != ShipwrightTool.DECK && isPaintedHand(shipwrightSessionInstance))
            shipwrightManager.compileSession(shipwrightSessionInstance);
    }

    boolean isPaintedHand(ShipwrightSessionInstance shipwrightSessionInstance) {
        return shipwrightSessionInstance.getTool().isPainted()
                || shipwrightSessionInstance.getTool() == ShipwrightTool.OPENINGS
                        && shipwrightSessionInstance.getOpening() == ShipOpening.WINDOW;
    }

    private boolean isGlazing(ShipwrightSessionInstance shipwrightSessionInstance) {
        return shipwrightSessionInstance.getTool() == ShipwrightTool.WAIST && shipwrightSessionInstance.getDeck() == 0;
    }

    void endStroke(ShipwrightSessionInstance shipwrightSessionInstance) {

        if (!shipwrightSessionInstance.isStroking())
            return;

        boolean changed = shipwrightSessionInstance.isStrokeChanged();
        ShipBlueprintStruct beforeShipBlueprintStruct = shipwrightSessionInstance.endStroke();

        if (!changed)
            return;

        if (shipwrightSessionInstance.getTool() == ShipwrightTool.DECK) {
            shipwrightSessionInstance.getBlueprint().prunePlacements();
            commit(shipwrightSessionInstance, beforeShipBlueprintStruct, false, shipwrightSessionInstance.getStatus(),
                    shipwrightSessionInstance.hadStrokeBuildProblem());
            return;
        }

        if (commit(shipwrightSessionInstance, beforeShipBlueprintStruct, true, shipwrightSessionInstance.getStatus(),
                shipwrightSessionInstance.hadStrokeBuildProblem()) && isGlazing(shipwrightSessionInstance))
            glazeWaist(shipwrightSessionInstance, beforeShipBlueprintStruct);
    }

    private boolean apply(ShipwrightSessionInstance shipwrightSessionInstance, int u, int v, boolean erasing) {

        int x = toSheetX(u);
        int z = toSheetZ(v);

        if (x < 0 || x >= ShipwrightSetting.SHIP_SHEET_LENGTH || z < 0 || z >= ShipwrightSetting.SHIP_SHEET_BREADTH)
            return false;

        String locked = findLockProblem(shipwrightSessionInstance, shipwrightSessionInstance.getTool(),
                getHeldOption(shipwrightSessionInstance));

        if (!locked.isEmpty())
            return shipwrightSessionInstance.isStrokeStart() && refuse(shipwrightSessionInstance, locked);

        return switch (shipwrightSessionInstance.getTool()) {
            case DECK -> drawOutline(shipwrightSessionInstance, x, z, erasing);
            case WAIST -> paintWaist(shipwrightSessionInstance, x, z, erasing);
            case ROOF -> paintRoof(shipwrightSessionInstance, x, z, erasing);
            case WALLS -> paintWall(shipwrightSessionInstance, x, z, erasing);
            case OPENINGS -> shipwrightSessionInstance.getOpening() == ShipOpening.WINDOW
                    ? paintWindow(shipwrightSessionInstance, x, z, erasing)
                    : pickOrPlace(shipwrightSessionInstance, x, z, erasing);
            case KIND, STYLES -> false;
            default -> pickOrPlace(shipwrightSessionInstance, x, z, erasing);
        };
    }

    private boolean paintWindow(ShipwrightSessionInstance shipwrightSessionInstance, int x, int z, boolean erasing) {

        IntArrayList windows = shipwrightSessionInstance.getBlueprint().getWindows();
        int cell = resolveWallCell(shipwrightSessionInstance, ShipOpening.WINDOW, x, z);
        int index = ShipBlueprintStruct.findPlacement(windows, cell);

        if (index == EngineSetting.INDEX_NOT_FOUND)
            index = ShipBlueprintStruct.findPlacement(windows,
                    ShipCellUtility.pack(shipwrightSessionInstance.getDeck(), x, z, 0));

        if (erasing) {

            if (index == EngineSetting.INDEX_NOT_FOUND)
                return false;

            windows.removeInt(index);
            return true;
        }

        if (index != EngineSetting.INDEX_NOT_FOUND)
            return false;

        String problem = findOpeningProblem(shipwrightSessionInstance, x, z, cell);

        if (!problem.isEmpty()) {

            if (shipwrightSessionInstance.isStrokeStart())
                refuse(shipwrightSessionInstance, problem);

            return false;
        }

        ShipBlueprintStruct.togglePlacement(windows, cell);

        return true;
    }

    private boolean drawOutline(ShipwrightSessionInstance shipwrightSessionInstance, int x, int z, boolean erasing) {

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();
        int deck = shipwrightSessionInstance.getDeck();
        int halfBeam = erasing ? 0 : ShipCellUtility.toHalfBreadth(z) + 1;

        if (!shipwrightSessionInstance.isMirroring()) {

            int side = ShipCellUtility.toSide(z);

            if (shipBlueprintStruct.getOutline(deck, x, side) == halfBeam)
                return false;

            shipBlueprintStruct.setOutline(deck, x, side, halfBeam);
            return true;
        }

        if (shipBlueprintStruct.getOutline(deck, x, ShipwrightSetting.SHIP_SIDE_STARBOARD) == halfBeam
                && shipBlueprintStruct.getOutline(deck, x, ShipwrightSetting.SHIP_SIDE_PORT) == halfBeam)
            return false;

        shipBlueprintStruct.setOutline(deck, x, halfBeam);

        return true;
    }

    private boolean paintWaist(ShipwrightSessionInstance shipwrightSessionInstance, int x, int z, boolean erasing) {

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();
        int deck = shipwrightSessionInstance.getDeck();
        boolean mirrored = shipwrightSessionInstance.isMirroring();
        int mirrorZ = ShipwrightSetting.SHIP_SHEET_BREADTH - 1 - z;

        if (erasing) {

            if (!shipBlueprintStruct.hasWaist(deck, x, z))
                return false;

            shipBlueprintStruct.setWaist(deck, x, z, false, mirrored);
            removeCovers(shipBlueprintStruct, ShipCellUtility.pack(deck, x, z, 0));

            if (mirrored)
                removeCovers(shipBlueprintStruct, ShipCellUtility.pack(deck, x, mirrorZ, 0));

            return true;
        }

        if (shipBlueprintStruct.hasWaist(deck, x, z) || !isCuttableFloor(shipwrightSessionInstance, x, z)
                || mirrored && !isCuttableFloor(shipwrightSessionInstance, x, mirrorZ))
            return false;

        shipBlueprintStruct.setWaist(deck, x, z, true, mirrored);

        return true;
    }

    private boolean paintRoof(ShipwrightSessionInstance shipwrightSessionInstance, int x, int z, boolean erasing) {

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();
        int deck = shipwrightSessionInstance.getDeck();
        boolean mirrored = shipwrightSessionInstance.isMirroring();

        if (erasing) {

            if (!shipBlueprintStruct.hasRoof(deck, x, z))
                return false;

            shipBlueprintStruct.setRoof(deck, x, z, false, mirrored);
            return true;
        }

        if (shipBlueprintStruct.hasRoof(deck, x, z))
            return false;

        String problem = findRoofProblem(shipwrightSessionInstance, x, z);

        if (problem.isEmpty() && mirrored)
            problem = findRoofProblem(shipwrightSessionInstance, x, ShipwrightSetting.SHIP_SHEET_BREADTH - 1 - z);

        if (!problem.isEmpty()) {

            if (shipwrightSessionInstance.isStrokeStart())
                refuse(shipwrightSessionInstance, problem);

            return false;
        }

        shipBlueprintStruct.setRoof(deck, x, z, true, mirrored);

        return true;
    }

    private String findRoofProblem(ShipwrightSessionInstance shipwrightSessionInstance, int x, int z) {

        if (!shipwrightSessionInstance.getBlueprint().isOnDeck(shipwrightSessionInstance.getDeck(), x, z))
            return ShipwrightSetting.SHIPWRIGHT_PROBLEM_OFF_DECK;

        return shipwrightHullBranch.findRoofProblem(shipwrightSessionInstance.getLayout(),
                shipwrightSessionInstance.getDeck(), x, z);
    }

    private boolean isCuttableFloor(ShipwrightSessionInstance shipwrightSessionInstance, int x, int z) {

        ShipLayoutStruct shipLayoutStruct = shipwrightSessionInstance.getLayout();
        int gridX = shipLayoutStruct.getOriginX() + x;
        int floor = shipwrightSessionInstance.getDeck() * ShipwrightSetting.SHIP_DECK_HEIGHT;
        ShipPiece standing = shipLayoutStruct.getGrid().get(gridX, floor + 1, z);

        return shipwrightSessionInstance.getBlueprint().isOnDeck(shipwrightSessionInstance.getDeck(), x, z)
                && isOpenFloor(shipwrightSessionInstance, x, z)
                && (standing == null || standing == ShipPiece.RAILS)
                && shipwrightHullBranch.isOpenBelow(shipLayoutStruct, x, floor, z);
    }

    private boolean paintWall(ShipwrightSessionInstance shipwrightSessionInstance, int x, int z, boolean erasing) {

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();
        ShipWall wall = shipwrightSessionInstance.getWall();
        int deck = shipwrightSessionInstance.getDeck();

        if (erasing) {

            if (!shipBlueprintStruct.hasWall(deck, x, z))
                return false;

            int place = ShipCellUtility.pack(deck, x, z, 0);

            shipBlueprintStruct.setWall(deck, x, z, null);
            removePlacement(shipBlueprintStruct.getDoors(), place);
            removePlacement(shipBlueprintStruct.getWindows(), place);
            return true;
        }

        if (shipBlueprintStruct.getWall(deck, x, z) == wall)
            return false;

        String problem = shipwrightHullBranch.findWallProblem(shipwrightSessionInstance.getLayout(), deck, x, z, wall,
                shipBlueprintStruct.hasWall(deck, x, z));

        if (!problem.isEmpty()) {

            if (shipwrightSessionInstance.isStrokeStart())
                refuse(shipwrightSessionInstance, problem);

            return false;
        }

        shipBlueprintStruct.setWall(deck, x, z, wall);

        return true;
    }

    // Glazing \\

    private void collectGlazed(
            ShipwrightSessionInstance shipwrightSessionInstance,
            ShipBlueprintStruct beforeShipBlueprintStruct) {

        IntArrayList waists = beforeShipBlueprintStruct.getWaists();

        glazedScratch.clear();

        for (int i = 0; i < waists.size(); i++) {

            int cell = waists.getInt(i);

            if (ShipCellUtility.unpackLevel(cell) == 0
                    && shipwrightHullBranch.isCovered(shipwrightSessionInstance.getLayout(),
                    ShipOpening.GLASS, 0, ShipCellUtility.unpackX(cell), ShipCellUtility.unpackZ(cell)))
                glazedScratch.add(cell);
        }
    }

    private void glazeWaist(
            ShipwrightSessionInstance shipwrightSessionInstance,
            ShipBlueprintStruct beforeShipBlueprintStruct) {

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();
        IntArrayList waists = shipBlueprintStruct.getWaists();

        for (int i = 0; i < waists.size(); i++) {

            int cell = waists.getInt(i);
            int x = ShipCellUtility.unpackX(cell);
            int z = ShipCellUtility.unpackZ(cell);

            if (ShipCellUtility.unpackLevel(cell) != 0
                    || beforeShipBlueprintStruct.hasWaist(0, x, z) && !glazedScratch.contains(cell)
                    || isCovered(shipwrightSessionInstance.getLayout(), x, z)
                    || ShipBlueprintStruct.findPlacement(shipBlueprintStruct.getGlassFloors(), cell)
                            != EngineSetting.INDEX_NOT_FOUND)
                continue;

            ShipBlueprintStruct.togglePlacement(shipBlueprintStruct.getGlassFloors(), cell);
            shipwrightManager.compileSession(shipwrightSessionInstance);
        }

        glazedScratch.clear();
    }

    private boolean isCovered(ShipLayoutStruct shipLayoutStruct, int x, int z) {
        return shipwrightHullBranch.isCovered(shipLayoutStruct, ShipOpening.GLASS, 0, x, z)
                || shipwrightHullBranch.isCovered(shipLayoutStruct, ShipOpening.GRATE, 0, x, z);
    }

    private static void removeCovers(ShipBlueprintStruct shipBlueprintStruct, int place) {
        for (int i = 0; i < ShipOpening.VALUES.length; i++)
            if (ShipOpening.VALUES[i].isCover())
                removePlacement(shipBlueprintStruct.getOpenings(ShipOpening.VALUES[i]), place);
    }

    // Pick \\

    private boolean pickOrPlace(ShipwrightSessionInstance shipwrightSessionInstance, int x, int z, boolean erasing) {

        ShipPickStruct shipPickStruct = pickScratchShipPickStruct;

        shipwrightInspectBranch.pick(shipwrightSessionInstance, x, z, shipPickStruct);

        if (shipPickStruct.isEmpty() || !erasing && isMounting(shipwrightSessionInstance, shipPickStruct))
            return !erasing && place(shipwrightSessionInstance, x, z);

        takeAway(shipwrightSessionInstance, shipPickStruct);

        if (erasing) {
            shipwrightSessionInstance.setStatus(ShipwrightSetting.SHIPWRIGHT_STATUS_REMOVED
                    + shipwrightManager.getOptionName(shipwrightSessionInstance, shipPickStruct.getTool(),
                            shipPickStruct.getOption()));
            return true;
        }

        hold(shipwrightSessionInstance, shipPickStruct.getTool(),
                shipPickStruct.getTool() == ShipwrightTool.MASTS ? EngineSetting.INDEX_NOT_FOUND
                : shipPickStruct.getOption());
        shipwrightSessionInstance.setSpin(ShipCellUtility.unpackSpin(shipPickStruct.getCell()));

        shipwrightSessionInstance.setStatus(ShipwrightSetting.SHIPWRIGHT_STATUS_PICKED_UP
                + shipwrightManager.getOptionName(shipwrightSessionInstance, shipPickStruct.getTool(),
                        shipPickStruct.getOption()));

        return true;
    }

    private void takeAway(ShipwrightSessionInstance shipwrightSessionInstance, ShipPickStruct shipPickStruct) {

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();

        switch (shipPickStruct.getTool()) {
            case OPENINGS ->
                    shipBlueprintStruct.getOpenings(ShipOpening.VALUES[shipPickStruct.getOption()])
                    .removeInt(shipPickStruct.getIndex());
            case STAIRS ->
                    shipBlueprintStruct.getClimbs(ShipClimb.VALUES[shipPickStruct.getOption()])
                    .removeInt(shipPickStruct.getIndex());
            case MASTS -> {
                shipBlueprintStruct.getMasts().remove(shipPickStruct.getIndex());
                shipwrightSessionInstance.setMastIndex(EngineSetting.INDEX_NOT_FOUND);
            }
            default -> takeAwayItem(shipBlueprintStruct, shipPickStruct);
        }
    }

    private void takeAwayItem(ShipBlueprintStruct shipBlueprintStruct, ShipPickStruct shipPickStruct) {

        ShipMachine shipMachine = ShipMachine.ofItem(shipPickStruct.getOption());

        if (shipMachine != null)
            shipBlueprintStruct.getMachines(shipMachine).removeInt(shipPickStruct.getIndex());
        else if (shipPickStruct.getIndex() != EngineSetting.INDEX_NOT_FOUND)
            shipBlueprintStruct.getFurniture().remove(shipPickStruct.getIndex());
        else if (shipPickStruct.getOption() == ShipwrightSetting.SHIPWRIGHT_ITEM_HELM)
            shipBlueprintStruct.setHelm(ShipwrightSetting.SHIP_CELL_NONE);
        else if (shipPickStruct.getOption() == ShipwrightSetting.SHIPWRIGHT_ITEM_CONSOLE)
            shipBlueprintStruct.setConsole(ShipwrightSetting.SHIP_CELL_NONE);
        else
            shipBlueprintStruct.setCapstan(ShipwrightSetting.SHIP_CELL_NONE);
    }

    // Place \\

    private boolean place(ShipwrightSessionInstance shipwrightSessionInstance, int x, int z) {

        String problem = findPlacementProblem(shipwrightSessionInstance, x, z);

        if (!problem.isEmpty())
            return refuse(shipwrightSessionInstance, problem);

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();
        int cell = resolvePlacementCell(shipwrightSessionInstance, x, z);

        switch (shipwrightSessionInstance.getTool()) {
            case OPENINGS ->
                    ShipBlueprintStruct
                    .togglePlacement(shipBlueprintStruct.getOpenings(shipwrightSessionInstance.getOpening()), cell);
            case STAIRS ->
                    ShipBlueprintStruct
                    .togglePlacement(shipBlueprintStruct.getClimbs(shipwrightSessionInstance.getClimb()), cell);
            case MASTS ->
                    shipwrightSessionInstance
                    .setMastIndex(shipBlueprintStruct.addMast(new ShipMastStruct(ShipCellUtility.unpackX(cell))));
            default -> placeItem(shipwrightSessionInstance, cell);
        }

        return true;
    }

    private void placeItem(ShipwrightSessionInstance shipwrightSessionInstance, int cell) {

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();
        int item = resolveHeldItem(shipwrightSessionInstance);
        ShipMachine shipMachine = ShipMachine.ofItem(item);

        if (item == ShipwrightSetting.SHIPWRIGHT_ITEM_HELM)
            shipBlueprintStruct.setHelm(cell);
        else if (item == ShipwrightSetting.SHIPWRIGHT_ITEM_CAPSTAN)
            shipBlueprintStruct.setCapstan(cell);
        else if (item == ShipwrightSetting.SHIPWRIGHT_ITEM_CONSOLE)
            shipBlueprintStruct.setConsole(cell);
        else if (shipMachine != null)
            ShipBlueprintStruct.togglePlacement(shipBlueprintStruct.getMachines(shipMachine), cell);
        else
            shipBlueprintStruct.getFurniture()
                    .add(new ShipFurnitureStruct(shipwrightManager.getItemFurnishingName(item), cell));
    }

    String findPlacementProblem(ShipwrightSessionInstance shipwrightSessionInstance, int x, int z) {

        String locked = findLockProblem(shipwrightSessionInstance, shipwrightSessionInstance.getTool(),
                getHeldOption(shipwrightSessionInstance));

        if (!locked.isEmpty())
            return locked;

        if (shipwrightSessionInstance.getTool().isPainted()
                || shipwrightSessionInstance.getTool().isChosenAtOnce())
            return ShipwrightSetting.SHIP_PROBLEM_NONE;

        if (!shipwrightSessionInstance.getBlueprint().isOnDeck(shipwrightSessionInstance.getDeck(), x, z))
            return ShipwrightSetting.SHIPWRIGHT_PROBLEM_OFF_DECK;

        ShipLayoutStruct shipLayoutStruct = shipwrightSessionInstance.getLayout();
        int cell = resolvePlacementCell(shipwrightSessionInstance, x, z);

        return switch (shipwrightSessionInstance.getTool()) {
            case OPENINGS -> findOpeningProblem(shipwrightSessionInstance, x, z, cell);
            case STAIRS -> switch (shipwrightSessionInstance.getClimb()) {
                case STAIR -> shipwrightHullBranch.findStairProblem(shipLayoutStruct, cell);
                case LADDER -> shipwrightHullBranch.findLadderProblem(shipLayoutStruct, cell);
                case BOARDING -> shipwrightHullBranch.findBoardingProblem(shipLayoutStruct, cell);
                case RAMP -> findRampProblem(shipwrightSessionInstance, cell);
            };
            case MASTS -> findMastProblem(shipwrightSessionInstance, ShipCellUtility.unpackX(cell));
            default -> findItemProblem(shipwrightSessionInstance, cell);
        };
    }

    private String findOpeningProblem(ShipwrightSessionInstance shipwrightSessionInstance, int x, int z, int cell) {

        if (shipwrightSessionInstance.getOpening() == ShipOpening.HATCH)
            return shipwrightHullBranch.findHatchProblem(shipwrightSessionInstance.getLayout(), cell);

        if (shipwrightSessionInstance.getOpening().isCover())
            return shipwrightHullBranch.findCoverProblem(shipwrightSessionInstance.getLayout(), cell);

        if (shipwrightSessionInstance.getOpening() == ShipOpening.PLATFORM)
            return findPlatformProblem(shipwrightSessionInstance, cell);

        return shipwrightFittingBranch.isOpeningWall(shipwrightSessionInstance.getLayout(),
                shipwrightSessionInstance.getDeck(), x, z,
                resolveOpeningSill(shipwrightSessionInstance.getOpening()))
                ? ShipwrightSetting.SHIP_PROBLEM_NONE
                : ShipwrightSetting.SHIPWRIGHT_PROBLEM_OPENING_WALL;
    }

    private String findMastProblem(ShipwrightSessionInstance shipwrightSessionInstance, int foot) {

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();
        String unfit = findKindProblem(shipwrightSessionInstance, shipBlueprintStruct.getCategory().isSailed());

        if (!unfit.isEmpty())
            return unfit;

        if (!shipBlueprintStruct.canStepMast(foot)
                || shipBlueprintStruct.findLowestDeck(foot) == ShipwrightSetting.SHIP_DECK_NONE
                || shipBlueprintStruct.findLowestDeck(foot + ShipwrightSetting.SHIP_MAST_OCTANTS
                        - 1) == ShipwrightSetting.SHIP_DECK_NONE)
            return ShipwrightSetting.SHIPWRIGHT_PROBLEM_MAST_ROOM;

        return ShipwrightSetting.SHIP_PROBLEM_NONE;
    }

    private String findRampProblem(ShipwrightSessionInstance shipwrightSessionInstance, int cell) {

        String unfit = findKindProblem(shipwrightSessionInstance,
                ShipClimb.RAMP.fits(shipwrightSessionInstance.getBlueprint().getCategory()));

        return !unfit.isEmpty() ? unfit
                : shipwrightHullBranch.findRampProblem(shipwrightSessionInstance.getLayout(), cell);
    }

    private String findKindProblem(ShipwrightSessionInstance shipwrightSessionInstance, boolean fits) {
        return fits ? ShipwrightSetting.SHIP_PROBLEM_NONE
                : ShipwrightSetting.SHIPWRIGHT_PROBLEM_KIND_PREFIX
                        + shipwrightSessionInstance.getBlueprint().getCategory().getKindName()
                        + ShipwrightSetting.SHIPWRIGHT_PROBLEM_KIND_SUFFIX;
    }

    private String findPlatformProblem(ShipwrightSessionInstance shipwrightSessionInstance, int cell) {

        ShipPickStruct footprintShipPickStruct = footprintScratchShipPickStruct;
        ShipPickStruct shipPickStruct = pickScratchShipPickStruct;

        shipwrightInspectBranch.resolveFootprint(shipwrightSessionInstance, ShipwrightTool.OPENINGS,
                ShipOpening.PLATFORM.ordinal(), cell,
                footprintShipPickStruct);

        for (int z = footprintShipPickStruct.getMinZ(); z < footprintShipPickStruct.getMaxZ(); z++)
            for (int x = footprintShipPickStruct.getMinX(); x < footprintShipPickStruct.getMaxX(); x++) {

                shipwrightInspectBranch.pick(shipwrightSessionInstance, x, z, shipPickStruct);

                if (!shipPickStruct.isEmpty())
                    return ShipwrightSetting.SHIPWRIGHT_PROBLEM_OCCUPIED;
            }

        return shipwrightFittingBranch.findPlatformProblem(shipwrightSessionInstance.getLayout(), cell);
    }

    private String findItemProblem(ShipwrightSessionInstance shipwrightSessionInstance, int cell) {

        ShipPickStruct footprintShipPickStruct = footprintScratchShipPickStruct;
        ShipPickStruct shipPickStruct = pickScratchShipPickStruct;
        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();
        int item = resolveHeldItem(shipwrightSessionInstance);
        ShipMachine shipMachine = ShipMachine.ofItem(item);

        if (isCannon(item))
            return shipwrightFittingBranch.findCannonProblem(shipBlueprintStruct, cell, EngineSetting.INDEX_NOT_FOUND);

        if (item == ShipwrightSetting.SHIPWRIGHT_ITEM_HELM && shipBlueprintStruct.hasConsole()
                || item == ShipwrightSetting.SHIPWRIGHT_ITEM_CONSOLE && shipBlueprintStruct.hasHelm())
            return ShipwrightSetting.SHIPWRIGHT_PROBLEM_ONE_HELM;

        String unfit = findKindProblem(shipwrightSessionInstance, shipMachine != null
                ? shipMachine.fits(shipBlueprintStruct.getCategory())
                : item != ShipwrightSetting.SHIPWRIGHT_ITEM_CAPSTAN
                        || shipBlueprintStruct.getCategory().isOpenDecked());

        if (!unfit.isEmpty())
            return unfit;

        shipwrightInspectBranch.resolveFootprint(shipwrightSessionInstance, ShipwrightTool.FURNITURE, item, cell,
                footprintShipPickStruct);

        for (int z = footprintShipPickStruct.getMinZ(); z < footprintShipPickStruct.getMaxZ(); z++)
            for (int x = footprintShipPickStruct.getMinX(); x < footprintShipPickStruct.getMaxX(); x++) {

                if (shipMachine == null
                        && (!shipBlueprintStruct.isOnDeck(shipwrightSessionInstance.getDeck(), x, z)
                        || !isClearFloor(shipwrightSessionInstance, x, z)))
                    return ShipwrightSetting.SHIPWRIGHT_PROBLEM_FURNITURE_FLOOR;

                shipwrightInspectBranch.pick(shipwrightSessionInstance, x, z, shipPickStruct);

                if (!shipPickStruct.isEmpty())
                    return ShipwrightSetting.SHIPWRIGHT_PROBLEM_OCCUPIED;
            }

        if (shipMachine != null)
            return shipwrightDriveBranch.findMachineProblem(shipBlueprintStruct, shipwrightSessionInstance.getLayout(),
                    shipMachine, cell,
                    EngineSetting.INDEX_NOT_FOUND);

        return ShipwrightSetting.SHIP_PROBLEM_NONE;
    }

    int resolvePlacementCell(ShipwrightSessionInstance shipwrightSessionInstance, int x, int z) {

        int deck = shipwrightSessionInstance.getDeck();
        int spin = shipwrightSessionInstance.getSpin();

        return switch (shipwrightSessionInstance.getTool()) {
            case OPENINGS -> shipwrightSessionInstance.getOpening().isTurned()
                    ? ShipCellUtility.pack(deck, x, z, spin)
                    : resolveWallCell(shipwrightSessionInstance, shipwrightSessionInstance.getOpening(), x, z);
            case STAIRS -> ShipCellUtility.pack(deck, x, z, shipwrightSessionInstance.getClimb() == ShipClimb.BOARDING
                    ? resolveOutboardSpin(z) : spin);
            case MASTS -> ShipCellUtility.pack(0,
                    Math.max(0, x - ShipwrightSetting.SHIP_MAST_OCTANTS / EngineSetting.HALVES_PER_WHOLE),
                    ShipwrightSetting.SHIP_SHEET_HALF_BREADTH, 0);
            case FURNITURE -> isCannon(resolveHeldItem(shipwrightSessionInstance))
                    ? resolveMountCell(shipwrightSessionInstance, x, z, ShipCellUtility.pack(deck, x, z, spin))
                    : ShipCellUtility.pack(deck, x, z,
                            isOutboardMachine(shipwrightSessionInstance) ? resolveOutboardSpin(z) : spin);
            default -> ShipCellUtility.pack(deck, x, z, spin);
        };
    }

    private int resolveWallCell(
            ShipwrightSessionInstance shipwrightSessionInstance,
            ShipOpening opening,
            int x,
            int z) {

        ShipLayoutStruct shipLayoutStruct = shipwrightSessionInstance.getLayout();
        int deck = shipwrightSessionInstance.getDeck();
        int sill = resolveOpeningSill(opening);
        int wallZ = shipwrightFittingBranch.resolveOpeningZ(shipLayoutStruct, deck, x, z, sill);
        int cellZ = wallZ == EngineSetting.INDEX_NOT_FOUND ? z : wallZ;

        return ShipCellUtility.pack(deck, x, cellZ,
                shipwrightFittingBranch.resolveOpeningSpin(shipLayoutStruct, deck, x, cellZ, sill,
                shipwrightSessionInstance.getSpin()));
    }

    private int resolveMountCell(ShipwrightSessionInstance shipwrightSessionInstance, int x, int z, int cell) {

        IntArrayList platforms = shipwrightSessionInstance.getBlueprint().getGunPlatforms();

        for (int i = 0; i < platforms.size(); i++) {

            int platform = platforms.getInt(i);

            if (ShipCellUtility.unpackLevel(platform) != shipwrightSessionInstance.getDeck())
                continue;

            shipwrightInspectBranch.resolveFootprint(shipwrightSessionInstance, ShipwrightTool.OPENINGS,
                    ShipOpening.PLATFORM.ordinal(),
                    platform, footprintScratchShipPickStruct);

            if (footprintScratchShipPickStruct.covers(x, z))
                return platform;
        }

        return cell;
    }

    boolean isMounting(ShipwrightSessionInstance shipwrightSessionInstance, ShipPickStruct shipPickStruct) {
        return shipwrightSessionInstance.getTool() == ShipwrightTool.FURNITURE
                && isCannon(resolveHeldItem(shipwrightSessionInstance))
                && shipPickStruct.getTool() == ShipwrightTool.OPENINGS
                        && shipPickStruct.getOption() == ShipOpening.PLATFORM.ordinal()
                && shipwrightFittingBranch.findCannonProblem(shipwrightSessionInstance.getBlueprint(),
                        shipPickStruct.getCell(),
                        EngineSetting.INDEX_NOT_FOUND).isEmpty();
    }

    private boolean isOutboardMachine(ShipwrightSessionInstance shipwrightSessionInstance) {

        ShipMachine shipMachine = ShipMachine.ofItem(resolveHeldItem(shipwrightSessionInstance));

        return shipMachine != null && shipMachine.isOutboard();
    }

    private boolean isCannon(int item) {
        return item >= ShipwrightSetting.SHIPWRIGHT_ITEM_FURNISHINGS
                && shipwrightManager.getItemFurnishingName(item).equals(ShipwrightSetting.SHIP_CANNON_FURNISHING);
    }

    private static int resolveOutboardSpin(int z) {
        return z >= ShipwrightSetting.SHIP_SHEET_HALF_BREADTH ? 1 : WorldSetting.ENCODED_FACE_SPIN_COUNT - 1;
    }

    private static int resolveOpeningSill(ShipOpening opening) {
        return opening == ShipOpening.WINDOW ? ShipwrightSetting.SHIP_WINDOW_SILL : 1;
    }

    private static void removePlacement(IntArrayList cells, int place) {

        int index = ShipBlueprintStruct.findPlacement(cells, place);

        if (index != EngineSetting.INDEX_NOT_FOUND)
            cells.removeInt(index);
    }

    private String findLockProblem(
            ShipwrightSessionInstance shipwrightSessionInstance,
            ShipwrightTool tool,
            int option) {

        if (shipwrightSessionInstance.getCrafter() == null
                || option == EngineSetting.INDEX_NOT_FOUND && tool != ShipwrightTool.MASTS)
            return ShipwrightSetting.SHIP_PROBLEM_NONE;

        String unlockName = shipwrightManager.getOptionUnlockName(tool, option);

        return craftingManager.isLocked(shipwrightSessionInstance.getCrafter(), unlockName)
                ? ShipwrightSetting.SHIPWRIGHT_PROBLEM_LOCKED + craftingManager.describeLock(unlockName)
                : ShipwrightSetting.SHIP_PROBLEM_NONE;
    }

    private boolean refuse(ShipwrightSessionInstance shipwrightSessionInstance, String reason) {

        shipwrightSessionInstance.setStatus(reason);
        soundCueManager.playCue(refusedCueID);

        return false;
    }

    private boolean isOpenFloor(ShipwrightSessionInstance shipwrightSessionInstance, int x, int z) {

        ShipLayoutStruct shipLayoutStruct = shipwrightSessionInstance.getLayout();
        ShipPiece piece = shipLayoutStruct.getGrid().get(
                shipLayoutStruct.getOriginX() + x,
                shipwrightSessionInstance.getDeck() * ShipwrightSetting.SHIP_DECK_HEIGHT, z);

        return shipLayoutStruct.getSectionLayers() > 0 && piece != null && piece.isFloor();
    }

    private boolean isClearFloor(ShipwrightSessionInstance shipwrightSessionInstance, int x, int z) {

        ShipLayoutStruct shipLayoutStruct = shipwrightSessionInstance.getLayout();

        return shipLayoutStruct.getSectionLayers() > 0 && shipwrightHullBranch.isOpenFloor(shipLayoutStruct.getGrid(),
                shipLayoutStruct.getOriginX() + x,
                shipwrightSessionInstance.getDeck() * ShipwrightSetting.SHIP_DECK_HEIGHT, z, 1, 1);
    }

    private int resolveItemCount() {
        return ShipwrightSetting.SHIPWRIGHT_ITEM_FURNISHINGS + shipwrightManager.getFurnishingCount();
    }

    private int resolveHeldItem(ShipwrightSessionInstance shipwrightSessionInstance) {
        return Math.floorMod(shipwrightSessionInstance.getItemIndex(), resolveItemCount());
    }

    static int toSheetX(int u) {
        return u - ShipwrightSetting.SHIP_AFT_MARGIN;
    }

    static int toSheetZ(int v) {
        return ShipwrightSetting.SHIP_SHEET_BREADTH - 1 - v;
    }

    // Decks \\

    void stepDeck(ShipwrightSessionInstance shipwrightSessionInstance, int step) {
        shipwrightSessionInstance.setDeck(Math.clamp(shipwrightSessionInstance.getDeck() + step, 0,
                shipwrightSessionInstance.getBlueprint().getDeckCount() - 1));
    }

    void addDeck(ShipwrightSessionInstance shipwrightSessionInstance) {

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();
        ShipBlueprintStruct beforeShipBlueprintStruct = shipBlueprintStruct.copy();

        if (!shipBlueprintStruct.addDeck()) {
            shipwrightSessionInstance.setStatus(ShipwrightSetting.SHIPWRIGHT_REFUSAL_DECKS_FULL);
            return;
        }

        shipwrightSessionInstance.setDeck(shipBlueprintStruct.getDeckCount() - 1);
        commit(shipwrightSessionInstance, beforeShipBlueprintStruct, false, CraftingSetting.DRAFTING_STATUS_NONE,
                shipwrightSessionInstance.getLayout().hasBuildProblem());
    }

    void removeDeck(ShipwrightSessionInstance shipwrightSessionInstance) {

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();
        ShipBlueprintStruct beforeShipBlueprintStruct = shipBlueprintStruct.copy();

        if (!shipBlueprintStruct.removeDeck(shipwrightSessionInstance.getDeck())) {
            shipwrightSessionInstance.setStatus(ShipwrightSetting.SHIPWRIGHT_REFUSAL_LAST_DECK);
            return;
        }

        shipBlueprintStruct.prunePlacements();
        shipwrightSessionInstance.setDeck(Math.min(shipwrightSessionInstance.getDeck(),
                shipBlueprintStruct.getDeckCount() - 1));
        commit(shipwrightSessionInstance, beforeShipBlueprintStruct, false, CraftingSetting.DRAFTING_STATUS_NONE,
                shipwrightSessionInstance.getLayout().hasBuildProblem());
    }

    // Options \\

    void turn(ShipwrightSessionInstance shipwrightSessionInstance, int step) {
        shipwrightSessionInstance.setSpin(Math.floorMod(shipwrightSessionInstance.getSpin() + step,
                WorldSetting.ENCODED_FACE_SPIN_COUNT));
    }

    // Catalogue \\

    int getOptionCount(ShipwrightSessionInstance shipwrightSessionInstance) {
        return shipwrightSessionInstance.getTab().getEntryCount()
                + resolveFollowingCount(shipwrightSessionInstance, shipwrightSessionInstance.getTab());
    }

    private int resolveFollowingCount(ShipwrightSessionInstance shipwrightSessionInstance, ShipwrightTab tab) {

        if (!tab.hasFollowing())
            return 0;

        return switch (tab.getFollowingTool()) {
            case MASTS -> shipwrightSessionInstance.getBlueprint().getMasts().size();
            case STYLES -> shipwrightManager.getStyleOptionCount();
            case FURNITURE -> resolveItemCount() - tab.getFollowingOffset();
            default -> 0;
        };
    }

    int getOptionIndex(ShipwrightSessionInstance shipwrightSessionInstance) {

        ShipwrightTab tab = shipwrightSessionInstance.getTab();
        ShipwrightTool tool = shipwrightSessionInstance.getTool();
        int option = getHeldOption(shipwrightSessionInstance);

        if (option == EngineSetting.INDEX_NOT_FOUND)
            return option;

        int entry = tab.findEntry(tool, option);

        if (entry != EngineSetting.INDEX_NOT_FOUND || !tab.follows(tool, option))
            return entry;

        return tab.getEntryCount() + option - tab.getFollowingOffset();
    }

    int getHeldOption(ShipwrightSessionInstance shipwrightSessionInstance) {
        return switch (shipwrightSessionInstance.getTool()) {
            case KIND -> shipwrightSessionInstance.getBlueprint().getCategory().ordinal();
            case DECK, WAIST, ROOF -> shipwrightSessionInstance.getSideOption();
            case WALLS -> shipwrightSessionInstance.getWall().ordinal();
            case OPENINGS -> shipwrightSessionInstance.getOpening().ordinal();
            case STAIRS -> shipwrightSessionInstance.getClimb().ordinal();
            case FURNITURE -> resolveHeldItem(shipwrightSessionInstance);
            case MASTS -> shipwrightSessionInstance.hasMastPicked() ? shipwrightSessionInstance.getMastIndex()
                    : EngineSetting.INDEX_NOT_FOUND;
            case STYLES -> shipwrightSessionInstance.hasDesign()
                    ? shipwrightSessionInstance.getDesignOption()
                    : resolveStyleOption(shipwrightSessionInstance.getBlueprint().getStyleName());
        };
    }

    private int resolveStyleOption(String styleName) {

        if (styleName.equals(ShipwrightSetting.SHIP_STYLE_AS_BUILT))
            return 0;

        ShipStyleHandle shipStyleHandle = shipStyleManager.findStyle(styleName);

        return shipStyleHandle == null ? EngineSetting.INDEX_NOT_FOUND : shipStyleHandle.getStyleID();
    }

    ShipwrightTool getEntryTool(ShipwrightSessionInstance shipwrightSessionInstance, int entry) {

        ShipwrightTab tab = shipwrightSessionInstance.getTab();

        return entry < tab.getEntryCount() ? tab.getEntryTool(entry) : tab.getFollowingTool();
    }

    int getEntryOption(ShipwrightSessionInstance shipwrightSessionInstance, int entry) {

        ShipwrightTab tab = shipwrightSessionInstance.getTab();

        return entry < tab.getEntryCount()
                ? tab.getEntryOption(entry)
                : tab.getFollowingOffset() + entry - tab.getEntryCount();
    }

    void pickOption(ShipwrightSessionInstance shipwrightSessionInstance, int entry) {

        if (entry < 0 || entry >= getOptionCount(shipwrightSessionInstance))
            return;

        hold(shipwrightSessionInstance, getEntryTool(shipwrightSessionInstance, entry),
                getEntryOption(shipwrightSessionInstance, entry));
    }

    private void hold(ShipwrightSessionInstance shipwrightSessionInstance, ShipwrightTool tool, int option) {

        ShipwrightTab tab = ShipwrightTab.of(tool, option);

        shipwrightSessionInstance.setTool(tab, tool);

        if (tool == ShipwrightTool.STYLES && shipwrightManager.isDesignOption(option)) {
            shipwrightSessionInstance.holdDesign(option);
            return;
        }

        switch (tool) {
            case DECK, WAIST, ROOF -> shipwrightSessionInstance.setSideOption(option);
            case WALLS -> shipwrightSessionInstance.setWall(ShipWall.VALUES[option]);
            case OPENINGS -> shipwrightSessionInstance.setOpening(ShipOpening.VALUES[option]);
            case STAIRS -> shipwrightSessionInstance.setClimb(ShipClimb.VALUES[option]);
            case FURNITURE -> shipwrightSessionInstance.setItemIndex(option);
            case MASTS -> shipwrightSessionInstance.setMastIndex(option);
            case STYLES -> {
                shipwrightSessionInstance.dropDesign();
                dress(shipwrightSessionInstance, option);
            }
            case KIND -> chooseKind(shipwrightSessionInstance, option);
        }

        shipwrightSessionInstance.setTabEntry(tab, getOptionIndex(shipwrightSessionInstance));
    }

    private void chooseKind(ShipwrightSessionInstance shipwrightSessionInstance, int option) {

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();
        VehicleCategory category = VehicleCategory.VALUES[option];

        if (category == shipBlueprintStruct.getCategory())
            return;

        String locked = findLockProblem(shipwrightSessionInstance, ShipwrightTool.KIND, option);

        if (!locked.isEmpty()) {
            refuse(shipwrightSessionInstance, locked);
            return;
        }

        ShipBlueprintStruct beforeShipBlueprintStruct = shipBlueprintStruct.copy();

        shipBlueprintStruct.setCategory(category);
        commit(shipwrightSessionInstance, beforeShipBlueprintStruct, false,
                ShipwrightSetting.SHIPWRIGHT_STATUS_KIND + category.getKindName(),
                shipwrightSessionInstance.getLayout().hasBuildProblem());
    }

    private void dress(ShipwrightSessionInstance shipwrightSessionInstance, int option) {

        String styleName = option <= 0 || option > shipStyleManager.getStyleCount()
                ? ShipwrightSetting.SHIP_STYLE_AS_BUILT
                : shipStyleManager.getStyle(option - 1).getStyleName();

        if (styleName.equals(shipwrightSessionInstance.getBlueprint().getStyleName()))
            return;

        String locked = findLockProblem(shipwrightSessionInstance, ShipwrightTool.STYLES, option);

        if (!locked.isEmpty()) {
            refuse(shipwrightSessionInstance, locked);
            return;
        }

        ShipBlueprintStruct beforeShipBlueprintStruct = shipwrightSessionInstance.getBlueprint().copy();

        shipwrightSessionInstance.getBlueprint().setStyleName(styleName);
        commit(shipwrightSessionInstance, beforeShipBlueprintStruct, false, ShipwrightSetting.SHIPWRIGHT_STATUS_STYLED
                + shipwrightManager.getOptionName(shipwrightSessionInstance, ShipwrightTool.STYLES, option),
                shipwrightSessionInstance.getLayout().hasBuildProblem());
    }

    void layDesign(ShipwrightSessionInstance shipwrightSessionInstance, ShipDesignTarget target) {

        if (!shipwrightSessionInstance.hasDesign())
            return;

        String designName = shipwrightManager.getOptionDesignName(shipwrightSessionInstance.getDesignOption());

        if (designName.equals(shipwrightSessionInstance.getBlueprint().getDesignName(target)))
            return;

        String locked = findLockProblem(shipwrightSessionInstance, ShipwrightTool.STYLES,
                shipwrightSessionInstance.getDesignOption());

        if (!locked.isEmpty()) {
            refuse(shipwrightSessionInstance, locked);
            return;
        }

        ShipBlueprintStruct beforeShipBlueprintStruct = shipwrightSessionInstance.getBlueprint().copy();

        shipwrightSessionInstance.getBlueprint().setDesignName(target, designName);
        commit(shipwrightSessionInstance, beforeShipBlueprintStruct, false, ShipwrightSetting.SHIPWRIGHT_STATUS_DESIGNED
                + shipwrightManager.getStyleName(shipwrightSessionInstance.getDesignOption()) + target.getTitle(),
                shipwrightSessionInstance.getLayout().hasBuildProblem());
    }

    void selectTab(ShipwrightSessionInstance shipwrightSessionInstance, ShipwrightTab tab) {

        shipwrightSessionInstance.setTab(tab);

        if (tab.getFirstTool().isChosenAtOnce()) {
            shipwrightSessionInstance.setTool(tab, tab.getFirstTool());
            shipwrightSessionInstance.setTabEntry(tab, getOptionIndex(shipwrightSessionInstance));
            return;
        }

        int entry = shipwrightSessionInstance.getTabEntry(tab);

        if (entry >= 0 && entry < getOptionCount(shipwrightSessionInstance)) {
            pickOption(shipwrightSessionInstance, entry);
            return;
        }

        if (tab.getFirstTool() == ShipwrightTool.MASTS) {
            hold(shipwrightSessionInstance, ShipwrightTool.MASTS, EngineSetting.INDEX_NOT_FOUND);
            return;
        }

        pickOption(shipwrightSessionInstance, 0);
    }

    void stepOption(ShipwrightSessionInstance shipwrightSessionInstance, int step) {

        int count = getOptionCount(shipwrightSessionInstance);

        if (count == 0)
            return;

        int index = getOptionIndex(shipwrightSessionInstance);

        pickOption(shipwrightSessionInstance, index == EngineSetting.INDEX_NOT_FOUND
                ? (step > 0 ? 0 : count - 1)
                : Math.floorMod(index + step, count));
    }

    // Naming \\

    void confirmName(ShipwrightSessionInstance shipwrightSessionInstance, String displayName) {

        ShipBlueprintStruct beforeShipBlueprintStruct = craftingManager.renameDraft(shipwrightSessionInstance,
                displayName);

        if (beforeShipBlueprintStruct == null)
            return;

        commit(shipwrightSessionInstance, beforeShipBlueprintStruct, false, CraftingSetting.DRAFTING_STATUS_NONE,
                shipwrightSessionInstance.getLayout().hasBuildProblem());
    }

    // History \\

    void undo(ShipwrightSessionInstance shipwrightSessionInstance) {
        if (craftingManager.undoDraft(shipwrightSessionInstance))
            shipwrightManager.compileSession(shipwrightSessionInstance);
    }

    void redo(ShipwrightSessionInstance shipwrightSessionInstance) {
        if (craftingManager.redoDraft(shipwrightSessionInstance))
            shipwrightManager.compileSession(shipwrightSessionInstance);
    }

    // Commit \\

    private boolean commit(
            ShipwrightSessionInstance shipwrightSessionInstance,
            ShipBlueprintStruct beforeShipBlueprintStruct,
            boolean strict,
            String done,
            boolean hadBuildProblem) {

        shipwrightSessionInstance.pushUndo(beforeShipBlueprintStruct);
        shipwrightManager.compileSession(shipwrightSessionInstance);

        if (strict && !hadBuildProblem && shipwrightSessionInstance.getLayout().hasBuildProblem()) {

            String refusal = shipwrightSessionInstance.getLayout().getBuildProblem();

            shipwrightSessionInstance.discardLast();
            shipwrightManager.compileSession(shipwrightSessionInstance);
            shipwrightSessionInstance.setStatus(refusal);
            soundCueManager.playCue(refusedCueID);
            return false;
        }

        shipwrightSessionInstance.markDirty();
        shipwrightSessionInstance.setStatus(shipwrightSessionInstance.getLayout().hasProblem()
                ? shipwrightSessionInstance.getLayout().getProblem() : done);
        soundCueManager.playCue(placeCueID);

        return true;
    }
}

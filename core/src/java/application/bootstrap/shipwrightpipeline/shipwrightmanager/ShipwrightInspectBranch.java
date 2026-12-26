package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipClimb;
import application.bootstrap.shipwrightpipeline.shipwright.ShipFurnitureStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipMachine;
import application.bootstrap.shipwrightpipeline.shipwright.ShipOpening;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPickStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightSessionInstance;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightTool;
import application.bootstrap.shipwrightpipeline.util.ShipCellUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class ShipwrightInspectBranch extends BranchPackage {

    /*
     * Says what stands where on the deck picked at a drafting table, the one answer the cursor's description, picking
     * things up, taking them away and the sheet's highlight all share. Everything set down is found over its whole
     * footprint, not only the octant it was set at: furniture, the helm and the capstan first, then doors and windows,
     * ladders, boarding ladders, stairs, hatches, grates, glass floors, gun platforms and last the masts, so a cannon
     * is found before the platform it stands on. The footprint any tool's option covers when set at a cell is worked
     * out here too, so the ghost of the thing in hand and the thing once set down cover the same octants: a stair its
     * whole run, a hatch or a cover what it was built over, a gun platform the cannon it carries.
     */

    // Internal
    private ShipwrightManager shipwrightManager;
    private ShipwrightFittingBranch shipwrightFittingBranch;

    // Footprint
    private ShipPickStruct footprintShipPickStruct;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.footprintShipPickStruct = new ShipPickStruct();
    }

    @Override
    protected void get() {

        this.shipwrightManager = get(ShipwrightManager.class);
        this.shipwrightFittingBranch = get(ShipwrightFittingBranch.class);
    }

    // Pick \\

    void pick(ShipwrightSessionInstance shipwrightSessionInstance, int x, int z, ShipPickStruct shipPickStruct) {

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();
        int deck = shipwrightSessionInstance.getDeck();

        shipPickStruct.clear();

        if (pickFurniture(shipwrightSessionInstance, shipBlueprintStruct, deck, x, z, shipPickStruct))
            return;

        if (pickFitting(shipwrightSessionInstance, shipBlueprintStruct.getHelm(),
                ShipwrightSetting.SHIPWRIGHT_ITEM_HELM, deck, x, z, shipPickStruct)
                || pickFitting(shipwrightSessionInstance, shipBlueprintStruct.getConsole(),
                        ShipwrightSetting.SHIPWRIGHT_ITEM_CONSOLE, deck, x, z,
                        shipPickStruct)
                || pickFitting(shipwrightSessionInstance, shipBlueprintStruct.getCapstan(),
                        ShipwrightSetting.SHIPWRIGHT_ITEM_CAPSTAN, deck, x, z,
                        shipPickStruct))
            return;

        for (int i = 0; i < ShipMachine.VALUES.length; i++)
            if (pickCells(shipwrightSessionInstance, ShipwrightTool.FURNITURE, ShipMachine.VALUES[i].toItem(),
                    shipBlueprintStruct.getMachines(ShipMachine.VALUES[i]), deck, x, z, shipPickStruct))
                return;

        if (pickCells(shipwrightSessionInstance, ShipwrightTool.OPENINGS, ShipOpening.DOOR.ordinal(),
                shipBlueprintStruct.getDoors(), deck, x, z,
                shipPickStruct)
                || pickCells(shipwrightSessionInstance, ShipwrightTool.OPENINGS, ShipOpening.WINDOW.ordinal(),
                        shipBlueprintStruct.getWindows(),
                        deck, x, z, shipPickStruct)
                || pickCells(shipwrightSessionInstance, ShipwrightTool.STAIRS, ShipClimb.LADDER.ordinal(),
                        shipBlueprintStruct.getLadders(),
                        deck, x, z, shipPickStruct)
                || pickCells(shipwrightSessionInstance, ShipwrightTool.STAIRS, ShipClimb.BOARDING.ordinal(),
                        shipBlueprintStruct.getBoardingLadders(), deck, x, z, shipPickStruct)
                || pickCells(shipwrightSessionInstance, ShipwrightTool.STAIRS, ShipClimb.STAIR.ordinal(),
                        shipBlueprintStruct.getStairs(), deck,
                        x, z, shipPickStruct)
                || pickCells(shipwrightSessionInstance, ShipwrightTool.STAIRS, ShipClimb.RAMP.ordinal(),
                        shipBlueprintStruct.getRamps(), deck, x, z, shipPickStruct)
                || pickCells(shipwrightSessionInstance, ShipwrightTool.OPENINGS, ShipOpening.HATCH.ordinal(),
                        shipBlueprintStruct.getHatches(),
                        deck, x, z, shipPickStruct)
                || pickCells(shipwrightSessionInstance, ShipwrightTool.OPENINGS, ShipOpening.GRATE.ordinal(),
                        shipBlueprintStruct.getGrates(),
                        deck, x, z, shipPickStruct)
                || pickCells(shipwrightSessionInstance, ShipwrightTool.OPENINGS, ShipOpening.GLASS.ordinal(),
                        shipBlueprintStruct.getGlassFloors(), deck, x, z, shipPickStruct)
                || pickCells(shipwrightSessionInstance, ShipwrightTool.OPENINGS, ShipOpening.PLATFORM.ordinal(),
                        shipBlueprintStruct.getGunPlatforms(), deck, x, z, shipPickStruct))
            return;

        pickMast(shipwrightSessionInstance, shipBlueprintStruct, x, z, shipPickStruct);
    }

    private boolean pickFurniture(
            ShipwrightSessionInstance shipwrightSessionInstance,
            ShipBlueprintStruct shipBlueprintStruct,
            int deck,
            int x,
            int z,
            ShipPickStruct shipPickStruct) {

        for (int i = 0; i < shipBlueprintStruct.getFurniture().size(); i++) {

            ShipFurnitureStruct pieceShipFurnitureStruct = shipBlueprintStruct.getFurniture().get(i);

            if (ShipCellUtility.unpackLevel(pieceShipFurnitureStruct.getCell()) != deck)
                continue;

            int item = shipwrightManager.findItemIndex(pieceShipFurnitureStruct.getFurnishingName());

            resolveFootprint(shipwrightSessionInstance, ShipwrightTool.FURNITURE, item,
                    pieceShipFurnitureStruct.getCell(), footprintShipPickStruct);

            if (footprintShipPickStruct.covers(x, z)) {
                shipPickStruct.set(footprintShipPickStruct);
                shipPickStruct.set(ShipwrightTool.FURNITURE, item, pieceShipFurnitureStruct.getCell(), i);
                return true;
            }
        }

        return false;
    }

    private boolean pickFitting(
            ShipwrightSessionInstance shipwrightSessionInstance,
            int cell,
            int item,
            int deck,
            int x,
            int z,
            ShipPickStruct shipPickStruct) {

        if (cell == ShipwrightSetting.SHIP_CELL_NONE || ShipCellUtility.unpackLevel(cell) != deck)
            return false;

        resolveFootprint(shipwrightSessionInstance, ShipwrightTool.FURNITURE, item, cell, footprintShipPickStruct);

        if (!footprintShipPickStruct.covers(x, z))
            return false;

        shipPickStruct.set(footprintShipPickStruct);
        shipPickStruct.set(ShipwrightTool.FURNITURE, item, cell, EngineSetting.INDEX_NOT_FOUND);

        return true;
    }

    private boolean pickCells(
            ShipwrightSessionInstance shipwrightSessionInstance,
            ShipwrightTool tool,
            int option,
            IntArrayList cells,
            int deck,
            int x,
            int z,
            ShipPickStruct shipPickStruct) {

        for (int i = 0; i < cells.size(); i++) {

            int cell = cells.getInt(i);

            if (ShipCellUtility.unpackLevel(cell) != deck)
                continue;

            resolveFootprint(shipwrightSessionInstance, tool, option, cell, footprintShipPickStruct);

            if (footprintShipPickStruct.covers(x, z)) {
                shipPickStruct.set(footprintShipPickStruct);
                shipPickStruct.set(tool, option, cell, i);
                return true;
            }
        }

        return false;
    }

    private void pickMast(ShipwrightSessionInstance shipwrightSessionInstance, ShipBlueprintStruct shipBlueprintStruct,
            int x, int z,
            ShipPickStruct shipPickStruct) {
        for (int i = 0; i < shipBlueprintStruct.getMasts().size(); i++) {

            int cell = toMastCell(shipBlueprintStruct.getMasts().get(i).getX());

            resolveFootprint(shipwrightSessionInstance, ShipwrightTool.MASTS, i, cell, footprintShipPickStruct);

            if (footprintShipPickStruct.covers(x, z)) {
                shipPickStruct.set(footprintShipPickStruct);
                shipPickStruct.set(ShipwrightTool.MASTS, i, cell, i);
                return;
            }
        }
    }

    private static int toMastCell(int footX) {
        return ShipCellUtility.pack(0, footX, ShipwrightSetting.SHIP_SHEET_HALF_BREADTH, 0);
    }

    // Footprint \\

    void resolveFootprint(
            ShipwrightSessionInstance shipwrightSessionInstance,
            ShipwrightTool tool,
            int option,
            int cell,
            ShipPickStruct outShipPickStruct) {

        int x = ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);
        int spin = ShipCellUtility.unpackSpin(cell);

        outShipPickStruct.setFootprint(x, z, x + 1, z + 1);

        switch (tool) {
            case FURNITURE -> resolveItemFootprint(option, x, z, spin, outShipPickStruct);
            case OPENINGS -> resolveOpeningFootprint(shipwrightSessionInstance.getLayout(), option, cell,
                    outShipPickStruct);
            case STAIRS -> resolveClimbFootprint(option, x, z, spin, outShipPickStruct);
            case MASTS -> outShipPickStruct.setFootprint(x, z - 1, x + ShipwrightSetting.SHIP_MAST_OCTANTS, z + 1);
            default -> {
            }
        }
    }

    private void resolveItemFootprint(int item, int x, int z, int spin, ShipPickStruct outShipPickStruct) {

        int fittings = ShipwrightSetting.SHIP_FITTING_OCTANTS;
        ShipMachine shipMachine = ShipMachine.ofItem(item);

        if (item == ShipwrightSetting.SHIPWRIGHT_ITEM_HELM || item == ShipwrightSetting.SHIPWRIGHT_ITEM_CONSOLE) {
            outShipPickStruct.setFootprint(x, z, x + 1, z + fittings);
            return;
        }

        if (shipMachine != null) {
            outShipPickStruct.setFootprint(x, z, x + shipMachine.getSpanX(spin), z + shipMachine.getSpanZ(spin));
            return;
        }

        if (item == ShipwrightSetting.SHIPWRIGHT_ITEM_CAPSTAN) {
            outShipPickStruct.setFootprint(x, z, x + fittings, z + fittings);
            return;
        }

        if (item == EngineSetting.INDEX_NOT_FOUND)
            return;

        shipwrightFittingBranch.resolveFootprint(shipwrightManager.getItemFurnishingName(item), spin);
        outShipPickStruct.setFootprint(x, z, x + shipwrightFittingBranch.getFootprint(EngineSetting.AXIS_X),
                z + shipwrightFittingBranch.getFootprint(EngineSetting.AXIS_Z));
    }

    private void resolveOpeningFootprint(
            ShipLayoutStruct shipLayoutStruct,
            int option,
            int cell,
            ShipPickStruct outShipPickStruct) {

        int x = ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);

        if (option == ShipOpening.DOOR.ordinal() || option == ShipOpening.PLATFORM.ordinal()) {
            shipwrightFittingBranch.resolveFootprint(option == ShipOpening.DOOR.ordinal()
                    ? ShipwrightSetting.SHIP_DOOR_FURNISHING
                    : ShipwrightSetting.SHIP_CANNON_FURNISHING, ShipCellUtility.unpackSpin(cell));
            outShipPickStruct.setFootprint(x, z, x + shipwrightFittingBranch.getFootprint(EngineSetting.AXIS_X),
                    z + shipwrightFittingBranch.getFootprint(EngineSetting.AXIS_Z));
            return;
        }

        if (!ShipOpening.VALUES[option].isFloor())
            return;

        int size = ShipwrightSetting.SHIP_HATCH_OCTANTS;
        IntArrayList boxes = shipLayoutStruct.getFloorBoxes(ShipOpening.VALUES[option]);
        int floor = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int gridX = shipLayoutStruct.getOriginX() + x;

        outShipPickStruct.setFootprint(x, z, x + size, z + size);

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++)
            if (ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_Y) == floor
                    && gridX >= ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_X)
                    && gridX < ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_X)
                    && z >= ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_Z)
                    && z < ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_Z)) {
                outShipPickStruct.setFootprint(
                        ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_X)
                        - shipLayoutStruct.getOriginX(),
                        ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_Z),
                        ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_X)
                        - shipLayoutStruct.getOriginX(),
                        ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_Z));
                return;
            }
    }

    private void resolveClimbFootprint(int option, int x, int z, int spin, ShipPickStruct outShipPickStruct) {

        int width = ShipwrightSetting.SHIP_STAIR_WIDTH;

        if (option == ShipClimb.LADDER.ordinal()) {
            outShipPickStruct.setFootprint(x, z, x + ShipwrightSetting.SHIP_HATCH_OCTANTS,
                    z + ShipwrightSetting.SHIP_HATCH_OCTANTS);
            return;
        }

        if (option == ShipClimb.BOARDING.ordinal()) {
            outShipPickStruct.setFootprint(x, z, x + width, z + 1);
            return;
        }

        if (option == ShipClimb.RAMP.ordinal()) {
            outShipPickStruct.setFootprint(x, z, x + ShipwrightHullBranch.resolveRampSpanX(spin),
                    z + ShipwrightHullBranch.resolveRampSpanZ(spin));
            return;
        }

        int run = ShipwrightSetting.SHIP_DECK_HEIGHT - 1;
        int stepX = ShipCellUtility.stepX(spin);
        int stepZ = ShipCellUtility.stepZ(spin);
        int endX = x + stepX * run + (stepX == 0 ? width - 1 : 0);
        int endZ = z + stepZ * run + (stepZ == 0 ? width - 1 : 0);

        outShipPickStruct.setFootprint(Math.min(x, endX), Math.min(z, endZ), Math.max(x, endX) + 1,
                Math.max(z, endZ) + 1);
    }
}

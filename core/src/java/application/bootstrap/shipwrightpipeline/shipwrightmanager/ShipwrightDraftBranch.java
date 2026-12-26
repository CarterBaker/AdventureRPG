package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipClimb;
import application.bootstrap.shipwrightpipeline.shipwright.ShipFurnitureStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipMachine;
import application.bootstrap.shipwrightpipeline.shipwright.ShipMastStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipOctantGridStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipOpening;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPickStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPiece;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightSessionInstance;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightTool;
import application.bootstrap.shipwrightpipeline.util.ShipCellUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShipwrightDraftBranch extends BranchPackage {

    /*
     * Draws a drafting table's sheet and its top and side views into the session's own pixels, SHIPWRIGHT_INK_SCALE
     * texels a side to every octant on the sheet, the paper and its ruling left to the sheet's shader. The sheet is
     * always the plan of the deck picked, the sea never drawn on it. While a deck is drawn its outline is inked as
     * floor inside planking, the decks under and over it faint; with any other tool it is the deck as it was built —
     * floor, planking, bulwarks, rails, lips, gun platforms and the wells and bays left open in it; either way the
     * waist cut through it and every wall, half wall, railing and lip, and over it everything set down drawn whole as
     * what it is: a stair's run in treads climbing darker, a ladder's rails and rungs, a hatch's, grate's or glass
     * floor's grating with its hinge, a window's panes, a door, a gun platform, a cannon, the helm, the capstan and
     * every piece of furniture over its footprint, its front edge marked the way it faces. In the sheet's aft margin a
     * gauge shows where the water sits in the deck picked: full when the whole deck lies under it, empty when the deck
     * stands clear of it, and filled as far up the deck as the waterline crosses it. Whatever stands under the cursor
     * is outlined; with nothing there, the thing in hand is drawn whole at the cursor as it would be set down, red
     * where it could not stand. Every mast is marked, the picked one brighter. Plans run bow to the right and starboard
     * down. The views are every part's boxes seen from starboard and from above, nearest drawn over farthest, shaded by
     * depth and coloured by what they are made of, with the cargo in its places and the sea below the waterline the
     * ship floats at; the side view lays every sail out fore and aft behind the spars as a sail plan does; both are
     * drawn at one scale, as fine as fits.
     */

    // Internal
    private ShipwrightManager shipwrightManager;
    private ShipwrightFittingBranch shipwrightFittingBranch;
    private ShipwrightInspectBranch shipwrightInspectBranch;
    private ShipwrightEditBranch shipwrightEditBranch;

    // Scratch
    private int[] depthScratch;
    private ShipPickStruct footprintShipPickStruct;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.depthScratch = new int[Math.max(
                ShipwrightSetting.SHIPWRIGHT_SIDE_TEXELS_X * ShipwrightSetting.SHIPWRIGHT_SIDE_TEXELS_Y,
                ShipwrightSetting.SHIPWRIGHT_TOP_TEXELS_X * ShipwrightSetting.SHIPWRIGHT_TOP_TEXELS_Y)];
        this.footprintShipPickStruct = new ShipPickStruct();
    }

    @Override
    protected void get() {

        this.shipwrightManager = get(ShipwrightManager.class);
        this.shipwrightFittingBranch = get(ShipwrightFittingBranch.class);
        this.shipwrightInspectBranch = get(ShipwrightInspectBranch.class);
        this.shipwrightEditBranch = get(ShipwrightEditBranch.class);
    }

    // Sheet \\

    void resolveSheetSize(ShipwrightSessionInstance shipwrightSessionInstance) {
        shipwrightSessionInstance.setSheetSize(ShipwrightSetting.SHIP_AFT_MARGIN + ShipwrightSetting.SHIP_SHEET_LENGTH,
                ShipwrightSetting.SHIP_SHEET_BREADTH);
    }

    void drawSheet(ShipwrightSessionInstance shipwrightSessionInstance) {

        int scale = ShipwrightSetting.SHIPWRIGHT_INK_SCALE;

        resolveSheetSize(shipwrightSessionInstance);
        Arrays.fill(shipwrightSessionInstance.getSheetPixels(), 0,
                shipwrightSessionInstance.getSheetWidth() * scale * shipwrightSessionInstance.getSheetHeight() * scale
                * EngineSetting.COLOR_CHANNEL_COUNT, (byte) 0);

        if (shipwrightSessionInstance.getTool() == ShipwrightTool.DECK)
            drawOutlines(shipwrightSessionInstance);
        else
            drawDeck(shipwrightSessionInstance);

        drawStanding(shipwrightSessionInstance);
        drawMasts(shipwrightSessionInstance);
        drawGauge(shipwrightSessionInstance);

        if (!shipwrightSessionInstance.getTool().isPainted())
            drawHand(shipwrightSessionInstance);
    }

    private void drawOutlines(ShipwrightSessionInstance shipwrightSessionInstance) {

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();
        int deck = shipwrightSessionInstance.getDeck();

        for (int z = 0; z < ShipwrightSetting.SHIP_SHEET_BREADTH; z++)
            for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++) {

                int color;

                if (shipBlueprintStruct.isOnDeck(deck, x, z))
                    color = isOutlineRim(shipBlueprintStruct, deck, x, z)
                            ? ShipwrightSetting.SHIPWRIGHT_INK_SHELL
                            : ShipwrightSetting.SHIPWRIGHT_INK_FLOOR;
                else if (shipBlueprintStruct.isOnDeck(deck - 1, x, z))
                    color = ShipwrightSetting.SHIPWRIGHT_INK_BELOW;
                else if (shipBlueprintStruct.isOnDeck(deck + 1, x, z))
                    color = ShipwrightSetting.SHIPWRIGHT_INK_ABOVE;
                else
                    continue;

                fillOctant(shipwrightSessionInstance, ShipwrightSetting.SHIP_AFT_MARGIN + x, z, color);
            }
    }

    private boolean isOutlineRim(ShipBlueprintStruct shipBlueprintStruct, int deck, int x, int z) {

        for (int spin = 0; spin < WorldSetting.ENCODED_FACE_SPIN_COUNT; spin++)
            if (!shipBlueprintStruct.isOnDeck(deck, x + ShipCellUtility.stepX(spin), z + ShipCellUtility.stepZ(spin)))
                return true;

        return false;
    }

    private void drawDeck(ShipwrightSessionInstance shipwrightSessionInstance) {

        ShipLayoutStruct shipLayoutStruct = shipwrightSessionInstance.getLayout();

        if (shipLayoutStruct.getSectionLayers() > 0)
            drawFloor(shipwrightSessionInstance, shipLayoutStruct,
                    shipwrightSessionInstance.getDeck() * ShipwrightSetting.SHIP_DECK_HEIGHT);
    }

    private void drawStanding(ShipwrightSessionInstance shipwrightSessionInstance) {

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();
        ShipLayoutStruct shipLayoutStruct = shipwrightSessionInstance.getLayout();
        int deck = shipwrightSessionInstance.getDeck();

        drawCells(shipwrightSessionInstance, shipBlueprintStruct.getWaists(), deck,
                ShipwrightSetting.SHIPWRIGHT_INK_WAIST);
        drawCells(shipwrightSessionInstance, shipBlueprintStruct.getRoofs(), deck,
                ShipwrightSetting.SHIPWRIGHT_INK_ROOF);
        drawCells(shipwrightSessionInstance, shipBlueprintStruct.getWalls(), deck,
                ShipwrightSetting.SHIPWRIGHT_INK_WALL);
        drawCells(shipwrightSessionInstance, shipBlueprintStruct.getHalfWalls(), deck,
                ShipwrightSetting.SHIPWRIGHT_INK_HALF_WALL);
        drawCells(shipwrightSessionInstance, shipBlueprintStruct.getRailings(), deck,
                ShipwrightSetting.SHIPWRIGHT_INK_RAILING);
        drawCells(shipwrightSessionInstance, shipBlueprintStruct.getLips(), deck, ShipwrightSetting.SHIPWRIGHT_INK_LIP);
        drawHatches(shipwrightSessionInstance, shipLayoutStruct.getHatchBoxes(), shipLayoutStruct,
                deck * ShipwrightSetting.SHIP_DECK_HEIGHT,
                ShipwrightSetting.SHIPWRIGHT_INK_HATCH);
        drawHatches(shipwrightSessionInstance, shipLayoutStruct.getGrateBoxes(), shipLayoutStruct,
                deck * ShipwrightSetting.SHIP_DECK_HEIGHT,
                ShipwrightSetting.SHIPWRIGHT_INK_GRATE);
        drawHatches(shipwrightSessionInstance, shipLayoutStruct.getGlassFloorBoxes(), shipLayoutStruct,
                deck * ShipwrightSetting.SHIP_DECK_HEIGHT,
                ShipwrightSetting.SHIPWRIGHT_INK_GLASS_FLOOR);
        drawPlacements(shipwrightSessionInstance, ShipwrightTool.OPENINGS, ShipOpening.PLATFORM.ordinal(),
                shipBlueprintStruct.getGunPlatforms(),
                deck);
        drawPlacements(shipwrightSessionInstance, ShipwrightTool.STAIRS, ShipClimb.STAIR.ordinal(),
                shipBlueprintStruct.getStairs(), deck);
        drawPlacements(shipwrightSessionInstance, ShipwrightTool.STAIRS, ShipClimb.LADDER.ordinal(),
                shipBlueprintStruct.getLadders(), deck);
        drawPlacements(shipwrightSessionInstance, ShipwrightTool.STAIRS, ShipClimb.BOARDING.ordinal(),
                shipBlueprintStruct.getBoardingLadders(),
                deck);
        drawPlacements(shipwrightSessionInstance, ShipwrightTool.STAIRS, ShipClimb.RAMP.ordinal(),
                shipBlueprintStruct.getRamps(), deck);
        drawPlacements(shipwrightSessionInstance, ShipwrightTool.OPENINGS, ShipOpening.WINDOW.ordinal(),
                shipBlueprintStruct.getWindows(), deck);
        drawPlacements(shipwrightSessionInstance, ShipwrightTool.OPENINGS, ShipOpening.DOOR.ordinal(),
                shipBlueprintStruct.getDoors(), deck);
        drawFurniture(shipwrightSessionInstance, shipBlueprintStruct, deck);
        drawItem(shipwrightSessionInstance, ShipwrightSetting.SHIPWRIGHT_ITEM_HELM, shipBlueprintStruct.getHelm(),
                deck);
        drawItem(shipwrightSessionInstance, ShipwrightSetting.SHIPWRIGHT_ITEM_CONSOLE, shipBlueprintStruct.getConsole(),
                deck);
        drawItem(shipwrightSessionInstance, ShipwrightSetting.SHIPWRIGHT_ITEM_CAPSTAN, shipBlueprintStruct.getCapstan(),
                deck);

        for (int i = 0; i < ShipMachine.VALUES.length; i++) {

            IntArrayList machines = shipBlueprintStruct.getMachines(ShipMachine.VALUES[i]);

            for (int index = 0; index < machines.size(); index++)
                drawItem(shipwrightSessionInstance, ShipMachine.VALUES[i].toItem(), machines.getInt(index), deck);
        }
    }

    private void drawFloor(
            ShipwrightSessionInstance shipwrightSessionInstance,
            ShipLayoutStruct shipLayoutStruct,
            int floor) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();

        for (int z = 0; z < shipOctantGridStruct.getSizeZ(); z++)
            for (int x = 0; x < shipOctantGridStruct.getSizeX(); x++) {

                ShipPiece piece = shipOctantGridStruct.get(x, floor, z);
                ShipPiece standing = shipOctantGridStruct.get(x, floor + 1, z);
                int color;

                if (standing == ShipPiece.STAIRS)
                    color = ShipwrightSetting.SHIPWRIGHT_INK_STAIRS;
                else if (standing == ShipPiece.BULWARK || standing == ShipPiece.RAILS)
                    color = ShipwrightSetting.SHIPWRIGHT_INK_RAIL;
                else if (standing == ShipPiece.WALLS)
                    color = ShipwrightSetting.SHIPWRIGHT_INK_WALL;
                else if (standing == ShipPiece.LIPS)
                    color = ShipwrightSetting.SHIPWRIGHT_INK_LIP;
                else if (standing == ShipPiece.PLATFORMS)
                    color = ShipwrightSetting.SHIPWRIGHT_INK_PLATFORM;
                else if (standing != null)
                    color = ShipwrightSetting.SHIPWRIGHT_INK_SHELL;
                else if (piece != null && piece.isFloor())
                    color = ShipwrightSetting.SHIPWRIGHT_INK_FLOOR;
                else if (piece != null)
                    color = ShipwrightSetting.SHIPWRIGHT_INK_SHELL;
                else if (shipLayoutStruct.isVolume(x - shipLayoutStruct.getOriginX(), floor, z))
                    color = ShipwrightSetting.SHIPWRIGHT_INK_WELL;
                else
                    continue;

                fillOctant(shipwrightSessionInstance, x, z, color);
            }
    }

    private void drawCells(
            ShipwrightSessionInstance shipwrightSessionInstance,
            IntArrayList cells,
            int deck,
            int color) {
        for (int i = 0; i < cells.size(); i++) {

            int cell = cells.getInt(i);

            if (ShipCellUtility.unpackLevel(cell) == deck)
                fillOctant(shipwrightSessionInstance, ShipwrightSetting.SHIP_AFT_MARGIN + ShipCellUtility.unpackX(cell),
                        ShipCellUtility.unpackZ(cell), color);
        }
    }

    private void drawHatches(
            ShipwrightSessionInstance shipwrightSessionInstance,
            IntArrayList boxes,
            ShipLayoutStruct shipLayoutStruct,
            int floor,
            int color) {
        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++) {

            if (ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_Y) != floor)
                continue;

            footprintShipPickStruct.setFootprint(
                    ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_X) - shipLayoutStruct.getOriginX(),
                    ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_Z),
                    ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_X) - shipLayoutStruct.getOriginX(),
                    ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_Z));
            drawGrating(shipwrightSessionInstance, footprintShipPickStruct,
                    shipwrightFittingBranch.resolveHingeSpin(boxes, i), color);
        }
    }

    private void drawPlacements(ShipwrightSessionInstance shipwrightSessionInstance, ShipwrightTool tool, int option,
            IntArrayList cells, int deck) {
        for (int i = 0; i < cells.size(); i++) {

            int cell = cells.getInt(i);

            if (ShipCellUtility.unpackLevel(cell) != deck)
                continue;

            shipwrightInspectBranch.resolveFootprint(shipwrightSessionInstance, tool, option, cell,
                    footprintShipPickStruct);
            drawGlyph(shipwrightSessionInstance, tool, option, ShipCellUtility.unpackSpin(cell),
                    footprintShipPickStruct, false);
        }
    }

    private void drawFurniture(
            ShipwrightSessionInstance shipwrightSessionInstance,
            ShipBlueprintStruct shipBlueprintStruct,
            int deck) {

        ObjectArrayList<ShipFurnitureStruct> furniture = shipBlueprintStruct.getFurniture();

        for (int i = 0; i < furniture.size(); i++) {

            ShipFurnitureStruct pieceShipFurnitureStruct = furniture.get(i);

            if (ShipCellUtility.unpackLevel(pieceShipFurnitureStruct.getCell()) == deck)
                drawItem(shipwrightSessionInstance,
                        shipwrightManager.findItemIndex(pieceShipFurnitureStruct.getFurnishingName()),
                        pieceShipFurnitureStruct.getCell(), deck);
        }
    }

    private void drawItem(ShipwrightSessionInstance shipwrightSessionInstance, int item, int cell, int deck) {

        if (cell == ShipwrightSetting.SHIP_CELL_NONE || ShipCellUtility.unpackLevel(cell) != deck)
            return;

        shipwrightInspectBranch.resolveFootprint(shipwrightSessionInstance, ShipwrightTool.FURNITURE, item, cell,
                footprintShipPickStruct);
        drawGlyph(shipwrightSessionInstance, ShipwrightTool.FURNITURE, item, ShipCellUtility.unpackSpin(cell),
                footprintShipPickStruct, false);
    }

    private void drawMasts(ShipwrightSessionInstance shipwrightSessionInstance) {

        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();
        boolean picking = shipwrightSessionInstance.getTool() == ShipwrightTool.MASTS;

        for (int i = 0; i < shipBlueprintStruct.getMasts().size(); i++) {

            ShipMastStruct shipMastStruct = shipBlueprintStruct.getMasts().get(i);

            footprintShipPickStruct.setFootprint(shipMastStruct.getX(), ShipwrightSetting.SHIP_SHEET_HALF_BREADTH - 1,
                    shipMastStruct.getX() + ShipwrightSetting.SHIP_MAST_OCTANTS,
                    ShipwrightSetting.SHIP_SHEET_HALF_BREADTH + 1);
            fillFootprint(shipwrightSessionInstance, footprintShipPickStruct,
                    picking && i == shipwrightSessionInstance.getMastIndex()
                    ? ShipwrightSetting.SHIPWRIGHT_INK_PICKED_MAST
                    : ShipwrightSetting.SHIPWRIGHT_INK_MAST);
        }
    }

    // Gauge \\

    private void drawGauge(ShipwrightSessionInstance shipwrightSessionInstance) {

        int scale = ShipwrightSetting.SHIPWRIGHT_INK_SCALE;
        ShipLayoutStruct shipLayoutStruct = shipwrightSessionInstance.getLayout();
        int minX = ShipwrightSetting.SHIPWRIGHT_GAUGE_X * scale;
        int maxX = minX + ShipwrightSetting.SHIPWRIGHT_GAUGE_WIDTH * scale;
        int minZ = ShipwrightSetting.SHIPWRIGHT_GAUGE_MARGIN * scale;
        int maxZ = (ShipwrightSetting.SHIP_SHEET_BREADTH - ShipwrightSetting.SHIPWRIGHT_GAUGE_MARGIN) * scale;
        float deckBottom = shipwrightSessionInstance.getDeck() * ShipwrightSetting.SHIP_DECK_HEIGHT
                * GeometrySetting.SUB_BLOCK_SIZE;
        float deckHeight = ShipwrightSetting.SHIP_DECK_HEIGHT * GeometrySetting.SUB_BLOCK_SIZE;
        float share = shipLayoutStruct.isAfloat()
                ? Math.max(0f, Math.min(1f, (shipLayoutStruct.getDraft() - deckBottom) / deckHeight))
                : 0f;
        int waterZ = maxZ - 1 - Math.round((maxZ - minZ - ShipwrightSetting.SHIPWRIGHT_GAUGE_FRAME_TEXELS) * share);

        fillPlan(shipwrightSessionInstance, minX, minZ, maxX, maxZ, ShipwrightSetting.SHIPWRIGHT_INK_GAUGE_FRAME);
        fillPlan(shipwrightSessionInstance, minX + 1, minZ + 1, maxX - 1, maxZ - 1,
                ShipwrightSetting.SHIPWRIGHT_INK_GAUGE_EMPTY);
        fillPlan(shipwrightSessionInstance, minX + 1, waterZ, maxX - 1, maxZ - 1,
                ShipwrightSetting.SHIPWRIGHT_INK_GAUGE_WATER);
    }

    // Hand \\

    private void drawHand(ShipwrightSessionInstance shipwrightSessionInstance) {

        ShipPickStruct hoverShipPickStruct = shipwrightSessionInstance.getHover();

        if (!hoverShipPickStruct.isEmpty()) {
            outlineFootprint(shipwrightSessionInstance, hoverShipPickStruct,
                    ShipwrightSetting.SHIPWRIGHT_INK_HIGHLIGHT);
            return;
        }

        int x = ShipwrightEditBranch.toSheetX(shipwrightSessionInstance.getCursorU());
        int z = ShipwrightEditBranch.toSheetZ(shipwrightSessionInstance.getCursorV());
        int option = shipwrightEditBranch.getHeldOption(shipwrightSessionInstance);

        if (x < 0 || x >= ShipwrightSetting.SHIP_SHEET_LENGTH || z < 0 || z >= ShipwrightSetting.SHIP_SHEET_BREADTH
                || option == EngineSetting.INDEX_NOT_FOUND
                        && shipwrightSessionInstance.getTool() != ShipwrightTool.MASTS
                || shipwrightSessionInstance.getTool().isChosenAtOnce())
            return;

        int cell = shipwrightEditBranch.resolvePlacementCell(shipwrightSessionInstance, x, z);

        shipwrightInspectBranch.resolveFootprint(shipwrightSessionInstance, shipwrightSessionInstance.getTool(), option,
                cell, footprintShipPickStruct);
        drawGlyph(shipwrightSessionInstance, shipwrightSessionInstance.getTool(), option,
                ShipCellUtility.unpackSpin(cell), footprintShipPickStruct, true);
    }

    // Glyphs \\

    private void drawGlyph(
            ShipwrightSessionInstance shipwrightSessionInstance,
            ShipwrightTool tool,
            int option,
            int spin,
            ShipPickStruct footprintShipPickStruct,
            boolean ghost) {

        int ghostColor = shipwrightSessionInstance.getPlacementProblem().isEmpty()
                ? ShipwrightSetting.SHIPWRIGHT_INK_GHOST
                : ShipwrightSetting.SHIPWRIGHT_INK_GHOST_BLOCKED;

        if (tool == ShipwrightTool.STAIRS
                && (option == ShipClimb.STAIR.ordinal() || option == ShipClimb.RAMP.ordinal())) {
            drawStair(shipwrightSessionInstance, footprintShipPickStruct, spin, ghost, ghostColor);
            return;
        }

        if (tool == ShipwrightTool.STAIRS) {
            drawLadder(shipwrightSessionInstance, footprintShipPickStruct, spin,
                    ghost ? ghostColor : option == ShipClimb.BOARDING.ordinal()
                    ? ShipwrightSetting.SHIPWRIGHT_INK_BOARDING : ShipwrightSetting.SHIPWRIGHT_INK_LADDER);
            return;
        }

        if (tool == ShipwrightTool.OPENINGS && ShipOpening.VALUES[option].isFloor()) {
            drawGrating(shipwrightSessionInstance, footprintShipPickStruct, spin,
                    ghost ? ghostColor : resolveFloorInk(ShipOpening.VALUES[option]));
            return;
        }

        if (tool == ShipwrightTool.OPENINGS && option == ShipOpening.WINDOW.ordinal()) {
            fillFootprint(shipwrightSessionInstance, footprintShipPickStruct,
                    ghost ? ghostColor : ShipwrightSetting.SHIPWRIGHT_INK_WINDOW);
            crossFootprint(shipwrightSessionInstance, footprintShipPickStruct, ShipwrightSetting.SHIPWRIGHT_INK_PANE);
            return;
        }

        fillFootprint(shipwrightSessionInstance, footprintShipPickStruct,
                ghost ? ghostColor : resolveItemInk(tool, option));
        outlineFootprint(shipwrightSessionInstance, footprintShipPickStruct, ShipwrightSetting.SHIPWRIGHT_INK_OUTLINE);

        if (tool != ShipwrightTool.MASTS)
            edgeFootprint(shipwrightSessionInstance, footprintShipPickStruct, spin,
                    ShipwrightSetting.SHIPWRIGHT_INK_FACING);
    }

    private static int resolveFloorInk(ShipOpening opening) {
        return switch (opening) {
            case GRATE -> ShipwrightSetting.SHIPWRIGHT_INK_GRATE;
            case GLASS -> ShipwrightSetting.SHIPWRIGHT_INK_GLASS_FLOOR;
            default -> ShipwrightSetting.SHIPWRIGHT_INK_HATCH;
        };
    }

    private int resolveItemInk(ShipwrightTool tool, int option) {

        if (tool == ShipwrightTool.OPENINGS)
            return option == ShipOpening.PLATFORM.ordinal()
                    ? ShipwrightSetting.SHIPWRIGHT_INK_PLATFORM
                    : ShipwrightSetting.SHIPWRIGHT_INK_DOOR;

        if (tool == ShipwrightTool.MASTS)
            return ShipwrightSetting.SHIPWRIGHT_INK_MAST;

        if (option == ShipwrightSetting.SHIPWRIGHT_ITEM_HELM || option == ShipwrightSetting.SHIPWRIGHT_ITEM_CAPSTAN
                || option == ShipwrightSetting.SHIPWRIGHT_ITEM_CONSOLE)
            return ShipwrightSetting.SHIPWRIGHT_INK_FITTING;

        if (option == ShipMachine.ENVELOPE.toItem())
            return ShipwrightSetting.SHIPWRIGHT_INK_ENVELOPE;

        if (ShipMachine.ofItem(option) != null)
            return ShipwrightSetting.SHIPWRIGHT_INK_MACHINE;

        if (option == shipwrightManager.findItemIndex(ShipwrightSetting.SHIP_CANNON_FURNISHING))
            return ShipwrightSetting.SHIPWRIGHT_INK_CANNON;

        return ShipwrightSetting.SHIPWRIGHT_INK_FURNITURE;
    }

    private void drawStair(ShipwrightSessionInstance shipwrightSessionInstance, ShipPickStruct footprintShipPickStruct,
            int spin, boolean ghost,
            int ghostColor) {

        int scale = ShipwrightSetting.SHIPWRIGHT_INK_SCALE;
        int stepX = ShipCellUtility.stepX(spin);
        int stepZ = ShipCellUtility.stepZ(spin);
        int run = Math.max(1, (stepX != 0 ? footprintShipPickStruct.getMaxX() - footprintShipPickStruct.getMinX()
                : footprintShipPickStruct.getMaxZ() - footprintShipPickStruct.getMinZ()) - 1);

        for (int z = footprintShipPickStruct.getMinZ(); z < footprintShipPickStruct.getMaxZ(); z++)
            for (int x = footprintShipPickStruct.getMinX(); x < footprintShipPickStruct.getMaxX(); x++) {

                int step = stepX > 0 ? x - footprintShipPickStruct.getMinX()
                        : stepX < 0 ? footprintShipPickStruct.getMaxX() - 1 - x
                                : stepZ > 0 ? z - footprintShipPickStruct.getMinZ()
                                        : footprintShipPickStruct.getMaxZ() - 1 - z;
                int color = ghost ? ghostColor : blendInk(ShipwrightSetting.SHIPWRIGHT_INK_STAIR_LOW,
                        ShipwrightSetting.SHIPWRIGHT_INK_STAIR_HIGH, (float) step / run);
                int texelX = (ShipwrightSetting.SHIP_AFT_MARGIN + x) * scale;
                int texelZ = z * scale;

                fillPlan(shipwrightSessionInstance, texelX, texelZ, texelX + scale, texelZ + scale, color);

                int treadX = stepX > 0 ? texelX : stepX < 0 ? texelX + scale - 1 : texelX;
                int treadZ = stepZ > 0 ? texelZ : stepZ < 0 ? texelZ + scale - 1 : texelZ;

                fillPlan(shipwrightSessionInstance, treadX, treadZ, stepX != 0 ? treadX + 1 : texelX + scale,
                        stepZ != 0 ? treadZ + 1 : texelZ + scale, ShipwrightSetting.SHIPWRIGHT_INK_TREAD);
            }

        edgeFootprint(shipwrightSessionInstance, footprintShipPickStruct, spin,
                ShipwrightSetting.SHIPWRIGHT_INK_FACING);
    }

    private void drawLadder(
            ShipwrightSessionInstance shipwrightSessionInstance,
            ShipPickStruct footprintShipPickStruct,
            int spin,
            int color) {

        int scale = ShipwrightSetting.SHIPWRIGHT_INK_SCALE;
        int minX = (ShipwrightSetting.SHIP_AFT_MARGIN + footprintShipPickStruct.getMinX()) * scale;
        int minZ = footprintShipPickStruct.getMinZ() * scale;
        int maxX = (ShipwrightSetting.SHIP_AFT_MARGIN + footprintShipPickStruct.getMaxX()) * scale;
        int maxZ = footprintShipPickStruct.getMaxZ() * scale;
        boolean alongX = ShipCellUtility.stepX(spin) != 0;
        int rung = ShipwrightSetting.SHIPWRIGHT_INK_RUNG;

        fillPlan(shipwrightSessionInstance, minX, minZ, maxX, maxZ, color);

        if (alongX) {

            fillPlan(shipwrightSessionInstance, minX, minZ, maxX, minZ + 1, rung);
            fillPlan(shipwrightSessionInstance, minX, maxZ - 1, maxX, maxZ, rung);

            for (int x = minX + 1; x < maxX; x += ShipwrightSetting.SHIPWRIGHT_INK_RUNG_PITCH)
                fillPlan(shipwrightSessionInstance, x, minZ, x + 1, maxZ, rung);

            return;
        }

        fillPlan(shipwrightSessionInstance, minX, minZ, minX + 1, maxZ, rung);
        fillPlan(shipwrightSessionInstance, maxX - 1, minZ, maxX, maxZ, rung);

        for (int z = minZ + 1; z < maxZ; z += ShipwrightSetting.SHIPWRIGHT_INK_RUNG_PITCH)
            fillPlan(shipwrightSessionInstance, minX, z, maxX, z + 1, rung);
    }

    private void drawGrating(
            ShipwrightSessionInstance shipwrightSessionInstance,
            ShipPickStruct footprintShipPickStruct,
            int hinge,
            int color) {

        int scale = ShipwrightSetting.SHIPWRIGHT_INK_SCALE;
        int minX = (ShipwrightSetting.SHIP_AFT_MARGIN + footprintShipPickStruct.getMinX()) * scale;
        int minZ = footprintShipPickStruct.getMinZ() * scale;
        int maxX = (ShipwrightSetting.SHIP_AFT_MARGIN + footprintShipPickStruct.getMaxX()) * scale;
        int maxZ = footprintShipPickStruct.getMaxZ() * scale;

        fillPlan(shipwrightSessionInstance, minX, minZ, maxX, maxZ, color);

        for (int x = minX; x < maxX; x += ShipwrightSetting.SHIPWRIGHT_INK_GRATING_PITCH)
            fillPlan(shipwrightSessionInstance, x, minZ, x + 1, maxZ, ShipwrightSetting.SHIPWRIGHT_INK_GRATING);

        for (int z = minZ; z < maxZ; z += ShipwrightSetting.SHIPWRIGHT_INK_GRATING_PITCH)
            fillPlan(shipwrightSessionInstance, minX, z, maxX, z + 1, ShipwrightSetting.SHIPWRIGHT_INK_GRATING);

        edgeFootprint(shipwrightSessionInstance, footprintShipPickStruct, hinge,
                ShipwrightSetting.SHIPWRIGHT_INK_HINGE);
    }

    // Footprints \\

    private void fillFootprint(
            ShipwrightSessionInstance shipwrightSessionInstance,
            ShipPickStruct footprintShipPickStruct,
            int color) {

        int scale = ShipwrightSetting.SHIPWRIGHT_INK_SCALE;

        fillPlan(shipwrightSessionInstance,
                (ShipwrightSetting.SHIP_AFT_MARGIN + footprintShipPickStruct.getMinX()) * scale,
                footprintShipPickStruct.getMinZ() * scale,
                (ShipwrightSetting.SHIP_AFT_MARGIN + footprintShipPickStruct.getMaxX()) * scale,
                footprintShipPickStruct.getMaxZ() * scale, color);
    }

    private void outlineFootprint(
            ShipwrightSessionInstance shipwrightSessionInstance,
            ShipPickStruct footprintShipPickStruct,
            int color) {

        int scale = ShipwrightSetting.SHIPWRIGHT_INK_SCALE;
        int minX = (ShipwrightSetting.SHIP_AFT_MARGIN + footprintShipPickStruct.getMinX()) * scale;
        int minZ = footprintShipPickStruct.getMinZ() * scale;
        int maxX = (ShipwrightSetting.SHIP_AFT_MARGIN + footprintShipPickStruct.getMaxX()) * scale;
        int maxZ = footprintShipPickStruct.getMaxZ() * scale;

        fillPlan(shipwrightSessionInstance, minX, minZ, maxX, minZ + 1, color);
        fillPlan(shipwrightSessionInstance, minX, maxZ - 1, maxX, maxZ, color);
        fillPlan(shipwrightSessionInstance, minX, minZ, minX + 1, maxZ, color);
        fillPlan(shipwrightSessionInstance, maxX - 1, minZ, maxX, maxZ, color);
    }

    private void edgeFootprint(
            ShipwrightSessionInstance shipwrightSessionInstance,
            ShipPickStruct footprintShipPickStruct,
            int spin,
            int color) {

        int scale = ShipwrightSetting.SHIPWRIGHT_INK_SCALE;
        int minX = (ShipwrightSetting.SHIP_AFT_MARGIN + footprintShipPickStruct.getMinX()) * scale;
        int minZ = footprintShipPickStruct.getMinZ() * scale;
        int maxX = (ShipwrightSetting.SHIP_AFT_MARGIN + footprintShipPickStruct.getMaxX()) * scale;
        int maxZ = footprintShipPickStruct.getMaxZ() * scale;
        int stepX = ShipCellUtility.stepX(spin);
        int stepZ = ShipCellUtility.stepZ(spin);

        fillPlan(shipwrightSessionInstance,
                stepX > 0 ? maxX - 1 : minX, stepZ > 0 ? maxZ - 1 : minZ,
                stepX < 0 ? minX + 1 : maxX, stepZ < 0 ? minZ + 1 : maxZ, color);
    }

    private void crossFootprint(
            ShipwrightSessionInstance shipwrightSessionInstance,
            ShipPickStruct footprintShipPickStruct,
            int color) {

        int scale = ShipwrightSetting.SHIPWRIGHT_INK_SCALE;
        int minX = (ShipwrightSetting.SHIP_AFT_MARGIN + footprintShipPickStruct.getMinX()) * scale;
        int minZ = footprintShipPickStruct.getMinZ() * scale;
        int maxX = (ShipwrightSetting.SHIP_AFT_MARGIN + footprintShipPickStruct.getMaxX()) * scale;
        int maxZ = footprintShipPickStruct.getMaxZ() * scale;
        int middleX = (minX + maxX) / EngineSetting.HALVES_PER_WHOLE;
        int middleZ = (minZ + maxZ) / EngineSetting.HALVES_PER_WHOLE;

        fillPlan(shipwrightSessionInstance, middleX, minZ, middleX + 1, maxZ, color);
        fillPlan(shipwrightSessionInstance, minX, middleZ, maxX, middleZ + 1, color);
    }

    private static int blendInk(int from, int to, float share) {

        int blended = 0;

        for (int shift = 0; shift < Integer.SIZE; shift += Byte.SIZE) {

            int a = (from >>> shift) & EngineSetting.PACKED_COLOR_CHANNEL_MASK;
            int b = (to >>> shift) & EngineSetting.PACKED_COLOR_CHANNEL_MASK;

            blended |= Math.round(a + (b - a) * share) << shift;
        }

        return blended;
    }

    // Views \\

    void drawViews(ShipwrightSessionInstance shipwrightSessionInstance) {

        ShipLayoutStruct shipLayoutStruct = shipwrightSessionInstance.getLayout();
        ObjectArrayList<VehiclePartStruct> parts = shipLayoutStruct.getParts();
        int maxX = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int maxY = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int maxZ = ShipwrightSetting.SHIP_SHEET_BREADTH * ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;

        for (int i = 0; i < parts.size(); i++) {
            maxX = Math.max(maxX, parts.get(i).getMaxX());
            maxY = Math.max(maxY, parts.get(i).getMaxY());
            maxZ = Math.max(maxZ, parts.get(i).getMaxZ());
        }

        int scale = Math.max(ShipwrightSetting.SHIPWRIGHT_VIEW_SUB_VOXELS, Math.max(
                ceilDivide(maxX, ShipwrightSetting.SHIPWRIGHT_SIDE_TEXELS_X),
                Math.max(ceilDivide(maxY, ShipwrightSetting.SHIPWRIGHT_SIDE_TEXELS_Y),
                        ceilDivide(maxZ, ShipwrightSetting.SHIPWRIGHT_TOP_TEXELS_Y))));
        int width = ceilDivide(maxX, scale);
        int sideHeight = ceilDivide(maxY, scale);
        int topHeight = ceilDivide(maxZ, scale);

        shipwrightSessionInstance.setViewSizes(width, sideHeight, width, topHeight);

        drawSide(shipwrightSessionInstance, shipLayoutStruct, scale, width, sideHeight, maxZ);
        drawTop(shipwrightSessionInstance, shipLayoutStruct, scale, width, topHeight, maxY, maxZ);
    }

    private void drawSide(ShipwrightSessionInstance shipwrightSessionInstance, ShipLayoutStruct shipLayoutStruct,
            int scale, int width,
            int height, int maxZ) {

        byte[] pixels = shipwrightSessionInstance.getSidePixels();
        int waterline = shipLayoutStruct.isAfloat()
                ? Math.round(shipLayoutStruct.getDraft() * EngineSetting.SUB_VOXEL_RESOLUTION / scale) : 0;

        Arrays.fill(pixels, 0, width * height * EngineSetting.COLOR_CHANNEL_COUNT, (byte) 0);
        Arrays.fill(depthScratch, 0, width * height, Integer.MIN_VALUE);

        for (int v = 0; v < Math.min(waterline, height); v++)
            for (int u = 0; u < width; u++)
                writePixel(pixels, width, u, v, ShipwrightSetting.SHIPWRIGHT_COLOR_SEA);

        ObjectArrayList<VehiclePartStruct> parts = shipLayoutStruct.getParts();

        for (int i = 0; i < parts.size(); i++)
            if (parts.get(i).getRole() == VehiclePartRole.SAIL)
                drawSailPlan(pixels, width, height, scale, parts.get(i));

        for (int i = 0; i < parts.size(); i++) {

            VehiclePartStruct vehiclePartStruct = parts.get(i);
            int color = resolveMaterialColor(vehiclePartStruct.getTextureName());

            for (int box = 0; box < vehiclePartStruct.getBoxCount(); box++)
                fillBox(pixels, width, height, scale,
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_X),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Y),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_X),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Y),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Z),
                        shadeColor(color, vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Z), maxZ));

            drawQuads(pixels, width, height, scale, vehiclePartStruct, false, maxZ,
                    shadeColor(color, vehiclePartStruct.getMaxZ(), maxZ));
        }

        for (int slot = 0; slot < shipLayoutStruct.getCargoCount(); slot++)
            fillBox(pixels, width, height, scale,
                    shipLayoutStruct.getCargoBound(slot, EngineSetting.BOX_MIN_X),
                    shipLayoutStruct.getCargoBound(slot, EngineSetting.BOX_MIN_Y),
                    shipLayoutStruct.getCargoBound(slot, EngineSetting.BOX_MAX_X),
                    shipLayoutStruct.getCargoBound(slot, EngineSetting.BOX_MAX_Y),
                    shipLayoutStruct.getCargoBound(slot, EngineSetting.BOX_MAX_Z),
                    shadeColor(ShipwrightSetting.SHIPWRIGHT_COLOR_CARGO,
                            shipLayoutStruct.getCargoBound(slot, EngineSetting.BOX_MAX_Z), maxZ));

        if (waterline > 0 && waterline < height)
            for (int u = 0; u < width; u++)
                writePixel(pixels, width, u, waterline, ShipwrightSetting.SHIPWRIGHT_COLOR_WATERLINE);
    }

    private void drawTop(ShipwrightSessionInstance shipwrightSessionInstance, ShipLayoutStruct shipLayoutStruct,
            int scale, int width,
            int height, int maxY, int maxZ) {

        byte[] pixels = shipwrightSessionInstance.getTopPixels();

        Arrays.fill(pixels, 0, width * height * EngineSetting.COLOR_CHANNEL_COUNT, (byte) 0);
        Arrays.fill(depthScratch, 0, width * height, Integer.MIN_VALUE);

        ObjectArrayList<VehiclePartStruct> parts = shipLayoutStruct.getParts();

        for (int i = 0; i < parts.size(); i++) {

            VehiclePartStruct vehiclePartStruct = parts.get(i);
            int color = resolveMaterialColor(vehiclePartStruct.getTextureName());

            for (int box = 0; box < vehiclePartStruct.getBoxCount(); box++)
                fillBox(pixels, width, height, scale,
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_X),
                        maxZ - vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Z),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_X),
                        maxZ - vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Z),
                        vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Y),
                        shadeColor(color, vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Y), maxY));

            drawQuads(pixels, width, height, scale, vehiclePartStruct, true, maxZ,
                    shadeColor(color, vehiclePartStruct.getMaxY(), maxY));
        }

        for (int slot = 0; slot < shipLayoutStruct.getCargoCount(); slot++)
            fillBox(pixels, width, height, scale,
                    shipLayoutStruct.getCargoBound(slot, EngineSetting.BOX_MIN_X),
                    maxZ - shipLayoutStruct.getCargoBound(slot, EngineSetting.BOX_MAX_Z),
                    shipLayoutStruct.getCargoBound(slot, EngineSetting.BOX_MAX_X),
                    maxZ - shipLayoutStruct.getCargoBound(slot, EngineSetting.BOX_MIN_Z),
                    shipLayoutStruct.getCargoBound(slot, EngineSetting.BOX_MAX_Y),
                    shadeColor(ShipwrightSetting.SHIPWRIGHT_COLOR_CARGO,
                            shipLayoutStruct.getCargoBound(slot, EngineSetting.BOX_MAX_Y), maxY));
    }

    private void drawSailPlan(
            byte[] pixels,
            int width,
            int height,
            int scale,
            VehiclePartStruct sailVehiclePartStruct) {

        int middle = (sailVehiclePartStruct.getMinX() + sailVehiclePartStruct.getMaxX())
                / EngineSetting.HALVES_PER_WHOLE;
        int half = Math.round((sailVehiclePartStruct.getMaxZ() - sailVehiclePartStruct.getMinZ()) * EngineSetting.HALF
                * ShipwrightSetting.SHIPWRIGHT_SAIL_PLAN_SHARE);

        fillBox(pixels, width, height, scale, middle - half, sailVehiclePartStruct.getMinY(), middle + half,
                sailVehiclePartStruct.getMaxY(),
                Integer.MIN_VALUE + 1, ShipwrightSetting.SHIPWRIGHT_COLOR_SAIL_PLAN);
    }

    private void drawQuads(
            byte[] pixels,
            int width,
            int height,
            int scale,
            VehiclePartStruct vehiclePartStruct,
            boolean fromAbove,
            int maxZ,
            int color) {

        int depth = fromAbove ? vehiclePartStruct.getMaxY() : vehiclePartStruct.getMaxZ();

        for (int quad = 0; quad < vehiclePartStruct.getQuadCount(); quad++)
            for (int corner = 0; corner < RenderSetting.QUAD_VERTEX_COUNT; corner++) {

                int next = (corner + 1) % RenderSetting.QUAD_VERTEX_COUNT;

                drawLine(pixels, width, height, depth, color,
                        vehiclePartStruct.getQuadCorner(quad, corner, EngineSetting.AXIS_X) / scale,
                        resolveViewV(vehiclePartStruct, quad, corner, fromAbove, maxZ) / scale,
                        vehiclePartStruct.getQuadCorner(quad, next, EngineSetting.AXIS_X) / scale,
                        resolveViewV(vehiclePartStruct, quad, next, fromAbove, maxZ) / scale);
            }
    }

    private int resolveViewV(VehiclePartStruct vehiclePartStruct, int quad, int corner, boolean fromAbove, int maxZ) {
        return fromAbove
                ? maxZ - vehiclePartStruct.getQuadCorner(quad, corner, EngineSetting.AXIS_Z)
                : vehiclePartStruct.getQuadCorner(quad, corner, EngineSetting.AXIS_Y);
    }

    private void drawLine(byte[] pixels, int width, int height, int depth, int color, int u0, int v0, int u1,
            int v1) {

        int steps = Math.max(1, Math.max(Math.abs(u1 - u0), Math.abs(v1 - v0)));

        for (int step = 0; step <= steps; step++) {

            int u = u0 + (u1 - u0) * step / steps;
            int v = v0 + (v1 - v0) * step / steps;

            if (u < 0 || v < 0 || u >= width || v >= height || depthScratch[u + v * width] > depth)
                continue;

            depthScratch[u + v * width] = depth;
            writePixel(pixels, width, u, v, color);
        }
    }

    private void fillBox(
            byte[] pixels,
            int width,
            int height,
            int scale,
            int minU,
            int minV,
            int maxU,
            int maxV,
            int depth,
            int color) {

        int startU = Math.max(0, minU / scale);
        int startV = Math.max(0, minV / scale);
        int endU = Math.min(width, Math.max(startU + 1, ceilDivide(maxU, scale)));
        int endV = Math.min(height, Math.max(startV + 1, ceilDivide(maxV, scale)));

        for (int v = startV; v < endV; v++)
            for (int u = startU; u < endU; u++) {

                int index = u + v * width;

                if (depthScratch[index] > depth)
                    continue;

                depthScratch[index] = depth;
                writePixel(pixels, width, u, v, color);
            }
    }

    private int resolveMaterialColor(String textureName) {

        for (int i = 0; i < ShipwrightSetting.SHIP_MATERIAL_TEXTURES.length; i++)
            if (ShipwrightSetting.SHIP_MATERIAL_TEXTURES[i].equals(textureName))
                return ShipwrightSetting.SHIPWRIGHT_VIEW_COLORS[i];

        return ShipwrightSetting.SHIPWRIGHT_COLOR_DEFAULT;
    }

    private int shadeColor(int color, int depth, int maxDepth) {

        float shade = Math.max(ShipwrightSetting.SHIPWRIGHT_VIEW_SHADE_FAR, Math.min(1f,
                ShipwrightSetting.SHIPWRIGHT_VIEW_SHADE_FAR
                        + (1f - ShipwrightSetting.SHIPWRIGHT_VIEW_SHADE_FAR) * depth / Math.max(1, maxDepth)));
        int red = Math.round(((color >>> EngineSetting.RGBA_RED_SHIFT) & EngineSetting.PACKED_COLOR_CHANNEL_MASK)
                * shade);
        int green = Math.round(((color >>> EngineSetting.RGBA_GREEN_SHIFT) & EngineSetting.PACKED_COLOR_CHANNEL_MASK)
                * shade);
        int blue = Math.round(((color >>> EngineSetting.RGBA_BLUE_SHIFT) & EngineSetting.PACKED_COLOR_CHANNEL_MASK)
                * shade);

        return (red << EngineSetting.RGBA_RED_SHIFT) | (green << EngineSetting.RGBA_GREEN_SHIFT)
                | (blue << EngineSetting.RGBA_BLUE_SHIFT) | (color & EngineSetting.PACKED_COLOR_CHANNEL_MASK);
    }

    // Texels \\

    private void fillOctant(ShipwrightSessionInstance shipwrightSessionInstance, int x, int z, int color) {

        int scale = ShipwrightSetting.SHIPWRIGHT_INK_SCALE;

        fillPlan(shipwrightSessionInstance, x * scale, z * scale, (x + 1) * scale, (z + 1) * scale, color);
    }

    private void fillPlan(
            ShipwrightSessionInstance shipwrightSessionInstance,
            int minX,
            int minZ,
            int maxX,
            int maxZ,
            int color) {

        int width = shipwrightSessionInstance.getSheetWidth() * ShipwrightSetting.SHIPWRIGHT_INK_SCALE;
        int height = shipwrightSessionInstance.getSheetHeight() * ShipwrightSetting.SHIPWRIGHT_INK_SCALE;

        for (int z = Math.max(0, minZ); z < Math.min(height, maxZ); z++)
            for (int x = Math.max(0, minX); x < Math.min(width, maxX); x++)
                writePixel(shipwrightSessionInstance.getSheetPixels(), width, x, height - 1 - z, color);
    }

    private void writePixel(byte[] pixels, int width, int u, int v, int color) {

        int index = (u + v * width) * EngineSetting.COLOR_CHANNEL_COUNT;

        pixels[index + EngineSetting.RGBA_RED_OFFSET] = (byte) (color >>> EngineSetting.RGBA_RED_SHIFT);
        pixels[index + EngineSetting.RGBA_GREEN_OFFSET] = (byte) (color >>> EngineSetting.RGBA_GREEN_SHIFT);
        pixels[index + EngineSetting.RGBA_BLUE_OFFSET] = (byte) (color >>> EngineSetting.RGBA_BLUE_SHIFT);
        pixels[index + EngineSetting.RGBA_ALPHA_OFFSET] = (byte) color;
    }

    // Utility \\

    private static int ceilDivide(int value, int divisor) {
        return (value + divisor - 1) / divisor;
    }
}

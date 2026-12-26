package application.bootstrap.shipwrightpipeline.shipwright;

import java.util.Arrays;

import application.bootstrap.craftingpipeline.drafting.DraftBlueprintStruct;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.util.ShipCellUtility;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCategory;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntArrays;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShipBlueprintStruct extends DraftBlueprintStruct<ShipBlueprintStruct> {

    /*
     * A vehicle as it is drawn at the drafting table, everything its file keeps, the category it is drawn and built as,
     * the style it is dressed in and the designs laid on its sails and its flag. A ship is a stack of decks from the
     * bottom up, each drawn as its outline: how many octants it reaches out from the centre line at every octant along
     * the sheet, on each side, drawn mirrored to both sides or, as a porch, to one. The waist is cut through a deck's
     * floor octant by octant and a roof laid over its open floor the same way, each kept sorted, every octant with its
     * mirror or alone. Walls, half walls, railings, lips, doors, windows, hatches, grates, glass floors, gun platforms,
     * stairs, ladders, boarding ladders and furniture stand on a deck at an octant along the length and across the full
     * breadth, never mirrored, each packed through ShipCellUtility with its deck as its level; walls, half walls,
     * railings and lips are kept sorted and a place holds at most one of them. Every drive (inboard and outboard
     * motors, fans and the envelope) stands on a deck the same way, kept sorted by kind. The helm, the console and the
     * capstan are one placement each, and masts stand on the centre line kept from the stern forward. Copied whole for
     * undo; every list writes in a fixed order, so saving an unchanged blueprint writes the same bytes.
     */

    // Identity
    private String shipName;
    private String displayName;
    private VehicleCategory category;

    // Style
    private String styleName;

    // Design
    private final String[] designNames;

    // Outlines
    private final byte[] outlines;
    private int deckCount;

    // Waists
    private final IntArrayList waists;

    // Roofs
    private final IntArrayList roofs;

    // Walls
    private final IntArrayList walls;
    private final IntArrayList halfWalls;
    private final IntArrayList railings;
    private final IntArrayList lips;
    private final IntArrayList doors;
    private final IntArrayList windows;
    private final IntArrayList hatches;
    private final IntArrayList grates;
    private final IntArrayList glassFloors;
    private final IntArrayList gunPlatforms;
    private final IntArrayList stairs;
    private final IntArrayList ladders;
    private final IntArrayList boardingLadders;
    private final IntArrayList ramps;

    // Machines
    private final IntArrayList[] machines;

    // Helm
    private int helm;
    private int console;
    private int capstan;

    // Furniture
    private final ObjectArrayList<ShipFurnitureStruct> furniture;

    // Masts
    private final ObjectArrayList<ShipMastStruct> masts;

    // Constructor \\

    public ShipBlueprintStruct() {

        // Identity
        this.shipName = ShipwrightSetting.SHIP_NAME_NONE;
        this.displayName = ShipwrightSetting.SHIP_NAME_NONE;
        this.category = VehicleCategory.SHIP;

        // Style
        this.styleName = ShipwrightSetting.SHIP_STYLE_AS_BUILT;

        // Designs
        this.designNames = new String[ShipDesignTarget.VALUES.length];
        Arrays.fill(designNames, VehicleSetting.VEHICLE_DESIGN_NONE);

        // Decks
        this.outlines = new byte[ShipwrightSetting.SHIP_SIDE_COUNT * ShipwrightSetting.SHIP_MAX_DECKS
                * ShipwrightSetting.SHIP_SHEET_LENGTH];
        this.deckCount = 1;

        // Waist
        this.waists = new IntArrayList();

        // Roofs
        this.roofs = new IntArrayList();

        // Rooms
        this.walls = new IntArrayList();
        this.halfWalls = new IntArrayList();
        this.railings = new IntArrayList();
        this.lips = new IntArrayList();
        this.doors = new IntArrayList();
        this.windows = new IntArrayList();
        this.hatches = new IntArrayList();
        this.grates = new IntArrayList();
        this.glassFloors = new IntArrayList();
        this.gunPlatforms = new IntArrayList();
        this.stairs = new IntArrayList();
        this.ladders = new IntArrayList();
        this.boardingLadders = new IntArrayList();
        this.ramps = new IntArrayList();

        // Machines
        this.machines = new IntArrayList[ShipMachine.VALUES.length];

        for (int i = 0; i < machines.length; i++)
            machines[i] = new IntArrayList();

        // Fittings
        this.helm = ShipwrightSetting.SHIP_CELL_NONE;
        this.console = ShipwrightSetting.SHIP_CELL_NONE;
        this.capstan = ShipwrightSetting.SHIP_CELL_NONE;

        // Furniture
        this.furniture = new ObjectArrayList<>();

        // Masts
        this.masts = new ObjectArrayList<>();
    }

    @Override
    public ShipBlueprintStruct copy() {

        ShipBlueprintStruct copyShipBlueprintStruct = new ShipBlueprintStruct();

        copyShipBlueprintStruct.set(this);

        return copyShipBlueprintStruct;
    }

    // Takes on everything another blueprint holds
    @Override
    public void set(ShipBlueprintStruct otherShipBlueprintStruct) {

        // Identity
        this.shipName = otherShipBlueprintStruct.shipName;
        this.displayName = otherShipBlueprintStruct.displayName;
        this.category = otherShipBlueprintStruct.category;

        // Style
        this.styleName = otherShipBlueprintStruct.styleName;

        // Designs
        System.arraycopy(otherShipBlueprintStruct.designNames, 0, designNames, 0, designNames.length);

        // Decks
        System.arraycopy(otherShipBlueprintStruct.outlines, 0, outlines, 0, outlines.length);
        this.deckCount = otherShipBlueprintStruct.deckCount;

        // Waist
        copyCells(otherShipBlueprintStruct.waists, waists);

        // Roofs
        copyCells(otherShipBlueprintStruct.roofs, roofs);

        // Rooms
        copyCells(otherShipBlueprintStruct.walls, walls);
        copyCells(otherShipBlueprintStruct.halfWalls, halfWalls);
        copyCells(otherShipBlueprintStruct.railings, railings);
        copyCells(otherShipBlueprintStruct.lips, lips);
        copyCells(otherShipBlueprintStruct.doors, doors);
        copyCells(otherShipBlueprintStruct.windows, windows);
        copyCells(otherShipBlueprintStruct.hatches, hatches);
        copyCells(otherShipBlueprintStruct.grates, grates);
        copyCells(otherShipBlueprintStruct.glassFloors, glassFloors);
        copyCells(otherShipBlueprintStruct.gunPlatforms, gunPlatforms);
        copyCells(otherShipBlueprintStruct.stairs, stairs);
        copyCells(otherShipBlueprintStruct.ladders, ladders);
        copyCells(otherShipBlueprintStruct.boardingLadders, boardingLadders);
        copyCells(otherShipBlueprintStruct.ramps, ramps);

        // Machines
        for (int i = 0; i < machines.length; i++)
            copyCells(otherShipBlueprintStruct.machines[i], machines[i]);

        // Fittings
        this.helm = otherShipBlueprintStruct.helm;
        this.console = otherShipBlueprintStruct.console;
        this.capstan = otherShipBlueprintStruct.capstan;

        // Furniture
        furniture.clear();
        furniture.addAll(otherShipBlueprintStruct.furniture);

        // Masts
        masts.clear();

        for (int i = 0; i < otherShipBlueprintStruct.masts.size(); i++)
            masts.add(otherShipBlueprintStruct.masts.get(i).copy());
    }

    private static void copyCells(IntArrayList from, IntArrayList to) {

        to.clear();
        to.addAll(from);
    }

    // Management \\

    public void setShipName(String shipName) {
        this.shipName = shipName;
    }

    @Override
    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public void setCategory(VehicleCategory category) {

        this.category = category;

        for (int i = 0; i < machines.length; i++)
            if (!ShipMachine.VALUES[i].fits(category))
                machines[i].clear();

        for (int i = 0; i < ShipClimb.VALUES.length; i++)
            if (!ShipClimb.VALUES[i].fits(category))
                getClimbs(ShipClimb.VALUES[i]).clear();

        if (!category.isSailed())
            masts.clear();

        if (!category.isOpenDecked())
            this.capstan = ShipwrightSetting.SHIP_CELL_NONE;
    }

    public void setStyleName(String styleName) {
        this.styleName = styleName;
    }

    public void setDesignName(ShipDesignTarget target, String designName) {
        designNames[target.ordinal()] = designName;
    }

    public void setDeckCount(int deckCount) {
        this.deckCount = Math.max(1, Math.min(ShipwrightSetting.SHIP_MAX_DECKS, deckCount));
    }

    public void setHelm(int helm) {
        this.helm = helm;
    }

    public void setConsole(int console) {
        this.console = console;
    }

    public void setCapstan(int capstan) {
        this.capstan = capstan;
    }

    // Decks \\

    public int getOutline(int deck, int x) {
        return Math.max(getOutline(deck, x, ShipwrightSetting.SHIP_SIDE_STARBOARD),
                getOutline(deck, x, ShipwrightSetting.SHIP_SIDE_PORT));
    }

    public int getOutline(int deck, int x, int side) {

        if (deck < 0 || deck >= deckCount || x < 0 || x >= ShipwrightSetting.SHIP_SHEET_LENGTH)
            return 0;

        return outlines[toOutlineIndex(deck, x, side)];
    }

    public void setOutline(int deck, int x, int halfBeam) {

        setOutline(deck, x, ShipwrightSetting.SHIP_SIDE_STARBOARD, halfBeam);
        setOutline(deck, x, ShipwrightSetting.SHIP_SIDE_PORT, halfBeam);
    }

    public void setOutline(int deck, int x, int side, int halfBeam) {

        if (deck < 0 || deck >= deckCount || x < 0 || x >= ShipwrightSetting.SHIP_SHEET_LENGTH)
            return;

        outlines[toOutlineIndex(deck, x, side)] = (byte) Math.max(0,
                Math.min(ShipwrightSetting.SHIP_SHEET_HALF_BREADTH, halfBeam));
    }

    private static int toOutlineIndex(int deck, int x, int side) {
        return (side * ShipwrightSetting.SHIP_MAX_DECKS + deck) * ShipwrightSetting.SHIP_SHEET_LENGTH + x;
    }

    public boolean isOnDeck(int deck, int x, int z) {
        return z >= 0 && z < ShipwrightSetting.SHIP_SHEET_BREADTH
                && ShipCellUtility.toHalfBreadth(z) < getOutline(deck, x, ShipCellUtility.toSide(z));
    }

    public boolean isDeckDrawn(int deck) {

        for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++)
            if (getOutline(deck, x) > 0)
                return true;

        return false;
    }

    public boolean isRaft() {

        if (!hasHull())
            return false;

        for (int deck = 1; deck < deckCount; deck++)
            if (isDeckDrawn(deck))
                return false;

        return true;
    }

    public boolean addDeck() {

        if (deckCount >= ShipwrightSetting.SHIP_MAX_DECKS)
            return false;

        for (int side = 0; side < ShipwrightSetting.SHIP_SIDE_COUNT; side++)
            System.arraycopy(outlines, toOutlineIndex(deckCount - 1, 0, side),
                    outlines, toOutlineIndex(deckCount, 0, side), ShipwrightSetting.SHIP_SHEET_LENGTH);

        deckCount++;

        return true;
    }

    public boolean removeDeck(int deck) {

        if (deckCount <= 1 || deck < 0 || deck >= deckCount)
            return false;

        int length = ShipwrightSetting.SHIP_SHEET_LENGTH;

        for (int side = 0; side < ShipwrightSetting.SHIP_SIDE_COUNT; side++) {
            System.arraycopy(outlines, toOutlineIndex(deck + 1, 0, side), outlines, toOutlineIndex(deck, 0, side),
                    (deckCount - deck - 1) * length);
            Arrays.fill(outlines, toOutlineIndex(deckCount - 1, 0, side), toOutlineIndex(deckCount, 0, side),
                    (byte) 0);
        }

        deckCount--;

        removeDeckCells(waists, deck);
        removeDeckCells(roofs, deck);
        removeDeckCells(walls, deck);
        removeDeckCells(halfWalls, deck);
        removeDeckCells(railings, deck);
        removeDeckCells(lips, deck);
        removeDeckCells(doors, deck);
        removeDeckCells(windows, deck);
        removeDeckCells(hatches, deck);
        removeDeckCells(grates, deck);
        removeDeckCells(glassFloors, deck);
        removeDeckCells(gunPlatforms, deck);
        removeDeckCells(stairs, deck);
        removeDeckCells(ladders, deck);
        removeDeckCells(boardingLadders, deck);
        removeDeckCells(ramps, deck);

        for (int i = 0; i < machines.length; i++)
            removeDeckCells(machines[i], deck);

        this.helm = removeDeckCell(helm, deck);
        this.console = removeDeckCell(console, deck);
        this.capstan = removeDeckCell(capstan, deck);

        for (int i = furniture.size() - 1; i >= 0; i--) {

            ShipFurnitureStruct pieceShipFurnitureStruct = furniture.get(i);
            int cell = removeDeckCell(pieceShipFurnitureStruct.getCell(), deck);

            if (cell == ShipwrightSetting.SHIP_CELL_NONE)
                furniture.remove(i);
            else
                furniture.set(i, new ShipFurnitureStruct(pieceShipFurnitureStruct.getFurnishingName(), cell));
        }

        return true;
    }

    private static void removeDeckCells(IntArrayList cells, int deck) {
        for (int i = cells.size() - 1; i >= 0; i--) {

            int cell = removeDeckCell(cells.getInt(i), deck);

            if (cell == ShipwrightSetting.SHIP_CELL_NONE)
                cells.removeInt(i);
            else
                cells.set(i, cell);
        }
    }

    private static int removeDeckCell(int cell, int deck) {

        if (cell == ShipwrightSetting.SHIP_CELL_NONE)
            return cell;

        int level = ShipCellUtility.unpackLevel(cell);

        if (level == deck)
            return ShipwrightSetting.SHIP_CELL_NONE;

        if (level < deck)
            return cell;

        return ShipCellUtility.pack(level - 1, ShipCellUtility.unpackX(cell), ShipCellUtility.unpackZ(cell),
                ShipCellUtility.unpackSpin(cell));
    }

    public void prunePlacements() {

        pruneCells(waists);
        pruneCells(roofs);
        pruneCells(walls);
        pruneCells(halfWalls);
        pruneCells(railings);
        pruneCells(lips);
        pruneCells(doors);
        pruneCells(windows);
        pruneCells(hatches);
        pruneCells(grates);
        pruneCells(glassFloors);
        pruneCells(gunPlatforms);
        pruneCells(stairs);
        pruneCells(ladders);
        pruneCells(boardingLadders);
        pruneCells(ramps);

        for (int i = 0; i < machines.length; i++)
            pruneCells(machines[i]);

        if (!isCellOnDeck(helm))
            this.helm = ShipwrightSetting.SHIP_CELL_NONE;

        if (!isCellOnDeck(console))
            this.console = ShipwrightSetting.SHIP_CELL_NONE;

        if (!isCellOnDeck(capstan))
            this.capstan = ShipwrightSetting.SHIP_CELL_NONE;

        for (int i = furniture.size() - 1; i >= 0; i--)
            if (!isCellOnDeck(furniture.get(i).getCell()))
                furniture.remove(i);

        for (int i = masts.size() - 1; i >= 0; i--)
            if (findLowestDeck(masts.get(i).getX()) == ShipwrightSetting.SHIP_DECK_NONE)
                masts.remove(i);
    }

    private void pruneCells(IntArrayList cells) {
        for (int i = cells.size() - 1; i >= 0; i--)
            if (!isCellOnDeck(cells.getInt(i)))
                cells.removeInt(i);
    }

    private boolean isCellOnDeck(int cell) {
        return cell == ShipwrightSetting.SHIP_CELL_NONE || isOnDeck(
                ShipCellUtility.unpackLevel(cell), ShipCellUtility.unpackX(cell), ShipCellUtility.unpackZ(cell));
    }

    public int findLowestDeck(int x) {

        for (int deck = 0; deck < deckCount; deck++)
            if (getOutline(deck, x) > 0)
                return deck;

        return ShipwrightSetting.SHIP_DECK_NONE;
    }

    public int findHighestDeck(int x) {

        for (int deck = deckCount - 1; deck >= 0; deck--)
            if (getOutline(deck, x) > 0)
                return deck;

        return ShipwrightSetting.SHIP_DECK_NONE;
    }

    public boolean resolveExtent(int[] bounds) {

        bounds[0] = Integer.MAX_VALUE;
        bounds[1] = Integer.MIN_VALUE;

        for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++)
            if (findLowestDeck(x) != ShipwrightSetting.SHIP_DECK_NONE) {
                bounds[0] = Math.min(bounds[0], x);
                bounds[1] = Math.max(bounds[1], x);
            }

        return bounds[0] <= bounds[1];
    }

    public boolean resolveRun(int deck, int side, int[] bounds) {

        int octants = 0;

        bounds[0] = Integer.MAX_VALUE;
        bounds[1] = Integer.MIN_VALUE;

        for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++)
            if (getOutline(deck, x, side) > 0) {
                bounds[0] = Math.min(bounds[0], x);
                bounds[1] = Math.max(bounds[1], x);
                octants++;
            }

        return octants > 0 && bounds[1] - bounds[0] + 1 == octants;
    }

    // Waist \\

    public boolean hasWaist(int level, int x, int z) {
        return findSorted(waists, ShipCellUtility.pack(level, x, z, 0)) >= 0;
    }

    public void setWaist(int level, int x, int z, boolean cut, boolean mirrored) {
        setMirroredCell(waists, level, x, z, cut, mirrored);
    }

    // Roofs \\

    public boolean hasRoof(int level, int x, int z) {
        return findSorted(roofs, ShipCellUtility.pack(level, x, z, 0)) >= 0;
    }

    public void setRoof(int level, int x, int z, boolean laid, boolean mirrored) {
        setMirroredCell(roofs, level, x, z, laid, mirrored);
    }

    private static void setMirroredCell(IntArrayList cells, int level, int x, int z, boolean kept, boolean mirrored) {

        int halfZ = ShipCellUtility.toHalfBreadth(z);

        if (!mirrored) {
            setSorted(cells, ShipCellUtility.pack(level, x, z, 0), kept);
            return;
        }

        setSorted(cells, ShipCellUtility.pack(level, x, ShipCellUtility.toStarboard(halfZ), 0), kept);
        setSorted(cells, ShipCellUtility.pack(level, x, ShipCellUtility.toPort(halfZ), 0), kept);
    }

    // Walls \\

    public ShipWall getWall(int level, int x, int z) {

        int place = ShipCellUtility.pack(level, x, z, 0);

        if (findSorted(walls, place) >= 0)
            return ShipWall.FULL;

        if (findSorted(halfWalls, place) >= 0)
            return ShipWall.HALF;

        if (findSorted(railings, place) >= 0)
            return ShipWall.RAILING;

        return findSorted(lips, place) >= 0 ? ShipWall.LIP : null;
    }

    public boolean hasWall(int level, int x, int z) {
        return getWall(level, x, z) != null;
    }

    public void setWall(int level, int x, int z, ShipWall wall) {

        int place = ShipCellUtility.pack(level, x, z, 0);

        removeSorted(walls, place);
        removeSorted(halfWalls, place);
        removeSorted(railings, place);
        removeSorted(lips, place);

        if (wall != null)
            setSorted(getWalls(wall), place, true);
    }

    private static void removeSorted(IntArrayList cells, int cell) {
        setSorted(cells, cell, false);
    }

    private static void setSorted(IntArrayList cells, int cell, boolean kept) {

        int index = findSorted(cells, cell);

        if (kept && index < 0)
            cells.add(-index - 1, cell);
        else if (!kept && index >= 0)
            cells.removeInt(index);
    }

    private static int findSorted(IntArrayList cells, int cell) {

        int low = 0;
        int high = cells.size() - 1;

        while (low <= high) {

            int middle = (low + high) >>> 1;
            int value = cells.getInt(middle);

            if (value < cell)
                low = middle + 1;
            else if (value > cell)
                high = middle - 1;
            else
                return middle;
        }

        return -(low + 1);
    }

    // Placements \\

    public static int findPlacement(IntArrayList cells, int cell) {

        int place = ShipCellUtility.toPlace(cell);

        for (int i = 0; i < cells.size(); i++)
            if (ShipCellUtility.toPlace(cells.getInt(i)) == place)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public static void togglePlacement(IntArrayList cells, int cell) {

        int index = findPlacement(cells, cell);

        if (index != EngineSetting.INDEX_NOT_FOUND) {
            cells.removeInt(index);
            return;
        }

        cells.add(cell);
        IntArrays.quickSort(cells.elements(), 0, cells.size());
    }

    // Masts \\

    public boolean canStepMast(int x) {

        if (x < 0 || x + ShipwrightSetting.SHIP_MAST_OCTANTS > ShipwrightSetting.SHIP_SHEET_LENGTH
                || masts.size() >= ShipwrightSetting.SHIP_MAX_MASTS)
            return false;

        for (int i = 0; i < masts.size(); i++)
            if (Math.abs(masts.get(i).getX() - x) < ShipwrightSetting.SHIP_MAST_SPACING_OCTANTS)
                return false;

        return true;
    }

    public int addMast(ShipMastStruct shipMastStruct) {

        int index = 0;

        while (index < masts.size() && masts.get(index).getX() < shipMastStruct.getX())
            index++;

        masts.add(index, shipMastStruct);

        return index;
    }

    // Accessible \\

    public String getShipName() {
        return shipName;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    public VehicleCategory getCategory() {
        return category;
    }

    public String getStyleName() {
        return styleName;
    }

    public String getDesignName(ShipDesignTarget target) {
        return designNames[target.ordinal()];
    }

    public int getDeckCount() {
        return deckCount;
    }

    public boolean hasHull() {
        return isDeckDrawn(0);
    }

    public IntArrayList getWaists() {
        return waists;
    }

    public IntArrayList getRoofs() {
        return roofs;
    }

    public IntArrayList getWalls() {
        return walls;
    }

    public IntArrayList getHalfWalls() {
        return halfWalls;
    }

    public IntArrayList getRailings() {
        return railings;
    }

    public IntArrayList getLips() {
        return lips;
    }

    public IntArrayList getWalls(ShipWall wall) {
        return switch (wall) {
            case HALF -> halfWalls;
            case RAILING -> railings;
            case LIP -> lips;
            default -> walls;
        };
    }

    public IntArrayList getDoors() {
        return doors;
    }

    public IntArrayList getWindows() {
        return windows;
    }

    public IntArrayList getHatches() {
        return hatches;
    }

    public IntArrayList getGrates() {
        return grates;
    }

    public IntArrayList getGlassFloors() {
        return glassFloors;
    }

    public IntArrayList getGunPlatforms() {
        return gunPlatforms;
    }

    public IntArrayList getStairs() {
        return stairs;
    }

    public IntArrayList getLadders() {
        return ladders;
    }

    public IntArrayList getBoardingLadders() {
        return boardingLadders;
    }

    public IntArrayList getRamps() {
        return ramps;
    }

    public int getHelm() {
        return helm;
    }

    public boolean hasHelm() {
        return helm != ShipwrightSetting.SHIP_CELL_NONE;
    }

    public int getConsole() {
        return console;
    }

    public boolean hasConsole() {
        return console != ShipwrightSetting.SHIP_CELL_NONE;
    }

    public boolean isSteered() {
        return hasHelm() || hasConsole();
    }

    public IntArrayList getMachines(ShipMachine shipMachine) {
        return machines[shipMachine.ordinal()];
    }

    public boolean hasMachines() {

        for (int i = 0; i < machines.length; i++)
            if (!machines[i].isEmpty())
                return true;

        return false;
    }

    public int getCapstan() {
        return capstan;
    }

    public boolean hasCapstan() {
        return capstan != ShipwrightSetting.SHIP_CELL_NONE;
    }

    public IntArrayList getOpenings(ShipOpening opening) {
        return switch (opening) {
            case DOOR -> doors;
            case WINDOW -> windows;
            case HATCH -> hatches;
            case GRATE -> grates;
            case GLASS -> glassFloors;
            case PLATFORM -> gunPlatforms;
        };
    }

    public IntArrayList getClimbs(ShipClimb climb) {
        return switch (climb) {
            case STAIR -> stairs;
            case LADDER -> ladders;
            case BOARDING -> boardingLadders;
            case RAMP -> ramps;
        };
    }

    public ObjectArrayList<ShipFurnitureStruct> getFurniture() {
        return furniture;
    }

    public ObjectArrayList<ShipMastStruct> getMasts() {
        return masts;
    }
}

package application.bootstrap.shipwrightpipeline.shipwright;

import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShipLayoutStruct extends StructPackage {

    /*
     * A ship blueprint compiled into what it is built of. Its sections are the hull's half-beam on each side at every
     * layer and octant along the sheet, every layer between two decks blended from the one below to the one above; its
     * octant grid holds every piece laid out in model octants, the sheet standing originX octants in from the grid's
     * aft edge so a rudder fits behind it; its vehicle parts are those pieces merged into boxes and every spar, sail,
     * rope and fitting, in the order they fill the model grid; its cargo is every door and piece of furniture, each
     * with the sub-voxel box it stands in. Every hatch, ramp, grate, glass floor, ladder, boarding ladder, gun-port lid
     * and window pane is kept as the octant box it fills and the quarter turn it faces, laid by the hull and the
     * openings before the grid is merged and built as a part of its own after. It knows how far its anchors drop, how
     * tall each mast rises, how many sails it carries and whether it has a crow's nest, and where its bowsprit's tip
     * reaches; what the ship weighs, the ballast it is trimmed with, the height of its centre of mass and the draft it
     * floats at; how high the sea may rise before it comes aboard; and how long, how broad and how sharp it is at its
     * waterline. A problem in what was built — a stair or a piece of furniture with no room — is kept apart from one in
     * the hull's shape, so a change can be refused for the first and the second only shown. Owned by whoever compiled
     * it and refilled in place each time.
     */

    // Sections
    private final byte[] sections;
    private int sectionLayers;

    // Grid
    private final ShipOctantGridStruct shipOctantGridStruct;
    private int originX;

    // Parts
    private final ObjectArrayList<VehiclePartStruct> parts;

    // Cargo
    private final ObjectArrayList<FurnishingSlotStruct> cargoSlots;
    private final IntArrayList cargoBoxes;

    // Openings
    private final IntArrayList hatchBoxes;
    private final IntArrayList rampBoxes;
    private final IntArrayList grateBoxes;
    private final IntArrayList glassFloorBoxes;
    private final IntArrayList ladderBoxes;
    private final IntArrayList boardingLadderBoxes;
    private final IntArrayList hullLadderBoxes;
    private final IntArrayList hullLandingBoxes;
    private final IntArrayList portBoxes;
    private final IntArrayList paneBoxes;

    // Roofs
    private final IntArrayList roofCells;

    // Masts
    private final IntArrayList mastHeights;
    private final IntArrayList mastSailCounts;
    private final BooleanArrayList mastNests;

    // Bowsprit
    private int bowspritTipX;
    private int bowspritTipY;

    // Mass
    private float structureMass;
    private float ballastMass;
    private float centerOfMassHeight;

    // Draft
    private float draft;
    private boolean flying;
    private float sillHeight;
    private float openingSill;

    // Waterline
    private float waterlineLength;
    private float waterlineBeam;
    private float entryDegrees;

    // Problems
    private String buildProblem;
    private String shapeProblem;

    // Constructor \\

    public ShipLayoutStruct(ShipOctantGridStruct shipOctantGridStruct) {

        // Sections
        this.sections = new byte[ShipwrightSetting.SHIP_SIDE_COUNT * ShipwrightSetting.SHIP_MAX_DECKS
                * ShipwrightSetting.SHIP_DECK_HEIGHT * ShipwrightSetting.SHIP_SHEET_LENGTH];

        // Grid
        this.shipOctantGridStruct = shipOctantGridStruct;

        // Parts
        this.parts = new ObjectArrayList<>();

        // Cargo
        this.cargoSlots = new ObjectArrayList<>();
        this.cargoBoxes = new IntArrayList();

        // Fittings
        this.hatchBoxes = new IntArrayList();
        this.rampBoxes = new IntArrayList();
        this.grateBoxes = new IntArrayList();
        this.glassFloorBoxes = new IntArrayList();
        this.ladderBoxes = new IntArrayList();
        this.boardingLadderBoxes = new IntArrayList();
        this.hullLadderBoxes = new IntArrayList();
        this.hullLandingBoxes = new IntArrayList();
        this.portBoxes = new IntArrayList();
        this.paneBoxes = new IntArrayList();

        // Roofs
        this.roofCells = new IntArrayList();

        // Rig
        this.mastHeights = new IntArrayList();
        this.mastSailCounts = new IntArrayList();
        this.mastNests = new BooleanArrayList();

        // Problems
        this.buildProblem = ShipwrightSetting.SHIP_PROBLEM_NONE;
        this.shapeProblem = ShipwrightSetting.SHIP_PROBLEM_NONE;
    }

    // Management \\

    public void clear(int originX) {

        this.originX = originX;
        this.sectionLayers = 0;
        parts.clear();
        cargoSlots.clear();
        cargoBoxes.clear();
        hatchBoxes.clear();
        rampBoxes.clear();
        grateBoxes.clear();
        glassFloorBoxes.clear();
        ladderBoxes.clear();
        boardingLadderBoxes.clear();
        hullLadderBoxes.clear();
        hullLandingBoxes.clear();
        portBoxes.clear();
        paneBoxes.clear();
        roofCells.clear();
        mastHeights.clear();
        mastSailCounts.clear();
        mastNests.clear();
        this.bowspritTipX = ShipwrightSetting.SHIP_LEVEL_NONE;
        this.bowspritTipY = ShipwrightSetting.SHIP_LEVEL_NONE;
        this.structureMass = 0f;
        this.ballastMass = 0f;
        this.centerOfMassHeight = 0f;
        this.draft = 0f;
        this.flying = false;
        this.sillHeight = 0f;
        this.openingSill = Float.MAX_VALUE;
        this.waterlineLength = 0f;
        this.waterlineBeam = 0f;
        this.entryDegrees = 0f;
        this.buildProblem = ShipwrightSetting.SHIP_PROBLEM_NONE;
        this.shapeProblem = ShipwrightSetting.SHIP_PROBLEM_NONE;
    }

    // Sections \\

    public void setSectionLayers(int sectionLayers) {
        this.sectionLayers = sectionLayers;
    }

    public void setSection(int x, int y, int side, int halfBeam) {
        sections[toSectionIndex(x, y, side)] = (byte) halfBeam;
    }

    public int getSection(int x, int y) {
        return Math.max(getSection(x, y, ShipwrightSetting.SHIP_SIDE_STARBOARD),
                getSection(x, y, ShipwrightSetting.SHIP_SIDE_PORT));
    }

    public int getSection(int x, int y, int side) {

        if (x < 0 || y < 0 || x >= ShipwrightSetting.SHIP_SHEET_LENGTH || y >= sectionLayers)
            return 0;

        return sections[toSectionIndex(x, y, side)];
    }

    private static int toSectionIndex(int x, int y, int side) {
        return (side * ShipwrightSetting.SHIP_MAX_DECKS * ShipwrightSetting.SHIP_DECK_HEIGHT + y)
                * ShipwrightSetting.SHIP_SHEET_LENGTH + x;
    }

    public int getWaterlineSection(int x, int y) {

        for (int depth = 0; depth <= ShipwrightSetting.SHIP_BULWARK_HEIGHT; depth++) {

            int section = getSection(x, y - depth);

            if (section > 0 && (depth == 0 || (y - depth) % ShipwrightSetting.SHIP_DECK_HEIGHT == 0))
                return section;
        }

        return 0;
    }

    public boolean isVolume(int x, int y, int z) {

        int halfBreadth = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH;

        if (z < 0 || z >= halfBreadth * ShipwrightSetting.SHIP_SIDES)
            return false;

        return (z >= halfBreadth ? z - halfBreadth : halfBreadth - 1 - z)
                < getSection(x, y,
                        z >= halfBreadth ? ShipwrightSetting.SHIP_SIDE_STARBOARD : ShipwrightSetting.SHIP_SIDE_PORT);
    }

    // Parts \\

    public void addPart(VehiclePartStruct vehiclePartStruct) {
        parts.add(vehiclePartStruct);
    }

    public void addCargo(
            FurnishingSlotStruct furnishingSlotStruct,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ) {

        cargoSlots.add(furnishingSlotStruct);
        cargoBoxes.add(minX);
        cargoBoxes.add(minY);
        cargoBoxes.add(minZ);
        cargoBoxes.add(maxX);
        cargoBoxes.add(maxY);
        cargoBoxes.add(maxZ);
    }

    public void addHatch(int minX, int y, int minZ, int maxX, int maxZ, int spin) {
        addFittingBox(hatchBoxes, minX, y, minZ, maxX, y + 1, maxZ, spin);
    }

    public void addRamp(int minX, int y, int minZ, int maxX, int maxZ, int spin) {
        addFittingBox(rampBoxes, minX, y, minZ, maxX, y + 1, maxZ, spin);
    }

    public void addCover(ShipOpening opening, int minX, int y, int minZ, int maxX, int maxZ, int spin) {
        addFittingBox(getFloorBoxes(opening), minX, y, minZ, maxX, y + 1, maxZ, spin);
    }

    public void addLadder(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, int spin) {
        addFittingBox(ladderBoxes, minX, minY, minZ, maxX, maxY, maxZ, spin);
    }

    public void addBoardingLadder(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, int spin) {
        addFittingBox(boardingLadderBoxes, minX, minY, minZ, maxX, maxY, maxZ, spin);
    }

    public void addHullLadder(int x, int y, int z, int spin) {
        addFittingBox(hullLadderBoxes, x, y, z, x + 1, y + 1, z + 1, spin);
    }

    public void addHullLanding(int x, int y, int z, int spin) {
        addFittingBox(hullLandingBoxes, x, y, z, x + 1, y + 1, z + 1, spin);
    }

    public void addPort(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, int spin) {
        addFittingBox(portBoxes, minX, minY, minZ, maxX, maxY, maxZ, spin);
    }

    public void addPane(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, int spin) {
        addFittingBox(paneBoxes, minX, minY, minZ, maxX, maxY, maxZ, spin);
    }

    public void addRoof(int gridX, int floor, int z) {

        roofCells.add(gridX);
        roofCells.add(floor);
        roofCells.add(z);
    }

    private static void addFittingBox(
            IntArrayList boxes,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ,
            int spin) {

        boxes.add(minX);
        boxes.add(minY);
        boxes.add(minZ);
        boxes.add(maxX);
        boxes.add(maxY);
        boxes.add(maxZ);
        boxes.add(spin);
    }

    public void addMast(int height, int sailCount, boolean crowsNest) {

        mastHeights.add(height);
        mastSailCounts.add(sailCount);
        mastNests.add(crowsNest);
    }

    public void setBowspritTip(int bowspritTipX, int bowspritTipY) {

        this.bowspritTipX = bowspritTipX;
        this.bowspritTipY = bowspritTipY;
    }

    // Weight & Water \\

    public void setFlying(boolean flying) {
        this.flying = flying;
    }

    public void setWeight(float structureMass, float ballastMass, float centerOfMassHeight) {

        this.structureMass = structureMass;
        this.ballastMass = ballastMass;
        this.centerOfMassHeight = centerOfMassHeight;
    }

    public void setDraft(float draft) {
        this.draft = draft;
    }

    public void setSillHeight(float sillHeight) {
        this.sillHeight = sillHeight;
    }

    public void lowerOpeningSill(float height) {
        this.openingSill = Math.min(openingSill, height);
    }

    public void setWaterline(float waterlineLength, float waterlineBeam, float entryDegrees) {

        this.waterlineLength = waterlineLength;
        this.waterlineBeam = waterlineBeam;
        this.entryDegrees = entryDegrees;
    }

    // Problems \\

    public void reportBuildProblem(String problem) {
        if (buildProblem.isEmpty())
            this.buildProblem = problem;
    }

    public void reportShapeProblem(String problem) {
        if (shapeProblem.isEmpty())
            this.shapeProblem = problem;
    }

    // Accessible \\

    public ShipOctantGridStruct getGrid() {
        return shipOctantGridStruct;
    }

    public int getOriginX() {
        return originX;
    }

    public int getSectionLayers() {
        return sectionLayers;
    }

    public ObjectArrayList<VehiclePartStruct> getParts() {
        return parts;
    }

    public ObjectArrayList<FurnishingSlotStruct> getCargoSlots() {
        return cargoSlots;
    }

    public IntArrayList getCargoBoxes() {
        return cargoBoxes;
    }

    public int getCargoCount() {
        return cargoSlots.size();
    }

    public int getCargoBound(int slotIndex, int bound) {
        return cargoBoxes.getInt(slotIndex * EngineSetting.BOX_INT_STRIDE + bound);
    }

    public IntArrayList getHatchBoxes() {
        return hatchBoxes;
    }

    public IntArrayList getGrateBoxes() {
        return grateBoxes;
    }

    public IntArrayList getGlassFloorBoxes() {
        return glassFloorBoxes;
    }

    public IntArrayList getFloorBoxes(ShipOpening opening) {
        return switch (opening) {
            case GRATE -> grateBoxes;
            case GLASS -> glassFloorBoxes;
            default -> hatchBoxes;
        };
    }

    public IntArrayList getRampBoxes() {
        return rampBoxes;
    }

    public IntArrayList getLadderBoxes() {
        return ladderBoxes;
    }

    public IntArrayList getBoardingLadderBoxes() {
        return boardingLadderBoxes;
    }

    public IntArrayList getHullLadderBoxes() {
        return hullLadderBoxes;
    }

    public IntArrayList getHullLandingBoxes() {
        return hullLandingBoxes;
    }

    public IntArrayList getPortBoxes() {
        return portBoxes;
    }

    public IntArrayList getPaneBoxes() {
        return paneBoxes;
    }

    public IntArrayList getRoofCells() {
        return roofCells;
    }

    public static int countFittings(IntArrayList boxes) {
        return boxes.size() / ShipwrightSetting.SHIP_FITTING_BOX_STRIDE;
    }

    public static int getFittingBound(IntArrayList boxes, int fittingIndex, int bound) {
        return boxes.getInt(fittingIndex * ShipwrightSetting.SHIP_FITTING_BOX_STRIDE + bound);
    }

    public int getMastCount() {
        return mastHeights.size();
    }

    public int getMastHeight(int mastIndex) {
        return mastHeights.getInt(mastIndex);
    }

    public int getMastSailCount(int mastIndex) {
        return mastSailCounts.getInt(mastIndex);
    }

    public boolean hasCrowsNest(int mastIndex) {
        return mastNests.getBoolean(mastIndex);
    }

    public int getSailCount() {

        int sails = 0;

        for (int i = 0; i < mastSailCounts.size(); i++)
            sails += mastSailCounts.getInt(i);

        return sails;
    }

    public boolean hasBowsprit() {
        return bowspritTipX != ShipwrightSetting.SHIP_LEVEL_NONE;
    }

    public int getBowspritTipX() {
        return bowspritTipX;
    }

    public int getBowspritTipY() {
        return bowspritTipY;
    }

    public float getBallastMass() {
        return ballastMass;
    }

    public float getMass() {
        return structureMass + ballastMass;
    }

    public float getCenterOfMassHeight() {
        return centerOfMassHeight;
    }

    public float getDraft() {
        return draft;
    }

    public boolean isFlying() {
        return flying;
    }

    public boolean isAfloat() {
        return draft > 0f;
    }

    public float getSillHeight() {
        return sillHeight;
    }

    public float getOpeningSill() {
        return openingSill;
    }

    public boolean hasProblem() {
        return !buildProblem.isEmpty() || !shapeProblem.isEmpty();
    }

    public boolean hasBuildProblem() {
        return !buildProblem.isEmpty();
    }

    public String getBuildProblem() {
        return buildProblem;
    }

    public String getProblem() {
        return buildProblem.isEmpty() ? shapeProblem : buildProblem;
    }
}

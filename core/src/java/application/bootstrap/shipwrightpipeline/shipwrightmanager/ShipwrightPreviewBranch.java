package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipstyle.ShipStyleHandle;
import application.bootstrap.shipwrightpipeline.shipstyle.ShipStyleSlot;
import application.bootstrap.shipwrightpipeline.shipstylemanager.ShipStyleManager;
import application.bootstrap.shipwrightpipeline.shipwright.ShipClimb;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipMachine;
import application.bootstrap.shipwrightpipeline.shipwright.ShipOctantGridStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipOpening;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPiece;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPreviewStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipWall;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightTool;
import application.bootstrap.shipwrightpipeline.util.ShipRopeUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCategory;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShipwrightPreviewBranch extends BranchPackage {

    /*
     * Builds the picture of every option of the drafting table no item stands for, so each catalogue tile shows what it
     * sets down: a little model laid in an octant grid of its own and built by the very builders a ship is, then meshed
     * at rest as a vehicle meshes it. A deck is a square of floor, a porch a strip of floor reaching out to one side;
     * the waist a floor cut open and railed round, in its middle or to one side; a roof stepped shingles, whole or
     * rising toward a half wall; each wall stands on a strip of floor, the lip a sill between two posts of planking; a
     * window panes in a wall; a hatch, grate and glass floor lie in a floor; a gun platform faces its lidded port in
     * the side; a staircase climbs a deck; a ladder and a boarding ladder stand at their height; a mast carries a yard
     * and a sail; the helm, the console and the capstan are built whole; an inboard motor is its engine beside its
     * screw, an outboard motor its head, shaft and propeller, a fan its pylon and blades, and the envelope a small gas
     * bag tethered to a square of deck. Made once when the table's manager wakes and kept. A style is pictured as a
     * slice of hull in its four bands under a deck, a spar and a sail, each painted as the style paints it, made the
     * first time it is asked for and made again once any style changes.
     */

    // Internal
    private ShipwrightFittingBranch shipwrightFittingBranch;
    private ShipwrightCompileBranch shipwrightCompileBranch;
    private ShipwrightDriveBranch shipwrightDriveBranch;
    private ShipwrightSpaceBranch shipwrightSpaceBranch;
    private ShipwrightManager shipwrightManager;
    private ShipStyleManager shipStyleManager;
    private MeshManager meshManager;
    private VehicleManager vehicleManager;

    // Part Previews
    private ShipPreviewStruct[] deckPreviews;
    private ShipPreviewStruct[] waistPreviews;
    private ShipPreviewStruct[] roofPreviews;
    private ShipPreviewStruct mastShipPreviewStruct;
    private ShipPreviewStruct helmShipPreviewStruct;
    private ShipPreviewStruct capstanShipPreviewStruct;
    private ShipPreviewStruct consoleShipPreviewStruct;
    private ShipPreviewStruct[] machinePreviews;
    private ShipPreviewStruct[] kindPreviews;

    // Style Previews
    private ObjectArrayList<ShipPreviewStruct> stylePreviews;
    private int styleRevision;
    private int designRevision;
    private ShipPreviewStruct[] wallPreviews;
    private ShipPreviewStruct[] openingPreviews;
    private ShipPreviewStruct[] climbPreviews;

    // Ship
    private ShipLayoutStruct shipLayoutStruct;

    // Internal \\

    @Override
    protected void create() {

        // Previews
        this.deckPreviews = new ShipPreviewStruct[ShipwrightSetting.SHIP_SIDE_COUNT];
        this.waistPreviews = new ShipPreviewStruct[ShipwrightSetting.SHIP_SIDE_COUNT];
        this.roofPreviews = new ShipPreviewStruct[ShipwrightSetting.SHIP_SIDE_COUNT];
        this.wallPreviews = new ShipPreviewStruct[ShipWall.VALUES.length];
        this.openingPreviews = new ShipPreviewStruct[ShipOpening.VALUES.length];
        this.climbPreviews = new ShipPreviewStruct[ShipClimb.VALUES.length];
        this.machinePreviews = new ShipPreviewStruct[ShipMachine.VALUES.length];
        this.kindPreviews = new ShipPreviewStruct[VehicleCategory.VALUES.length];
        this.stylePreviews = new ObjectArrayList<>();

        // Scratch
        this.shipLayoutStruct = new ShipLayoutStruct(new ShipOctantGridStruct());
    }

    @Override
    protected void get() {

        this.shipwrightFittingBranch = get(ShipwrightFittingBranch.class);
        this.shipwrightCompileBranch = get(ShipwrightCompileBranch.class);
        this.shipwrightDriveBranch = get(ShipwrightDriveBranch.class);
        this.shipwrightSpaceBranch = get(ShipwrightSpaceBranch.class);
        this.shipwrightManager = get(ShipwrightManager.class);
        this.shipStyleManager = get(ShipStyleManager.class);
        this.meshManager = get(MeshManager.class);
        this.vehicleManager = get(VehicleManager.class);
    }

    // Build \\

    void buildPreviews() {

        int span = ShipwrightSetting.SHIPWRIGHT_PREVIEW_SPAN_OCTANTS;
        int mirrored = ShipwrightSetting.SHIPWRIGHT_OPTION_MIRRORED;
        int oneSide = ShipwrightSetting.SHIPWRIGHT_OPTION_ONE_SIDE;

        deckPreviews[mirrored] = buildDeck();
        deckPreviews[oneSide] = buildPorch();
        waistPreviews[mirrored] = buildWaist(span);
        waistPreviews[oneSide] = buildWaist(span / EngineSetting.HALVES_PER_WHOLE);
        roofPreviews[mirrored] = buildRoof(span);
        roofPreviews[oneSide] = buildRoof(span - 1);
        this.mastShipPreviewStruct = buildMast();
        this.helmShipPreviewStruct = buildHelm();
        this.capstanShipPreviewStruct = buildCapstan();
        this.consoleShipPreviewStruct = buildConsole();
        machinePreviews[ShipMachine.INBOARD.ordinal()] = buildInboard();
        machinePreviews[ShipMachine.OUTBOARD.ordinal()] = buildOutboard();
        machinePreviews[ShipMachine.FAN.ordinal()] = buildFan();
        machinePreviews[ShipMachine.ENVELOPE.ordinal()] = buildEnvelope();
        kindPreviews[VehicleCategory.SHIP.ordinal()] = mastShipPreviewStruct;
        kindPreviews[VehicleCategory.AIRSHIP.ordinal()] = machinePreviews[ShipMachine.ENVELOPE.ordinal()];
        kindPreviews[VehicleCategory.SPACESHIP.ordinal()] = buildSaucer();

        for (int i = ShipMachine.THRUSTER.ordinal(); i < ShipMachine.VALUES.length; i++)
            machinePreviews[i] = buildSpaceMachine(ShipMachine.VALUES[i]);

        for (int i = 0; i < ShipWall.VALUES.length; i++)
            wallPreviews[i] = buildWall(ShipWall.VALUES[i]);

        openingPreviews[ShipOpening.WINDOW.ordinal()] = buildWindow();
        openingPreviews[ShipOpening.HATCH.ordinal()] = buildFloorOpening(ShipOpening.HATCH);
        openingPreviews[ShipOpening.GRATE.ordinal()] = buildFloorOpening(ShipOpening.GRATE);
        openingPreviews[ShipOpening.GLASS.ordinal()] = buildFloorOpening(ShipOpening.GLASS);
        openingPreviews[ShipOpening.PLATFORM.ordinal()] = buildPlatform();
        climbPreviews[ShipClimb.STAIR.ordinal()] = buildStair();
        climbPreviews[ShipClimb.LADDER.ordinal()] = buildLadder();
        climbPreviews[ShipClimb.BOARDING.ordinal()] = buildBoardingLadder();
        climbPreviews[ShipClimb.RAMP.ordinal()] = buildRamp();
    }

    // A square of floor
    private ShipPreviewStruct buildDeck() {

        int span = ShipwrightSetting.SHIPWRIGHT_PREVIEW_SPAN_OCTANTS;

        begin();
        fill(ShipPiece.DECKS, 0, 0, 0, span, 1, span);

        return finish();
    }

    private ShipPreviewStruct buildPorch() {

        int span = ShipwrightSetting.SHIPWRIGHT_PREVIEW_SPAN_OCTANTS;

        begin();
        fill(ShipPiece.DECKS, 0, 0, 0, span, 1, span / EngineSetting.HALVES_PER_WHOLE);
        fill(ShipPiece.DECKS, 1, 0, span / EngineSetting.HALVES_PER_WHOLE, span - 1, 1, span);

        return finish();
    }

    private ShipPreviewStruct buildWaist(int breadth) {

        int span = ShipwrightSetting.SHIPWRIGHT_PREVIEW_SPAN_OCTANTS;

        begin();
        fill(ShipPiece.DECKS, 0, 0, 0, span, 1, span);
        fill(ShipPiece.RAILS, 0, 1, 0, span, 1 + ShipwrightSetting.SHIP_WAIST_RAIL_HEIGHT, breadth);
        clear(1, 0, 1, span - 1, 1 + ShipwrightSetting.SHIP_WAIST_RAIL_HEIGHT, breadth - 1);

        return finish();
    }

    private ShipPreviewStruct buildWall(ShipWall wall) {

        int span = ShipwrightSetting.SHIPWRIGHT_PREVIEW_SPAN_OCTANTS;
        int height = wall.getHeight();

        begin();
        fill(ShipPiece.DECKS, 0, 0, 0, span, 1, 1);
        fill(wall.getPiece(), 0, 1, 0, span, 1 + height, 1);

        if (wall == ShipWall.LIP) {
            fill(ShipPiece.HULL, 0, 1, 0, 1, ShipwrightSetting.SHIP_DECK_HEIGHT, 1);
            fill(ShipPiece.HULL, span - 1, 1, 0, span, ShipwrightSetting.SHIP_DECK_HEIGHT, 1);
        }

        return finish();
    }

    private ShipPreviewStruct buildWindow() {

        int span = ShipwrightSetting.SHIPWRIGHT_PREVIEW_SPAN_OCTANTS;
        int sill = ShipwrightSetting.SHIP_WINDOW_SILL;

        begin();
        fill(ShipPiece.DECKS, 0, 0, 0, span, 1, 1);
        fill(ShipPiece.WALLS, 0, 1, 0, span, ShipwrightSetting.SHIP_DECK_HEIGHT, 1);
        fill(ShipPiece.PANES, 1, sill, 0, span - 1, sill + ShipwrightSetting.SHIP_WINDOW_HEIGHT, 1);

        return finish();
    }

    private ShipPreviewStruct buildRoof(int breadth) {

        int span = ShipwrightSetting.SHIPWRIGHT_PREVIEW_SPAN_OCTANTS;

        begin();
        fill(ShipPiece.DECKS, 0, 0, breadth, span, 1, span);
        fill(ShipPiece.WALLS, 0, 1, breadth, span, 1 + ShipwrightSetting.SHIP_HALF_WALL_HEIGHT,
                Math.min(span, breadth + 1));

        for (int z = 0; z < breadth; z++)
            for (int x = 0; x < span; x++)
                shipLayoutStruct.addRoof(x, 0, z);

        shipwrightFittingBranch.addRoofs(shipLayoutStruct);

        return finish();
    }

    private ShipPreviewStruct buildFloorOpening(ShipOpening opening) {

        int span = ShipwrightSetting.SHIPWRIGHT_PREVIEW_SPAN_OCTANTS;

        begin();
        fill(ShipPiece.DECKS, 0, 0, 0, span, 1, span);
        clear(1, 0, 1, span - 1, 1, span - 1);

        if (opening.isCover())
            shipLayoutStruct.addCover(opening, 1, 0, 1, span - 1, span - 1, 0);
        else
            shipLayoutStruct.addHatch(1, 0, 1, span - 1, span - 1, 0);

        shipwrightFittingBranch.addHatchLids(shipLayoutStruct);
        shipwrightFittingBranch.addGrates(shipLayoutStruct);
        shipwrightFittingBranch.addGlassFloors(shipLayoutStruct);

        return finish();
    }

    private ShipPreviewStruct buildPlatform() {

        int span = ShipwrightSetting.SHIPWRIGHT_PREVIEW_SPAN_OCTANTS;
        int sill = ShipwrightSetting.SHIP_GUN_PORT_SILL;
        int top = sill + ShipwrightSetting.SHIP_GUN_PORT_HEIGHT;

        begin();
        fill(ShipPiece.DECKS, 0, 0, 0, span + 1, 1, span - 1);
        fill(ShipPiece.PLATFORMS, 0, 1, 0, span, ShipwrightSetting.SHIPWRIGHT_PREVIEW_PLATFORM_TOP, span - 1);
        fill(ShipPiece.HULL, span, 1, 0, span + 1, ShipwrightSetting.SHIP_DECK_HEIGHT, span - 1);
        clear(span, sill, 0, span + 1, top, span - 1);
        shipLayoutStruct.addPort(span, sill, 0, span + 1, top, span - 1, 0);
        shipwrightFittingBranch.addPortLids(shipLayoutStruct);

        return finish();
    }

    private ShipPreviewStruct buildStair() {

        begin();
        fill(ShipPiece.DECKS, 0, 0, 0, ShipwrightSetting.SHIP_DECK_HEIGHT, 1, ShipwrightSetting.SHIP_STAIR_WIDTH);

        for (int step = 0; step < ShipwrightSetting.SHIP_DECK_HEIGHT; step++)
            fill(ShipPiece.STAIRS, step, 1, 0, step + 1, step + ShipwrightSetting.SHIPWRIGHT_PREVIEW_STAIR_TOP_OFFSET,
                    ShipwrightSetting.SHIP_STAIR_WIDTH);

        return finish();
    }

    private ShipPreviewStruct buildRamp() {

        int width = ShipwrightSetting.SHIP_RAMP_WIDTH_OCTANTS;
        int length = ShipwrightSetting.SHIP_RAMP_LENGTH_OCTANTS;
        int landing = length / EngineSetting.HALVES_PER_WHOLE;
        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        VehiclePartStruct rampVehiclePartStruct = ShipwrightDriveBranch.createPart(ShipwrightSetting.SHIP_PART_RAMP,
                VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_ALUMINIUM);

        begin();
        fill(ShipPiece.DECKS, 0, landing, 0, landing, landing + 1, width);

        for (int step = 0; step < length; step++) {

            int top = (landing + 1) * octant - (step + 1) * octant / EngineSetting.HALVES_PER_WHOLE;

            rampVehiclePartStruct.addBox((landing + step) * octant,
                    top - ShipwrightSetting.SHIP_RAMP_THICKNESS_SUB_VOXELS, 0, (landing + step + 1) * octant, top,
                    width * octant);
        }

        shipLayoutStruct.addPart(rampVehiclePartStruct);

        return finish();
    }

    private ShipPreviewStruct buildLadder() {

        int size = ShipwrightSetting.SHIP_HATCH_OCTANTS;

        begin();
        fill(ShipPiece.DECKS, 0, 0, 0, size, 1, size);
        shipLayoutStruct.addLadder(0, 1, 0, size, 1 + ShipwrightSetting.SHIP_DECK_HEIGHT, size, 0);
        shipwrightFittingBranch.addLadders(shipLayoutStruct);

        return finish();
    }

    private ShipPreviewStruct buildBoardingLadder() {

        int width = ShipwrightSetting.SHIP_STAIR_WIDTH;
        int deck = ShipwrightSetting.SHIP_DECK_HEIGHT - ShipwrightSetting.SHIP_LADDER_HANDHOLD - 1;

        begin();
        fill(ShipPiece.DECKS, 0, deck, 0, width, deck + 1, 1);
        shipLayoutStruct.addBoardingLadder(0, 0, 0, width, ShipwrightSetting.SHIP_DECK_HEIGHT, 1, 1);
        shipwrightFittingBranch.addBoardingLadders(shipLayoutStruct);

        return finish();
    }

    private ShipPreviewStruct buildMast() {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int height = ShipwrightSetting.SHIPWRIGHT_PREVIEW_MAST_OCTANTS * octant;
        int span = ShipwrightSetting.SHIPWRIGHT_PREVIEW_SPAN_OCTANTS * octant;
        int fore = ShipwrightSetting.SHIP_MAST_OCTANTS * octant;
        int yard = height - ShipwrightSetting.SHIP_MAST_HEAD * octant;

        begin();

        VehiclePartStruct mastVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_MAST_NAME_SINGLE,
                VehiclePartRole.MAST,
                ShipwrightSetting.SHIP_TEXTURE_SPAR);
        VehiclePartStruct yardVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_MAST_NAME_SINGLE + ShipwrightSetting.SHIP_PART_YARD_SUFFIX,
                VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_SPAR);
        VehiclePartStruct sailVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_SAIL_TIER_NAMES[0],
                VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_SAIL);

        mastVehiclePartStruct.addBox(0, 0, span - octant, fore, height, span + octant);
        yardVehiclePartStruct.addBox(fore, yard, 0, fore + octant, yard + octant, span * ShipwrightSetting.SHIP_SIDES);
        sailVehiclePartStruct.addBox(fore + ShipwrightSetting.SHIP_SAIL_OFFSET,
                ShipwrightSetting.SHIP_SAIL_CLEARANCE * octant, octant,
                fore + ShipwrightSetting.SHIP_SAIL_OFFSET + 1, yard, span * ShipwrightSetting.SHIP_SIDES - octant);

        shipLayoutStruct.addPart(mastVehiclePartStruct);
        shipLayoutStruct.addPart(yardVehiclePartStruct);
        shipLayoutStruct.addPart(sailVehiclePartStruct);

        return finish();
    }

    private ShipPreviewStruct buildHelm() {

        int origin = ShipwrightSetting.SHIPWRIGHT_PREVIEW_ORIGIN_SUB_VOXELS;

        begin();
        shipwrightFittingBranch.buildHelm(shipLayoutStruct.getParts(), origin, 0, origin);

        return finish();
    }

    private ShipPreviewStruct buildCapstan() {

        int origin = ShipwrightSetting.SHIPWRIGHT_PREVIEW_ORIGIN_SUB_VOXELS;

        begin();
        shipwrightFittingBranch.buildCapstan(shipLayoutStruct.getParts(), origin, 0, origin);

        return finish();
    }

    private ShipPreviewStruct buildConsole() {

        int origin = ShipwrightSetting.SHIPWRIGHT_PREVIEW_ORIGIN_SUB_VOXELS;

        begin();
        shipwrightDriveBranch.buildConsole(shipLayoutStruct.getParts(), origin, 0, origin);

        return finish();
    }

    private ShipPreviewStruct buildInboard() {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int size = ShipwrightSetting.SHIP_ENGINE_OCTANTS;
        int radius = ShipwrightSetting.SHIP_SCREW_RADIUS_SUB_VOXELS;
        VehiclePartStruct enginesVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_PART_ENGINES,
                VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_IRON);

        begin();
        fill(ShipPiece.DECKS, 1, 0, 0, size + ShipwrightSetting.SHIPWRIGHT_PREVIEW_ENGINE_SETBACK_OCTANTS, 1, size);
        shipwrightDriveBranch.addEngine(enginesVehiclePartStruct,
                ShipwrightSetting.SHIPWRIGHT_PREVIEW_ENGINE_SETBACK_OCTANTS * octant, octant, 0);
        shipLayoutStruct.addPart(enginesVehiclePartStruct);
        shipLayoutStruct.addPart(shipwrightDriveBranch.buildPropeller(ShipwrightSetting.SHIP_PART_SCREW,
                radius / EngineSetting.HALVES_PER_WHOLE,
                octant + radius, size * octant / EngineSetting.HALVES_PER_WHOLE, radius));

        return finish();
    }

    private ShipPreviewStruct buildOutboard() {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int radius = ShipwrightSetting.SHIP_OUTBOARD_RADIUS_SUB_VOXELS;
        int deck = ShipwrightSetting.SHIP_DECK_HEIGHT - 1;
        int shaftX = octant + octant / EngineSetting.HALVES_PER_WHOLE;
        int shaftZ = ShipwrightSetting.SHIPWRIGHT_PREVIEW_OUTBOARD_DECK_OCTANTS * octant
                + ShipwrightSetting.SHIP_OUTBOARD_SHAFT_SUB_VOXELS
                        * ShipwrightSetting.SHIP_OUTBOARD_SHAFT_CLEARANCE_SHAFTS;
        VehiclePartStruct mountsVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_PART_OUTBOARD_MOUNTS,
                VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_IRON);

        begin();
        fill(ShipPiece.DECKS, 0, deck, 0, ShipwrightSetting.SHIPWRIGHT_PREVIEW_OUTBOARD_DECK_LENGTH_OCTANTS, deck + 1,
                ShipwrightSetting.SHIPWRIGHT_PREVIEW_OUTBOARD_DECK_OCTANTS);
        shipwrightDriveBranch.addOutboardMount(mountsVehiclePartStruct, shaftX, (deck + 1) * octant, octant, shaftZ,
                radius);
        shipLayoutStruct.addPart(mountsVehiclePartStruct);
        shipLayoutStruct.addPart(shipwrightDriveBranch.buildPropeller(ShipwrightSetting.SHIP_PART_OUTBOARD,
                shaftX
                - ShipwrightSetting.SHIP_MOTOR_BLADE_SUB_VOXELS * ShipwrightSetting.SHIP_SCREW_HUB_CLEARANCE_BLADES,
                radius, shaftZ, radius));

        return finish();
    }

    private ShipPreviewStruct buildFan() {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int size = ShipwrightSetting.SHIP_FITTING_OCTANTS;
        int middle = ShipwrightSetting.SHIPWRIGHT_PREVIEW_SPAN_OCTANTS / EngineSetting.HALVES_PER_WHOLE
                - size / EngineSetting.HALVES_PER_WHOLE;
        VehiclePartStruct pylonsVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_PART_FAN_PYLONS,
                VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_SPAR);

        begin();
        fill(ShipPiece.DECKS, middle, 0, middle, middle + size, 1, middle + size);
        shipLayoutStruct.addPart(shipwrightDriveBranch.buildFan(pylonsVehiclePartStruct,
                ShipwrightSetting.SHIP_PART_FAN, middle * octant, octant,
                middle * octant));
        shipLayoutStruct.addPart(pylonsVehiclePartStruct);

        return finish();
    }

    private ShipPreviewStruct buildEnvelope() {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int span = ShipwrightSetting.SHIPWRIGHT_PREVIEW_SPAN_OCTANTS;
        int radius = span * octant / ShipwrightSetting.SHIPWRIGHT_PREVIEW_ENVELOPE_RADIUS_DIVISOR;
        int middleY = ShipwrightSetting.SHIP_DECK_HEIGHT * octant + radius;
        int middleZ = span * octant / EngineSetting.HALVES_PER_WHOLE;
        VehiclePartStruct tethersVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_PART_TETHERS,
                VehiclePartRole.RIGGING,
                ShipwrightSetting.SHIP_TEXTURE_ROPE);

        begin();
        fill(ShipPiece.DECKS, 0, 0, 0, span, 1, span);
        shipLayoutStruct.addPart(shipwrightDriveBranch.buildEnvelope(0, span * octant, middleY, middleZ, radius));

        for (int corner = 0; corner < ShipwrightSetting.SHIP_PORT_LINING_FACES; corner++) {

            int x = (corner & 1) == 0 ? octant : (span - 1) * octant;
            int z = (corner & ShipwrightSetting.SHIPWRIGHT_PREVIEW_TETHER_Z_BIT) == 0 ? octant : (span - 1) * octant;

            ShipRopeUtility.addRope(tethersVehiclePartStruct, x, middleY - radius / EngineSetting.HALVES_PER_WHOLE,
                    middleZ + (z - middleZ) / EngineSetting.HALVES_PER_WHOLE, x, octant, z);
        }

        shipLayoutStruct.addPart(tethersVehiclePartStruct);

        return finish();
    }

    private ShipPreviewStruct buildSpaceMachine(ShipMachine shipMachine) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int setback = shipMachine == ShipMachine.THRUSTER ? ShipwrightSetting.SHIP_NOZZLE_RINGS : 0;

        begin();
        fill(ShipPiece.DECKS, setback, 0, 0, setback + shipMachine.getSpanX(0), 1, shipMachine.getSpanZ(0));
        shipwrightSpaceBranch.buildMachine(shipLayoutStruct, shipMachine, 0, setback * octant, octant, 0, 0);

        return finish();
    }

    // Kinds \\

    private ShipPreviewStruct buildSaucer() {

        int half = ShipwrightSetting.SHIPWRIGHT_PREVIEW_SAUCER_HALF_OCTANTS;
        int dome = half / EngineSetting.HALVES_PER_WHOLE;

        begin();
        fillDisc(ShipPiece.HULL, half, dome, 0);
        fillDisc(ShipPiece.HULL, half, half, 1);
        fillDisc(ShipPiece.PANES, half, dome, ShipwrightSetting.SHIPWRIGHT_PREVIEW_SAUCER_DOME_LAYER);

        return finish();
    }

    private void fillDisc(ShipPiece piece, int middle, int radius, int y) {
        for (int z = 0; z < middle * ShipwrightSetting.SHIP_SIDES; z++)
            for (int x = 0; x < middle * ShipwrightSetting.SHIP_SIDES; x++) {

                float offX = x + EngineSetting.HALF - middle;
                float offZ = z + EngineSetting.HALF - middle;

                if (offX * offX + offZ * offZ < radius * radius)
                    fill(piece, x, y, z, x + 1, y + 1, z + 1);
            }
    }

    // Styles \\

    private ShipPreviewStruct resolveStylePreview(int option) {

        if (styleRevision != shipStyleManager.getRevision()
                || designRevision != shipwrightManager.getDesignRevision()
                || stylePreviews.size() > shipwrightManager.getStyleOptionCount()) {
            releaseStylePreviews();
            this.styleRevision = shipStyleManager.getRevision();
            this.designRevision = shipwrightManager.getDesignRevision();
        }

        while (stylePreviews.size() <= option)
            stylePreviews.add(null);

        if (stylePreviews.get(option) == null)
            stylePreviews.set(option, shipwrightManager.isDesignOption(option)
                    ? buildDesign(shipwrightManager.getOptionDesignName(option))
                    : buildStyle(option == 0 ? null : shipStyleManager.getStyle(option - 1)));

        return stylePreviews.get(option);
    }

    private void releaseStylePreviews() {

        for (int i = 0; i < stylePreviews.size(); i++) {

            ShipPreviewStruct shipPreviewStruct = stylePreviews.get(i);

            if (shipPreviewStruct == null)
                continue;

            for (int mesh = 0; mesh < shipPreviewStruct.getMeshes().size(); mesh++)
                meshManager.removeMesh(shipPreviewStruct.getMeshes().get(mesh));
        }

        stylePreviews.clear();
    }

    private ShipPreviewStruct buildStyle(ShipStyleHandle shipStyleHandle) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int span = ShipwrightSetting.SHIPWRIGHT_PREVIEW_SPAN_OCTANTS * octant;
        int[] heights = ShipwrightSetting.SHIPWRIGHT_PREVIEW_BAND_SUB_VOXELS;
        int y = 0;

        begin();

        for (int band = 0; band < ShipwrightSetting.SHIP_STYLE_HULL_BANDS; band++) {

            ShipStyleSlot slot = ShipStyleSlot.VALUES[band];
            VehiclePartStruct vehiclePartStruct = ShipwrightDriveBranch.createPart(
                    ShipwrightSetting.SHIP_PART_HULL + slot.getPartSuffix(),
                    VehiclePartRole.HULL, resolveTexture(shipStyleHandle, slot));

            vehiclePartStruct.addBox(0, y, 0, span, y + heights[band], span / EngineSetting.HALVES_PER_WHOLE);
            shipLayoutStruct.addPart(vehiclePartStruct);
            y += heights[band];
        }

        VehiclePartStruct deckVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_PART_DECKS, VehiclePartRole.DECK,
                resolveTexture(shipStyleHandle, ShipStyleSlot.DECKS));
        VehiclePartStruct sparVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_MAST_NAME_SINGLE,
                VehiclePartRole.STRUCTURE,
                resolveTexture(shipStyleHandle, ShipStyleSlot.SPARS));
        VehiclePartStruct sailVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_SAIL_TIER_NAMES[0],
                VehiclePartRole.STRUCTURE,
                resolveTexture(shipStyleHandle, ShipStyleSlot.SAILS));

        int half = span / EngineSetting.HALVES_PER_WHOLE;
        int deckTop = y + ShipwrightSetting.SHIPWRIGHT_PREVIEW_STYLE_DECK_SUB_VOXELS;
        int sparHalf = ShipwrightSetting.SHIPWRIGHT_PREVIEW_STYLE_SPAR_HALF_SUB_VOXELS;
        int sparZ = span / ShipwrightSetting.SHIPWRIGHT_PREVIEW_STYLE_SPAR_DIVISOR;

        deckVehiclePartStruct.addBox(0, y, 0, span, deckTop, half);
        sparVehiclePartStruct.addBox(half - sparHalf, deckTop, sparZ - sparHalf, half + sparHalf, y + span,
                sparZ + sparHalf);
        sailVehiclePartStruct.addBox(half + sparHalf,
                y + span / ShipwrightSetting.SHIPWRIGHT_PREVIEW_STYLE_SAIL_FOOT_DIVISOR, 1,
                half + sparHalf + 1, y + span - ShipwrightSetting.SHIPWRIGHT_PREVIEW_STYLE_SAIL_HEAD_SUB_VOXELS,
                half - 1);
        shipLayoutStruct.addPart(deckVehiclePartStruct);
        shipLayoutStruct.addPart(sparVehiclePartStruct);
        shipLayoutStruct.addPart(sailVehiclePartStruct);

        return finish();
    }

    private ShipPreviewStruct buildDesign(String designName) {

        int block = EngineSetting.SUB_VOXEL_RESOLUTION;

        begin();

        VehiclePartStruct clothVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_SAIL_TIER_NAMES[0],
                VehiclePartRole.STRUCTURE,
                designName.isEmpty() ? ShipwrightSetting.SHIP_TEXTURE_SAIL : designName);

        clothVehiclePartStruct.addBox(0, 0, 0, 1, block, block);
        shipLayoutStruct.addPart(clothVehiclePartStruct);

        return finish();
    }

    private static String resolveTexture(ShipStyleHandle shipStyleHandle, ShipStyleSlot slot) {
        return shipStyleHandle != null && shipStyleHandle.isPainted(slot) ? shipStyleHandle.getTexture(slot)
                : slot.getAsBuiltTexture();
    }

    // Utility \\

    private void begin() {

        int size = ShipwrightSetting.SHIPWRIGHT_PREVIEW_MAST_OCTANTS
                + ShipwrightSetting.SHIPWRIGHT_PREVIEW_SPAN_OCTANTS;

        shipLayoutStruct.clear(0);
        shipLayoutStruct.getGrid().reset(size, size, size);
    }

    private ShipPreviewStruct finish() {

        shipwrightCompileBranch.mergePieces(shipLayoutStruct, false);

        ObjectArrayList<VehiclePartStruct> parts = new ObjectArrayList<>(shipLayoutStruct.getParts());

        return new ShipPreviewStruct(parts, vehicleManager.buildRestingMeshes(parts));
    }

    private void fill(ShipPiece piece, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();

        for (int y = minY; y < maxY; y++)
            for (int z = minZ; z < maxZ; z++)
                for (int x = minX; x < maxX; x++)
                    shipOctantGridStruct.set(x, y, z, piece);
    }

    private void clear(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();

        for (int y = minY; y < maxY; y++)
            for (int z = minZ; z < maxZ; z++)
                for (int x = minX; x < maxX; x++)
                    shipOctantGridStruct.clear(x, y, z);
    }

    // Accessible \\

    private ShipPreviewStruct resolveItemPreview(int item) {

        ShipMachine shipMachine = ShipMachine.ofItem(item);

        if (shipMachine != null)
            return machinePreviews[shipMachine.ordinal()];

        return item == ShipwrightSetting.SHIPWRIGHT_ITEM_HELM ? helmShipPreviewStruct
                : item == ShipwrightSetting.SHIPWRIGHT_ITEM_CAPSTAN ? capstanShipPreviewStruct
                        : item == ShipwrightSetting.SHIPWRIGHT_ITEM_CONSOLE ? consoleShipPreviewStruct : null;
    }

    ShipPreviewStruct getPreview(ShipwrightTool tool, int option) {
        return switch (tool) {
            case DECK -> deckPreviews[option];
            case WAIST -> waistPreviews[option];
            case ROOF -> roofPreviews[option];
            case WALLS -> wallPreviews[option];
            case OPENINGS -> openingPreviews[option];
            case STAIRS -> climbPreviews[option];
            case KIND -> kindPreviews[option];
            case STYLES -> resolveStylePreview(option);
            case MASTS -> mastShipPreviewStruct;
            case FURNITURE -> resolveItemPreview(option);
        };
    }
}

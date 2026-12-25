package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipDrive;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipOctantGridStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPiece;
import application.bootstrap.shipwrightpipeline.util.ShipCellUtility;
import application.bootstrap.shipwrightpipeline.util.ShipRopeUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShipwrightDriveBranch extends BranchPackage {

    /*
     * The console a powered ship is steered from and every drive besides its
     * sails, each built as parts of its own once the hull is laid. The console
     * is a pedestal with a slanted desk, steering as a helm does. An inboard
     * motor is an engine on the bottom deck turning a screw under the stern,
     * just aft of the rudder, the second and third to either side of the
     * first. An outboard motor clamps over an open deck's edge, its shaft
     * hanging clear of the widest the side reaches below it down to the keel,
     * its propeller at the foot. A fan is a great airscrew on a pylon standing
     * on an open deck. Every screw, propeller and fan is a motor part, its
     * blades crossed in the plane across the length so it spins about its hub
     * and drives along it. The envelope is built once the rig stands, over
     * everything aboard: a gas bag drawn as a smooth ellipsoid of revolution
     * about the length in rings of quads, as long and as broad as shares of
     * the hull, centred over the mooring post it is set down as, and tethered
     * to the edge of the highest deck under it either side by at least two
     * pairs of ropes. The star drive is a glass core in an iron cage. Every
     * rule is one findDriveProblem query, asked by the table before setting a
     * drive down and by the compile before building it.
     */

    // Internal
    private ShipwrightHullBranch shipwrightHullBranch;
    private ShipwrightFittingBranch shipwrightFittingBranch;

    // Extent
    private int[] extent;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.extent = new int[EngineSetting.RANGE_ENDS];
    }

    @Override
    protected void get() {

        this.shipwrightHullBranch = get(ShipwrightHullBranch.class);
        this.shipwrightFittingBranch = get(ShipwrightFittingBranch.class);
    }

    // Rules \\

    String findDriveProblem(
            ShipBlueprintStruct shipBlueprintStruct,
            ShipLayoutStruct shipLayoutStruct,
            ShipDrive drive,
            int cell,
            int index) {

        int count = index == EngineSetting.INDEX_NOT_FOUND ? shipBlueprintStruct.getDrives(drive).size() : index;

        return switch (drive) {
            case INBOARD -> ShipCellUtility.unpackLevel(cell) != 0 || !isOpenFloor(shipLayoutStruct, cell, drive, false)
                    ? ShipwrightSetting.SHIPWRIGHT_PROBLEM_INBOARD_FLOOR
                    : count >= ShipwrightSetting.SHIP_MAX_SCREWS
                            || shipwrightFittingBranch.findSternPost(shipLayoutStruct,
                            ShipwrightSetting.SHIP_SHEET_HALF_BREADTH) == EngineSetting.INDEX_NOT_FOUND
                                    ? ShipwrightSetting.SHIPWRIGHT_PROBLEM_SCREW_ROOM
                                    : ShipwrightSetting.SHIP_PROBLEM_NONE;
            case OUTBOARD -> isDeckEdge(shipLayoutStruct, cell)
                    ? ShipwrightSetting.SHIP_PROBLEM_NONE
                    : ShipwrightSetting.SHIPWRIGHT_PROBLEM_OUTBOARD_EDGE;
            case FAN -> isOpenFloor(shipLayoutStruct, cell, drive, true)
                    ? ShipwrightSetting.SHIP_PROBLEM_NONE
                    : ShipwrightSetting.SHIPWRIGHT_PROBLEM_FAN_FLOOR;
            case ENVELOPE -> count >= 1
                    ? ShipwrightSetting.SHIPWRIGHT_PROBLEM_ENVELOPE_ONE
                    : isOpenFloor(shipLayoutStruct, cell, drive, true)
                            ? ShipwrightSetting.SHIP_PROBLEM_NONE
                            : ShipwrightSetting.SHIPWRIGHT_PROBLEM_ENVELOPE_DECK;
            case STAR -> count >= 1
                    ? ShipwrightSetting.SHIPWRIGHT_PROBLEM_STAR_ONE
                    : isOpenFloor(shipLayoutStruct, cell, drive, false)
                            ? ShipwrightSetting.SHIP_PROBLEM_NONE
                            : ShipwrightSetting.SHIPWRIGHT_PROBLEM_STAR_FLOOR;
        };
    }

    private boolean isOpenFloor(ShipLayoutStruct shipLayoutStruct, int cell, ShipDrive drive, boolean underSky) {

        ShipOctantGridStruct shipOctantGridStruct = shipLayoutStruct.getGrid();
        int floor = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int gridX = shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);
        int size = drive.getSize();

        if (shipLayoutStruct.getSectionLayers() == 0
                || !shipwrightHullBranch.isOpenFloor(shipOctantGridStruct, gridX, floor, z, size, size))
            return false;

        for (int dz = 0; dz < size && underSky; dz++)
            for (int dx = 0; dx < size; dx++)
                if (shipOctantGridStruct.get(gridX + dx, floor, z + dz) != ShipPiece.WEATHER_DECK)
                    return false;

        return true;
    }

    private boolean isDeckEdge(ShipLayoutStruct shipLayoutStruct, int cell) {

        int floor = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int x = ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);

        return shipLayoutStruct.getSectionLayers() > 0
                && shipLayoutStruct.getSection(x, floor, ShipCellUtility.toSide(z)) == ShipCellUtility.toHalfBreadth(z)
                        + 1
                && shipLayoutStruct.getGrid().get(shipLayoutStruct.getOriginX() + x, floor,
                        z) == ShipPiece.WEATHER_DECK;
    }

    // Console \\

    void addConsole(ShipLayoutStruct shipLayoutStruct, int cell) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int floor = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int gridX = shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);

        if (shipLayoutStruct.getSectionLayers() == 0
                || !shipwrightHullBranch.isOpenFloor(shipLayoutStruct.getGrid(), gridX, floor, z, 1,
                ShipwrightSetting.SHIP_FITTING_OCTANTS)) {
            shipLayoutStruct.reportBuildProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_CONSOLE_FLOOR);
            return;
        }

        buildConsole(shipLayoutStruct.getParts(), gridX * octant + octant / EngineSetting.HALVES_PER_WHOLE,
                (floor + 1) * octant, (z + 1) * octant);
    }

    void buildConsole(ObjectArrayList<VehiclePartStruct> parts, int centerX, int floor, int centerZ) {

        int height = ShipwrightSetting.SHIP_CONSOLE_HEIGHT;
        int desk = ShipwrightSetting.SHIP_CONSOLE_DESK_SUB_VOXELS;
        int halfWidth = ShipwrightSetting.SHIP_FITTING_OCTANTS * ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS
                / EngineSetting.HALVES_PER_WHOLE - 1;
        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        VehiclePartStruct consoleVehiclePartStruct = new VehiclePartStruct(
                ShipwrightSetting.SHIP_PART_CONSOLE, VehiclePartRole.CONSOLE, ShipwrightSetting.SHIP_TEXTURE_IRON,
                ShipwrightSetting.SHIP_LINK_NONE,
                new Vector3(centerX * scale, (floor + height) * scale, centerZ * scale),
                EngineSetting.AXIS_Y, 0f);

        int pedestal = ShipwrightSetting.SHIP_CONSOLE_PEDESTAL_HALF_SUB_VOXELS;
        int inset = ShipwrightSetting.SHIP_CONSOLE_PEDESTAL_INSET_SUB_VOXELS;
        int deskHalfDepth = ShipwrightSetting.SHIP_CONSOLE_DESK_HALF_DEPTH_SUB_VOXELS;

        consoleVehiclePartStruct.addBox(centerX - pedestal, floor, centerZ - halfWidth + inset, centerX + pedestal,
                floor + height - desk, centerZ + halfWidth - inset);
        consoleVehiclePartStruct.addBox(centerX - deskHalfDepth, floor + height - desk, centerZ - halfWidth,
                centerX + deskHalfDepth,
                floor + height - desk / EngineSetting.HALVES_PER_WHOLE, centerZ + halfWidth);
        consoleVehiclePartStruct.addBox(centerX - deskHalfDepth, floor + height - desk / EngineSetting.HALVES_PER_WHOLE,
                centerZ - halfWidth, centerX, floor + height,
                centerZ + halfWidth);

        parts.add(consoleVehiclePartStruct);
    }

    // Drives \\

    void addDrives(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        VehiclePartStruct enginesVehiclePartStruct = createPart(
                ShipwrightSetting.SHIP_PART_ENGINES, VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_IRON);
        VehiclePartStruct mountsVehiclePartStruct = createPart(
                ShipwrightSetting.SHIP_PART_OUTBOARD_MOUNTS, VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_IRON);
        VehiclePartStruct pylonsVehiclePartStruct = createPart(
                ShipwrightSetting.SHIP_PART_FAN_PYLONS, VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_SPAR);
        VehiclePartStruct cageVehiclePartStruct = createPart(
                ShipwrightSetting.SHIP_PART_STAR_CAGE, VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_IRON);

        for (int i = 0; i < ShipDrive.VALUES.length; i++) {

            ShipDrive drive = ShipDrive.VALUES[i];
            IntArrayList cells = shipBlueprintStruct.getDrives(drive);

            for (int index = 0; index < cells.size(); index++) {

                int cell = cells.getInt(index);
                String problem = findDriveProblem(shipBlueprintStruct, shipLayoutStruct, drive, cell, index);

                if (!problem.isEmpty()) {
                    shipLayoutStruct.reportBuildProblem(problem);
                    continue;
                }

                switch (drive) {
                    case INBOARD -> addInboard(shipLayoutStruct, cell, index, enginesVehiclePartStruct);
                    case OUTBOARD -> addOutboard(shipLayoutStruct, cell, index, mountsVehiclePartStruct);
                    case FAN -> addFan(shipLayoutStruct, cell, index, pylonsVehiclePartStruct);
                    case ENVELOPE -> {
                    }
                    case STAR -> addStarDrive(shipLayoutStruct, cell, cageVehiclePartStruct);
                }
            }
        }

        addIfBuilt(shipLayoutStruct, enginesVehiclePartStruct);
        addIfBuilt(shipLayoutStruct, mountsVehiclePartStruct);
        addIfBuilt(shipLayoutStruct, pylonsVehiclePartStruct);
        addIfBuilt(shipLayoutStruct, cageVehiclePartStruct);
    }

    private void addInboard(
            ShipLayoutStruct shipLayoutStruct,
            int cell,
            int index,
            VehiclePartStruct enginesVehiclePartStruct) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int center = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH;
        int gridX = shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);
        int post = shipwrightFittingBranch.findSternPost(shipLayoutStruct, center);
        int keel = shipwrightHullBranch.findKeel(shipLayoutStruct, post, center);
        int side = (index + 1) / EngineSetting.SIGNS_PER_AXIS * ((index & 1) == 0 ? 1 : -1);
        int radius = ShipwrightSetting.SHIP_SCREW_RADIUS_SUB_VOXELS;
        int hubX = (shipLayoutStruct.getOriginX() + post - ShipwrightSetting.SHIP_RUDDER_DEPTH) * octant
                - ShipwrightSetting.SHIP_MOTOR_BLADE_SUB_VOXELS * ShipwrightSetting.SHIP_SCREW_HUB_CLEARANCE_BLADES;

        addEngine(enginesVehiclePartStruct, gridX * octant, octant, z * octant);
        shipLayoutStruct.addPart(buildPropeller(ShipwrightSetting.SHIP_PART_SCREW + (index + 1), hubX,
                keel * octant + radius + 1,
                (center + side * ShipwrightSetting.SHIP_SCREW_SPACING) * octant, radius));
    }

    void addEngine(VehiclePartStruct enginesVehiclePartStruct, int minX, int floor, int minZ) {

        int size = ShipwrightSetting.SHIP_ENGINE_OCTANTS * ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;

        int head = ShipwrightSetting.SHIP_ENGINE_HEAD_SUB_VOXELS;
        int headInset = ShipwrightSetting.SHIP_ENGINE_HEAD_INSET_SUB_VOXELS;

        enginesVehiclePartStruct.addBox(minX + 1, floor, minZ + 1, minX + size - 1, floor + size - head,
                minZ + size - 1);
        enginesVehiclePartStruct.addBox(minX + headInset, floor + size - head, minZ + headInset,
                minX + size - headInset, floor + size,
                minZ + size - headInset);
    }

    private void addOutboard(
            ShipLayoutStruct shipLayoutStruct,
            int cell,
            int index,
            VehiclePartStruct mountsVehiclePartStruct) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int center = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH;
        int floor = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int x = ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);
        int side = ShipCellUtility.toSide(z);
        boolean starboard = side == ShipwrightSetting.SHIP_SIDE_STARBOARD;
        int widest = 0;

        for (int y = 0; y <= floor; y++)
            widest = Math.max(widest, shipLayoutStruct.getSection(x, y, side));

        int shaft = ShipwrightSetting.SHIP_OUTBOARD_SHAFT_SUB_VOXELS;
        int radius = ShipwrightSetting.SHIP_OUTBOARD_RADIUS_SUB_VOXELS;
        int shaftZ = Math.clamp(starboard
                ? (center + widest) * octant + shaft * ShipwrightSetting.SHIP_OUTBOARD_SHAFT_CLEARANCE_SHAFTS
                : (center - widest) * octant
                - shaft * ShipwrightSetting.SHIP_OUTBOARD_SHAFT_CLEARANCE_SHAFTS, radius,
                        ShipwrightSetting.SHIP_SHEET_BREADTH * octant - radius);
        int shaftX = (shipLayoutStruct.getOriginX() + x) * octant + octant / EngineSetting.HALVES_PER_WHOLE;
        int deckTop = (floor + 1) * octant;
        int foot = Math.max(radius, shipwrightHullBranch.findKeel(shipLayoutStruct, x, center) * octant + radius);

        addOutboardMount(mountsVehiclePartStruct, shaftX, deckTop, z * octant, shaftZ, foot);
        shipLayoutStruct.addPart(buildPropeller(ShipwrightSetting.SHIP_PART_OUTBOARD + (index + 1),
                shaftX
                - ShipwrightSetting.SHIP_MOTOR_BLADE_SUB_VOXELS * ShipwrightSetting.SHIP_SCREW_HUB_CLEARANCE_BLADES,
                foot, shaftZ, radius));
    }

    void addOutboardMount(
            VehiclePartStruct mountsVehiclePartStruct,
            int shaftX,
            int deckTop,
            int edgeZ,
            int shaftZ,
            int foot) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int head = ShipwrightSetting.SHIP_OUTBOARD_HEAD_SUB_VOXELS;
        int shaft = ShipwrightSetting.SHIP_OUTBOARD_SHAFT_SUB_VOXELS;
        int top = deckTop + head;

        mountsVehiclePartStruct.addBox(shaftX - head / EngineSetting.HALVES_PER_WHOLE, deckTop, edgeZ + 1,
                shaftX + head / EngineSetting.HALVES_PER_WHOLE, top, edgeZ + octant - 1);
        mountsVehiclePartStruct.addBox(shaftX - shaft / EngineSetting.HALVES_PER_WHOLE, top - shaft,
                Math.min(edgeZ + octant / EngineSetting.HALVES_PER_WHOLE, shaftZ),
                shaftX + shaft / EngineSetting.HALVES_PER_WHOLE, top,
                Math.max(edgeZ + octant / EngineSetting.HALVES_PER_WHOLE, shaftZ) + shaft);
        mountsVehiclePartStruct.addBox(shaftX - shaft / EngineSetting.HALVES_PER_WHOLE, foot,
                shaftZ - shaft / EngineSetting.HALVES_PER_WHOLE, shaftX + shaft / EngineSetting.HALVES_PER_WHOLE, top,
                shaftZ + shaft / EngineSetting.HALVES_PER_WHOLE);
    }

    private void addFan(
            ShipLayoutStruct shipLayoutStruct,
            int cell,
            int index,
            VehiclePartStruct pylonsVehiclePartStruct) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int floor = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int gridX = shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);

        shipLayoutStruct.addPart(buildFan(pylonsVehiclePartStruct, ShipwrightSetting.SHIP_PART_FAN + (index + 1),
                gridX * octant,
                (floor + 1) * octant, z * octant));
    }

    VehiclePartStruct buildFan(
            VehiclePartStruct pylonsVehiclePartStruct,
            String fanName,
            int minX,
            int floor,
            int minZ) {

        int size = ShipDrive.FAN.getSize() * ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int hub = ShipwrightSetting.SHIP_FAN_HUB_SUB_VOXELS;
        int centerX = minX + size / EngineSetting.HALVES_PER_WHOLE;
        int centerZ = minZ + size / EngineSetting.HALVES_PER_WHOLE;
        int hubY = floor + ShipwrightSetting.SHIP_FAN_PYLON_OCTANTS * ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int radius = Math.min(ShipwrightSetting.SHIP_FAN_RADIUS_SUB_VOXELS, Math.min(hubY - floor - hub,
                Math.min(centerZ, ShipwrightSetting.SHIP_SHEET_BREADTH * ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS
                        - centerZ)));

        int base = ShipwrightSetting.SHIP_FAN_BASE_SUB_VOXELS;

        pylonsVehiclePartStruct.addBox(minX + 1, floor, minZ + 1, minX + size - 1, floor + base, minZ + size - 1);
        pylonsVehiclePartStruct.addBox(centerX - hub / EngineSetting.HALVES_PER_WHOLE, floor + base,
                centerZ - hub / EngineSetting.HALVES_PER_WHOLE, centerX + hub / EngineSetting.HALVES_PER_WHOLE,
                hubY + hub / EngineSetting.HALVES_PER_WHOLE,
                centerZ + hub / EngineSetting.HALVES_PER_WHOLE);

        return buildPropeller(fanName, centerX - hub, hubY, centerZ, radius);
    }

    VehiclePartStruct buildPropeller(String partName, int hubX, int hubY, int hubZ, int radius) {

        int blade = ShipwrightSetting.SHIP_MOTOR_BLADE_SUB_VOXELS;
        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        VehiclePartStruct propellerVehiclePartStruct = new VehiclePartStruct(
                partName, VehiclePartRole.MOTOR, ShipwrightSetting.SHIP_TEXTURE_IRON, ShipwrightSetting.SHIP_LINK_NONE,
                new Vector3(hubX * scale, hubY * scale, hubZ * scale), EngineSetting.AXIS_X, 0f);

        propellerVehiclePartStruct.addBox(hubX - blade, hubY - blade, hubZ - blade, hubX + blade, hubY + blade,
                hubZ + blade);
        propellerVehiclePartStruct.addBox(hubX - blade / EngineSetting.HALVES_PER_WHOLE, hubY - radius, hubZ - blade,
                hubX + blade / EngineSetting.HALVES_PER_WHOLE, hubY + radius,
                hubZ + blade);
        propellerVehiclePartStruct.addBox(hubX - blade / EngineSetting.HALVES_PER_WHOLE, hubY - blade, hubZ - radius,
                hubX + blade / EngineSetting.HALVES_PER_WHOLE, hubY + blade,
                hubZ + radius);

        return propellerVehiclePartStruct;
    }

    private void addStarDrive(
            ShipLayoutStruct shipLayoutStruct,
            int cell,
            VehiclePartStruct cageVehiclePartStruct) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int floor = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;

        shipLayoutStruct.addPart(buildStarDrive(
                cageVehiclePartStruct,
                (shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell)) * octant,
                (floor + 1) * octant,
                ShipCellUtility.unpackZ(cell) * octant));
    }

    VehiclePartStruct buildStarDrive(VehiclePartStruct cageVehiclePartStruct, int minX, int floor, int minZ) {

        int size = ShipDrive.STAR.getSize() * ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int plate = ShipwrightSetting.SHIP_STAR_DRIVE_PLATE_SUB_VOXELS;
        int inset = ShipwrightSetting.SHIP_STAR_DRIVE_CORE_INSET_SUB_VOXELS;
        int top = floor + ShipwrightSetting.SHIP_STAR_DRIVE_HEIGHT_SUB_VOXELS;
        VehiclePartStruct coreVehiclePartStruct = createPart(
                ShipwrightSetting.SHIP_PART_STAR_DRIVE, VehiclePartRole.STAR_DRIVE,
                ShipwrightSetting.SHIP_TEXTURE_GLASS);

        cageVehiclePartStruct.addBox(minX, floor, minZ, minX + size, floor + plate, minZ + size);
        cageVehiclePartStruct.addBox(minX, top - plate, minZ, minX + size, top, minZ + size);
        addCagePost(cageVehiclePartStruct, minX, floor, minZ, top);
        addCagePost(cageVehiclePartStruct, minX + size - plate, floor, minZ, top);
        addCagePost(cageVehiclePartStruct, minX, floor, minZ + size - plate, top);
        addCagePost(cageVehiclePartStruct, minX + size - plate, floor, minZ + size - plate, top);
        coreVehiclePartStruct.addBox(minX + inset, floor + plate, minZ + inset, minX + size - inset, top - plate,
                minZ + size - inset);

        return coreVehiclePartStruct;
    }

    private void addCagePost(VehiclePartStruct cageVehiclePartStruct, int minX, int floor, int minZ, int top) {

        int plate = ShipwrightSetting.SHIP_STAR_DRIVE_PLATE_SUB_VOXELS;

        cageVehiclePartStruct.addBox(minX, floor + plate, minZ, minX + plate, top - plate, minZ + plate);
    }

    // Envelope \\

    void addEnvelope(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        IntArrayList cells = shipBlueprintStruct.getDrives(ShipDrive.ENVELOPE);

        if (cells.isEmpty() || !shipBlueprintStruct.resolveExtent(extent))
            return;

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int cell = cells.getInt(0);
        int floor = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int gridX = shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);
        int size = ShipDrive.ENVELOPE.getSize() * octant;
        int halfLength = Math.round((extent[1] - extent[0] + 1) * octant * ShipwrightSetting.SHIP_ENVELOPE_LENGTH_SHARE
                * EngineSetting.HALF);
        int middleX = gridX * octant + size / EngineSetting.HALVES_PER_WHOLE;
        int minX = Math.max(0, middleX - halfLength);
        int maxX = Math.min((shipLayoutStruct.getOriginX() + ShipwrightSetting.SHIP_SHEET_LENGTH) * octant,
                middleX + halfLength);
        int widest = 0;

        for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++)
            widest = Math.max(widest, shipwrightHullBranch.findWidestSection(shipLayoutStruct, x));

        int radius = Math.max(ShipwrightSetting.SHIP_FITTING_OCTANTS * octant, Math.min(
                ShipwrightSetting.SHIP_SHEET_HALF_BREADTH * octant - 1,
                Math.round(Math.min(widest * octant * ShipwrightSetting.SHIP_ENVELOPE_BEAM_SHARE,
                        (maxX - minX) * ShipwrightSetting.SHIP_ENVELOPE_MAX_RADIUS_SHARE))));
        int middleY = findTop(shipLayoutStruct) + ShipwrightSetting.SHIP_ENVELOPE_CLEARANCE * octant + radius;
        int middleZ = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH * octant;
        VehiclePartStruct mooringVehiclePartStruct = createPart(
                ShipwrightSetting.SHIP_PART_MOORING, VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_IRON);
        VehiclePartStruct tethersVehiclePartStruct = createPart(
                ShipwrightSetting.SHIP_PART_TETHERS, VehiclePartRole.RIGGING, ShipwrightSetting.SHIP_TEXTURE_ROPE);

        mooringVehiclePartStruct.addBox(gridX * octant + 1, (floor + 1) * octant, z * octant + 1,
                gridX * octant + size - 1,
                (floor + ShipwrightSetting.SHIP_MOORING_POST_TOP_OCTANTS) * octant, z * octant + size - 1);
        shipLayoutStruct.addPart(buildEnvelope(minX, maxX, middleY, middleZ, radius));
        shipLayoutStruct.addPart(mooringVehiclePartStruct);
        addTethers(shipBlueprintStruct, shipLayoutStruct, minX, maxX, middleY, middleZ, radius,
                tethersVehiclePartStruct);
        addIfBuilt(shipLayoutStruct, tethersVehiclePartStruct);
    }

    private void addTethers(
            ShipBlueprintStruct shipBlueprintStruct,
            ShipLayoutStruct shipLayoutStruct,
            int minX,
            int maxX,
            int middleY,
            int middleZ,
            int radius,
            VehiclePartStruct tethersVehiclePartStruct) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int pairs = Math.max(ShipwrightSetting.SHIP_ENVELOPE_MIN_TETHER_PAIRS,
                Math.round((maxX - minX) / (float) (ShipwrightSetting.SHIP_ENVELOPE_TETHER_SPACING * octant)));
        float halfLength = (maxX - minX) * EngineSetting.HALF;
        float middleX = (minX + maxX) * EngineSetting.HALF;

        for (int pair = 0; pair < pairs; pair++) {

            int x = Math.round(minX + (pair + EngineSetting.HALF) * (maxX - minX) / pairs);
            int sheetX = x / octant - shipLayoutStruct.getOriginX();
            int deck = shipBlueprintStruct.findHighestDeck(Math.clamp(sheetX, 0,
                    ShipwrightSetting.SHIP_SHEET_LENGTH - 1));

            if (deck == ShipwrightSetting.SHIP_DECK_NONE)
                continue;

            int floor = deck * ShipwrightSetting.SHIP_DECK_HEIGHT;
            int tie = (floor + 1 + ShipwrightSetting.SHIP_BULWARK_HEIGHT) * octant;
            float along = (x - middleX) / halfLength;
            float reach = radius * (float) Math.sqrt(Math.max(0f, 1f - along * along))
                    * ShipwrightSetting.SHIP_ENVELOPE_BELLY_SHARE;

            for (int side = 0; side < ShipwrightSetting.SHIP_SIDE_COUNT; side++) {

                int section = shipLayoutStruct.getSection(sheetX, floor, side);
                int outward = side == ShipwrightSetting.SHIP_SIDE_STARBOARD ? 1 : -1;

                if (section == 0)
                    continue;

                ShipRopeUtility.addRope(tethersVehiclePartStruct, x, Math.round(middleY - reach),
                        middleZ + Math.round(reach) * outward,
                        x, tie, middleZ + (section * octant - octant / EngineSetting.HALVES_PER_WHOLE) * outward);
            }
        }
    }

    VehiclePartStruct buildEnvelope(int minX, int maxX, int middleY, int middleZ, int radius) {

        int rings = ShipwrightSetting.SHIP_ENVELOPE_RINGS;
        int segments = ShipwrightSetting.SHIP_ENVELOPE_SEGMENTS;
        float middleX = (minX + maxX) * EngineSetting.HALF;
        float halfLength = (maxX - minX) * EngineSetting.HALF;
        VehiclePartStruct envelopeVehiclePartStruct = createPart(
                ShipwrightSetting.SHIP_PART_ENVELOPE, VehiclePartRole.ENVELOPE, ShipwrightSetting.SHIP_TEXTURE_SAIL);

        for (int ring = 0; ring < rings; ring++) {

            double fore = Math.PI * ring / rings;
            double aft = Math.PI * (ring + 1) / rings;
            int foreX = Math.round(middleX - halfLength * (float) Math.cos(fore));
            int aftX = Math.round(middleX - halfLength * (float) Math.cos(aft));
            float foreReach = radius * (float) Math.sin(fore);
            float aftReach = radius * (float) Math.sin(aft);
            float along = (float) -Math.cos((fore + aft) * EngineSetting.HALF_DOUBLE) * radius
                    / Math.max(1f, halfLength);

            for (int segment = 0; segment < segments; segment++) {

                double from = EngineSetting.FULL_TURN_RADIANS_DOUBLE * segment / segments;
                double to = EngineSetting.FULL_TURN_RADIANS_DOUBLE * (segment + 1) / segments;
                float acrossY = (float) Math.cos((from + to) * EngineSetting.HALF_DOUBLE);
                float acrossZ = (float) Math.sin((from + to) * EngineSetting.HALF_DOUBLE);

                envelopeVehiclePartStruct.addQuad(resolveFacing(along, acrossY, acrossZ),
                        foreX, middleY + Math.round(foreReach * (float) Math.cos(from)),
                        middleZ + Math.round(foreReach * (float) Math.sin(from)),
                        aftX, middleY + Math.round(aftReach * (float) Math.cos(from)),
                        middleZ + Math.round(aftReach * (float) Math.sin(from)),
                        aftX, middleY + Math.round(aftReach * (float) Math.cos(to)),
                        middleZ + Math.round(aftReach * (float) Math.sin(to)),
                        foreX, middleY + Math.round(foreReach * (float) Math.cos(to)),
                        middleZ + Math.round(foreReach * (float) Math.sin(to)));
            }
        }

        return envelopeVehiclePartStruct;
    }

    private static int resolveFacing(float x, float y, float z) {

        float absX = Math.abs(x);
        float absY = Math.abs(y);
        float absZ = Math.abs(z);

        if (absX >= absY && absX >= absZ)
            return x >= 0f ? GeometrySetting.SUB_VOXEL_FACE_POSITIVE_X : GeometrySetting.SUB_VOXEL_FACE_NEGATIVE_X;

        if (absY >= absZ)
            return y >= 0f ? GeometrySetting.SUB_VOXEL_FACE_POSITIVE_Y : GeometrySetting.SUB_VOXEL_FACE_NEGATIVE_Y;

        return z >= 0f ? GeometrySetting.SUB_VOXEL_FACE_POSITIVE_Z : GeometrySetting.SUB_VOXEL_FACE_NEGATIVE_Z;
    }

    private static int findTop(ShipLayoutStruct shipLayoutStruct) {

        int top = 0;
        ObjectArrayList<VehiclePartStruct> parts = shipLayoutStruct.getParts();

        for (int i = 0; i < parts.size(); i++)
            top = Math.max(top, parts.get(i).getMaxY());

        return top;
    }

    // Utility \\

    private static void addIfBuilt(ShipLayoutStruct shipLayoutStruct, VehiclePartStruct vehiclePartStruct) {
        if (!vehiclePartStruct.isEmpty())
            shipLayoutStruct.addPart(vehiclePartStruct);
    }

    private static VehiclePartStruct createPart(String partName, VehiclePartRole role, String textureName) {
        return new VehiclePartStruct(
                partName, role, textureName, ShipwrightSetting.SHIP_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);
    }
}

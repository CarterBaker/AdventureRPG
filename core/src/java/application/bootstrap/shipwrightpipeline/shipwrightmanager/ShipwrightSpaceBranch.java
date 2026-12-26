package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipMachine;
import application.bootstrap.shipwrightpipeline.util.ShipCellUtility;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class ShipwrightSpaceBranch extends BranchPackage {

    /*
     * Everything that lifts a vehicle off the ground without sails and keeps those aboard alive above the sky, each
     * machine built as parts of its own on the floor it is set on. A thruster is an engine whose duct runs to the wall
     * behind it, its nozzle flaring out through the stern at that height. A gravity drive is a glowing core in a cage,
     * life support two tanks and a cabinet, a shield generator a glowing column in coils, and a navigation table a
     * round slab over a pedestal with the lamp that throws the heavens above it. A laser is a pair of barrels on a head
     * that turns over a post. Landing gear is a leg folded into the bottom deck under a low housing, and a ramp the
     * piece cut out of that deck, hinged at the end it comes down from. Whatever lies along the way it faces is laid
     * out along and across that way, then turned.
     */

    // Internal
    private ShipwrightHullBranch shipwrightHullBranch;
    private ShipwrightDriveBranch shipwrightDriveBranch;

    // Internal \\

    @Override
    protected void get() {

        this.shipwrightHullBranch = get(ShipwrightHullBranch.class);
        this.shipwrightDriveBranch = get(ShipwrightDriveBranch.class);
    }

    // Rules \\

    String findMachineProblem(
            ShipBlueprintStruct shipBlueprintStruct,
            ShipLayoutStruct shipLayoutStruct,
            ShipMachine shipMachine,
            int cell) {

        boolean open = shipwrightDriveBranch.isOpenFloor(shipLayoutStruct, cell, shipMachine,
                shipMachine == ShipMachine.LASER);

        return switch (shipMachine) {
            case THRUSTER -> open && isNozzleTaken(shipBlueprintStruct, cell)
                    ? ShipwrightSetting.SHIPWRIGHT_PROBLEM_NOZZLE_ROOM : describeFloor(shipMachine, open);
            case GEAR -> open && ShipCellUtility.unpackLevel(cell) == 0
                    && shipwrightHullBranch.isBottom(shipLayoutStruct, cell,
                            shipMachine.getSpanX(ShipCellUtility.unpackSpin(cell)),
                            shipMachine.getSpanZ(ShipCellUtility.unpackSpin(cell)))
                    ? ShipwrightSetting.SHIP_PROBLEM_NONE : ShipwrightSetting.SHIPWRIGHT_PROBLEM_GEAR_FLOOR;
            case LASER -> open ? ShipwrightSetting.SHIP_PROBLEM_NONE : ShipwrightSetting.SHIPWRIGHT_PROBLEM_LASER_FLOOR;
            default -> describeFloor(shipMachine, open);
        };
    }

    private static String describeFloor(ShipMachine shipMachine, boolean open) {
        return open ? ShipwrightSetting.SHIP_PROBLEM_NONE
                : shipMachine.getTitle() + ShipwrightSetting.SHIPWRIGHT_PROBLEM_MACHINE_FLOOR;
    }

    private static boolean isNozzleTaken(ShipBlueprintStruct shipBlueprintStruct, int cell) {

        IntArrayList cells = shipBlueprintStruct.getMachines(ShipMachine.THRUSTER);

        for (int i = 0; i < cells.size(); i++)
            if (cells.getInt(i) != cell
                    && ShipCellUtility.unpackLevel(cells.getInt(i)) == ShipCellUtility.unpackLevel(cell)
                    && Math.abs(ShipCellUtility.unpackZ(cells.getInt(i)) - ShipCellUtility.unpackZ(cell))
                            < ShipwrightSetting.SHIP_NOZZLE_HEIGHT_OCTANTS)
                return true;

        return false;
    }

    // Machines \\

    void addMachine(ShipLayoutStruct shipLayoutStruct, ShipMachine shipMachine, int cell, int index) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int level = ShipCellUtility.unpackLevel(cell) * ShipwrightSetting.SHIP_DECK_HEIGHT;
        int minX = (shipLayoutStruct.getOriginX() + ShipCellUtility.unpackX(cell)) * octant;
        int minZ = ShipCellUtility.unpackZ(cell) * octant;

        if (shipMachine != ShipMachine.THRUSTER) {
            buildMachine(shipLayoutStruct, shipMachine, index, minX, (level + 1) * octant, minZ,
                    ShipCellUtility.unpackSpin(cell));
            return;
        }

        int stern = findStern(shipLayoutStruct, level, level + ShipwrightSetting.SHIP_NOZZLE_HEIGHT_OCTANTS,
                ShipCellUtility.unpackZ(cell));
        int wall = findStern(shipLayoutStruct, level + 1, level + ShipwrightSetting.SHIP_NOZZLE_HEIGHT_OCTANTS,
                ShipCellUtility.unpackZ(cell));

        buildThruster(shipLayoutStruct, index, minX, (level + 1) * octant, minZ,
                (shipLayoutStruct.getOriginX() + stern) * octant,
                Math.min(minX, (shipLayoutStruct.getOriginX() + wall + 1) * octant));
    }

    private int findStern(ShipLayoutStruct shipLayoutStruct, int bottom, int top, int z) {

        for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++)
            for (int y = bottom; y <= top; y++)
                if (shipLayoutStruct.isVolume(x, y, z) || shipLayoutStruct.isVolume(x, y, z + 1))
                    return x;

        return ShipwrightSetting.SHIP_SHEET_LENGTH;
    }

    void buildMachine(
            ShipLayoutStruct shipLayoutStruct,
            ShipMachine shipMachine,
            int index,
            int minX,
            int floor,
            int minZ,
            int spin) {
        switch (shipMachine) {
            case THRUSTER -> buildThruster(shipLayoutStruct, index, minX, floor, minZ, minX, minX);
            case GRAVITY -> buildGravityDrive(shipLayoutStruct, minX, floor, minZ);
            case LIFE_SUPPORT -> buildLifeSupport(shipLayoutStruct, minX, floor, minZ);
            case SHIELD -> buildShieldGenerator(shipLayoutStruct, minX, floor, minZ);
            case GEAR -> buildLandingGear(shipLayoutStruct, index, minX, floor, minZ, spin);
            case NAVIGATION -> buildNavigationTable(shipLayoutStruct, minX, floor, minZ);
            default -> buildLaser(shipLayoutStruct, index, minX, floor, minZ);
        }
    }

    private void buildThruster(
            ShipLayoutStruct shipLayoutStruct,
            int index,
            int minX,
            int floor,
            int minZ,
            int stern,
            int ductEnd) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int middleY = floor + octant;
        int middleZ = minZ + octant;
        int duct = ShipwrightSetting.SHIP_DUCT_HALF_SUB_VOXELS;
        int ring = ShipwrightSetting.SHIP_NOZZLE_RING_SUB_VOXELS;
        int wall = ShipwrightSetting.SHIP_NOZZLE_WALL_SUB_VOXELS;
        int throat = ShipwrightSetting.SHIP_NOZZLE_THROAT_HALF_SUB_VOXELS;
        VehiclePartStruct engineVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_PART_THRUSTER_ENGINE + (index + 1), VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_IRON);
        VehiclePartStruct nozzleVehiclePartStruct = createTurningPart(
                ShipwrightSetting.SHIP_PART_THRUSTER + (index + 1), VehiclePartRole.THRUSTER,
                stern - ShipwrightSetting.SHIP_NOZZLE_RINGS * ring, middleY, middleZ, EngineSetting.AXIS_X, 0f);

        shipwrightDriveBranch.addEngine(engineVehiclePartStruct, minX, floor, minZ);

        if (ductEnd > stern)
            engineVehiclePartStruct.addBox(stern, middleY - duct, middleZ - duct, ductEnd, middleY + duct,
                    middleZ + duct);

        nozzleVehiclePartStruct.addBox(stern - wall, middleY - throat, middleZ - throat, stern, middleY + throat,
                middleZ + throat);

        for (int i = 0; i < ShipwrightSetting.SHIP_NOZZLE_RINGS; i++) {

            int half = throat + i * ShipwrightSetting.SHIP_NOZZLE_FLARE_SUB_VOXELS;
            int maxX = i == 0 ? stern - wall : stern - i * ring;
            int ringX = stern - (i + 1) * ring;

            nozzleVehiclePartStruct.addBox(ringX, middleY - half, middleZ - half, maxX, middleY - half + wall,
                    middleZ + half);
            nozzleVehiclePartStruct.addBox(ringX, middleY + half - wall, middleZ - half, maxX, middleY + half,
                    middleZ + half);
            nozzleVehiclePartStruct.addBox(ringX, middleY - half + wall, middleZ - half, maxX, middleY + half - wall,
                    middleZ - half + wall);
            nozzleVehiclePartStruct.addBox(ringX, middleY - half + wall, middleZ + half - wall, maxX,
                    middleY + half - wall, middleZ + half);
        }

        shipLayoutStruct.addPart(engineVehiclePartStruct);
        shipLayoutStruct.addPart(nozzleVehiclePartStruct);
    }

    private void buildGravityDrive(ShipLayoutStruct shipLayoutStruct, int minX, int floor, int minZ) {

        int size = ShipwrightSetting.SHIP_FITTING_OCTANTS * ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int plate = ShipwrightSetting.SHIP_GRAVITY_PLATE_SUB_VOXELS;
        int inset = ShipwrightSetting.SHIP_GRAVITY_CORE_INSET_SUB_VOXELS;
        int top = floor + ShipwrightSetting.SHIP_GRAVITY_HEIGHT_SUB_VOXELS;
        VehiclePartStruct cageVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_PART_GRAVITY_CAGE, VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_IRON);
        VehiclePartStruct coreVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_PART_GRAVITY_DRIVE, VehiclePartRole.GRAVITY_DRIVE,
                ShipwrightSetting.SHIP_TEXTURE_GLOW);

        cageVehiclePartStruct.addBox(minX, floor, minZ, minX + size, floor + plate, minZ + size);
        cageVehiclePartStruct.addBox(minX, top - plate, minZ, minX + size, top, minZ + size);
        addPost(cageVehiclePartStruct, minX, floor + plate, minZ, top - plate);
        addPost(cageVehiclePartStruct, minX + size - plate, floor + plate, minZ, top - plate);
        addPost(cageVehiclePartStruct, minX, floor + plate, minZ + size - plate, top - plate);
        addPost(cageVehiclePartStruct, minX + size - plate, floor + plate, minZ + size - plate, top - plate);
        coreVehiclePartStruct.addBox(minX + inset, floor + plate, minZ + inset, minX + size - inset, top - plate,
                minZ + size - inset);
        shipLayoutStruct.addPart(cageVehiclePartStruct);
        shipLayoutStruct.addPart(coreVehiclePartStruct);
    }

    private static void addPost(VehiclePartStruct cageVehiclePartStruct, int minX, int bottom, int minZ, int top) {

        int plate = ShipwrightSetting.SHIP_GRAVITY_PLATE_SUB_VOXELS;

        cageVehiclePartStruct.addBox(minX, bottom, minZ, minX + plate, top, minZ + plate);
    }

    private void buildLifeSupport(ShipLayoutStruct shipLayoutStruct, int minX, int floor, int minZ) {

        int size = ShipwrightSetting.SHIP_FITTING_OCTANTS * ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int half = size / EngineSetting.HALVES_PER_WHOLE;
        int inset = ShipwrightSetting.SHIP_LIFE_TANK_INSET_SUB_VOXELS;
        int gap = ShipwrightSetting.SHIP_LIFE_TANK_GAP_SUB_VOXELS;
        int top = floor + ShipwrightSetting.SHIP_LIFE_TANK_HEIGHT_SUB_VOXELS;
        VehiclePartStruct cabinetVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_PART_LIFE_SUPPORT_CABINET, VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_PLASTIC);
        VehiclePartStruct tanksVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_PART_LIFE_SUPPORT, VehiclePartRole.LIFE_SUPPORT,
                ShipwrightSetting.SHIP_TEXTURE_ALUMINIUM);

        cabinetVehiclePartStruct.addBox(minX + half, floor, minZ + gap, minX + size - gap,
                floor + ShipwrightSetting.SHIP_LIFE_CABINET_HEIGHT_SUB_VOXELS, minZ + size - gap);
        tanksVehiclePartStruct.addBox(minX + inset, floor, minZ + inset, minX + half, top, minZ + half - gap);
        tanksVehiclePartStruct.addBox(minX + inset, floor, minZ + half + gap, minX + half, top, minZ + size - inset);
        shipLayoutStruct.addPart(cabinetVehiclePartStruct);
        shipLayoutStruct.addPart(tanksVehiclePartStruct);
    }

    private void buildShieldGenerator(ShipLayoutStruct shipLayoutStruct, int minX, int floor, int minZ) {

        int size = ShipwrightSetting.SHIP_FITTING_OCTANTS * ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int middleX = minX + size / EngineSetting.HALVES_PER_WHOLE;
        int middleZ = minZ + size / EngineSetting.HALVES_PER_WHOLE;
        int base = ShipwrightSetting.SHIP_SHIELD_BASE_SUB_VOXELS;
        int column = ShipwrightSetting.SHIP_SHIELD_COLUMN_HALF_SUB_VOXELS;
        int coil = ShipwrightSetting.SHIP_SHIELD_COIL_HALF_SUB_VOXELS;
        VehiclePartStruct coilsVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_PART_SHIELD_COILS, VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_IRON);
        VehiclePartStruct columnVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_PART_SHIELD, VehiclePartRole.SHIELD, ShipwrightSetting.SHIP_TEXTURE_GLOW);

        coilsVehiclePartStruct.addBox(minX + 1, floor, minZ + 1, minX + size - 1, floor + base, minZ + size - 1);

        for (int i = 1; i <= ShipwrightSetting.SHIP_SHIELD_COIL_COUNT; i++) {

            int y = floor + i * ShipwrightSetting.SHIP_SHIELD_COIL_PITCH_SUB_VOXELS;

            coilsVehiclePartStruct.addBox(middleX - coil, y, middleZ - coil, middleX + coil, y + 1, middleZ + coil);
        }

        columnVehiclePartStruct.addBox(middleX - column, floor + base, middleZ - column, middleX + column,
                floor + ShipwrightSetting.SHIP_SHIELD_HEIGHT_SUB_VOXELS, middleZ + column);
        shipLayoutStruct.addPart(coilsVehiclePartStruct);
        shipLayoutStruct.addPart(columnVehiclePartStruct);
    }

    private void buildLandingGear(
            ShipLayoutStruct shipLayoutStruct,
            int index,
            int minX,
            int floor,
            int minZ,
            int spin) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int length = ShipwrightSetting.SHIP_GEAR_LENGTH_OCTANTS * octant;
        int width = ShipwrightSetting.SHIP_GEAR_ACROSS_OCTANTS * octant;
        int middle = width / EngineSetting.HALVES_PER_WHOLE;
        int inset = ShipwrightSetting.SHIP_GEAR_HOUSING_INSET_SUB_VOXELS;
        int pivot = ShipwrightSetting.SHIP_GEAR_PIVOT_SUB_VOXELS;
        int leg = ShipwrightSetting.SHIP_GEAR_LEG_HALF_SUB_VOXELS;
        int reach = ShipwrightSetting.SHIP_GEAR_REACH_SUB_VOXELS;
        int foot = reach - ShipwrightSetting.SHIP_GEAR_FOOT_SUB_VOXELS;
        int footHeight = ShipwrightSetting.SHIP_GEAR_FOOT_HALF_HEIGHT_SUB_VOXELS;
        int footWidth = ShipwrightSetting.SHIP_GEAR_FOOT_HALF_WIDTH_SUB_VOXELS;
        VehiclePartStruct housingVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_PART_GEAR_HOUSING + (index + 1), VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_ALUMINIUM);
        VehiclePartStruct legVehiclePartStruct = createTurningPart(
                ShipwrightSetting.SHIP_PART_GEAR + (index + 1), VehiclePartRole.LANDING_GEAR,
                minX + toX(spin, pivot, middle, length), pivot, minZ + toZ(spin, pivot, middle, length),
                resolveFallAxis(spin), resolveFallAngle(spin, ShipwrightSetting.SHIP_GEAR_FOLD_DEGREES));

        addTurnedBox(housingVehiclePartStruct, minX, minZ, spin, length, inset, floor, inset, length - inset,
                floor + ShipwrightSetting.SHIP_GEAR_HOUSING_SUB_VOXELS, width - inset);
        addTurnedBox(legVehiclePartStruct, minX, minZ, spin, length, pivot - leg, pivot - leg, middle - leg, foot,
                pivot + leg, middle + leg);
        addTurnedBox(legVehiclePartStruct, minX, minZ, spin, length, foot, pivot - footHeight, middle - footWidth,
                reach, pivot + footHeight, middle + footWidth);
        shipLayoutStruct.addPart(housingVehiclePartStruct);
        shipLayoutStruct.addPart(legVehiclePartStruct);
    }

    private void buildNavigationTable(ShipLayoutStruct shipLayoutStruct, int minX, int floor, int minZ) {

        int size = ShipwrightSetting.SHIP_NAVIGATION_OCTANTS * ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int middleX = minX + size / EngineSetting.HALVES_PER_WHOLE;
        int middleZ = minZ + size / EngineSetting.HALVES_PER_WHOLE;
        int pedestal = ShipwrightSetting.SHIP_NAVIGATION_PEDESTAL_HALF_SUB_VOXELS;
        int lamp = ShipwrightSetting.SHIP_NAVIGATION_LAMP_HALF_SUB_VOXELS;
        int top = floor + ShipwrightSetting.SHIP_NAVIGATION_HEIGHT_SUB_VOXELS;
        int slab = top - ShipwrightSetting.SHIP_NAVIGATION_TOP_SUB_VOXELS;
        VehiclePartStruct pedestalVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_PART_NAVIGATION_PEDESTAL, VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_ALUMINIUM);
        VehiclePartStruct lampVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_PART_NAVIGATION_LAMP, VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_GLOW);
        VehiclePartStruct tableVehiclePartStruct = createTurningPart(
                ShipwrightSetting.SHIP_PART_NAVIGATION, VehiclePartRole.NAVIGATION, middleX, top, middleZ,
                EngineSetting.AXIS_Y, 0f);

        tableVehiclePartStruct.setTextureName(ShipwrightSetting.SHIP_TEXTURE_PLASTIC);
        pedestalVehiclePartStruct.addBox(middleX - pedestal, floor, middleZ - pedestal, middleX + pedestal, slab,
                middleZ + pedestal);
        tableVehiclePartStruct.addBox(minX + pedestal, slab, minZ, minX + size - pedestal, top, minZ + size);
        tableVehiclePartStruct.addBox(minX, slab, minZ + pedestal, minX + pedestal, top, minZ + size - pedestal);
        tableVehiclePartStruct.addBox(minX + size - pedestal, slab, minZ + pedestal, minX + size, top,
                minZ + size - pedestal);
        lampVehiclePartStruct.addBox(middleX - lamp, top, middleZ - lamp, middleX + lamp, top + 1, middleZ + lamp);
        shipLayoutStruct.addPart(pedestalVehiclePartStruct);
        shipLayoutStruct.addPart(tableVehiclePartStruct);
        shipLayoutStruct.addPart(lampVehiclePartStruct);
    }

    private void buildLaser(ShipLayoutStruct shipLayoutStruct, int index, int minX, int floor, int minZ) {

        int size = ShipwrightSetting.SHIP_FITTING_OCTANTS * ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int middleX = minX + size / EngineSetting.HALVES_PER_WHOLE;
        int middleZ = minZ + size / EngineSetting.HALVES_PER_WHOLE;
        int inset = ShipwrightSetting.SHIP_LASER_BASE_INSET_SUB_VOXELS;
        int base = floor + ShipwrightSetting.SHIP_LASER_BASE_SUB_VOXELS;
        int post = ShipwrightSetting.SHIP_LASER_POST_HALF_SUB_VOXELS;
        int pivotY = floor + ShipwrightSetting.SHIP_LASER_PIVOT_SUB_VOXELS;
        int head = ShipwrightSetting.SHIP_LASER_HEAD_HALF_SUB_VOXELS;
        int headHeight = ShipwrightSetting.SHIP_LASER_HEAD_HALF_HEIGHT_SUB_VOXELS;
        VehiclePartStruct mountVehiclePartStruct = ShipwrightDriveBranch.createPart(
                ShipwrightSetting.SHIP_PART_LASER_MOUNT + (index + 1), VehiclePartRole.STRUCTURE,
                ShipwrightSetting.SHIP_TEXTURE_IRON);
        VehiclePartStruct headVehiclePartStruct = createTurningPart(
                ShipwrightSetting.SHIP_PART_LASER + (index + 1), VehiclePartRole.LASER, middleX, pivotY, middleZ,
                EngineSetting.AXIS_Y, 0f);

        mountVehiclePartStruct.addBox(minX + inset, floor, minZ + inset, minX + size - inset, base,
                minZ + size - inset);
        mountVehiclePartStruct.addBox(middleX - post, base, middleZ - post, middleX + post, pivotY - headHeight,
                middleZ + post);
        headVehiclePartStruct.addBox(middleX - head, pivotY - headHeight, middleZ - head, middleX + head,
                pivotY + headHeight, middleZ + head);

        for (int side = -1; side <= 1; side += EngineSetting.SIGNS_PER_AXIS) {

            int barrelZ = middleZ + side * ShipwrightSetting.SHIP_LASER_BARREL_OFFSET_SUB_VOXELS;

            headVehiclePartStruct.addBox(middleX + head, pivotY - 1, barrelZ - 1,
                    middleX + head + ShipwrightSetting.SHIP_LASER_BARREL_SUB_VOXELS, pivotY + 1, barrelZ + 1);
        }

        shipLayoutStruct.addPart(mountVehiclePartStruct);
        shipLayoutStruct.addPart(headVehiclePartStruct);
    }

    // Ramps \\

    void addRamps(ShipLayoutStruct shipLayoutStruct) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        IntArrayList boxes = shipLayoutStruct.getRampBoxes();

        for (int i = 0; i < ShipLayoutStruct.countFittings(boxes); i++) {

            int spin = ShipLayoutStruct.getFittingBound(boxes, i, ShipwrightSetting.SHIP_FITTING_SPIN);
            int minX = ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_X) * octant;
            int minZ = ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MIN_Z) * octant;
            int top = ShipLayoutStruct.getFittingBound(boxes, i, EngineSetting.BOX_MAX_Y) * octant;

            buildRamp(shipLayoutStruct, i, minX, top, minZ, spin);
        }
    }

    private void buildRamp(
            ShipLayoutStruct shipLayoutStruct,
            int index,
            int minX,
            int top,
            int minZ,
            int spin) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int length = ShipwrightSetting.SHIP_RAMP_LENGTH_OCTANTS * octant;
        int width = ShipwrightSetting.SHIP_RAMP_WIDTH_OCTANTS * octant;
        int middle = width / EngineSetting.HALVES_PER_WHOLE;
        VehiclePartStruct rampVehiclePartStruct = createTurningPart(
                ShipwrightSetting.SHIP_PART_RAMP + (index + 1), VehiclePartRole.RAMP,
                minX + toX(spin, 0, middle, length), top, minZ + toZ(spin, 0, middle, length),
                resolveFallAxis(spin), resolveFallAngle(spin, ShipwrightSetting.SHIP_RAMP_OPEN_DEGREES));

        addTurnedBox(rampVehiclePartStruct, minX, minZ, spin, length, 0,
                top - ShipwrightSetting.SHIP_RAMP_THICKNESS_SUB_VOXELS, 0, length, top, width);
        shipLayoutStruct.addPart(rampVehiclePartStruct);
    }

    // Utility \\

    private static VehiclePartStruct createTurningPart(
            String partName,
            VehiclePartRole role,
            int pivotX,
            int pivotY,
            int pivotZ,
            int axis,
            float openAngle) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        return new VehiclePartStruct(partName, role, ShipwrightSetting.SHIP_TEXTURE_ALUMINIUM,
                VehicleSetting.VEHICLE_LINK_NONE, new Vector3(pivotX * scale, pivotY * scale, pivotZ * scale), axis,
                openAngle);
    }

    private static int resolveFallAxis(int spin) {
        return ShipCellUtility.stepX(spin) != 0 ? EngineSetting.AXIS_Z : EngineSetting.AXIS_X;
    }

    private static float resolveFallAngle(int spin, float degrees) {

        int hinge = (spin + WorldSetting.ENCODED_FACE_SPIN_COUNT / EngineSetting.HALVES_PER_WHOLE)
                % WorldSetting.ENCODED_FACE_SPIN_COUNT;

        return -ShipwrightSetting.SHIP_HINGE_SWING_SIGNS[hinge] * (float) Math.toRadians(degrees);
    }

    private static void addTurnedBox(
            VehiclePartStruct vehiclePartStruct,
            int minX,
            int minZ,
            int spin,
            int length,
            int fromAlong,
            int minY,
            int fromAcross,
            int toAlong,
            int maxY,
            int toAcross) {

        int fromX = toX(spin, fromAlong, fromAcross, length);
        int fromZ = toZ(spin, fromAlong, fromAcross, length);
        int toX = toX(spin, toAlong, toAcross, length);
        int toZ = toZ(spin, toAlong, toAcross, length);

        vehiclePartStruct.addBox(minX + Math.min(fromX, toX), minY, minZ + Math.min(fromZ, toZ),
                minX + Math.max(fromX, toX), maxY, minZ + Math.max(fromZ, toZ));
    }

    private static int toX(int spin, int along, int across, int length) {

        int step = ShipCellUtility.stepX(spin);

        return step == 0 ? across : step > 0 ? along : length - along;
    }

    private static int toZ(int spin, int along, int across, int length) {

        int step = ShipCellUtility.stepZ(spin);

        return step == 0 ? across : step > 0 ? along : length - along;
    }
}

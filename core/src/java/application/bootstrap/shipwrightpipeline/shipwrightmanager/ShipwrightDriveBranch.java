package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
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
     * sails, each built as parts of its own once the hull is laid. The
     * console is a pedestal with a slanted desk, steering as a helm does.
     * An inboard motor is an engine on the bottom deck turning a screw under
     * the stern, just aft of the rudder, the second and third to either side
     * of the first. An outboard motor clamps over an open deck's edge, its
     * shaft hanging clear of the widest the side reaches below it down to the
     * keel, its propeller at the foot. A fan is a great airscrew on a pylon
     * standing on an open deck. Every screw, propeller and fan is a motor
     * part, its blades crossed in the plane across the length so it spins
     * about its hub and drives along it. The envelope is built once the rig
     * stands, over everything aboard: a gas bag drawn as a smooth ellipsoid
     * of revolution about the length in rings of quads, as long and as broad
     * as shares of the hull, centred over the mooring post it is set down as, and tethered
     * to the edge of the highest deck under it either side by at least two
     * pairs of ropes. Every rule is one findDriveProblem query, asked by the
     * table before setting a drive down and by the compile before building
     * it.
     */

    // Internal
    private ShipwrightHullBranch shipwrightHullBranch;
    private ShipwrightFittingBranch shipwrightFittingBranch;

    // Scratch — main thread only
    private int[] extent;

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.extent = new int[2];
    }

    @Override
    protected void get() {
        this.shipwrightHullBranch = get(ShipwrightHullBranch.class);
        this.shipwrightFittingBranch = get(ShipwrightFittingBranch.class);
    }

    // Rules \\

    // Why a drive cannot stand at a cell, SHIP_PROBLEM_NONE when it can: an inboard motor on the bottom deck's open
    // floor with room for its screw under the stern, an outboard motor over an open deck's outermost octant, a fan on
    // open floor under the open sky, and the one envelope moored on open floor of the top deck. The index is the
    // drive's place in its list, INDEX_NOT_FOUND for one not yet set down
    String findDriveProblem(
            ShipBlueprintStruct blueprint,
            ShipLayoutStruct layout,
            ShipDrive drive,
            int cell,
            int index) {

        int count = index == EngineSetting.INDEX_NOT_FOUND ? blueprint.getDrives(drive).size() : index;

        return switch (drive) {
            case INBOARD -> ShipCellUtility.unpackLevel(cell) != 0 || !isOpenFloor(layout, cell, drive, false)
                    ? EngineSetting.SHIPWRIGHT_PROBLEM_INBOARD_FLOOR
                    : count >= EngineSetting.SHIP_MAX_SCREWS || shipwrightFittingBranch.findSternPost(layout,
                            EngineSetting.SHIP_SHEET_HALF_BREADTH) == EngineSetting.INDEX_NOT_FOUND
                                    ? EngineSetting.SHIPWRIGHT_PROBLEM_SCREW_ROOM
                                    : EngineSetting.SHIP_PROBLEM_NONE;
            case OUTBOARD -> isDeckEdge(layout, cell)
                    ? EngineSetting.SHIP_PROBLEM_NONE
                    : EngineSetting.SHIPWRIGHT_PROBLEM_OUTBOARD_EDGE;
            case FAN -> isOpenFloor(layout, cell, drive, true)
                    ? EngineSetting.SHIP_PROBLEM_NONE
                    : EngineSetting.SHIPWRIGHT_PROBLEM_FAN_FLOOR;
            case ENVELOPE -> count >= 1
                    ? EngineSetting.SHIPWRIGHT_PROBLEM_ENVELOPE_ONE
                    : isOpenFloor(layout, cell, drive, true)
                            ? EngineSetting.SHIP_PROBLEM_NONE
                            : EngineSetting.SHIPWRIGHT_PROBLEM_ENVELOPE_DECK;
        };
    }

    // True when a drive's whole footprint is open floor with nothing over it, and under the open sky when asked
    private boolean isOpenFloor(ShipLayoutStruct layout, int cell, ShipDrive drive, boolean underSky) {

        ShipOctantGridStruct grid = layout.getGrid();
        int floor = ShipCellUtility.unpackLevel(cell) * EngineSetting.SHIP_DECK_HEIGHT;
        int gridX = layout.getOriginX() + ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);
        int size = drive.getSize();

        if (layout.getSectionLayers() == 0 || !shipwrightHullBranch.isOpenFloor(grid, gridX, floor, z, size, size))
            return false;

        for (int dz = 0; dz < size && underSky; dz++)
            for (int dx = 0; dx < size; dx++)
                if (grid.get(gridX + dx, floor, z + dz) != ShipPiece.WEATHER_DECK)
                    return false;

        return true;
    }

    // True when a cell is the outermost octant of an open deck's floor on its side
    private boolean isDeckEdge(ShipLayoutStruct layout, int cell) {

        int floor = ShipCellUtility.unpackLevel(cell) * EngineSetting.SHIP_DECK_HEIGHT;
        int x = ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);

        return layout.getSectionLayers() > 0
                && layout.getSection(x, floor, ShipCellUtility.toSide(z)) == ShipCellUtility.toHalfBreadth(z) + 1
                && layout.getGrid().get(layout.getOriginX() + x, floor, z) == ShipPiece.WEATHER_DECK;
    }

    // Console \\

    // The console set down on its cell, refused off open floor
    void addConsole(ShipLayoutStruct layout, int cell) {

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int floor = ShipCellUtility.unpackLevel(cell) * EngineSetting.SHIP_DECK_HEIGHT;
        int gridX = layout.getOriginX() + ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);

        if (layout.getSectionLayers() == 0 || !shipwrightHullBranch.isOpenFloor(layout.getGrid(), gridX, floor, z, 1,
                EngineSetting.SHIP_FITTING_OCTANTS)) {
            layout.reportBuildProblem(EngineSetting.SHIPWRIGHT_PROBLEM_CONSOLE_FLOOR);
            return;
        }

        buildConsole(layout.getParts(), gridX * octant + octant / 2, (floor + 1) * octant, (z + 1) * octant);
    }

    // A pedestal under a desk slanting up toward the bow, over a point of the floor given in sub-voxels, its pivot at
    // the desk where the helmsman stands to it, added to the parts
    void buildConsole(ObjectArrayList<VehiclePartStruct> parts, int centerX, int floor, int centerZ) {

        int height = EngineSetting.SHIP_CONSOLE_HEIGHT;
        int desk = EngineSetting.SHIP_CONSOLE_DESK_SUB_VOXELS;
        int halfWidth = EngineSetting.SHIP_FITTING_OCTANTS * EngineSetting.SHIP_OCTANT_SUB_VOXELS / 2 - 1;
        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        VehiclePartStruct console = new VehiclePartStruct(
                EngineSetting.SHIP_PART_CONSOLE, VehiclePartRole.CONSOLE, EngineSetting.SHIP_TEXTURE_IRON,
                EngineSetting.SHIP_LINK_NONE, new Vector3(centerX * scale, (floor + height) * scale, centerZ * scale),
                EngineSetting.AXIS_Y, 0f);
        console.addBox(centerX - 2, floor, centerZ - halfWidth + 2, centerX + 2, floor + height - desk,
                centerZ + halfWidth - 2);
        console.addBox(centerX - 3, floor + height - desk, centerZ - halfWidth, centerX + 3,
                floor + height - desk / 2, centerZ + halfWidth);
        console.addBox(centerX - 3, floor + height - desk / 2, centerZ - halfWidth, centerX, floor + height,
                centerZ + halfWidth);

        parts.add(console);
    }

    // Drives \\

    // Every inboard motor, outboard motor and fan built where it was set down, each refused where it cannot stand
    void addDrives(ShipBlueprintStruct blueprint, ShipLayoutStruct layout) {

        VehiclePartStruct engines = createPart(
                EngineSetting.SHIP_PART_ENGINES, VehiclePartRole.STRUCTURE, EngineSetting.SHIP_TEXTURE_IRON);
        VehiclePartStruct mounts = createPart(
                EngineSetting.SHIP_PART_OUTBOARD_MOUNTS, VehiclePartRole.STRUCTURE, EngineSetting.SHIP_TEXTURE_IRON);
        VehiclePartStruct pylons = createPart(
                EngineSetting.SHIP_PART_FAN_PYLONS, VehiclePartRole.STRUCTURE, EngineSetting.SHIP_TEXTURE_SPAR);

        for (int i = 0; i < ShipDrive.VALUES.length; i++) {

            ShipDrive drive = ShipDrive.VALUES[i];
            IntArrayList cells = blueprint.getDrives(drive);

            for (int index = 0; index < cells.size(); index++) {

                int cell = cells.getInt(index);
                String problem = findDriveProblem(blueprint, layout, drive, cell, index);

                if (!problem.isEmpty()) {
                    layout.reportBuildProblem(problem);
                    continue;
                }

                switch (drive) {
                    case INBOARD -> addInboard(layout, cell, index, engines);
                    case OUTBOARD -> addOutboard(layout, cell, index, mounts);
                    case FAN -> addFan(layout, cell, index, pylons);
                    case ENVELOPE -> {
                    }
                }
            }
        }

        addIfBuilt(layout, engines);
        addIfBuilt(layout, mounts);
        addIfBuilt(layout, pylons);
    }

    // An engine standing on its square of the bottom deck and the screw it turns aft of the rudder, the screws of
    // later engines to either side of the first
    private void addInboard(ShipLayoutStruct layout, int cell, int index, VehiclePartStruct engines) {

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int center = EngineSetting.SHIP_SHEET_HALF_BREADTH;
        int gridX = layout.getOriginX() + ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);
        int post = shipwrightFittingBranch.findSternPost(layout, center);
        int keel = shipwrightHullBranch.findKeel(layout, post, center);
        int side = (index + 1) / 2 * ((index & 1) == 0 ? 1 : -1);
        int radius = EngineSetting.SHIP_SCREW_RADIUS_SUB_VOXELS;
        int hubX = (layout.getOriginX() + post - EngineSetting.SHIP_RUDDER_DEPTH) * octant
                - EngineSetting.SHIP_MOTOR_BLADE_SUB_VOXELS * 2;

        addEngine(engines, gridX * octant, octant, z * octant);
        layout.addPart(buildPropeller(EngineSetting.SHIP_PART_SCREW + (index + 1), hubX, keel * octant + radius + 1,
                (center + side * EngineSetting.SHIP_SCREW_SPACING) * octant, radius));
    }

    // An engine block over its square of floor from a corner given in sub-voxels
    void addEngine(VehiclePartStruct engines, int minX, int floor, int minZ) {

        int size = EngineSetting.SHIP_ENGINE_OCTANTS * EngineSetting.SHIP_OCTANT_SUB_VOXELS;

        engines.addBox(minX + 1, floor, minZ + 1, minX + size - 1, floor + size - 2, minZ + size - 1);
        engines.addBox(minX + 3, floor + size - 2, minZ + 3, minX + size - 3, floor + size, minZ + size - 3);
    }

    // An outboard motor clamped over a deck's edge, its head on the deck, its shaft hanging outboard clear of the
    // widest the side reaches below and down to the keel, its propeller at the foot
    private void addOutboard(ShipLayoutStruct layout, int cell, int index, VehiclePartStruct mounts) {

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int center = EngineSetting.SHIP_SHEET_HALF_BREADTH;
        int floor = ShipCellUtility.unpackLevel(cell) * EngineSetting.SHIP_DECK_HEIGHT;
        int x = ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);
        int side = ShipCellUtility.toSide(z);
        boolean starboard = side == EngineSetting.SHIP_SIDE_STARBOARD;
        int widest = 0;

        for (int y = 0; y <= floor; y++)
            widest = Math.max(widest, layout.getSection(x, y, side));

        int shaft = EngineSetting.SHIP_OUTBOARD_SHAFT_SUB_VOXELS;
        int radius = EngineSetting.SHIP_OUTBOARD_RADIUS_SUB_VOXELS;
        int shaftZ = Math.clamp(starboard ? (center + widest) * octant + shaft * 2 : (center - widest) * octant
                - shaft * 2, radius, EngineSetting.SHIP_SHEET_BREADTH * octant - radius);
        int shaftX = (layout.getOriginX() + x) * octant + octant / 2;
        int deckTop = (floor + 1) * octant;
        int foot = Math.max(radius, shipwrightHullBranch.findKeel(layout, x, center) * octant + radius);

        addOutboardMount(mounts, shaftX, deckTop, z * octant, shaftZ, foot);
        layout.addPart(buildPropeller(EngineSetting.SHIP_PART_OUTBOARD + (index + 1),
                shaftX - EngineSetting.SHIP_MOTOR_BLADE_SUB_VOXELS * 2, foot, shaftZ, radius));
    }

    // An outboard motor's head over the edge octant from its corner across the breadth given, an arm out to its
    // shaft, and the shaft hanging down to its foot, all in sub-voxels
    void addOutboardMount(VehiclePartStruct mounts, int shaftX, int deckTop, int edgeZ, int shaftZ, int foot) {

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int head = EngineSetting.SHIP_OUTBOARD_HEAD_SUB_VOXELS;
        int shaft = EngineSetting.SHIP_OUTBOARD_SHAFT_SUB_VOXELS;
        int top = deckTop + head;

        mounts.addBox(shaftX - head / 2, deckTop, edgeZ + 1, shaftX + head / 2, top, edgeZ + octant - 1);
        mounts.addBox(shaftX - shaft / 2, top - shaft, Math.min(edgeZ + octant / 2, shaftZ), shaftX + shaft / 2, top,
                Math.max(edgeZ + octant / 2, shaftZ) + shaft);
        mounts.addBox(shaftX - shaft / 2, foot, shaftZ - shaft / 2, shaftX + shaft / 2, top, shaftZ + shaft / 2);
    }

    // A fan on a pylon over its square of open deck, its airscrew at the pylon's head
    private void addFan(ShipLayoutStruct layout, int cell, int index, VehiclePartStruct pylons) {

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int floor = ShipCellUtility.unpackLevel(cell) * EngineSetting.SHIP_DECK_HEIGHT;
        int gridX = layout.getOriginX() + ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);

        layout.addPart(buildFan(pylons, EngineSetting.SHIP_PART_FAN + (index + 1), gridX * octant,
                (floor + 1) * octant, z * octant));
    }

    // A pylon over a square of floor from its corner in sub-voxels, added to the pylons, and the fan at its head,
    // its blades as wide as the breadth and the pylon's height allow
    VehiclePartStruct buildFan(VehiclePartStruct pylons, String fanName, int minX, int floor, int minZ) {

        int size = ShipDrive.FAN.getSize() * EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int hub = EngineSetting.SHIP_FAN_HUB_SUB_VOXELS;
        int centerX = minX + size / 2;
        int centerZ = minZ + size / 2;
        int hubY = floor + EngineSetting.SHIP_FAN_PYLON_OCTANTS * EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int radius = Math.min(EngineSetting.SHIP_FAN_RADIUS_SUB_VOXELS, Math.min(hubY - floor - hub,
                Math.min(centerZ, EngineSetting.SHIP_SHEET_BREADTH * EngineSetting.SHIP_OCTANT_SUB_VOXELS
                        - centerZ)));

        pylons.addBox(minX + 1, floor, minZ + 1, minX + size - 1, floor + 2, minZ + size - 1);
        pylons.addBox(centerX - hub / 2, floor + 2, centerZ - hub / 2, centerX + hub / 2, hubY + hub / 2,
                centerZ + hub / 2);

        return buildPropeller(fanName, centerX - hub, hubY, centerZ, radius);
    }

    // A motor's blades crossed in the plane across the length about a hub given in sub-voxels, spinning about the
    // length at the hub
    VehiclePartStruct buildPropeller(String partName, int hubX, int hubY, int hubZ, int radius) {

        int blade = EngineSetting.SHIP_MOTOR_BLADE_SUB_VOXELS;
        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        VehiclePartStruct propeller = new VehiclePartStruct(
                partName, VehiclePartRole.MOTOR, EngineSetting.SHIP_TEXTURE_IRON, EngineSetting.SHIP_LINK_NONE,
                new Vector3(hubX * scale, hubY * scale, hubZ * scale), EngineSetting.AXIS_X, 0f);
        propeller.addBox(hubX - blade, hubY - blade, hubZ - blade, hubX + blade, hubY + blade, hubZ + blade);
        propeller.addBox(hubX - blade / 2, hubY - radius, hubZ - blade, hubX + blade / 2, hubY + radius,
                hubZ + blade);
        propeller.addBox(hubX - blade / 2, hubY - blade, hubZ - radius, hubX + blade / 2, hubY + blade,
                hubZ + radius);

        return propeller;
    }

    // Envelope \\

    // The envelope over everything aboard, centred along the length over its mooring post and tethered to the deck
    // edges under it; built once the rig stands, so it clears the tallest mast
    void addEnvelope(ShipBlueprintStruct blueprint, ShipLayoutStruct layout) {

        IntArrayList cells = blueprint.getDrives(ShipDrive.ENVELOPE);

        if (cells.isEmpty() || !blueprint.resolveExtent(extent))
            return;

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int cell = cells.getInt(0);
        int floor = ShipCellUtility.unpackLevel(cell) * EngineSetting.SHIP_DECK_HEIGHT;
        int gridX = layout.getOriginX() + ShipCellUtility.unpackX(cell);
        int z = ShipCellUtility.unpackZ(cell);
        int size = ShipDrive.ENVELOPE.getSize() * octant;
        int halfLength = Math.round((extent[1] - extent[0] + 1) * octant * EngineSetting.SHIP_ENVELOPE_LENGTH_SHARE
                * 0.5f);
        int middleX = gridX * octant + size / 2;
        int minX = Math.max(0, middleX - halfLength);
        int maxX = Math.min((layout.getOriginX() + EngineSetting.SHIP_SHEET_LENGTH) * octant, middleX + halfLength);
        int widest = 0;

        for (int x = 0; x < EngineSetting.SHIP_SHEET_LENGTH; x++)
            widest = Math.max(widest, shipwrightHullBranch.findWidestSection(layout, x));

        int radius = Math.max(EngineSetting.SHIP_FITTING_OCTANTS * octant, Math.min(
                EngineSetting.SHIP_SHEET_HALF_BREADTH * octant - 1,
                Math.round(Math.min(widest * octant * EngineSetting.SHIP_ENVELOPE_BEAM_SHARE,
                        (maxX - minX) * EngineSetting.SHIP_ENVELOPE_MAX_RADIUS_SHARE))));
        int middleY = findTop(layout) + EngineSetting.SHIP_ENVELOPE_CLEARANCE * octant + radius;
        int middleZ = EngineSetting.SHIP_SHEET_HALF_BREADTH * octant;
        VehiclePartStruct mooring = createPart(
                EngineSetting.SHIP_PART_MOORING, VehiclePartRole.STRUCTURE, EngineSetting.SHIP_TEXTURE_IRON);
        VehiclePartStruct tethers = createPart(
                EngineSetting.SHIP_PART_TETHERS, VehiclePartRole.RIGGING, EngineSetting.SHIP_TEXTURE_ROPE);

        mooring.addBox(gridX * octant + 1, (floor + 1) * octant, z * octant + 1, gridX * octant + size - 1,
                (floor + 2) * octant, z * octant + size - 1);
        layout.addPart(buildEnvelope(minX, maxX, middleY, middleZ, radius));
        layout.addPart(mooring);
        addTethers(blueprint, layout, minX, maxX, middleY, middleZ, radius, tethers);
        addIfBuilt(layout, tethers);
    }

    // At least two pairs of tethers, more as the envelope is longer, each from the envelope's belly either side
    // down to the edge of the highest deck under it, tied off at its bulwark's height
    private void addTethers(
            ShipBlueprintStruct blueprint,
            ShipLayoutStruct layout,
            int minX,
            int maxX,
            int middleY,
            int middleZ,
            int radius,
            VehiclePartStruct tethers) {

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int pairs = Math.max(EngineSetting.SHIP_ENVELOPE_MIN_TETHER_PAIRS,
                Math.round((maxX - minX) / (float) (EngineSetting.SHIP_ENVELOPE_TETHER_SPACING * octant)));
        float halfLength = (maxX - minX) * 0.5f;
        float middleX = (minX + maxX) * 0.5f;

        for (int pair = 0; pair < pairs; pair++) {

            int x = Math.round(minX + (pair + 0.5f) * (maxX - minX) / pairs);
            int sheetX = x / octant - layout.getOriginX();
            int deck = blueprint.findHighestDeck(Math.clamp(sheetX, 0, EngineSetting.SHIP_SHEET_LENGTH - 1));

            if (deck == EngineSetting.SHIP_DECK_NONE)
                continue;

            int floor = deck * EngineSetting.SHIP_DECK_HEIGHT;
            int tie = (floor + 1 + EngineSetting.SHIP_BULWARK_HEIGHT) * octant;
            float along = (x - middleX) / halfLength;
            float reach = radius * (float) Math.sqrt(Math.max(0f, 1f - along * along))
                    * EngineSetting.SHIP_ENVELOPE_BELLY_SHARE;

            for (int side = 0; side < EngineSetting.SHIP_SIDE_COUNT; side++) {

                int section = layout.getSection(sheetX, floor, side);
                int outward = side == EngineSetting.SHIP_SIDE_STARBOARD ? 1 : -1;

                if (section == 0)
                    continue;

                ShipRopeUtility.addRope(tethers, x, Math.round(middleY - reach), middleZ + Math.round(reach) * outward,
                        x, tie, middleZ + (section * octant - octant / 2) * outward);
            }
        }
    }

    // A gas bag between two ends in sub-voxels, a smooth ellipsoid of revolution about the length: rings of quads
    // SHIP_ENVELOPE_RINGS along it and SHIP_ENVELOPE_SEGMENTS round it, spaced by angle so the ends are as round as
    // the middle, each quad shaded as the axis its outward side faces nearest
    VehiclePartStruct buildEnvelope(int minX, int maxX, int middleY, int middleZ, int radius) {

        int rings = EngineSetting.SHIP_ENVELOPE_RINGS;
        int segments = EngineSetting.SHIP_ENVELOPE_SEGMENTS;
        float middleX = (minX + maxX) * 0.5f;
        float halfLength = (maxX - minX) * 0.5f;
        VehiclePartStruct envelope = createPart(
                EngineSetting.SHIP_PART_ENVELOPE, VehiclePartRole.ENVELOPE, EngineSetting.SHIP_TEXTURE_SAIL);

        for (int ring = 0; ring < rings; ring++) {

            double fore = Math.PI * ring / rings;
            double aft = Math.PI * (ring + 1) / rings;
            int foreX = Math.round(middleX - halfLength * (float) Math.cos(fore));
            int aftX = Math.round(middleX - halfLength * (float) Math.cos(aft));
            float foreReach = radius * (float) Math.sin(fore);
            float aftReach = radius * (float) Math.sin(aft);
            float along = (float) -Math.cos((fore + aft) * 0.5) * radius / Math.max(1f, halfLength);

            for (int segment = 0; segment < segments; segment++) {

                double from = 2.0 * Math.PI * segment / segments;
                double to = 2.0 * Math.PI * (segment + 1) / segments;
                float acrossY = (float) Math.cos((from + to) * 0.5);
                float acrossZ = (float) Math.sin((from + to) * 0.5);

                envelope.addQuad(resolveFacing(along, acrossY, acrossZ),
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

        return envelope;
    }

    // The face a quad is shaded as: the axis its outward side runs nearest, either way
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

    // The highest sub-voxel any part built so far reaches
    private static int findTop(ShipLayoutStruct layout) {

        int top = 0;
        ObjectArrayList<VehiclePartStruct> parts = layout.getParts();

        for (int i = 0; i < parts.size(); i++)
            top = Math.max(top, parts.get(i).getMaxY());

        return top;
    }

    // Utility \\

    private static void addIfBuilt(ShipLayoutStruct layout, VehiclePartStruct part) {

        if (!part.isEmpty())
            layout.addPart(part);
    }

    private static VehiclePartStruct createPart(String partName, VehiclePartRole role, String textureName) {
        return new VehiclePartStruct(
                partName, role, textureName, EngineSetting.SHIP_LINK_NONE, new Vector3(), EngineSetting.AXIS_Y, 0f);
    }
}

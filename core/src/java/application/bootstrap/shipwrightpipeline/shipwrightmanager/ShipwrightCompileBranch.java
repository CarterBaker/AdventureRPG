package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPiece;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleDesignStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandlingStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShipwrightCompileBranch extends BranchPackage {

    /*
     * Compiles a blueprint into what it is built of, the one way a ship drawn at the drafting table becomes a ship.
     * Every deck must be drawn, and every piece of a deck above the bottom — a forecastle and a poop are two pieces of
     * one deck — must rest on the deck below. The octant grid is laid out round the sheet with room aft for the rudder
     * and headroom for deckhouses and bulwarks; the hull, its decks, bulwarks, waist, walls, railings and lips, stairs,
     * ladders, boarding ladders, hatches, grates, glass floors, roofs, doors, windows, gun platforms and their ports
     * and the ladders let into the side are laid into it through ShipwrightHullBranch and ShipwrightFittingBranch, and
     * every piece merged into its part, every rail built as posts under a handrail. The bowsprit, helm or console,
     * capstan, machines, rudder, anchors, lids, covers, ladders, boarding ladders, glass and the whole rig are then
     * built as parts of their own, the envelope over all of it, and the cargo is placed and checked against everything
     * solid. Last the ship is weighed, every box by what it is made of and the envelope by its skin alone, and floated:
     * stone ballast is laid along its bottom until it sinks to its share of the height the sea may rise to before it
     * comes aboard, no deeper than its share of its beam, or none when it is heavy enough already, and the draft it
     * floats at follows from what it then weighs, so where the water sits is worked out, never drawn. Every window in
     * the side the sea then reaches is framed in iron as a porthole, and the ship is floated again with its frames
     * aboard; last it is dressed in its style. A hull too short, too round or too blunt at its waterline to sail, or
     * one that would sink, is a problem in its shape. An airship or a spaceship never needs the sea: it is weighed
     * without ballast, stands at whatever draft it would float at, and its shape is its own affair; a ship with no open
     * decks is glazed flush with her planking, a whole octant thick, so she holds her air. A compiled layout becomes a
     * VehicleDesignStruct, named for the vehicle it is registered as, with every handling value at its default and the
     * drag along its length left to the shape of its bow.
     */

    // Internal
    private ShipwrightHullBranch shipwrightHullBranch;
    private ShipwrightRigBranch shipwrightRigBranch;
    private ShipwrightFittingBranch shipwrightFittingBranch;
    private ShipwrightDriveBranch shipwrightDriveBranch;
    private ShipwrightStyleBranch shipwrightStyleBranch;
    private ShipwrightSurveyBranch shipwrightSurveyBranch;
    private VehicleManager vehicleManager;

    // Internal \\

    @Override
    protected void get() {

        this.shipwrightHullBranch = get(ShipwrightHullBranch.class);
        this.shipwrightRigBranch = get(ShipwrightRigBranch.class);
        this.shipwrightFittingBranch = get(ShipwrightFittingBranch.class);
        this.shipwrightDriveBranch = get(ShipwrightDriveBranch.class);
        this.shipwrightStyleBranch = get(ShipwrightStyleBranch.class);
        this.shipwrightSurveyBranch = get(ShipwrightSurveyBranch.class);
        this.vehicleManager = get(VehicleManager.class);
    }

    // Compile \\

    void compile(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        lay(shipBlueprintStruct, shipLayoutStruct, shipBlueprintStruct.hasLift());

        if (shipLayoutStruct.isFlying() && shipBlueprintStruct.getCategory().isOpenDecked()
                && !shipwrightSurveyBranch.isLifted(shipLayoutStruct))
            lay(shipBlueprintStruct, shipLayoutStruct, false);
    }

    private void lay(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct, boolean flying) {

        shipLayoutStruct.clear(ShipwrightSetting.SHIP_AFT_MARGIN);
        shipLayoutStruct.setFlying(flying);

        if (!shipBlueprintStruct.hasHull()) {
            shipLayoutStruct.reportShapeProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_NO_HULL);
            return;
        }

        verifyDecks(shipBlueprintStruct, shipLayoutStruct);
        shipwrightHullBranch.laySections(shipBlueprintStruct, shipLayoutStruct);
        shipLayoutStruct.getGrid().reset(
                ShipwrightSetting.SHIP_AFT_MARGIN + ShipwrightSetting.SHIP_SHEET_LENGTH,
                shipLayoutStruct.getSectionLayers() + ShipwrightSetting.SHIP_HEADROOM,
                ShipwrightSetting.SHIP_SHEET_BREADTH);

        shipwrightHullBranch.layShell(shipLayoutStruct);
        shipwrightHullBranch.layBulwarks(shipBlueprintStruct, shipLayoutStruct);
        shipwrightHullBranch.layWaists(shipBlueprintStruct, shipLayoutStruct);
        shipwrightHullBranch.layWalls(shipBlueprintStruct, shipLayoutStruct);
        shipwrightHullBranch.layStairs(shipBlueprintStruct, shipLayoutStruct);
        shipwrightHullBranch.layLadders(shipBlueprintStruct, shipLayoutStruct);
        shipwrightHullBranch.layBoardingLadders(shipBlueprintStruct, shipLayoutStruct);
        shipwrightHullBranch.layHatches(shipBlueprintStruct, shipLayoutStruct);
        shipwrightHullBranch.layRamps(shipBlueprintStruct, shipLayoutStruct);
        shipwrightHullBranch.layCovers(shipBlueprintStruct, shipLayoutStruct);
        shipwrightHullBranch.layRoofs(shipBlueprintStruct, shipLayoutStruct);
        shipwrightFittingBranch.cutOpenings(shipBlueprintStruct, shipLayoutStruct);
        shipwrightHullBranch.layHullLadders(shipBlueprintStruct, shipLayoutStruct);

        mergePieces(shipLayoutStruct, !shipBlueprintStruct.getCategory().isOpenDecked());

        if (!flying || !shipBlueprintStruct.getMasts().isEmpty())
            shipwrightRigBranch.addBowsprit(shipBlueprintStruct, shipLayoutStruct);

        shipwrightFittingBranch.addFittings(shipBlueprintStruct, shipLayoutStruct);
        shipwrightRigBranch.addRig(shipBlueprintStruct, shipLayoutStruct);
        shipwrightDriveBranch.addEnvelope(shipBlueprintStruct, shipLayoutStruct);
        shipwrightFittingBranch.addCargo(shipBlueprintStruct, shipLayoutStruct);

        floatHull(shipBlueprintStruct, shipLayoutStruct);

        if (!flying && shipwrightFittingBranch.addPortholes(shipLayoutStruct))
            floatHull(shipBlueprintStruct, shipLayoutStruct);

        if (!flying)
            verifyWaterline(shipLayoutStruct);

        shipwrightStyleBranch.dress(shipBlueprintStruct, shipLayoutStruct);
    }

    // Decks \\

    private void verifyDecks(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {
        for (int deck = 0; deck < shipBlueprintStruct.getDeckCount(); deck++) {

            String deckName = ShipwrightSetting.SHIPWRIGHT_TEXT_DECK + (deck + 1);

            if (!shipBlueprintStruct.isDeckDrawn(deck))
                shipLayoutStruct.reportShapeProblem(deckName + ShipwrightSetting.SHIPWRIGHT_PROBLEM_DECK_EMPTY);
            else if (deck > 0 && !restsOn(shipBlueprintStruct, deck))
                shipLayoutStruct.reportShapeProblem(deckName + ShipwrightSetting.SHIPWRIGHT_PROBLEM_DECK_FLOATING);
        }
    }

    private boolean restsOn(ShipBlueprintStruct shipBlueprintStruct, int deck) {

        boolean inPiece = false;
        boolean resting = false;

        for (int x = 0; x <= ShipwrightSetting.SHIP_SHEET_LENGTH; x++) {

            boolean here = shipBlueprintStruct.getOutline(deck, x) > 0;

            if (!here && inPiece && !resting)
                return false;

            if (!here || !inPiece)
                resting = false;

            inPiece = here;
            resting |= here && shipBlueprintStruct.getOutline(deck - 1, x) > 0;
        }

        return true;
    }

    // Pieces \\

    void mergePieces(ShipLayoutStruct shipLayoutStruct, boolean sealed) {
        for (int i = 0; i < ShipPiece.VALUES.length; i++) {

            ShipPiece piece = ShipPiece.VALUES[i];
            VehiclePartStruct vehiclePartStruct = new VehiclePartStruct(
                    piece.getPartName(),
                    piece.getRole(),
                    piece.getTextureName(),
                    VehicleSetting.VEHICLE_LINK_NONE,
                    new Vector3(),
                    EngineSetting.AXIS_Y,
                    0f);

            boolean built = switch (piece.getShape()) {
                case RAILING -> shipwrightHullBranch.addRailings(shipLayoutStruct.getGrid(), vehiclePartStruct);
                case PANE -> sealed ? shipLayoutStruct.getGrid().mergeInto(piece, vehiclePartStruct)
                        : shipwrightHullBranch.addPanes(shipLayoutStruct.getGrid(), vehiclePartStruct);
                default -> shipLayoutStruct.getGrid().mergeInto(piece, vehiclePartStruct);
            };

            if (built)
                shipLayoutStruct.addPart(vehiclePartStruct);
        }
    }

    // Float \\

    private void floatHull(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        if (shipLayoutStruct.isFlying()) {
            settleHull(shipBlueprintStruct, shipLayoutStruct);
            return;
        }

        ObjectArrayList<VehiclePartStruct> parts = shipLayoutStruct.getParts();
        float sill = shipLayoutStruct.getSillHeight();
        float[] weight = weighParts(parts);
        float structure = weight[0];
        float target = Math.min(sill * ShipwrightSetting.SHIP_DRAFT_SHARE,
                resolveBeam(shipLayoutStruct) * ShipwrightSetting.SHIP_DRAFT_BEAM_SHARE);
        float ballast = Math.max(0f,
                vehicleManager.resolveDisplacement(shipBlueprintStruct.getDisplayName(), parts, target) - structure);
        float mass = structure + ballast;
        float draft = ballast > 0f ? target
                : vehicleManager.solveDraft(shipBlueprintStruct.getDisplayName(), parts, mass);

        float moment = weight[1] + ballast * resolveBallastHeight(shipBlueprintStruct, ballast);

        shipLayoutStruct.setWeight(structure, ballast, moment / Math.max(mass, EngineSetting.DIVISION_EPSILON));

        if (draft == VehicleSetting.VEHICLE_DRAFT_SINKS || draft >= sill) {
            shipLayoutStruct.reportShapeProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_SINKS);
            return;
        }

        if (draft >= shipLayoutStruct.getOpeningSill())
            shipLayoutStruct.reportShapeProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_OPENING_SUBMERGED);

        shipLayoutStruct.setDraft(draft);
    }

    private void settleHull(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        ObjectArrayList<VehiclePartStruct> parts = shipLayoutStruct.getParts();
        float[] weight = weighParts(parts);
        float draft = vehicleManager.solveDraft(shipBlueprintStruct.getDisplayName(), parts, weight[0]);

        shipLayoutStruct.setWeight(weight[0], 0f, weight[1] / Math.max(weight[0], EngineSetting.DIVISION_EPSILON));
        shipLayoutStruct.setDraft(draft == VehicleSetting.VEHICLE_DRAFT_SINKS ? shipLayoutStruct.getSillHeight()
                : Math.min(draft, shipLayoutStruct.getSillHeight()));
    }

    private float[] weighParts(ObjectArrayList<VehiclePartStruct> parts) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        float mass = 0f;
        float moment = 0f;

        for (int i = 0; i < parts.size(); i++) {

            VehiclePartStruct vehiclePartStruct = parts.get(i);
            float density = resolveDensity(vehiclePartStruct.getTextureName());

            if (vehiclePartStruct.getRole() == VehiclePartRole.ENVELOPE) {

                float skin = weighSkin(vehiclePartStruct);

                mass += skin;
                moment += skin * (vehiclePartStruct.getMinY() + vehiclePartStruct.getMaxY()) * EngineSetting.HALF
                        * scale;
                continue;
            }

            for (int box = 0; box < vehiclePartStruct.getBoxCount(); box++) {

                float sizeX = (vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_X)
                        - vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_X)) * scale;
                float sizeY = (vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Y)
                        - vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Y)) * scale;
                float sizeZ = (vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Z)
                        - vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Z)) * scale;
                float boxMass = sizeX * sizeY * sizeZ * density;
                float middle = (vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Y)
                        + vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Y)) * EngineSetting.HALF * scale;

                mass += boxMass;
                moment += boxMass * middle;
            }
        }

        return new float[] { mass, moment };
    }

    private static float weighSkin(VehiclePartStruct envelopeVehiclePartStruct) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        float length = (envelopeVehiclePartStruct.getMaxX() - envelopeVehiclePartStruct.getMinX()) * scale;
        float diameter = (envelopeVehiclePartStruct.getMaxY() - envelopeVehiclePartStruct.getMinY()) * scale;

        return (float) Math.PI * length * diameter * ShipwrightSetting.SHIP_ENVELOPE_SKIN_MASS;
    }

    private float resolveDensity(String textureName) {

        for (int i = 0; i < ShipwrightSetting.SHIP_MATERIAL_TEXTURES.length; i++)
            if (ShipwrightSetting.SHIP_MATERIAL_TEXTURES[i].equals(textureName))
                return ShipwrightSetting.SHIP_MATERIAL_DENSITIES[i];

        return ShipwrightSetting.SHIP_MATERIAL_DENSITY_DEFAULT;
    }

    private float resolveBeam(ShipLayoutStruct shipLayoutStruct) {

        int widest = 0;

        for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++)
            widest = Math.max(widest, shipwrightHullBranch.findWidestSection(shipLayoutStruct, x));

        return widest * ShipwrightSetting.SHIP_SIDES * GeometrySetting.SUB_BLOCK_SIZE;
    }

    private float resolveBallastHeight(ShipBlueprintStruct shipBlueprintStruct, float ballast) {

        float octantArea = GeometrySetting.SUB_BLOCK_SIZE * GeometrySetting.SUB_BLOCK_SIZE;
        float area = 0f;

        for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++)
            for (int side = 0; side < ShipwrightSetting.SHIP_SIDE_COUNT; side++)
                area += shipBlueprintStruct.getOutline(0, x, side) * octantArea;

        float depth = ballast / ShipwrightSetting.SHIP_BALLAST_DENSITY / Math.max(area, octantArea);

        return GeometrySetting.SUB_BLOCK_SIZE + depth * EngineSetting.HALF;
    }

    // Waterline \\

    private void verifyWaterline(ShipLayoutStruct shipLayoutStruct) {

        if (!shipLayoutStruct.isAfloat())
            return;

        int layer = Math.max(0, Math.min(shipLayoutStruct.getSectionLayers() - 1,
                (int) Math.ceil(shipLayoutStruct.getDraft() / GeometrySetting.SUB_BLOCK_SIZE) - 1));
        int stern = EngineSetting.INDEX_NOT_FOUND;
        int stem = EngineSetting.INDEX_NOT_FOUND;
        int fullest = EngineSetting.INDEX_NOT_FOUND;
        int widest = 0;

        for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++) {

            int halfBeam = shipLayoutStruct.getWaterlineSection(x, layer);

            if (halfBeam == 0)
                continue;

            if (stern == EngineSetting.INDEX_NOT_FOUND)
                stern = x;

            stem = x;

            if (halfBeam >= widest) {
                widest = halfBeam;
                fullest = x;
            }
        }

        if (stern == EngineSetting.INDEX_NOT_FOUND)
            return;

        float length = (stem - stern + 1) * GeometrySetting.SUB_BLOCK_SIZE;
        float beam = widest * ShipwrightSetting.SHIP_SIDES * GeometrySetting.SUB_BLOCK_SIZE;
        float entry = (float) Math.toDegrees(Math.atan2(widest, stem - fullest + 1));

        shipLayoutStruct.setWaterline(length, beam, entry);

        if (length < ShipwrightSetting.SHIP_MIN_WATERLINE_LENGTH)
            shipLayoutStruct.reportShapeProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_TOO_SHORT);
        else if (length < beam * ShipwrightSetting.SHIP_MIN_LENGTH_BEAM_RATIO)
            shipLayoutStruct.reportShapeProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_TOO_ROUND);
        else if (entry > ShipwrightSetting.SHIP_MAX_ENTRY_DEGREES)
            shipLayoutStruct.reportShapeProblem(ShipwrightSetting.SHIPWRIGHT_PROBLEM_TOO_BLUNT);
    }

    // Design \\

    VehicleDesignStruct toDesign(
            ShipBlueprintStruct shipBlueprintStruct,
            ShipLayoutStruct shipLayoutStruct,
            String vehicleName) {

        ObjectArrayList<VehiclePartStruct> parts = new ObjectArrayList<>(shipLayoutStruct.getParts());
        ObjectArrayList<FurnishingSlotStruct> cargoSlots = new ObjectArrayList<>(shipLayoutStruct.getCargoSlots());

        return new VehicleDesignStruct(
                vehicleName,
                shipBlueprintStruct.getDisplayName(),
                shipBlueprintStruct.getCategory(),
                shipLayoutStruct.isFlying(),
                parts,
                shipLayoutStruct.getDraft(),
                shipLayoutStruct.getCenterOfMassHeight(),
                createHandling(),
                cargoSlots);
    }

    private VehicleHandlingStruct createHandling() {
        return new VehicleHandlingStruct(
                ShipwrightSetting.DEFAULT_VEHICLE_SWAY_DRAG,
                ShipwrightSetting.DEFAULT_VEHICLE_HEAVE_DRAG,
                ShipwrightSetting.DEFAULT_VEHICLE_FLOOD_RATE,
                ShipwrightSetting.DEFAULT_VEHICLE_PUMP_RATE,
                ShipwrightSetting.DEFAULT_VEHICLE_SAIL_FORCE,
                (float) Math.toRadians(ShipwrightSetting.DEFAULT_VEHICLE_BRACE_LIMIT_DEGREES),
                (float) Math.toRadians(ShipwrightSetting.DEFAULT_VEHICLE_BRACE_RATE_DEGREES),
                1f / ShipwrightSetting.DEFAULT_VEHICLE_HOIST_SECONDS,
                (float) Math.toRadians(ShipwrightSetting.DEFAULT_VEHICLE_RUDDER_LIMIT_DEGREES),
                (float) Math.toRadians(ShipwrightSetting.DEFAULT_VEHICLE_RUDDER_RATE_DEGREES),
                ShipwrightSetting.DEFAULT_VEHICLE_RUDDER_FORCE,
                ShipwrightSetting.DEFAULT_VEHICLE_MOTOR_FORCE,
                ShipwrightSetting.DEFAULT_VEHICLE_ENVELOPE_LIFT,
                ShipwrightSetting.DEFAULT_VEHICLE_ANCHOR_HOLD,
                ShipwrightSetting.DEFAULT_VEHICLE_ANCHOR_REACH);
    }
}

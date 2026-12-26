package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipstyle.ShipStyleHandle;
import application.bootstrap.shipwrightpipeline.shipstyle.ShipStyleSlot;
import application.bootstrap.shipwrightpipeline.shipstylemanager.ShipStyleManager;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipDesignTarget;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.util.ShipCellUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCategory;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

class ShipwrightStyleBranch extends BranchPackage {

    /*
     * Dresses a compiled ship in the style its blueprint names, the last step of a compile, so the ship is floated as
     * built and only painted here. Every part belongs to one of the style's slots, by its role, then by the piece it
     * was merged from, then by the material it is built of; a slot the style paints repaints every part in it. The
     * hull's planking, its bulwarks and the backing of the ladders let into its side are cut at the waterline, at the
     * top of the band painted along it and at the main deck into the four hull bands, each a part of its own painted
     * with its band's material, and every port lid takes the band its middle lies in. The main deck is the deck under
     * the lowest deck drawn in more than one piece, as a quarterdeck and a forecastle stand apart over a waist, else
     * the highest deck the waist is cut through, else the top deck. A ship that flies has her belly, the floor of her
     * lowest deck and the planking round it, for a bottom, and one with no open decks has her outer skin painted as her
     * upperworks. A ship named after no style kept is left as built. Whatever its style, every sail and the flag carry
     * the design the blueprint lays on them.
     */

    // Internal
    private ShipStyleManager shipStyleManager;

    // Slot
    private Object2ObjectOpenHashMap<String, ShipStyleSlot> partName2Slot;
    private ShipStyleSlot[] role2Slot;
    private ObjectOpenHashSet<String> bandPartNames;

    // Band
    private int[] bandBounds;
    private ObjectArrayList<VehiclePartStruct> bandParts;

    // Internal \\

    @Override
    protected void create() {

        // Slots
        this.partName2Slot = new Object2ObjectOpenHashMap<>();
        this.role2Slot = new ShipStyleSlot[VehiclePartRole.VALUES.length];
        this.bandPartNames = new ObjectOpenHashSet<>();

        mapParts(ShipStyleSlot.DECKS, ShipwrightSetting.SHIP_PART_DECKS, ShipwrightSetting.SHIP_PART_WEATHER_DECK,
                ShipwrightSetting.SHIP_PART_BOTTOM, ShipwrightSetting.SHIP_PART_STAIRS,
                ShipwrightSetting.SHIP_PART_TOPS,
                ShipwrightSetting.SHIP_PART_BOARDING_STEPS, ShipwrightSetting.SHIP_PART_WHEEL_STAND);
        mapParts(ShipStyleSlot.WALLS, ShipwrightSetting.SHIP_PART_WALLS, ShipwrightSetting.SHIP_PART_LIPS,
                ShipwrightSetting.SHIP_PART_GUN_PLATFORMS, ShipwrightSetting.SHIP_PART_PORT_LININGS);
        mapParts(ShipStyleSlot.RAILS, ShipwrightSetting.SHIP_PART_RAILS);
        mapParts(ShipStyleSlot.ROOFS, ShipwrightSetting.SHIP_PART_ROOFS);
        mapParts(ShipStyleSlot.SPARS, ShipwrightSetting.SHIP_PART_BOWSPRIT, ShipwrightSetting.SHIP_PART_FLAG_STAFF,
                ShipwrightSetting.SHIP_PART_FAN_PYLONS, ShipwrightSetting.SHIP_PART_LADDER_RAILS,
                ShipwrightSetting.SHIP_PART_WHEEL);
        mapParts(ShipStyleSlot.GLASS, ShipwrightSetting.SHIP_PART_GLASS, ShipwrightSetting.SHIP_PART_GLASS_FLOOR);
        mapParts(ShipStyleSlot.RIGGING, ShipwrightSetting.SHIP_PART_STAYS, ShipwrightSetting.SHIP_PART_TETHERS,
                ShipwrightSetting.SHIP_PART_BOARDING_ROPES);

        role2Slot[VehiclePartRole.SAIL.ordinal()] = ShipStyleSlot.SAILS;
        role2Slot[VehiclePartRole.ENVELOPE.ordinal()] = ShipStyleSlot.SAILS;
        role2Slot[VehiclePartRole.FLAG.ordinal()] = ShipStyleSlot.FLAG;
        role2Slot[VehiclePartRole.RAMP.ordinal()] = ShipStyleSlot.BOTTOM;
        role2Slot[VehiclePartRole.MAST.ordinal()] = ShipStyleSlot.SPARS;
        role2Slot[VehiclePartRole.YARD.ordinal()] = ShipStyleSlot.SPARS;
        role2Slot[VehiclePartRole.RIGGING.ordinal()] = ShipStyleSlot.RIGGING;
        role2Slot[VehiclePartRole.MOTOR.ordinal()] = ShipStyleSlot.IRON;
        role2Slot[VehiclePartRole.ANCHOR.ordinal()] = ShipStyleSlot.IRON;

        bandPartNames.add(ShipwrightSetting.SHIP_PART_HULL);
        bandPartNames.add(ShipwrightSetting.SHIP_PART_BULWARK);
        bandPartNames.add(ShipwrightSetting.SHIP_PART_HULL_LADDER_BACKS);
        bandPartNames.add(ShipwrightSetting.SHIP_PART_CHANNELS);

        // Scratch
        this.bandBounds = new int[ShipwrightSetting.SHIP_STYLE_HULL_BANDS + 1];
        this.bandParts = new ObjectArrayList<>();
    }

    @Override
    protected void get() {
        this.shipStyleManager = get(ShipStyleManager.class);
    }

    private void mapParts(ShipStyleSlot slot, String... partNames) {
        for (int i = 0; i < partNames.length; i++)
            partName2Slot.put(partNames[i], slot);
    }

    // Dress \\

    void dress(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        layDesigns(shipBlueprintStruct, shipLayoutStruct);

        ShipStyleHandle shipStyleHandle = shipStyleManager.findStyle(shipBlueprintStruct.getStyleName());

        if (shipStyleHandle == null)
            return;

        resolveBandBounds(shipBlueprintStruct, shipLayoutStruct, shipStyleHandle);

        ObjectArrayList<VehiclePartStruct> parts = shipLayoutStruct.getParts();

        for (int i = 0; i < parts.size(); i++) {

            VehiclePartStruct vehiclePartStruct = parts.get(i);

            if (bandPartNames.contains(vehiclePartStruct.getPartName())) {
                i += cutBands(parts, i, shipStyleHandle) - 1;
                continue;
            }

            ShipStyleSlot slot = vehiclePartStruct.getPartName().startsWith(ShipwrightSetting.SHIP_PART_PORT_LID)
                    ? resolveBand((vehiclePartStruct.getMinY() + vehiclePartStruct.getMaxY())
                            / EngineSetting.HALVES_PER_WHOLE)
                    : resolveSlot(vehiclePartStruct, shipBlueprintStruct.getCategory());

            if (slot != null && shipStyleHandle.isPainted(slot))
                vehiclePartStruct.setTextureName(shipStyleHandle.getTexture(slot));
        }
    }

    private static void layDesigns(ShipBlueprintStruct shipBlueprintStruct, ShipLayoutStruct shipLayoutStruct) {

        ObjectArrayList<VehiclePartStruct> parts = shipLayoutStruct.getParts();

        for (int i = 0; i < parts.size(); i++) {

            ShipDesignTarget target = ShipDesignTarget.ofRole(parts.get(i).getRole());

            if (target != null)
                parts.get(i).setDesignName(shipBlueprintStruct.getDesignName(target));
        }
    }

    private ShipStyleSlot resolveSlot(VehiclePartStruct vehiclePartStruct, VehicleCategory category) {

        ShipStyleSlot slot = category.isFlying()
                && vehiclePartStruct.getPartName().equals(ShipwrightSetting.SHIP_PART_BOTTOM) ? ShipStyleSlot.BOTTOM
                        : !category.isOpenDecked()
                                && vehiclePartStruct.getPartName().equals(ShipwrightSetting.SHIP_PART_WEATHER_DECK)
                                        ? ShipStyleSlot.UPPERWORKS
                                        : role2Slot[vehiclePartStruct.getRole().ordinal()];

        if (slot != null)
            return slot;

        slot = partName2Slot.get(vehiclePartStruct.getPartName());

        if (slot != null)
            return slot;

        if (vehiclePartStruct.getPartName().endsWith(ShipwrightSetting.SHIP_PART_SHROUDS_SUFFIX))
            return ShipStyleSlot.RIGGING;

        if (vehiclePartStruct.getPartName().endsWith(ShipwrightSetting.SHIP_PART_MAST_LADDER_RAILS_SUFFIX))
            return ShipStyleSlot.SPARS;

        return vehiclePartStruct.getTextureName().equals(ShipwrightSetting.SHIP_TEXTURE_IRON) ? ShipStyleSlot.IRON
                : null;
    }

    // Bands \\

    private void resolveBandBounds(
            ShipBlueprintStruct shipBlueprintStruct,
            ShipLayoutStruct shipLayoutStruct,
            ShipStyleHandle shipStyleHandle) {

        int octant = ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS;
        int waterline = shipBlueprintStruct.getCategory().isFlying() ? octant
                : shipLayoutStruct.isAfloat()
                        ? Math.round(shipLayoutStruct.getDraft() * EngineSetting.SUB_VOXEL_RESOLUTION) : 0;
        int bandTop = waterline + shipStyleHandle.getBandHeight() * octant;

        bandBounds[ShipwrightSetting.SHIP_BAND_BOUND_BOTTOM] = 0;
        bandBounds[ShipwrightSetting.SHIP_BAND_BOUND_WATERLINE] = waterline;
        bandBounds[ShipwrightSetting.SHIP_BAND_BOUND_BAND_TOP] = bandTop;
        bandBounds[ShipwrightSetting.SHIP_BAND_BOUND_DECK] = Math.max(bandTop,
                (resolveMainDeck(shipBlueprintStruct) * ShipwrightSetting.SHIP_DECK_HEIGHT + 1) * octant);
        bandBounds[ShipwrightSetting.SHIP_BAND_BOUND_TOP] = Integer.MAX_VALUE;
    }

    private ShipStyleSlot resolveBand(int y) {

        for (int band = ShipwrightSetting.SHIP_STYLE_HULL_BANDS - 1; band > 0; band--)
            if (y >= bandBounds[band])
                return ShipStyleSlot.VALUES[band];

        return ShipStyleSlot.VALUES[0];
    }

    private int cutBands(ObjectArrayList<VehiclePartStruct> parts, int index, ShipStyleHandle shipStyleHandle) {

        VehiclePartStruct vehiclePartStruct = parts.get(index);

        bandParts.clear();

        for (int band = 0; band < ShipwrightSetting.SHIP_STYLE_HULL_BANDS; band++) {

            ShipStyleSlot slot = ShipStyleSlot.VALUES[band];
            VehiclePartStruct bandVehiclePartStruct = new VehiclePartStruct(
                    vehiclePartStruct.getPartName() + slot.getPartSuffix(),
                    vehiclePartStruct.getRole(),
                    shipStyleHandle.isPainted(slot) ? shipStyleHandle.getTexture(slot)
                    : vehiclePartStruct.getTextureName(),
                    vehiclePartStruct.getLinkName(),
                    new Vector3(vehiclePartStruct.getPivot()),
                    vehiclePartStruct.getAxis(),
                    vehiclePartStruct.getOpenAngle());

            for (int box = 0; box < vehiclePartStruct.getBoxCount(); box++) {

                int minY = Math.max(bandBounds[band], vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Y));
                int maxY = Math.min(bandBounds[band + 1], vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Y));

                if (maxY > minY)
                    bandVehiclePartStruct.addBox(
                            vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_X), minY,
                            vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Z),
                            vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_X), maxY,
                            vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Z));
            }

            if (!bandVehiclePartStruct.isEmpty())
                bandParts.add(bandVehiclePartStruct);
        }

        parts.remove(index);
        parts.addAll(index, bandParts);

        return bandParts.size();
    }

    // Main Deck \\

    private int resolveMainDeck(ShipBlueprintStruct shipBlueprintStruct) {

        for (int deck = 1; deck < shipBlueprintStruct.getDeckCount(); deck++)
            if (countPieces(shipBlueprintStruct, deck) > 1)
                return deck - 1;

        for (int deck = shipBlueprintStruct.getDeckCount() - 1; deck >= 0; deck--)
            if (hasWaist(shipBlueprintStruct, deck))
                return deck;

        return shipBlueprintStruct.getDeckCount() - 1;
    }

    private static int countPieces(ShipBlueprintStruct shipBlueprintStruct, int deck) {

        int pieces = 0;
        boolean drawn = false;

        for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++) {

            boolean here = shipBlueprintStruct.getOutline(deck, x) > 0;

            if (here && !drawn)
                pieces++;

            drawn = here;
        }

        return pieces;
    }

    private static boolean hasWaist(ShipBlueprintStruct shipBlueprintStruct, int deck) {

        for (int i = 0; i < shipBlueprintStruct.getWaists().size(); i++)
            if (ShipCellUtility.unpackLevel(shipBlueprintStruct.getWaists().getInt(i)) == deck)
                return true;

        return false;
    }
}

package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import application.bootstrap.shipwrightpipeline.shipstyle.ShipStyleHandle;
import application.bootstrap.shipwrightpipeline.shipstyle.ShipStyleSlot;
import application.bootstrap.shipwrightpipeline.shipstylemanager.ShipStyleManager;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipDesignTarget;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.util.ShipCellUtility;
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
     * Dresses a compiled ship in the style its blueprint names, the last step
     * of a compile, so the ship is floated as built and only painted here.
     * Every part belongs to one of the style's slots, by its role, then by the
     * piece it was merged from, then by the material it is built of; a slot
     * the style paints repaints every part in it. The hull's planking, its
     * bulwarks and the backing of the ladders let into its side are cut at
     * the waterline, at the top of the band painted along it and at the main
     * deck into the four hull bands, each a part of its own painted with its
     * band's material, and every port lid takes the band its middle lies in.
     * The main deck is the deck under the lowest deck drawn in more than one
     * piece, as a quarterdeck and a forecastle stand apart over a waist, else
     * the highest deck the waist is cut through, else the top deck. A ship
     * named after no style kept is left as built. Whatever its style, every
     * sail and the flag carry the design the blueprint lays on them.
     */

    // Internal
    private ShipStyleManager shipStyleManager;

    // Slots — the slot each piece's part, each role and each hull band part is painted as
    private Object2ObjectOpenHashMap<String, ShipStyleSlot> partName2Slot;
    private ShipStyleSlot[] role2Slot;
    private ObjectOpenHashSet<String> bandPartNames;

    // Scratch — main thread only
    private int[] bandBounds;
    private ObjectArrayList<VehiclePartStruct> bandParts;

    // Base \\

    @Override
    protected void create() {

        // Slots
        this.partName2Slot = new Object2ObjectOpenHashMap<>();
        this.role2Slot = new ShipStyleSlot[VehiclePartRole.VALUES.length];
        this.bandPartNames = new ObjectOpenHashSet<>();

        mapParts(ShipStyleSlot.DECKS, EngineSetting.SHIP_PART_DECKS, EngineSetting.SHIP_PART_WEATHER_DECK,
                EngineSetting.SHIP_PART_BOTTOM, EngineSetting.SHIP_PART_STAIRS, EngineSetting.SHIP_PART_TOPS,
                EngineSetting.SHIP_PART_BOARDING_STEPS, EngineSetting.SHIP_PART_WHEEL_STAND);
        mapParts(ShipStyleSlot.WALLS, EngineSetting.SHIP_PART_WALLS, EngineSetting.SHIP_PART_LIPS,
                EngineSetting.SHIP_PART_GUN_PLATFORMS, EngineSetting.SHIP_PART_PORT_LININGS);
        mapParts(ShipStyleSlot.RAILS, EngineSetting.SHIP_PART_RAILS);
        mapParts(ShipStyleSlot.ROOFS, EngineSetting.SHIP_PART_ROOFS);
        mapParts(ShipStyleSlot.SPARS, EngineSetting.SHIP_PART_BOWSPRIT, EngineSetting.SHIP_PART_FLAG_STAFF,
                EngineSetting.SHIP_PART_FAN_PYLONS, EngineSetting.SHIP_PART_LADDER_RAILS,
                EngineSetting.SHIP_PART_WHEEL);
        mapParts(ShipStyleSlot.GLASS, EngineSetting.SHIP_PART_GLASS, EngineSetting.SHIP_PART_GLASS_FLOOR);
        mapParts(ShipStyleSlot.RIGGING, EngineSetting.SHIP_PART_STAYS, EngineSetting.SHIP_PART_TETHERS,
                EngineSetting.SHIP_PART_BOARDING_ROPES);

        role2Slot[VehiclePartRole.SAIL.ordinal()] = ShipStyleSlot.SAILS;
        role2Slot[VehiclePartRole.ENVELOPE.ordinal()] = ShipStyleSlot.SAILS;
        role2Slot[VehiclePartRole.FLAG.ordinal()] = ShipStyleSlot.FLAG;
        role2Slot[VehiclePartRole.MAST.ordinal()] = ShipStyleSlot.SPARS;
        role2Slot[VehiclePartRole.YARD.ordinal()] = ShipStyleSlot.SPARS;
        role2Slot[VehiclePartRole.RIGGING.ordinal()] = ShipStyleSlot.RIGGING;
        role2Slot[VehiclePartRole.MOTOR.ordinal()] = ShipStyleSlot.IRON;
        role2Slot[VehiclePartRole.ANCHOR.ordinal()] = ShipStyleSlot.IRON;

        bandPartNames.add(EngineSetting.SHIP_PART_HULL);
        bandPartNames.add(EngineSetting.SHIP_PART_BULWARK);
        bandPartNames.add(EngineSetting.SHIP_PART_HULL_LADDER_BACKS);
        bandPartNames.add(EngineSetting.SHIP_PART_CHANNELS);

        // Scratch
        this.bandBounds = new int[EngineSetting.SHIP_STYLE_HULL_BANDS + 1];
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

    // Every part of a compiled layout painted as the blueprint's style paints its slot, the hull cut into its bands,
    // and every sail and the flag given the design laid on them
    void dress(ShipBlueprintStruct blueprint, ShipLayoutStruct layout) {

        layDesigns(blueprint, layout);

        ShipStyleHandle style = shipStyleManager.findStyle(blueprint.getStyleName());

        if (style == null)
            return;

        resolveBandBounds(blueprint, layout, style);

        ObjectArrayList<VehiclePartStruct> parts = layout.getParts();

        for (int i = 0; i < parts.size(); i++) {

            VehiclePartStruct part = parts.get(i);

            if (bandPartNames.contains(part.getPartName())) {
                i += cutBands(parts, i, style) - 1;
                continue;
            }

            ShipStyleSlot slot = part.getPartName().startsWith(EngineSetting.SHIP_PART_PORT_LID)
                    ? resolveBand((part.getMinY() + part.getMaxY()) / 2)
                    : resolveSlot(part);

            if (slot != null && style.isPainted(slot))
                part.setTextureName(style.getTexture(slot));
        }
    }

    // Every piece of cloth given the design the blueprint lays on its target, plain cloth for none
    private static void layDesigns(ShipBlueprintStruct blueprint, ShipLayoutStruct layout) {

        ObjectArrayList<VehiclePartStruct> parts = layout.getParts();

        for (int i = 0; i < parts.size(); i++) {

            ShipDesignTarget target = ShipDesignTarget.ofRole(parts.get(i).getRole());

            if (target != null)
                parts.get(i).setDesignName(blueprint.getDesignName(target));
        }
    }

    // The slot a part is painted as: by its role, then the piece it was merged from, then what it is made of, null
    // for a part no slot paints
    private ShipStyleSlot resolveSlot(VehiclePartStruct part) {

        ShipStyleSlot slot = role2Slot[part.getRole().ordinal()];

        if (slot != null)
            return slot;

        slot = partName2Slot.get(part.getPartName());

        if (slot != null)
            return slot;

        if (part.getPartName().endsWith(EngineSetting.SHIP_PART_SHROUDS_SUFFIX))
            return ShipStyleSlot.RIGGING;

        if (part.getPartName().endsWith(EngineSetting.SHIP_PART_MAST_LADDER_RAILS_SUFFIX))
            return ShipStyleSlot.SPARS;

        return part.getTextureName().equals(EngineSetting.SHIP_TEXTURE_IRON) ? ShipStyleSlot.IRON : null;
    }

    // Bands \\

    // The heights in sub-voxels the hull bands meet at: the keel, the waterline, the band's top and the main deck
    private void resolveBandBounds(ShipBlueprintStruct blueprint, ShipLayoutStruct layout, ShipStyleHandle style) {

        int octant = EngineSetting.SHIP_OCTANT_SUB_VOXELS;
        int waterline = layout.isAfloat() ? Math.round(layout.getDraft() * EngineSetting.SUB_VOXEL_RESOLUTION) : 0;
        int bandTop = waterline + style.getBandHeight() * octant;

        bandBounds[0] = 0;
        bandBounds[1] = waterline;
        bandBounds[2] = bandTop;
        bandBounds[3] = Math.max(bandTop, (resolveMainDeck(blueprint) * EngineSetting.SHIP_DECK_HEIGHT + 1) * octant);
        bandBounds[4] = Integer.MAX_VALUE;
    }

    // The band a height in sub-voxels lies in
    private ShipStyleSlot resolveBand(int y) {

        for (int band = EngineSetting.SHIP_STYLE_HULL_BANDS - 1; band > 0; band--)
            if (y >= bandBounds[band])
                return ShipStyleSlot.VALUES[band];

        return ShipStyleSlot.VALUES[0];
    }

    // A part of the hull cut into a part for every band its boxes reach, each painted as its band, in its place
    // among the parts; returns how many parts now stand in its place
    private int cutBands(ObjectArrayList<VehiclePartStruct> parts, int index, ShipStyleHandle style) {

        VehiclePartStruct part = parts.get(index);

        bandParts.clear();

        for (int band = 0; band < EngineSetting.SHIP_STYLE_HULL_BANDS; band++) {

            ShipStyleSlot slot = ShipStyleSlot.VALUES[band];
            VehiclePartStruct bandPart = new VehiclePartStruct(
                    part.getPartName() + slot.getPartSuffix(),
                    part.getRole(),
                    style.isPainted(slot) ? style.getTexture(slot) : part.getTextureName(),
                    part.getLinkName(),
                    new Vector3(part.getPivot()),
                    part.getAxis(),
                    part.getOpenAngle());

            for (int box = 0; box < part.getBoxCount(); box++) {

                int minY = Math.max(bandBounds[band], part.getBoxBound(box, EngineSetting.BOX_MIN_Y));
                int maxY = Math.min(bandBounds[band + 1], part.getBoxBound(box, EngineSetting.BOX_MAX_Y));

                if (maxY > minY)
                    bandPart.addBox(
                            part.getBoxBound(box, EngineSetting.BOX_MIN_X), minY,
                            part.getBoxBound(box, EngineSetting.BOX_MIN_Z),
                            part.getBoxBound(box, EngineSetting.BOX_MAX_X), maxY,
                            part.getBoxBound(box, EngineSetting.BOX_MAX_Z));
            }

            if (!bandPart.isEmpty())
                bandParts.add(bandPart);
        }

        parts.remove(index);
        parts.addAll(index, bandParts);

        return bandParts.size();
    }

    // Main Deck \\

    // The deck under the lowest deck drawn in more than one piece, else the highest deck the waist is cut through,
    // else the top deck
    private int resolveMainDeck(ShipBlueprintStruct blueprint) {

        for (int deck = 1; deck < blueprint.getDeckCount(); deck++)
            if (countPieces(blueprint, deck) > 1)
                return deck - 1;

        for (int deck = blueprint.getDeckCount() - 1; deck >= 0; deck--)
            if (hasWaist(blueprint, deck))
                return deck;

        return blueprint.getDeckCount() - 1;
    }

    // How many runs a deck is drawn in along the sheet
    private static int countPieces(ShipBlueprintStruct blueprint, int deck) {

        int pieces = 0;
        boolean drawn = false;

        for (int x = 0; x < EngineSetting.SHIP_SHEET_LENGTH; x++) {

            boolean here = blueprint.getOutline(deck, x) > 0;

            if (here && !drawn)
                pieces++;

            drawn = here;
        }

        return pieces;
    }

    private static boolean hasWaist(ShipBlueprintStruct blueprint, int deck) {

        for (int i = 0; i < blueprint.getWaists().size(); i++)
            if (ShipCellUtility.unpackLevel(blueprint.getWaists().getInt(i)) == deck)
                return true;

        return false;
    }
}

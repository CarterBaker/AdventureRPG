package application.bootstrap.shipwrightpipeline.util;

import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipDesignTarget;
import application.bootstrap.shipwrightpipeline.shipwright.ShipDrive;
import application.bootstrap.shipwrightpipeline.shipwright.ShipFurnitureStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipMastStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipWall;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCategory;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntArrays;

public class ShipBlueprintArpgUtility extends EngineUtility {

    /*
     * The one reader and writer of vehicle files, shared by the loader at boot
     * and the drafting table's library while the game runs. A vehicle file
     * keeps its display name, the "category" it is built as, the "style" it
     * is dressed in (empty for as built), the design laid on its sails and on
     * its flag ("sail_design", "flag_design", each a design's tile name, empty
     * for plain cloth) and its "decks" from the bottom up. Each deck keeps its
     * "outline": the octants it reaches out from the centre line at every
     * octant along the sheet from its "start", aft to fore, to starboard and
     * to port alike unless a "port_outline" of the same length gives the port
     * side apart; the "waists" cut through its floor and the "roofs" laid
     * over it; and everything standing on it, each at [x, z]
     * across the full breadth, or [x, z, spin] where it faces a way: "walls",
     * "half_walls", "railings", "lips", "doors", "windows", "hatches",
     * "grates", "glass_floors", "gun_platforms", "stairs", "ladders",
     * "boarding_ladders", the drives ("inboard_motors", "outboard_motors",
     * "fans", "envelopes") and every piece of "furniture" naming its
     * furnishing table and its "cell". A deck kept before gun platforms were
     * drawn gets one under every cannon standing on it. The "helm", "console"
     * and "capstan" are one [deck, x, z] each, empty for none, a ship steered
     * from one of the helm and the console, and every mast keeps only its "x",
     * everything else about it following from the hull. findProblem() says
     * what keeps a file from
     * being read, so a ship in the assets fails loudly and a ship in a
     * player's saves is skipped.
     */

    // Problem \\

    // What keeps a ship file from being read, SHIP_PROBLEM_NONE when it is sound
    public static String findProblem(ArpgObjectStruct arpg) {

        if (!ArpgUtility.hasArray(arpg, "decks"))
            return "it lists no decks";

        ArpgArrayStruct decksArpg = arpg.getAsArray("decks");

        if (decksArpg.size() < 1 || decksArpg.size() > EngineSetting.SHIP_MAX_DECKS)
            return "it lists " + decksArpg.size() + " decks, outside the 1 to " + EngineSetting.SHIP_MAX_DECKS
                    + " a ship may have";

        for (ArpgElementStruct deckArpg : decksArpg) {

            String deckProblem = deckArpg.isObject()
                    ? findDeckProblem(deckArpg.getAsObject())
                    : "a deck is not an object";

            if (!deckProblem.isEmpty())
                return deckProblem;
        }

        int deckCount = decksArpg.size();

        if (hasCell(arpg, "helm") && !isCellSound(arpg.getAsArray("helm"), deckCount)
                || hasCell(arpg, "console") && !isCellSound(arpg.getAsArray("console"), deckCount)
                || hasCell(arpg, "capstan") && !isCellSound(arpg.getAsArray("capstan"), deckCount))
            return "its helm, console or capstan stands off its sheet";

        if (hasCell(arpg, "helm") && hasCell(arpg, "console"))
            return "it is steered from both a helm and a console";

        for (int i = 0; i < ShipDesignTarget.VALUES.length; i++)
            if (arpg.has(ShipDesignTarget.VALUES[i].getKey())
                    && !ArpgUtility.hasString(arpg, ShipDesignTarget.VALUES[i].getKey()))
                return "its " + ShipDesignTarget.VALUES[i].getKey() + " is not a design's name";

        if (ArpgUtility.hasArray(arpg, "masts")) {

            ArpgArrayStruct mastsArpg = arpg.getAsArray("masts");

            if (mastsArpg.size() > EngineSetting.SHIP_MAX_MASTS)
                return "it steps more than " + EngineSetting.SHIP_MAX_MASTS + " masts";

            for (ArpgElementStruct mastArpg : mastsArpg)
                if (!mastArpg.isObject()
                        || !ArpgUtility.hasNumber(mastArpg.getAsObject(), "x")
                        || !isWithin(mastArpg.getAsObject().get("x").getAsInt(), 0,
                                EngineSetting.SHIP_SHEET_LENGTH - EngineSetting.SHIP_MAST_OCTANTS))
                    return "a mast stands off its sheet";
        }

        return EngineSetting.SHIP_PROBLEM_NONE;
    }

    private static String findDeckProblem(ArpgObjectStruct deckArpg) {

        if (!ArpgUtility.hasNumber(deckArpg, "start") || !ArpgUtility.hasArray(deckArpg, "outline"))
            return "a deck does not give its start and outline";

        int start = deckArpg.get("start").getAsInt();
        ArpgArrayStruct outlineArpg = deckArpg.getAsArray("outline");

        if (start < 0 || start + outlineArpg.size() > EngineSetting.SHIP_SHEET_LENGTH)
            return "a deck's outline runs off its sheet";

        if (!isOutlineSound(outlineArpg))
            return "a deck's outline reaches wider than its sheet";

        if (ArpgUtility.hasArray(deckArpg, "port_outline")
                && (deckArpg.getAsArray("port_outline").size() != outlineArpg.size()
                        || !isOutlineSound(deckArpg.getAsArray("port_outline"))))
            return "a deck's port outline does not match its outline or reaches wider than its sheet";

        if (!areCellsSound(deckArpg, "waists", EngineSetting.SHIP_PLACE_FIELDS)
                || !areCellsSound(deckArpg, "roofs", EngineSetting.SHIP_PLACE_FIELDS)
                || !areCellsSound(deckArpg, "walls", EngineSetting.SHIP_PLACE_FIELDS)
                || !areCellsSound(deckArpg, "half_walls", EngineSetting.SHIP_PLACE_FIELDS)
                || !areCellsSound(deckArpg, "railings", EngineSetting.SHIP_PLACE_FIELDS)
                || !areCellsSound(deckArpg, "lips", EngineSetting.SHIP_PLACE_FIELDS)
                || !areCellsSound(deckArpg, "doors", EngineSetting.SHIP_PLACE_FIELDS + 1)
                || !areCellsSound(deckArpg, "windows", EngineSetting.SHIP_PLACE_FIELDS + 1)
                || !areCellsSound(deckArpg, "hatches", EngineSetting.SHIP_PLACE_FIELDS + 1)
                || !areCellsSound(deckArpg, "grates", EngineSetting.SHIP_PLACE_FIELDS + 1)
                || !areCellsSound(deckArpg, "glass_floors", EngineSetting.SHIP_PLACE_FIELDS + 1)
                || !areCellsSound(deckArpg, "gun_platforms", EngineSetting.SHIP_PLACE_FIELDS + 1)
                || !areCellsSound(deckArpg, "stairs", EngineSetting.SHIP_PLACE_FIELDS + 1)
                || !areCellsSound(deckArpg, "ladders", EngineSetting.SHIP_PLACE_FIELDS + 1)
                || !areCellsSound(deckArpg, "boarding_ladders", EngineSetting.SHIP_PLACE_FIELDS + 1)
                || !areDrivesSound(deckArpg))
            return "its waist, a wall, railing, lip, door, window, hatch, floor, gun platform, stair, ladder or drive"
                    + " stands off its sheet";

        if (ArpgUtility.hasArray(deckArpg, "furniture"))
            for (ArpgElementStruct pieceArpg : deckArpg.getAsArray("furniture"))
                if (!pieceArpg.isObject()
                        || !ArpgUtility.hasString(pieceArpg.getAsObject(), "furnishing")
                        || !ArpgUtility.hasArray(pieceArpg.getAsObject(), "cell")
                        || !isPlaceSound(pieceArpg.getAsObject().getAsArray("cell"),
                                EngineSetting.SHIP_PLACE_FIELDS + 1))
                    return "a piece of its furniture names no furnishing or stands off its sheet";

        return EngineSetting.SHIP_PROBLEM_NONE;
    }

    private static boolean areDrivesSound(ArpgObjectStruct deckArpg) {

        for (int i = 0; i < ShipDrive.VALUES.length; i++)
            if (!areCellsSound(deckArpg, EngineSetting.SHIP_DRIVE_KEYS[i], EngineSetting.SHIP_PLACE_FIELDS + 1))
                return false;

        return true;
    }

    // Every half-beam of an outline a number from none to the sheet's half breadth
    private static boolean isOutlineSound(ArpgArrayStruct outlineArpg) {

        for (ArpgElementStruct halfBeam : outlineArpg)
            if (!halfBeam.isValue() || !halfBeam.getAsValue().isNumber()
                    || !isWithin(halfBeam.getAsInt(), 0, EngineSetting.SHIP_SHEET_HALF_BREADTH))
                return false;

        return true;
    }

    private static boolean areCellsSound(ArpgObjectStruct deckArpg, String key, int fields) {

        if (!ArpgUtility.hasArray(deckArpg, key))
            return true;

        for (ArpgElementStruct cellArpg : deckArpg.getAsArray(key))
            if (!cellArpg.isArray() || !isPlaceSound(cellArpg.getAsArray(), fields))
                return false;

        return true;
    }

    // An [x, z] or [x, z, spin] place on a deck's sheet
    private static boolean isPlaceSound(ArpgArrayStruct placeArpg, int fields) {

        if (placeArpg.size() != fields || !areNumbers(placeArpg))
            return false;

        return isWithin(placeArpg.get(0).getAsInt(), 0, EngineSetting.SHIP_SHEET_LENGTH - 1)
                && isWithin(placeArpg.get(1).getAsInt(), 0, EngineSetting.SHIP_SHEET_BREADTH - 1)
                && (fields == EngineSetting.SHIP_PLACE_FIELDS
                        || isWithin(placeArpg.get(2).getAsInt(), 0, WorldSetting.ENCODED_FACE_SPIN_COUNT - 1));
    }

    // A [deck, x, z] cell on one of the ship's decks
    private static boolean isCellSound(ArpgArrayStruct cellArpg, int deckCount) {
        return cellArpg.size() == EngineSetting.SHIP_PLACE_FIELDS + 1 && areNumbers(cellArpg)
                && isWithin(cellArpg.get(0).getAsInt(), 0, deckCount - 1)
                && isWithin(cellArpg.get(1).getAsInt(), 0, EngineSetting.SHIP_SHEET_LENGTH - 1)
                && isWithin(cellArpg.get(2).getAsInt(), 0, EngineSetting.SHIP_SHEET_BREADTH - 1);
    }

    private static boolean areNumbers(ArpgArrayStruct valuesArpg) {

        for (int i = 0; i < valuesArpg.size(); i++)
            if (!valuesArpg.get(i).isValue() || !valuesArpg.get(i).getAsValue().isNumber())
                return false;

        return true;
    }

    // True when a single cell is given; an empty one stands for none
    private static boolean hasCell(ArpgObjectStruct arpg, String key) {
        return ArpgUtility.hasArray(arpg, key) && arpg.getAsArray(key).size() > 0;
    }

    private static boolean isWithin(int value, int min, int max) {
        return value >= min && value <= max;
    }

    // Read \\

    // A ship in the game's own content, which stops the game when anything about it is wrong
    public static ShipBlueprintStruct parseContent(ArpgObjectStruct arpg, String shipName) {

        String problem = findProblem(arpg);

        if (!problem.isEmpty())
            throwException("Vehicle '" + shipName + "' cannot be read: " + problem + ".");

        return parse(arpg, shipName);
    }

    // A sound ship file as a blueprint; findProblem() must have found nothing wrong with it
    public static ShipBlueprintStruct parse(ArpgObjectStruct arpg, String shipName) {

        ShipBlueprintStruct blueprint = new ShipBlueprintStruct();
        ArpgArrayStruct decksArpg = arpg.getAsArray("decks");

        blueprint.setShipName(shipName);
        blueprint.setDisplayName(ArpgUtility.getString(arpg, "display_name", shipName));
        blueprint.setCategory(ArpgUtility.getEnum(arpg, "category", VehicleCategory.class, VehicleCategory.SHIP));
        blueprint.setStyleName(ArpgUtility.getString(arpg, "style", EngineSetting.SHIP_STYLE_AS_BUILT));

        for (int i = 0; i < ShipDesignTarget.VALUES.length; i++)
            blueprint.setDesignName(ShipDesignTarget.VALUES[i], ArpgUtility.getString(
                    arpg, ShipDesignTarget.VALUES[i].getKey(), EngineSetting.VEHICLE_DESIGN_NONE));

        blueprint.setDeckCount(decksArpg.size());

        for (int deck = 0; deck < decksArpg.size(); deck++)
            parseDeck(decksArpg.get(deck).getAsObject(), deck, blueprint);

        if (hasCell(arpg, "helm"))
            blueprint.setHelm(parseCell(arpg.getAsArray("helm")));

        if (hasCell(arpg, "console"))
            blueprint.setConsole(parseCell(arpg.getAsArray("console")));

        if (hasCell(arpg, "capstan"))
            blueprint.setCapstan(parseCell(arpg.getAsArray("capstan")));

        if (ArpgUtility.hasArray(arpg, "masts"))
            for (ArpgElementStruct mastArpg : arpg.getAsArray("masts"))
                blueprint.addMast(new ShipMastStruct(mastArpg.getAsObject().get("x").getAsInt()));

        return blueprint;
    }

    private static void parseDeck(ArpgObjectStruct deckArpg, int deck, ShipBlueprintStruct blueprint) {

        int start = deckArpg.get("start").getAsInt();
        ArpgArrayStruct outlineArpg = deckArpg.getAsArray("outline");
        ArpgArrayStruct portArpg = ArpgUtility.hasArray(deckArpg, "port_outline")
                ? deckArpg.getAsArray("port_outline")
                : outlineArpg;

        for (int i = 0; i < outlineArpg.size(); i++) {
            blueprint.setOutline(deck, start + i, EngineSetting.SHIP_SIDE_STARBOARD, outlineArpg.get(i).getAsInt());
            blueprint.setOutline(deck, start + i, EngineSetting.SHIP_SIDE_PORT, portArpg.get(i).getAsInt());
        }

        parseCells(deckArpg, "waists", deck, blueprint.getWaists());
        parseCells(deckArpg, "roofs", deck, blueprint.getRoofs());
        parseWalls(deckArpg, "walls", deck, ShipWall.FULL, blueprint);
        parseWalls(deckArpg, "half_walls", deck, ShipWall.HALF, blueprint);
        parseWalls(deckArpg, "railings", deck, ShipWall.RAILING, blueprint);
        parseWalls(deckArpg, "lips", deck, ShipWall.LIP, blueprint);
        parsePlaces(deckArpg, "doors", deck, blueprint.getDoors());
        parsePlaces(deckArpg, "windows", deck, blueprint.getWindows());
        parsePlaces(deckArpg, "hatches", deck, blueprint.getHatches());
        parsePlaces(deckArpg, "grates", deck, blueprint.getGrates());
        parsePlaces(deckArpg, "glass_floors", deck, blueprint.getGlassFloors());
        parsePlaces(deckArpg, "gun_platforms", deck, blueprint.getGunPlatforms());
        parsePlaces(deckArpg, "stairs", deck, blueprint.getStairs());
        parsePlaces(deckArpg, "ladders", deck, blueprint.getLadders());
        parsePlaces(deckArpg, "boarding_ladders", deck, blueprint.getBoardingLadders());

        for (int i = 0; i < ShipDrive.VALUES.length; i++)
            parsePlaces(deckArpg, EngineSetting.SHIP_DRIVE_KEYS[i], deck, blueprint.getDrives(ShipDrive.VALUES[i]));

        if (!ArpgUtility.hasArray(deckArpg, "furniture"))
            return;

        boolean platformed = ArpgUtility.hasArray(deckArpg, "gun_platforms");

        for (ArpgElementStruct pieceArpg : deckArpg.getAsArray("furniture")) {

            String furnishingName = pieceArpg.getAsObject().get("furnishing").getAsString();
            int cell = parsePlace(pieceArpg.getAsObject().getAsArray("cell"), deck);

            blueprint.getFurniture().add(new ShipFurnitureStruct(furnishingName, cell));

            if (!platformed && furnishingName.equals(EngineSetting.SHIP_CANNON_FURNISHING))
                blueprint.getGunPlatforms().add(cell);
        }

        IntArrays.quickSort(blueprint.getGunPlatforms().elements(), 0, blueprint.getGunPlatforms().size());
    }

    // Every [x, z] place of a deck kept in a sorted list of cells, the waist cut or the roof laid there
    private static void parseCells(ArpgObjectStruct deckArpg, String key, int deck, IntArrayList cells) {

        if (!ArpgUtility.hasArray(deckArpg, key))
            return;

        for (ArpgElementStruct placeArpg : deckArpg.getAsArray(key))
            cells.add(ShipCellUtility.pack(deck, placeArpg.getAsArray().get(0).getAsInt(),
                    placeArpg.getAsArray().get(1).getAsInt(), 0));

        IntArrays.quickSort(cells.elements(), 0, cells.size());
    }

    private static void parseWalls(
            ArpgObjectStruct deckArpg,
            String key,
            int deck,
            ShipWall wall,
            ShipBlueprintStruct blueprint) {

        if (!ArpgUtility.hasArray(deckArpg, key))
            return;

        for (ArpgElementStruct placeArpg : deckArpg.getAsArray(key))
            blueprint.setWall(deck, placeArpg.getAsArray().get(0).getAsInt(),
                    placeArpg.getAsArray().get(1).getAsInt(), wall);
    }

    private static void parsePlaces(ArpgObjectStruct deckArpg, String key, int deck, IntArrayList cells) {

        if (!ArpgUtility.hasArray(deckArpg, key))
            return;

        for (ArpgElementStruct placeArpg : deckArpg.getAsArray(key)) {

            int cell = parsePlace(placeArpg.getAsArray(), deck);

            if (ShipBlueprintStruct.findPlacement(cells, cell) == EngineSetting.INDEX_NOT_FOUND)
                ShipBlueprintStruct.togglePlacement(cells, cell);
        }
    }

    private static int parsePlace(ArpgArrayStruct placeArpg, int deck) {
        return ShipCellUtility.pack(deck, placeArpg.get(0).getAsInt(), placeArpg.get(1).getAsInt(),
                placeArpg.size() > EngineSetting.SHIP_PLACE_FIELDS ? placeArpg.get(2).getAsInt() : 0);
    }

    private static int parseCell(ArpgArrayStruct cellArpg) {
        return ShipCellUtility.pack(cellArpg.get(0).getAsInt(), cellArpg.get(1).getAsInt(),
                cellArpg.get(2).getAsInt(), 0);
    }

    // Write \\

    public static ArpgObjectStruct write(ShipBlueprintStruct blueprint) {

        ArpgObjectStruct arpg = new ArpgObjectStruct();
        ArpgArrayStruct decksArpg = new ArpgArrayStruct();

        for (int deck = 0; deck < blueprint.getDeckCount(); deck++)
            decksArpg.add(writeDeck(blueprint, deck));

        arpg.addProperty("display_name", blueprint.getDisplayName());
        arpg.addProperty("category", ArpgUtility.toEnumName(blueprint.getCategory()));
        arpg.addProperty("style", blueprint.getStyleName());

        for (int i = 0; i < ShipDesignTarget.VALUES.length; i++)
            arpg.addProperty(ShipDesignTarget.VALUES[i].getKey(),
                    blueprint.getDesignName(ShipDesignTarget.VALUES[i]));

        arpg.add("decks", decksArpg);
        arpg.add("helm", writeCell(blueprint.getHelm()));
        arpg.add("console", writeCell(blueprint.getConsole()));
        arpg.add("capstan", writeCell(blueprint.getCapstan()));
        arpg.add("masts", writeMasts(blueprint));

        return arpg;
    }

    private static ArpgObjectStruct writeDeck(ShipBlueprintStruct blueprint, int deck) {

        ArpgObjectStruct deckArpg = new ArpgObjectStruct();
        ArpgArrayStruct outlineArpg = new ArpgArrayStruct();
        ArpgArrayStruct portArpg = new ArpgArrayStruct();
        int start = 0;
        int end = 0;
        boolean mirrored = true;

        for (int x = 0; x < EngineSetting.SHIP_SHEET_LENGTH; x++)
            if (blueprint.getOutline(deck, x) > 0) {
                start = end == 0 ? x : start;
                end = x + 1;
            }

        for (int x = start; x < end; x++) {

            int starboard = blueprint.getOutline(deck, x, EngineSetting.SHIP_SIDE_STARBOARD);
            int port = blueprint.getOutline(deck, x, EngineSetting.SHIP_SIDE_PORT);

            outlineArpg.add(starboard);
            portArpg.add(port);
            mirrored &= starboard == port;
        }

        deckArpg.addProperty("start", start);
        deckArpg.add("outline", outlineArpg);

        if (!mirrored)
            deckArpg.add("port_outline", portArpg);

        deckArpg.add("waists", writePlaces(blueprint.getWaists(), deck, false));
        deckArpg.add("roofs", writePlaces(blueprint.getRoofs(), deck, false));
        deckArpg.add("walls", writePlaces(blueprint.getWalls(), deck, false));
        deckArpg.add("half_walls", writePlaces(blueprint.getHalfWalls(), deck, false));
        deckArpg.add("railings", writePlaces(blueprint.getRailings(), deck, false));
        deckArpg.add("lips", writePlaces(blueprint.getLips(), deck, false));
        deckArpg.add("doors", writePlaces(blueprint.getDoors(), deck, true));
        deckArpg.add("windows", writePlaces(blueprint.getWindows(), deck, true));
        deckArpg.add("hatches", writePlaces(blueprint.getHatches(), deck, true));
        deckArpg.add("grates", writePlaces(blueprint.getGrates(), deck, true));
        deckArpg.add("glass_floors", writePlaces(blueprint.getGlassFloors(), deck, true));
        deckArpg.add("gun_platforms", writePlaces(blueprint.getGunPlatforms(), deck, true));
        deckArpg.add("stairs", writePlaces(blueprint.getStairs(), deck, true));
        deckArpg.add("ladders", writePlaces(blueprint.getLadders(), deck, true));
        deckArpg.add("boarding_ladders", writePlaces(blueprint.getBoardingLadders(), deck, true));

        for (int i = 0; i < ShipDrive.VALUES.length; i++)
            deckArpg.add(EngineSetting.SHIP_DRIVE_KEYS[i], writePlaces(blueprint.getDrives(ShipDrive.VALUES[i]), deck,
                    true));
        deckArpg.add("furniture", writeFurniture(blueprint, deck));

        return deckArpg;
    }

    private static ArpgArrayStruct writePlaces(IntArrayList cells, int deck, boolean facing) {

        ArpgArrayStruct placesArpg = new ArpgArrayStruct();

        for (int i = 0; i < cells.size(); i++)
            if (ShipCellUtility.unpackLevel(cells.getInt(i)) == deck)
                placesArpg.add(writePlace(cells.getInt(i), facing));

        return placesArpg;
    }

    private static ArpgArrayStruct writePlace(int cell, boolean facing) {

        ArpgArrayStruct placeArpg = new ArpgArrayStruct();

        placeArpg.add(ShipCellUtility.unpackX(cell));
        placeArpg.add(ShipCellUtility.unpackZ(cell));

        if (facing)
            placeArpg.add(ShipCellUtility.unpackSpin(cell));

        return placeArpg;
    }

    // A [deck, x, z] cell, empty for none
    private static ArpgArrayStruct writeCell(int cell) {

        ArpgArrayStruct cellArpg = new ArpgArrayStruct();

        if (cell == EngineSetting.SHIP_CELL_NONE)
            return cellArpg;

        cellArpg.add(ShipCellUtility.unpackLevel(cell));
        cellArpg.add(ShipCellUtility.unpackX(cell));
        cellArpg.add(ShipCellUtility.unpackZ(cell));

        return cellArpg;
    }

    private static ArpgArrayStruct writeFurniture(ShipBlueprintStruct blueprint, int deck) {

        ArpgArrayStruct furnitureArpg = new ArpgArrayStruct();

        for (int i = 0; i < blueprint.getFurniture().size(); i++) {

            ShipFurnitureStruct piece = blueprint.getFurniture().get(i);

            if (ShipCellUtility.unpackLevel(piece.getCell()) != deck)
                continue;

            ArpgObjectStruct pieceArpg = new ArpgObjectStruct();

            pieceArpg.addProperty("furnishing", piece.getFurnishingName());
            pieceArpg.add("cell", writePlace(piece.getCell(), true));
            furnitureArpg.add(pieceArpg);
        }

        return furnitureArpg;
    }

    private static ArpgArrayStruct writeMasts(ShipBlueprintStruct blueprint) {

        ArpgArrayStruct mastsArpg = new ArpgArrayStruct();

        for (int i = 0; i < blueprint.getMasts().size(); i++) {

            ShipMastStruct mast = blueprint.getMasts().get(i);
            ArpgObjectStruct mastArpg = new ArpgObjectStruct();

            mastArpg.addProperty("x", mast.getX());
            mastsArpg.add(mastArpg);
        }

        return mastsArpg;
    }
}

package application.bootstrap.shipwrightpipeline.util;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipDesignTarget;
import application.bootstrap.shipwrightpipeline.shipwright.ShipFurnitureStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipMachine;
import application.bootstrap.shipwrightpipeline.shipwright.ShipMastStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipWall;
import application.bootstrap.vehiclepipeline.VehicleSetting;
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
     * The one reader and writer of vehicle files, shared by the loader at boot and the drafting table's library while
     * the game runs. A vehicle file keeps its display name, the "category" it is built as, the "style" it is dressed in
     * (empty for as built), the design laid on its sails and on its flag ("sail_design", "flag_design", each a design's
     * tile name, empty for plain cloth) and its "decks" from the bottom up. Each deck keeps its "outline": the octants
     * it reaches out from the centre line at every octant along the sheet from its "start", aft to fore, to starboard
     * and to port alike unless a "port_outline" of the same length gives the port side apart; the "waists" cut through
     * its floor and the "roofs" laid over it; and everything standing on it, each at [x, z] across the full breadth, or
     * [x, z, spin] where it faces a way: "walls", "half_walls", "railings", "lips", "doors", "windows", "hatches",
     * "grates", "glass_floors", "gun_platforms", "stairs", "ladders", "boarding_ladders", the drives ("inboard_motors",
     * "outboard_motors", "fans", "envelopes") and every piece of "furniture" naming its furnishing table and its
     * "cell". A deck kept before gun platforms were drawn gets one under every cannon standing on it. The "helm",
     * "console" and "capstan" are one [deck, x, z] each, empty for none, a ship steered from one of the helm and the
     * console, and every mast keeps only its "x", everything else about it following from the hull. findProblem() says
     * what keeps a file from being read, so a ship in the assets fails loudly and a ship in a player's saves is
     * skipped.
     */

    // Problem \\

    public static String findProblem(ArpgObjectStruct arpg) {

        if (!ArpgUtility.hasArray(arpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_DECKS))
            return "it lists no decks";

        ArpgArrayStruct decksArpg = arpg.getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_DECKS);

        if (decksArpg.size() < 1 || decksArpg.size() > ShipwrightSetting.SHIP_MAX_DECKS)
            return "it lists " + decksArpg.size() + " decks, outside the 1 to " + ShipwrightSetting.SHIP_MAX_DECKS
                    + " a ship may have";

        for (ArpgElementStruct deckArpg : decksArpg) {

            String deckProblem = deckArpg.isObject()
                    ? findDeckProblem(deckArpg.getAsObject())
                    : "a deck is not an object";

            if (!deckProblem.isEmpty())
                return deckProblem;
        }

        int deckCount = decksArpg.size();

        if (hasCell(arpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_HELM)
                && !isCellSound(arpg.getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_HELM), deckCount)
                || hasCell(arpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_CONSOLE)
                        && !isCellSound(arpg.getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_CONSOLE), deckCount)
                || hasCell(arpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_CAPSTAN)
                        && !isCellSound(arpg.getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_CAPSTAN), deckCount))
            return "its helm, console or capstan stands off its sheet";

        if (hasCell(arpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_HELM)
                && hasCell(arpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_CONSOLE))
            return "it is steered from both a helm and a console";

        for (int i = 0; i < ShipDesignTarget.VALUES.length; i++)
            if (arpg.has(ShipDesignTarget.VALUES[i].getKey())
                    && !ArpgUtility.hasString(arpg, ShipDesignTarget.VALUES[i].getKey()))
                return "its " + ShipDesignTarget.VALUES[i].getKey() + " is not a design's name";

        if (ArpgUtility.hasArray(arpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_MASTS)) {

            ArpgArrayStruct mastsArpg = arpg.getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_MASTS);

            if (mastsArpg.size() > ShipwrightSetting.SHIP_MAX_MASTS)
                return "it steps more than " + ShipwrightSetting.SHIP_MAX_MASTS + " masts";

            for (ArpgElementStruct mastArpg : mastsArpg)
                if (!mastArpg.isObject()
                        || !ArpgUtility.hasNumber(mastArpg.getAsObject(), ShipwrightSetting.SHIP_BLUEPRINT_KEY_X)
                        || !isWithin(mastArpg.getAsObject().get(ShipwrightSetting.SHIP_BLUEPRINT_KEY_X).getAsInt(), 0,
                                ShipwrightSetting.SHIP_SHEET_LENGTH - ShipwrightSetting.SHIP_MAST_OCTANTS))
                    return "a mast stands off its sheet";
        }

        return ShipwrightSetting.SHIP_PROBLEM_NONE;
    }

    private static String findDeckProblem(ArpgObjectStruct deckArpg) {

        if (!ArpgUtility.hasNumber(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_START)
                || !ArpgUtility.hasArray(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_OUTLINE))
            return "a deck does not give its start and outline";

        int start = deckArpg.get(ShipwrightSetting.SHIP_BLUEPRINT_KEY_START).getAsInt();
        ArpgArrayStruct outlineArpg = deckArpg.getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_OUTLINE);

        if (start < 0 || start + outlineArpg.size() > ShipwrightSetting.SHIP_SHEET_LENGTH)
            return "a deck's outline runs off its sheet";

        if (!isOutlineSound(outlineArpg))
            return "a deck's outline reaches wider than its sheet";

        if (ArpgUtility.hasArray(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_PORT_OUTLINE)
                && (deckArpg.getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_PORT_OUTLINE).size() != outlineArpg.size()
                        || !isOutlineSound(deckArpg.getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_PORT_OUTLINE))))
            return "a deck's port outline does not match its outline or reaches wider than its sheet";

        if (!areCellsSound(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_WAISTS, ShipwrightSetting.SHIP_PLACE_FIELDS)
                || !areCellsSound(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_ROOFS,
                        ShipwrightSetting.SHIP_PLACE_FIELDS)
                || !areCellsSound(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_WALLS,
                        ShipwrightSetting.SHIP_PLACE_FIELDS)
                || !areCellsSound(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_HALF_WALLS,
                        ShipwrightSetting.SHIP_PLACE_FIELDS)
                || !areCellsSound(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_RAILINGS,
                        ShipwrightSetting.SHIP_PLACE_FIELDS)
                || !areCellsSound(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_LIPS,
                        ShipwrightSetting.SHIP_PLACE_FIELDS)
                || !areCellsSound(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_DOORS,
                        ShipwrightSetting.SHIP_PLACE_FIELDS + 1)
                || !areCellsSound(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_WINDOWS,
                        ShipwrightSetting.SHIP_PLACE_FIELDS + 1)
                || !areCellsSound(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_HATCHES,
                        ShipwrightSetting.SHIP_PLACE_FIELDS + 1)
                || !areCellsSound(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_GRATES,
                        ShipwrightSetting.SHIP_PLACE_FIELDS + 1)
                || !areCellsSound(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_GLASS_FLOORS,
                        ShipwrightSetting.SHIP_PLACE_FIELDS + 1)
                || !areCellsSound(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_GUN_PLATFORMS,
                        ShipwrightSetting.SHIP_PLACE_FIELDS + 1)
                || !areCellsSound(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_STAIRS,
                        ShipwrightSetting.SHIP_PLACE_FIELDS + 1)
                || !areCellsSound(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_LADDERS,
                        ShipwrightSetting.SHIP_PLACE_FIELDS + 1)
                || !areCellsSound(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_BOARDING_LADDERS,
                        ShipwrightSetting.SHIP_PLACE_FIELDS + 1)
                || !areCellsSound(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_RAMPS,
                        ShipwrightSetting.SHIP_PLACE_FIELDS + 1)
                || !areMachinesSound(deckArpg))
            return "its waist, a wall, railing, lip, door, window, hatch, floor, gun platform, stair, ladder, ramp or"
                    + " machine stands off its sheet";

        if (ArpgUtility.hasArray(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_FURNITURE))
            for (ArpgElementStruct pieceArpg : deckArpg.getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_FURNITURE))
                if (!pieceArpg.isObject()
                        || !ArpgUtility.hasString(pieceArpg.getAsObject(),
                                ShipwrightSetting.SHIP_BLUEPRINT_KEY_FURNISHING)
                        || !ArpgUtility.hasArray(pieceArpg.getAsObject(), ShipwrightSetting.SHIP_BLUEPRINT_KEY_CELL)
                        || !isPlaceSound(pieceArpg.getAsObject().getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_CELL),
                                ShipwrightSetting.SHIP_PLACE_FIELDS + 1))
                    return "a piece of its furniture names no furnishing or stands off its sheet";

        return ShipwrightSetting.SHIP_PROBLEM_NONE;
    }

    private static boolean areMachinesSound(ArpgObjectStruct deckArpg) {

        for (int i = 0; i < ShipMachine.VALUES.length; i++)
            if (!areCellsSound(
                    deckArpg, ShipwrightSetting.SHIP_MACHINE_KEYS[i], ShipwrightSetting.SHIP_PLACE_FIELDS + 1))
                return false;

        return true;
    }

    private static boolean isOutlineSound(ArpgArrayStruct outlineArpg) {

        for (ArpgElementStruct halfBeamArpg : outlineArpg)
            if (!halfBeamArpg.isValue() || !halfBeamArpg.getAsValue().isNumber()
                    || !isWithin(halfBeamArpg.getAsInt(), 0, ShipwrightSetting.SHIP_SHEET_HALF_BREADTH))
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

    private static boolean isPlaceSound(ArpgArrayStruct placeArpg, int fields) {

        if (placeArpg.size() != fields || !areNumbers(placeArpg))
            return false;

        return isWithin(placeArpg.get(0).getAsInt(), 0, ShipwrightSetting.SHIP_SHEET_LENGTH - 1)
                && isWithin(placeArpg.get(1).getAsInt(), 0, ShipwrightSetting.SHIP_SHEET_BREADTH - 1)
                && (fields == ShipwrightSetting.SHIP_PLACE_FIELDS
                        || isWithin(placeArpg.get(ShipwrightSetting.SHIP_PLACE_FIELD_SPIN).getAsInt(), 0,
                                WorldSetting.ENCODED_FACE_SPIN_COUNT - 1));
    }

    private static boolean isCellSound(ArpgArrayStruct cellArpg, int deckCount) {
        return cellArpg.size() == ShipwrightSetting.SHIP_PLACE_FIELDS + 1 && areNumbers(cellArpg)
                && isWithin(cellArpg.get(0).getAsInt(), 0, deckCount - 1)
                && isWithin(cellArpg.get(1).getAsInt(), 0, ShipwrightSetting.SHIP_SHEET_LENGTH - 1)
                && isWithin(cellArpg.get(ShipwrightSetting.SHIP_CELL_FIELD_Z).getAsInt(), 0,
                        ShipwrightSetting.SHIP_SHEET_BREADTH - 1);
    }

    private static boolean areNumbers(ArpgArrayStruct valuesArpg) {

        for (int i = 0; i < valuesArpg.size(); i++)
            if (!valuesArpg.get(i).isValue() || !valuesArpg.get(i).getAsValue().isNumber())
                return false;

        return true;
    }

    private static boolean hasCell(ArpgObjectStruct arpg, String key) {
        return ArpgUtility.hasArray(arpg, key) && arpg.getAsArray(key).size() > 0;
    }

    private static boolean isWithin(int value, int min, int max) {
        return value >= min && value <= max;
    }

    // Read \\

    public static ShipBlueprintStruct parseContent(ArpgObjectStruct arpg, String shipName) {

        String problem = findProblem(arpg);

        if (!problem.isEmpty())
            throwException("Vehicle '" + shipName + "' cannot be read: " + problem + ".");

        return parse(arpg, shipName);
    }

    public static ShipBlueprintStruct parse(ArpgObjectStruct arpg, String shipName) {

        ShipBlueprintStruct shipBlueprintStruct = new ShipBlueprintStruct();
        ArpgArrayStruct decksArpg = arpg.getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_DECKS);

        shipBlueprintStruct.setShipName(shipName);
        shipBlueprintStruct.setDisplayName(ArpgUtility.getString(arpg,
                ShipwrightSetting.SHIP_BLUEPRINT_KEY_DISPLAY_NAME, shipName));
        shipBlueprintStruct.setCategory(ArpgUtility.getEnum(arpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_CATEGORY,
                VehicleCategory.class, VehicleCategory.SHIP));
        shipBlueprintStruct.setStyleName(ArpgUtility.getString(arpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_STYLE,
                ShipwrightSetting.SHIP_STYLE_AS_BUILT));

        for (int i = 0; i < ShipDesignTarget.VALUES.length; i++)
            shipBlueprintStruct.setDesignName(ShipDesignTarget.VALUES[i], ArpgUtility.getString(
                    arpg, ShipDesignTarget.VALUES[i].getKey(), VehicleSetting.VEHICLE_DESIGN_NONE));

        shipBlueprintStruct.setDeckCount(decksArpg.size());

        for (int deck = 0; deck < decksArpg.size(); deck++)
            parseDeck(decksArpg.get(deck).getAsObject(), deck, shipBlueprintStruct);

        if (hasCell(arpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_HELM))
            shipBlueprintStruct.setHelm(parseCell(arpg.getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_HELM)));

        if (hasCell(arpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_CONSOLE))
            shipBlueprintStruct.setConsole(parseCell(arpg.getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_CONSOLE)));

        if (hasCell(arpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_CAPSTAN))
            shipBlueprintStruct.setCapstan(parseCell(arpg.getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_CAPSTAN)));

        if (ArpgUtility.hasArray(arpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_MASTS))
            for (ArpgElementStruct mastArpg : arpg.getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_MASTS))
                shipBlueprintStruct
                        .addMast(new ShipMastStruct(mastArpg.getAsObject().get(ShipwrightSetting.SHIP_BLUEPRINT_KEY_X)
                        .getAsInt()));

        return shipBlueprintStruct;
    }

    private static void parseDeck(ArpgObjectStruct deckArpg, int deck, ShipBlueprintStruct shipBlueprintStruct) {

        int start = deckArpg.get(ShipwrightSetting.SHIP_BLUEPRINT_KEY_START).getAsInt();
        ArpgArrayStruct outlineArpg = deckArpg.getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_OUTLINE);
        ArpgArrayStruct portArpg = ArpgUtility.hasArray(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_PORT_OUTLINE)
                ? deckArpg.getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_PORT_OUTLINE)
                : outlineArpg;

        for (int i = 0; i < outlineArpg.size(); i++) {
            shipBlueprintStruct.setOutline(deck, start + i, ShipwrightSetting.SHIP_SIDE_STARBOARD,
                    outlineArpg.get(i).getAsInt());
            shipBlueprintStruct.setOutline(deck, start + i, ShipwrightSetting.SHIP_SIDE_PORT,
                    portArpg.get(i).getAsInt());
        }

        parseCells(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_WAISTS, deck, shipBlueprintStruct.getWaists());
        parseCells(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_ROOFS, deck, shipBlueprintStruct.getRoofs());
        parseWalls(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_WALLS, deck, ShipWall.FULL, shipBlueprintStruct);
        parseWalls(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_HALF_WALLS, deck, ShipWall.HALF, shipBlueprintStruct);
        parseWalls(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_RAILINGS, deck, ShipWall.RAILING,
                shipBlueprintStruct);
        parseWalls(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_LIPS, deck, ShipWall.LIP, shipBlueprintStruct);
        parsePlaces(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_DOORS, deck, shipBlueprintStruct.getDoors());
        parsePlaces(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_WINDOWS, deck, shipBlueprintStruct.getWindows());
        parsePlaces(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_HATCHES, deck, shipBlueprintStruct.getHatches());
        parsePlaces(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_GRATES, deck, shipBlueprintStruct.getGrates());
        parsePlaces(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_GLASS_FLOORS, deck,
                shipBlueprintStruct.getGlassFloors());
        parsePlaces(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_GUN_PLATFORMS, deck,
                shipBlueprintStruct.getGunPlatforms());
        parsePlaces(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_STAIRS, deck, shipBlueprintStruct.getStairs());
        parsePlaces(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_LADDERS, deck, shipBlueprintStruct.getLadders());
        parsePlaces(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_BOARDING_LADDERS, deck,
                shipBlueprintStruct.getBoardingLadders());
        parsePlaces(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_RAMPS, deck, shipBlueprintStruct.getRamps());

        for (int i = 0; i < ShipMachine.VALUES.length; i++)
            parsePlaces(deckArpg, ShipwrightSetting.SHIP_MACHINE_KEYS[i], deck,
                    shipBlueprintStruct.getMachines(ShipMachine.VALUES[i]));

        if (!ArpgUtility.hasArray(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_FURNITURE))
            return;

        boolean platformed = ArpgUtility.hasArray(deckArpg, ShipwrightSetting.SHIP_BLUEPRINT_KEY_GUN_PLATFORMS);

        for (ArpgElementStruct pieceArpg : deckArpg.getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_FURNITURE)) {

            String furnishingName =
                    pieceArpg.getAsObject().get(ShipwrightSetting.SHIP_BLUEPRINT_KEY_FURNISHING).getAsString();
            int cell = parsePlace(pieceArpg.getAsObject().getAsArray(ShipwrightSetting.SHIP_BLUEPRINT_KEY_CELL), deck);

            shipBlueprintStruct.getFurniture().add(new ShipFurnitureStruct(furnishingName, cell));

            if (!platformed && furnishingName.equals(ShipwrightSetting.SHIP_CANNON_FURNISHING))
                shipBlueprintStruct.getGunPlatforms().add(cell);
        }

        IntArrays.quickSort(shipBlueprintStruct.getGunPlatforms().elements(), 0,
                shipBlueprintStruct.getGunPlatforms().size());
    }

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
            ShipBlueprintStruct shipBlueprintStruct) {

        if (!ArpgUtility.hasArray(deckArpg, key))
            return;

        for (ArpgElementStruct placeArpg : deckArpg.getAsArray(key))
            shipBlueprintStruct.setWall(deck, placeArpg.getAsArray().get(0).getAsInt(),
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
                placeArpg.size() > ShipwrightSetting.SHIP_PLACE_FIELDS
                ? placeArpg.get(ShipwrightSetting.SHIP_PLACE_FIELD_SPIN).getAsInt() : 0);
    }

    private static int parseCell(ArpgArrayStruct cellArpg) {
        return ShipCellUtility.pack(cellArpg.get(0).getAsInt(), cellArpg.get(1).getAsInt(),
                cellArpg.get(ShipwrightSetting.SHIP_CELL_FIELD_Z).getAsInt(), 0);
    }

    // Write \\

    public static ArpgObjectStruct write(ShipBlueprintStruct shipBlueprintStruct) {

        ArpgObjectStruct arpg = new ArpgObjectStruct();
        ArpgArrayStruct decksArpg = new ArpgArrayStruct();

        for (int deck = 0; deck < shipBlueprintStruct.getDeckCount(); deck++)
            decksArpg.add(writeDeck(shipBlueprintStruct, deck));

        arpg.addProperty(ShipwrightSetting.SHIP_BLUEPRINT_KEY_DISPLAY_NAME, shipBlueprintStruct.getDisplayName());
        arpg.addProperty(ShipwrightSetting.SHIP_BLUEPRINT_KEY_CATEGORY,
                ArpgUtility.toEnumName(shipBlueprintStruct.getCategory()));
        arpg.addProperty(ShipwrightSetting.SHIP_BLUEPRINT_KEY_STYLE, shipBlueprintStruct.getStyleName());

        for (int i = 0; i < ShipDesignTarget.VALUES.length; i++)
            arpg.addProperty(ShipDesignTarget.VALUES[i].getKey(),
                    shipBlueprintStruct.getDesignName(ShipDesignTarget.VALUES[i]));

        arpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_DECKS, decksArpg);
        arpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_HELM, writeCell(shipBlueprintStruct.getHelm()));
        arpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_CONSOLE, writeCell(shipBlueprintStruct.getConsole()));
        arpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_CAPSTAN, writeCell(shipBlueprintStruct.getCapstan()));
        arpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_MASTS, writeMasts(shipBlueprintStruct));

        return arpg;
    }

    private static ArpgObjectStruct writeDeck(ShipBlueprintStruct shipBlueprintStruct, int deck) {

        ArpgObjectStruct deckArpg = new ArpgObjectStruct();
        ArpgArrayStruct outlineArpg = new ArpgArrayStruct();
        ArpgArrayStruct portArpg = new ArpgArrayStruct();
        int start = 0;
        int end = 0;
        boolean mirrored = true;

        for (int x = 0; x < ShipwrightSetting.SHIP_SHEET_LENGTH; x++)
            if (shipBlueprintStruct.getOutline(deck, x) > 0) {
                start = end == 0 ? x : start;
                end = x + 1;
            }

        for (int x = start; x < end; x++) {

            int starboard = shipBlueprintStruct.getOutline(deck, x, ShipwrightSetting.SHIP_SIDE_STARBOARD);
            int port = shipBlueprintStruct.getOutline(deck, x, ShipwrightSetting.SHIP_SIDE_PORT);

            outlineArpg.add(starboard);
            portArpg.add(port);
            mirrored &= starboard == port;
        }

        deckArpg.addProperty(ShipwrightSetting.SHIP_BLUEPRINT_KEY_START, start);
        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_OUTLINE, outlineArpg);

        if (!mirrored)
            deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_PORT_OUTLINE, portArpg);

        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_WAISTS,
                writePlaces(shipBlueprintStruct.getWaists(), deck, false));
        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_ROOFS,
                writePlaces(shipBlueprintStruct.getRoofs(), deck, false));
        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_WALLS,
                writePlaces(shipBlueprintStruct.getWalls(), deck, false));
        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_HALF_WALLS,
                writePlaces(shipBlueprintStruct.getHalfWalls(), deck, false));
        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_RAILINGS,
                writePlaces(shipBlueprintStruct.getRailings(), deck, false));
        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_LIPS,
                writePlaces(shipBlueprintStruct.getLips(), deck, false));
        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_DOORS,
                writePlaces(shipBlueprintStruct.getDoors(), deck, true));
        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_WINDOWS,
                writePlaces(shipBlueprintStruct.getWindows(), deck, true));
        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_HATCHES,
                writePlaces(shipBlueprintStruct.getHatches(), deck, true));
        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_GRATES,
                writePlaces(shipBlueprintStruct.getGrates(), deck, true));
        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_GLASS_FLOORS,
                writePlaces(shipBlueprintStruct.getGlassFloors(), deck, true));
        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_GUN_PLATFORMS,
                writePlaces(shipBlueprintStruct.getGunPlatforms(), deck, true));
        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_STAIRS,
                writePlaces(shipBlueprintStruct.getStairs(), deck, true));
        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_LADDERS,
                writePlaces(shipBlueprintStruct.getLadders(), deck, true));
        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_BOARDING_LADDERS,
                writePlaces(shipBlueprintStruct.getBoardingLadders(), deck, true));
        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_RAMPS,
                writePlaces(shipBlueprintStruct.getRamps(), deck, true));

        for (int i = 0; i < ShipMachine.VALUES.length; i++)
            deckArpg.add(ShipwrightSetting.SHIP_MACHINE_KEYS[i],
                    writePlaces(shipBlueprintStruct.getMachines(ShipMachine.VALUES[i]), deck,
                    true));

        deckArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_FURNITURE, writeFurniture(shipBlueprintStruct, deck));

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

    private static ArpgArrayStruct writeCell(int cell) {

        ArpgArrayStruct cellArpg = new ArpgArrayStruct();

        if (cell == ShipwrightSetting.SHIP_CELL_NONE)
            return cellArpg;

        cellArpg.add(ShipCellUtility.unpackLevel(cell));
        cellArpg.add(ShipCellUtility.unpackX(cell));
        cellArpg.add(ShipCellUtility.unpackZ(cell));

        return cellArpg;
    }

    private static ArpgArrayStruct writeFurniture(ShipBlueprintStruct shipBlueprintStruct, int deck) {

        ArpgArrayStruct furnitureArpg = new ArpgArrayStruct();

        for (int i = 0; i < shipBlueprintStruct.getFurniture().size(); i++) {

            ShipFurnitureStruct pieceShipFurnitureStruct = shipBlueprintStruct.getFurniture().get(i);

            if (ShipCellUtility.unpackLevel(pieceShipFurnitureStruct.getCell()) != deck)
                continue;

            ArpgObjectStruct pieceArpg = new ArpgObjectStruct();

            pieceArpg.addProperty(ShipwrightSetting.SHIP_BLUEPRINT_KEY_FURNISHING,
                    pieceShipFurnitureStruct.getFurnishingName());
            pieceArpg.add(ShipwrightSetting.SHIP_BLUEPRINT_KEY_CELL,
                    writePlace(pieceShipFurnitureStruct.getCell(), true));
            furnitureArpg.add(pieceArpg);
        }

        return furnitureArpg;
    }

    private static ArpgArrayStruct writeMasts(ShipBlueprintStruct shipBlueprintStruct) {

        ArpgArrayStruct mastsArpg = new ArpgArrayStruct();

        for (int i = 0; i < shipBlueprintStruct.getMasts().size(); i++) {

            ShipMastStruct shipMastStruct = shipBlueprintStruct.getMasts().get(i);
            ArpgObjectStruct mastArpg = new ArpgObjectStruct();

            mastArpg.addProperty(ShipwrightSetting.SHIP_BLUEPRINT_KEY_X, shipMastStruct.getX());
            mastsArpg.add(mastArpg);
        }

        return mastsArpg;
    }
}

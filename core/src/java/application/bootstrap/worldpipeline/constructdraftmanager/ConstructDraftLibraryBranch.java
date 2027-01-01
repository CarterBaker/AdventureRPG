package application.bootstrap.worldpipeline.constructdraftmanager;

import java.io.File;
import java.util.Arrays;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.drafting.DraftAssetWriter;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.craftingpipeline.util.DraftNameUtility;
import application.bootstrap.furnishingpipeline.FurnishingSetting;
import application.bootstrap.lootpipeline.LootSetting;
import application.bootstrap.savepipeline.library.SaveLibrary;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructDrawingRole;
import application.bootstrap.worldpipeline.construct.ConstructRoofKind;
import application.bootstrap.worldpipeline.constructdraft.ConstructBlueprintStruct;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftFurnitureStruct;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftLayer;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftRoofStruct;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftStoreyStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgBufferStruct;
import engine.util.arpg.ArpgBufferType;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ConstructDraftLibraryBranch extends BranchPackage {

    /*
     * Reads and writes the structures a drafting table keeps, as construct
     * files holding their drawing (built at load by ConstructDrawingBranch):
     * in the game's constructs under the drawn folder for the editor, and in
     * the player's saves for a table in the game, read and written through
     * SaveManager. A structure's resource
     * name is its display name run together (DraftNameUtility). Cells are
     * written from the corner of what is drawn, sorted so the same structure
     * always writes the same bytes, and read back clear of the sheet's
     * border. A structure that cannot be read is passed over with the reason;
     * writing one never stops the game. While a writer is set, the editor's
     * table writes the game's constructs through it, as the editor writes
     * every content file.
     */

    // Internal
    private SaveManager saveManager;

    // Directory
    private File assetRoot;

    // Writer
    private DraftAssetWriter assetWriter;

    // Scratch
    private int[] bounds;
    private int[] cellScratch;

    // Internal \\

    @Override
    protected void create() {

        // Directory
        this.assetRoot = new File(EngineSetting.CONSTRUCT_PATH, WorldSetting.CONSTRUCT_DRAFT_ASSET_FOLDER);

        // Scratch
        this.bounds = new int[WorldSetting.DRAFT_BOUNDS];
        this.cellScratch = new int[0];
    }

    @Override
    protected void get() {
        this.saveManager = get(SaveManager.class);
    }

    // Library \\

    ObjectArrayList<String> listStructures(DraftStorage storage) {

        if (storage == DraftStorage.SAVES)
            return saveManager.listLibrary(SaveLibrary.STRUCTURES);

        ObjectArrayList<String> names = new ObjectArrayList<>();

        if (!assetRoot.isDirectory())
            return names;

        for (File file : FileUtility.collectFiles(assetRoot, EngineSetting.ARPG_FILE_EXTENSIONS))
            names.add(FileUtility.getPathWithFileNameWithoutExtension(assetRoot, file));

        names.sort(null);

        return names;
    }

    boolean hasStructure(DraftStorage storage, String constructName) {
        return storage == DraftStorage.SAVES
                ? saveManager.hasLibraryEntry(SaveLibrary.STRUCTURES, constructName)
                : resolveAssetFile(constructName).isFile();
    }

    String describeFile(DraftStorage storage, String constructName) {
        return storage == DraftStorage.SAVES
                ? saveManager.resolveLibraryFile(SaveLibrary.STRUCTURES, constructName).getPath()
                : resolveAssetFile(constructName).getPath();
    }

    // Read \\

    ConstructBlueprintStruct load(DraftStorage storage, String constructName) {

        ArpgObjectStruct arpg = read(storage, constructName);

        if (arpg == null || !ArpgUtility.hasObject(arpg, WorldSetting.CONSTRUCT_KEY_DRAWING)) {
            errorLog("Structure '" + constructName + "' holds no drawing: " + describeFile(storage, constructName));
            return null;
        }

        try {
            return parse(arpg.getAsObject(WorldSetting.CONSTRUCT_KEY_DRAWING), constructName);
        } catch (RuntimeException exception) {
            errorLog("Structure '" + constructName + "' could not be read: " + exception.getMessage());
            return null;
        }
    }

    ArpgObjectStruct read(DraftStorage storage, String constructName) {
        return storage == DraftStorage.SAVES
                ? saveManager.readLibraryEntry(SaveLibrary.STRUCTURES, constructName)
                : ArpgUtility.tryLoadObject(resolveAssetFile(constructName));
    }

    private ConstructBlueprintStruct parse(ArpgObjectStruct drawingArpg, String constructName) {

        ConstructBlueprintStruct constructBlueprintStruct = new ConstructBlueprintStruct();
        int border = WorldSetting.CONSTRUCT_DRAFT_BORDER_CELLS;

        constructBlueprintStruct.setConstructName(constructName);
        constructBlueprintStruct.setDisplayName(ArpgUtility.getString(drawingArpg,
                WorldSetting.CONSTRUCT_KEY_DISPLAY_NAME,
                DraftNameUtility.toWords(constructName)));

        if (ArpgUtility.hasObject(drawingArpg, WorldSetting.CONSTRUCT_KEY_MATERIALS)) {

            ArpgObjectStruct materialsArpg = drawingArpg.getAsObject(WorldSetting.CONSTRUCT_KEY_MATERIALS);

            for (ConstructDrawingRole role : ConstructDrawingRole.VALUES)
                if (ArpgUtility.hasObject(materialsArpg, role.getKey())) {
                    ArpgObjectStruct materialArpg = materialsArpg.getAsObject(role.getKey());

                    constructBlueprintStruct.setMaterial(role,
                            ArpgUtility.getString(materialArpg, WorldSetting.CONSTRUCT_KEY_BLOCK,
                            constructBlueprintStruct.getBlock(role)),
                            ArpgUtility.getString(materialArpg, WorldSetting.CONSTRUCT_KEY_SLOT,
                            constructBlueprintStruct.getSlot(role)));
                }
        }

        ArpgArrayStruct storeysArpg = ArpgUtility.validateArray(drawingArpg,
                WorldSetting.CONSTRUCT_DRAWING_KEY_STOREYS);

        for (int storey = 0; storey < storeysArpg.size(); storey++) {

            if (storey > 0)
                constructBlueprintStruct.addStorey(storey - 1);

            parseStorey(storeysArpg.get(storey).getAsObject(), constructBlueprintStruct.getStorey(storey));
        }

        constructBlueprintStruct.shift(border, border);

        return constructBlueprintStruct;
    }

    private void parseStorey(ArpgObjectStruct storeyArpg, ConstructDraftStoreyStruct constructDraftStoreyStruct) {

        for (ConstructDraftLayer layer : ConstructDraftLayer.VALUES) {

            ArpgBufferStruct cells = ArpgUtility.getBuffer(storeyArpg, layer.getKey());

            if (cells == null)
                continue;

            Int2IntOpenHashMap layerCells = constructDraftStoreyStruct.getLayer(layer);

            for (int i = 0; i < cells.size(); i++) {
                int packed = cells.getInt(i);

                layerCells.put(packed & WorldSetting.CONSTRUCT_DRAWING_POSITION_MASK,
                        packed >>> WorldSetting.CONSTRUCT_DRAWING_DATA_SHIFT);
            }
        }

        if (ArpgUtility.hasArray(storeyArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_ROOFS))
            for (ArpgElementStruct element : storeyArpg.getAsArray(WorldSetting.CONSTRUCT_DRAWING_KEY_ROOFS)) {

                ArpgObjectStruct roofArpg = element.getAsObject();
                ConstructDraftRoofStruct constructDraftRoofStruct = new ConstructDraftRoofStruct(
                        ArpgUtility.getEnum(roofArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_KIND, ConstructRoofKind.class,
                        ConstructRoofKind.GABLE),
                        ArpgUtility.getFloat(roofArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_PITCH,
                        WorldSetting.CONSTRUCT_DRAWING_DEFAULT_PITCH),
                        ArpgUtility.getInt(roofArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_TURN, 0));
                ArpgBufferStruct cells = ArpgUtility.validateBuffer(roofArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_CELLS,
                        ArpgBufferType.INT32);

                for (int i = 0; i < cells.size(); i++)
                    constructDraftRoofStruct.getCells()
                            .add(cells.getInt(i) & WorldSetting.CONSTRUCT_DRAWING_POSITION_MASK);

                constructDraftStoreyStruct.getRoofs().add(constructDraftRoofStruct);
            }

        if (ArpgUtility.hasArray(storeyArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_FURNITURE))
            for (ArpgElementStruct element : storeyArpg.getAsArray(WorldSetting.CONSTRUCT_DRAWING_KEY_FURNITURE)) {

                ArpgObjectStruct pieceArpg = element.getAsObject();

                constructDraftStoreyStruct.getFurniture().add(new ConstructDraftFurnitureStruct(
                        ArpgUtility.validateString(pieceArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_FURNISHING),
                        ArpgUtility.validateInt(pieceArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_CELL),
                        ArpgUtility.getInt(pieceArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_SPIN, 0),
                        ArpgUtility.getFloat(pieceArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_CHANCE,
                        WorldSetting.CONSTRUCT_DRAFT_DEFAULT_CHANCE),
                        ArpgUtility.getString(pieceArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_LOOT,
                        LootSetting.LOOT_TABLE_NAME_NONE),
                        ArpgUtility.getString(pieceArpg, WorldSetting.CONSTRUCT_DRAWING_KEY_FILLING,
                        FurnishingSetting.FILLING_NAME_NONE)));
            }
    }

    // Save \\

    void setAssetWriter(DraftAssetWriter assetWriter) {
        this.assetWriter = assetWriter;
    }

    void clearAssetWriter(DraftAssetWriter clearedWriter) {
        if (assetWriter == clearedWriter)
            this.assetWriter = null;
    }

    String save(DraftStorage storage, ConstructBlueprintStruct constructBlueprintStruct) {

        ArpgObjectStruct arpg = write(constructBlueprintStruct);

        if (storage == DraftStorage.ASSETS && assetWriter != null)
            return assetWriter.write(WorldSetting.CONSTRUCT_DRAFT_ASSET_FOLDER + EngineSetting.PATH_SEPARATOR
                    + constructBlueprintStruct.getConstructName(), arpg);

        boolean written = storage == DraftStorage.SAVES
                ? saveManager.writeLibraryEntry(SaveLibrary.STRUCTURES, constructBlueprintStruct.getConstructName(),
                arpg)
                : writeAsset(constructBlueprintStruct.getConstructName(), arpg);

        return written
                ? CraftingSetting.DRAFTING_STATUS_NONE
                : WorldSetting.CONSTRUCT_DRAFT_STATUS_SAVE_FAILED;
    }

    private boolean writeAsset(String constructName, ArpgObjectStruct arpg) {

        File file = resolveAssetFile(constructName);

        file.getParentFile().mkdirs();

        return ArpgUtility.tryWriteObject(file, arpg);
    }

    private ArpgObjectStruct write(ConstructBlueprintStruct constructBlueprintStruct) {

        constructBlueprintStruct.resolveBounds(bounds);

        int minU = bounds[WorldSetting.DRAFT_BOUND_MIN_U];
        int minV = bounds[WorldSetting.DRAFT_BOUND_MIN_V];
        ArpgObjectStruct arpg = new ArpgObjectStruct();
        ArpgObjectStruct drawingArpg = new ArpgObjectStruct();
        ArpgObjectStruct materialsArpg = new ArpgObjectStruct();
        ArpgArrayStruct storeysArpg = new ArpgArrayStruct();

        for (ConstructDrawingRole role : ConstructDrawingRole.VALUES) {
            ArpgObjectStruct materialArpg = new ArpgObjectStruct();

            materialArpg.addProperty(WorldSetting.CONSTRUCT_KEY_BLOCK, constructBlueprintStruct.getBlock(role));
            materialArpg.addProperty(WorldSetting.CONSTRUCT_KEY_SLOT, constructBlueprintStruct.getSlot(role));
            materialsArpg.add(role.getKey(), materialArpg);
        }

        for (int storey = 0; storey < constructBlueprintStruct.getStoreyCount(); storey++)
            storeysArpg.add(writeStorey(constructBlueprintStruct.getStorey(storey), minU, minV));

        drawingArpg.addProperty(WorldSetting.CONSTRUCT_KEY_DISPLAY_NAME, constructBlueprintStruct.getDisplayName());
        drawingArpg.add(WorldSetting.CONSTRUCT_KEY_MATERIALS, materialsArpg);
        drawingArpg.add(WorldSetting.CONSTRUCT_DRAWING_KEY_STOREYS, storeysArpg);
        arpg.addProperty(WorldSetting.CONSTRUCT_KEY_TYPE, WorldSetting.CONSTRUCT_DRAFT_TYPE);
        arpg.add(WorldSetting.CONSTRUCT_KEY_DRAWING, drawingArpg);

        return arpg;
    }

    private ArpgObjectStruct writeStorey(ConstructDraftStoreyStruct constructDraftStoreyStruct, int minU, int minV) {

        ArpgObjectStruct storeyArpg = new ArpgObjectStruct();

        for (ConstructDraftLayer layer : ConstructDraftLayer.VALUES) {

            Int2IntOpenHashMap cells = constructDraftStoreyStruct.getLayer(layer);

            if (cells.isEmpty())
                continue;

            int count = 0;
            int[] packed = reserve(cells.size());

            for (Int2IntMap.Entry entry : cells.int2IntEntrySet())
                packed[count++] = shiftCell(entry.getIntKey(), minU, minV)
                        | entry.getIntValue() << WorldSetting.CONSTRUCT_DRAWING_DATA_SHIFT;

            Arrays.sort(packed, 0, count);
            storeyArpg.add(layer.getKey(), ArpgUtility.toBuffer(ArpgBufferType.INT32, packed, count));
        }

        if (!constructDraftStoreyStruct.getRoofs().isEmpty()) {

            ArpgArrayStruct roofsArpg = new ArpgArrayStruct();

            for (int i = 0; i < constructDraftStoreyStruct.getRoofs().size(); i++)
                roofsArpg.add(writeRoof(constructDraftStoreyStruct.getRoofs().get(i), minU, minV));

            storeyArpg.add(WorldSetting.CONSTRUCT_DRAWING_KEY_ROOFS, roofsArpg);
        }

        if (!constructDraftStoreyStruct.getFurniture().isEmpty()) {

            ArpgArrayStruct furnitureArpg = new ArpgArrayStruct();

            for (int i = 0; i < constructDraftStoreyStruct.getFurniture().size(); i++) {

                ConstructDraftFurnitureStruct constructDraftFurnitureStruct =
                        constructDraftStoreyStruct.getFurniture().get(i);
                ArpgObjectStruct pieceArpg = new ArpgObjectStruct();

                pieceArpg.addProperty(WorldSetting.CONSTRUCT_DRAWING_KEY_FURNISHING,
                        constructDraftFurnitureStruct.getFurnishingName());
                pieceArpg.addProperty(WorldSetting.CONSTRUCT_DRAWING_KEY_CELL,
                        shiftCell(constructDraftFurnitureStruct.getCell(), minU, minV));
                pieceArpg.addProperty(WorldSetting.CONSTRUCT_DRAWING_KEY_SPIN, constructDraftFurnitureStruct.getSpin());
                pieceArpg.addProperty(WorldSetting.CONSTRUCT_DRAWING_KEY_CHANCE,
                        constructDraftFurnitureStruct.getChance());

                if (!constructDraftFurnitureStruct.getLootName().equals(LootSetting.LOOT_TABLE_NAME_NONE))
                    pieceArpg.addProperty(WorldSetting.CONSTRUCT_DRAWING_KEY_LOOT,
                            constructDraftFurnitureStruct.getLootName());

                if (!constructDraftFurnitureStruct.getFillingName().equals(FurnishingSetting.FILLING_NAME_NONE))
                    pieceArpg.addProperty(WorldSetting.CONSTRUCT_DRAWING_KEY_FILLING,
                            constructDraftFurnitureStruct.getFillingName());

                furnitureArpg.add(pieceArpg);
            }

            storeyArpg.add(WorldSetting.CONSTRUCT_DRAWING_KEY_FURNITURE, furnitureArpg);
        }

        return storeyArpg;
    }

    private ArpgObjectStruct writeRoof(ConstructDraftRoofStruct constructDraftRoofStruct, int minU, int minV) {

        ArpgObjectStruct roofArpg = new ArpgObjectStruct();
        IntOpenHashSet cells = constructDraftRoofStruct.getCells();
        int[] packed = reserve(cells.size());
        IntIterator iterator = cells.iterator();
        int count = 0;

        while (iterator.hasNext())
            packed[count++] = shiftCell(iterator.nextInt(), minU, minV);

        Arrays.sort(packed, 0, count);
        roofArpg.addProperty(WorldSetting.CONSTRUCT_DRAWING_KEY_KIND,
                ArpgUtility.toEnumName(constructDraftRoofStruct.getKind()));
        roofArpg.addProperty(WorldSetting.CONSTRUCT_DRAWING_KEY_PITCH, constructDraftRoofStruct.getPitch());
        roofArpg.addProperty(WorldSetting.CONSTRUCT_DRAWING_KEY_TURN, constructDraftRoofStruct.getTurn());
        roofArpg.add(WorldSetting.CONSTRUCT_DRAWING_KEY_CELLS,
                ArpgUtility.toBuffer(ArpgBufferType.INT32, packed, count));

        return roofArpg;
    }

    // Utility \\

    private static int shiftCell(int cell, int minU, int minV) {
        return ConstructDraftStoreyStruct.packCell(
                ConstructDraftStoreyStruct.toU(cell) - minU, ConstructDraftStoreyStruct.toV(cell) - minV);
    }

    private int[] reserve(int count) {

        if (cellScratch.length < count)
            this.cellScratch = new int[count];

        return cellScratch;
    }

    private File resolveAssetFile(String constructName) {
        return ArpgUtility.resolveFile(assetRoot, constructName);
    }
}

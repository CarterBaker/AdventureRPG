package application.bootstrap.worldpipeline.constructdraftmanager;

import java.io.File;
import java.util.Arrays;

import application.bootstrap.craftingpipeline.drafting.DraftAssetWriter;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.craftingpipeline.util.DraftNameUtility;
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

    // Base \\

    @Override
    protected void create() {

        // Directory
        this.assetRoot = new File(EngineSetting.CONSTRUCT_PATH, WorldSetting.CONSTRUCT_DRAFT_ASSET_FOLDER);

        // Scratch
        this.bounds = new int[4];
        this.cellScratch = new int[0];
    }

    @Override
    protected void get() {
        this.saveManager = get(SaveManager.class);
    }

    // Library \\

    // Every structure kept in a storage, by resource name, sorted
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

    // The path of the file a structure is kept in, as it is shown
    String describeFile(DraftStorage storage, String constructName) {
        return storage == DraftStorage.SAVES
                ? saveManager.resolveLibraryFile(SaveLibrary.STRUCTURES, constructName).getPath()
                : resolveAssetFile(constructName).getPath();
    }

    // Load \\

    // A structure read from its storage, null when it cannot be read
    ConstructBlueprintStruct load(DraftStorage storage, String constructName) {

        ArpgObjectStruct arpg = read(storage, constructName);

        if (arpg == null || !ArpgUtility.hasObject(arpg, "drawing")) {
            errorLog("Structure '" + constructName + "' holds no drawing: " + describeFile(storage, constructName));
            return null;
        }

        try {
            return parse(arpg.getAsObject("drawing"), constructName);
        } catch (RuntimeException exception) {
            errorLog("Structure '" + constructName + "' could not be read: " + exception.getMessage());
            return null;
        }
    }

    // A structure's construct file as it is kept, null when it cannot be read
    ArpgObjectStruct read(DraftStorage storage, String constructName) {
        return storage == DraftStorage.SAVES
                ? saveManager.readLibraryEntry(SaveLibrary.STRUCTURES, constructName)
                : ArpgUtility.tryLoadObject(resolveAssetFile(constructName));
    }

    private ConstructBlueprintStruct parse(ArpgObjectStruct drawingArpg, String constructName) {

        ConstructBlueprintStruct blueprint = new ConstructBlueprintStruct();
        int border = WorldSetting.CONSTRUCT_DRAFT_BORDER_CELLS;

        blueprint.setConstructName(constructName);
        blueprint.setDisplayName(ArpgUtility.getString(drawingArpg, "display_name",
                DraftNameUtility.toWords(constructName)));

        if (ArpgUtility.hasObject(drawingArpg, "materials")) {

            ArpgObjectStruct materialsArpg = drawingArpg.getAsObject("materials");

            for (ConstructDrawingRole role : ConstructDrawingRole.VALUES)
                if (ArpgUtility.hasObject(materialsArpg, role.getKey())) {
                    ArpgObjectStruct materialArpg = materialsArpg.getAsObject(role.getKey());
                    blueprint.setMaterial(role,
                            ArpgUtility.getString(materialArpg, "block", blueprint.getBlock(role)),
                            ArpgUtility.getString(materialArpg, "slot", blueprint.getSlot(role)));
                }
        }

        ArpgArrayStruct storeysArpg = ArpgUtility.validateArray(drawingArpg, "storeys");

        for (int storey = 0; storey < storeysArpg.size(); storey++) {

            if (storey > 0)
                blueprint.addStorey(storey - 1);

            parseStorey(storeysArpg.get(storey).getAsObject(), blueprint.getStorey(storey));
        }

        blueprint.shift(border, border);

        return blueprint;
    }

    private void parseStorey(ArpgObjectStruct storeyArpg, ConstructDraftStoreyStruct storey) {

        for (ConstructDraftLayer layer : ConstructDraftLayer.VALUES) {

            ArpgBufferStruct cells = ArpgUtility.getBuffer(storeyArpg, layer.getKey());

            if (cells == null)
                continue;

            Int2IntOpenHashMap layerCells = storey.getLayer(layer);

            for (int i = 0; i < cells.size(); i++) {
                int packed = cells.getInt(i);
                layerCells.put(packed & WorldSetting.CONSTRUCT_DRAWING_POSITION_MASK,
                        packed >>> WorldSetting.CONSTRUCT_DRAWING_DATA_SHIFT);
            }
        }

        if (ArpgUtility.hasArray(storeyArpg, "roofs"))
            for (ArpgElementStruct element : storeyArpg.getAsArray("roofs")) {

                ArpgObjectStruct roofArpg = element.getAsObject();
                ConstructDraftRoofStruct roof = new ConstructDraftRoofStruct(
                        ArpgUtility.getEnum(roofArpg, "kind", ConstructRoofKind.class, ConstructRoofKind.GABLE),
                        ArpgUtility.getFloat(roofArpg, "pitch", WorldSetting.CONSTRUCT_DRAWING_DEFAULT_PITCH),
                        ArpgUtility.getInt(roofArpg, "turn", 0));
                ArpgBufferStruct cells = ArpgUtility.validateBuffer(roofArpg, "cells", ArpgBufferType.INT32);

                for (int i = 0; i < cells.size(); i++)
                    roof.getCells().add(cells.getInt(i) & WorldSetting.CONSTRUCT_DRAWING_POSITION_MASK);

                storey.getRoofs().add(roof);
            }

        if (ArpgUtility.hasArray(storeyArpg, "furniture"))
            for (ArpgElementStruct element : storeyArpg.getAsArray("furniture")) {

                ArpgObjectStruct pieceArpg = element.getAsObject();

                storey.getFurniture().add(new ConstructDraftFurnitureStruct(
                        ArpgUtility.validateString(pieceArpg, "furnishing"),
                        ArpgUtility.validateInt(pieceArpg, "cell"),
                        ArpgUtility.getInt(pieceArpg, "spin", 0),
                        ArpgUtility.getFloat(pieceArpg, "chance", WorldSetting.CONSTRUCT_DRAFT_DEFAULT_CHANCE),
                        ArpgUtility.getString(pieceArpg, "loot", EngineSetting.LOOT_TABLE_NAME_NONE)));
            }
    }

    // Save \\

    void setAssetWriter(DraftAssetWriter assetWriter) {
        this.assetWriter = assetWriter;
    }

    // Only the writer still set is cleared, so a table closing never takes away another's
    void clearAssetWriter(DraftAssetWriter clearedWriter) {
        if (assetWriter == clearedWriter)
            this.assetWriter = null;
    }

    // Why a structure could not be written to its storage under its resource name, empty once it is
    String save(DraftStorage storage, ConstructBlueprintStruct blueprint) {

        ArpgObjectStruct arpg = write(blueprint);

        if (storage == DraftStorage.ASSETS && assetWriter != null)
            return assetWriter.write(WorldSetting.CONSTRUCT_DRAFT_ASSET_FOLDER + EngineSetting.PATH_SEPARATOR
                    + blueprint.getConstructName(), arpg);

        boolean written = storage == DraftStorage.SAVES
                ? saveManager.writeLibraryEntry(SaveLibrary.STRUCTURES, blueprint.getConstructName(), arpg)
                : writeAsset(blueprint.getConstructName(), arpg);

        return written
                ? EngineSetting.DRAFTING_STATUS_NONE
                : WorldSetting.CONSTRUCT_DRAFT_STATUS_SAVE_FAILED;
    }

    private boolean writeAsset(String constructName, ArpgObjectStruct arpg) {

        File file = resolveAssetFile(constructName);

        file.getParentFile().mkdirs();

        return ArpgUtility.tryWriteObject(file, arpg);
    }

    // A structure as a construct file holding its drawing, its cells from the corner of what is drawn
    private ArpgObjectStruct write(ConstructBlueprintStruct blueprint) {

        blueprint.resolveBounds(bounds);

        int minU = bounds[0];
        int minV = bounds[1];
        ArpgObjectStruct arpg = new ArpgObjectStruct();
        ArpgObjectStruct drawingArpg = new ArpgObjectStruct();
        ArpgObjectStruct materialsArpg = new ArpgObjectStruct();
        ArpgArrayStruct storeysArpg = new ArpgArrayStruct();

        for (ConstructDrawingRole role : ConstructDrawingRole.VALUES) {
            ArpgObjectStruct materialArpg = new ArpgObjectStruct();
            materialArpg.addProperty("block", blueprint.getBlock(role));
            materialArpg.addProperty("slot", blueprint.getSlot(role));
            materialsArpg.add(role.getKey(), materialArpg);
        }

        for (int storey = 0; storey < blueprint.getStoreyCount(); storey++)
            storeysArpg.add(writeStorey(blueprint.getStorey(storey), minU, minV));

        drawingArpg.addProperty("display_name", blueprint.getDisplayName());
        drawingArpg.add("materials", materialsArpg);
        drawingArpg.add("storeys", storeysArpg);
        arpg.addProperty("type", WorldSetting.CONSTRUCT_DRAFT_TYPE);
        arpg.add("drawing", drawingArpg);

        return arpg;
    }

    private ArpgObjectStruct writeStorey(ConstructDraftStoreyStruct storey, int minU, int minV) {

        ArpgObjectStruct storeyArpg = new ArpgObjectStruct();

        for (ConstructDraftLayer layer : ConstructDraftLayer.VALUES) {

            Int2IntOpenHashMap cells = storey.getLayer(layer);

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

        if (!storey.getRoofs().isEmpty()) {

            ArpgArrayStruct roofsArpg = new ArpgArrayStruct();

            for (int i = 0; i < storey.getRoofs().size(); i++)
                roofsArpg.add(writeRoof(storey.getRoofs().get(i), minU, minV));

            storeyArpg.add("roofs", roofsArpg);
        }

        if (!storey.getFurniture().isEmpty()) {

            ArpgArrayStruct furnitureArpg = new ArpgArrayStruct();

            for (int i = 0; i < storey.getFurniture().size(); i++) {

                ConstructDraftFurnitureStruct piece = storey.getFurniture().get(i);
                ArpgObjectStruct pieceArpg = new ArpgObjectStruct();

                pieceArpg.addProperty("furnishing", piece.getFurnishingName());
                pieceArpg.addProperty("cell", shiftCell(piece.getCell(), minU, minV));
                pieceArpg.addProperty("spin", piece.getSpin());
                pieceArpg.addProperty("chance", piece.getChance());

                if (!piece.getLootName().equals(EngineSetting.LOOT_TABLE_NAME_NONE))
                    pieceArpg.addProperty("loot", piece.getLootName());

                furnitureArpg.add(pieceArpg);
            }

            storeyArpg.add("furniture", furnitureArpg);
        }

        return storeyArpg;
    }

    private ArpgObjectStruct writeRoof(ConstructDraftRoofStruct roof, int minU, int minV) {

        ArpgObjectStruct roofArpg = new ArpgObjectStruct();
        IntOpenHashSet cells = roof.getCells();
        int[] packed = reserve(cells.size());
        IntIterator iterator = cells.iterator();
        int count = 0;

        while (iterator.hasNext())
            packed[count++] = shiftCell(iterator.nextInt(), minU, minV);

        Arrays.sort(packed, 0, count);
        roofArpg.addProperty("kind", ArpgUtility.toEnumName(roof.getKind()));
        roofArpg.addProperty("pitch", roof.getPitch());
        roofArpg.addProperty("turn", roof.getTurn());
        roofArpg.add("cells", ArpgUtility.toBuffer(ArpgBufferType.INT32, packed, count));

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

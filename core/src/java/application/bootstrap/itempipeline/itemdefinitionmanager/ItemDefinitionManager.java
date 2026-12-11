package application.bootstrap.itempipeline.itemdefinitionmanager;

import application.bootstrap.contentpipeline.content.ContentHandle;
import application.bootstrap.contentpipeline.contentmanager.ContentManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.util.ItemRegistryUtility;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ItemDefinitionManager extends ManagerPackage {

    /*
     * Owns the item definition palette for the engine lifetime. Items are
     * indexed in registration order, each ID carrying its index in the upper
     * 16 bits, and an item name declared twice is rejected. Supports on-demand
     * loading via ItemDefinitionLoader for items not yet in the palette at
     * runtime. findItemHandle() resolves what a person types — a full item name, or a local or display
     * name that only one item carries — ignoring case. Block pieces are not
     * loaded from files: getBlockPieceHandle() builds a block's piece through
     * BlockPieceBranch the first time it is needed, and a piece's name
     * resolves to its block the same way; content pieces are built and
     * resolved through getContentPieceHandle() alike. Listing every item, or
     * resolving a typed name, first builds the piece of every block and
     * content that breaks into one, once, so anything a container can hold
     * is in the palette to be given. The farthest any registered item's
     * shape reaches past the block its corner lies in, before it and after
     * it, tells world queries how far around a block to look for items.
     */

    // Internal
    private BlockManager blockManager;
    private ContentManager contentManager;
    private BlockPieceBranch blockPieceBranch;
    private PaintedMeshBranch paintedMeshBranch;

    // Palette
    private Object2IntOpenHashMap<String> itemName2ItemIndex;
    private ObjectArrayList<ItemDefinitionHandle> itemIndex2ItemHandle;
    private ObjectArrayList<ItemDefinitionHandle> itemHandles;
    private Int2ObjectOpenHashMap<ItemDefinitionHandle> blockID2BlockPieceHandle;
    private Int2ObjectOpenHashMap<ItemDefinitionHandle> contentID2ContentPieceHandle;

    // Pieces
    private boolean allPiecesRequested;

    // Reach
    private int maxReachBefore;
    private int maxReachAfter;

    // Base \\

    @Override
    protected void create() {

        // Palette
        this.itemName2ItemIndex = RegistryUtility.createNameIndex();
        this.itemIndex2ItemHandle = RegistryUtility.createPalette();
        this.itemHandles = new ObjectArrayList<>();
        this.blockID2BlockPieceHandle = new Int2ObjectOpenHashMap<>();
        this.contentID2ContentPieceHandle = new Int2ObjectOpenHashMap<>();
        this.blockPieceBranch = create(BlockPieceBranch.class);
        this.paintedMeshBranch = create(PaintedMeshBranch.class);
        create(WornModelBranch.class);
        create(ItemDefinitionLoader.class);
    }

    @Override
    protected void get() {
        this.blockManager = get(BlockManager.class);
        this.contentManager = get(ContentManager.class);
    }

    // Management \\

    int registerItemName(String itemName) {
        return ItemRegistryUtility.toItemID(RegistryUtility.registerID(
                itemName2ItemIndex, itemIndex2ItemHandle, itemName, EngineSetting.REGISTRY_ITEM_ID_COUNT));
    }

    void addItem(ItemDefinitionHandle item) {

        int itemIndex = ItemRegistryUtility.toItemIndex(item.getItemID());

        if (itemIndex2ItemHandle.get(itemIndex) != null)
            throwException("Duplicate item name: '" + item.getItemName()
                    + "' is declared more than once — every item name must be unique");

        itemIndex2ItemHandle.set(itemIndex, item);
        itemHandles.add(item);

        maxReachBefore = Math.max(maxReachBefore, item.getShape().getReachBefore());
        maxReachAfter = Math.max(maxReachAfter, item.getShape().getReachAfter());
    }

    // Block Pieces \\

    public ItemDefinitionHandle getBlockPieceHandle(short blockID) {

        ItemDefinitionHandle blockPiece = blockID2BlockPieceHandle.get(blockID);

        if (blockPiece != null)
            return blockPiece;

        blockPiece = blockPieceBranch.build(blockManager.getBlockHandleFromBlockID(blockID));
        blockID2BlockPieceHandle.put(blockID, blockPiece);
        addItem(blockPiece);

        return blockPiece;
    }

    // A piece's name names its block — false when that block is unknown or breaks into no pieces
    private boolean requestBlockPiece(String itemName) {

        String blockName = ItemRegistryUtility.toBlockName(itemName);

        if (!blockManager.hasBlock(blockName))
            return false;

        BlockHandle blockHandle = blockManager.getBlockHandleFromBlockName(blockName);

        if (!blockHandle.hasPiece())
            return false;

        getBlockPieceHandle(blockHandle.getBlockID());
        return true;
    }

    // Content Pieces \\

    public ItemDefinitionHandle getContentPieceHandle(short contentID) {

        ItemDefinitionHandle contentPiece = contentID2ContentPieceHandle.get(contentID);

        if (contentPiece != null)
            return contentPiece;

        contentPiece = blockPieceBranch.buildContentPiece(contentManager.getContentHandleFromContentID(contentID));
        contentID2ContentPieceHandle.put(contentID, contentPiece);
        addItem(contentPiece);

        return contentPiece;
    }

    // A piece's name names its content — false when that content is unknown or breaks into no pieces
    private boolean requestContentPiece(String itemName) {

        String contentName = ItemRegistryUtility.toContentName(itemName);

        if (!contentManager.hasContent(contentName))
            return false;

        ContentHandle contentHandle = contentManager.getContentHandleFromContentName(contentName);

        if (!contentHandle.hasPiece())
            return false;

        getContentPieceHandle(contentHandle.getContentID());
        return true;
    }

    // Every Piece \\

    // Main thread — every block and content piece built now, so threads that stand pieces only ever read them
    public void prepareBlockPieces() {
        requestAllPieces();
    }

    // Builds the piece of every block and content that breaks into one, the first time every item is needed
    private void requestAllPieces() {

        if (allPiecesRequested)
            return;

        for (int blockID = RegistryUtility.RESERVED_ID + 1; blockID < blockManager.getBlockIDCount(); blockID++)
            if (blockManager.getBlockHandleFromBlockID(blockID).hasPiece())
                getBlockPieceHandle((short) blockID);

        for (int contentID = RegistryUtility.RESERVED_ID + 1;
                contentID < contentManager.getContentIDCount();
                contentID++)
            if (contentManager.getContentHandleFromContentID(contentID).hasPiece())
                getContentPieceHandle((short) contentID);

        this.allPiecesRequested = true;
    }

    // Accessible \\

    private boolean isItemRegistered(String itemName) {
        return RegistryUtility.getHandle(itemName2ItemIndex, itemIndex2ItemHandle, itemName) != null;
    }

    public boolean hasItem(String itemName) {

        if (!isItemRegistered(itemName) && ItemRegistryUtility.isBlockPieceName(itemName))
            requestBlockPiece(itemName);

        if (!isItemRegistered(itemName) && ItemRegistryUtility.isContentPieceName(itemName))
            requestContentPiece(itemName);

        return isItemRegistered(itemName);
    }

    public int getItemIDFromItemName(String itemName) {

        if (!isItemRegistered(itemName))
            request(itemName);

        if (!isItemRegistered(itemName))
            throwException("Item name not found after request: " + itemName);

        return ItemRegistryUtility.toItemID(itemName2ItemIndex.getInt(itemName));
    }

    public ItemDefinitionHandle getItemHandleFromItemID(int itemID) {

        ItemDefinitionHandle item = RegistryUtility.getHandle(
                itemIndex2ItemHandle, ItemRegistryUtility.toItemIndex(itemID));

        if (item == null)
            throwException("Item ID not found: " + itemID);

        return item;
    }

    public ItemDefinitionHandle getItemHandleFromItemName(String itemName) {
        return getItemHandleFromItemID(getItemIDFromItemName(itemName));
    }

    public ItemDefinitionHandle findItemHandle(String query) {

        requestAllPieces();

        ItemDefinitionHandle match = null;

        for (int i = 0; i < itemHandles.size(); i++) {

            ItemDefinitionHandle item = itemHandles.get(i);

            if (item.getItemName().equalsIgnoreCase(query))
                return item;

            if (!item.getLocalName().equalsIgnoreCase(query) && !item.getDisplayName().equalsIgnoreCase(query))
                continue;

            if (match != null && match != item)
                return null;

            match = item;
        }

        return match;
    }

    // Every item a container can hold, every block and content piece included
    public ObjectArrayList<ItemDefinitionHandle> getItemHandles() {

        requestAllPieces();

        return itemHandles;
    }

    // The most blocks before its corner's block any registered item reaches on an axis
    public int getMaxReachBefore() {
        return maxReachBefore;
    }

    // The most blocks after its corner's block any registered item reaches on an axis
    public int getMaxReachAfter() {
        return maxReachAfter;
    }

    public void request(String itemName) {

        if (ItemRegistryUtility.isBlockPieceName(itemName)) {

            if (!requestBlockPiece(itemName))
                throwException("Block piece '" + itemName + "' names no breakable block.");

            return;
        }

        if (ItemRegistryUtility.isContentPieceName(itemName)) {

            if (!requestContentPiece(itemName))
                throwException("Content piece '" + itemName + "' names no content that breaks into pieces.");

            return;
        }

        ((ItemDefinitionLoader) internalLoader).request(itemName);
    }
}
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
     * content that breaks into one, once (preparePieces()), so anything a
     * container can hold is in the palette to be given. The farthest any registered item's
     * shape reaches past the block its corner lies in, before it and after
     * it, tells world queries how far around a block to look for items.
     */

    // Internal
    private BlockManager blockManager;
    private ContentManager contentManager;
    private BlockPieceBranch blockPieceBranch;

    // Palette
    private Object2IntOpenHashMap<String> itemName2ItemIndex;
    private ObjectArrayList<ItemDefinitionHandle> itemIndex2ItemHandle;
    private ObjectArrayList<ItemDefinitionHandle> itemHandles;
    private Int2ObjectOpenHashMap<ItemDefinitionHandle> blockID2BlockPieceHandle;
    private Int2ObjectOpenHashMap<ItemDefinitionHandle> contentID2ContentPieceHandle;

    // Pieces
    private int preparedBlockCount;
    private int preparedContentCount;

    // Reach
    private int maxReachBefore;
    private int maxReachAfter;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.itemName2ItemIndex = RegistryUtility.createNameIndex();
        this.itemIndex2ItemHandle = RegistryUtility.createPalette();
        this.itemHandles = new ObjectArrayList<>();
        this.blockID2BlockPieceHandle = new Int2ObjectOpenHashMap<>();
        this.contentID2ContentPieceHandle = new Int2ObjectOpenHashMap<>();
        this.blockPieceBranch = create(BlockPieceBranch.class);

        // Pieces
        this.preparedBlockCount = EngineSetting.REGISTRY_RESERVED_ID + 1;
        this.preparedContentCount = EngineSetting.REGISTRY_RESERVED_ID + 1;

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

    void addItem(ItemDefinitionHandle itemDefinitionHandle) {

        int itemIndex = ItemRegistryUtility.toItemIndex(itemDefinitionHandle.getItemID());

        if (itemIndex2ItemHandle.get(itemIndex) != null)
            throwException("Duplicate item name: '" + itemDefinitionHandle.getItemName()
                    + "' is declared more than once — every item name must be unique");

        itemIndex2ItemHandle.set(itemIndex, itemDefinitionHandle);
        itemHandles.add(itemDefinitionHandle);

        maxReachBefore = Math.max(maxReachBefore, itemDefinitionHandle.getShape().getReachBefore());
        maxReachAfter = Math.max(maxReachAfter, itemDefinitionHandle.getShape().getReachAfter());
    }

    // Block Pieces \\

    public ItemDefinitionHandle getBlockPieceHandle(short blockID) {

        ItemDefinitionHandle itemDefinitionHandle = blockID2BlockPieceHandle.get(blockID);

        if (itemDefinitionHandle != null)
            return itemDefinitionHandle;

        itemDefinitionHandle = blockPieceBranch.build(blockManager.getBlockHandleFromBlockID(blockID));
        blockID2BlockPieceHandle.put(blockID, itemDefinitionHandle);
        addItem(itemDefinitionHandle);

        return itemDefinitionHandle;
    }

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

        ItemDefinitionHandle itemDefinitionHandle = contentID2ContentPieceHandle.get(contentID);

        if (itemDefinitionHandle != null)
            return itemDefinitionHandle;

        itemDefinitionHandle =
                blockPieceBranch.buildContentPiece(contentManager.getContentHandleFromContentID(contentID));
        contentID2ContentPieceHandle.put(contentID, itemDefinitionHandle);
        addItem(itemDefinitionHandle);

        return itemDefinitionHandle;
    }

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

    public void preparePieces() {

        for (; preparedBlockCount < blockManager.getBlockIDCount(); preparedBlockCount++)
            if (blockManager.getBlockHandleFromBlockID(preparedBlockCount).hasPiece())
                getBlockPieceHandle((short) preparedBlockCount);

        for (; preparedContentCount < contentManager.getContentIDCount(); preparedContentCount++)
            if (contentManager.getContentHandleFromContentID(preparedContentCount).hasPiece())
                getContentPieceHandle((short) preparedContentCount);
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

        ItemDefinitionHandle itemDefinitionHandle = RegistryUtility.getHandle(
                itemIndex2ItemHandle, ItemRegistryUtility.toItemIndex(itemID));

        if (itemDefinitionHandle == null)
            throwException("Item ID not found: " + itemID);

        return itemDefinitionHandle;
    }

    public ItemDefinitionHandle getItemHandleFromItemName(String itemName) {
        return getItemHandleFromItemID(getItemIDFromItemName(itemName));
    }

    public ItemDefinitionHandle findItemHandle(String query) {

        preparePieces();

        ItemDefinitionHandle matchItemDefinitionHandle = null;

        for (int i = 0; i < itemHandles.size(); i++) {

            ItemDefinitionHandle itemDefinitionHandle = itemHandles.get(i);

            if (itemDefinitionHandle.getItemName().equalsIgnoreCase(query))
                return itemDefinitionHandle;

            if (!itemDefinitionHandle.getLocalName().equalsIgnoreCase(query)
                    && !itemDefinitionHandle.getDisplayName().equalsIgnoreCase(query))
                continue;

            if (matchItemDefinitionHandle != null && matchItemDefinitionHandle != itemDefinitionHandle)
                return null;

            matchItemDefinitionHandle = itemDefinitionHandle;
        }

        return matchItemDefinitionHandle;
    }

    public ObjectArrayList<ItemDefinitionHandle> getItemHandles() {

        preparePieces();

        return itemHandles;
    }

    public int getMaxReachBefore() {
        return maxReachBefore;
    }

    public int getMaxReachAfter() {
        return maxReachAfter;
    }

    public void request(String itemName) {

        if (ItemRegistryUtility.isBlockPieceName(itemName)) {

            String blockName = ItemRegistryUtility.toBlockName(itemName);

            if (!blockManager.hasBlock(blockName))
                blockManager.request(blockName);

            if (!requestBlockPiece(itemName))
                throwException("Block piece '" + itemName + "' names no breakable block.");

            return;
        }

        if (ItemRegistryUtility.isContentPieceName(itemName)) {

            String contentName = ItemRegistryUtility.toContentName(itemName);

            if (!contentManager.hasContent(contentName))
                contentManager.request(contentName);

            if (!requestContentPiece(itemName))
                throwException("Content piece '" + itemName + "' names no content that breaks into pieces.");

            return;
        }

        ((ItemDefinitionLoader) internalLoader).request(itemName);
    }
}
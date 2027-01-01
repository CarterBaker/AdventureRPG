package application.bootstrap.itempipeline.itemdefinitionmanager;

import application.bootstrap.bookpipeline.BookSetting;
import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.contentpipeline.ContentSetting;
import application.bootstrap.contentpipeline.content.ContentHandle;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelModelStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelPartStruct;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itemcategorymanager.ItemCategoryManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionData;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemStation;
import application.bootstrap.itempipeline.util.ItemRegistryUtility;
import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.universepipeline.substancemanager.SubstanceManager;
import application.bootstrap.worldpipeline.block.BlockHandle;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class BlockPieceBranch extends BranchPackage {

    /*
     * Builds the block piece of a breakable block: the small item a broken sub-block becomes, a cube BLOCK_PIECE_SIZE
     * sub-voxels wide drawn with the block's item texture, stacking up to BLOCK_PIECE_STACK_SIZE. It is made of what
     * the block is and weighs by how dense that is. A piece only ever lives in a container; in the world it is a
     * sub-block again. A content piece — the ore, rock or root a whole block hands out in place of its own pieces — is
     * built the same way from the content's item texture, only a fist-sized lump of it, and builds nothing back. Every
     * model is generated here and registered as a mesh under the piece's own item name.
     */

    // Internal
    private ItemDefinitionManager itemDefinitionManager;
    private SubVoxelManager subVoxelManager;
    private MaterialManager materialManager;
    private ItemCategoryManager itemCategoryManager;
    private SubstanceManager substanceManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.subVoxelManager = get(SubVoxelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.itemCategoryManager = get(ItemCategoryManager.class);
        this.substanceManager = get(SubstanceManager.class);
    }

    // Build \\

    ItemDefinitionHandle build(BlockHandle blockHandle) {

        if (!blockHandle.hasPiece())
            return throwException("Block '" + blockHandle.getBlockName()
                    + "' has no block piece — only breakable solid blocks with an item texture break into pieces.");

        return buildPiece(
                ItemRegistryUtility.toBlockPieceName(blockHandle.getBlockName()),
                blockHandle.getLocalName(),
                blockHandle.getItemTextureName(),
                ItemSetting.BLOCK_PIECE_DESCRIPTION,
                blockHandle.getMakeup(),
                ItemSetting.BLOCK_PIECE_VOLUME_LITERS,
                blockHandle.getBlockID());
    }

    ItemDefinitionHandle buildContentPiece(ContentHandle contentHandle) {

        if (!contentHandle.hasPiece())
            return throwException("Content '" + contentHandle.getContentName()
                    + "' has no content piece — only a content with an item texture breaks into pieces.");

        return buildPiece(
                ItemRegistryUtility.toContentPieceName(contentHandle.getContentName()),
                contentHandle.getDisplayName(),
                contentHandle.getItemTextureName(),
                ContentSetting.CONTENT_PIECE_DESCRIPTION,
                contentHandle.getMakeup(),
                ItemSetting.CONTENT_PIECE_VOLUME_LITERS,
                ItemSetting.BLOCK_PIECE_NONE);
    }

    private ItemDefinitionHandle buildPiece(
            String itemName,
            String localName,
            String itemTextureName,
            String description,
            ValueMapStruct makeupValueMapStruct,
            float volumeLiters,
            short blockID) {

        SubVoxelModelStruct subVoxelModelStruct = buildModel(itemTextureName);
        MeshHandle meshHandle = subVoxelManager.createMeshHandle(itemName, subVoxelModelStruct);
        int materialID = materialManager.getMaterialIDFromMaterialName(ItemSetting.DEFAULT_ITEM_MATERIAL);

        ItemDefinitionData itemDefinitionData = new ItemDefinitionData(
                itemName,
                localName,
                itemDefinitionManager.registerItemName(itemName),
                localName,
                description,
                itemCategoryManager.getItemCategoryIDFromItemCategoryName(ItemSetting.ITEM_CATEGORY_MATERIAL),
                volumeLiters * substanceManager.resolveDensity(makeupValueMapStruct),
                makeupValueMapStruct,
                true,
                ItemSetting.ITEM_SHATTERS_NONE,
                null,
                new ObjectArrayList<>(),
                ValueMapStruct.EMPTY,
                new ItemShapeStruct(subVoxelModelStruct),
                null,
                meshHandle,
                null,
                null,
                null,
                materialID,
                ItemSetting.TOOL_NONE,
                ItemSetting.DEFAULT_TOOL_TIER,
                CombatSetting.WEAPON_NONE,
                MusicSetting.INSTRUMENT_NONE,
                ProgressionSetting.SKILL_NONE,
                ItemSetting.BLOCK_PIECE_STACK_SIZE,
                blockID,
                new ObjectArrayList<>(),
                ItemSetting.ITEM_PICK_UP_AS_SELF,
                ItemSetting.ITEM_PLANTS_NONE,
                ItemSetting.ITEM_SOWS_NONE,
                ItemSetting.ITEM_NURTURES_NONE,
                null,
                ItemSetting.ITEM_LEAVES_NONE,
                ItemSetting.ITEM_SCOOPS_NONE,
                ItemSetting.ITEM_SCOOPED_NONE,
                ItemStation.NONE,
                ItemSetting.BLOCK_PIECE_VALUE,
                ItemSetting.ITEM_COIN_NONE,
                new ObjectArrayList<>(),
                false,
                null,
                ItemSetting.ITEM_CLAIM_NONE,
                ItemSetting.ITEM_TEACHES_NONE,
                ItemSetting.ITEM_CONCEALS_NONE,
                BookSetting.BOOK_NONE,
                false,
                null);

        ItemDefinitionHandle itemDefinitionHandle = create(ItemDefinitionHandle.class);

        itemDefinitionHandle.constructor(itemDefinitionData);

        return itemDefinitionHandle;
    }

    // Model \\

    private SubVoxelModelStruct buildModel(String textureName) {

        SubVoxelModelStruct subVoxelModelStruct = new SubVoxelModelStruct();
        int partIndex = subVoxelModelStruct.addPart(new SubVoxelPartStruct(ItemSetting.BLOCK_PIECE_PART_NAME,
                textureName));
        int size = ItemSetting.BLOCK_PIECE_SIZE;

        for (int z = 0; z < size; z++)
            for (int y = 0; y < size; y++)
                for (int x = 0; x < size; x++)
                    subVoxelModelStruct.setCell(x, y, z, partIndex);

        return subVoxelModelStruct;
    }
}

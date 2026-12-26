package application.bootstrap.itempipeline.util;

import application.bootstrap.contentpipeline.ContentSetting;
import application.bootstrap.itempipeline.ItemSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class ItemRegistryUtility extends EngineUtility {

    /*
     * Builds item names and IDs. ItemDefinitionManager assigns every item a
     * sequential index in registration order; an ID holds that index in its
     * upper 16 bits, and the lower 16 bits are zero and reserved for
     * enchantment values. A block piece is named after its block, and a
     * content piece after its content, each behind a reserved prefix no item
     * file can produce, so its name alone says which block or content it
     * came from.
     */

    // Naming \\

    public static String toItemName(String definitionName, String localName) {
        return definitionName + ItemSetting.ITEM_REGISTRY_PATH_SEPARATOR + localName;
    }

    public static String toDefinitionName(String itemName) {
        return itemName.substring(0, Math.max(itemName.lastIndexOf('/'), 0));
    }

    public static String toDisplayName(String localName) {

        String spaced = String.join(
                ItemSetting.ITEM_NAME_WORD_SEPARATOR,
                localName.split(ItemSetting.ITEM_NAME_WORD_BOUNDARY_PATTERN));

        return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }

    public static String toBlockPieceName(String blockName) {
        return ItemSetting.BLOCK_PIECE_NAME_PREFIX + blockName;
    }

    public static boolean isBlockPieceName(String itemName) {
        return itemName.startsWith(ItemSetting.BLOCK_PIECE_NAME_PREFIX);
    }

    public static String toBlockName(String blockPieceName) {
        return blockPieceName.substring(ItemSetting.BLOCK_PIECE_NAME_PREFIX.length());
    }

    public static String toContentPieceName(String contentName) {
        return ContentSetting.CONTENT_PIECE_NAME_PREFIX + contentName;
    }

    public static boolean isContentPieceName(String itemName) {
        return itemName.startsWith(ContentSetting.CONTENT_PIECE_NAME_PREFIX);
    }

    public static String toContentName(String contentPieceName) {
        return contentPieceName.substring(ContentSetting.CONTENT_PIECE_NAME_PREFIX.length());
    }

    // IDs \\

    public static int toItemID(int itemIndex) {
        return itemIndex << EngineSetting.REGISTRY_ITEM_ID_SHIFT;
    }

    public static int toItemIndex(int itemID) {
        return itemID >>> EngineSetting.REGISTRY_ITEM_ID_SHIFT;
    }
}

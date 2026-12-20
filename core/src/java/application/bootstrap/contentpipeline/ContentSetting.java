package application.bootstrap.contentpipeline;

public class ContentSetting {

    /*
     * Every constant the content pipeline owns: content keys, defaults and pieces.
     */

    // Content Builder
    public static final String CONTENT_KEY_DISPLAY_NAME = "display_name";
    public static final String CONTENT_KEY_TEXTURE = "texture";
    public static final String CONTENT_KEY_BREAK_TIER = "break_tier";
    public static final String CONTENT_KEY_DURABILITY = "durability";
    public static final String CONTENT_KEY_ITEM_TEXTURE = "item_texture";
    public static final String CONTENT_KEY_HOSTS = "hosts";
    public static final String CONTENT_KEY_MAX_AMOUNT = "max_amount";

    // Contents
    public static final int CONTENT_ID_BITS = 8;
    public static final int CONTENT_ID_COUNT = 1 << CONTENT_ID_BITS;
    public static final int CONTENT_AMOUNT_BITS = 3;
    public static final int CONTENT_AMOUNT_MAX = (1 << CONTENT_AMOUNT_BITS) - 1;
    public static final int CONTENT_WORD_MASK = (1 << (CONTENT_ID_BITS + CONTENT_AMOUNT_BITS)) - 1;
    public static final short CONTENT_NONE = 0;
    public static final String CONTENT_DATA_UBO = "ContentData";
    public static final String UNIFORM_CONTENT_REVEAL = "u_contentReveal";
    public static final String UNIFORM_CONTENT_REVEAL_SHARES = "u_contentRevealShares";
    public static final String UNIFORM_CONTENT_TILES = "u_contentTiles";

    // Content Defaults
    public static final int DEFAULT_CONTENT_BREAK_TIER = 0;
    public static final int DEFAULT_CONTENT_DURABILITY = 0;
    public static final int DEFAULT_CONTENT_MAX_AMOUNT = CONTENT_AMOUNT_MAX;
    public static final String CONTENT_ITEM_TEXTURE_NONE = "";

    // Content Pieces
    public static final String CONTENT_PIECE_DESCRIPTION = "Broken out of the rock that held it.";
    public static final String CONTENT_PIECE_NAME_PREFIX = "content:";
}

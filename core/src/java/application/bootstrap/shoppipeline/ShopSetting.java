package application.bootstrap.shoppipeline;

import engine.root.EngineSetting;

public class ShopSetting {

    /*
     * Every constant the shop pipeline owns: the keys of shop files, how a price and an offer are worked out, how far a
     * keeper is haggled, and the salts a shop's stock and till are drawn with.
     */

    // Shop
    public static final String SHOP_NAME_NONE = "";
    public static final short SHOP_NONE = EngineSetting.REGISTRY_RESERVED_ID;

    // Shop Instance
    public static final float SHOP_LOOK_SECONDS = 15f;

    // Shop Builder
    public static final String SHOP_KEY_DISPLAY_NAME = "display_name";
    public static final String SHOP_KEY_STOCK = "stock";
    public static final String SHOP_KEY_ITEM = "item";
    public static final String SHOP_KEY_FURNISHING = "furnishing";
    public static final String SHOP_KEY_COUNT_MIN = "count_min";
    public static final String SHOP_KEY_COUNT_MAX = "count_max";
    public static final String SHOP_KEY_CHANCE = "chance";
    public static final String SHOP_KEY_STACK = "stack";
    public static final String SHOP_KEY_DAYS = "days";
    public static final String SHOP_KEY_BUYS = "buys";
    public static final String SHOP_KEY_MARK_UP = "mark_up";
    public static final String SHOP_KEY_BUY_SHARE = "buy_share";
    public static final String SHOP_KEY_DISCREET = "discreet";
    public static final String SHOP_KEY_TILL_MIN = "till_min";
    public static final String SHOP_KEY_TILL_MAX = "till_max";
    public static final String SHOP_KEY_TILL_DAYS = "till_days";
    public static final String SHOP_KEY_OPENS = "opens";
    public static final String SHOP_KEY_CLOSES = "closes";
    public static final String SHOP_KEY_PRICE = "price";
    public static final String SHOP_KEY_LEVEL_MIN = "level_min";
    public static final String SHOP_KEY_LEVEL_MAX = "level_max";
    public static final String SHOP_KEY_TIER_BIAS = "tier_bias";
    public static final int SHOP_DEFAULT_COUNT = 1;
    public static final int SHOP_DEFAULT_STACK = 1;
    public static final float SHOP_DEFAULT_CHANCE = 1f;
    public static final float SHOP_DEFAULT_DAYS = 7f;
    public static final float SHOP_DEFAULT_MARK_UP = 1.4f;
    public static final float SHOP_DEFAULT_BUY_SHARE = 0.4f;
    public static final float SHOP_DEFAULT_OPENS = 0f;
    public static final float SHOP_DEFAULT_CLOSES = 24f;

    // Shop Stock Branch
    public static final long SHOP_PHASE_SALT = 0x3C6EF372FE94F82BL;
    public static final long SHOP_STOCK_SALT = 0x510E527FADE682D1L;
    public static final long SHOP_GOOD_SALT = 0x428A2F98D728AE22L;
    public static final long SHOP_CHANCE_SALT = 0x9B05688C2B3E6C1FL;
    public static final long SHOP_LEVEL_SALT = 0x5BE0CD19137E2179L;
    public static final float SHOP_PLENTY_BASE = 0.5f;
    public static final long SHOP_TILL_SALT = 0xCBBB9D5DC1059ED8L;

    // Shop Display Branch
    public static final int SHOP_SURFACE_BOX_STRIDE = EngineSetting.AXIS_COUNT + EngineSetting.AXIS_COUNT;
    public static final int SHOP_DISPLAY_GAP_SUB_VOXELS = 1;
    public static final float SHOP_DISPLAY_LEAN_RATIO = 3f;
    public static final float SHOP_PEDDLER_REACH_BLOCKS = 6f;

    // Shop Price Branch
    public static final String SHOP_TRADE = "commerce";
    public static final float SHOP_LEVEL_WORTH = 0.12f;
    public static final float SHOP_WORN_WORTH = 0.2f;
    public static final float SHOP_NEED_DAYS = 24f;
    public static final float SHOP_NEED_SPREAD = 0.3f;
    public static final long SHOP_NEED_SALT = 0x629A292A367CD507L;
    public static final float SHOP_REGARD_SHARE = 0.15f;
    public static final float SHOP_TRADE_SHARE = 0.15f;
    public static final float SHOP_PROSPERITY_MEAN = 0.5f;
    public static final float SHOP_PROSPERITY_PRICE_SHARE = 0.3f;
    public static final int SHOP_PRICE_MIN = 1;

    // Shop Purse Branch
    public static final String SHOP_MONEY_NONE = "nothing";
    public static final char SHOP_MONEY_SEPARATOR = ' ';
    public static final int SHOP_NUMBER_NONE = -1;
    public static final char SHOP_NUMBER_ZERO = '0';
    public static final int SHOP_NUMBER_BASE = 10;
    public static final int SHOP_NUMBER_SCALE = 100;
    public static final int SHOP_NUMBER_MAX = 1000000;

    // Shop Deal Branch
    public static final float SHOP_OWNER_PRICE_SHARE = 0.5f;
    public static final float SHOP_HAGGLE_MIN = 0.05f;
    public static final float SHOP_HAGGLE_SPAN = 0.2f;
    public static final float SHOP_HAGGLE_TRADE_SHARE = 0.15f;
    public static final float SHOP_HAGGLE_STEP = 0.5f;
    public static final long SHOP_HAGGLE_SALT = 0x9159015A3070DD17L;
    public static final String SHOP_HAGGLE_TRADE = "diplomacy";
    public static final float SHOP_WAIT_SECONDS = 25f;
}

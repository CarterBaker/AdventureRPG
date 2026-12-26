package application.bootstrap.contentpipeline.contentmanager;

import java.io.File;

import application.bootstrap.contentpipeline.ContentSetting;
import application.bootstrap.contentpipeline.content.ContentData;
import application.bootstrap.contentpipeline.content.ContentHandle;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import application.bootstrap.shaderpipeline.texture.TextureHandle;
import application.bootstrap.shaderpipeline.texture.TextureRevealStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.universepipeline.substancemanager.SubstanceManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.shorts.ShortIterator;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;

class ContentBuilder extends BuilderPackage {

    /*
     * Parses content ARPG into ContentData wrapped in a ContentHandle, under
     * the ID ContentManager assigns its name. Every host must be a whole
     * breakable FULL-geometry block, and the overlay tile must live in the
     * same texture array as every face of each host, since the surface
     * shader reads both from the one array it draws the host with, and must
     * show at least one texel. The break tier and durability are never
     * negative, and the most a cell holds runs from one to the amount's
     * bits. One that hands out pieces must say what it is made of. Bootstrap
     * only.
     */

    // Internal
    private ContentManager contentManager;
    private BlockManager blockManager;
    private TextureManager textureManager;
    private SubstanceManager substanceManager;

    // Internal \\

    @Override
    protected void get() {

        this.contentManager = get(ContentManager.class);
        this.blockManager = get(BlockManager.class);
        this.textureManager = get(TextureManager.class);
        this.substanceManager = get(SubstanceManager.class);
    }

    // Build \\

    ContentHandle build(File file, String contentName) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        short contentID = contentManager.registerContentName(contentName);

        String displayName = ArpgUtility.getString(arpg, ContentSetting.CONTENT_KEY_DISPLAY_NAME, contentName);

        // Hosts
        ShortOpenHashSet hostBlockIDs = parseHosts(arpg, contentName);

        // Rendering
        TextureHandle textureHandle = textureManager.getTextureHandleFromTextureName(
                ArpgUtility.validateString(arpg, ContentSetting.CONTENT_KEY_TEXTURE));

        validateHostTextures(hostBlockIDs, contentName);

        TextureRevealStruct textureRevealStruct = validateReveal(textureHandle, contentName);

        // Breaking
        int breakTier = parseNonNegative(arpg, ContentSetting.CONTENT_KEY_BREAK_TIER,
                ContentSetting.DEFAULT_CONTENT_BREAK_TIER, contentName);
        int durability = parseNonNegative(arpg, ContentSetting.CONTENT_KEY_DURABILITY,
                ContentSetting.DEFAULT_CONTENT_DURABILITY, contentName);

        // Amount
        int maxAmount = parseMaxAmount(arpg, contentName);

        // Pieces
        String itemTextureName = ArpgUtility.getString(
                arpg, ContentSetting.CONTENT_KEY_ITEM_TEXTURE, ContentSetting.CONTENT_ITEM_TEXTURE_NONE);

        validateItemTexture(itemTextureName);

        ContentData contentData = new ContentData(
                contentName,
                contentID,
                displayName,
                RegistryUtility.createIDMask(hostBlockIDs),
                textureHandle.getTileID(),
                textureRevealStruct,
                breakTier,
                durability,
                maxAmount,
                itemTextureName,
                parseMakeup(arpg, itemTextureName, contentName));

        ContentHandle contentHandle = create(ContentHandle.class);

        contentHandle.constructor(contentData);

        return contentHandle;
    }

    // Hosts \\

    private ShortOpenHashSet parseHosts(ArpgObjectStruct arpg, String contentName) {

        ArpgArrayStruct hostArray = ArpgUtility.validateArray(arpg, ContentSetting.CONTENT_KEY_HOSTS);

        if (hostArray.size() == 0)
            throwException("Content \"" + contentName
                    + "\" names no \"hosts\" — it must be held by at least one block.");

        ShortOpenHashSet hostBlockIDs = new ShortOpenHashSet(hostArray.size());

        for (int i = 0; i < hostArray.size(); i++) {

            String blockName = hostArray.get(i).getAsString();
            BlockHandle blockHandle = blockManager.getBlockHandleFromBlockName(blockName);

            if (blockHandle.getGeometry() != DynamicGeometryType.FULL)
                throwException("Content \"" + contentName + "\" names host \"" + blockName
                        + "\", which is not a FULL-geometry block — contents are held only by whole cubes.");

            if (blockHandle.isUnbreakable())
                throwException("Content \"" + contentName + "\" names host \"" + blockName
                        + "\", which cannot be broken — a content must be reachable by mining its host.");

            if (!hostBlockIDs.add(blockHandle.getBlockID()))
                throwException("Content \"" + contentName + "\" names host \"" + blockName + "\" more than once.");
        }

        return hostBlockIDs;
    }

    // Rendering \\

    private void validateHostTextures(
            ShortOpenHashSet hostBlockIDs,
            String contentName) {

        ShortIterator iterator = hostBlockIDs.iterator();

        while (iterator.hasNext()) {

            BlockHandle blockHandle = blockManager.getBlockHandleFromBlockID(iterator.nextShort());

            for (Direction3Vector face : Direction3Vector.VALUES) {

                int hostTileID = blockHandle.getTextureForFace(face);

                if (hostTileID == WorldSetting.BLOCK_TEXTURE_UNDEFINED)
                    throwException("Content \"" + contentName + "\" names host \"" + blockHandle.getBlockName()
                            + "\", which draws no texture to lay its overlay over.");
            }
        }
    }

    private TextureRevealStruct validateReveal(TextureHandle textureHandle, String contentName) {

        TextureRevealStruct textureRevealStruct = textureHandle.getReveal();

        if (textureRevealStruct == null)
            throwException("Content \"" + contentName + "\" texture \"" + textureHandle.getTileName()
                    + "\" carries no reveal — a content's tile must come from an image texture array.");

        if (textureRevealStruct.getLevelShare(WorldSetting.COVERAGE_LEVEL_MAX) <= 0f)
            throwException("Content \"" + contentName + "\" texture \"" + textureHandle.getTileName()
                    + "\" is transparent throughout — an overlay must show at least one texel.");

        return textureRevealStruct;
    }

    // Breaking \\

    private int parseNonNegative(ArpgObjectStruct arpg, String key, int fallback, String contentName) {

        int value = ArpgUtility.getInt(arpg, key, fallback);

        if (value < 0)
            throwException("Content \"" + contentName + "\" has \"" + key + "\" " + value
                    + " — it cannot be negative.");

        return value;
    }

    // Amount \\

    private int parseMaxAmount(ArpgObjectStruct arpg, String contentName) {

        int maxAmount = ArpgUtility.getInt(arpg, ContentSetting.CONTENT_KEY_MAX_AMOUNT,
                ContentSetting.DEFAULT_CONTENT_MAX_AMOUNT);

        if (maxAmount < 1 || maxAmount > ContentSetting.CONTENT_AMOUNT_MAX)
            throwException("Content \"" + contentName + "\" has \"max_amount\" " + maxAmount
                    + " — a cell holds from 1 to " + ContentSetting.CONTENT_AMOUNT_MAX + ".");

        return maxAmount;
    }

    // Pieces \\

    private void validateItemTexture(String itemTextureName) {
        if (!itemTextureName.equals(ContentSetting.CONTENT_ITEM_TEXTURE_NONE))
            textureManager.getTileIDFromTextureName(itemTextureName);
    }

    private ValueMapStruct parseMakeup(ArpgObjectStruct arpg, String itemTextureName, String contentName) {
        return itemTextureName.equals(ContentSetting.CONTENT_ITEM_TEXTURE_NONE)
                ? ValueMapStruct.EMPTY
                : substanceManager.parseMakeup(arpg, "Content \"" + contentName + "\" makeup");
    }
}

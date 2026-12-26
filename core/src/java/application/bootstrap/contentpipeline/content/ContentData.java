package application.bootstrap.contentpipeline.content;

import application.bootstrap.contentpipeline.ContentSetting;
import application.bootstrap.contentpipeline.util.ContentUtility;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import application.bootstrap.shaderpipeline.texture.TextureRevealStruct;
import engine.root.DataPackage;
import engine.util.registry.RegistryUtility;

public class ContentData extends DataPackage {

    /*
     * Immutable content definition: an ore, rock or root held inside the
     * whole blocks it names as hosts, never a block itself. Its overlay tile
     * is laid over every face of a host that holds it, the texels it leaves
     * transparent showing the block beneath, and its reveal is the share of
     * the tile it shows and the color it shows in, which distant faces and
     * maps stand in for it with. A cell holding it needs a tool of at least
     * its break tier and takes its durability in extra strikes. A cell holds
     * from one to the content's most, which its share of the tile shows by,
     * and when the cell's block breaks whole to the right tool a content with
     * an item texture hands out one piece for each it held beside the block's
     * own, made of the substances the content names.
     */

    // Identity
    private final String contentName;
    private final short contentID;
    private final String displayName;

    // Hosts
    private final long[] hostBlockMask;

    // Rendering
    private final int tileID;
    private final TextureRevealStruct textureRevealStruct;

    // Breaking
    private final int breakTier;
    private final int durability;

    // Amount
    private final int maxAmount;

    // Pieces
    private final String itemTextureName;
    private final ValueMapStruct makeupValueMapStruct;

    // Constructor \\

    public ContentData(
            String contentName,
            short contentID,
            String displayName,
            long[] hostBlockMask,
            int tileID,
            TextureRevealStruct textureRevealStruct,
            int breakTier,
            int durability,
            int maxAmount,
            String itemTextureName,
            ValueMapStruct makeupValueMapStruct) {

        // Identity
        this.contentName = contentName;
        this.contentID = contentID;
        this.displayName = displayName;

        // Hosts
        this.hostBlockMask = hostBlockMask;

        // Rendering
        this.tileID = tileID;
        this.textureRevealStruct = textureRevealStruct;

        // Breaking
        this.breakTier = breakTier;
        this.durability = durability;

        // Amount
        this.maxAmount = maxAmount;

        // Pieces
        this.itemTextureName = itemTextureName;
        this.makeupValueMapStruct = makeupValueMapStruct;
    }

    // Accessible \\

    public String getContentName() {
        return contentName;
    }

    public short getContentID() {
        return contentID;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean canHost(short blockID) {
        return RegistryUtility.hasID(hostBlockMask, blockID);
    }

    public int getTileID() {
        return tileID;
    }

    public TextureRevealStruct getReveal() {
        return textureRevealStruct;
    }

    public float getRevealShare(int amount) {
        return textureRevealStruct.getLevelShare(ContentUtility.toRevealLevel(amount, maxAmount));
    }

    public int getBreakTier() {
        return breakTier;
    }

    public int getDurability() {
        return durability;
    }

    public int getMaxAmount() {
        return maxAmount;
    }

    public String getItemTextureName() {
        return itemTextureName;
    }

    public boolean hasPiece() {
        return !itemTextureName.equals(ContentSetting.CONTENT_ITEM_TEXTURE_NONE);
    }

    public ValueMapStruct getMakeup() {
        return makeupValueMapStruct;
    }
}

package application.bootstrap.contentpipeline.contentmanager;

import application.bootstrap.contentpipeline.ContentSetting;
import application.bootstrap.contentpipeline.content.ContentHandle;
import application.bootstrap.contentpipeline.util.ContentUtility;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryManager;
import engine.graphics.color.PackedColorUtility;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ContentManager extends ManagerPackage {

    /*
     * Owns the content palette by name and ID. Contents are the ores, rocks
     * and roots whole blocks hold; a cell's content and its amount live in
     * its subchunk's content palette, never in the block palette, so one
     * block holds any content its hosts allow and no two contents ever share
     * a texture.
     * Every content is loaded in awake(), before any chunk generates, and
     * the table of their overlay tiles is pushed to the surface shader
     * through ContentBufferSystem in the same breath, so the streaming
     * threads only ever read the palette. Content IDs are assigned in
     * registration order and capped at the table's size.
     */

    // Internal
    private ContentBufferSystem contentBufferSystem;
    private DynamicGeometryManager dynamicGeometryManager;

    // Palette
    private Object2IntOpenHashMap<String> contentName2ContentID;
    private ObjectArrayList<ContentHandle> contentID2ContentHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.contentName2ContentID = RegistryUtility.createNameIndex();
        this.contentID2ContentHandle = RegistryUtility.createPalette();

        // Internal
        this.contentBufferSystem = create(ContentBufferSystem.class);

        create(ContentLoader.class);
    }

    @Override
    protected void get() {
        this.dynamicGeometryManager = get(DynamicGeometryManager.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();
        contentBufferSystem.pushContentTable(contentID2ContentHandle);
        dynamicGeometryManager.bindContentManager(this);
    }

    // Management \\

    short registerContentName(String contentName) {
        return (short) RegistryUtility.registerID(
                contentName2ContentID, contentID2ContentHandle, contentName, ContentSetting.CONTENT_ID_COUNT);
    }

    void addContentHandle(ContentHandle contentHandle) {

        short contentID = contentHandle.getContentID();

        if (contentID2ContentHandle.get(contentID) != null)
            throwException("Duplicate content name: '" + contentHandle.getContentName()
                    + "' was registered more than once");

        contentID2ContentHandle.set(contentID, contentHandle);
    }

    // On-Demand \\

    public void request(String contentName) {
        ((ContentLoader) internalLoader).request(contentName);
    }

    // Content \\

    public short resolveContent(String contentName, short hostBlockID, String ownerName) {

        ContentHandle contentHandle = getContentHandleFromContentName(contentName);

        if (!contentHandle.canHost(hostBlockID))
            throwException("\"" + ownerName + "\" sets content \"" + contentName
                    + "\" into a block it does not name among its \"hosts\".");

        return ContentUtility.pack(contentHandle.getContentID(), contentHandle.getMaxAmount());
    }

    public int resolveContentColor(int faceColor, short content) {

        ContentHandle contentHandle = getContentHandleFromContent(content);

        if (contentHandle == null)
            return faceColor;

        return PackedColorUtility.mix(
                faceColor,
                contentHandle.getReveal().getRevealColor(),
                contentHandle.getRevealShare(ContentUtility.getAmount(content)));
    }

    public ContentHandle getContentHandleFromContent(short content) {

        if (!ContentUtility.isContained(content))
            return null;

        return getContentHandleFromContentID(ContentUtility.getContentID(content));
    }

    // Accessible \\

    public boolean hasContent(String contentName) {
        return findContentHandle(contentName) != null;
    }

    public ContentHandle findContentHandle(String contentName) {
        return RegistryUtility.getHandle(contentName2ContentID, contentID2ContentHandle, contentName);
    }

    public ContentHandle getContentHandleFromContentName(String contentName) {

        ContentHandle contentHandle = findContentHandle(contentName);

        if (contentHandle == null) {
            request(contentName);
            contentHandle = findContentHandle(contentName);
        }

        if (contentHandle == null)
            throwException("Content \"" + contentName
                    + "\" was not registered after its on-demand load completed — "
                    + "check for a resource-name/path mismatch in the content directory.");

        return contentHandle;
    }

    public ContentHandle getContentHandleFromContentID(int contentID) {

        ContentHandle contentHandle = RegistryUtility.getHandle(contentID2ContentHandle, contentID);

        if (contentHandle == null)
            throwException("No handle registered for content ID: " + contentID);

        return contentHandle;
    }

    public int getContentIDCount() {
        return contentID2ContentHandle.size();
    }
}

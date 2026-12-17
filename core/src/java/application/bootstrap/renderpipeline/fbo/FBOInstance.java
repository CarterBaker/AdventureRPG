package application.bootstrap.renderpipeline.fbo;

import application.bootstrap.geometrypipeline.mesh.MeshData;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class FBOInstance extends InstancePackage {

    /*
     * Runtime FBO wrapper holding its GL resources directly; bind, unbind and
     * resize route back through FBOManager. Carries the snapshot
     * FBORenderSystem.pushFbo() queued it with — window, layer, sort key,
     * screen order and destination rect, null meaning fullscreen — plus
     * optional blit overrides.
     */

    // Data
    private FBOData fboData;

    // GL Resources
    private IntArrayList framebuffers;
    private IntArrayList textures;
    private IntArrayList depthTextures;

    // Dimensions
    private int width;
    private int height;

    // Blit
    private MeshData blitOverrideMeshData;
    private MaterialInstance blitOverrideMaterialInstance;

    // Push Data
    private WindowInstance pushWindowInstance;
    private int pushLayer;
    private int pushSortKey;
    private int pushScreenOrder;
    private FBODestinationStruct pushFBODestinationStruct;

    // Internal
    private FBOManager fboManager;

    // Constructor \\

    public void constructor(
            FBOData fboData,
            IntArrayList framebuffers,
            IntArrayList textures,
            IntArrayList depthTextures,
            int width,
            int height) {

        this.fboData = fboData;
        this.framebuffers = framebuffers;
        this.textures = textures;
        this.depthTextures = depthTextures;
        this.width = width;
        this.height = height;
    }

    @Override
    protected void get() {
        fboManager = get(FBOManager.class);
    }

    // Framebuffer \\

    public void bind() {
        fboManager.bind(this);
    }

    public void unbind() {
        fboManager.unbind();
    }

    // Resize \\

    public void resize(int width, int height) {
        fboManager.resize(this, width, height);
    }

    public void setSize(int width, int height) {

        this.width = width;
        this.height = height;
    }

    // Blit \\

    public void setBlitOverride(MeshData meshData, MaterialInstance materialInstance) {

        blitOverrideMeshData = meshData;
        blitOverrideMaterialInstance = materialInstance;
    }

    // Push \\

    public void setPushData(
            WindowInstance windowInstance,
            int layer,
            int sortKey,
            int screenOrder,
            FBODestinationStruct fboDestinationStruct) {

        pushWindowInstance = windowInstance;
        pushLayer = layer;
        pushSortKey = sortKey;
        pushScreenOrder = screenOrder;
        pushFBODestinationStruct = fboDestinationStruct;
    }

    // Accessible \\

    public int getTextureId() {
        return textures.isEmpty() ? 0 : textures.getInt(textures.size() - 1);
    }

    public FBOData getFboData() {
        return fboData;
    }

    public IntArrayList getFramebuffers() {
        return framebuffers;
    }

    public IntArrayList getTextures() {
        return textures;
    }

    public int getColorTexture(String attachmentName) {

        int index = fboData.getColorIndex(attachmentName);

        if (index == -1)
            throwException("No color attachment named '" + attachmentName + "' on FBO: " + fboData.getName());

        return textures.getInt(index);
    }

    public int getDepthTexture() {

        if (depthTextures.isEmpty())
            throwException("FBO has no depth attachment: " + fboData.getName());

        return depthTextures.getInt(0);
    }

    public IntArrayList getDepthTextures() {
        return depthTextures;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public MeshData getBlitMeshOverride() {
        return blitOverrideMeshData;
    }

    public MaterialInstance getBlitMaterialOverride() {
        return blitOverrideMaterialInstance;
    }

    public WindowInstance getPushWindow() {
        return pushWindowInstance;
    }

    public int getPushLayer() {
        return pushLayer;
    }

    public int getPushSortKey() {
        return pushSortKey;
    }

    public int getPushScreenOrder() {
        return pushScreenOrder;
    }

    public FBODestinationStruct getPushDestRect() {
        return pushFBODestinationStruct;
    }
}
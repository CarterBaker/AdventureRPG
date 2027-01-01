package application.bootstrap.menupipeline.fontmanager;

import application.bootstrap.geometrypipeline.compositebuffer.CompositeBufferInstance;
import application.bootstrap.geometrypipeline.compositebuffermanager.CompositeBufferManager;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.PageTurnStruct;
import application.bootstrap.menupipeline.font.FontInstance;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.render.MaskStruct;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class FontRenderSystem extends SystemPackage {

    /*
     * Feeds menu text into the shared composite render path. Keeps one composite buffer of glyph instances per window
     * and font, updated by submit() as MenuRenderSystem walks its elements and pushed to RenderManager clipped to the
     * label's mask. A released font's buffers live until the next frame, since text queued earlier in the frame has yet
     * to be drawn from them.
     */

    // Internal
    private RenderManager renderManager;
    private MeshManager meshManager;
    private CompositeBufferManager compositeBufferManager;
    private MeshHandle fontQuadMeshHandle;

    // Font State
    private Int2ObjectOpenHashMap<Object2ObjectOpenHashMap<FontInstance, FontCompositeStruct>> windowID2FontState;

    // Retired
    private ObjectArrayList<CompositeBufferInstance> retiredCompositeBuffers;

    // Internal \\

    @Override
    protected void create() {

        // Font State
        this.windowID2FontState = new Int2ObjectOpenHashMap<>();

        // Retired
        this.retiredCompositeBuffers = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.renderManager = get(RenderManager.class);
        this.meshManager = get(MeshManager.class);
        this.compositeBufferManager = get(CompositeBufferManager.class);
        this.fontQuadMeshHandle = meshManager.getMeshHandleFromMeshName(MenuSetting.FONT_DEFAULT_MESH);
    }

    @Override
    protected void update() {

        for (int i = 0; i < retiredCompositeBuffers.size(); i++)
            compositeBufferManager.dispose(retiredCompositeBuffers.get(i));

        retiredCompositeBuffers.clear();
    }

    // Submit \\

    public void submit(
            FontInstance fontInstance,
            float screenX, float screenY, float scale,
            PageTurnStruct pageTurnStruct,
            MaskStruct maskStruct,
            FBOInstance fBOInstance,
            WindowInstance windowInstance) {

        if (pageTurnStruct == null)
            fontInstance.prepareComposite(screenX, screenY, scale);
        else
            fontInstance.bendComposite(screenX, screenY, scale, pageTurnStruct);

        if (!fontInstance.hasGlyphs())
            return;

        int windowID = windowInstance.getWindowID();
        Object2ObjectOpenHashMap<FontInstance, FontCompositeStruct> fontState = getOrCreateFontState(windowID);

        FontCompositeStruct fontCompositeStruct = fontState.get(fontInstance);

        if (fontCompositeStruct == null) {
            fontCompositeStruct = new FontCompositeStruct();
            fontCompositeStruct.compositeBufferInstance = create(CompositeBufferInstance.class);
            compositeBufferManager
                    .constructor(fontCompositeStruct.compositeBufferInstance, fontQuadMeshHandle,
                    MenuSetting.FONT_INSTANCE_ATTRIBUTE_SIZES);
            fontState.put(fontInstance, fontCompositeStruct);
        }

        fontCompositeStruct.compositeBufferInstance.clear();

        float[] instanceData = fontInstance.getInstanceData();

        for (int i = 0; i < fontInstance.getGlyphCount(); i++) {
            int base = i * MenuSetting.FONT_FLOATS_PER_INSTANCE;

            System
                    .arraycopy(instanceData, base, fontCompositeStruct.instanceFloats, 0,
                    MenuSetting.FONT_FLOATS_PER_INSTANCE);
            fontCompositeStruct.compositeBufferInstance.addInstance(fontCompositeStruct.instanceFloats);
        }

        MaskStruct stateMaskStruct = null;

        if (maskStruct != null) {
            fontCompositeStruct.maskStruct.set(maskStruct);
            stateMaskStruct = fontCompositeStruct.maskStruct;
        }

        renderManager
                .pushCompositeCall(fontInstance.getMaterial(), fontCompositeStruct.compositeBufferInstance,
                stateMaskStruct, fBOInstance, windowInstance);
    }

    // Release \\

    public void release(FontInstance fontInstance) {
        for (Object2ObjectOpenHashMap<FontInstance, FontCompositeStruct> fontState : windowID2FontState.values()) {
            FontCompositeStruct fontCompositeStruct = fontState.remove(fontInstance);

            if (fontCompositeStruct != null)
                retiredCompositeBuffers.add(fontCompositeStruct.compositeBufferInstance);
        }
    }

    public void removeWindow(int windowID) {

        Object2ObjectOpenHashMap<FontInstance, FontCompositeStruct> fontState = windowID2FontState.remove(windowID);

        if (fontState == null)
            return;

        for (FontCompositeStruct fontCompositeStruct : fontState.values())
            compositeBufferManager.dispose(fontCompositeStruct.compositeBufferInstance);
    }

    // Utility \\

    private Object2ObjectOpenHashMap<FontInstance, FontCompositeStruct> getOrCreateFontState(int windowID) {

        Object2ObjectOpenHashMap<FontInstance, FontCompositeStruct> fontState = windowID2FontState.get(windowID);

        if (fontState == null) {
            fontState = new Object2ObjectOpenHashMap<>();
            windowID2FontState.put(windowID, fontState);
        }

        return fontState;
    }

    private static final class FontCompositeStruct {

        /*
         * One font's composite buffer in one window, with the scratch floats it is filled through and the mask it is
         * drawn under.
         */

        // State
        private CompositeBufferInstance compositeBufferInstance;
        private final float[] instanceFloats = new float[MenuSetting.FONT_FLOATS_PER_INSTANCE];
        private final MaskStruct maskStruct = new MaskStruct();
    }
}

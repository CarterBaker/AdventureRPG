package application.bootstrap.menupipeline.menumanager;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementAnimationStruct;
import application.bootstrap.menupipeline.element.ElementData;
import application.bootstrap.menupipeline.element.ElementHandle;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.ElementPoseStruct;
import application.bootstrap.menupipeline.element.ElementStateStruct;
import application.bootstrap.menupipeline.element.ElementType;
import application.bootstrap.menupipeline.element.LayoutStruct;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.PageTurnStruct;
import application.bootstrap.menupipeline.element.StackDirection;
import application.bootstrap.menupipeline.element.TextAlign;
import application.bootstrap.menupipeline.font.FontInstance;
import application.bootstrap.menupipeline.font.TextFlowStruct;
import application.bootstrap.menupipeline.fontmanager.FontRenderSystem;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.render.MaskStruct;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.sprite.SpriteInstance;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MenuRenderSystem extends SystemPackage {

    /*
     * Renders every visible menu element tree each frame. Resolves each element's active state, sprite and color,
     * including hover, pointed and themed colors, fits label text to its element, and poses animated elements from the
     * menu's clock, and turns rotated ones, before drawing. Whatever stands in an element with a page turn is drawn
     * bent with that leaf, and not at all while nothing is turned.
     */

    // Internal
    private RenderManager renderManager;
    private FontRenderSystem fontRenderSystem;
    private FBORenderSystem fboRenderSystem;

    // Masks
    private MaskStruct[] maskPool;
    private int maskDepth;

    // Target
    private MenuInstance currentMenuInstance;
    private WindowInstance currentWindowInstance;
    private FBOInstance targetFboFBOInstance;

    // Scratch
    private Vector4 resolvedColor;

    // Pose
    private ElementPoseStruct elementPoseStruct;
    private float alphaScale;
    private boolean hoverScope;
    private PageTurnStruct scopePageTurnStruct;

    // Internal \\

    @Override
    protected void create() {

        this.maskPool = new MaskStruct[MenuSetting.MAX_MASK_DEPTH];

        for (int i = 0; i < maskPool.length; i++)
            maskPool[i] = new MaskStruct();

        this.resolvedColor = new Vector4();
        this.elementPoseStruct = new ElementPoseStruct();
    }

    @Override
    protected void get() {

        this.renderManager = get(RenderManager.class);
        this.fontRenderSystem = get(FontRenderSystem.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
    }

    // Render \\

    public void renderMenu(MenuInstance menuInstance, FBOInstance uiTargetFboFBOInstance, int layer) {

        if (!menuInstance.isVisible() || uiTargetFboFBOInstance == null)
            return;

        currentMenuInstance = menuInstance;
        currentWindowInstance = menuInstance.getWindow();
        this.targetFboFBOInstance = uiTargetFboFBOInstance;
        this.alphaScale = 1f;
        this.hoverScope = false;

        float screenW = currentWindowInstance.getWidth();
        float screenH = currentWindowInstance.getHeight();

        if (screenW == 0 || screenH == 0)
            return;

        ObjectArrayList<ElementInstance> elements = menuInstance.getElements();

        for (int i = 0; i < elements.size(); i++)
            renderElement(elements.get(i), 0f, 0f, screenW, screenH);

        fboRenderSystem.pushFbo(uiTargetFboFBOInstance, layer, currentWindowInstance);
    }

    // Element Rendering \\

    private void renderElement(
            ElementInstance elementInstance,
            float parentLeft, float parentTop,
            float parentW, float parentH) {

        ElementStateStruct activeElementStateStruct = resolveActiveState(elementInstance);
        ElementType type = elementInstance.getElementData().getType();

        if (type == ElementType.TOOLBAR) {
            elementInstance
                    .computeToolbarTransform(currentWindowInstance.getWidth(), currentWindowInstance.getHeight());
        } else {
            LayoutStruct stateLayoutStruct =
                    activeElementStateStruct != null ? activeElementStateStruct.getLayoutOverride() : null;

            elementInstance.computeTransform(parentLeft, parentTop, parentW, parentH, stateLayoutStruct);
        }

        if (type == ElementType.CANVAS_AREA) {
            currentMenuInstance.getCanvas().set(
                    (int) elementInstance.getComputedLeft(), (int) elementInstance.getComputedTop(),
                    (int) elementInstance.getComputedW(), (int) elementInstance.getComputedH());
        }

        renderElementContent(elementInstance, activeElementStateStruct);
    }

    private void renderStackedElement(
            ElementInstance elementInstance,
            float left, float top,
            float parentW, float parentH) {

        ElementStateStruct activeElementStateStruct = resolveActiveState(elementInstance);
        LayoutStruct stateLayoutStruct =
                activeElementStateStruct != null ? activeElementStateStruct.getLayoutOverride() : null;

        elementInstance.computeStackedTransform(left, top, parentW, parentH, stateLayoutStruct);
        renderElementContent(elementInstance, activeElementStateStruct);
    }

    private void renderElementContent(ElementInstance elementInstance, ElementStateStruct activeElementStateStruct) {

        ElementData elementData = elementInstance.getElementData();
        ElementType type = elementData.getType();

        if (type == ElementType.CANVAS_AREA || isTurnedAway(elementInstance))
            return;

        float parentAlphaScale = alphaScale;
        boolean parentHoverScope = hoverScope;
        PageTurnStruct parentPageTurnStruct = scopePageTurnStruct;

        if (elementInstance.getPageTurn() != null)
            this.scopePageTurnStruct = elementInstance.getPageTurn();

        if (elementData.hasAnimation())
            applyAnimation(elementInstance, elementData.getAnimation());
        else if (elementInstance.hasRotation())
            elementInstance.applyRotation();

        MenuColorStruct menuColorStruct = resolveColor(elementInstance, activeElementStateStruct);

        SpriteInstance spriteInstance = resolveSprite(elementInstance, activeElementStateStruct);

        if (spriteInstance != null)
            pushSpriteRenderCall(elementInstance, spriteInstance, menuColorStruct);

        if (elementInstance.hasFont())
            pushFontRenderCall(elementInstance, activeElementStateStruct, menuColorStruct);

        hoverScope |= elementInstance.isHovered() || elementInstance.isPointed();

        if (activeElementStateStruct != null && !elementInstance.isClickExpanded()) {

            ElementInstance activeRootElementInstance =
                    resolveActiveHoverRoot(elementInstance, activeElementStateStruct);

            if (activeRootElementInstance != null) {
                renderElement(activeRootElementInstance,
                        elementInstance.getComputedLeft(), elementInstance.getComputedTop(),
                        elementInstance.getComputedW(), elementInstance.getComputedH());
            } else {
                ObjectArrayList<ElementInstance> activeChildren =
                        resolveActiveHoverChildren(elementInstance, activeElementStateStruct);

                renderChildren(elementInstance, elementData, activeChildren != null && !activeChildren.isEmpty()
                        ? activeChildren
                        : elementInstance.getChildren());
            }
        } else {
            renderChildren(elementInstance, elementData, elementInstance.getChildren());
        }

        if (elementInstance.isClickExpanded() && elementInstance.hasClickStateChildren())
            renderClickStateChildren(elementInstance);

        alphaScale = parentAlphaScale;
        hoverScope = parentHoverScope;
        scopePageTurnStruct = parentPageTurnStruct;
    }

    private boolean isTurnedAway(ElementInstance elementInstance) {
        return elementInstance.getPageTurn() != null && !elementInstance.getPageTurn().isTurning();
    }

    // Animation \\

    private void applyAnimation(ElementInstance elementInstance, ElementAnimationStruct elementAnimationStruct) {

        elementAnimationStruct.sample(currentMenuInstance.getElapsed(), elementPoseStruct);
        elementInstance.applyPose(elementPoseStruct);
        alphaScale *= elementPoseStruct.getAlpha();
    }

    private void renderChildren(
            ElementInstance parentElementInstance,
            ElementData elementData,
            ObjectArrayList<ElementInstance> children) {

        if (children.isEmpty())
            return;

        if (elementData.isMask())
            pushMask(parentElementInstance);

        ElementType type = elementData.getType();
        StackDirection stack = type == ElementType.TOOLBAR
                ? StackDirection.HORIZONTAL
                : elementData.getStackDirection();

        if (stack != StackDirection.NONE)
            renderStacked(parentElementInstance, children, stack);
        else
            for (int i = 0; i < children.size(); i++)
                renderElement(children.get(i),
                        parentElementInstance.getComputedLeft(), parentElementInstance.getComputedTop(),
                        parentElementInstance.getComputedW(), parentElementInstance.getComputedH());

        if (elementData.isMask())
            popMask();
    }

    // Active State \\

    private ElementInstance resolveActiveHoverRoot(ElementInstance elementInstance,
            ElementStateStruct activeElementStateStruct) {

        if (!activeElementStateStruct.hasMaster())
            return null;

        ElementHandle elementHandle = elementInstance.getHandle();

        if (activeElementStateStruct == elementHandle.getHoverEnterState())
            return elementInstance.getHoverEnterStateRoot();

        if (activeElementStateStruct == elementHandle.getHoverState())
            return elementInstance.getHoverStateRoot();

        if (activeElementStateStruct == elementHandle.getHoverExitState())
            return elementInstance.getHoverExitStateRoot();

        return null;
    }

    private ObjectArrayList<ElementInstance> resolveActiveHoverChildren(ElementInstance elementInstance,
            ElementStateStruct activeElementStateStruct) {

        ElementHandle elementHandle = elementInstance.getHandle();

        if (activeElementStateStruct == elementHandle.getHoverEnterState())
            return elementInstance.getHoverEnterStateChildren();

        if (activeElementStateStruct == elementHandle.getHoverState())
            return elementInstance.getHoverStateChildren();

        if (activeElementStateStruct == elementHandle.getHoverExitState())
            return elementInstance.getHoverExitStateChildren();

        return null;
    }

    // State Resolution \\

    private ElementStateStruct resolveActiveState(ElementInstance elementInstance) {

        ElementHandle elementHandle = elementInstance.getHandle();

        if (elementInstance.isClickExpanded() && elementHandle.hasClickState())
            return elementHandle.getClickState();

        if (elementInstance.hasActiveHoverState())
            return elementInstance.getActiveHoverState();

        return null;
    }

    private SpriteInstance resolveSprite(ElementInstance elementInstance, ElementStateStruct activeElementStateStruct) {

        if (activeElementStateStruct != null && activeElementStateStruct.hasSpriteOverride()) {
            ElementHandle elementHandle = elementInstance.getHandle();
            SpriteInstance stateSpriteInstance = null;

            if (elementInstance.isClickExpanded())
                stateSpriteInstance = elementInstance.getClickSpriteInstance();
            else if (activeElementStateStruct == elementHandle.getHoverEnterState())
                stateSpriteInstance = elementInstance.getHoverEnterSpriteInstance();
            else if (activeElementStateStruct == elementHandle.getHoverState())
                stateSpriteInstance = elementInstance.getHoverSpriteInstance();
            else if (activeElementStateStruct == elementHandle.getHoverExitState())
                stateSpriteInstance = elementInstance.getHoverExitSpriteInstance();

            if (stateSpriteInstance != null)
                return stateSpriteInstance;
        }

        return elementInstance.hasSprite() ? elementInstance.getSpriteInstance() : null;
    }

    private MenuColorStruct resolveColor(ElementInstance elementInstance, ElementStateStruct activeElementStateStruct) {

        if (activeElementStateStruct != null && activeElementStateStruct.hasColorOverride())
            return activeElementStateStruct.getColorOverride();

        ElementData elementData = elementInstance.getElementData();

        if (elementData.hasHoverColor() && (elementInstance.isHovered() || elementInstance.isPointed()))
            return elementData.getHoverColor();

        if (elementData.hasParentHoverColor() && hoverScope)
            return elementData.getParentHoverColor();

        return elementInstance.getColor();
    }

    private LayoutStruct resolveLayout(ElementInstance elementInstance, ElementStateStruct activeElementStateStruct) {

        if (activeElementStateStruct != null && activeElementStateStruct.hasLayoutOverride())
            return activeElementStateStruct.getLayoutOverride();

        if (elementInstance.getLayoutOverride() != null)
            return elementInstance.getLayoutOverride();

        return elementInstance.getElementData().getLayout();
    }

    // Click State Children \\

    private void renderClickStateChildren(ElementInstance elementInstance) {

        float left = elementInstance.getComputedLeft();
        float parentW = elementInstance.getComputedW();
        float parentH = elementInstance.getComputedH();
        float cursor = elementInstance.getComputedTop();
        float totalH = 0f;

        ObjectArrayList<ElementInstance> children = elementInstance.getClickStateChildren();

        for (int i = 0; i < children.size(); i++) {

            ElementInstance childElementInstance = children.get(i);
            LayoutStruct layoutStruct = resolveLayout(childElementInstance, resolveActiveState(childElementInstance));
            float childH = layoutStruct.resolveHeight(parentW, parentH);

            cursor -= childH;
            totalH += childH;
            renderStackedElement(childElementInstance, left, cursor, parentW, parentH);
        }

        elementInstance.setClickStateContentH(totalH);
    }

    // Stacked Rendering \\

    private void renderStacked(
            ElementInstance parentElementInstance,
            ObjectArrayList<ElementInstance> children,
            StackDirection dir) {

        boolean vertical = dir == StackDirection.VERTICAL;
        float parentW = parentElementInstance.getComputedW();
        float parentH = parentElementInstance.getComputedH();
        ElementData pElementData = parentElementInstance.getElementData();

        float spacing = pElementData.getSpacing() != null
                ? pElementData.getSpacing().resolve(vertical ? parentH : parentW)
                : 0f;

        float cursor = vertical
                ? parentElementInstance.getComputedTop() + parentElementInstance.getComputedH()
                        + parentElementInstance.getScrollY()
                : parentElementInstance.getComputedLeft() - parentElementInstance.getScrollX();

        float contentSize = 0f;

        for (int i = 0; i < children.size(); i++) {

            ElementInstance childElementInstance = children.get(i);
            LayoutStruct layoutStruct = resolveLayout(childElementInstance, resolveActiveState(childElementInstance));

            if (vertical) {

                float childH = layoutStruct.resolveHeight(parentW, parentH);

                cursor -= childH;
                renderStackedElement(childElementInstance, parentElementInstance.getComputedLeft(), cursor, parentW,
                        parentH);
                contentSize += childElementInstance.getComputedH() + (i < children.size() - 1 ? spacing : 0f);
                cursor -= spacing;
            } else {

                renderStackedElement(childElementInstance, cursor, parentElementInstance.getComputedTop(), parentW,
                        parentH);

                float childW = childElementInstance.getComputedW();

                contentSize += childW + (i < children.size() - 1 ? spacing : 0f);
                cursor += childW + spacing;
            }
        }

        if (vertical)
            parentElementInstance.setContentH(contentSize);
        else
            parentElementInstance.setContentW(contentSize);
    }

    // Render Calls \\

    private void pushSpriteRenderCall(
            ElementInstance elementInstance,
            SpriteInstance spriteInstance,
            MenuColorStruct menuColorStruct) {

        Vector4 tint = resolveTint(menuColorStruct, MenuSetting.SPRITE_DEFAULT_COLOR);

        if (tint.w <= EngineSetting.COLOR_CHANNEL_MIN)
            return;

        spriteInstance.setColor(tint);
        spriteInstance.getModelInstance().getMaterial()
                .setUniform(MenuSetting.UNIFORM_TRANSFORM, elementInstance.getTransform());
        renderManager.pushRenderCall(spriteInstance.getModelInstance(),
                targetFboFBOInstance, 0, currentMask(), currentWindowInstance);
    }

    private void pushFontRenderCall(
            ElementInstance elementInstance,
            ElementStateStruct activeElementStateStruct,
            MenuColorStruct menuColorStruct) {

        FontInstance fontInstance = elementInstance.getFontInstance();
        ElementData elementData = elementInstance.getElementData();

        Vector4 tint = resolveTint(menuColorStruct, MenuSetting.FONT_DEFAULT_COLOR);

        fontInstance.setColor(tint.x, tint.y, tint.z, tint.w);

        if (elementInstance.getTextFlow() != null) {
            pushPageFontRenderCall(elementInstance, fontInstance);
            return;
        }

        String text = activeElementStateStruct != null && activeElementStateStruct.getTextOverride() != null
                ? activeElementStateStruct.getTextOverride()
                : elementInstance.getText();

        if (elementInstance.isFlowed()) {
            pushFlowedFontRenderCall(elementInstance, fontInstance, elementData, text);
            return;
        }

        if (text != null)
            fontInstance.setText(text);

        float rasterPixelSize = fontInstance.getHandle().getRasterPixelSize();
        float scale = resolveTextScale(elementInstance, fontInstance, elementData, rasterPixelSize);

        fitTextWidth(elementInstance, fontInstance, scale);
        fontInstance.setFontSize(scale * rasterPixelSize);

        if (!fontInstance.hasGlyphs())
            return;

        float x = resolveTextX(elementInstance, elementData.getTextAlign(), fontInstance.getTextWidth() * scale);
        float y = elementInstance.getComputedTop()
                + (elementInstance.getComputedH() - fontInstance.getTextHeight() * scale) * EngineSetting.HALF
                - fontInstance.getTextBottom() * scale;

        fontRenderSystem.submit(
                fontInstance, x, y, scale, scopePageTurnStruct, currentMask(), targetFboFBOInstance,
                currentWindowInstance);
    }

    private void pushFlowedFontRenderCall(
            ElementInstance elementInstance,
            FontInstance fontInstance,
            ElementData elementData,
            String text) {

        float lineHeight = elementInstance.getComputedH() / elementData.getLineCount();
        float scale = fontInstance.flowText(
                text != null ? text : MenuSetting.FONT_TEXT_NONE,
                Math.max(1f, resolveTextWidth(elementInstance)),
                Math.max(1f, lineHeight),
                elementInstance.resolveFontSize(lineHeight),
                settings.minTextSize,
                elementData.getLineCount(),
                elementData.getTextAlign(),
                elementInstance.getCaret());

        fontInstance.blinkCaret(currentMenuInstance.getElapsed());
        fontInstance.setFontSize(scale * fontInstance.getHandle().getRasterPixelSize());

        if (!fontInstance.hasGlyphs())
            return;

        fontRenderSystem.submit(
                fontInstance,
                elementInstance.getComputedLeft() + MenuSetting.FONT_FIT_PADDING_X_PIXELS,
                elementInstance.getComputedTop() + elementInstance.getComputedH(),
                scale,
                scopePageTurnStruct,
                currentMask(),
                targetFboFBOInstance,
                currentWindowInstance);
    }

    private void pushPageFontRenderCall(ElementInstance elementInstance, FontInstance fontInstance) {

        TextFlowStruct textFlowStruct = elementInstance.getTextFlow();
        float scale = elementInstance.getComputedW() / textFlowStruct.getPageWidth();

        fontInstance.layPage(textFlowStruct, elementInstance.getPage());
        fontInstance.setFontSize(scale * fontInstance.getHandle().getRasterPixelSize());

        if (!fontInstance.hasGlyphs())
            return;

        fontRenderSystem.submit(
                fontInstance,
                elementInstance.getComputedLeft(),
                elementInstance.getComputedTop() + elementInstance.getComputedH(),
                scale,
                scopePageTurnStruct,
                currentMask(),
                targetFboFBOInstance,
                currentWindowInstance);
    }

    // Color \\

    private Vector4 resolveTint(MenuColorStruct menuColorStruct, Color fallback) {

        if (menuColorStruct != null)
            menuColorStruct.resolve(settings, resolvedColor);
        else
            resolvedColor.set(fallback.r, fallback.g, fallback.b, fallback.a);

        resolvedColor.w *= alphaScale;

        return resolvedColor;
    }

    // Text Fit \\

    private float resolveTextScale(
            ElementInstance elementInstance,
            FontInstance fontInstance,
            ElementData elementData,
            float rasterPixelSize) {

        if (rasterPixelSize <= 0f)
            return 1f;

        float targetFontSize = Math.max(1f, elementData.getFontSize().resolve(elementInstance.getComputedH()));
        float scale = targetFontSize / rasterPixelSize;

        float availableW = resolveTextWidth(elementInstance);
        float availableH =
                elementInstance.getComputedH()
                - MenuSetting.FONT_FIT_PADDING_Y_PIXELS * MenuSetting.FONT_FIT_PADDED_SIDES;

        if (fontInstance.getWholeTextWidth() > 0f && availableW > 0f)
            scale = Math.min(scale, availableW / fontInstance.getWholeTextWidth());

        if (fontInstance.getTextHeight() > 0f && availableH > 0f)
            scale = Math.min(scale, availableH / fontInstance.getTextHeight());

        return Math.max(scale, settings.minTextSize / rasterPixelSize);
    }

    private void fitTextWidth(ElementInstance elementInstance, FontInstance fontInstance, float scale) {

        float availableW = resolveTextWidth(elementInstance);

        fontInstance.fitWidth(availableW > 0f ? availableW / scale : Float.POSITIVE_INFINITY);
    }

    private float resolveTextWidth(ElementInstance elementInstance) {
        return elementInstance.getComputedW()
                - MenuSetting.FONT_FIT_PADDING_X_PIXELS * MenuSetting.FONT_FIT_PADDED_SIDES;
    }

    private float resolveTextX(ElementInstance elementInstance, TextAlign align, float scaledW) {

        float left = elementInstance.getComputedLeft();
        float width = elementInstance.getComputedW();

        if (align == TextAlign.LEFT)
            return left + MenuSetting.FONT_FIT_PADDING_X_PIXELS;

        if (align == TextAlign.RIGHT)
            return left + width - MenuSetting.FONT_FIT_PADDING_X_PIXELS - scaledW;

        return left + (width - scaledW) * EngineSetting.HALF;
    }

    // Mask \\

    private void pushMask(ElementInstance elementInstance) {

        int x = (int) (elementInstance.getComputedLeft() + elementInstance.getMaskInsetLeft());
        int y = (int) elementInstance.getComputedTop();
        int w = Math.max(0, (int) (elementInstance.getComputedW()
                - elementInstance.getMaskInsetLeft() - elementInstance.getMaskInsetRight()));
        int h = (int) elementInstance.getComputedH();

        if (maskDepth > 0) {
            MaskStruct prevMaskStruct = maskPool[maskDepth - 1];
            int ix = Math.max(x, prevMaskStruct.getX());
            int iy = Math.max(y, prevMaskStruct.getY());
            int ix2 = Math.min(x + w, prevMaskStruct.getX() + prevMaskStruct.getW());
            int iy2 = Math.min(y + h, prevMaskStruct.getY() + prevMaskStruct.getH());

            x = ix;
            y = iy;
            w = Math.max(0, ix2 - ix);
            h = Math.max(0, iy2 - iy);
        }

        maskPool[maskDepth].set(x, y, w, h);
        maskDepth++;
    }

    private void popMask() {
        maskDepth--;
    }

    private MaskStruct currentMask() {
        return maskDepth == 0 ? null : maskPool[maskDepth - 1];
    }

    // Release \\

    public void releaseWindow(WindowInstance windowInstance) {
        fontRenderSystem.removeWindow(windowInstance.getWindowID());
    }
}

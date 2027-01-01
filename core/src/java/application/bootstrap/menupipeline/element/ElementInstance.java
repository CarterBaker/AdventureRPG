package application.bootstrap.menupipeline.element;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.font.FontInstance;
import application.bootstrap.menupipeline.font.TextFlowStruct;
import application.bootstrap.shaderpipeline.sprite.SpriteInstance;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.mathematics.matrices.Matrix4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ElementInstance extends InstancePackage {

    /*
     * Runtime instance of a UI element. Holds its computed layout, the hover, pointed and click state ElementHitSystem
     * sets, runtime overrides for text, size and click arguments, and the pose applied to animated elements. A runtime
     * rotation, in degrees counter-clockwise about the element's pivot, turns it on top of any pose, as a dial's needle
     * turns. A label of several lines, or one given a caret, the place typed text goes in at, has its text flowed over
     * its lines as it is drawn, and one given a page of a long text draws that page.
     */

    // Internal
    private ElementHandle handleElementHandle;
    private ElementData elementData;
    private SpriteInstance spriteInstance;
    private SpriteInstance hoverEnterSpriteInstance;
    private SpriteInstance hoverSpriteInstance;
    private SpriteInstance hoverExitSpriteInstance;
    private SpriteInstance clickSpriteInstance;
    private FontInstance fontInstance;

    // Callbacks
    private String actionClassOverride;
    private String actionMethodOverride;
    private String actionArgOverride;
    private String onDragClassOverride;
    private String onDragMethodOverride;
    private String onDragArgOverride;

    // Layout
    private LayoutStruct overrideLayoutStruct;
    private DimensionVector2Struct positionOverrideDimensionVector2Struct;

    // Text
    private String textOverride;
    private int caret;
    private TextFlowStruct textFlowStruct;
    private int page;

    // Turn
    private PageTurnStruct pageTurnStruct;
    private float maskInsetLeft;
    private float maskInsetRight;

    // Color
    private MenuColorStruct overrideMenuColorStruct;

    // Rotation
    private float rotation;

    // Children
    private ObjectArrayList<ElementInstance> children;
    private ObjectArrayList<ElementInstance> hoverEnterStateChildren;
    private ObjectArrayList<ElementInstance> hoverStateChildren;
    private ObjectArrayList<ElementInstance> hoverExitStateChildren;
    private ObjectArrayList<ElementInstance> clickStateChildren;
    private ElementInstance hoverEnterStateRootElementInstance;
    private ElementInstance hoverStateRootElementInstance;
    private ElementInstance hoverExitStateRootElementInstance;
    private ElementStateStruct activeHoverElementStateStruct;

    // Computed
    private Matrix4 transform;
    private float computedLeft;
    private float computedTop;
    private float computedW;
    private float computedH;
    private float computedPivotX;
    private float computedPivotY;

    // Scroll
    private float scrollX;
    private float scrollY;

    // Content Size
    private float contentW;
    private float contentH;

    // Click-State Content Size
    private float clickStateContentH;

    // Expansion
    private boolean expanded;

    // State flags
    private boolean hovered;
    private boolean pointed;
    private boolean clickExpanded;

    // Internal \\

    @Override
    protected void create() {

        // Text
        this.caret = EngineSetting.INDEX_NOT_FOUND;

        // Computed
        this.transform = new Matrix4();
    }

    // Constructor \\

    public void constructor(
            ElementHandle elementHandle,
            SpriteInstance spriteInstance,
            SpriteInstance hoverEnterSpriteInstance,
            SpriteInstance hoverSpriteInstance,
            SpriteInstance hoverExitSpriteInstance,
            SpriteInstance clickSpriteInstance,
            FontInstance fontInstance,
            String textOverride,
            MenuColorStruct colorOverrideMenuColorStruct,
            String actionClassOverride,
            String actionMethodOverride,
            String actionArgOverride,
            String onDragClassOverride,
            String onDragMethodOverride,
            String onDragArgOverride,
            LayoutStruct layoutOverrideLayoutStruct,
            ObjectArrayList<ElementInstance> children,
            ObjectArrayList<ElementInstance> hoverEnterStateChildren,
            ObjectArrayList<ElementInstance> hoverStateChildren,
            ObjectArrayList<ElementInstance> hoverExitStateChildren,
            ObjectArrayList<ElementInstance> clickStateChildren) {

        this.handleElementHandle = elementHandle;
        this.elementData = elementHandle.getElementData();
        this.spriteInstance = spriteInstance;
        this.hoverEnterSpriteInstance = hoverEnterSpriteInstance;
        this.hoverSpriteInstance = hoverSpriteInstance;
        this.hoverExitSpriteInstance = hoverExitSpriteInstance;
        this.clickSpriteInstance = clickSpriteInstance;
        this.fontInstance = fontInstance;
        this.textOverride = textOverride;
        this.overrideMenuColorStruct = colorOverrideMenuColorStruct;
        this.actionClassOverride = actionClassOverride;
        this.actionMethodOverride = actionMethodOverride;
        this.actionArgOverride = actionArgOverride;
        this.onDragClassOverride = onDragClassOverride;
        this.onDragMethodOverride = onDragMethodOverride;
        this.onDragArgOverride = onDragArgOverride;
        this.overrideLayoutStruct = layoutOverrideLayoutStruct;
        this.children = children;
        this.hoverEnterStateChildren = hoverEnterStateChildren;
        this.hoverStateChildren = hoverStateChildren;
        this.hoverExitStateChildren = hoverExitStateChildren;
        this.clickStateChildren = clickStateChildren;
        this.expanded = elementData.isStartExpanded();
    }

    // Active Hover State \\

    public void setActiveHoverState(ElementStateStruct elementStateStruct) {
        this.activeHoverElementStateStruct = elementStateStruct;
    }

    public void clearActiveHoverState() {
        this.activeHoverElementStateStruct = null;
    }

    public ElementStateStruct getActiveHoverState() {
        return activeHoverElementStateStruct;
    }

    public boolean hasActiveHoverState() {
        return activeHoverElementStateStruct != null;
    }

    // Hover State Root \\

    public void setHoverEnterStateRoot(ElementInstance rootElementInstance) {
        this.hoverEnterStateRootElementInstance = rootElementInstance;
    }

    public ElementInstance getHoverEnterStateRoot() {
        return hoverEnterStateRootElementInstance;
    }

    public boolean hasHoverEnterStateRoot() {
        return hoverEnterStateRootElementInstance != null;
    }

    public void setHoverStateRoot(ElementInstance rootElementInstance) {
        this.hoverStateRootElementInstance = rootElementInstance;
    }

    public ElementInstance getHoverStateRoot() {
        return hoverStateRootElementInstance;
    }

    public boolean hasHoverStateRoot() {
        return hoverStateRootElementInstance != null;
    }

    public void setHoverExitStateRoot(ElementInstance rootElementInstance) {
        this.hoverExitStateRootElementInstance = rootElementInstance;
    }

    public ElementInstance getHoverExitStateRoot() {
        return hoverExitStateRootElementInstance;
    }

    public boolean hasHoverExitStateRoot() {
        return hoverExitStateRootElementInstance != null;
    }

    // Runtime Mutation \\

    public void setActionArgOverride(String arg) {
        this.actionArgOverride = arg;
    }

    public void setOnDragArgOverride(String arg) {
        this.onDragArgOverride = arg;
    }

    public void setFontText(String text) {

        this.textOverride = text;

        if (fontInstance != null && !isFlowed())
            fontInstance.setText(text);
    }

    public void setPage(TextFlowStruct textFlowStruct, int page) {

        this.textFlowStruct = textFlowStruct;
        this.page = page;
    }

    public void setPageTurn(PageTurnStruct pageTurnStruct) {
        this.pageTurnStruct = pageTurnStruct;
    }

    public void setMaskInsets(float maskInsetLeft, float maskInsetRight) {

        this.maskInsetLeft = maskInsetLeft;
        this.maskInsetRight = maskInsetRight;
    }

    public void setCaret(int caret) {
        this.caret = caret;
    }

    public void clearCaret() {
        this.caret = EngineSetting.INDEX_NOT_FOUND;
    }

    public void setColorOverride(MenuColorStruct menuColorStruct) {
        this.overrideMenuColorStruct = menuColorStruct;
    }

    public void setRotation(float rotation) {
        this.rotation = rotation;
    }

    // Callbacks \\

    public String getEffectiveActionClass() {
        return actionClassOverride != null ? actionClassOverride : elementData.getActionClass();
    }

    public String getEffectiveActionMethod() {
        return actionMethodOverride != null ? actionMethodOverride : elementData.getActionMethod();
    }

    public String getEffectiveActionArg() {
        return actionArgOverride != null ? actionArgOverride : elementData.getActionArg();
    }

    public String getEffectiveOnDragClass() {
        return onDragClassOverride != null ? onDragClassOverride : elementData.getOnDragClass();
    }

    public String getEffectiveOnDragMethod() {
        return onDragMethodOverride != null ? onDragMethodOverride : elementData.getOnDragMethod();
    }

    public String getEffectiveOnDragArg() {
        return onDragArgOverride != null ? onDragArgOverride : elementData.getOnDragArg();
    }

    public boolean hasAction() {
        return getEffectiveActionClass() != null && getEffectiveActionMethod() != null;
    }

    public boolean hasOnDrag() {
        return getEffectiveOnDragClass() != null && getEffectiveOnDragMethod() != null;
    }

    public boolean isHoverable() {
        return handleElementHandle.isHoverable() || hasAction() || hasOnDrag();
    }

    // Layout \\

    public void computeTransform(
            float parentLeft, float parentTop,
            float parentW, float parentH,
            LayoutStruct stateLayoutStruct) {

        LayoutStruct layoutStruct = stateLayoutStruct != null ? stateLayoutStruct
                : overrideLayoutStruct != null ? overrideLayoutStruct
                        : elementData.getLayout();

        DimensionVector2Struct posDimensionVector2Struct =
                positionOverrideDimensionVector2Struct != null ? positionOverrideDimensionVector2Struct
                : layoutStruct.getPosition();

        float posX = posDimensionVector2Struct.getX().resolve(parentW);
        float posY = posDimensionVector2Struct.getY().resolve(parentH);
        float w = layoutStruct.resolveWidth(parentW, parentH);
        float h = layoutStruct.resolveHeight(parentW, parentH);

        float anchorX = parentLeft + layoutStruct.getAnchor().x * parentW;
        float anchorY = parentTop + layoutStruct.getAnchor().y * parentH;
        float tx = anchorX + posX - layoutStruct.getPivot().x * w;
        float ty = anchorY + posY - (1f - layoutStruct.getPivot().y) * h;

        this.computedLeft = tx;
        this.computedTop = ty;
        this.computedW = w;
        this.computedH = h;
        storePivot(layoutStruct);

        transform.set(w, 0, 0, tx, 0, h, 0, ty, 0, 0, 1, 0, 0, 0, 0, 1);
    }

    public void computeTransform(float parentLeft, float parentTop, float parentW, float parentH) {
        computeTransform(parentLeft, parentTop, parentW, parentH, null);
    }

    public void computeStackedTransform(
            float left, float top,
            float parentW, float parentH,
            LayoutStruct stateLayoutStruct) {

        LayoutStruct layoutStruct = stateLayoutStruct != null ? stateLayoutStruct
                : overrideLayoutStruct != null ? overrideLayoutStruct
                        : elementData.getLayout();

        float w = layoutStruct.resolveWidth(parentW, parentH);
        float h = layoutStruct.resolveHeight(parentW, parentH);

        this.computedLeft = left;
        this.computedTop = top;
        this.computedW = w;
        this.computedH = h;
        storePivot(layoutStruct);

        transform.set(w, 0, 0, left, 0, h, 0, top, 0, 0, 1, 0, 0, 0, 0, 1);
    }

    public void computeStackedTransform(float left, float top, float parentW, float parentH) {
        computeStackedTransform(left, top, parentW, parentH, null);
    }

    public void computeToolbarTransform(float screenW, float screenH) {

        LayoutStruct layoutStruct = overrideLayoutStruct != null ? overrideLayoutStruct : elementData.getLayout();

        float h = layoutStruct.resolveHeight(screenW, screenH);
        float top = screenH - h;

        this.computedLeft = 0f;
        this.computedTop = top;
        this.computedW = screenW;
        this.computedH = h;
        storePivot(layoutStruct);

        transform.set(screenW, 0, 0, 0f, 0, h, 0, top, 0, 0, 1, 0, 0, 0, 0, 1);
    }

    private void storePivot(LayoutStruct layoutStruct) {

        this.computedPivotX = layoutStruct.getPivot().x;
        this.computedPivotY = 1f - layoutStruct.getPivot().y;
    }

    // Pose \\

    public void applyPose(ElementPoseStruct elementPoseStruct) {
        applyPose(elementPoseStruct.getOffsetX(), elementPoseStruct.getOffsetY(), elementPoseStruct.getScaleX(),
                elementPoseStruct.getScaleY(),
                elementPoseStruct.getRotation() + rotation);
    }

    public void applyRotation() {
        applyPose(0f, 0f, 1f, 1f, rotation);
    }

    private void applyPose(float offsetX, float offsetY, float scaleX, float scaleY, float rotationDegrees) {

        float pivotX = computedLeft + computedPivotX * computedW + offsetX * computedW;
        float pivotY = computedTop + computedPivotY * computedH + offsetY * computedH;
        float w = computedW * scaleX;
        float h = computedH * scaleY;
        float localPivotX = computedPivotX * w;
        float localPivotY = computedPivotY * h;

        double radians = Math.toRadians(rotationDegrees);
        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);

        this.computedLeft = pivotX - localPivotX;
        this.computedTop = pivotY - localPivotY;
        this.computedW = w;
        this.computedH = h;

        float tx = pivotX - (cos * localPivotX - sin * localPivotY);
        float ty = pivotY - (sin * localPivotX + cos * localPivotY);

        transform.set(w * cos, -h * sin, 0, tx, w * sin, h * cos, 0, ty, 0, 0, 1, 0, 0, 0, 0, 1);
    }

    // Child Mutation \\

    public void addChild(ElementInstance childElementInstance) {
        children.add(childElementInstance);
    }

    public void removeChild(ElementInstance childElementInstance) {
        children.remove(childElementInstance);
    }

    public ElementInstance findChildById(String id) {

        for (int i = 0; i < children.size(); i++) {
            ElementInstance childElementInstance = children.get(i);

            if (childElementInstance.getElementData().getId().equals(id))
                return childElementInstance;

            ElementInstance foundElementInstance = childElementInstance.findChildById(id);

            if (foundElementInstance != null)
                return foundElementInstance;
        }

        return null;
    }

    // Scroll \\

    public void setScrollX(float x) {
        this.scrollX = Math.max(0, Math.min(x, getMaxScrollX()));
    }

    public void setScrollY(float y) {
        this.scrollY = Math.max(0, Math.min(y, getMaxScrollY()));
    }

    public float getScrollX() {
        return Math.max(0, Math.min(scrollX, getMaxScrollX()));
    }

    public float getScrollY() {
        return Math.max(0, Math.min(scrollY, getMaxScrollY()));
    }

    public float getMaxScrollX() {
        return Math.max(0f, contentW - computedW);
    }

    public float getMaxScrollY() {
        return Math.max(0f, contentH - computedH);
    }

    // Content Size \\

    public void setContentW(float w) {
        this.contentW = w;
    }

    public void setContentH(float h) {
        this.contentH = h;
    }

    public float getContentH() {
        return contentH;
    }

    // Click-State Content Size \\

    public void setClickStateContentH(float h) {
        this.clickStateContentH = h;
    }

    public float getClickStateContentH() {
        return clickStateContentH;
    }

    // Position Override \\

    public void setPositionOverride(DimensionVector2Struct posDimensionVector2Struct) {
        this.positionOverrideDimensionVector2Struct = posDimensionVector2Struct;
    }

    // Size Override \\

    public void setSizeOverride(DimensionVector2Struct sizeDimensionVector2Struct) {

        LayoutStruct baseLayoutStruct = overrideLayoutStruct != null ? overrideLayoutStruct : elementData.getLayout();

        this.overrideLayoutStruct =
                LayoutStruct
                .merge(baseLayoutStruct,
                new LayoutStruct(null, null, null, sizeDimensionVector2Struct, null, null, 0f));
    }

    // Expansion \\

    public boolean isExpanded() {
        return expanded;
    }

    // Hover \\

    public void setHovered(boolean hovered) {
        this.hovered = hovered;
    }

    public boolean isHovered() {
        return hovered;
    }

    public void setPointed(boolean pointed) {
        this.pointed = pointed;
    }

    public boolean isPointed() {
        return pointed;
    }

    // Click-State \\

    public void setClickExpanded(boolean clickExpanded) {
        this.clickExpanded = clickExpanded;
    }

    public boolean isClickExpanded() {
        return clickExpanded;
    }

    public boolean hasClickState() {
        return handleElementHandle.hasClickState();
    }

    public boolean hasClickStateChildren() {
        return clickStateChildren != null && !clickStateChildren.isEmpty();
    }

    public ObjectArrayList<ElementInstance> getClickStateChildren() {
        return clickStateChildren;
    }

    // Hover State Children \\

    public boolean hasHoverEnterStateChildren() {
        return hoverEnterStateChildren != null && !hoverEnterStateChildren.isEmpty();
    }

    public ObjectArrayList<ElementInstance> getHoverEnterStateChildren() {
        return hoverEnterStateChildren;
    }

    public boolean hasHoverStateChildren() {
        return hoverStateChildren != null && !hoverStateChildren.isEmpty();
    }

    public ObjectArrayList<ElementInstance> getHoverStateChildren() {
        return hoverStateChildren;
    }

    public boolean hasHoverExitStateChildren() {
        return hoverExitStateChildren != null && !hoverExitStateChildren.isEmpty();
    }

    public ObjectArrayList<ElementInstance> getHoverExitStateChildren() {
        return hoverExitStateChildren;
    }

    // Sprite Instances \\

    public SpriteInstance getHoverEnterSpriteInstance() {
        return hoverEnterSpriteInstance;
    }

    public SpriteInstance getHoverSpriteInstance() {
        return hoverSpriteInstance;
    }

    public SpriteInstance getHoverExitSpriteInstance() {
        return hoverExitSpriteInstance;
    }

    // Accessible \\

    public ElementHandle getHandle() {
        return handleElementHandle;
    }

    public ElementData getElementData() {
        return elementData;
    }

    public SpriteInstance getSpriteInstance() {
        return spriteInstance;
    }

    public SpriteInstance getClickSpriteInstance() {
        return clickSpriteInstance;
    }

    public FontInstance getFontInstance() {
        return fontInstance;
    }

    public float resolveFontSize(float height) {
        return Math.max(1f, elementData.getFontSize().resolve(height));
    }

    public float resolveTextWidth(float fontSize) {

        if (fontInstance == null || fontInstance.getWholeTextWidth() <= 0f)
            return 0f;

        return fontInstance.getWholeTextWidth() * fontSize / fontInstance.getHandle().getRasterPixelSize()
                + MenuSetting.FONT_FIT_PADDING_X_PIXELS * MenuSetting.FONT_FIT_PADDED_SIDES;
    }

    public ObjectArrayList<ElementInstance> getChildren() {
        return children;
    }

    public LayoutStruct getLayoutOverride() {
        return overrideLayoutStruct;
    }

    public Matrix4 getTransform() {
        return transform;
    }

    public float getComputedLeft() {
        return computedLeft;
    }

    public float getComputedTop() {
        return computedTop;
    }

    public float getComputedW() {
        return computedW;
    }

    public float getComputedH() {
        return computedH;
    }

    public boolean containsPoint(float x, float y) {
        return x >= computedLeft && x <= computedLeft + computedW && y >= computedTop && y <= computedTop + computedH;
    }

    public boolean hasSprite() {
        return spriteInstance != null;
    }

    public boolean hasFont() {
        return fontInstance != null;
    }

    public boolean hasChildren() {
        return !children.isEmpty();
    }

    public boolean hasRotation() {
        return rotation != 0f;
    }

    public String getText() {
        return textOverride != null ? textOverride : elementData.getText();
    }

    public PageTurnStruct getPageTurn() {
        return pageTurnStruct;
    }

    public float getMaskInsetLeft() {
        return maskInsetLeft;
    }

    public float getMaskInsetRight() {
        return maskInsetRight;
    }

    public TextFlowStruct getTextFlow() {
        return textFlowStruct;
    }

    public int getPage() {
        return page;
    }

    public int getCaret() {
        return caret;
    }

    public boolean isFlowed() {
        return elementData.getLineCount() > 1 || caret != EngineSetting.INDEX_NOT_FOUND;
    }

    public MenuColorStruct getColor() {
        return overrideMenuColorStruct != null ? overrideMenuColorStruct : elementData.getColor();
    }
}
package application.bootstrap.menupipeline.element;

import engine.root.DataPackage;

public class ElementData extends DataPackage {

    /*
     * Persistent element definition shared by every instance: layout, visuals, click and drag callbacks, hover and
     * parent hover colors, and an optional animation timeline sampled against the menu's clock. Masked stacked
     * containers scroll along their stack direction, and a label of several lines wraps its text over them.
     */

    // Identity
    private final String id;
    private final ElementType type;

    // Visuals
    private final String spriteName;
    private final String text;
    private final String fontName;
    private final String materialName;
    private final DimensionValueStruct fontSizeDimensionValueStruct;
    private final boolean explicitFontSize;
    private final MenuColorStruct colorMenuColorStruct;
    private final MenuColorStruct hoverMenuColorStruct;
    private final MenuColorStruct parentHoverMenuColorStruct;

    // Layout
    private final LayoutStruct layoutLayoutStruct;
    private final boolean mask;
    private final StackDirection stackDirection;
    private final DimensionValueStruct spacingDimensionValueStruct;
    private final TextAlign textAlign;
    private final int lineCount;

    // Expansion
    private final boolean startExpanded;

    // Animation
    private final ElementAnimationStruct animationElementAnimationStruct;

    // Callbacks
    private final String actionClass;
    private final String actionMethod;
    private final String actionArg;
    private final String onDragClass;
    private final String onDragMethod;
    private final String onDragArg;

    // Constructor \\

    public ElementData(
            String id,
            ElementType type,
            String spriteName,
            String text,
            String fontName,
            String materialName,
            DimensionValueStruct fontSizeDimensionValueStruct,
            boolean explicitFontSize,
            MenuColorStruct menuColorStruct,
            MenuColorStruct hoverMenuColorStruct,
            MenuColorStruct parentHoverMenuColorStruct,
            LayoutStruct layoutStruct,
            boolean mask,
            StackDirection stackDirection,
            DimensionValueStruct spacingDimensionValueStruct,
            TextAlign textAlign,
            int lineCount,
            boolean startExpanded,
            ElementAnimationStruct elementAnimationStruct,
            String actionClass,
            String actionMethod,
            String actionArg,
            String onDragClass,
            String onDragMethod,
            String onDragArg) {

        this.id = id;
        this.type = type;
        this.spriteName = spriteName;
        this.text = text;
        this.fontName = fontName;
        this.materialName = materialName;
        this.fontSizeDimensionValueStruct = fontSizeDimensionValueStruct;
        this.explicitFontSize = explicitFontSize;
        this.colorMenuColorStruct = menuColorStruct;
        this.hoverMenuColorStruct = hoverMenuColorStruct;
        this.parentHoverMenuColorStruct = parentHoverMenuColorStruct;
        this.layoutLayoutStruct = layoutStruct;
        this.mask = mask;
        this.stackDirection = stackDirection;
        this.spacingDimensionValueStruct = spacingDimensionValueStruct;
        this.textAlign = textAlign;
        this.lineCount = lineCount;
        this.startExpanded = startExpanded;
        this.animationElementAnimationStruct = elementAnimationStruct;
        this.actionClass = actionClass;
        this.actionMethod = actionMethod;
        this.actionArg = actionArg;
        this.onDragClass = onDragClass;
        this.onDragMethod = onDragMethod;
        this.onDragArg = onDragArg;
    }

    // Accessible \\

    public String getId() {
        return id;
    }

    public ElementType getType() {
        return type;
    }

    public String getSpriteName() {
        return spriteName;
    }

    public String getText() {
        return text;
    }

    public String getFontName() {
        return fontName;
    }

    public String getMaterialName() {
        return materialName;
    }

    public DimensionValueStruct getFontSize() {
        return fontSizeDimensionValueStruct;
    }

    public boolean hasExplicitFontSize() {
        return explicitFontSize;
    }

    public MenuColorStruct getColor() {
        return colorMenuColorStruct;
    }

    public MenuColorStruct getHoverColor() {
        return hoverMenuColorStruct;
    }

    public MenuColorStruct getParentHoverColor() {
        return parentHoverMenuColorStruct;
    }

    public LayoutStruct getLayout() {
        return layoutLayoutStruct;
    }

    public boolean isMask() {
        return mask;
    }

    public StackDirection getStackDirection() {
        return stackDirection;
    }

    public DimensionValueStruct getSpacing() {
        return spacingDimensionValueStruct;
    }

    public TextAlign getTextAlign() {
        return textAlign;
    }

    public int getLineCount() {
        return lineCount;
    }

    public boolean isStartExpanded() {
        return startExpanded;
    }

    public ElementAnimationStruct getAnimation() {
        return animationElementAnimationStruct;
    }

    public String getActionClass() {
        return actionClass;
    }

    public String getActionMethod() {
        return actionMethod;
    }

    public String getActionArg() {
        return actionArg;
    }

    public boolean hasAction() {
        return actionClass != null && actionMethod != null;
    }

    public String getOnDragClass() {
        return onDragClass;
    }

    public String getOnDragMethod() {
        return onDragMethod;
    }

    public String getOnDragArg() {
        return onDragArg;
    }

    public boolean hasOnDrag() {
        return onDragClass != null && onDragMethod != null;
    }

    public boolean hasSprite() {
        return spriteName != null;
    }

    public boolean hasFont() {
        return fontName != null;
    }

    public boolean hasMaterial() {
        return materialName != null;
    }

    public boolean hasHoverColor() {
        return hoverMenuColorStruct != null;
    }

    public boolean hasParentHoverColor() {
        return parentHoverMenuColorStruct != null;
    }

    public boolean hasAnimation() {
        return animationElementAnimationStruct != null;
    }

    public boolean isScrollable() {
        return mask && stackDirection != StackDirection.NONE;
    }
}
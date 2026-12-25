package application.bootstrap.menupipeline.font;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.texture.TextureHandle;
import application.bootstrap.shaderpipeline.uniforms.UniformAttributeStruct;
import application.bootstrap.shaderpipeline.uniforms.UniformStruct;
import engine.root.InstancePackage;
import engine.util.mathematics.vectors.Vector4;

public class FontInstance extends InstancePackage {

    /*
     * Per-label font state: its color material, a glyph layout rebuilt by setText() only when the text changes and cut
     * back to a width behind an ellipsis by fitWidth() only when that width changes, and screen-space instance data
     * rebuilt by prepareComposite() only when the layout, scale or position change, so a label drawn unchanged frame
     * after frame lays nothing out again.
     */

    // Internal
    private FontHandle fontHandle;
    private MaterialInstance materialInstance;
    private UniformAttributeStruct<Vector4> colorUniformAttributeStruct;

    // Layout
    private float[] glyphLayout;
    private int glyphCount;
    private String laidText;
    private float fittedWidth;

    // Instances
    private float[] instanceData;
    private int instanceDataVersion;

    // Transform Cache
    private float lastScreenX;
    private float lastScreenY;
    private float lastScale;
    private boolean textDirty;

    // Metrics
    private float textWidth;
    private float wholeTextWidth;
    private float textHeight;
    private float textBottom;
    private float textTop;

    // Color
    private Vector4 colorVector4;

    // Font Size
    private float fontSize;

    // Constructor \\

    @SuppressWarnings("unchecked")
    public void constructor(FontHandle fontHandle, MaterialInstance materialInstance) {

        // Internal
        this.fontHandle = fontHandle;
        this.materialInstance = materialInstance;

        // Layout
        this.glyphLayout = new float[0];
        this.fittedWidth = Float.NaN;

        // Instances
        this.instanceData = new float[0];

        // Transform Cache
        this.lastScreenX = Float.NaN;
        this.lastScreenY = Float.NaN;
        this.lastScale = Float.NaN;

        // Color
        this.colorVector4 = new Vector4(1f, 1f, 1f, 1f);

        // Font Size
        this.fontSize = MenuSetting.FONT_RASTER_SIZE;

        UniformStruct<?> colorUniformStruct = materialInstance.getUniform(ShaderSetting.SPRITE_COLOR_UNIFORM);

        if (colorUniformStruct == null)
            throwException("Uniform '" + ShaderSetting.SPRITE_COLOR_UNIFORM + "' not found in material '"
                    + materialInstance.getMaterialName() + "'");

        this.colorUniformAttributeStruct = (UniformAttributeStruct<Vector4>) colorUniformStruct.attribute();

        if (colorUniformAttributeStruct.getValue() instanceof Vector4 v)
            colorVector4.set(v.x, v.y, v.z, v.w);
    }

    // Text \\

    public void setText(String text) {

        if (text == null ? laidText == null : text.equals(laidText))
            return;

        layoutWhole(text);
    }

    private void layoutWhole(String text) {

        laidText = text;
        fittedWidth = Float.NaN;
        glyphCount = 0;
        textWidth = 0f;
        textHeight = 0f;
        textBottom = 0f;
        textTop = 0f;

        if (text == null || text.isEmpty()) {
            wholeTextWidth = 0f;
            textDirty = true;
            return;
        }

        int maxGlyphs = text.length() + MenuSetting.FONT_ELLIPSIS.length();

        if (glyphLayout.length < maxGlyphs * MenuSetting.FONT_FLOATS_PER_INSTANCE)
            glyphLayout = new float[maxGlyphs * MenuSetting.FONT_FLOATS_PER_INSTANCE];

        float cursorX = appendText(text, 0f);

        if (cursorX > 0f)
            cursorX -= letterSpacing();

        textWidth = cursorX;
        wholeTextWidth = cursorX;
        textDirty = true;
        lastScale = Float.NaN;
    }

    public void fitWidth(float maxWidth) {

        if (maxWidth == fittedWidth)
            return;

        if (textWidth < wholeTextWidth)
            layoutWhole(laidText);

        fittedWidth = maxWidth;

        if (textWidth <= maxWidth + MenuSetting.FONT_FIT_SLACK || glyphCount <= MenuSetting.FONT_ELLIPSIS.length())
            return;

        float letterSpacing = letterSpacing();
        float ellipsisWidth = measureText(MenuSetting.FONT_ELLIPSIS, letterSpacing);
        int kept = glyphCount;
        float cursorX;

        while (true) {

            int base = (kept - 1) * MenuSetting.FONT_FLOATS_PER_INSTANCE;

            cursorX =
                    glyphLayout[base + MenuSetting.FONT_GLYPH_X] + glyphLayout[base + MenuSetting.FONT_GLYPH_WIDTH]
                    + letterSpacing;

            if (kept == 1 || cursorX + ellipsisWidth <= maxWidth)
                break;

            kept--;
        }

        glyphCount = kept;
        textTop = 0f;
        textBottom = 0f;

        for (int i = 0; i < glyphCount; i++)
            spanGlyph(i);

        cursorX = appendText(MenuSetting.FONT_ELLIPSIS, cursorX);

        textWidth = cursorX > 0f ? cursorX - letterSpacing : 0f;
        textDirty = true;
        lastScale = Float.NaN;
    }

    private float appendText(String text, float cursorX) {

        float letterSpacing = letterSpacing();

        for (int i = 0; i < text.length();) {

            int codepoint = text.codePointAt(i);

            i += Character.charCount(codepoint);

            if (codepoint == ' ') {
                cursorX += spaceAdvance() + letterSpacing;
                continue;
            }

            GlyphMetricStruct glyphMetricStruct = fontHandle.getGlyph(codepoint);
            TextureHandle glyphTextureHandle = fontHandle.getGlyphHandle(codepoint);

            if (glyphMetricStruct == null || glyphTextureHandle == null || glyphMetricStruct.width <= 0
                    || glyphMetricStruct.height <= 0)
                continue;

            int base = glyphCount * MenuSetting.FONT_FLOATS_PER_INSTANCE;

            glyphLayout[base + MenuSetting.FONT_GLYPH_X] = cursorX + glyphMetricStruct.bearingX;
            glyphLayout[base + MenuSetting.FONT_GLYPH_Y] = glyphMetricStruct.bearingY - glyphMetricStruct.height;
            glyphLayout[base + MenuSetting.FONT_GLYPH_WIDTH] = glyphMetricStruct.width;
            glyphLayout[base + MenuSetting.FONT_GLYPH_HEIGHT] = glyphMetricStruct.height;
            glyphLayout[base + MenuSetting.FONT_GLYPH_U] = glyphTextureHandle.getU0();
            glyphLayout[base + MenuSetting.FONT_GLYPH_V] = glyphTextureHandle.getV0();
            glyphLayout[base + MenuSetting.FONT_GLYPH_U_SPAN] = glyphTextureHandle.getU1() - glyphTextureHandle.getU0();
            glyphLayout[base + MenuSetting.FONT_GLYPH_V_SPAN] = glyphTextureHandle.getV1() - glyphTextureHandle.getV0();

            spanGlyph(glyphCount);
            cursorX += glyphMetricStruct.advance + letterSpacing;
            glyphCount++;
        }

        textHeight = glyphCount > 0 ? textTop - textBottom : 0f;

        return cursorX;
    }

    private float measureText(String text, float letterSpacing) {

        float width = 0f;

        for (int i = 0; i < text.length();) {

            int codepoint = text.codePointAt(i);

            i += Character.charCount(codepoint);

            GlyphMetricStruct glyphMetricStruct = fontHandle.getGlyph(codepoint);

            if (codepoint == ' ')
                width += spaceAdvance() + letterSpacing;
            else if (glyphMetricStruct != null && fontHandle.getGlyphHandle(codepoint) != null)
                width += glyphMetricStruct.advance + letterSpacing;
        }

        return width;
    }

    private void spanGlyph(int glyph) {

        int base = glyph * MenuSetting.FONT_FLOATS_PER_INSTANCE;
        float glyphBottom = glyphLayout[base + MenuSetting.FONT_GLYPH_Y];
        float glyphTop = glyphBottom + glyphLayout[base + MenuSetting.FONT_GLYPH_HEIGHT];

        if (glyph == 0 || glyphBottom < textBottom)
            textBottom = glyphBottom;

        if (glyph == 0 || glyphTop > textTop)
            textTop = glyphTop;
    }

    private float letterSpacing() {
        return fontHandle.getRasterPixelSize() * MenuSetting.FONT_LETTER_SPACING_RATIO;
    }

    private float spaceAdvance() {

        GlyphMetricStruct spaceGlyphMetricStruct = fontHandle.getGlyph(' ');

        return spaceGlyphMetricStruct != null ? spaceGlyphMetricStruct.advance
                : fontHandle.getRasterPixelSize() * MenuSetting.FONT_SPACE_ADVANCE_RATIO;
    }

    // Composite Preparation \\

    public void prepareComposite(float screenX, float screenY, float scale) {

        if (!textDirty && screenX == lastScreenX && screenY == lastScreenY && scale == lastScale)
            return;

        if (instanceData.length < glyphCount * MenuSetting.FONT_FLOATS_PER_INSTANCE)
            instanceData = new float[glyphCount * MenuSetting.FONT_FLOATS_PER_INSTANCE];

        for (int i = 0; i < glyphCount; i++) {

            int idx = i * MenuSetting.FONT_FLOATS_PER_INSTANCE;

            instanceData[idx + MenuSetting.FONT_GLYPH_X] =
                    screenX + glyphLayout[idx + MenuSetting.FONT_GLYPH_X] * scale;
            instanceData[idx + MenuSetting.FONT_GLYPH_Y] =
                    screenY + glyphLayout[idx + MenuSetting.FONT_GLYPH_Y] * scale;
            instanceData[idx + MenuSetting.FONT_GLYPH_WIDTH] = glyphLayout[idx + MenuSetting.FONT_GLYPH_WIDTH] * scale;
            instanceData[idx + MenuSetting.FONT_GLYPH_HEIGHT] =
                    glyphLayout[idx + MenuSetting.FONT_GLYPH_HEIGHT] * scale;
            instanceData[idx + MenuSetting.FONT_GLYPH_U] = glyphLayout[idx + MenuSetting.FONT_GLYPH_U];
            instanceData[idx + MenuSetting.FONT_GLYPH_V] = glyphLayout[idx + MenuSetting.FONT_GLYPH_V];
            instanceData[idx + MenuSetting.FONT_GLYPH_U_SPAN] = glyphLayout[idx + MenuSetting.FONT_GLYPH_U_SPAN];
            instanceData[idx + MenuSetting.FONT_GLYPH_V_SPAN] = glyphLayout[idx + MenuSetting.FONT_GLYPH_V_SPAN];
        }

        lastScreenX = screenX;
        lastScreenY = screenY;
        lastScale = scale;
        textDirty = false;
        instanceDataVersion++;
    }

    // Color \\

    public void setColor(float r, float g, float b, float a) {

        if (colorVector4.x == r && colorVector4.y == g && colorVector4.z == b && colorVector4.w == a)
            return;

        colorVector4.set(r, g, b, a);
        colorUniformAttributeStruct.set(colorVector4);
    }

    public Vector4 getColor() {
        return colorVector4;
    }

    // Font Size \\

    public void setFontSize(float fontSize) {
        this.fontSize = fontSize;
    }

    public float getFontSize() {
        return fontSize;
    }

    // Accessible \\

    public FontHandle getHandle() {
        return fontHandle;
    }

    public MaterialInstance getMaterial() {
        return materialInstance;
    }

    public float[] getInstanceData() {
        return instanceData;
    }

    public int getGlyphCount() {
        return glyphCount;
    }

    public float getTextWidth() {
        return textWidth;
    }

    public float getWholeTextWidth() {
        return wholeTextWidth;
    }

    public float getTextHeight() {
        return textHeight;
    }

    public float getTextBottom() {
        return textBottom;
    }

    public boolean hasGlyphs() {
        return glyphCount > 0;
    }
}
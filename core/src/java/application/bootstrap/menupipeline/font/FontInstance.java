package application.bootstrap.menupipeline.font;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.PageTurnStruct;
import application.bootstrap.menupipeline.element.TextAlign;
import application.bootstrap.menupipeline.util.TypesetUtility;
import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.texture.TextureHandle;
import application.bootstrap.shaderpipeline.uniforms.UniformAttributeStruct;
import application.bootstrap.shaderpipeline.uniforms.UniformStruct;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.mathematics.vectors.Vector4;

public class FontInstance extends InstancePackage {

    /*
     * Per-label font state: its color material, a glyph layout rebuilt by setText() only when the text changes and cut
     * back to a width behind an ellipsis by fitWidth() only when that width changes, and screen-space instance data
     * rebuilt by prepareComposite() only when the layout, scale or position change, so a label drawn unchanged frame
     * after frame lays nothing out again. flowText() lays text over a label's lines instead: broken at spaces where the
     * width runs out, drawn smaller until it fits them, on baselines that stay put whatever letters stand on them, with
     * a caret, when the label has one, blinking over the text at the place typed text goes in, moving none of it.
     * layPage() lays one page of a long text already set in lines, and bendComposite() lays whatever was laid out on a
     * leaf being turned.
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

    // Flow
    private String flowedText;
    private float flowedWidth;
    private float flowedLineHeight;
    private float flowedFontSize;
    private float flowedMinFontSize;
    private int flowedCaret;
    private float flowedScale;

    // Page
    private TextFlowStruct pagedTextFlowStruct;
    private int pagedRevision;
    private int paged;

    // Caret
    private boolean caretLaid;
    private boolean caretMoved;
    private boolean caretShown;
    private float caretSince;

    // Instances
    private float[] instanceData;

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
        flowedText = null;
        pagedTextFlowStruct = null;
        caretLaid = false;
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

        reserveGlyphs(text.length() + MenuSetting.FONT_ELLIPSIS.length());

        float cursorX = appendText(text, 0, text.length(), 0f);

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
        float ellipsisWidth = measureText(MenuSetting.FONT_ELLIPSIS, 0, MenuSetting.FONT_ELLIPSIS.length());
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

        cursorX = appendText(MenuSetting.FONT_ELLIPSIS, 0, MenuSetting.FONT_ELLIPSIS.length(), cursorX);

        textWidth = cursorX > 0f ? cursorX - letterSpacing : 0f;
        textDirty = true;
        lastScale = Float.NaN;
    }

    private float appendText(String text, int start, int end, float cursorX) {

        float letterSpacing = letterSpacing();

        for (int i = start; i < end;) {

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

            writeGlyph(glyphMetricStruct, glyphTextureHandle, cursorX, 1f);
            spanGlyph(glyphCount);
            cursorX += glyphMetricStruct.advance + letterSpacing;
            glyphCount++;
        }

        textHeight = glyphCount > 0 ? textTop - textBottom : 0f;

        return cursorX;
    }

    private void writeGlyph(
            GlyphMetricStruct glyphMetricStruct,
            TextureHandle glyphTextureHandle,
            float cursorX,
            float scale) {

        int base = glyphCount * MenuSetting.FONT_FLOATS_PER_INSTANCE;

        glyphLayout[base + MenuSetting.FONT_GLYPH_X] = cursorX + glyphMetricStruct.bearingX * scale;
        glyphLayout[base + MenuSetting.FONT_GLYPH_Y] =
                (glyphMetricStruct.bearingY - glyphMetricStruct.height) * scale;
        glyphLayout[base + MenuSetting.FONT_GLYPH_WIDTH] = glyphMetricStruct.width * scale;
        glyphLayout[base + MenuSetting.FONT_GLYPH_HEIGHT] = glyphMetricStruct.height * scale;
        glyphLayout[base + MenuSetting.FONT_GLYPH_U] = glyphTextureHandle.getU0();
        glyphLayout[base + MenuSetting.FONT_GLYPH_V] = glyphTextureHandle.getV0();
        glyphLayout[base + MenuSetting.FONT_GLYPH_U_SPAN] = glyphTextureHandle.getU1() - glyphTextureHandle.getU0();
        glyphLayout[base + MenuSetting.FONT_GLYPH_V_SPAN] = glyphTextureHandle.getV1() - glyphTextureHandle.getV0();
    }

    private void reserveGlyphs(int maxGlyphs) {
        if (glyphLayout.length < maxGlyphs * MenuSetting.FONT_FLOATS_PER_INSTANCE)
            glyphLayout = new float[maxGlyphs * MenuSetting.FONT_FLOATS_PER_INSTANCE];
    }

    private float measureText(String text, int start, int end) {

        float width = 0f;

        for (int i = start; i < end;) {

            int codepoint = text.codePointAt(i);

            i += Character.charCount(codepoint);
            width += resolveAdvance(codepoint);
        }

        return width;
    }

    private float resolveAdvance(int codepoint) {

        if (codepoint == ' ')
            return spaceAdvance() + letterSpacing();

        GlyphMetricStruct glyphMetricStruct = fontHandle.getGlyph(codepoint);

        return glyphMetricStruct != null && fontHandle.getGlyphHandle(codepoint) != null
                ? glyphMetricStruct.advance + letterSpacing()
                : 0f;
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

    // Flow \\

    public float flowText(
            String text,
            float width,
            float lineHeight,
            float fontSize,
            float minFontSize,
            int lineCount,
            TextAlign textAlign,
            int caret) {

        if (text.equals(flowedText) && width == flowedWidth && lineHeight == flowedLineHeight
                && fontSize == flowedFontSize && minFontSize == flowedMinFontSize && caret == flowedCaret)
            return flowedScale;

        this.laidText = null;
        this.pagedTextFlowStruct = null;
        this.flowedText = text;
        this.flowedWidth = width;
        this.flowedLineHeight = lineHeight;
        this.flowedFontSize = fontSize;
        this.flowedMinFontSize = minFontSize;
        this.flowedCaret = caret;

        float minScale = minFontSize / fontHandle.getRasterPixelSize();
        float scale = Math.max(minScale, fontSize / fontHandle.getRasterPixelSize());

        while (scale > minScale && countLines(text, width / scale) > lineCount)
            scale = Math.max(minScale, scale * MenuSetting.FONT_FLOW_SHRINK);

        this.flowedScale = scale;
        layoutLines(text, width / scale, lineHeight / scale, lineCount, textAlign, caret);

        return scale;
    }

    private void layoutLines(
            String text,
            float width,
            float lineHeight,
            int lineCount,
            TextAlign textAlign,
            int caret) {

        glyphCount = 0;
        reserveGlyphs(text.length() + MenuSetting.FONT_ELLIPSIS.length() + 1);

        int spareLines = textAlign == TextAlign.CENTER ? lineCount - Math.min(lineCount, countLines(text, width)) : 0;
        float baseline =
                -lineHeight * (EngineSetting.HALF + spareLines * EngineSetting.HALF)
                - fontHandle.getRasterPixelSize() * MenuSetting.FONT_FLOW_BASELINE_DROP;
        float caretX = 0f;
        float caretY = baseline;
        int start = 0;

        for (int line = 0; line < lineCount; line++) {

            boolean last = line == lineCount - 1;
            int end = last ? text.length() : findLineEnd(text, start, width);
            float left = layoutLine(text, start, end, width, baseline - line * lineHeight, textAlign);

            if (caret >= start) {
                caretX = left + measureText(text, start, Math.min(caret, end));
                caretY = baseline - line * lineHeight;
            }

            if (end == text.length())
                break;

            start = text.charAt(end) == ' ' ? end + 1 : end;
        }

        layoutCaret(caret, caretX, caretY);
        textDirty = true;
    }

    private float layoutLine(String text, int start, int end, float width, float baseline, TextAlign textAlign) {

        int first = glyphCount;
        int kept = end;
        float lineWidth = measureText(text, start, end);

        if (lineWidth > width + letterSpacing()) {

            float ellipsisWidth = measureText(MenuSetting.FONT_ELLIPSIS, 0, MenuSetting.FONT_ELLIPSIS.length());

            while (kept > start && measureText(text, start, kept) + ellipsisWidth > width)
                kept--;

            lineWidth = measureText(text, start, kept) + ellipsisWidth;
        }

        float left = switch (textAlign) {
            case LEFT -> 0f;
            case CENTER -> Math.max(0f, width - lineWidth) * EngineSetting.HALF;
            case RIGHT -> Math.max(0f, width - lineWidth);
        };
        float cursorX = appendText(text, start, kept, left);

        if (kept < end)
            appendText(MenuSetting.FONT_ELLIPSIS, 0, MenuSetting.FONT_ELLIPSIS.length(), cursorX);

        for (int i = first; i < glyphCount; i++)
            glyphLayout[i * MenuSetting.FONT_FLOATS_PER_INSTANCE + MenuSetting.FONT_GLYPH_Y] += baseline;

        return left;
    }

    private int countLines(String text, float width) {

        int lines = 1;
        int end = findLineEnd(text, 0, width);

        while (end < text.length()) {
            end = findLineEnd(text, text.charAt(end) == ' ' ? end + 1 : end, width);
            lines++;
        }

        return lines;
    }

    private int findLineEnd(String text, int start, float width) {

        int space = EngineSetting.INDEX_NOT_FOUND;
        float cursorX = 0f;

        for (int i = start; i < text.length(); i++) {

            char character = text.charAt(i);

            cursorX += resolveAdvance(character);

            if (character == ' ')
                space = i;
            else if (cursorX > width + letterSpacing() && i > start)
                return space != EngineSetting.INDEX_NOT_FOUND ? space : i;
        }

        return text.length();
    }

    // Page \\

    public void layPage(TextFlowStruct textFlowStruct, int page) {

        if (textFlowStruct == pagedTextFlowStruct && textFlowStruct.getRevision() == pagedRevision && page == paged)
            return;

        this.laidText = null;
        this.flowedText = null;
        this.pagedTextFlowStruct = textFlowStruct;
        this.pagedRevision = textFlowStruct.getRevision();
        this.paged = page;
        this.glyphCount = 0;
        this.caretLaid = false;
        this.textDirty = true;

        int first = page * textFlowStruct.getLinesPerPage();
        int last = Math.min(first + textFlowStruct.getLinesPerPage(), textFlowStruct.getLineCount());

        if (first >= last)
            return;

        reserveGlyphs(textFlowStruct.getEnd(last - 1) - textFlowStruct.getStart(first));

        for (int line = first; line < last; line++)
            layPageLine(textFlowStruct, line, -textFlowStruct.getLineHeight() * (line - first + EngineSetting.HALF)
                    - fontHandle.getRasterPixelSize() * MenuSetting.FONT_FLOW_BASELINE_DROP);
    }

    private void layPageLine(TextFlowStruct textFlowStruct, int line, float baseline) {

        String text = textFlowStruct.getText();
        float scale = textFlowStruct.getScale(line);
        float cursorX = textFlowStruct.getLeft(line);
        boolean italic = textFlowStruct.isItalic(line);

        for (int i = textFlowStruct.getStart(line); i < textFlowStruct.getEnd(line); i++) {

            char character = text.charAt(i);

            if (character == MenuSetting.TYPESET_MARK_ITALIC) {
                italic = !italic;
                continue;
            }

            int glyph = fontHandle.resolveGlyph(character, italic);
            TextureHandle glyphTextureHandle = fontHandle.getGlyphHandle(glyph);

            if (character != ' ' && glyphTextureHandle != null) {
                writeGlyph(fontHandle.getGlyph(glyph), glyphTextureHandle, cursorX, scale);
                glyphLayout[glyphCount * MenuSetting.FONT_FLOATS_PER_INSTANCE + MenuSetting.FONT_GLYPH_Y] += baseline;
                glyphCount++;
            }

            cursorX += TypesetUtility.measure(fontHandle, character, italic) * scale
                    + (character == ' ' ? textFlowStruct.getSpaceWidening(line) : 0f);
        }
    }

    // Caret \\

    private void layoutCaret(int caret, float caretX, float caretY) {

        GlyphMetricStruct glyphMetricStruct = fontHandle.getGlyph(MenuSetting.FONT_CARET);
        TextureHandle glyphTextureHandle = fontHandle.getGlyphHandle(MenuSetting.FONT_CARET);

        this.caretLaid = caret != EngineSetting.INDEX_NOT_FOUND && glyphMetricStruct != null
                && glyphTextureHandle != null;
        this.caretMoved = true;

        if (!caretLaid)
            return;

        int base = glyphCount * MenuSetting.FONT_FLOATS_PER_INSTANCE;
        float caretWidth = glyphMetricStruct.width * MenuSetting.FONT_CARET_WIDEN;

        writeGlyph(glyphMetricStruct, glyphTextureHandle, caretX, 1f);
        glyphLayout[base + MenuSetting.FONT_GLYPH_X] = caretX - caretWidth * EngineSetting.HALF - letterSpacing();
        glyphLayout[base + MenuSetting.FONT_GLYPH_WIDTH] = caretWidth;
        glyphLayout[base + MenuSetting.FONT_GLYPH_Y] += caretY;
    }

    public void blinkCaret(float elapsed) {

        if (caretMoved || elapsed < caretSince)
            this.caretSince = elapsed;

        this.caretMoved = false;
        this.caretShown = caretLaid
                && (int) ((elapsed - caretSince) / MenuSetting.CARET_BLINK_SECONDS) % MenuSetting.CARET_BLINK_PHASES
                == 0;
    }

    // Composite Preparation \\

    public void prepareComposite(float screenX, float screenY, float scale) {

        if (!textDirty && screenX == lastScreenX && screenY == lastScreenY && scale == lastScale)
            return;

        int laidGlyphs = reserveInstances();

        for (int i = 0; i < laidGlyphs; i++) {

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
    }

    public void bendComposite(float screenX, float screenY, float scale, PageTurnStruct pageTurnStruct) {

        prepareComposite(screenX, screenY, scale);

        for (int i = 0; i < glyphCount; i++) {

            int idx = i * MenuSetting.FONT_FLOATS_PER_INSTANCE;
            float bottom = instanceData[idx + MenuSetting.FONT_GLYPH_Y];

            pageTurnStruct.place(instanceData[idx + MenuSetting.FONT_GLYPH_X]);
            instanceData[idx + MenuSetting.FONT_GLYPH_X] = pageTurnStruct.getPlacedX();
            instanceData[idx + MenuSetting.FONT_GLYPH_Y] = pageTurnStruct.raise(bottom);
            instanceData[idx + MenuSetting.FONT_GLYPH_WIDTH] *= pageTurnStruct.getNarrowing();
            instanceData[idx + MenuSetting.FONT_GLYPH_HEIGHT] *= pageTurnStruct.getEnlarging();
        }

        this.textDirty = true;
    }

    private int reserveInstances() {

        int laidGlyphs = glyphCount + (caretLaid ? 1 : 0);

        if (instanceData.length < laidGlyphs * MenuSetting.FONT_FLOATS_PER_INSTANCE)
            instanceData = new float[laidGlyphs * MenuSetting.FONT_FLOATS_PER_INSTANCE];

        return laidGlyphs;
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
        return caretLaid && caretShown ? glyphCount + 1 : glyphCount;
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
        return getGlyphCount() > 0;
    }
}

package application.bootstrap.menupipeline.util;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.font.FontHandle;
import application.bootstrap.menupipeline.font.GlyphMetricStruct;
import application.bootstrap.menupipeline.font.TextFlowStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class TypesetUtility extends EngineUtility {

    /*
     * Sets a long text in lines over pages. Every line of the text is a paragraph, and its first character may mark
     * what it is: a heading, a centred line, the name of whoever speaks next, or verse, set in as far as it has marks
     * and running on further in where it is too long. One without a mark is prose, its first line set in after another
     * of prose and its lines widened to both edges. An empty one is a gap, never at the top of a page. A heading and a
     * name keep the lines after them on the same page. A pair of italic marks stands round whatever is italic.
     */

    // Flow \\

    public static void flow(
            FontHandle fontHandle,
            String text,
            float pageWidth,
            int linesPerPage,
            TextFlowStruct textFlowStruct) {

        int start = 0;
        boolean afterProse = false;

        textFlowStruct.begin(
                text, pageWidth, fontHandle.getRasterPixelSize() * MenuSetting.TYPESET_LINE_SPACING, linesPerPage);

        while (start < text.length()) {

            int newline = text.indexOf('\n', start);
            int end = newline == EngineSetting.INDEX_NOT_FOUND ? text.length() : newline;

            afterProse = flowParagraph(fontHandle, textFlowStruct, start, end, afterProse);
            start = end + 1;
        }
    }

    private static boolean flowParagraph(
            FontHandle fontHandle,
            TextFlowStruct textFlowStruct,
            int start,
            int end,
            boolean afterProse) {

        float em = fontHandle.getRasterPixelSize();

        if (start == end) {
            addGap(textFlowStruct, start);
            return false;
        }

        switch (textFlowStruct.getText().charAt(start)) {
            case MenuSetting.TYPESET_MARK_HEADING -> {
                keepRows(textFlowStruct, start, MenuSetting.TYPESET_HEADING_ROWS);
                addGap(textFlowStruct, start);
                flowLines(fontHandle, textFlowStruct, start + 1, end, 0f, 0f, MenuSetting.TYPESET_HEADING_SCALE,
                        true, false);
                addGap(textFlowStruct, end);
            }
            case MenuSetting.TYPESET_MARK_CENTER ->
                    flowLines(fontHandle, textFlowStruct, start + 1, end, 0f, 0f, 1f, true, false);
            case MenuSetting.TYPESET_MARK_SPEAKER -> {
                keepRows(textFlowStruct, start, MenuSetting.TYPESET_SPEAKER_ROWS);
                flowLines(fontHandle, textFlowStruct, start + 1, end, 0f, 0f, 1f, false, false);
            }
            case MenuSetting.TYPESET_MARK_INDENT -> flowVerse(fontHandle, textFlowStruct, start, end);
            default -> {
                flowLines(fontHandle, textFlowStruct, start, end,
                        afterProse ? em * MenuSetting.TYPESET_PARAGRAPH_INDENT_RATIO : 0f, 0f, 1f, false, true);
                return true;
            }
        }

        return false;
    }

    private static void flowVerse(FontHandle fontHandle, TextFlowStruct textFlowStruct, int start, int end) {

        float em = fontHandle.getRasterPixelSize();
        int first = start;

        while (first < end && textFlowStruct.getText().charAt(first) == MenuSetting.TYPESET_MARK_INDENT)
            first++;

        float indent = (first - start) * em * MenuSetting.TYPESET_VERSE_INDENT_RATIO;

        flowLines(fontHandle, textFlowStruct, first, end, indent,
                indent + em * MenuSetting.TYPESET_TURNOVER_INDENT_RATIO, 1f, false, false);
    }

    // Lines \\

    private static void flowLines(
            FontHandle fontHandle,
            TextFlowStruct textFlowStruct,
            int start,
            int end,
            float firstIndent,
            float indent,
            float scale,
            boolean centred,
            boolean justified) {

        String text = textFlowStruct.getText();
        float pageWidth = textFlowStruct.getPageWidth();
        float left = firstIndent;
        boolean italic = false;
        int lineStart = start;

        while (lineStart < end) {

            boolean startItalic = italic;
            float width = 0f;
            int spaces = 0;
            int breakEnd = EngineSetting.INDEX_NOT_FOUND;
            int breakNext = lineStart;
            float breakWidth = 0f;
            int breakSpaces = 0;
            boolean breakItalic = italic;
            int i = lineStart;

            for (; i < end; i++) {

                char character = text.charAt(i);

                if (character == MenuSetting.TYPESET_MARK_ITALIC) {
                    italic = !italic;
                    continue;
                }

                float advance = measure(fontHandle, character, italic) * scale;

                if (character == ' ') {
                    breakEnd = i;
                    breakNext = i + 1;
                    breakWidth = width;
                    breakSpaces = spaces;
                    breakItalic = italic;
                    spaces++;
                }
                else if (left + width + advance > pageWidth && i > lineStart)
                    break;

                width += advance;

                if (character == MenuSetting.TYPESET_BREAK_DASH || character == MenuSetting.TYPESET_BREAK_HYPHEN) {
                    breakEnd = i + 1;
                    breakNext = i + 1;
                    breakWidth = width;
                    breakSpaces = spaces;
                    breakItalic = italic;
                }
            }

            boolean last = i == end;

            if (last || breakEnd == EngineSetting.INDEX_NOT_FOUND) {
                breakEnd = i;
                breakNext = i;
                breakWidth = width;
                breakSpaces = spaces;
                breakItalic = italic;
            }

            float spare = Math.max(0f, pageWidth - left - breakWidth);

            textFlowStruct.addLine(
                    lineStart, breakEnd,
                    centred ? spare * EngineSetting.HALF : left,
                    justified && !last && breakSpaces > 0 ? spare / breakSpaces : 0f,
                    scale, startItalic);

            if (scale > 1f && !last)
                addGap(textFlowStruct, breakNext);

            italic = breakItalic;
            lineStart = breakNext;
            left = indent;
        }
    }

    public static float measure(FontHandle fontHandle, char character, boolean italic) {

        GlyphMetricStruct glyphMetricStruct = fontHandle.getGlyph(fontHandle.resolveGlyph(character, italic));

        return glyphMetricStruct == null ? 0f
                : glyphMetricStruct.advance
                        + fontHandle.getRasterPixelSize() * MenuSetting.TYPESET_LETTER_SPACING_RATIO;
    }

    // Gaps \\

    private static void addGap(TextFlowStruct textFlowStruct, int character) {
        if (textFlowStruct.getLineCount() % textFlowStruct.getLinesPerPage() != 0)
            textFlowStruct.addLine(character, character, 0f, 0f, 1f, false);
    }

    private static void keepRows(TextFlowStruct textFlowStruct, int character, int rows) {

        int linesPerPage = textFlowStruct.getLinesPerPage();

        if (linesPerPage - textFlowStruct.getLineCount() % linesPerPage < rows)
            while (textFlowStruct.getLineCount() % linesPerPage != 0)
                textFlowStruct.addLine(character, character, 0f, 0f, 1f, false);
    }
}

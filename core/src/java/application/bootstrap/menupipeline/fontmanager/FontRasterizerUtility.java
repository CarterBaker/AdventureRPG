package application.bootstrap.menupipeline.fontmanager;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;

import application.bootstrap.menupipeline.font.FontTileData;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class FontRasterizerUtility extends EngineUtility {

    /*
     * Rasterizes a TTF/OTF font file into per-glyph FontTileData instances using AWT, one for every character of the
     * set the font has. Each tile holds the rendered glyph image, as wide as its ink where that leans past the room it
     * advances by, and the metrics needed to build the GlyphMetricStruct table after atlas packing. Package-private —
     * only FontBuilder may call these.
     */

    // Rasterize \\

    static void rasterize(
            File fontFile,
            int size,
            String charset,
            int glyphOffset,
            FontBuilder fontBuilder,
            ObjectArrayList<FontTileData> tiles) {

        Font awtFont = loadFont(fontFile, size);
        BufferedImage scratch = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D scratchG = scratch.createGraphics();

        scratchG.setFont(awtFont);

        FontMetrics metrics = scratchG.getFontMetrics();

        for (int i = 0; i < charset.length(); i++) {

            char c = charset.charAt(i);

            if (!awtFont.canDisplay(c))
                continue;

            String glyph = String.valueOf(c);
            int advance = metrics.charWidth(c);
            Rectangle2D ink = awtFont.createGlyphVector(metrics.getFontRenderContext(), glyph).getVisualBounds();
            int bearingX = Math.min(0, (int) Math.floor(ink.getMinX()));
            int gw = Math.max(1, Math.max(advance, (int) Math.ceil(ink.getMaxX())) - bearingX);
            int gh = Math.max(1, metrics.getAscent() + metrics.getDescent());

            BufferedImage glyphImage = new BufferedImage(gw, gh, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = glyphImage.createGraphics();

            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(awtFont);
            g.setColor(Color.WHITE);
            g.drawString(glyph, -bearingX, metrics.getAscent());
            g.dispose();

            FontTileData fontTileData = fontBuilder.createFontTile();

            fontTileData.constructor(c + glyphOffset, glyphImage, bearingX, metrics.getAscent(), advance);
            tiles.add(fontTileData);
        }

        scratchG.dispose();
    }

    // Utility \\

    private static Font loadFont(File fontFile, int size) {
        try {
            Font base = Font.createFont(Font.TRUETYPE_FONT, fontFile);
            return base.deriveFont(Font.PLAIN, (float) size);
        } catch (Exception e) {
            throwException("Failed to load font file: " + fontFile.getAbsolutePath(), e);
            return null;
        }
    }
}
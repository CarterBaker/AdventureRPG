package application.bootstrap.imagepipeline.imagemanager;

import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.brushpipeline.brush.BrushHandle;
import application.bootstrap.brushpipeline.util.BrushField;
import application.bootstrap.brushpipeline.util.BrushUtility;
import application.bootstrap.imagepipeline.imagebrush.ImageBrushStruct;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imageregion.ImageRegionStruct;
import application.bootstrap.imagepipeline.util.ImageColorUtility;
import engine.assets.image.Pixmap;
import engine.graphics.color.PackedColorUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class ImageEditBranch extends BranchPackage {

    /*
     * Performs every change to an image's pixels. A stroke stamps its brush's
     * tip around a pixel, each covered pixel taken by the stroke's strength
     * scaled by how much of the tip covers it, and only the tip's density of
     * them touched, stamping along its path once every spacing and keeping the
     * gap from one drag to the next. Paint lays the stroke's color down, Smooth
     * softens toward the pixel's square, Swirl turns the tip's pixels about its
     * centre by the stroke's twist and Scatter shuffles them; Raise and Lower
     * move every channel up or down by the strength's share of a few levels,
     * the fraction of a level dithered so light strokes still build. Where
     * the image blends, strength fades a pixel toward what it takes; where it
     * does not,
     * strength is the chance the pixel takes it whole, Smooth takes the
     * commonest color around and Scatter only moves colors, so no color the
     * image could not hold is ever written. A fill floods the four-connected
     * run of one color. Coordinates wrap on an image whose edges wrap and are
     * clipped on any other; on a cube map image they are read on the plane of
     * the face an edit is anchored on, run on past its edges onto the faces
     * beyond, and a stroke from one face to another is drawn on the plane of
     * the face it leaves, so a brush crosses every seam as one stroke. Every pixel that actually changes is recorded for
     * undo and grows the caller's region.
     */

    // Internal
    private ImageHistoryBranch imageHistoryBranch;

    // Scratch
    private IntArrayList fillStack;
    private IntArrayList tipPixels;
    private int[] neighbourColors;
    private int[] neighbourCounts;
    private int randomState;

    // Base \\

    @Override
    protected void create() {

        int side = EngineSetting.IMAGE_SMOOTH_REACH_PIXELS * 2 + 1;

        this.fillStack = new IntArrayList();
        this.tipPixels = new IntArrayList();
        this.neighbourColors = new int[side * side];
        this.neighbourCounts = new int[side * side];
        this.randomState = EngineSetting.IMAGE_BRUSH_RANDOM_SEED;
    }

    @Override
    protected void get() {
        this.imageHistoryBranch = get(ImageHistoryBranch.class);
    }

    // Brush \\

    // A stamp every spacing from where the stroke stands toward a pixel, the stroke left on its last stamp; on a cube
    // map image the pixel is laid on the plane of the face the stroke stands on, and each stamp put on the pixel it
    // truly is
    void stroke(
            ImageDocumentInstance document,
            int toX,
            int toY,
            ImageBrushStruct brush,
            ImageRegionStruct region) {

        int fromX = document.getStrokeX();
        int fromY = document.getStrokeY();
        int targetX = toX;
        int targetY = toY;

        if (document.isCube()) {

            if (!unfoldOntoStroke(document, toX, toY)) {
                stamp(document, toX, toY, brush, region);
                document.moveStroke(toX, toY);
                return;
            }

            targetX = (int) Math.floor(document.getCubeTexel().getX()) + document.getAnchorFace()
                    * document.getCubeFaceTexels();
            targetY = (int) Math.floor(document.getCubeTexel().getY());
        }

        float length = (float) Math.hypot(targetX - fromX, targetY - fromY);
        float spacing = BrushUtility.resolveSpacing(brush.getBrush(), brush.getRadius());
        int stamps = (int) (length / spacing);

        for (int i = 1; i <= stamps; i++) {

            float t = i * spacing / length;
            int x = Math.round(fromX + (targetX - fromX) * t);
            int y = Math.round(fromY + (targetY - fromY) * t);
            int index = toStrokePixel(document, fromX, x, y);

            if (index == EngineSetting.INDEX_NOT_FOUND)
                continue;

            int pixelX = index % document.getWidth();
            int pixelY = index / document.getWidth();

            stamp(document, pixelX, pixelY, brush, region);
            document.moveStroke(pixelX, pixelY);
        }
    }

    // The pixel a stroke reaches laid on the plane of the face the stroke stands on, left in the document's texel
    private boolean unfoldOntoStroke(ImageDocumentInstance document, int toX, int toY) {

        document.anchorCube(document.getStrokeX());

        return GlobeUtility.unfoldImageTexel(
                document.getCubeFaceTexels(),
                document.getAnchorFace(),
                toX + EngineSetting.PIXEL_CENTER_OFFSET,
                toY + EngineSetting.PIXEL_CENTER_OFFSET,
                document.getCubeDirection(),
                document.getCubeTexel());
    }

    // A point along a stroke as the pixel it truly is, read on the plane of the face the stroke left from
    private int toStrokePixel(ImageDocumentInstance document, int fromX, int x, int y) {

        document.anchorCube(fromX);

        return toPixelIndex(document, x, y);
    }

    // A moving stroke reads the tip's pixels before any is written, so Swirl and Scatter move what was there
    void stamp(
            ImageDocumentInstance document,
            int centerX,
            int centerY,
            ImageBrushStruct brush,
            ImageRegionStruct region) {

        BrushHandle tip = brush.getBrush();
        int radius = brush.getRadius();
        float reach = radius + EngineSetting.IMAGE_BRUSH_EDGE_PIXELS;
        float density = tip.getValue(BrushField.DENSITY);

        document.anchorCube(centerX);

        if (brush.getStroke().isMoving())
            captureTip(document, centerX, centerY, radius);

        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {

                float strength = BrushUtility.resolveCoverage(tip, dx, -dy, reach) * brush.getStrength();

                if (strength <= 0f || nextRandom() >= density)
                    continue;

                int x = centerX + dx;
                int y = centerY + dy;

                writePixel(document, x, y, resolveColor(document, brush, x, y, dx, dy, strength), region);
            }
        }
    }

    private void captureTip(ImageDocumentInstance document, int centerX, int centerY, int radius) {

        tipPixels.clear();

        for (int dy = -radius; dy <= radius; dy++)
            for (int dx = -radius; dx <= radius; dx++)
                tipPixels.add(readPixel(document, centerX + dx, centerY + dy));
    }

    private int resolveColor(
            ImageDocumentInstance document,
            ImageBrushStruct brush,
            int x,
            int y,
            int dx,
            int dy,
            float strength) {

        int before = readPixel(document, x, y);
        boolean blending = brush.isBlending();

        return switch (brush.getStroke()) {
            case PAINT -> brush.isTransparent()
                    ? ImageColorUtility.over(before, brush.getColor(), strength)
                    : blend(before, brush.getColor(), strength, blending);
            case ERASE -> brush.isTransparent()
                    ? ImageColorUtility.wear(before, strength)
                    : blend(before, brush.getColor(), strength, blending);
            case SMOOTH -> blend(
                    before,
                    blending ? averagePixel(document, x, y) : commonestPixel(document, x, y),
                    strength,
                    blending);
            case SWIRL -> swirlPixel(document, brush, x - dx, y - dy, dx, dy, strength);
            case SCATTER -> blend(before, tipPixels.getInt(randomIndex(tipPixels.size())), strength, false);
            case RAISE -> shiftPixel(before, strength, blending);
            case LOWER -> shiftPixel(before, -strength, blending);
            case RELIEF -> reliefPixel(before, brush, dx, dy);
        };
    }

    // A tangent-space normal bent by the slope of the bump the tip presses, read off the tip's coverage either side
    // of the pixel and scaled by its radius, so a wide tip raises a broad bump; added in slope space and laid back
    // as a unit normal, its alpha kept
    private int reliefPixel(int before, ImageBrushStruct brush, int dx, int dy) {

        BrushHandle tip = brush.getBrush();
        float reach = brush.getRadius() + EngineSetting.IMAGE_BRUSH_EDGE_PIXELS;
        float scale = brush.getRelief() * brush.getStrength() * brush.getRadius() * EngineSetting.IMAGE_RELIEF_SLOPE;
        float slopeX = (BrushUtility.resolveCoverage(tip, dx + 1, -dy, reach)
                - BrushUtility.resolveCoverage(tip, dx - 1, -dy, reach)) * 0.5f * scale;
        float slopeY = (BrushUtility.resolveCoverage(tip, dx, 1 - dy, reach)
                - BrushUtility.resolveCoverage(tip, dx, -1 - dy, reach)) * 0.5f * scale * brush.getReliefGreen();
        float nx = ImageColorUtility.toChannel(before, 0) / EngineSetting.COLOR_CHANNEL_BYTE_MAX * 2f - 1f;
        float ny = ImageColorUtility.toChannel(before, 1) / EngineSetting.COLOR_CHANNEL_BYTE_MAX * 2f - 1f;
        float nz = Math.max(ImageColorUtility.toChannel(before, 2) / EngineSetting.COLOR_CHANNEL_BYTE_MAX * 2f - 1f,
                EngineSetting.IMAGE_RELIEF_MIN_Z);
        float sx = nx / nz - slopeX;
        float sy = ny / nz - slopeY;
        float length = (float) Math.sqrt(sx * sx + sy * sy + 1f);

        return (PackedColorUtility.pack(
                toNormalChannel(sx / length),
                toNormalChannel(sy / length),
                toNormalChannel(1f / length)) << Byte.SIZE)
                | (before & EngineSetting.PACKED_COLOR_CHANNEL_MASK);
    }

    private int toNormalChannel(float component) {
        return Math.round((component * 0.5f + 0.5f) * EngineSetting.COLOR_CHANNEL_BYTE_MAX);
    }

    // Every channel moved by a share of the raise levels and held to its range, the fraction of a level taken with
    // that chance; the alpha kept, and an image that cannot blend left as it is
    private int shiftPixel(int before, float share, boolean blending) {

        if (!blending)
            return before;

        float levels = share * EngineSetting.IMAGE_RAISE_LEVELS;
        int whole = (int) Math.floor(levels);
        int shift = whole + (nextRandom() < levels - whole ? 1 : 0);
        int color = before >>> Byte.SIZE;

        return (PackedColorUtility.pack(
                PackedColorUtility.red(color) + shift,
                PackedColorUtility.green(color) + shift,
                PackedColorUtility.blue(color) + shift) << Byte.SIZE)
                | (before & EngineSetting.PACKED_COLOR_CHANNEL_MASK);
    }

    // Faded by strength where the image blends, otherwise taken whole with strength as its chance
    private int blend(int before, int target, float strength, boolean blending) {

        if (!blending)
            return nextRandom() < strength ? target : before;

        return (PackedColorUtility.mix(before >>> Byte.SIZE, target >>> Byte.SIZE, strength) << Byte.SIZE)
                | (before & EngineSetting.PACKED_COLOR_CHANNEL_MASK);
    }

    // The pixel the tip's twist carries here, turned further the stronger the tip is at this pixel
    private int swirlPixel(
            ImageDocumentInstance document,
            ImageBrushStruct brush,
            int centerX,
            int centerY,
            int dx,
            int dy,
            float strength) {

        double angle = -Math.toRadians(brush.getTwist()) * strength;
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        int sourceX = (int) Math.round(dx * cos - dy * sin);
        int sourceY = (int) Math.round(dx * sin + dy * cos);
        int radius = brush.getRadius();

        if (Math.abs(sourceX) <= radius && Math.abs(sourceY) <= radius)
            return readTip(radius, sourceX, sourceY);

        return readPixel(document, centerX + sourceX, centerY + sourceY);
    }

    private int readTip(int radius, int dx, int dy) {
        return tipPixels.getInt((dy + radius) * (radius * 2 + 1) + dx + radius);
    }

    // Each color channel averaged over the pixel's square, keeping the pixel's own alpha; pixels are RGBA8888
    private int averagePixel(ImageDocumentInstance document, int x, int y) {

        int reach = EngineSetting.IMAGE_SMOOTH_REACH_PIXELS;
        float red = 0f;
        float green = 0f;
        float blue = 0f;
        int count = 0;

        for (int dy = -reach; dy <= reach; dy++) {
            for (int dx = -reach; dx <= reach; dx++) {

                int color = readPixel(document, x + dx, y + dy) >>> Byte.SIZE;

                red += PackedColorUtility.red(color);
                green += PackedColorUtility.green(color);
                blue += PackedColorUtility.blue(color);
                count++;
            }
        }

        return (PackedColorUtility.pack(red / count, green / count, blue / count) << Byte.SIZE)
                | (readPixel(document, x, y) & EngineSetting.PACKED_COLOR_CHANNEL_MASK);
    }

    // The color found most often in the pixel's square, the pixel's own winning a tie
    private int commonestPixel(ImageDocumentInstance document, int x, int y) {

        int reach = EngineSetting.IMAGE_SMOOTH_REACH_PIXELS;
        int own = readPixel(document, x, y);
        int distinct = 0;
        int commonest = own;
        int commonestCount = 0;

        for (int dy = -reach; dy <= reach; dy++) {
            for (int dx = -reach; dx <= reach; dx++) {

                int color = readPixel(document, x + dx, y + dy);
                int slot = 0;

                while (slot < distinct && neighbourColors[slot] != color)
                    slot++;

                if (slot == distinct) {
                    neighbourColors[distinct] = color;
                    neighbourCounts[distinct++] = 0;
                }

                int count = ++neighbourCounts[slot];

                if (count > commonestCount || (count == commonestCount && color == own)) {
                    commonest = color;
                    commonestCount = count;
                }
            }
        }

        return commonest;
    }

    // Random \\

    // A xorshift step, uniform in [0, 1); brushes need no stronger randomness and allocate nothing
    private float nextRandom() {

        randomState ^= randomState << 13;
        randomState ^= randomState >>> 17;
        randomState ^= randomState << 5;

        return (randomState >>> Byte.SIZE) * EngineSetting.IMAGE_BRUSH_RANDOM_SCALE;
    }

    private int randomIndex(int size) {
        return Math.min(size - 1, (int) (nextRandom() * size));
    }

    // Fill \\

    void fill(ImageDocumentInstance document, int x, int y, int color, ImageRegionStruct region) {

        document.anchorCube(x);

        int start = toPixelIndex(document, x, y);

        if (start == EngineSetting.INDEX_NOT_FOUND)
            return;

        int width = document.getWidth();
        Pixmap pixmap = document.getPixmap();
        int target = pixmap.getPixel(start % width, start / width);

        if (target == color)
            return;

        fillStack.clear();
        fillStack.add(start);

        while (!fillStack.isEmpty()) {

            int index = fillStack.popInt();
            int pixelX = index % width;
            int pixelY = index / width;

            if (pixmap.getPixel(pixelX, pixelY) != target)
                continue;

            writePixel(document, pixelX, pixelY, color, region);
            document.anchorCube(pixelX);
            pushFillNeighbor(document, pixelX + 1, pixelY, target);
            pushFillNeighbor(document, pixelX - 1, pixelY, target);
            pushFillNeighbor(document, pixelX, pixelY + 1, target);
            pushFillNeighbor(document, pixelX, pixelY - 1, target);
        }
    }

    private void pushFillNeighbor(ImageDocumentInstance document, int x, int y, int target) {

        int index = toPixelIndex(document, x, y);

        if (index != EngineSetting.INDEX_NOT_FOUND
                && document.getPixmap().getPixel(index % document.getWidth(), index / document.getWidth()) == target)
            fillStack.add(index);
    }

    // Pixels \\

    // A picture pressed over the image, its centre at the point, sized by the scale and turned by the angle in
    // degrees, each pixel laid over what lies beneath by its own alpha, nearest pixel
    void press(
            ImageDocumentInstance document,
            Pixmap picture,
            int centerX,
            int centerY,
            float scale,
            float turnDegrees,
            ImageRegionStruct region) {

        document.anchorCube(centerX);

        float radians = (float) Math.toRadians(turnDegrees);
        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);
        float halfWidth = picture.getWidth() * 0.5f;
        float halfHeight = picture.getHeight() * 0.5f;
        int reach = (int) Math.ceil(Math.sqrt(halfWidth * halfWidth + halfHeight * halfHeight) * scale);

        for (int y = centerY - reach; y <= centerY + reach; y++)
            for (int x = centerX - reach; x <= centerX + reach; x++) {

                float dx = x - centerX;
                float dy = y - centerY;
                int u = (int) Math.floor((cos * dx + sin * dy) / scale + halfWidth);
                int v = (int) Math.floor((cos * dy - sin * dx) / scale + halfHeight);

                if (u < 0 || v < 0 || u >= picture.getWidth() || v >= picture.getHeight())
                    continue;

                int color = picture.getPixel(u, v);

                if ((color & EngineSetting.PACKED_COLOR_CHANNEL_MASK) != 0)
                    writePixel(document, x, y, over(color, readPixel(document, x, y)), region);
            }
    }

    // One RGBA pixel laid over another by its alpha, the standard over operator
    private static int over(int source, int target) {

        int mask = EngineSetting.PACKED_COLOR_CHANNEL_MASK;
        float alpha = (source & mask) / EngineSetting.COLOR_CHANNEL_BYTE_MAX;
        int red = mixChannel(source >>> EngineSetting.RGBA_RED_SHIFT, target >>> EngineSetting.RGBA_RED_SHIFT, alpha);
        int green = mixChannel(source >>> EngineSetting.RGBA_GREEN_SHIFT, target >>> EngineSetting.RGBA_GREEN_SHIFT,
                alpha);
        int blue = mixChannel(source >>> EngineSetting.RGBA_BLUE_SHIFT, target >>> EngineSetting.RGBA_BLUE_SHIFT,
                alpha);
        int outAlpha = Math.round((source & mask) + (target & mask) * (1f - alpha));

        return red << EngineSetting.RGBA_RED_SHIFT
                | green << EngineSetting.RGBA_GREEN_SHIFT
                | blue << EngineSetting.RGBA_BLUE_SHIFT
                | Math.min(mask, outAlpha);
    }

    private static int mixChannel(int source, int target, float alpha) {

        int mask = EngineSetting.PACKED_COLOR_CHANNEL_MASK;

        return Math.round((source & mask) * alpha + (target & mask) * (1f - alpha));
    }

    void writePixel(ImageDocumentInstance document, int x, int y, int color, ImageRegionStruct region) {

        int index = toPixelIndex(document, x, y);

        if (index == EngineSetting.INDEX_NOT_FOUND)
            return;

        int width = document.getWidth();
        int pixelX = index % width;
        int pixelY = index / width;
        Pixmap pixmap = document.getPixmap();
        int before = pixmap.getPixel(pixelX, pixelY);

        if (before == color)
            return;

        imageHistoryBranch.record(document, index, before);
        pixmap.drawPixel(pixelX, pixelY, color);
        region.include(pixelX, pixelY);
    }

    // An edge pixel stands in for any point past it on an image that does not wrap; a cube map image reads past a
    // face's edge onto the face beyond
    int readPixel(ImageDocumentInstance document, int x, int y) {

        if (document.isCube()) {

            int index = toPixelIndex(document, x, y);

            return document.getPixmap().getPixel(index % document.getWidth(), index / document.getWidth());
        }

        int width = document.getWidth();
        int height = document.getHeight();
        int pixelX = document.isWrapping() ? Math.floorMod(x, width) : Math.max(0, Math.min(width - 1, x));
        int pixelY = document.isWrapping() ? Math.floorMod(y, height) : Math.max(0, Math.min(height - 1, y));

        return document.getPixmap().getPixel(pixelX, pixelY);
    }

    private int toPixelIndex(ImageDocumentInstance document, int x, int y) {

        int width = document.getWidth();
        int height = document.getHeight();

        if (document.isCube())
            return toCubePixelIndex(document, x, y);

        if (document.isWrapping())
            return Math.floorMod(y, height) * width + Math.floorMod(x, width);

        if (x < 0 || y < 0 || x >= width || y >= height)
            return EngineSetting.INDEX_NOT_FOUND;

        return y * width + x;
    }

    // A pixel on the plane of the anchored face, past its edges the pixel of the face beyond
    private int toCubePixelIndex(ImageDocumentInstance document, int x, int y) {

        int faceTexels = document.getCubeFaceTexels();
        int face = document.getAnchorFace();
        long pixel = GlobeUtility.resolveImagePixel(
                faceTexels, face, x - face * faceTexels, y, document.getCubeTexel());

        return Coordinate2Long.unpackY(pixel) * document.getWidth() + Coordinate2Long.unpackX(pixel);
    }
}

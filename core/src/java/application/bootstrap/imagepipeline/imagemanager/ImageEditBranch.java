package application.bootstrap.imagepipeline.imagemanager;

import application.bootstrap.brushpipeline.brush.BrushHandle;
import application.bootstrap.brushpipeline.util.BrushField;
import application.bootstrap.brushpipeline.util.BrushUtility;
import application.bootstrap.imagepipeline.ImageSetting;
import application.bootstrap.imagepipeline.imagebrush.ImageBrushStruct;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imageregion.ImageRegionStruct;
import application.bootstrap.imagepipeline.util.ImageColorUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import engine.assets.image.Pixmap;
import engine.assets.image.TilePixmap;
import engine.graphics.color.PackedColorUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.RandomUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;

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
     * the face it leaves, so a brush crosses every seam as one stroke. Every
     * pixel that actually changes is recorded for undo and grows the caller's
     * region.
     */

    // Internal
    private ImageHistoryBranch imageHistoryBranch;

    // Scratch
    private LongArrayList fillStack;
    private IntArrayList tipPixels;
    private int[] neighbourColors;
    private int[] neighbourCounts;
    private int randomState;

    // Internal \\

    @Override
    protected void create() {

        int side = ImageSetting.IMAGE_SMOOTH_REACH_PIXELS * EngineSetting.RADIUS_SIDES + 1;

        this.fillStack = new LongArrayList();
        this.tipPixels = new IntArrayList();
        this.neighbourColors = new int[side * side];
        this.neighbourCounts = new int[side * side];
        this.randomState = ImageSetting.IMAGE_BRUSH_RANDOM_SEED;
    }

    @Override
    protected void get() {
        this.imageHistoryBranch = get(ImageHistoryBranch.class);
    }

    // Brush \\

    void stroke(
            ImageDocumentInstance imageDocumentInstance,
            int toX,
            int toY,
            ImageBrushStruct imageBrushStruct,
            ImageRegionStruct imageRegionStruct) {

        int fromX = imageDocumentInstance.getStrokeX();
        int fromY = imageDocumentInstance.getStrokeY();
        int targetX = toX;
        int targetY = toY;

        if (imageDocumentInstance.isCube()) {

            if (!unfoldOntoStroke(imageDocumentInstance, toX, toY)) {
                stamp(imageDocumentInstance, toX, toY, imageBrushStruct, imageRegionStruct);
                imageDocumentInstance.moveStroke(toX, toY);
                return;
            }

            targetX = (int) Math.floor(imageDocumentInstance.getCubeTexel().getX())
                    + imageDocumentInstance.getAnchorFace()
                    * imageDocumentInstance.getCubeFaceTexels();
            targetY = (int) Math.floor(imageDocumentInstance.getCubeTexel().getY());
        }

        float length = (float) Math.hypot(targetX - fromX, targetY - fromY);
        float spacing = BrushUtility.resolveSpacing(imageBrushStruct.getBrush(), imageBrushStruct.getRadius());
        int stamps = (int) (length / spacing);

        for (int i = 1; i <= stamps; i++) {

            float t = i * spacing / length;
            int x = Math.round(fromX + (targetX - fromX) * t);
            int y = Math.round(fromY + (targetY - fromY) * t);
            long pixel = toStrokePixel(imageDocumentInstance, fromX, x, y);

            if (pixel == EngineSetting.INDEX_NOT_FOUND)
                continue;

            int pixelX = Coordinate2Long.unpackX(pixel);
            int pixelY = Coordinate2Long.unpackY(pixel);

            stamp(imageDocumentInstance, pixelX, pixelY, imageBrushStruct, imageRegionStruct);
            imageDocumentInstance.moveStroke(pixelX, pixelY);
        }
    }

    private boolean unfoldOntoStroke(ImageDocumentInstance imageDocumentInstance, int toX, int toY) {

        imageDocumentInstance.anchorCube(imageDocumentInstance.getStrokeX());

        return GlobeUtility.unfoldImageTexel(
                imageDocumentInstance.getCubeFaceTexels(),
                imageDocumentInstance.getAnchorFace(),
                toX + WorldSetting.PIXEL_CENTER_OFFSET,
                toY + WorldSetting.PIXEL_CENTER_OFFSET,
                imageDocumentInstance.getCubeDirection(),
                imageDocumentInstance.getCubeTexel());
    }

    private long toStrokePixel(ImageDocumentInstance imageDocumentInstance, int fromX, int x, int y) {

        imageDocumentInstance.anchorCube(fromX);

        return toPixel(imageDocumentInstance, x, y);
    }

    void stamp(
            ImageDocumentInstance imageDocumentInstance,
            int centerX,
            int centerY,
            ImageBrushStruct imageBrushStruct,
            ImageRegionStruct imageRegionStruct) {

        BrushHandle brushHandle = imageBrushStruct.getBrush();
        int radius = imageBrushStruct.getRadius();
        float reach = radius + ImageSetting.IMAGE_BRUSH_EDGE_PIXELS;
        float density = brushHandle.getValue(BrushField.DENSITY);

        imageDocumentInstance.anchorCube(centerX);

        if (imageBrushStruct.getStroke().isMoving())
            captureTip(imageDocumentInstance, centerX, centerY, radius);

        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {

                float strength = BrushUtility.resolveCoverage(brushHandle, dx, -dy, reach)
                        * imageBrushStruct.getStrength();

                if (strength <= 0f || nextRandom() >= density)
                    continue;

                int x = centerX + dx;
                int y = centerY + dy;

                writePixel(
                        imageDocumentInstance,
                        x,
                        y,
                        resolveColor(imageDocumentInstance, imageBrushStruct, x, y, dx, dy, strength),
                        imageRegionStruct);
            }
        }
    }

    private void captureTip(ImageDocumentInstance imageDocumentInstance, int centerX, int centerY, int radius) {

        tipPixels.clear();

        for (int dy = -radius; dy <= radius; dy++)
            for (int dx = -radius; dx <= radius; dx++)
                tipPixels.add(readPixel(imageDocumentInstance, centerX + dx, centerY + dy));
    }

    private int resolveColor(
            ImageDocumentInstance imageDocumentInstance,
            ImageBrushStruct imageBrushStruct,
            int x,
            int y,
            int dx,
            int dy,
            float strength) {

        int before = readPixel(imageDocumentInstance, x, y);
        boolean blending = imageBrushStruct.isBlending();

        return switch (imageBrushStruct.getStroke()) {
            case PAINT -> imageBrushStruct.isTransparent()
                    ? ImageColorUtility.over(before, imageBrushStruct.getColor(), strength)
                    : blend(before, imageBrushStruct.getColor(), strength, blending);
            case ERASE -> imageBrushStruct.isTransparent()
                    ? ImageColorUtility.wear(before, strength)
                    : blend(before, imageBrushStruct.getColor(), strength, blending);
            case SMOOTH -> blend(
                    before,
                    blending ? averagePixel(imageDocumentInstance, x, y) : commonestPixel(imageDocumentInstance, x, y),
                    strength,
                    blending);
            case SWIRL -> swirlPixel(imageDocumentInstance, imageBrushStruct, x - dx, y - dy, dx, dy, strength);
            case SCATTER -> blend(before, tipPixels.getInt(randomIndex(tipPixels.size())), strength, false);
            case RAISE -> shiftPixel(before, strength, blending);
            case LOWER -> shiftPixel(before, -strength, blending);
            case RELIEF -> reliefPixel(before, imageBrushStruct, dx, dy);
        };
    }

    private int reliefPixel(int before, ImageBrushStruct imageBrushStruct, int dx, int dy) {

        BrushHandle brushHandle = imageBrushStruct.getBrush();
        float reach = imageBrushStruct.getRadius() + ImageSetting.IMAGE_BRUSH_EDGE_PIXELS;
        float scale = imageBrushStruct.getRelief() * imageBrushStruct.getStrength() * imageBrushStruct.getRadius()
                * ImageSetting.IMAGE_RELIEF_SLOPE * EngineSetting.HALF;
        float slopeX = (BrushUtility.resolveCoverage(brushHandle, dx + 1, -dy, reach)
                - BrushUtility.resolveCoverage(brushHandle, dx - 1, -dy, reach)) * scale;
        float slopeY = (BrushUtility.resolveCoverage(brushHandle, dx, 1 - dy, reach)
                - BrushUtility.resolveCoverage(brushHandle, dx, -1 - dy, reach)) * scale
                        * imageBrushStruct.getReliefGreen();
        float nx = toNormalComponent(ImageColorUtility.toChannel(before, EngineSetting.RGBA_RED_OFFSET));
        float ny = toNormalComponent(ImageColorUtility.toChannel(before, EngineSetting.RGBA_GREEN_OFFSET));
        float nz = Math.max(
                toNormalComponent(ImageColorUtility.toChannel(before, EngineSetting.RGBA_BLUE_OFFSET)),
                ImageSetting.IMAGE_RELIEF_MIN_Z);
        float sx = nx / nz - slopeX;
        float sy = ny / nz - slopeY;
        float length = (float) Math.sqrt(sx * sx + sy * sy + 1f);

        return (PackedColorUtility.pack(
                toNormalChannel(sx / length),
                toNormalChannel(sy / length),
                toNormalChannel(1f / length)) << Byte.SIZE)
                | (before & EngineSetting.PACKED_COLOR_CHANNEL_MASK);
    }

    private float toNormalComponent(int channel) {
        return channel / EngineSetting.COLOR_CHANNEL_BYTE_MAX * EngineSetting.SIGNED_UNIT_SPAN - 1f;
    }

    private int toNormalChannel(float component) {
        return Math.round((component * EngineSetting.HALF + EngineSetting.HALF) * EngineSetting.COLOR_CHANNEL_BYTE_MAX);
    }

    private int shiftPixel(int before, float share, boolean blending) {

        if (!blending)
            return before;

        float levels = share * ImageSetting.IMAGE_RAISE_LEVELS;
        int whole = (int) Math.floor(levels);
        int shift = whole + (nextRandom() < levels - whole ? 1 : 0);
        int color = before >>> Byte.SIZE;

        return (PackedColorUtility.pack(
                PackedColorUtility.red(color) + shift,
                PackedColorUtility.green(color) + shift,
                PackedColorUtility.blue(color) + shift) << Byte.SIZE)
                | (before & EngineSetting.PACKED_COLOR_CHANNEL_MASK);
    }

    private int blend(int before, int target, float strength, boolean blending) {

        if (!blending)
            return nextRandom() < strength ? target : before;

        return (PackedColorUtility.mix(before >>> Byte.SIZE, target >>> Byte.SIZE, strength) << Byte.SIZE)
                | (before & EngineSetting.PACKED_COLOR_CHANNEL_MASK);
    }

    private int swirlPixel(
            ImageDocumentInstance imageDocumentInstance,
            ImageBrushStruct imageBrushStruct,
            int centerX,
            int centerY,
            int dx,
            int dy,
            float strength) {

        double angle = -Math.toRadians(imageBrushStruct.getTwist()) * strength;
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        int sourceX = (int) Math.round(dx * cos - dy * sin);
        int sourceY = (int) Math.round(dx * sin + dy * cos);
        int radius = imageBrushStruct.getRadius();

        if (Math.abs(sourceX) <= radius && Math.abs(sourceY) <= radius)
            return readTip(radius, sourceX, sourceY);

        return readPixel(imageDocumentInstance, centerX + sourceX, centerY + sourceY);
    }

    private int readTip(int radius, int dx, int dy) {
        return tipPixels.getInt((dy + radius) * (radius * EngineSetting.RADIUS_SIDES + 1) + dx + radius);
    }

    private int averagePixel(ImageDocumentInstance imageDocumentInstance, int x, int y) {

        int reach = ImageSetting.IMAGE_SMOOTH_REACH_PIXELS;
        float red = 0f;
        float green = 0f;
        float blue = 0f;
        int count = 0;

        for (int dy = -reach; dy <= reach; dy++) {
            for (int dx = -reach; dx <= reach; dx++) {

                int color = readPixel(imageDocumentInstance, x + dx, y + dy) >>> Byte.SIZE;

                red += PackedColorUtility.red(color);
                green += PackedColorUtility.green(color);
                blue += PackedColorUtility.blue(color);
                count++;
            }
        }

        return (PackedColorUtility.pack(red / count, green / count, blue / count) << Byte.SIZE)
                | (readPixel(imageDocumentInstance, x, y) & EngineSetting.PACKED_COLOR_CHANNEL_MASK);
    }

    private int commonestPixel(ImageDocumentInstance imageDocumentInstance, int x, int y) {

        int reach = ImageSetting.IMAGE_SMOOTH_REACH_PIXELS;
        int own = readPixel(imageDocumentInstance, x, y);
        int distinct = 0;
        int commonest = own;
        int commonestCount = 0;

        for (int dy = -reach; dy <= reach; dy++) {
            for (int dx = -reach; dx <= reach; dx++) {

                int color = readPixel(imageDocumentInstance, x + dx, y + dy);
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

    private float nextRandom() {

        randomState = RandomUtility.xorshift(randomState);

        return (randomState >>> Byte.SIZE) * ImageSetting.IMAGE_BRUSH_RANDOM_SCALE;
    }

    private int randomIndex(int size) {
        return Math.min(size - 1, (int) (nextRandom() * size));
    }

    // Fill \\

    void fill(
            ImageDocumentInstance imageDocumentInstance,
            int x,
            int y,
            int color,
            ImageRegionStruct imageRegionStruct) {

        imageDocumentInstance.anchorCube(x);

        long start = toPixel(imageDocumentInstance, x, y);

        if (start == EngineSetting.INDEX_NOT_FOUND)
            return;

        Pixmap pixmap = imageDocumentInstance.getPixmap();
        int target = pixmap.getPixel(Coordinate2Long.unpackX(start), Coordinate2Long.unpackY(start));

        if (target == color)
            return;

        fillStack.clear();
        fillStack.add(start);

        while (!fillStack.isEmpty()) {

            long pixel = fillStack.popLong();
            int pixelX = Coordinate2Long.unpackX(pixel);
            int pixelY = Coordinate2Long.unpackY(pixel);

            if (pixmap.getPixel(pixelX, pixelY) != target)
                continue;

            imageDocumentInstance.anchorCube(pixelX);

            if (fillTile(imageDocumentInstance, pixelX, pixelY, target, color, imageRegionStruct))
                continue;

            writePixel(imageDocumentInstance, pixelX, pixelY, color, imageRegionStruct);
            pushFillNeighbor(imageDocumentInstance, pixelX + 1, pixelY, target);
            pushFillNeighbor(imageDocumentInstance, pixelX - 1, pixelY, target);
            pushFillNeighbor(imageDocumentInstance, pixelX, pixelY + 1, target);
            pushFillNeighbor(imageDocumentInstance, pixelX, pixelY - 1, target);
        }
    }

    private boolean fillTile(
            ImageDocumentInstance imageDocumentInstance,
            int pixelX,
            int pixelY,
            int target,
            int color,
            ImageRegionStruct imageRegionStruct) {

        if (!(imageDocumentInstance.getPixmap() instanceof TilePixmap tilePixmap))
            return false;

        int tileIndex = tilePixmap.getTileIndex(pixelX, pixelY);

        if (!tilePixmap.isTileUniform(tileIndex))
            return false;

        int faceTexels = imageDocumentInstance.isCube()
                ? imageDocumentInstance.getCubeFaceTexels()
                : imageDocumentInstance.getWidth();
        int faceMinX = pixelX / faceTexels * faceTexels;
        int tileMinX = pixelX & ~EngineSetting.PIXMAP_TILE_MASK;
        int minY = pixelY & ~EngineSetting.PIXMAP_TILE_MASK;
        int tileMaxX = Math.min(imageDocumentInstance.getWidth(), tileMinX + EngineSetting.PIXMAP_TILE_SIDE) - 1;
        int maxY = Math.min(imageDocumentInstance.getHeight(), minY + EngineSetting.PIXMAP_TILE_SIDE) - 1;

        if (tileMinX < faceMinX || tileMaxX >= faceMinX + faceTexels)
            return false;

        imageHistoryBranch.record(imageDocumentInstance, tileMinX, minY);
        imageHistoryBranch.record(imageDocumentInstance, tileMaxX, maxY);
        tilePixmap.fillTile(tileIndex, color);
        imageRegionStruct.include(tileMinX, minY);
        imageRegionStruct.include(tileMaxX, maxY);

        for (int x = tileMinX; x <= tileMaxX; x++) {
            pushFillNeighbor(imageDocumentInstance, x, minY - 1, target);
            pushFillNeighbor(imageDocumentInstance, x, maxY + 1, target);
        }

        for (int y = minY; y <= maxY; y++) {
            pushFillNeighbor(imageDocumentInstance, tileMinX - 1, y, target);
            pushFillNeighbor(imageDocumentInstance, tileMaxX + 1, y, target);
        }

        return true;
    }

    private void pushFillNeighbor(ImageDocumentInstance imageDocumentInstance, int x, int y, int target) {

        long pixel = toPixel(imageDocumentInstance, x, y);

        if (pixel != EngineSetting.INDEX_NOT_FOUND
                && imageDocumentInstance.getPixmap().getPixel(
                        Coordinate2Long.unpackX(pixel), Coordinate2Long.unpackY(pixel)) == target)
            fillStack.add(pixel);
    }

    // Replace \\

    void replaceColor(
            ImageDocumentInstance imageDocumentInstance,
            int color,
            int replacementColor,
            ImageRegionStruct imageRegionStruct) {

        Pixmap pixmap = imageDocumentInstance.getPixmap();
        int side = EngineSetting.PIXMAP_TILE_SIDE;

        for (int minY = 0; minY < pixmap.getHeight(); minY += side)
            for (int minX = 0; minX < pixmap.getWidth(); minX += side) {

                int tileIndex = pixmap.getTileIndex(minX, minY);

                if (!pixmap.captureTile(tileIndex).holdsColor(color))
                    continue;

                int maxX = Math.min(pixmap.getWidth(), minX + side);
                int maxY = Math.min(pixmap.getHeight(), minY + side);

                for (int y = minY; y < maxY; y++)
                    for (int x = minX; x < maxX; x++)
                        if (pixmap.getPixel(x, y) == color)
                            writePixel(imageDocumentInstance, x, y, replacementColor, imageRegionStruct);
            }
    }

    // Pixels \\

    void press(
            ImageDocumentInstance imageDocumentInstance,
            Pixmap picture,
            int centerX,
            int centerY,
            float scale,
            float turnDegrees,
            ImageRegionStruct imageRegionStruct) {

        imageDocumentInstance.anchorCube(centerX);

        float radians = (float) Math.toRadians(turnDegrees);
        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);
        float halfWidth = picture.getWidth() * EngineSetting.HALF;
        float halfHeight = picture.getHeight() * EngineSetting.HALF;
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
                    writePixel(
                            imageDocumentInstance,
                            x,
                            y,
                            over(color, readPixel(imageDocumentInstance, x, y)),
                            imageRegionStruct);
            }
    }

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

    void writePixel(
            ImageDocumentInstance imageDocumentInstance,
            int x,
            int y,
            int color,
            ImageRegionStruct imageRegionStruct) {

        long pixel = toPixel(imageDocumentInstance, x, y);

        if (pixel == EngineSetting.INDEX_NOT_FOUND)
            return;

        int pixelX = Coordinate2Long.unpackX(pixel);
        int pixelY = Coordinate2Long.unpackY(pixel);
        Pixmap pixmap = imageDocumentInstance.getPixmap();

        if (pixmap.getPixel(pixelX, pixelY) == color)
            return;

        imageHistoryBranch.record(imageDocumentInstance, pixelX, pixelY);
        pixmap.drawPixel(pixelX, pixelY, color);
        imageRegionStruct.include(pixelX, pixelY);
    }

    int readPixel(ImageDocumentInstance imageDocumentInstance, int x, int y) {

        if (imageDocumentInstance.isCube()) {

            long pixel = toCubePixel(imageDocumentInstance, x, y);

            return imageDocumentInstance.getPixmap().getPixel(
                    Coordinate2Long.unpackX(pixel), Coordinate2Long.unpackY(pixel));
        }

        int width = imageDocumentInstance.getWidth();
        int height = imageDocumentInstance.getHeight();
        int pixelX = imageDocumentInstance.isWrapping() ? Math.floorMod(x, width) : Math.max(0, Math.min(width - 1, x));
        int pixelY = imageDocumentInstance.isWrapping()
                ? Math.floorMod(y, height)
                : Math.max(0, Math.min(height - 1, y));

        return imageDocumentInstance.getPixmap().getPixel(pixelX, pixelY);
    }

    private long toPixel(ImageDocumentInstance imageDocumentInstance, int x, int y) {

        int width = imageDocumentInstance.getWidth();
        int height = imageDocumentInstance.getHeight();

        if (imageDocumentInstance.isCube())
            return toCubePixel(imageDocumentInstance, x, y);

        if (imageDocumentInstance.isWrapping())
            return Coordinate2Long.pack(Math.floorMod(x, width), Math.floorMod(y, height));

        if (x < 0 || y < 0 || x >= width || y >= height)
            return EngineSetting.INDEX_NOT_FOUND;

        return Coordinate2Long.pack(x, y);
    }

    private long toCubePixel(ImageDocumentInstance imageDocumentInstance, int x, int y) {

        int faceTexels = imageDocumentInstance.getCubeFaceTexels();
        int face = imageDocumentInstance.getAnchorFace();

        return GlobeUtility.resolveImagePixel(
                faceTexels, face, x - face * faceTexels, y, imageDocumentInstance.getCubeTexel());
    }
}

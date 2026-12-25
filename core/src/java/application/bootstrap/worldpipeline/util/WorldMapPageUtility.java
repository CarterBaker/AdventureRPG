package application.bootstrap.worldpipeline.util;

import java.nio.ByteBuffer;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.WorldMapStruct;
import engine.assets.image.Pixmap;
import engine.assets.image.TilePixmap;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public final class WorldMapPageUtility extends EngineUtility {

    /*
     * Cuts a globe's face images into square pages at halving resolutions,
     * each level a texel for every two of the level below, up to the one where
     * a single page holds a whole face. A page's texel carries the map's color
     * and, in its alpha, the height layer's level, each averaged over the
     * pixels it stands for from evenly spread taps. The highest level of every
     * face side by side is the planet's overview.
     */

    // Layout \\

    public static int getTopLevel(int faceTexels) {

        int level = 0;

        while (getLevelTexels(faceTexels, level) > WorldSetting.WORLD_MAP_PAGE_TEXELS)
            level++;

        return level;
    }

    public static int getLevelTexels(int faceTexels, int level) {
        return (faceTexels + (1 << level) - 1) >> level;
    }

    public static int getPagesPerSide(int faceTexels, int level) {
        return (getLevelTexels(faceTexels, level) + WorldSetting.WORLD_MAP_PAGE_TEXELS - 1)
                / WorldSetting.WORLD_MAP_PAGE_TEXELS;
    }

    // Pages \\

    public static void fillPage(
            WorldMapStruct worldMapStruct,
            int face,
            int level,
            int pageX,
            int pageY,
            ByteBuffer out) {

        int side = WorldSetting.WORLD_MAP_PAGE_TEXELS;
        int faceTexels = worldMapStruct.getWorld().getHeight();
        int levelTexels = getLevelTexels(faceTexels, level);

        for (int y = 0; y < side; y++)
            for (int x = 0; x < side; x++) {

                int texelX = Math.min(levelTexels - 1, pageX * side + x);
                int texelY = Math.min(levelTexels - 1, pageY * side + y);
                int color = sampleTexel(worldMapStruct, face, level, texelX, texelY);

                out.put((byte) (color >> EngineSetting.RGBA_RED_SHIFT));
                out.put((byte) (color >> EngineSetting.RGBA_GREEN_SHIFT));
                out.put((byte) (color >> EngineSetting.RGBA_BLUE_SHIFT));
                out.put((byte) color);
            }
    }

    // Overview \\

    public static boolean refreshOverview(WorldMapStruct worldMapStruct) {

        Pixmap overview = worldMapStruct.getOverview();
        int level = getTopLevel(worldMapStruct.getWorld().getHeight());
        int side = overview.getHeight();
        boolean changed = false;

        for (int y = 0; y < side; y++)
            for (int x = 0; x < overview.getWidth(); x++) {

                int color = sampleTexel(worldMapStruct, x / side, level, x % side, y);

                if (overview.getPixel(x, y) == color)
                    continue;

                overview.drawPixel(x, y, color);
                changed = true;
            }

        return changed;
    }

    // Sample \\

    private static int sampleTexel(WorldMapStruct worldMapStruct, int face, int level, int texelX, int texelY) {

        int faceTexels = worldMapStruct.getWorld().getHeight();
        int faceX = face * faceTexels;
        int span = 1 << level;
        int fromX = texelX << level;
        int fromY = texelY << level;
        int toX = Math.min(faceTexels, fromX + span);
        int toY = Math.min(faceTexels, fromY + span);
        boolean cells = span >= EngineSetting.PIXMAP_TILE_CELL_SIDE;
        int step = Math.max(
                cells ? EngineSetting.PIXMAP_TILE_CELL_SIDE : 1, span / WorldSetting.WORLD_MAP_PAGE_TAPS_PER_SIDE);
        Pixmap world = worldMapStruct.getWorld();
        Pixmap heightLayer = worldMapStruct.getHeightLayer();
        int red = 0;
        int green = 0;
        int blue = 0;
        int heightLevels = 0;
        int taps = 0;

        for (int y = fromY; y < toY; y += step)
            for (int x = fromX; x < toX; x += step) {

                int color = readTap(world, faceX + x, y, cells);

                red += color >>> EngineSetting.RGBA_RED_SHIFT;
                green += color >>> EngineSetting.RGBA_GREEN_SHIFT & EngineSetting.PACKED_COLOR_CHANNEL_MASK;
                blue += color >>> EngineSetting.RGBA_BLUE_SHIFT & EngineSetting.PACKED_COLOR_CHANNEL_MASK;
                heightLevels += WorldElevationUtility.toLevel(readTap(heightLayer, faceX + x, y, cells));
                taps++;
            }

        return red / taps << EngineSetting.RGBA_RED_SHIFT
                | green / taps << EngineSetting.RGBA_GREEN_SHIFT
                | blue / taps << EngineSetting.RGBA_BLUE_SHIFT
                | heightLevels / taps;
    }

    private static int readTap(Pixmap pixmap, int x, int y, boolean cells) {
        return cells ? ((TilePixmap) pixmap).getCellColor(x, y) : pixmap.getPixel(x, y);
    }
}

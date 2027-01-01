package engine.assets.atlas;

import engine.root.EngineSetting;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class AtlasUtility extends EngineUtility {

    /*
     * Stateless atlas packing. Runs MaxRects best short side fit over AtlasTileData to find the smallest square
     * power-of-two canvas, leaving an empty gutter between tiles so filtering never reads a neighbour, writes each
     * tile's position back, and returns the atlas size. Compositing stays with each pipeline's builder.
     */

    // Entry Point \\

    public static int pack(ObjectArrayList<? extends AtlasTileData> tiles, int gutter) {

        if (tiles == null || tiles.isEmpty())
            throwException("[AtlasUtility] Cannot pack an empty tile list");

        ObjectArrayList<? extends AtlasTileData> sorted = sorted(tiles);
        int canvasSize = minCanvasSize(sorted, gutter);

        while (!tryPack(sorted, canvasSize, gutter))
            canvasSize <<= 1;

        return canvasSize;
    }

    // Sorting \\

    private static ObjectArrayList<AtlasTileData> sorted(
            ObjectArrayList<? extends AtlasTileData> tiles) {

        ObjectArrayList<AtlasTileData> sorted = new ObjectArrayList<>(tiles);

        sorted.sort((a, b) -> {
            if (a.getTileHeight() != b.getTileHeight())
                return Integer.compare(b.getTileHeight(), a.getTileHeight());

            return Integer.compare(b.getTileWidth(), a.getTileWidth());
        });

        return sorted;
    }

    private static int minCanvasSize(ObjectArrayList<? extends AtlasTileData> sorted, int gutter) {

        int maxSide = 0;
        int totalArea = 0;

        for (int i = 0; i < sorted.size(); i++) {
            AtlasTileData atlasTileData = sorted.get(i);

            int width = atlasTileData.getTileWidth() + gutter;
            int height = atlasTileData.getTileHeight() + gutter;

            maxSide = Math.max(maxSide, Math.max(width, height));
            totalArea += width * height;
        }

        return nextPow2(Math.max(maxSide, (int) Math.ceil(Math.sqrt(totalArea))));
    }

    // Packing \\

    private static boolean tryPack(
            ObjectArrayList<? extends AtlasTileData> tiles,
            int canvasSize,
            int gutter) {

        ObjectArrayList<int[]> free = new ObjectArrayList<>();

        free.add(new int[] { 0, 0, canvasSize, canvasSize });

        int[] px = new int[tiles.size()];
        int[] py = new int[tiles.size()];

        for (int i = 0; i < tiles.size(); i++) {
            AtlasTileData atlasTileData = tiles.get(i);
            int width = atlasTileData.getTileWidth() + gutter;
            int height = atlasTileData.getTileHeight() + gutter;
            int[] placement = bestShortSideFit(free, width, height);

            if (placement == null)
                return false;

            px[i] = placement[0];
            py[i] = placement[1];
            splitFreeRects(free, placement[0], placement[1], width, height);
            pruneContained(free);
        }

        for (int i = 0; i < tiles.size(); i++)
            tiles.get(i).setAtlasPosition(px[i], py[i]);

        return true;
    }

    private static int[] bestShortSideFit(ObjectArrayList<int[]> free, int w, int h) {

        int[] best = null;
        int bestShort = Integer.MAX_VALUE;
        int bestLong = Integer.MAX_VALUE;

        for (int i = 0; i < free.size(); i++) {
            int[] r = free.get(i);

            if (r[EngineSetting.RECT_WIDTH] < w || r[EngineSetting.RECT_HEIGHT] < h)
                continue;

            int shortWaste = Math.min(r[EngineSetting.RECT_WIDTH] - w, r[EngineSetting.RECT_HEIGHT] - h);
            int longWaste = Math.max(r[EngineSetting.RECT_WIDTH] - w, r[EngineSetting.RECT_HEIGHT] - h);

            if (shortWaste < bestShort || (shortWaste == bestShort && longWaste < bestLong)) {
                bestShort = shortWaste;
                bestLong = longWaste;
                best = new int[] { r[EngineSetting.RECT_X], r[EngineSetting.RECT_Y] };
            }
        }

        return best;
    }

    // Free Rect Maintenance \\

    private static void splitFreeRects(ObjectArrayList<int[]> free, int px, int py, int pw, int ph) {

        ObjectArrayList<int[]> toRemove = new ObjectArrayList<>();
        ObjectArrayList<int[]> toAdd = new ObjectArrayList<>();

        for (int i = 0; i < free.size(); i++) {
            int[] r = free.get(i);

            if (!overlaps(r, px, py, pw, ph))
                continue;

            toRemove.add(r);

            if (px > r[EngineSetting.RECT_X])
                toAdd.add(
                new int[] { r[EngineSetting.RECT_X], r[EngineSetting.RECT_Y], px - r[EngineSetting.RECT_X],
                r[EngineSetting.RECT_HEIGHT] });

            if (px + pw < r[EngineSetting.RECT_X] + r[EngineSetting.RECT_WIDTH])
                toAdd.add(
                new int[] { px + pw, r[EngineSetting.RECT_Y],
                r[EngineSetting.RECT_X] + r[EngineSetting.RECT_WIDTH] - (px + pw), r[EngineSetting.RECT_HEIGHT] });

            if (py > r[EngineSetting.RECT_Y])
                toAdd.add(
                new int[] { r[EngineSetting.RECT_X], r[EngineSetting.RECT_Y], r[EngineSetting.RECT_WIDTH],
                py - r[EngineSetting.RECT_Y] });

            if (py + ph < r[EngineSetting.RECT_Y] + r[EngineSetting.RECT_HEIGHT])
                toAdd.add(
                new int[] { r[EngineSetting.RECT_X], py + ph, r[EngineSetting.RECT_WIDTH],
                r[EngineSetting.RECT_Y] + r[EngineSetting.RECT_HEIGHT] - (py + ph) });
        }

        free.removeAll(toRemove);
        free.addAll(toAdd);
    }

    private static void pruneContained(ObjectArrayList<int[]> rects) {

        ObjectArrayList<int[]> toRemove = new ObjectArrayList<>();

        for (int i = 0; i < rects.size(); i++) {
            if (toRemove.contains(rects.get(i)))
                continue;

            for (int j = 0; j < rects.size(); j++) {
                if (i == j || toRemove.contains(rects.get(j)))
                    continue;

                if (contains(rects.get(j), rects.get(i))) {
                    toRemove.add(rects.get(i));
                    break;
                }
            }
        }

        rects.removeAll(toRemove);
    }

    // Geometry Helpers \\

    private static boolean overlaps(int[] r, int px, int py, int pw, int ph) {
        return px < r[EngineSetting.RECT_X] + r[EngineSetting.RECT_WIDTH]
                && px + pw > r[EngineSetting.RECT_X]
                && py < r[EngineSetting.RECT_Y] + r[EngineSetting.RECT_HEIGHT]
                && py + ph > r[EngineSetting.RECT_Y];
    }

    private static boolean contains(int[] outer, int[] inner) {
        return inner[EngineSetting.RECT_X] >= outer[EngineSetting.RECT_X]
                && inner[EngineSetting.RECT_Y] >= outer[EngineSetting.RECT_Y]
                && inner[EngineSetting.RECT_X] + inner[EngineSetting.RECT_WIDTH] <= outer[EngineSetting.RECT_X]
                + outer[EngineSetting.RECT_WIDTH]
                && inner[EngineSetting.RECT_Y] + inner[EngineSetting.RECT_HEIGHT] <= outer[EngineSetting.RECT_Y]
                + outer[EngineSetting.RECT_HEIGHT];
    }

    private static int nextPow2(int value) {

        if (value <= 1)
            return 1;

        int p = 1;

        while (p < value)
            p <<= 1;

        return p;
    }
}
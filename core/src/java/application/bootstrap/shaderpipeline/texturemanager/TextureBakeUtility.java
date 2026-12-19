package application.bootstrap.shaderpipeline.texturemanager;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.zip.CRC32C;
import javax.imageio.ImageIO;

import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.texture.TextureBakeStruct;
import application.bootstrap.shaderpipeline.texture.TextureMapType;
import application.bootstrap.shaderpipeline.texture.TextureRevealStruct;
import application.bootstrap.shaderpipeline.texture.TextureSourceStruct;
import application.bootstrap.weatherpipeline.util.SkyColorUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.graphics.color.PackedColorUtility;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TextureBakeUtility extends EngineUtility {

    /*
     * Turns a tile's source images into the files the game streams: each
     * image resampled to the tile's power-of-two size (sources below the base
     * tier upscaled nearest-neighbour, which keeps their exact texels), packed
     * channel by channel into the albedo, normal, material and extra maps its
     * alias names, filtered into a full mip chain, and block-compressed per
     * tier it fills, at the fallback size and for the extra set. The average
     * colour and reveal are measured on the sources exactly as the far tier
     * expects. The bake tool runs it over every tile whose sources changed;
     * the editor runs it on one tile it paints. Layers hold rows bottom first,
     * as the GPU reads them.
     */

    // Aliases \\

    public static AliasLibraryStruct loadAliasLibrary(File aliasRoot) {

        FileUtility.verifyDirectory(aliasRoot, "Alias root directory not found: " + aliasRoot.getAbsolutePath());

        AliasLibraryStruct aliasLibraryStruct = new AliasLibraryStruct();
        ObjectArrayList<File> aliasFiles = FileUtility.collectFilesShallow(aliasRoot,
                EngineSetting.ARPG_FILE_EXTENSIONS);

        aliasFiles.sort(null);

        for (int i = 0; i < aliasFiles.size(); i++)
            loadAlias(aliasFiles.get(i), aliasLibraryStruct);

        return aliasLibraryStruct;
    }

    private static void loadAlias(File file, AliasLibraryStruct aliasLibraryStruct) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        ArpgArrayStruct colorArray = ArpgUtility.validateArray(arpg, ShaderSetting.TEXTURE_ALIAS_KEY_DEFAULT_COLOR,
                ShaderSetting.TEXTURE_ALIAS_DEFAULT_COLOR_CHANNELS);
        ArpgArrayStruct namesArray = ArpgUtility.validateArray(arpg, ShaderSetting.TEXTURE_ALIAS_KEY_ALIASES);
        TextureMapType mapType = ArpgUtility.toEnum(
                ArpgUtility.validateString(arpg, ShaderSetting.TEXTURE_ALIAS_KEY_MAP), TextureMapType.class);
        int channel = ArpgUtility.validateInt(arpg, ShaderSetting.TEXTURE_ALIAS_KEY_CHANNEL);

        if (channel < 0 || channel + mapType.getSourceChannels() > EngineSetting.COLOR_CHANNEL_COUNT)
            throwException("Alias '" + file.getName() + "' fills channels past its map: channel " + channel);

        Color defaultColor = new Color(
                colorArray.get(EngineSetting.RGBA_RED_OFFSET).getAsFloat(),
                colorArray.get(EngineSetting.RGBA_GREEN_OFFSET).getAsFloat(),
                colorArray.get(EngineSetting.RGBA_BLUE_OFFSET).getAsFloat(),
                ShaderSetting.SHADER_ALIAS_DEFAULT_ALPHA);
        ObjectArrayList<String> names = new ObjectArrayList<>(namesArray.size());

        for (int i = 0; i < namesArray.size(); i++)
            names.add(namesArray.get(i).getAsString());

        aliasLibraryStruct.addAlias(
                new AliasStruct(FileUtility.getFileName(file), defaultColor, mapType, channel), names);
    }

    // Sources \\

    public static ObjectArrayList<TextureSourceStruct> collectSources(
            File textureRoot,
            AliasLibraryStruct aliasLibraryStruct) {

        FileUtility.verifyDirectory(textureRoot, "Texture root directory not found: " + textureRoot.getAbsolutePath());

        ObjectArrayList<TextureSourceStruct> sources = new ObjectArrayList<>();
        ObjectArrayList<File> directories = FileUtility.collectAllSubdirectories(textureRoot);

        directories.sort(null);

        for (int d = 0; d < directories.size(); d++) {

            File directory = directories.get(d);
            String packName = FileUtility.getPathWithFileNameWithoutExtension(textureRoot, directory);
            ObjectArrayList<File> imageFiles = FileUtility.collectFilesShallow(directory,
                    EngineSetting.TEXTURE_FILE_EXTENSIONS);
            Object2ObjectLinkedOpenHashMap<String, TextureSourceStruct> tileName2Source =
                    new Object2ObjectLinkedOpenHashMap<>();

            imageFiles.sort(null);

            for (int i = 0; i < imageFiles.size(); i++)
                addSourceImage(imageFiles.get(i), packName, aliasLibraryStruct, tileName2Source);

            ObjectArrayList<String> tileNames = new ObjectArrayList<>(tileName2Source.keySet());

            tileNames.sort(null);

            for (int i = 0; i < tileNames.size(); i++)
                sources.add(tileName2Source.get(tileNames.get(i)));
        }

        return sources;
    }

    private static void addSourceImage(
            File file,
            String packName,
            AliasLibraryStruct aliasLibraryStruct,
            Object2ObjectLinkedOpenHashMap<String, TextureSourceStruct> tileName2Source) {

        String[] parts = FileUtility.splitFileNameByUnderscore(FileUtility.getFileName(file));
        AliasStruct aliasStruct = aliasLibraryStruct.findAlias(parts[1]);

        if (aliasStruct == null)
            throwException("Alias: " + parts[1] + " could not be found in the system (" + file + ")");

        String tileName = toTileName(packName, parts[0]);
        TextureSourceStruct textureSourceStruct = tileName2Source.get(tileName);

        if (textureSourceStruct == null) {
            textureSourceStruct = new TextureSourceStruct(tileName);
            tileName2Source.put(tileName, textureSourceStruct);
        }

        for (int i = 0; i < textureSourceStruct.getSourceCount(); i++)
            if (textureSourceStruct.getAlias(i) == aliasStruct)
                throwException("Tile '" + tileName + "' has two images for alias " + aliasStruct.getAliasType());

        textureSourceStruct.addSource(file, aliasStruct);
    }

    public static TextureSourceStruct collectTileSource(
            File textureRoot,
            String tileName,
            AliasLibraryStruct aliasLibraryStruct) {

        int separator = tileName.lastIndexOf(ShaderSetting.TEXTURE_TILE_NAME_SEPARATOR);
        String packName = tileName.substring(0, separator);
        String instanceName = tileName.substring(separator + 1);
        ObjectArrayList<File> imageFiles = FileUtility.collectFilesShallow(new File(textureRoot, packName),
                EngineSetting.TEXTURE_FILE_EXTENSIONS);
        Object2ObjectLinkedOpenHashMap<String, TextureSourceStruct> tileName2Source =
                new Object2ObjectLinkedOpenHashMap<>();

        imageFiles.sort(null);

        for (int i = 0; i < imageFiles.size(); i++)
            if (FileUtility.splitFileNameByUnderscore(FileUtility.getFileName(imageFiles.get(i)))[0]
                    .equals(instanceName))
                addSourceImage(imageFiles.get(i), packName, aliasLibraryStruct, tileName2Source);

        TextureSourceStruct textureSourceStruct = tileName2Source.get(tileName);

        return textureSourceStruct != null ? textureSourceStruct : new TextureSourceStruct(tileName);
    }

    public static String toTileName(String packName, String instanceName) {
        return packName + ShaderSetting.TEXTURE_TILE_NAME_SEPARATOR + instanceName;
    }

    public static long computeChecksum(TextureSourceStruct textureSourceStruct) {

        CRC32C checksum = new CRC32C();

        checksum.update(ShaderSetting.TEXTURE_BAKE_VERSION);

        for (int i = 0; i < textureSourceStruct.getSourceCount(); i++) {

            File file = textureSourceStruct.getFile(i);

            checksum.update(file.getName().getBytes(StandardCharsets.UTF_8));

            try {
                checksum.update(Files.readAllBytes(file.toPath()));
            } catch (IOException e) {
                throwException("Texture source could not be read: " + file, e);
            }
        }

        return checksum.getValue();
    }

    public static boolean isBaked(File bakeRoot, String tileName, long checksum) {

        ArpgObjectStruct arpg = ArpgUtility.tryLoadObject(resolveDefinitionFile(bakeRoot, tileName));

        if (arpg == null || !ArpgUtility.hasNumber(arpg, ShaderSetting.TEXTURE_BAKE_KEY_SOURCE)
                || arpg.get(ShaderSetting.TEXTURE_BAKE_KEY_SOURCE).getAsLong() != checksum)
            return false;

        int size = ArpgUtility.getInt(arpg, ShaderSetting.TEXTURE_BAKE_KEY_SIZE, 0);

        for (int tier = 0; tier < ShaderSetting.TEXTURE_TIER_COUNT; tier++)
            if (ShaderSetting.TEXTURE_TIER_SIZES[tier] <= size && !resolveTierFile(bakeRoot, tileName, tier).isFile())
                return false;

        return true;
    }

    // Bake \\

    public static TextureBakeStruct bakeSource(
            TextureSourceStruct textureSourceStruct,
            AliasLibraryStruct aliasLibraryStruct,
            long checksum,
            TextureCompressionScratchStruct textureCompressionScratchStruct) {

        BufferedImage[] images = new BufferedImage[textureSourceStruct.getSourceCount()];
        AliasStruct[] aliases = new AliasStruct[textureSourceStruct.getSourceCount()];

        for (int i = 0; i < images.length; i++) {
            images[i] = readImage(textureSourceStruct.getFile(i));
            aliases[i] = textureSourceStruct.getAlias(i);
        }

        return bakeImages(
                textureSourceStruct.getTileName(),
                images,
                aliases,
                aliasLibraryStruct,
                checksum,
                textureCompressionScratchStruct);
    }

    public static TextureBakeStruct bakeImages(
            String tileName,
            BufferedImage[] images,
            AliasStruct[] aliases,
            AliasLibraryStruct aliasLibraryStruct,
            long checksum,
            TextureCompressionScratchStruct textureCompressionScratchStruct) {

        int size = resolveTileSize(images);
        byte[][] packed = packMaps(images, aliases, aliasLibraryStruct, size);
        byte[][][] tierMaps = new byte[ShaderSetting.TEXTURE_TIER_COUNT][][];
        byte[][] fallbackMaps = new byte[TextureMapType.TIERED_COUNT][];
        byte[] extraMap = null;

        for (int m = 0; m < TextureMapType.VALUES.length; m++) {

            TextureMapType mapType = TextureMapType.VALUES[m];

            if (packed[m] == null)
                continue;

            byte[][] chain = buildChain(packed[m], size, mapType);

            if (!mapType.isTiered()) {
                extraMap = compressChain(
                        chain, size, ShaderSetting.TEXTURE_EXTRA_SIZE, mapType, textureCompressionScratchStruct);
                continue;
            }

            for (int tier = 0; tier < ShaderSetting.TEXTURE_TIER_COUNT; tier++) {

                if (ShaderSetting.TEXTURE_TIER_SIZES[tier] > size)
                    continue;

                if (tierMaps[tier] == null)
                    tierMaps[tier] = new byte[TextureMapType.TIERED_COUNT][];

                tierMaps[tier][m] = compressChain(chain, size, ShaderSetting.TEXTURE_TIER_SIZES[tier], mapType,
                        textureCompressionScratchStruct);
            }

            fallbackMaps[m] = compressChain(
                    chain, size, ShaderSetting.TEXTURE_FALLBACK_SIZE, mapType, textureCompressionScratchStruct);
        }

        BufferedImage albedo = findImage(
                images, aliases, aliasLibraryStruct.findAlias(RenderSetting.SHADER_ALIAS_ALBEDO));
        BufferedImage growth = findImage(
                images, aliases, aliasLibraryStruct.findAlias(ShaderSetting.SHADER_ALIAS_GROWTH));

        return new TextureBakeStruct(
                tileName,
                checksum,
                size,
                resolveAverageColor(albedo, aliasLibraryStruct),
                resolveReveal(albedo, growth, size, aliasLibraryStruct),
                tierMaps,
                fallbackMaps,
                extraMap);
    }

    public static byte[] bakeDefaultExtra(
            AliasLibraryStruct aliasLibraryStruct,
            TextureCompressionScratchStruct textureCompressionScratchStruct) {

        int size = ShaderSetting.TEXTURE_EXTRA_SIZE;
        byte[] map = new byte[size * size * EngineSetting.COLOR_CHANNEL_COUNT];

        for (int a = 0; a < aliasLibraryStruct.getAliasCount(); a++)
            if (aliasLibraryStruct.getAlias(a).getMapType() == TextureMapType.EXTRA)
                fillDefault(map, aliasLibraryStruct.getAlias(a));

        return compressChain(
                buildChain(map, size, TextureMapType.EXTRA),
                size,
                size,
                TextureMapType.EXTRA,
                textureCompressionScratchStruct);
    }

    public static BufferedImage readImage(File file) {
        try {

            BufferedImage image = ImageIO.read(file);

            if (image == null)
                throwException("File: " + file + " could not be read as an image");

            return image;
        } catch (IOException e) {
            return throwException("File: " + file + " could not be read as an image", e);
        }
    }

    private static BufferedImage findImage(BufferedImage[] images, AliasStruct[] aliases, AliasStruct aliasStruct) {

        for (int i = 0; i < images.length; i++)
            if (aliases[i] == aliasStruct)
                return images[i];

        return null;
    }

    private static int resolveTileSize(BufferedImage[] images) {

        int size = ShaderSetting.TEXTURE_TIER_BASE_SIZE;

        for (int i = 0; i < images.length; i++)
            size = Math.max(size, toNearestPowerOfTwo(Math.max(images[i].getWidth(), images[i].getHeight())));

        return Math.min(size, ShaderSetting.TEXTURE_TIER_TOP_SIZE);
    }

    private static int toNearestPowerOfTwo(int value) {

        int lower = Integer.highestOneBit(Math.max(value, 1));

        return (long) value * value >= ShaderSetting.TEXTURE_POWER_OF_TWO_ROUNDING * lower * lower ? lower << 1 : lower;
    }

    // Packing \\

    private static byte[][] packMaps(
            BufferedImage[] images,
            AliasStruct[] aliases,
            AliasLibraryStruct aliasLibraryStruct,
            int size) {

        byte[][] packed = new byte[TextureMapType.VALUES.length][];
        int bytes = size * size * EngineSetting.COLOR_CHANNEL_COUNT;

        for (int i = 0; i < aliases.length; i++)
            if (!aliases[i].getMapType().isTiered())
                packed[aliases[i].getMapType().ordinal()] = new byte[bytes];

        for (int m = 0; m < TextureMapType.TIERED_COUNT; m++)
            packed[m] = new byte[bytes];

        for (int a = 0; a < aliasLibraryStruct.getAliasCount(); a++) {

            AliasStruct aliasStruct = aliasLibraryStruct.getAlias(a);
            byte[] map = packed[aliasStruct.getMapType().ordinal()];

            if (map != null)
                fillDefault(map, aliasStruct);
        }

        for (int i = 0; i < images.length; i++)
            packImage(images[i], aliases[i], packed[aliases[i].getMapType().ordinal()], size);

        byte[] normal = packed[TextureMapType.NORMAL.ordinal()];

        for (int t = 0; t < size * size; t++)
            normalizeTexel(normal, t * EngineSetting.COLOR_CHANNEL_COUNT);

        return packed;
    }

    private static void fillDefault(byte[] map, AliasStruct aliasStruct) {

        Color color = aliasStruct.getAliasColor();
        int[] channels = { color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha() };
        int first = aliasStruct.getChannel();
        int count = aliasStruct.getMapType().getSourceChannels();

        for (int t = 0; t < map.length; t += EngineSetting.COLOR_CHANNEL_COUNT)
            for (int c = 0; c < count; c++)
                map[t + first + c] = (byte) channels[c];
    }

    private static void packImage(BufferedImage image, AliasStruct aliasStruct, byte[] map, int size) {

        int width = image.getWidth();
        int height = image.getHeight();
        int channels = EngineSetting.COLOR_CHANNEL_COUNT;
        float[] source = new float[width * height * channels];
        int[] argb = image.getRGB(0, 0, width, height, null, 0, width);

        for (int t = 0; t < argb.length; t++) {
            source[t * channels + EngineSetting.RGBA_RED_OFFSET] = PackedColorUtility.red(argb[t]);
            source[t * channels + EngineSetting.RGBA_GREEN_OFFSET] = PackedColorUtility.green(argb[t]);
            source[t * channels + EngineSetting.RGBA_BLUE_OFFSET] = PackedColorUtility.blue(argb[t]);
            source[t * channels + EngineSetting.RGBA_ALPHA_OFFSET] = argb[t] >>> EngineSetting.PACKED_COLOR_ALPHA_SHIFT
                    & EngineSetting.PACKED_COLOR_CHANNEL_MASK;
        }

        float[] rows = new float[size * height * channels];

        for (int y = 0; y < height; y++)
            for (int x = 0; x < size; x++)
                accumulateAxis(source, y * width * channels, channels, width, x, size, rows,
                        (y * size + x) * channels);

        float[] resampled = new float[size * size * channels];

        for (int x = 0; x < size; x++)
            for (int y = 0; y < size; y++)
                accumulateAxis(rows, x * channels, size * channels, height, y, size, resampled,
                        (y * size + x) * channels);

        int first = aliasStruct.getChannel();
        int count = aliasStruct.getMapType().getSourceChannels();

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {

                int from = (y * size + x) * channels;
                int to = ((size - 1 - y) * size + x) * channels;

                for (int c = 0; c < count; c++)
                    map[to + first + c] = (byte) Math.round(resampled[from + c]);
            }
        }
    }

    private static void accumulateAxis(
            float[] source,
            int sourceBase,
            int sourceStep,
            int sourceLength,
            int targetIndex,
            int targetLength,
            float[] target,
            int targetBase) {

        int channels = EngineSetting.COLOR_CHANNEL_COUNT;

        if (targetLength >= sourceLength) {

            int nearest = Math.min(
                    sourceLength - 1, (int) ((targetIndex + EngineSetting.HALF) * sourceLength / targetLength));

            for (int c = 0; c < channels; c++)
                target[targetBase + c] = source[sourceBase + nearest * sourceStep + c];

            return;
        }

        float scale = sourceLength / (float) targetLength;
        float start = targetIndex * scale;
        float end = start + scale;
        int last = Math.min(sourceLength, (int) Math.ceil(end));

        for (int c = 0; c < channels; c++)
            target[targetBase + c] = 0f;

        for (int s = (int) start; s < last; s++) {

            float weight = (Math.min(end, s + 1) - Math.max(start, s)) / scale;

            for (int c = 0; c < channels; c++)
                target[targetBase + c] += source[sourceBase + s * sourceStep + c] * weight;
        }
    }

    // Mips \\

    private static byte[][] buildChain(byte[] top, int size, TextureMapType mapType) {

        byte[][] chain = new byte[Integer.numberOfTrailingZeros(size) + 1][];

        chain[0] = top;

        float coverage = mapType.isCoveragePreserved() && hasPartialAlpha(top)
                ? measureCoverage(top, 1f)
                : EngineSetting.INDEX_NOT_FOUND;

        for (int level = 1, levelSize = size >> 1; level < chain.length; level++, levelSize >>= 1) {

            chain[level] = downsample(chain[level - 1], levelSize << 1, mapType.isNormalized());

            if (coverage >= 0f)
                preserveCoverage(chain[level], coverage);
        }

        return chain;
    }

    private static byte[] downsample(byte[] level, int size, boolean normalized) {

        int half = size / ShaderSetting.TEXTURE_MIP_REDUCTION;
        int channels = EngineSetting.COLOR_CHANNEL_COUNT;
        int rowStride = size * channels;
        byte[] next = new byte[half * half * channels];

        for (int y = 0; y < half; y++) {
            for (int x = 0; x < half; x++) {

                int to = (y * half + x) * channels;
                int from = (y * ShaderSetting.TEXTURE_MIP_REDUCTION * size + x * ShaderSetting.TEXTURE_MIP_REDUCTION)
                        * channels;

                for (int c = 0; c < channels; c++) {

                    int sum = (level[from + c] & EngineSetting.PACKED_COLOR_CHANNEL_MASK)
                            + (level[from + channels + c] & EngineSetting.PACKED_COLOR_CHANNEL_MASK)
                            + (level[from + rowStride + c] & EngineSetting.PACKED_COLOR_CHANNEL_MASK)
                            + (level[from + rowStride + channels + c] & EngineSetting.PACKED_COLOR_CHANNEL_MASK);

                    next[to + c] = (byte) ((sum + ShaderSetting.TEXTURE_MIP_BOX_ROUNDING)
                            >> ShaderSetting.TEXTURE_MIP_BOX_SHIFT);
                }

                if (normalized)
                    normalizeTexel(next, to);
            }
        }

        return next;
    }

    private static void normalizeTexel(byte[] map, int offset) {

        float max = EngineSetting.COLOR_CHANNEL_BYTE_MAX;
        float x = toSignedUnit(map[offset + EngineSetting.AXIS_X], max);
        float y = toSignedUnit(map[offset + EngineSetting.AXIS_Y], max);
        float z = toSignedUnit(map[offset + EngineSetting.AXIS_Z], max);
        float length = (float) Math.sqrt(x * x + y * y + z * z);

        if (length <= 0f)
            return;

        map[offset + EngineSetting.AXIS_X] = toUnsignedByte(x / length, max);
        map[offset + EngineSetting.AXIS_Y] = toUnsignedByte(y / length, max);
        map[offset + EngineSetting.AXIS_Z] = toUnsignedByte(z / length, max);
    }

    private static float toSignedUnit(byte channel, float max) {
        return (channel & EngineSetting.PACKED_COLOR_CHANNEL_MASK) / max * EngineSetting.SIGNED_UNIT_SPAN - 1f;
    }

    private static byte toUnsignedByte(float signedUnit, float max) {
        return (byte) Math.round((signedUnit * EngineSetting.HALF + EngineSetting.HALF) * max);
    }

    private static boolean hasPartialAlpha(byte[] map) {

        for (int t = EngineSetting.COLOR_CHANNEL_COUNT - 1; t < map.length; t += EngineSetting.COLOR_CHANNEL_COUNT)
            if ((map[t] & EngineSetting.PACKED_COLOR_CHANNEL_MASK) != EngineSetting.PACKED_COLOR_CHANNEL_MASK)
                return true;

        return false;
    }

    private static float measureCoverage(byte[] map, float scale) {

        int texels = map.length / EngineSetting.COLOR_CHANNEL_COUNT;
        float cutoff = WorldSetting.COVERAGE_ALPHA_CUTOFF * EngineSetting.COLOR_CHANNEL_BYTE_MAX;
        int covered = 0;

        for (int t = EngineSetting.COLOR_CHANNEL_COUNT - 1; t < map.length; t += EngineSetting.COLOR_CHANNEL_COUNT)
            if ((map[t] & EngineSetting.PACKED_COLOR_CHANNEL_MASK) * scale >= cutoff)
                covered++;

        return covered / (float) texels;
    }

    private static void preserveCoverage(byte[] map, float coverage) {

        float low = 0f;
        float high = ShaderSetting.TEXTURE_COVERAGE_SCALE_MAX;

        for (int step = 0; step < ShaderSetting.TEXTURE_COVERAGE_SEARCH_STEPS; step++) {

            float middle = (low + high) * EngineSetting.HALF;

            if (measureCoverage(map, middle) < coverage)
                low = middle;
            else
                high = middle;
        }

        for (int t = EngineSetting.COLOR_CHANNEL_COUNT - 1; t < map.length; t += EngineSetting.COLOR_CHANNEL_COUNT)
            map[t] = (byte) Math.min(EngineSetting.PACKED_COLOR_CHANNEL_MASK,
                    Math.round((map[t] & EngineSetting.PACKED_COLOR_CHANNEL_MASK) * high));
    }

    // Compression \\

    private static byte[] compressChain(
            byte[][] chain,
            int size,
            int levelSize,
            TextureMapType mapType,
            TextureCompressionScratchStruct textureCompressionScratchStruct) {

        byte[] out = new byte[TextureCompressionUtility.getChainBytes(levelSize)];
        int offset = 0;
        int level = Integer.numberOfTrailingZeros(size) - Integer.numberOfTrailingZeros(levelSize);

        for (int edge = levelSize; edge >= 1; edge >>= 1, level++) {

            if (mapType.isTwoChannel())
                TextureCompressionUtility.encodeBC5(
                        chain[level], edge, edge, out, offset, textureCompressionScratchStruct);
            else
                TextureCompressionUtility.encodeBC7(
                        chain[level], edge, edge, out, offset, textureCompressionScratchStruct);

            offset += TextureCompressionUtility.getLevelBytes(edge, edge);
        }

        return out;
    }

    // Average Color \\

    private static int resolveAverageColor(BufferedImage albedo, AliasLibraryStruct aliasLibraryStruct) {

        Color fallback = aliasLibraryStruct.findAlias(RenderSetting.SHADER_ALIAS_ALBEDO).getAliasColor();
        int fallbackColor = PackedColorUtility.pack(fallback.getRed(), fallback.getGreen(), fallback.getBlue());

        if (albedo == null)
            return fallbackColor;

        double red = 0.0;
        double green = 0.0;
        double blue = 0.0;
        double coverage = 0.0;

        for (int y = 0; y < albedo.getHeight(); y++) {
            for (int x = 0; x < albedo.getWidth(); x++) {

                int argb = albedo.getRGB(x, y);
                int alpha = (argb >>> EngineSetting.PACKED_COLOR_ALPHA_SHIFT) & EngineSetting.PACKED_COLOR_CHANNEL_MASK;

                red += PackedColorUtility.red(argb) * alpha;
                green += PackedColorUtility.green(argb) * alpha;
                blue += PackedColorUtility.blue(argb) * alpha;
                coverage += alpha;
            }
        }

        if (coverage <= 0.0)
            return fallbackColor;

        return PackedColorUtility.pack((float) (red / coverage), (float) (green / coverage), (float) (blue / coverage));
    }

    // Reveal \\

    private static TextureRevealStruct resolveReveal(
            BufferedImage albedo,
            BufferedImage growth,
            int size,
            AliasLibraryStruct aliasLibraryStruct) {

        int albedoFallback = aliasLibraryStruct.findAlias(RenderSetting.SHADER_ALIAS_ALBEDO).getAliasColor().getRGB();
        int growthFallback = aliasLibraryStruct.findAlias(ShaderSetting.SHADER_ALIAS_GROWTH).getAliasColor().getRGB();
        BufferedImage measured = albedo != null ? albedo : growth;
        int width = measured != null ? measured.getWidth() : size;
        int height = measured != null ? measured.getHeight() : size;

        int levelMax = WorldSetting.COVERAGE_LEVEL_MAX;
        int channelMax = EngineSetting.PACKED_COLOR_CHANNEL_MASK;
        int[] firstShownCounts = new int[levelMax + 1];

        double red = 0.0;
        double green = 0.0;
        double blue = 0.0;
        double tintableRed = 0.0;
        double tintableGreen = 0.0;
        double tintableBlue = 0.0;
        int shown = 0;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {

                int argb = albedo != null ? albedo.getRGB(x, y) : albedoFallback;
                int alpha = (argb >>> EngineSetting.PACKED_COLOR_ALPHA_SHIFT) & channelMax;

                if (alpha / EngineSetting.COLOR_CHANNEL_BYTE_MAX < WorldSetting.COVERAGE_ALPHA_CUTOFF)
                    continue;

                int growthValue = PackedColorUtility.red(growth != null
                        ? growth.getRGB(x * growth.getWidth() / width, y * growth.getHeight() / height)
                        : growthFallback);

                firstShownCounts[(growthValue * levelMax + channelMax - 1) / channelMax]++;

                float tintWeight = resolveTintWeight(argb);

                red += PackedColorUtility.red(argb);
                green += PackedColorUtility.green(argb);
                blue += PackedColorUtility.blue(argb);
                tintableRed += PackedColorUtility.red(argb) * tintWeight;
                tintableGreen += PackedColorUtility.green(argb) * tintWeight;
                tintableBlue += PackedColorUtility.blue(argb) * tintWeight;
                shown++;
            }
        }

        float[] levelShares = new float[levelMax + 1];
        float texelCount = Math.max(width * height, 1);
        int shownByLevel = 0;

        for (int level = 0; level <= levelMax; level++) {
            shownByLevel += firstShownCounts[level];
            levelShares[level] = shownByLevel / texelCount;
        }

        if (shown == 0) {
            int fallbackColor = PackedColorUtility.pack(
                    PackedColorUtility.red(albedoFallback),
                    PackedColorUtility.green(albedoFallback),
                    PackedColorUtility.blue(albedoFallback));
            return new TextureRevealStruct(levelShares, fallbackColor, fallbackColor);
        }

        return new TextureRevealStruct(
                levelShares,
                PackedColorUtility.pack((float) (red / shown), (float) (green / shown), (float) (blue / shown)),
                PackedColorUtility.pack(
                        (float) (tintableRed / shown),
                        (float) (tintableGreen / shown),
                        (float) (tintableBlue / shown)));
    }

    private static float resolveTintWeight(int argb) {

        int max = Math.max(PackedColorUtility.red(argb),
                Math.max(PackedColorUtility.green(argb), PackedColorUtility.blue(argb)));
        int min = Math.min(PackedColorUtility.red(argb),
                Math.min(PackedColorUtility.green(argb), PackedColorUtility.blue(argb)));
        float chroma = (max - min) / EngineSetting.COLOR_CHANNEL_BYTE_MAX;

        return 1f - SkyColorUtility.smoothstep(
                WorldSetting.COVERAGE_TINT_CHROMA_LOW, WorldSetting.COVERAGE_TINT_CHROMA_HIGH, chroma);
    }

    // Files \\

    public static File resolveDefinitionFile(File bakeRoot, String tileName) {
        return ArpgUtility.resolveFile(new File(bakeRoot, ShaderSetting.BAKED_TEXTURE_TILE_DIRECTORY), tileName);
    }

    public static File resolveTierFile(File bakeRoot, String tileName, int tier) {
        return ArpgUtility.resolveFile(
                new File(bakeRoot, ShaderSetting.BAKED_TEXTURE_TIER_PREFIX + ShaderSetting.TEXTURE_TIER_SIZES[tier]),
                tileName);
    }

    public static ObjectArrayList<File> writeBake(File bakeRoot, TextureBakeStruct textureBakeStruct) {

        ObjectArrayList<File> files = new ObjectArrayList<>();

        writeVerified(
                resolveDefinitionFile(bakeRoot, textureBakeStruct.getTileName()),
                toDefinitionArpg(textureBakeStruct),
                files);

        for (int tier = 0; tier < textureBakeStruct.getTierCount(); tier++)
            writeVerified(
                    resolveTierFile(bakeRoot, textureBakeStruct.getTileName(), tier),
                    toMapsArpg(textureBakeStruct, tier),
                    files);

        return files;
    }

    private static void writeVerified(File file, ArpgObjectStruct arpg, ObjectArrayList<File> files) {

        ArpgUtility.writeObject(file, arpg);

        if (!ArpgUtility.readObject(file).equals(arpg))
            throwException("Baked texture file did not read back identically: " + file);

        files.add(file);
    }

    private static ArpgObjectStruct toDefinitionArpg(TextureBakeStruct textureBakeStruct) {

        ArpgObjectStruct arpg = new ArpgObjectStruct();

        arpg.addProperty(ShaderSetting.TEXTURE_BAKE_KEY_SOURCE, textureBakeStruct.getSourceChecksum());
        arpg.addProperty(ShaderSetting.TEXTURE_BAKE_KEY_SIZE, textureBakeStruct.getSize());
        arpg.addProperty(ShaderSetting.TEXTURE_BAKE_KEY_AVERAGE, textureBakeStruct.getAverageColor());
        arpg.add(ShaderSetting.TEXTURE_BAKE_KEY_REVEAL, toRevealArpg(textureBakeStruct.getReveal()));

        ArpgObjectStruct fallback = new ArpgObjectStruct();

        for (int m = 0; m < TextureMapType.TIERED_COUNT; m++)
            fallback.addProperty(ArpgUtility.toEnumName(TextureMapType.VALUES[m]),
                    textureBakeStruct.getFallbackMap(TextureMapType.VALUES[m]));

        arpg.add(ShaderSetting.TEXTURE_BAKE_KEY_FALLBACK, fallback);

        if (textureBakeStruct.getExtraMap() != null)
            arpg.addProperty(ShaderSetting.TEXTURE_BAKE_KEY_EXTRA, textureBakeStruct.getExtraMap());

        return arpg;
    }

    private static ArpgObjectStruct toRevealArpg(TextureRevealStruct textureRevealStruct) {

        ArpgObjectStruct arpg = new ArpgObjectStruct();
        ArpgArrayStruct shares = new ArpgArrayStruct();

        for (int level = 0; level <= WorldSetting.COVERAGE_LEVEL_MAX; level++)
            shares.add(textureRevealStruct.getLevelShare(level));

        arpg.add(ShaderSetting.TEXTURE_BAKE_KEY_SHARES, shares);
        arpg.addProperty(ShaderSetting.TEXTURE_BAKE_KEY_COLOR, textureRevealStruct.getRevealColor());
        arpg.addProperty(ShaderSetting.TEXTURE_BAKE_KEY_TINTABLE, textureRevealStruct.getTintableColor());

        return arpg;
    }

    private static ArpgObjectStruct toMapsArpg(TextureBakeStruct textureBakeStruct, int tier) {

        ArpgObjectStruct arpg = new ArpgObjectStruct();

        for (int m = 0; m < TextureMapType.TIERED_COUNT; m++)
            arpg.addProperty(ArpgUtility.toEnumName(TextureMapType.VALUES[m]),
                    textureBakeStruct.getTierMap(tier, TextureMapType.VALUES[m]));

        return arpg;
    }

    // Read \\

    public static TextureRevealStruct readReveal(ArpgObjectStruct revealArpg) {

        ArpgArrayStruct sharesArray = ArpgUtility.validateArray(revealArpg, ShaderSetting.TEXTURE_BAKE_KEY_SHARES,
                WorldSetting.COVERAGE_LEVEL_MAX + 1);
        float[] shares = new float[sharesArray.size()];

        for (int level = 0; level < shares.length; level++)
            shares[level] = sharesArray.get(level).getAsFloat();

        return new TextureRevealStruct(
                shares,
                ArpgUtility.validateInt(revealArpg, ShaderSetting.TEXTURE_BAKE_KEY_COLOR),
                ArpgUtility.validateInt(revealArpg, ShaderSetting.TEXTURE_BAKE_KEY_TINTABLE));
    }

    public static byte[] readMap(ArpgObjectStruct mapsArpg, TextureMapType mapType) {
        return ArpgUtility.validateBytes(mapsArpg, ArpgUtility.toEnumName(mapType));
    }
}

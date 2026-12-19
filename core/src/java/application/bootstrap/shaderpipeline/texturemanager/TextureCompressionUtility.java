package application.bootstrap.shaderpipeline.texturemanager;

import application.bootstrap.shaderpipeline.ShaderSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class TextureCompressionUtility extends EngineUtility {

    /*
     * Block-compresses one mip level for the GPU. Texels arrive as RGBA bytes,
     * rows bottom first as a texture layer holds them, and leave as 4x4 blocks
     * row by row exactly as glCompressedTexSubImage3D takes them; a level
     * smaller than a block repeats its edge texels. BC7 uses mode 6, one
     * subset of full RGBA endpoints with four-bit indices, fitted along the
     * block's principal axis and refined by least squares; BC5 stores the
     * first two channels as two BC4 blocks between their own extremes.
     */

    // Size \\

    public static int getLevelBytes(int width, int height) {
        return getBlocksAcross(width) * getBlocksAcross(height) * ShaderSetting.TEXTURE_BLOCK_BYTES;
    }

    public static int getChainBytes(int size) {

        int bytes = 0;

        for (int level = size; level >= 1; level >>= 1)
            bytes += getLevelBytes(level, level);

        return bytes;
    }

    private static int getBlocksAcross(int texels) {
        return Math.max(1, (texels + ShaderSetting.TEXTURE_BLOCK_EDGE - 1) / ShaderSetting.TEXTURE_BLOCK_EDGE);
    }

    // BC7 \\

    public static void encodeBC7(
            byte[] rgba,
            int width,
            int height,
            byte[] out,
            int offset,
            TextureCompressionScratchStruct textureCompressionScratchStruct) {

        int across = getBlocksAcross(width);
        int down = getBlocksAcross(height);

        for (int blockY = 0; blockY < down; blockY++) {
            for (int blockX = 0; blockX < across; blockX++) {
                gatherBlock(rgba, width, height, blockX, blockY, textureCompressionScratchStruct.texels);
                encodeBC7Block(textureCompressionScratchStruct, out,
                        offset + (blockY * across + blockX) * ShaderSetting.TEXTURE_BLOCK_BYTES);
            }
        }
    }

    private static void encodeBC7Block(
            TextureCompressionScratchStruct textureCompressionScratchStruct,
            byte[] out,
            int offset) {

        resolvePrincipalAxis(textureCompressionScratchStruct);
        resolveAxisEndpoints(textureCompressionScratchStruct);

        long bestError = fitEndpoints(textureCompressionScratchStruct);

        keepCandidate(textureCompressionScratchStruct);

        for (int pass = 0; pass < ShaderSetting.TEXTURE_BC7_REFINE_PASSES && bestError > 0; pass++) {

            if (!refineEndpoints(textureCompressionScratchStruct))
                break;

            long error = fitEndpoints(textureCompressionScratchStruct);

            if (error >= bestError)
                break;

            bestError = error;
            keepCandidate(textureCompressionScratchStruct);
        }

        writeBC7Block(textureCompressionScratchStruct, out, offset);
    }

    private static void resolvePrincipalAxis(TextureCompressionScratchStruct textureCompressionScratchStruct) {

        int channels = EngineSetting.COLOR_CHANNEL_COUNT;
        int texelCount = ShaderSetting.TEXTURE_BLOCK_TEXELS;
        int[] texels = textureCompressionScratchStruct.texels;
        float[] mean = textureCompressionScratchStruct.mean;
        float[] covariance = textureCompressionScratchStruct.covariance;
        float[] axis = textureCompressionScratchStruct.axis;
        float[] next = textureCompressionScratchStruct.axisNext;

        for (int c = 0; c < channels; c++) {

            float sum = 0f;

            for (int i = 0; i < texelCount; i++)
                sum += texels[i * channels + c];

            mean[c] = sum / texelCount;
        }

        for (int row = 0; row < channels; row++) {
            for (int column = 0; column < channels; column++) {

                float sum = 0f;

                for (int i = 0; i < texelCount; i++)
                    sum += (texels[i * channels + row] - mean[row]) * (texels[i * channels + column] - mean[column]);

                covariance[row * channels + column] = sum / texelCount;
            }
        }

        int widest = 0;

        for (int c = 1; c < channels; c++)
            if (covariance[c * channels + c] > covariance[widest * channels + widest])
                widest = c;

        for (int c = 0; c < channels; c++)
            axis[c] = covariance[widest * channels + c];

        for (int iteration = 0; iteration < ShaderSetting.TEXTURE_BC7_PCA_ITERATIONS; iteration++) {

            float largest = 0f;

            for (int row = 0; row < channels; row++) {

                float sum = 0f;

                for (int column = 0; column < channels; column++)
                    sum += covariance[row * channels + column] * axis[column];

                next[row] = sum;
                largest = Math.max(largest, Math.abs(sum));
            }

            if (largest <= ShaderSetting.TEXTURE_BC7_FLAT_VARIANCE)
                break;

            for (int c = 0; c < channels; c++)
                axis[c] = next[c] / largest;
        }

        float length = 0f;

        for (int c = 0; c < channels; c++)
            length += axis[c] * axis[c];

        length = (float) Math.sqrt(length);

        for (int c = 0; c < channels; c++)
            axis[c] = length > ShaderSetting.TEXTURE_BC7_FLAT_VARIANCE ? axis[c] / length : 0f;
    }

    private static void resolveAxisEndpoints(TextureCompressionScratchStruct textureCompressionScratchStruct) {

        int channels = EngineSetting.COLOR_CHANNEL_COUNT;
        int[] texels = textureCompressionScratchStruct.texels;
        float[] mean = textureCompressionScratchStruct.mean;
        float[] axis = textureCompressionScratchStruct.axis;
        float lowest = 0f;
        float highest = 0f;

        for (int i = 0; i < ShaderSetting.TEXTURE_BLOCK_TEXELS; i++) {

            float projection = 0f;

            for (int c = 0; c < channels; c++)
                projection += (texels[i * channels + c] - mean[c]) * axis[c];

            lowest = Math.min(lowest, projection);
            highest = Math.max(highest, projection);
        }

        for (int c = 0; c < channels; c++) {
            textureCompressionScratchStruct.lowEndpoint[c] = clampByte(mean[c] + axis[c] * lowest);
            textureCompressionScratchStruct.highEndpoint[c] = clampByte(mean[c] + axis[c] * highest);
        }
    }

    private static long fitEndpoints(TextureCompressionScratchStruct textureCompressionScratchStruct) {

        int channels = EngineSetting.COLOR_CHANNEL_COUNT;

        textureCompressionScratchStruct.lowParity = quantizeEndpoint(
                textureCompressionScratchStruct.lowEndpoint, textureCompressionScratchStruct.lowQuantized);
        textureCompressionScratchStruct.highParity = quantizeEndpoint(
                textureCompressionScratchStruct.highEndpoint, textureCompressionScratchStruct.highQuantized);

        int[] palette = textureCompressionScratchStruct.palette;

        for (int entry = 0; entry < ShaderSetting.TEXTURE_BC7_INDEX_COUNT; entry++) {

            int weight = ShaderSetting.TEXTURE_BC7_WEIGHTS[entry];

            for (int c = 0; c < channels; c++) {
                int low = expandEndpoint(
                        textureCompressionScratchStruct.lowQuantized[c], textureCompressionScratchStruct.lowParity);
                int high = expandEndpoint(
                        textureCompressionScratchStruct.highQuantized[c], textureCompressionScratchStruct.highParity);

                palette[entry * channels + c] = ((ShaderSetting.TEXTURE_BC7_WEIGHT_TOTAL - weight) * low
                        + weight * high + ShaderSetting.TEXTURE_BC7_WEIGHT_ROUNDING)
                        >> ShaderSetting.TEXTURE_BC7_WEIGHT_SHIFT;
            }
        }

        int[] texels = textureCompressionScratchStruct.texels;
        long error = 0L;

        for (int i = 0; i < ShaderSetting.TEXTURE_BLOCK_TEXELS; i++) {

            int bestEntry = 0;
            int bestDistance = Integer.MAX_VALUE;

            for (int entry = 0; entry < ShaderSetting.TEXTURE_BC7_INDEX_COUNT; entry++) {

                int distance = 0;

                for (int c = 0; c < channels; c++) {
                    int difference = texels[i * channels + c] - palette[entry * channels + c];

                    distance += difference * difference;
                }

                if (distance < bestDistance) {
                    bestDistance = distance;
                    bestEntry = entry;
                }
            }

            textureCompressionScratchStruct.indices[i] = bestEntry;
            error += bestDistance;
        }

        return error;
    }

    private static int quantizeEndpoint(float[] endpoint, int[] quantized) {

        int channels = EngineSetting.COLOR_CHANNEL_COUNT;
        int bestParity = 0;
        float bestError = Float.MAX_VALUE;

        for (int parity = 0; parity <= 1; parity++) {

            float error = 0f;

            for (int c = 0; c < channels; c++) {
                int value = quantizeChannel(endpoint[c], parity);
                float difference = expandEndpoint(value, parity) - endpoint[c];

                error += difference * difference;
            }

            if (error < bestError) {
                bestError = error;
                bestParity = parity;
            }
        }

        for (int c = 0; c < channels; c++)
            quantized[c] = quantizeChannel(endpoint[c], bestParity);

        return bestParity;
    }

    private static int quantizeChannel(float value, int parity) {
        return Math.max(
                0, Math.min(ShaderSetting.TEXTURE_BC7_ENDPOINT_MAX, Math.round((value - parity) * EngineSetting.HALF)));
    }

    private static int expandEndpoint(int quantized, int parity) {
        return (quantized << 1) | parity;
    }

    private static boolean refineEndpoints(TextureCompressionScratchStruct textureCompressionScratchStruct) {

        int channels = EngineSetting.COLOR_CHANNEL_COUNT;
        int[] texels = textureCompressionScratchStruct.texels;
        float lowSquares = 0f;
        float cross = 0f;
        float highSquares = 0f;

        for (int c = 0; c < channels; c++) {
            textureCompressionScratchStruct.lowEndpoint[c] = 0f;
            textureCompressionScratchStruct.highEndpoint[c] = 0f;
        }

        for (int i = 0; i < ShaderSetting.TEXTURE_BLOCK_TEXELS; i++) {

            float weight = ShaderSetting.TEXTURE_BC7_WEIGHTS[textureCompressionScratchStruct.indices[i]]
                    / (float) ShaderSetting.TEXTURE_BC7_WEIGHT_TOTAL;
            float inverse = 1f - weight;

            lowSquares += inverse * inverse;
            cross += inverse * weight;
            highSquares += weight * weight;

            for (int c = 0; c < channels; c++) {
                textureCompressionScratchStruct.lowEndpoint[c] += inverse * texels[i * channels + c];
                textureCompressionScratchStruct.highEndpoint[c] += weight * texels[i * channels + c];
            }
        }

        float determinant = lowSquares * highSquares - cross * cross;

        if (Math.abs(determinant) <= ShaderSetting.TEXTURE_BC7_FLAT_VARIANCE)
            return false;

        for (int c = 0; c < channels; c++) {

            float lowSum = textureCompressionScratchStruct.lowEndpoint[c];
            float highSum = textureCompressionScratchStruct.highEndpoint[c];

            textureCompressionScratchStruct.lowEndpoint[c] = clampByte(
                    (highSquares * lowSum - cross * highSum) / determinant);
            textureCompressionScratchStruct.highEndpoint[c] = clampByte(
                    (lowSquares * highSum - cross * lowSum) / determinant);
        }

        return true;
    }

    private static void keepCandidate(TextureCompressionScratchStruct textureCompressionScratchStruct) {

        System.arraycopy(
                textureCompressionScratchStruct.lowQuantized,
                0,
                textureCompressionScratchStruct.bestLowQuantized,
                0,
                EngineSetting.COLOR_CHANNEL_COUNT);
        System.arraycopy(
                textureCompressionScratchStruct.highQuantized,
                0,
                textureCompressionScratchStruct.bestHighQuantized,
                0,
                EngineSetting.COLOR_CHANNEL_COUNT);
        System.arraycopy(
                textureCompressionScratchStruct.indices,
                0,
                textureCompressionScratchStruct.bestIndices,
                0,
                ShaderSetting.TEXTURE_BLOCK_TEXELS);
        textureCompressionScratchStruct.bestLowParity = textureCompressionScratchStruct.lowParity;
        textureCompressionScratchStruct.bestHighParity = textureCompressionScratchStruct.highParity;
    }

    private static void writeBC7Block(
            TextureCompressionScratchStruct textureCompressionScratchStruct,
            byte[] out,
            int offset) {

        int[] low = textureCompressionScratchStruct.bestLowQuantized;
        int[] high = textureCompressionScratchStruct.bestHighQuantized;
        int lowParity = textureCompressionScratchStruct.bestLowParity;
        int highParity = textureCompressionScratchStruct.bestHighParity;
        int[] indices = textureCompressionScratchStruct.bestIndices;
        int highestIndex = ShaderSetting.TEXTURE_BC7_INDEX_COUNT - 1;

        if (indices[0] >= ShaderSetting.TEXTURE_BC7_ANCHOR_INDEX_LIMIT) {

            int[] swapped = low;

            low = high;
            high = swapped;

            int parity = lowParity;

            lowParity = highParity;
            highParity = parity;

            for (int i = 0; i < ShaderSetting.TEXTURE_BLOCK_TEXELS; i++)
                indices[i] = highestIndex - indices[i];
        }

        textureCompressionScratchStruct.bits[0] = 0L;
        textureCompressionScratchStruct.bits[1] = 0L;
        textureCompressionScratchStruct.bitPosition = 0;

        writeBits(
                textureCompressionScratchStruct,
                ShaderSetting.TEXTURE_BC7_MODE6_HEADER,
                ShaderSetting.TEXTURE_BC7_MODE6_HEADER_BITS);

        for (int c = 0; c < EngineSetting.COLOR_CHANNEL_COUNT; c++) {
            writeBits(textureCompressionScratchStruct, low[c], ShaderSetting.TEXTURE_BC7_ENDPOINT_BITS);
            writeBits(textureCompressionScratchStruct, high[c], ShaderSetting.TEXTURE_BC7_ENDPOINT_BITS);
        }

        writeBits(textureCompressionScratchStruct, lowParity, 1);
        writeBits(textureCompressionScratchStruct, highParity, 1);
        writeBits(textureCompressionScratchStruct, indices[0], ShaderSetting.TEXTURE_BC7_ANCHOR_INDEX_BITS);

        for (int i = 1; i < ShaderSetting.TEXTURE_BLOCK_TEXELS; i++)
            writeBits(textureCompressionScratchStruct, indices[i], ShaderSetting.TEXTURE_BC7_INDEX_BITS);

        writeLong(textureCompressionScratchStruct.bits[0], out, offset);
        writeLong(textureCompressionScratchStruct.bits[1], out, offset + Long.BYTES);
    }

    // BC5 \\

    public static void encodeBC5(
            byte[] rgba,
            int width,
            int height,
            byte[] out,
            int offset,
            TextureCompressionScratchStruct textureCompressionScratchStruct) {

        int across = getBlocksAcross(width);
        int down = getBlocksAcross(height);

        for (int blockY = 0; blockY < down; blockY++) {
            for (int blockX = 0; blockX < across; blockX++) {

                gatherBlock(rgba, width, height, blockX, blockY, textureCompressionScratchStruct.texels);

                int blockOffset = offset + (blockY * across + blockX) * ShaderSetting.TEXTURE_BLOCK_BYTES;

                for (int c = 0; c < ShaderSetting.TEXTURE_BC5_CHANNELS; c++)
                    encodeBC4Block(
                            textureCompressionScratchStruct, c, out, blockOffset + c * ShaderSetting.TEXTURE_BC4_BYTES);
            }
        }
    }

    private static void encodeBC4Block(
            TextureCompressionScratchStruct textureCompressionScratchStruct,
            int channel,
            byte[] out,
            int offset) {

        int channels = EngineSetting.COLOR_CHANNEL_COUNT;
        int steps = ShaderSetting.TEXTURE_BC4_INTERPOLATION_STEPS;
        int[] texels = textureCompressionScratchStruct.texels;
        int high = 0;
        int low = EngineSetting.PACKED_COLOR_CHANNEL_MASK;

        for (int i = 0; i < ShaderSetting.TEXTURE_BLOCK_TEXELS; i++) {
            high = Math.max(high, texels[i * channels + channel]);
            low = Math.min(low, texels[i * channels + channel]);
        }

        int[] palette = textureCompressionScratchStruct.palette;

        palette[0] = high;
        palette[1] = low;

        for (int entry = ShaderSetting.TEXTURE_BC4_INTERPOLATED_FIRST;
                entry < ShaderSetting.TEXTURE_BC4_PALETTE_SIZE;
                entry++)
            palette[entry] = Math.round(((steps + 1 - entry) * high + (entry - 1) * low) / (float) steps);

        long bits = (long) high | ((long) low << Byte.SIZE);
        int shift = ShaderSetting.TEXTURE_BC4_INDEX_START_BITS;

        for (int i = 0; i < ShaderSetting.TEXTURE_BLOCK_TEXELS; i++) {

            int value = texels[i * channels + channel];
            int bestEntry = 0;
            int bestDistance = Integer.MAX_VALUE;

            for (int entry = 0; high > low && entry < ShaderSetting.TEXTURE_BC4_PALETTE_SIZE; entry++) {

                int distance = Math.abs(value - palette[entry]);

                if (distance < bestDistance) {
                    bestDistance = distance;
                    bestEntry = entry;
                }
            }

            bits |= (long) bestEntry << shift;
            shift += ShaderSetting.TEXTURE_BC4_INDEX_BITS;
        }

        writeLong(bits, out, offset);
    }

    // Utility \\

    private static void gatherBlock(byte[] rgba, int width, int height, int blockX, int blockY, int[] texels) {

        int channels = EngineSetting.COLOR_CHANNEL_COUNT;
        int edge = ShaderSetting.TEXTURE_BLOCK_EDGE;

        for (int row = 0; row < edge; row++) {

            int y = Math.min(blockY * edge + row, height - 1);

            for (int column = 0; column < edge; column++) {

                int x = Math.min(blockX * edge + column, width - 1);
                int source = (y * width + x) * channels;
                int target = (row * edge + column) * channels;

                for (int c = 0; c < channels; c++)
                    texels[target + c] = rgba[source + c] & EngineSetting.PACKED_COLOR_CHANNEL_MASK;
            }
        }
    }

    private static void writeBits(
            TextureCompressionScratchStruct textureCompressionScratchStruct,
            int value,
            int count) {

        int position = textureCompressionScratchStruct.bitPosition;

        if (position < Long.SIZE) {

            textureCompressionScratchStruct.bits[0] |= (long) value << position;

            if (position + count > Long.SIZE)
                textureCompressionScratchStruct.bits[1] |= (long) value >>> (Long.SIZE - position);
        } else {
            textureCompressionScratchStruct.bits[1] |= (long) value << (position - Long.SIZE);
        }

        textureCompressionScratchStruct.bitPosition = position + count;
    }

    private static void writeLong(long value, byte[] out, int offset) {
        for (int i = 0; i < Long.BYTES; i++)
            out[offset + i] = (byte) (value >>> (i * Byte.SIZE));
    }

    private static float clampByte(float value) {
        return Math.max(0f, Math.min(EngineSetting.PACKED_COLOR_CHANNEL_MASK, value));
    }
}

package editor.bootstrap.recorderpipeline.util;

import java.nio.ByteBuffer;

import editor.bootstrap.recorderpipeline.RecorderSetting;
import org.jcodec.common.model.Picture;

import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class VideoFrameUtility extends EngineUtility {

    /*
     * Turns frames read back from the GPU into frames a video takes. A read
     * back is four bytes a pixel, blue first and rows bottom up, at the render
     * size; accumulate() adds it into a running sum at the output size, every
     * output pixel taking the square of render pixels it covers, and resolve()
     * divides the sum by how many pixels went into each and writes three bytes
     * a pixel, blue first and rows top down, clearing the sum as it goes. So
     * supersampling and motion blur are one average, and neither allocates.
     * toYuv420() and toYuv422() turn such a frame into the studio-range
     * BT.709 planes of a picture an encoder takes, each chroma sample from the
     * average of the pixels it covers, and fill the picture's macroblock
     * padding past the frame's edges by repeating the last row and column.
     * Export sizes are even, so every chroma sample covers whole pixels.
     */

    public static void accumulate(
            ByteBuffer source,
            int renderWidth,
            int renderHeight,
            int scale,
            int[] sum,
            int outputWidth,
            int outputHeight) {

        int sourceStride = renderWidth * EngineSetting.BYTES_PER_PIXEL_BGRA;
        int sampleStride = scale * EngineSetting.BYTES_PER_PIXEL_BGRA;

        for (int y = 0; y < outputHeight; y++) {

            int outputRow = y * outputWidth * RecorderSetting.RECORDER_FRAME_BYTES_PER_PIXEL;

            for (int sampleY = 0; sampleY < scale; sampleY++) {

                int sourceRow = (renderHeight - 1 - (y * scale + sampleY)) * sourceStride;

                for (int x = 0; x < outputWidth; x++) {

                    int target = outputRow + x * RecorderSetting.RECORDER_FRAME_BYTES_PER_PIXEL;
                    int sourcePixel = sourceRow + x * sampleStride;

                    for (int sampleX = 0; sampleX < scale; sampleX++) {

                        int pixel = sourcePixel + sampleX * EngineSetting.BYTES_PER_PIXEL_BGRA;

                        sum[target] += source.get(pixel) & RecorderSetting.RECORDER_BYTE_MASK;
                        sum[target + RecorderSetting.RECORDER_FRAME_GREEN_OFFSET] += source.get(
                                pixel + EngineSetting.BGRA_GREEN_OFFSET) & RecorderSetting.RECORDER_BYTE_MASK;
                        sum[target + RecorderSetting.RECORDER_FRAME_RED_OFFSET] += source.get(
                                pixel + EngineSetting.BGRA_RED_OFFSET) & RecorderSetting.RECORDER_BYTE_MASK;
                    }
                }
            }
        }
    }

    public static void resolve(int[] sum, int divisor, byte[] frame) {

        int rounding = divisor / RecorderSetting.RECORDER_FRAME_ROUNDING_DIVISOR;

        for (int i = 0; i < frame.length; i++) {
            frame[i] = (byte) ((sum[i] + rounding) / divisor);
            sum[i] = 0;
        }
    }

    // YUV \\

    public static void toYuv420(byte[] frame, int width, int height, Picture picture) {

        byte[] luma = picture.getPlaneData(RecorderSetting.RECORDER_YUV_PLANE_LUMA);
        byte[] blue = picture.getPlaneData(RecorderSetting.RECORDER_YUV_PLANE_BLUE);
        byte[] red = picture.getPlaneData(RecorderSetting.RECORDER_YUV_PLANE_RED);
        int lumaStride = picture.getPlaneWidth(RecorderSetting.RECORDER_YUV_PLANE_LUMA);
        int chromaStride = picture.getPlaneWidth(RecorderSetting.RECORDER_YUV_PLANE_BLUE);
        int rowBytes = width * RecorderSetting.RECORDER_FRAME_BYTES_PER_PIXEL;

        for (int y = 0; y < height; y += RecorderSetting.RECORDER_YUV_CHROMA_SPAN) {

            int topRow = y * rowBytes;
            int bottomRow = topRow + rowBytes;
            int topLuma = y * lumaStride;
            int bottomLuma = topLuma + lumaStride;
            int chromaRow = (y >> 1) * chromaStride;

            for (int x = 0; x < width; x += RecorderSetting.RECORDER_YUV_CHROMA_SPAN) {

                int topLeft = topRow + x * RecorderSetting.RECORDER_FRAME_BYTES_PER_PIXEL;
                int topRight = topLeft + RecorderSetting.RECORDER_FRAME_BYTES_PER_PIXEL;
                int bottomLeft = bottomRow + x * RecorderSetting.RECORDER_FRAME_BYTES_PER_PIXEL;
                int bottomRight = bottomLeft + RecorderSetting.RECORDER_FRAME_BYTES_PER_PIXEL;

                luma[topLuma + x] = toLuma(frame, topLeft);
                luma[topLuma + x + 1] = toLuma(frame, topRight);
                luma[bottomLuma + x] = toLuma(frame, bottomLeft);
                luma[bottomLuma + x + 1] = toLuma(frame, bottomRight);

                int b = toByte(frame[topLeft]) + toByte(frame[topRight])
                        + toByte(frame[bottomLeft]) + toByte(frame[bottomRight]);
                int g =
                        toByte(frame[topLeft + RecorderSetting.RECORDER_FRAME_GREEN_OFFSET])
                                + toByte(frame[topRight + RecorderSetting.RECORDER_FRAME_GREEN_OFFSET])
                                + toByte(frame[bottomLeft + RecorderSetting.RECORDER_FRAME_GREEN_OFFSET])
                                + toByte(frame[bottomRight + RecorderSetting.RECORDER_FRAME_GREEN_OFFSET]);
                int r =
                        toByte(frame[topLeft + RecorderSetting.RECORDER_FRAME_RED_OFFSET])
                                + toByte(frame[topRight + RecorderSetting.RECORDER_FRAME_RED_OFFSET])
                                + toByte(frame[bottomLeft + RecorderSetting.RECORDER_FRAME_RED_OFFSET])
                                + toByte(frame[bottomRight + RecorderSetting.RECORDER_FRAME_RED_OFFSET]);
                int chroma = chromaRow + (x >> 1);

                blue[chroma] = toChroma(
                        RecorderSetting.RECORDER_YUV_BLUE_RED * r + RecorderSetting.RECORDER_YUV_BLUE_GREEN * g
                                + RecorderSetting.RECORDER_YUV_BLUE_BLUE * b,
                        RecorderSetting.RECORDER_YUV420_AVERAGE_SHIFT);
                red[chroma] = toChroma(
                        RecorderSetting.RECORDER_YUV_RED_RED * r + RecorderSetting.RECORDER_YUV_RED_GREEN * g
                                + RecorderSetting.RECORDER_YUV_RED_BLUE * b,
                        RecorderSetting.RECORDER_YUV420_AVERAGE_SHIFT);
            }
        }

        padPlane(luma, width, height, lumaStride, picture.getPlaneHeight(RecorderSetting.RECORDER_YUV_PLANE_LUMA));
        padPlane(
                blue, width >> 1, height >> 1, chromaStride,
                picture.getPlaneHeight(RecorderSetting.RECORDER_YUV_PLANE_BLUE));
        padPlane(
                red, width >> 1, height >> 1, chromaStride,
                picture.getPlaneHeight(RecorderSetting.RECORDER_YUV_PLANE_RED));
    }

    public static void toYuv422(byte[] frame, int width, int height, Picture picture) {

        byte[] luma = picture.getPlaneData(RecorderSetting.RECORDER_YUV_PLANE_LUMA);
        byte[] blue = picture.getPlaneData(RecorderSetting.RECORDER_YUV_PLANE_BLUE);
        byte[] red = picture.getPlaneData(RecorderSetting.RECORDER_YUV_PLANE_RED);
        int lumaStride = picture.getPlaneWidth(RecorderSetting.RECORDER_YUV_PLANE_LUMA);
        int chromaStride = picture.getPlaneWidth(RecorderSetting.RECORDER_YUV_PLANE_BLUE);
        int rowBytes = width * RecorderSetting.RECORDER_FRAME_BYTES_PER_PIXEL;

        for (int y = 0; y < height; y++) {

            int row = y * rowBytes;
            int lumaRow = y * lumaStride;
            int chromaRow = y * chromaStride;

            for (int x = 0; x < width; x += RecorderSetting.RECORDER_YUV_CHROMA_SPAN) {

                int left = row + x * RecorderSetting.RECORDER_FRAME_BYTES_PER_PIXEL;
                int right = left + RecorderSetting.RECORDER_FRAME_BYTES_PER_PIXEL;

                luma[lumaRow + x] = toLuma(frame, left);
                luma[lumaRow + x + 1] = toLuma(frame, right);

                int b = toByte(frame[left]) + toByte(frame[right]);
                int g =
                        toByte(frame[left + RecorderSetting.RECORDER_FRAME_GREEN_OFFSET])
                                + toByte(frame[right + RecorderSetting.RECORDER_FRAME_GREEN_OFFSET]);
                int r =
                        toByte(frame[left + RecorderSetting.RECORDER_FRAME_RED_OFFSET])
                                + toByte(frame[right + RecorderSetting.RECORDER_FRAME_RED_OFFSET]);
                int chroma = chromaRow + (x >> 1);

                blue[chroma] = toChroma(
                        RecorderSetting.RECORDER_YUV_BLUE_RED * r + RecorderSetting.RECORDER_YUV_BLUE_GREEN * g
                                + RecorderSetting.RECORDER_YUV_BLUE_BLUE * b,
                        RecorderSetting.RECORDER_YUV422_AVERAGE_SHIFT);
                red[chroma] = toChroma(
                        RecorderSetting.RECORDER_YUV_RED_RED * r + RecorderSetting.RECORDER_YUV_RED_GREEN * g
                                + RecorderSetting.RECORDER_YUV_RED_BLUE * b,
                        RecorderSetting.RECORDER_YUV422_AVERAGE_SHIFT);
            }
        }

        padPlane(luma, width, height, lumaStride, picture.getPlaneHeight(RecorderSetting.RECORDER_YUV_PLANE_LUMA));
        padPlane(
                blue, width >> 1, height, chromaStride,
                picture.getPlaneHeight(RecorderSetting.RECORDER_YUV_PLANE_BLUE));
        padPlane(red, width >> 1, height, chromaStride, picture.getPlaneHeight(RecorderSetting.RECORDER_YUV_PLANE_RED));
    }

    private static byte toLuma(byte[] frame, int pixel) {

        int weighted =
                RecorderSetting.RECORDER_YUV_LUMA_BLUE * toByte(frame[pixel])
                        + RecorderSetting.RECORDER_YUV_LUMA_GREEN * toByte(
                                frame[pixel + RecorderSetting.RECORDER_FRAME_GREEN_OFFSET])
                        + RecorderSetting.RECORDER_YUV_LUMA_RED * toByte(
                                frame[pixel + RecorderSetting.RECORDER_FRAME_RED_OFFSET]);

        return (byte) (((weighted + RecorderSetting.RECORDER_YUV_ROUNDING) >> RecorderSetting.RECORDER_YUV_SHIFT)
                + RecorderSetting.RECORDER_YUV_LUMA_BLACK - RecorderSetting.RECORDER_YUV_PLANE_OFFSET);
    }

    private static byte toChroma(int weighted, int samplesShift) {

        int shift = RecorderSetting.RECORDER_YUV_SHIFT + samplesShift;

        return (byte) ((weighted + (1 << (shift - 1))) >> shift);
    }

    private static int toByte(byte value) {
        return value & RecorderSetting.RECORDER_BYTE_MASK;
    }

    private static void padPlane(byte[] plane, int width, int height, int stride, int planeHeight) {

        if (width < stride)
            for (int y = 0; y < height; y++) {

                int row = y * stride;
                byte edge = plane[row + width - 1];

                for (int x = width; x < stride; x++)
                    plane[row + x] = edge;
            }

        int lastRow = (height - 1) * stride;

        for (int y = height; y < planeHeight; y++)
            System.arraycopy(plane, lastRow, plane, y * stride, stride);
    }
}

package engine.assets.image;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;

import engine.root.EngineSetting;

class PngDataInputStream extends InputStream {

    /*
     * The compressed pixels of a PNG as one run of bytes, however many data
     * chunks the file splits them into. It starts inside the first of them and
     * ends at the first chunk of any other kind.
     */

    // Source
    private final DataInputStream dataInputStream;

    // Chunk
    private int remaining;
    private boolean ended;

    // Constructor \\

    PngDataInputStream(DataInputStream dataInputStream, int remaining) {

        // Source
        this.dataInputStream = dataInputStream;

        // Chunk
        this.remaining = remaining;
    }

    // Read \\

    @Override
    public int read() throws IOException {
        return advance() ? take(1, dataInputStream.read()) : EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    public int read(byte[] out, int offset, int length) throws IOException {

        if (!advance())
            return EngineSetting.INDEX_NOT_FOUND;

        int count = dataInputStream.read(out, offset, Math.min(length, remaining));

        return take(Math.max(0, count), count);
    }

    private int take(int count, int result) {

        this.remaining -= count;

        return result;
    }

    private boolean advance() throws IOException {

        while (remaining == 0 && !ended) {

            dataInputStream.skipNBytes(EngineSetting.PNG_CHECKSUM_BYTES);

            int length = dataInputStream.readInt();

            if (dataInputStream.readInt() == EngineSetting.PNG_CHUNK_DATA)
                this.remaining = length;
            else
                this.ended = true;
        }

        return !ended;
    }
}

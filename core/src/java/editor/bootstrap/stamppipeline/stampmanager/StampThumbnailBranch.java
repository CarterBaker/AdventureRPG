package editor.bootstrap.stamppipeline.stampmanager;

import java.nio.ByteBuffer;
import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import editor.bootstrap.stamppipeline.StampSetting;
import editor.bootstrap.stamppipeline.stamp.StampHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import engine.util.memory.BufferUtility;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class StampThumbnailBranch extends BranchPackage {

    /*
     * Main thread — draws each stamp's emblem the way a creature kit shows
     * its parts: the part seen from the front, fitted to a square with a
     * margin, every face's two triangles laid over the texels they cover,
     * the nearest one kept, each shaded by how far it turns toward the
     * viewer. Texels hold the shade with the coverage as alpha, so the tile's
     * colour tints them. A texture is made the first time a tile asks for
     * one, drawn again only after its stamp is rebuilt, and deleted with its
     * stamp; rows are bottom first, as every sprite's are.
     */

    // Internal
    private TextureManager textureManager;

    // Thumbnails
    private IntArrayList stampID2Texture;
    private BooleanArrayList stampID2Stale;

    // Scratch
    private float[] shades;
    private float[] depths;
    private ByteBuffer texels;
    private float[] cornerX;
    private float[] cornerY;
    private float[] cornerZ;
    private Vector3 edgeA;
    private Vector3 edgeB;

    // Internal \\

    @Override
    protected void create() {

        int texelCount = StampSetting.STAMP_THUMBNAIL_SIZE * StampSetting.STAMP_THUMBNAIL_SIZE;

        // Thumbnails
        this.stampID2Texture = new IntArrayList();
        this.stampID2Stale = new BooleanArrayList();

        // Scratch
        this.shades = new float[texelCount];
        this.depths = new float[texelCount];
        this.texels = BufferUtility.newByteBuffer(texelCount * EngineSetting.COLOR_CHANNEL_COUNT);
        this.cornerX = new float[RenderSetting.QUAD_VERTEX_COUNT];
        this.cornerY = new float[RenderSetting.QUAD_VERTEX_COUNT];
        this.cornerZ = new float[RenderSetting.QUAD_VERTEX_COUNT];
        this.edgeA = new Vector3();
        this.edgeB = new Vector3();
    }

    @Override
    protected void get() {
        this.textureManager = get(TextureManager.class);
    }

    @Override
    protected void dispose() {

        for (int i = 0; i < stampID2Texture.size(); i++)
            if (stampID2Texture.getInt(i) != 0)
                textureManager.deleteTexture2D(stampID2Texture.getInt(i));

        stampID2Texture.clear();
        stampID2Stale.clear();
    }

    // Management \\

    void invalidate(int stampID) {

        reserve(stampID);
        stampID2Stale.set(stampID, true);
    }

    void release(int stampID) {

        if (stampID >= stampID2Texture.size() || stampID2Texture.getInt(stampID) == 0)
            return;

        textureManager.deleteTexture2D(stampID2Texture.getInt(stampID));
        stampID2Texture.set(stampID, 0);
        stampID2Stale.set(stampID, true);
    }

    private void reserve(int stampID) {
        while (stampID2Texture.size() <= stampID) {
            stampID2Texture.add(0);
            stampID2Stale.add(true);
        }
    }

    // Draw \\

    private void draw(StampHandle stampHandle, int texture) {

        RiggedMeshStruct riggedMeshStruct = stampHandle.getMesh();
        Vector3 min = stampHandle.getBoundsMin();
        Vector3 max = stampHandle.getBoundsMax();
        int size = StampSetting.STAMP_THUMBNAIL_SIZE;
        float span = Math.max(Math.max(max.x - min.x, max.y - min.y), Float.MIN_NORMAL);
        float scale = size * (1f - StampSetting.STAMP_THUMBNAIL_MARGIN * EngineSetting.HALVES_PER_WHOLE_FLOAT) / span;
        float offsetX = size * EngineSetting.HALF - (min.x + max.x) * EngineSetting.HALF * scale;
        float offsetY = size * EngineSetting.HALF - (min.y + max.y) * EngineSetting.HALF * scale;

        Arrays.fill(shades, 0f);
        Arrays.fill(depths, Float.NEGATIVE_INFINITY);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int vertexIndex = riggedMeshStruct.getFaceVertex(f, c);

                cornerX[c] = riggedMeshStruct.getX(vertexIndex) * scale + offsetX;
                cornerY[c] = riggedMeshStruct.getY(vertexIndex) * scale + offsetY;
                cornerZ[c] = riggedMeshStruct.getZ(vertexIndex);
            }

            float shade = resolveShade(riggedMeshStruct, f);

            fillTriangle(0, 1, GeometrySetting.QUAD_CORNER_THIRD, shade);
            fillTriangle(0, GeometrySetting.QUAD_CORNER_THIRD, GeometrySetting.QUAD_CORNER_FOURTH, shade);
        }

        upload(texture);
    }

    private float resolveShade(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        int a = riggedMeshStruct.getFaceVertex(faceIndex, 0);
        int b = riggedMeshStruct.getFaceVertex(faceIndex, 1);
        int c = riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_THIRD);
        int d = riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_FOURTH);

        edgeA
                .set(riggedMeshStruct.getX(c) - riggedMeshStruct.getX(a),
                riggedMeshStruct.getY(c) - riggedMeshStruct.getY(a),
                riggedMeshStruct.getZ(c) - riggedMeshStruct.getZ(a));
        edgeB
                .set(riggedMeshStruct.getX(d) - riggedMeshStruct.getX(b),
                riggedMeshStruct.getY(d) - riggedMeshStruct.getY(b),
                riggedMeshStruct.getZ(d) - riggedMeshStruct.getZ(b));

        float nx = edgeA.y * edgeB.z - edgeA.z * edgeB.y;
        float ny = edgeA.z * edgeB.x - edgeA.x * edgeB.z;
        float nz = edgeA.x * edgeB.y - edgeA.y * edgeB.x;
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        float facing = length > 0f ? Math.abs(nz) / length : 0f;

        return StampSetting.STAMP_THUMBNAIL_SHADE_MIN + (1f - StampSetting.STAMP_THUMBNAIL_SHADE_MIN) * facing;
    }

    private void fillTriangle(int a, int b, int c, float shade) {

        int size = StampSetting.STAMP_THUMBNAIL_SIZE;
        float area = (cornerX[b] - cornerX[a]) * (cornerY[c] - cornerY[a])
                - (cornerY[b] - cornerY[a]) * (cornerX[c] - cornerX[a]);

        if (area == 0f)
            return;

        int minX = Math.max(0, (int) Math.floor(Math.min(cornerX[a], Math.min(cornerX[b], cornerX[c]))));
        int maxX = Math.min(size - 1, (int) Math.ceil(Math.max(cornerX[a], Math.max(cornerX[b], cornerX[c]))));
        int minY = Math.max(0, (int) Math.floor(Math.min(cornerY[a], Math.min(cornerY[b], cornerY[c]))));
        int maxY = Math.min(size - 1, (int) Math.ceil(Math.max(cornerY[a], Math.max(cornerY[b], cornerY[c]))));

        for (int y = minY; y <= maxY; y++)
            for (int x = minX; x <= maxX; x++) {

                float px = x + EngineSetting.CELL_CENTER_OFFSET;
                float py = y + EngineSetting.CELL_CENTER_OFFSET;
                float wa = ((cornerX[b] - px) * (cornerY[c] - py) - (cornerY[b] - py) * (cornerX[c] - px)) / area;
                float wb = ((cornerX[c] - px) * (cornerY[a] - py) - (cornerY[c] - py) * (cornerX[a] - px)) / area;
                float wc = 1f - wa - wb;

                if (wa < 0f || wb < 0f || wc < 0f)
                    continue;

                int index = y * size + x;
                float depth = wa * cornerZ[a] + wb * cornerZ[b] + wc * cornerZ[c];

                if (depth <= depths[index])
                    continue;

                depths[index] = depth;
                shades[index] = shade;
            }
    }

    private void upload(int texture) {

        int channelMax = EngineSetting.PACKED_COLOR_CHANNEL_MASK;

        texels.clear();

        for (int i = 0; i < shades.length; i++) {

            byte shade = (byte) Math.round(shades[i] * channelMax);

            texels.put(shade)
                    .put(shade)
                    .put(shade)
                    .put((byte) (shades[i] > 0f ? channelMax : 0));
        }

        texels.flip();
        textureManager.updateTexture2D(
                texture, 0, 0, StampSetting.STAMP_THUMBNAIL_SIZE, StampSetting.STAMP_THUMBNAIL_SIZE, texels);
    }

    // Accessible \\

    int getThumbnail(StampHandle stampHandle) {

        int stampID = stampHandle.getStampID();

        reserve(stampID);

        if (stampID2Texture.getInt(stampID) == 0)
            stampID2Texture.set(stampID, textureManager.createTexture2D(
                    StampSetting.STAMP_THUMBNAIL_SIZE,
                    StampSetting.STAMP_THUMBNAIL_SIZE,
                    EngineSetting.GL_CLAMP_TO_EDGE,
                    EngineSetting.GL_LINEAR));

        if (stampID2Stale.getBoolean(stampID)) {
            draw(stampHandle, stampID2Texture.getInt(stampID));
            stampID2Stale.set(stampID, false);
        }

        return stampID2Texture.getInt(stampID);
    }
}

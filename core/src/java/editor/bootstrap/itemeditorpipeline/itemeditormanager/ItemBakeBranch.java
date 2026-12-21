package editor.bootstrap.itemeditorpipeline.itemeditormanager;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.rigmanager.RigManager;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelModelStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelQuadListStruct;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.bootstrap.imagepipeline.ImageSetting;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.texture.TextureBakeStruct;
import application.bootstrap.shaderpipeline.texture.TextureSourceStruct;
import application.bootstrap.shaderpipeline.texturemanager.AliasLibraryStruct;
import application.bootstrap.shaderpipeline.texturemanager.AliasStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureBakeUtility;
import application.bootstrap.shaderpipeline.texturemanager.TextureCompressionScratchStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.itemeditorpipeline.ItemEditorSetting;
import engine.assets.image.Pixmap;
import engine.assets.image.PixmapUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntArrays;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ItemBakeBranch extends BranchPackage {

    /*
     * Bakes an item for the mesh tools, as a voxel modeller exports a mesh:
     * the cubes and walls merged greedily into quads, every quad unwrapped
     * flat as its own island laid in the block's own texel directions, the
     * islands packed into one square atlas at as many texels a sub-voxel as
     * the largest tier holds, and every map the parts' materials carry baked
     * into it from each part's own material, the way a material-ID bake
     * fills a mesh's maps before it is painted over. The maps are written as
     * a texture of the item pack the bake keeps them in, under the item's
     * name, baked and shown at once, so the Paint tab paints them as any
     * texture; the mesh is skinned wholly to the root of the one-bone item
     * rig every item shares, so no item needs a rig of its own. A wall is
     * one quad seen from both sides, so it becomes two faces sharing one
     * island. Baking again lays the maps out afresh from the cubes, as an
     * export does, painting over the last bake.
     */

    // Internal
    private SubVoxelManager subVoxelManager;
    private TextureManager textureManager;
    private ImageManager imageManager;
    private RigManager rigManager;

    // Directory
    private File textureRoot;
    private File bakeRoot;

    // Status
    private String refusal;

    // Scratch
    private SubVoxelQuadListStruct subVoxelQuadListStruct;
    private IntArrayList islandX;
    private IntArrayList islandY;
    private float[] corners;
    private int[] cornerCells;
    private int[] wallCell;
    private Long2IntOpenHashMap position2Vertex;
    private TextureCompressionScratchStruct textureCompressionScratchStruct;

    // Internal \\

    @Override
    protected void create() {

        // Directory
        this.textureRoot = new File(EngineSetting.BLOCK_TEXTURE_PATH);
        this.bakeRoot = new File(ShaderSetting.BAKED_TEXTURE_PATH);

        // Scratch
        this.subVoxelQuadListStruct = new SubVoxelQuadListStruct();
        this.islandX = new IntArrayList();
        this.islandY = new IntArrayList();
        this.corners = new float[RenderSetting.QUAD_VERTEX_COUNT * EngineSetting.AXIS_COUNT];
        this.cornerCells = new int[RenderSetting.QUAD_VERTEX_COUNT * EngineSetting.AXIS_COUNT];
        this.wallCell = new int[EngineSetting.AXIS_COUNT];
        this.position2Vertex = new Long2IntOpenHashMap();
        this.position2Vertex.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.textureCompressionScratchStruct = new TextureCompressionScratchStruct();
    }

    @Override
    protected void get() {

        this.subVoxelManager = get(SubVoxelManager.class);
        this.textureManager = get(TextureManager.class);
        this.imageManager = get(ImageManager.class);
        this.rigManager = get(RigManager.class);
    }

    // Bake \\

    RiggedMeshStruct bake(SubVoxelModelStruct subVoxelModelStruct, String textureName) {

        subVoxelManager.meshModel(subVoxelModelStruct, subVoxelQuadListStruct);

        if (subVoxelQuadListStruct.isEmpty()) {
            this.refusal = ItemEditorSetting.ITEM_EDITOR_MESSAGE_EMPTY;
            return null;
        }

        int texels = ItemEditorSetting.ITEM_BAKE_TEXELS_PER_CELL;
        int atlasSize = resolveAtlas(texels);

        while (atlasSize == EngineSetting.INDEX_NOT_FOUND && texels > 1) {
            texels /= EngineSetting.HALVES_PER_WHOLE;
            atlasSize = resolveAtlas(texels);
        }

        if (atlasSize == EngineSetting.INDEX_NOT_FOUND) {
            this.refusal = ItemEditorSetting.ITEM_EDITOR_MESSAGE_BAKE_TOO_LARGE;
            return null;
        }

        if (!bakeMaps(subVoxelModelStruct, textureName, texels, atlasSize))
            return null;

        return buildMesh(subVoxelModelStruct, textureName, texels, atlasSize);
    }

    // Atlas \\

    private int resolveAtlas(int texels) {

        int[] sizes = ItemEditorSetting.ITEM_BAKE_ATLAS_SIZES;

        for (int i = 0; i < sizes.length; i++)
            if (pack(sizes[i], texels))
                return sizes[i];

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private boolean pack(int atlasSize, int texels) {

        int[] order = new int[subVoxelQuadListStruct.size()];

        for (int i = 0; i < order.length; i++)
            order[i] = i;

        IntArrays.quickSort(order, (a, b) -> Integer.compare(
                toIslandHeight(b, texels), toIslandHeight(a, texels)));

        islandX.size(subVoxelQuadListStruct.size());
        islandY.size(subVoxelQuadListStruct.size());

        int x = 0;
        int y = 0;
        int shelf = 0;

        for (int i = 0; i < order.length; i++) {

            int quad = order[i];
            int width = toIslandWidth(quad, texels);
            int height = toIslandHeight(quad, texels);

            if (x + width > atlasSize) {
                y += shelf;
                x = 0;
                shelf = 0;
            }

            if (x + width > atlasSize || y + height > atlasSize)
                return false;

            islandX.set(quad, x);
            islandY.set(quad, y);
            x += width;
            shelf = Math.max(shelf, height);
        }

        return true;
    }

    private int toIslandWidth(int quad, int texels) {
        return subVoxelQuadListStruct.getWidth(quad) * texels
                + EngineSetting.RANGE_ENDS * ItemEditorSetting.ITEM_BAKE_PADDING;
    }

    private int toIslandHeight(int quad, int texels) {
        return subVoxelQuadListStruct.getHeight(quad) * texels
                + EngineSetting.RANGE_ENDS * ItemEditorSetting.ITEM_BAKE_PADDING;
    }

    // Maps \\

    private boolean bakeMaps(SubVoxelModelStruct subVoxelModelStruct, String textureName, int texels, int atlasSize) {

        AliasLibraryStruct aliasLibraryStruct = textureManager.getAliasLibrary();
        ObjectArrayList<AliasStruct> aliases = new ObjectArrayList<>();
        ObjectArrayList<String> suffixes = new ObjectArrayList<>();
        BufferedImage[][] partImages =
                new BufferedImage[subVoxelModelStruct.getPartCount()][aliasLibraryStruct.getAliasCount()];

        readMaterials(subVoxelModelStruct, aliasLibraryStruct, partImages, aliases, suffixes);

        BufferedImage[] images = new BufferedImage[aliases.size()];
        AliasStruct[] bakedAliases = new AliasStruct[aliases.size()];
        int[] pixels = new int[atlasSize * atlasSize];

        clearSources(textureName);

        for (int a = 0; a < aliases.size(); a++) {

            AliasStruct aliasStruct = aliases.get(a);
            int aliasIndex = findAliasIndex(aliasLibraryStruct, aliasStruct);

            Arrays.fill(pixels, aliasStruct.getAliasColor().getRGB());

            for (int quad = 0; quad < subVoxelQuadListStruct.size(); quad++)
                paintIsland(
                        quad, partImages[subVoxelQuadListStruct.getPart(quad)][aliasIndex], texels, atlasSize, pixels);

            images[a] = new BufferedImage(atlasSize, atlasSize, BufferedImage.TYPE_INT_ARGB);
            images[a].setRGB(0, 0, atlasSize, atlasSize, pixels, 0, atlasSize);
            bakedAliases[a] = aliasStruct;

            if (!writeSource(textureName, suffixes.get(a), images[a]))
                return false;
        }

        TextureSourceStruct textureSourceStruct =
                TextureBakeUtility.collectTileSource(textureRoot, textureName, aliasLibraryStruct);
        TextureBakeStruct textureBakeStruct = TextureBakeUtility.bakeImages(
                textureName,
                images,
                bakedAliases,
                aliasLibraryStruct,
                TextureBakeUtility.computeChecksum(textureSourceStruct),
                textureCompressionScratchStruct);

        TextureBakeUtility.writeBake(bakeRoot, textureBakeStruct);
        textureManager.applyTileBake(textureBakeStruct);

        return true;
    }

    private void readMaterials(
            SubVoxelModelStruct subVoxelModelStruct,
            AliasLibraryStruct aliasLibraryStruct,
            BufferedImage[][] partImages,
            ObjectArrayList<AliasStruct> aliases,
            ObjectArrayList<String> suffixes) {

        String[] aliasSuffixes = new String[aliasLibraryStruct.getAliasCount()];

        for (int part = 0; part < subVoxelModelStruct.getPartCount(); part++) {

            TextureSourceStruct textureSourceStruct = TextureBakeUtility.collectTileSource(
                    textureRoot, subVoxelModelStruct.getPart(part).getTextureName(), aliasLibraryStruct);

            for (int i = 0; i < textureSourceStruct.getSourceCount(); i++) {

                int aliasIndex = findAliasIndex(aliasLibraryStruct, textureSourceStruct.getAlias(i));

                partImages[part][aliasIndex] = TextureBakeUtility.readImage(textureSourceStruct.getFile(i));

                if (aliasSuffixes[aliasIndex] == null)
                    aliasSuffixes[aliasIndex] = resolveSuffix(
                            aliasLibraryStruct, textureSourceStruct.getAlias(i),
                            textureSourceStruct.getFile(i));
            }
        }

        for (int i = 0; i < aliasSuffixes.length; i++)
            if (aliasSuffixes[i] != null) {
                aliases.add(aliasLibraryStruct.getAlias(i));
                suffixes.add(aliasSuffixes[i]);
            }
    }

    private static String resolveSuffix(
            AliasLibraryStruct aliasLibraryStruct,
            AliasStruct aliasStruct,
            File sourceFile) {

        String[] paintSuffixes = CharacterEditorSetting.CHARACTER_PAINT_MAP_SUFFIXES;

        for (int i = 0; i < paintSuffixes.length; i++)
            if (aliasLibraryStruct.findAlias(paintSuffixes[i]) == aliasStruct)
                return paintSuffixes[i];

        String[] parts = FileUtility.splitFileNameByUnderscore(FileUtility.getFileName(sourceFile));

        return parts[parts.length - 1];
    }

    private static int findAliasIndex(AliasLibraryStruct aliasLibraryStruct, AliasStruct aliasStruct) {

        for (int i = 0; i < aliasLibraryStruct.getAliasCount(); i++)
            if (aliasLibraryStruct.getAlias(i) == aliasStruct)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private void paintIsland(int quad, BufferedImage material, int texels, int atlasSize, int[] pixels) {

        if (material == null)
            return;

        int face = subVoxelQuadListStruct.getFace(quad);
        int padding = ItemEditorSetting.ITEM_BAKE_PADDING;
        int width = subVoxelQuadListStruct.getWidth(quad) * texels;
        int height = subVoxelQuadListStruct.getHeight(quad) * texels;
        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        resolveCornerCells(quad);

        float minU = Float.MAX_VALUE;
        float minV = Float.MAX_VALUE;

        for (int corner = 0; corner < RenderSetting.QUAD_VERTEX_COUNT; corner++) {
            minU = Math.min(minU, toFaceU(face, corner));
            minV = Math.min(minV, toFaceV(face, corner));
        }

        for (int ty = 0; ty < height + EngineSetting.RANGE_ENDS * padding; ty++) {
            for (int tx = 0; tx < width + EngineSetting.RANGE_ENDS * padding; tx++) {

                float u =
                        minU
                                + (
                                        Math.max(0, Math.min(width - 1, tx - padding))
                                                + EngineSetting.CELL_CENTER_OFFSET) / texels;
                float v =
                        minV
                                + (
                                        Math.max(0, Math.min(height - 1, ty - padding))
                                                + EngineSetting.CELL_CENTER_OFFSET) / texels;
                int column = islandX.getInt(quad) + tx;
                int row = atlasSize - 1 - (islandY.getInt(quad) + ty);

                pixels[row * atlasSize + column] = sample(material, toRepeat(u / resolution), toRepeat(v / resolution));
            }
        }
    }

    private static int sample(BufferedImage material, float u, float v) {

        int x = Math.min(material.getWidth() - 1, (int) (u * material.getWidth()));
        int y = Math.min(material.getHeight() - 1, (int) ((1f - v) * material.getHeight()));

        return material.getRGB(x, y);
    }

    private static float toRepeat(float blocks) {
        return blocks - (float) Math.floor(blocks);
    }

    // Images \\

    private void clearSources(String textureName) {

        String instanceName = textureName.substring(
                textureName.lastIndexOf(ShaderSetting.TEXTURE_TILE_NAME_SEPARATOR) + 1);
        File packFolder = new File(textureRoot, ItemEditorSetting.ITEM_BAKE_PACK);
        ObjectArrayList<File> files = FileUtility.collectFilesShallow(
                packFolder, EngineSetting.TEXTURE_FILE_EXTENSIONS);

        for (int i = 0; i < files.size(); i++)
            if (FileUtility.splitFileNameByUnderscore(FileUtility.getFileName(files.get(i)))[0].equals(instanceName)
                    && !files.get(i).delete())
                errorLog("Could not remove the old baked item image: " + files.get(i).getAbsolutePath());
    }

    private boolean writeSource(String textureName, String suffix, BufferedImage image) {

        String instanceName = textureName.substring(
                textureName.lastIndexOf(ShaderSetting.TEXTURE_TILE_NAME_SEPARATOR) + 1);
        File packFolder = new File(textureRoot, ItemEditorSetting.ITEM_BAKE_PACK);
        File file = new File(packFolder, instanceName + CharacterEditorSetting.CHARACTER_PAINT_SUFFIX_SEPARATOR + suffix
                + CharacterEditorSetting.CHARACTER_PAINT_EXTENSION_SEPARATOR + ImageSetting.IMAGE_FORMAT);
        Pixmap pixmap = PixmapUtility.fromBufferedImage(image, false);

        packFolder.mkdirs();

        boolean written = imageManager.writeImage(file, pixmap);

        pixmap.dispose();

        if (!written)
            this.refusal = ItemEditorSetting.ITEM_EDITOR_MESSAGE_NOT_WRITTEN + file.getPath();

        return written;
    }

    // Mesh \\

    private RiggedMeshStruct buildMesh(
            SubVoxelModelStruct subVoxelModelStruct,
            String textureName,
            int texels,
            int atlasSize) {

        RigHandle rigHandle = rigManager.getRigHandleFromRigName(ItemEditorSetting.ITEM_BAKE_RIG);
        RiggedMeshStruct riggedMeshStruct = new RiggedMeshStruct(rigHandle);
        int rootBone = rigHandle.getBoneIndex(ItemEditorSetting.ITEM_BAKE_ROOT_BONE);
        int texture = riggedMeshStruct.resolveTexture(textureName);
        int[] vertices = new int[RenderSetting.QUAD_VERTEX_COUNT];

        position2Vertex.clear();

        for (int quad = 0; quad < subVoxelQuadListStruct.size(); quad++) {

            resolveCornerCells(quad);

            for (int corner = 0; corner < vertices.length; corner++)
                vertices[corner] = resolveVertex(riggedMeshStruct, corner, rootBone);

            addFace(riggedMeshStruct, quad, vertices, texture, false, texels, atlasSize);

            if (isWall(subVoxelModelStruct, quad))
                addFace(riggedMeshStruct, quad, vertices, texture, true, texels, atlasSize);
        }

        return riggedMeshStruct;
    }

    private void addFace(
            RiggedMeshStruct riggedMeshStruct,
            int quad,
            int[] vertices,
            int texture,
            boolean back,
            int texels,
            int atlasSize) {

        int face = subVoxelQuadListStruct.getFace(quad);
        int padding = ItemEditorSetting.ITEM_BAKE_PADDING;
        float minU = Float.MAX_VALUE;
        float minV = Float.MAX_VALUE;

        for (int corner = 0; corner < RenderSetting.QUAD_VERTEX_COUNT; corner++) {
            minU = Math.min(minU, toFaceU(face, corner));
            minV = Math.min(minV, toFaceV(face, corner));
        }

        int[] order = back ? ItemEditorSetting.ITEM_BAKE_BACK_CORNERS : ItemEditorSetting.ITEM_BAKE_FRONT_CORNERS;
        int faceIndex = riggedMeshStruct.addFace(
                vertices[order[GeometrySetting.QUAD_CORNER_FIRST]],
                vertices[order[GeometrySetting.QUAD_CORNER_SECOND]],
                vertices[order[GeometrySetting.QUAD_CORNER_THIRD]],
                vertices[order[GeometrySetting.QUAD_CORNER_FOURTH]], texture);

        for (int corner = 0; corner < order.length; corner++) {

            float u = (islandX.getInt(quad) + padding + (toFaceU(face, order[corner]) - minU) * texels) / atlasSize;
            float v = (islandY.getInt(quad) + padding + (toFaceV(face, order[corner]) - minV) * texels) / atlasSize;

            riggedMeshStruct.setFaceUV(faceIndex, corner, u, v);
            riggedMeshStruct.setSeam(vertices[order[corner]], vertices[order[(corner + 1) % order.length]], true);
        }
    }

    private int resolveVertex(RiggedMeshStruct riggedMeshStruct, int corner, int rootBone) {

        int offset = corner * EngineSetting.AXIS_COUNT;
        long key = toPositionKey(cornerCells[offset + EngineSetting.AXIS_X],
                    cornerCells[offset + EngineSetting.AXIS_Y], cornerCells[offset + EngineSetting.AXIS_Z]);
        int vertex = position2Vertex.get(key);

        if (vertex != EngineSetting.INDEX_NOT_FOUND)
            return vertex;

        vertex = riggedMeshStruct.addVertex(
                corners[offset + EngineSetting.AXIS_X], corners[offset + EngineSetting.AXIS_Y],
                corners[offset + EngineSetting.AXIS_Z]);
        riggedMeshStruct.addInfluence(vertex, rootBone, 1f);
        position2Vertex.put(key, vertex);

        return vertex;
    }

    private boolean isWall(SubVoxelModelStruct subVoxelModelStruct, int quad) {

        int axis = subVoxelManager.getFaceAxis(subVoxelQuadListStruct.getFace(quad));
        int uAxis = (axis + EngineSetting.AXIS_U_OFFSET) % EngineSetting.AXIS_COUNT;
        int vAxis = (axis + EngineSetting.AXIS_V_OFFSET) % EngineSetting.AXIS_COUNT;

        wallCell[axis] = subVoxelQuadListStruct.getPlane(quad);
        wallCell[uAxis] = subVoxelQuadListStruct.getU(quad);
        wallCell[vAxis] = subVoxelQuadListStruct.getV(quad);

        return subVoxelModelStruct.isWallInside(
                axis, wallCell[EngineSetting.AXIS_X], wallCell[EngineSetting.AXIS_Y], wallCell[EngineSetting.AXIS_Z])
                && subVoxelModelStruct.hasWall(
                        axis, wallCell[EngineSetting.AXIS_X], wallCell[EngineSetting.AXIS_Y],
                        wallCell[EngineSetting.AXIS_Z]);
    }

    // Corners \\

    private void resolveCornerCells(int quad) {

        subVoxelManager.resolveQuadCorners(subVoxelQuadListStruct, quad, corners);

        for (int i = 0; i < corners.length; i++)
            cornerCells[i] = Math.round(corners[i] * EngineSetting.SUB_VOXEL_RESOLUTION);
    }

    private float toFaceU(int face, int corner) {
        return ItemEditorSetting.ITEM_BAKE_FACE_U_SIGN[face]
                * cornerCells[corner * EngineSetting.AXIS_COUNT + ItemEditorSetting.ITEM_BAKE_FACE_U_AXIS[face]];
    }

    private float toFaceV(int face, int corner) {
        return ItemEditorSetting.ITEM_BAKE_FACE_V_SIGN[face]
                * cornerCells[corner * EngineSetting.AXIS_COUNT + ItemEditorSetting.ITEM_BAKE_FACE_V_AXIS[face]];
    }

    private static long toPositionKey(int x, int y, int z) {
        return ((long) x << ItemEditorSetting.ITEM_BAKE_KEY_SHIFT_X)
                | ((long) y << ItemEditorSetting.ITEM_BAKE_KEY_SHIFT_Y)
                | z;
    }

    // Accessible \\

    String getRefusal() {
        return refusal;
    }
}

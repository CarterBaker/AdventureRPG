package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;

import application.bootstrap.brushpipeline.brush.BrushHandle;
import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.brushpipeline.util.BrushUtility;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.imagepipeline.ImageSetting;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.imagepipeline.util.ImageColorUtility;
import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.texture.TextureBakeStruct;
import application.bootstrap.shaderpipeline.texture.TextureHandle;
import application.bootstrap.shaderpipeline.texture.TextureSourceStruct;
import application.bootstrap.shaderpipeline.texturemanager.AliasLibraryStruct;
import application.bootstrap.shaderpipeline.texturemanager.AliasStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureBakeUtility;
import application.bootstrap.shaderpipeline.texturemanager.TextureCompressionScratchStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterPaintCanvasInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterPaintStampStruct;
import editor.bootstrap.materialspipeline.materialsmanager.MaterialsManager;
import editor.bootstrap.toolpipeline.util.EditorTool;
import engine.assets.image.Pixmap;
import engine.assets.image.PixmapUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;

class CharacterPaintBranch extends BranchPackage {

    /*
     * Paints a character's texture maps in Paint mode by projection, the way
     * texture painting tools do: every texel of every face the viewport
     * sees under the brush is found through the face's corner UVs, placed
     * on the window through the same corners, and painted by how much of the
     * brush tip covers it there, so a stroke follows the screen across UV
     * seams and a texel within the bleed of an island's edge is painted
     * with it. Each map of a texture opens as a canvas on its first stroke
     * — the image beside the texture, or its alias's default where none is
     * there — layered in image documents, so every stroke, fill and erase
     * is one undo step of the layer it touched, and each change is laid
     * flat and the texture baked again from its images and canvases into
     * the tile pools, as often as a stroke allows and whenever one ends. Brush paints the colour, Material lays
     * every map of the material chosen in the Materials tab at once, each
     * texel taking the material's own at its UV, as a texturing tool paints
     * a material's channels, Erase wears the base
     * back to the map's default and a layer back to nothing, Smooth blurs,
     * Fill covers the island of faces clicked and Pick takes the colour
     * under the pointer. A stroke is one undo step however many maps and
     * textures it reached. Saving writes each changed map flat into its image
     * and bakes its texture's streamed files again; reverting puts the tile
     * back as its images hold it. Layers above the
     * base last the session and are laid into the image when it is saved.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private TextureManager textureManager;
    private ImageManager imageManager;
    private BrushManager brushManager;
    private MaterialsManager materialsManager;

    // Paint
    private int mapIndex;
    private float[] color;
    private float hue;

    // Canvases
    private Object2ObjectOpenHashMap<String, CharacterPaintCanvasInstance[]> textureName2Canvases;
    private ObjectArrayList<CharacterPaintCanvasInstance> strokeCanvases;
    private boolean stroking;
    private boolean laysMaterial;

    // History
    private ObjectArrayList<ObjectArrayList<ImageDocumentInstance>> undoSteps;
    private ObjectArrayList<ObjectArrayList<ImageDocumentInstance>> redoSteps;

    // Scratch
    private IntArrayList textureScratch;
    private IntArrayList islandFaces;
    private BooleanArrayList islandSeen;
    private IntArrayList vertexStarts;
    private IntArrayList vertexFaces;
    private IntArrayList vertexFill;
    private int[] channelSums;

    // Preview
    private ObjectLinkedOpenHashSet<String> pendingPreviews;
    private TextureCompressionScratchStruct textureCompressionScratchStruct;
    private File textureRoot;
    private File bakeRoot;
    private long lastPreviewNanos;
    private Object2ObjectOpenHashMap<File, BufferedImage> sourceFile2SourceImage;
    private ObjectArrayList<BufferedImage> bakeImages;
    private ObjectArrayList<AliasStruct> bakeAliases;

    // Internal \\

    @Override
    protected void create() {

        // Paint
        this.color = CharacterEditorSetting.CHARACTER_PAINT_COLOR_DEFAULT.clone();

        // Canvases
        this.textureName2Canvases = new Object2ObjectOpenHashMap<>();
        this.strokeCanvases = new ObjectArrayList<>();

        // History
        this.undoSteps = new ObjectArrayList<>();
        this.redoSteps = new ObjectArrayList<>();

        // Scratch
        this.textureScratch = new IntArrayList();
        this.islandFaces = new IntArrayList();
        this.islandSeen = new BooleanArrayList();
        this.vertexStarts = new IntArrayList();
        this.vertexFaces = new IntArrayList();
        this.vertexFill = new IntArrayList();
        this.channelSums = new int[EngineSetting.COLOR_CHANNEL_COUNT];

        // Preview
        this.pendingPreviews = new ObjectLinkedOpenHashSet<>();
        this.textureCompressionScratchStruct = new TextureCompressionScratchStruct();
        this.textureRoot = new File(EngineSetting.BLOCK_TEXTURE_PATH);
        this.bakeRoot = new File(ShaderSetting.BAKED_TEXTURE_PATH);
        this.sourceFile2SourceImage = new Object2ObjectOpenHashMap<>();
        this.bakeImages = new ObjectArrayList<>();
        this.bakeAliases = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.textureManager = get(TextureManager.class);
        this.imageManager = get(ImageManager.class);
        this.brushManager = get(BrushManager.class);
        this.materialsManager = get(MaterialsManager.class);
    }

    // Update \\

    @Override
    protected void update() {
        flushPreviews(false);
    }

    // Canvases \\

    private CharacterPaintCanvasInstance resolveCanvas(String textureName) {
        return resolveCanvas(textureName, mapIndex);
    }

    CharacterPaintCanvasInstance resolveCanvas(String textureName, int map) {

        CharacterPaintCanvasInstance[] canvases = textureName2Canvases.get(textureName);

        if (canvases == null) {
            canvases = new CharacterPaintCanvasInstance[CharacterEditorSetting.CHARACTER_PAINT_MAP_LABELS.length];
            textureName2Canvases.put(textureName, canvases);
        }

        if (canvases[map] == null)
            canvases[map] = openCanvas(textureName, map);

        return canvases[map];
    }

    CharacterPaintCanvasInstance resolveActiveCanvas(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        if (characterMeshDocumentInstance == null || characterMeshDocumentInstance.getMesh().getTextureCount() == 0)
            return null;

        return resolveCanvas(characterMeshDocumentInstance.getMesh().getTextureName(0));
    }

    private CharacterPaintCanvasInstance openCanvas(String textureName, int map) {

        TextureHandle textureHandle = textureManager.getTextureHandleFromTextureName(textureName);
        AliasStruct aliasStruct =
                textureManager.getAliasLibrary().findAlias(CharacterEditorSetting.CHARACTER_PAINT_MAP_ALIASES[map]);
        File file = new File(
                new File(EngineSetting.BLOCK_TEXTURE_PATH, textureHandle.getArrayName()),
                textureName.substring(
                        textureName.lastIndexOf(CharacterEditorSetting.CHARACTER_PAINT_IMAGE_SEPARATOR) + 1)
                        + CharacterEditorSetting.CHARACTER_PAINT_SUFFIX_SEPARATOR
                        + CharacterEditorSetting.CHARACTER_PAINT_MAP_SUFFIXES[map]
                        + CharacterEditorSetting.CHARACTER_PAINT_EXTENSION_SEPARATOR + ImageSetting.IMAGE_FORMAT);
        CharacterPaintCanvasInstance characterPaintCanvasInstance = create(CharacterPaintCanvasInstance.class);

        characterPaintCanvasInstance.constructor(
                textureName,
                map,
                file,
                textureHandle.getTileID(),
                aliasStruct,
                textureHandle.getTileWidth(),
                textureHandle.getTileHeight(),
                toRGBA(aliasStruct.getAliasColor()));

        openLayer(
                characterPaintCanvasInstance, loadBase(characterPaintCanvasInstance),
                CharacterEditorSetting.CHARACTER_PAINT_LAYER_BASE);
        PixmapUtility.copyPixels(
                characterPaintCanvasInstance.getLayer(0).getPixmap(), characterPaintCanvasInstance.getComposite());

        return characterPaintCanvasInstance;
    }

    private Pixmap loadBase(CharacterPaintCanvasInstance characterPaintCanvasInstance) {

        File file = characterPaintCanvasInstance.getFile();

        if (file.isFile()) {

            Pixmap image = new Pixmap(file);

            if (image.getWidth() == characterPaintCanvasInstance.getWidth()
                    && image.getHeight() == characterPaintCanvasInstance.getHeight())
                return image;

            image.dispose();
        }

        Pixmap blank = new Pixmap(
                characterPaintCanvasInstance.getWidth(), characterPaintCanvasInstance.getHeight(),
                Pixmap.Format.RGBA8888);

        for (int y = 0; y < characterPaintCanvasInstance.getHeight(); y++)
            for (int x = 0; x < characterPaintCanvasInstance.getWidth(); x++)
                blank.drawPixel(x, y, characterPaintCanvasInstance.getDefaultColor());

        return blank;
    }

    private ImageDocumentInstance openLayer(
            CharacterPaintCanvasInstance characterPaintCanvasInstance,
            Pixmap pixmap,
            String layerName) {

        int canvasMapIndex = characterPaintCanvasInstance.getMapIndex();
        String imageName =
                CharacterEditorSetting.CHARACTER_PAINT_IMAGE_PREFIX + characterPaintCanvasInstance.getTextureName()
                        + CharacterEditorSetting.CHARACTER_PAINT_IMAGE_SEPARATOR
                        + CharacterEditorSetting.CHARACTER_PAINT_MAP_SUFFIXES[canvasMapIndex]
                        + CharacterEditorSetting.CHARACTER_PAINT_IMAGE_SEPARATOR
                        + characterPaintCanvasInstance.getNextLayerNumber();
        ImageDocumentInstance layerImageDocumentInstance =
                imageManager.openImage(imageName, characterPaintCanvasInstance.getFile(), pixmap, false);

        imageManager.addEditListener(imageName, region -> recomposite(
                characterPaintCanvasInstance, region.getMinX(), region.getMinY(), region.getMaxX(), region.getMaxY()));
        characterPaintCanvasInstance.addLayer(layerImageDocumentInstance, layerName, 1f);

        return layerImageDocumentInstance;
    }

    // Composite \\

    private void recomposite(
            CharacterPaintCanvasInstance characterPaintCanvasInstance,
            int minX,
            int minY,
            int maxX,
            int maxY) {

        imageManager.compositeLayers(characterPaintCanvasInstance, minX, minY, maxX, maxY);
        upload(characterPaintCanvasInstance);
    }

    private void upload(CharacterPaintCanvasInstance characterPaintCanvasInstance) {
        pendingPreviews.add(characterPaintCanvasInstance.getTextureName());
    }

    private void flushPreviews(boolean force) {

        long now = System.nanoTime();

        boolean early = now - lastPreviewNanos < CharacterEditorSetting.CHARACTER_PAINT_PREVIEW_NANOS;

        if (pendingPreviews.isEmpty() || (!force && early))
            return;

        for (String textureName : pendingPreviews)
            bakeTexture(textureName, false);

        pendingPreviews.clear();
        lastPreviewNanos = now;
    }

    private void bakeTexture(String textureName, boolean write) {

        AliasLibraryStruct aliasLibraryStruct = textureManager.getAliasLibrary();
        TextureSourceStruct textureSourceStruct =
                TextureBakeUtility.collectTileSource(textureRoot, textureName, aliasLibraryStruct);
        CharacterPaintCanvasInstance[] canvases = textureName2Canvases.get(textureName);

        bakeImages.clear();
        bakeAliases.clear();

        for (int i = 0; i < textureSourceStruct.getSourceCount(); i++) {

            CharacterPaintCanvasInstance characterPaintCanvasInstance =
                    findCanvas(canvases, textureSourceStruct.getAlias(i));

            bakeImages.add(characterPaintCanvasInstance != null
                    ? PixmapUtility.toBufferedImage(characterPaintCanvasInstance.getComposite())
                    : resolveSourceImage(textureSourceStruct.getFile(i)));
            bakeAliases.add(textureSourceStruct.getAlias(i));
        }

        for (int m = 0; canvases != null && m < canvases.length; m++) {
            if (canvases[m] != null && !bakeAliases.contains(canvases[m].getAlias())) {
                bakeImages.add(PixmapUtility.toBufferedImage(canvases[m].getComposite()));
                bakeAliases.add(canvases[m].getAlias());
            }
        }

        TextureBakeStruct textureBakeStruct = TextureBakeUtility.bakeImages(
                textureName,
                bakeImages.toArray(new BufferedImage[bakeImages.size()]),
                bakeAliases.toArray(new AliasStruct[bakeAliases.size()]),
                aliasLibraryStruct,
                write ? TextureBakeUtility.computeChecksum(textureSourceStruct) : 0L,
                textureCompressionScratchStruct);

        if (write)
            TextureBakeUtility.writeBake(bakeRoot, textureBakeStruct);

        textureManager.replaceTileBake(textureManager.getTileIDFromTextureName(textureName), textureBakeStruct);
    }

    private BufferedImage resolveSourceImage(File file) {

        BufferedImage sourceImage = sourceFile2SourceImage.get(file);

        if (sourceImage == null) {
            sourceImage = TextureBakeUtility.readImage(file);
            sourceFile2SourceImage.put(file, sourceImage);
        }

        return sourceImage;
    }

    private CharacterPaintCanvasInstance findCanvas(CharacterPaintCanvasInstance[] canvases, AliasStruct aliasStruct) {

        for (int m = 0; canvases != null && m < canvases.length; m++)
            if (canvases[m] != null && canvases[m].getAlias() == aliasStruct)
                return canvases[m];

        return null;
    }

    // Strokes \\

    void beginStroke() {

        this.stroking = true;
        strokeCanvases.clear();
    }

    void stamp(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterPaintStampStruct characterPaintStampStruct,
            EditorTool tool,
            float strength) {

        if (!stroking || characterPaintStampStruct.isEmpty())
            return;

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        BrushHandle brushHandle = brushManager.getActiveBrush();
        boolean everyMap = resolveLaysMaterial(tool);
        int firstMap = everyMap ? 0 : mapIndex;
        int lastMap = everyMap ? CharacterEditorSetting.CHARACTER_PAINT_MAP_LABELS.length - 1 : mapIndex;

        collectTextures(riggedMeshStruct, characterPaintStampStruct);

        for (int t = 0; t < textureScratch.size(); t++)
            for (int map = firstMap; map <= lastMap; map++)
                stampCanvas(
                        resolveCanvas(riggedMeshStruct.getTextureName(textureScratch.getInt(t)), map),
                        riggedMeshStruct,
                        textureScratch.getInt(t),
                        characterPaintStampStruct,
                        brushHandle,
                        tool,
                        strength);
    }

    private void stampCanvas(
            CharacterPaintCanvasInstance characterPaintCanvasInstance,
            RiggedMeshStruct riggedMeshStruct,
            int texture,
            CharacterPaintStampStruct characterPaintStampStruct,
            BrushHandle brushHandle,
            EditorTool tool,
            float strength) {

        ImageDocumentInstance layerImageDocumentInstance = beginCanvas(characterPaintCanvasInstance);

        for (int i = 0; i < characterPaintStampStruct.getFaceCount(); i++)
            if (riggedMeshStruct.getFaceTexture(characterPaintStampStruct.getFace(i)) == texture)
                paintFace(
                        characterPaintCanvasInstance, layerImageDocumentInstance, riggedMeshStruct,
                        characterPaintStampStruct.getFace(i), characterPaintStampStruct, i, brushHandle, tool,
                        strength);

        imageManager.flushPaint(layerImageDocumentInstance);
    }

    private void collectTextures(
            RiggedMeshStruct riggedMeshStruct,
            CharacterPaintStampStruct characterPaintStampStruct) {

        textureScratch.clear();

        for (int i = 0; i < characterPaintStampStruct.getFaceCount(); i++) {

            int texture = riggedMeshStruct.getFaceTexture(characterPaintStampStruct.getFace(i));

            if (!textureScratch.contains(texture))
                textureScratch.add(texture);
        }
    }

    private ImageDocumentInstance beginCanvas(CharacterPaintCanvasInstance characterPaintCanvasInstance) {

        ImageDocumentInstance layerImageDocumentInstance =
                characterPaintCanvasInstance.getLayer(characterPaintCanvasInstance.getActiveLayer());

        if (!strokeCanvases.contains(characterPaintCanvasInstance)) {
            strokeCanvases.add(characterPaintCanvasInstance);
            imageManager.beginPaint(layerImageDocumentInstance);
        }

        return layerImageDocumentInstance;
    }

    void endStroke() {

        ObjectArrayList<ImageDocumentInstance> step = new ObjectArrayList<>(strokeCanvases.size());

        for (int i = 0; i < strokeCanvases.size(); i++) {

            CharacterPaintCanvasInstance characterPaintCanvasInstance = strokeCanvases.get(i);
            ImageDocumentInstance layerImageDocumentInstance =
                    characterPaintCanvasInstance.getLayer(characterPaintCanvasInstance.getActiveLayer());
            boolean painted = !layerImageDocumentInstance.getStepBeforeColors().isEmpty();

            imageManager.endStroke(layerImageDocumentInstance);

            if (painted)
                step.add(layerImageDocumentInstance);
        }

        if (!step.isEmpty()) {
            undoSteps.add(step);
            redoSteps.clear();
        }

        while (undoSteps.size() > ImageSetting.IMAGE_HISTORY_MAX_STEPS)
            undoSteps.remove(0);

        strokeCanvases.clear();
        this.stroking = false;
        flushPreviews(true);
        characterEditorManager.notifyChanged();
    }

    // Whole Maps \\

    void writeMap(String textureName, int map, int[] pixels) {

        CharacterPaintCanvasInstance characterPaintCanvasInstance = resolveCanvas(textureName, map);
        int width = characterPaintCanvasInstance.getWidth();

        beginStroke();

        ImageDocumentInstance layerImageDocumentInstance = beginCanvas(characterPaintCanvasInstance);

        for (int y = 0; y < characterPaintCanvasInstance.getHeight(); y++)
            for (int x = 0; x < width; x++)
                imageManager.paintPixel(layerImageDocumentInstance, x, y, pixels[y * width + x]);

        imageManager.flushPaint(layerImageDocumentInstance);
        endStroke();
    }

    // Fill \\

    void fill(CharacterMeshDocumentInstance characterMeshDocumentInstance, int faceIndex, float strength) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int texture = riggedMeshStruct.getFaceTexture(faceIndex);
        BrushHandle brushHandle = brushManager.getActiveBrush();

        boolean everyMap = resolveLaysMaterial(EditorTool.FILL);
        int firstMap = everyMap ? 0 : mapIndex;
        int lastMap = everyMap ? CharacterEditorSetting.CHARACTER_PAINT_MAP_LABELS.length - 1 : mapIndex;

        collectIsland(riggedMeshStruct, faceIndex, texture);
        beginStroke();

        for (int map = firstMap; map <= lastMap; map++) {

            CharacterPaintCanvasInstance characterPaintCanvasInstance =
                    resolveCanvas(riggedMeshStruct.getTextureName(texture), map);
            ImageDocumentInstance layerImageDocumentInstance = beginCanvas(characterPaintCanvasInstance);

            for (int i = 0; i < islandFaces.size(); i++)
                paintFace(
                        characterPaintCanvasInstance, layerImageDocumentInstance, riggedMeshStruct,
                        islandFaces.getInt(i), null, 0, brushHandle, EditorTool.BRUSH, strength);

            imageManager.flushPaint(layerImageDocumentInstance);
        }

        endStroke();
    }

    private boolean resolveLaysMaterial(EditorTool tool) {

        this.laysMaterial = (tool == EditorTool.BRUSH || tool == EditorTool.FILL)
                && materialsManager.isPaintingMaterial();

        return laysMaterial;
    }

    private void collectIsland(RiggedMeshStruct riggedMeshStruct, int startFace, int texture) {

        indexVertexFaces(riggedMeshStruct);
        islandFaces.clear();
        islandSeen.clear();
        islandSeen.size(riggedMeshStruct.getFaceCount());
        islandFaces.add(startFace);
        islandSeen.set(startFace, true);

        for (int next = 0; next < islandFaces.size(); next++) {

            int face = islandFaces.getInt(next);

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(face); c++) {

                int vertex = riggedMeshStruct.getFaceVertex(face, c);

                for (int i = vertexStarts.getInt(vertex); i < vertexStarts.getInt(vertex + 1); i++) {

                    int neighbour = vertexFaces.getInt(i);

                    if (islandSeen.getBoolean(neighbour) || riggedMeshStruct.getFaceTexture(neighbour) != texture)
                        continue;

                    islandSeen.set(neighbour, true);
                    islandFaces.add(neighbour);
                }
            }
        }
    }

    private void indexVertexFaces(RiggedMeshStruct riggedMeshStruct) {

        int vertexCount = riggedMeshStruct.getVertexCount();

        vertexStarts.clear();
        vertexStarts.size(vertexCount + 1);
        vertexFill.clear();
        vertexFill.size(vertexCount);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int slot = riggedMeshStruct.getFaceVertex(f, c) + 1;

                vertexStarts.set(slot, vertexStarts.getInt(slot) + 1);
            }

        for (int v = 1; v <= vertexCount; v++)
            vertexStarts.set(v, vertexStarts.getInt(v) + vertexStarts.getInt(v - 1));

        vertexFaces.clear();
        vertexFaces.size(vertexStarts.getInt(vertexCount));

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int vertex = riggedMeshStruct.getFaceVertex(f, c);
                int slot = vertexStarts.getInt(vertex) + vertexFill.getInt(vertex);

                vertexFaces.set(slot, f);
                vertexFill.set(vertex, vertexFill.getInt(vertex) + 1);
            }
    }

    // Pick \\

    void pick(CharacterMeshDocumentInstance characterMeshDocumentInstance, int faceIndex, float u, float v) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        CharacterPaintCanvasInstance characterPaintCanvasInstance =
                resolveCanvas(riggedMeshStruct.getTextureName(riggedMeshStruct.getFaceTexture(faceIndex)));
        int x = Math.clamp(
                (int) Math.floor(u * characterPaintCanvasInstance.getWidth()), 0,
                characterPaintCanvasInstance.getWidth() - 1);
        int y = Math.clamp(
                (int) Math.floor((1f - v) * characterPaintCanvasInstance.getHeight()), 0,
                characterPaintCanvasInstance.getHeight() - 1);
        int picked = characterPaintCanvasInstance.getComposite().getPixel(x, y);

        for (int channel = 0; channel < color.length; channel++)
            color[channel] = ImageColorUtility.toChannel(picked, channel) / EngineSetting.COLOR_CHANNEL_BYTE_MAX;

        characterEditorManager.notifyChanged();
    }

    // Raster \\

    private void paintFace(
            CharacterPaintCanvasInstance characterPaintCanvasInstance,
            ImageDocumentInstance layerImageDocumentInstance,
            RiggedMeshStruct riggedMeshStruct,
            int faceIndex,
            CharacterPaintStampStruct characterPaintStampStruct,
            int stampIndex,
            BrushHandle brushHandle,
            EditorTool tool,
            float strength) {

        paintTriangle(
                characterPaintCanvasInstance, layerImageDocumentInstance, riggedMeshStruct, faceIndex,
                GeometrySetting.QUAD_CORNER_FIRST, GeometrySetting.QUAD_CORNER_SECOND,
                GeometrySetting.QUAD_CORNER_THIRD, characterPaintStampStruct, stampIndex, brushHandle, tool, strength);
        paintTriangle(
                characterPaintCanvasInstance, layerImageDocumentInstance, riggedMeshStruct, faceIndex,
                GeometrySetting.QUAD_CORNER_FIRST, GeometrySetting.QUAD_CORNER_THIRD,
                GeometrySetting.QUAD_CORNER_FOURTH, characterPaintStampStruct, stampIndex, brushHandle, tool, strength);
    }

    private void paintTriangle(
            CharacterPaintCanvasInstance characterPaintCanvasInstance,
            ImageDocumentInstance layerImageDocumentInstance,
            RiggedMeshStruct riggedMeshStruct,
            int faceIndex,
            int a,
            int b,
            int c,
            CharacterPaintStampStruct characterPaintStampStruct,
            int stampIndex,
            BrushHandle brushHandle,
            EditorTool tool,
            float strength) {

        int width = characterPaintCanvasInstance.getWidth();
        int height = characterPaintCanvasInstance.getHeight();
        float ax = riggedMeshStruct.getFaceU(faceIndex, a) * width;
        float ay = (1f - riggedMeshStruct.getFaceV(faceIndex, a)) * height;
        float bx = riggedMeshStruct.getFaceU(faceIndex, b) * width;
        float by = (1f - riggedMeshStruct.getFaceV(faceIndex, b)) * height;
        float cx = riggedMeshStruct.getFaceU(faceIndex, c) * width;
        float cy = (1f - riggedMeshStruct.getFaceV(faceIndex, c)) * height;
        float area = (bx - ax) * (cy - ay) - (cx - ax) * (by - ay);

        if (Math.abs(area) <= CharacterEditorSetting.CHARACTER_PAINT_AREA_EPSILON)
            return;

        float bleed = CharacterEditorSetting.CHARACTER_PAINT_BLEED_PIXELS / Math.abs(area);
        float reachA = -bleed * (float) Math.hypot(cx - bx, cy - by);
        float reachB = -bleed * (float) Math.hypot(ax - cx, ay - cy);
        float reachC = -bleed * (float) Math.hypot(bx - ax, by - ay);
        float margin = CharacterEditorSetting.CHARACTER_PAINT_BLEED_PIXELS;
        int minX = Math.max(0, (int) Math.floor(Math.min(ax, Math.min(bx, cx)) - margin));
        int minY = Math.max(0, (int) Math.floor(Math.min(ay, Math.min(by, cy)) - margin));
        int maxX = Math.min(width - 1, (int) Math.ceil(Math.max(ax, Math.max(bx, cx)) + margin));
        int maxY = Math.min(height - 1, (int) Math.ceil(Math.max(ay, Math.max(by, cy)) + margin));

        for (int py = minY; py <= maxY; py++)
            for (int px = minX; px <= maxX; px++) {

                float x = px + EngineSetting.CELL_CENTER_OFFSET;
                float y = py + EngineSetting.CELL_CENTER_OFFSET;
                float wa = ((bx - x) * (cy - y) - (cx - x) * (by - y)) / area;
                float wb = ((cx - x) * (ay - y) - (ax - x) * (cy - y)) / area;
                float wc = 1f - wa - wb;

                if (wa < reachA || wb < reachB || wc < reachC)
                    continue;

                float coverage =
                        characterPaintStampStruct == null
                                ? 1f
                                : BrushUtility.resolveCoverage(
                                        brushHandle,
                                        wa * characterPaintStampStruct.getCornerX(stampIndex, a)
                                                + wb * characterPaintStampStruct.getCornerX(stampIndex, b)
                                                + wc * characterPaintStampStruct.getCornerX(stampIndex, c)
                                                - characterPaintStampStruct.getCenterX(),
                                        wa * characterPaintStampStruct.getCornerY(stampIndex, a)
                                                + wb * characterPaintStampStruct.getCornerY(stampIndex, b)
                                                + wc * characterPaintStampStruct.getCornerY(stampIndex, c)
                                                - characterPaintStampStruct.getCenterY(),
                                        characterPaintStampStruct.getRadius());

                if (coverage > 0f)
                    paintTexel(
                            characterPaintCanvasInstance, layerImageDocumentInstance, px, py, tool,
                            coverage * strength);
            }
    }

    private void paintTexel(
            CharacterPaintCanvasInstance characterPaintCanvasInstance,
            ImageDocumentInstance layerImageDocumentInstance,
            int x,
            int y,
            EditorTool tool,
            float amount) {

        int before = layerImageDocumentInstance.getPixmap().getPixel(x, y);
        boolean base = characterPaintCanvasInstance.getActiveLayer() == 0;
        int after = switch (tool) {
            case ERASE -> base
                    ? ImageColorUtility.mix(before, characterPaintCanvasInstance.getDefaultColor(), amount, false)
                    : ImageColorUtility.mix(before, before & ~EngineSetting.PACKED_COLOR_CHANNEL_MASK, amount, true);
            case SMOOTH -> ImageColorUtility.mix(before, averageTexel(layerImageDocumentInstance, x, y), amount, !base);
            default -> ImageColorUtility.mix(
                    before,
                    laysMaterial
                            ? materialsManager.sampleMap(
                                    characterPaintCanvasInstance.getMapIndex(),
                                    (x + EngineSetting.CELL_CENTER_OFFSET) / characterPaintCanvasInstance.getWidth(),
                                    1f - (y + EngineSetting.CELL_CENTER_OFFSET)
                                            / characterPaintCanvasInstance.getHeight())
                            : toRGBA(),
                    amount, !base);
        };

        imageManager.paintPixel(layerImageDocumentInstance, x, y, after);
    }

    private int averageTexel(ImageDocumentInstance layerImageDocumentInstance, int x, int y) {

        int[] sums = channelSums;
        int count = 0;

        for (int channel = 0; channel < sums.length; channel++)
            sums[channel] = 0;

        for (int dy = -1; dy <= 1; dy++)
            for (int dx = -1; dx <= 1; dx++) {

                int sample = imageManager.pickColor(layerImageDocumentInstance, x + dx, y + dy);

                for (int channel = 0; channel < sums.length; channel++)
                    sums[channel] += ImageColorUtility.toChannel(sample, channel);

                count++;
            }

        int average = 0;

        for (int channel = 0; channel < sums.length; channel++)
            average |= Math.round(sums[channel] / (float) count) << toShift(channel);

        return average;
    }

    private int toShift(int channel) {
        return (EngineSetting.COLOR_CHANNEL_COUNT - 1 - channel) * Byte.SIZE;
    }

    private int toRGBA() {

        int rgba = EngineSetting.PACKED_COLOR_CHANNEL_MASK;

        for (int channel = 0; channel < color.length; channel++)
            rgba |= Math.round(Math.clamp(color[channel], 0f, 1f) * EngineSetting.COLOR_CHANNEL_BYTE_MAX)
                    << toShift(channel);

        return rgba;
    }

    private int toRGBA(Color source) {
        return source.getRed() << toShift(EngineSetting.RGBA_RED_OFFSET)
                | source.getGreen() << toShift(EngineSetting.RGBA_GREEN_OFFSET)
                | source.getBlue() << toShift(EngineSetting.RGBA_BLUE_OFFSET)
                | source.getAlpha();
    }

    // Layers \\

    void addLayer(CharacterPaintCanvasInstance characterPaintCanvasInstance) {

        if (characterPaintCanvasInstance.getLayerCount() >= CharacterEditorSetting.CHARACTER_PAINT_MAX_LAYERS) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_PAINT_MESSAGE_LAYER_FULL);
            return;
        }

        String layerName =
                CharacterEditorSetting.CHARACTER_PAINT_LAYER_NAME + characterPaintCanvasInstance.getNextLayerNumber();

        openLayer(
                characterPaintCanvasInstance,
                new Pixmap(
                        characterPaintCanvasInstance.getWidth(), characterPaintCanvasInstance.getHeight(),
                        Pixmap.Format.RGBA8888),
                layerName);
        characterPaintCanvasInstance.setActiveLayer(characterPaintCanvasInstance.getLayerCount() - 1);
        characterPaintCanvasInstance.markLayersChanged(true);
        characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_PAINT_MESSAGE_LAYER_ADDED + layerName);
    }

    void removeLayer(CharacterPaintCanvasInstance characterPaintCanvasInstance) {

        int layerIndex = characterPaintCanvasInstance.getActiveLayer();

        if (layerIndex == 0) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_PAINT_MESSAGE_LAYER_BASE);
            return;
        }

        String layerName = characterPaintCanvasInstance.getLayerName(layerIndex);

        closeLayer(characterPaintCanvasInstance.removeLayer(layerIndex));
        characterPaintCanvasInstance.setActiveLayer(layerIndex - 1);
        characterPaintCanvasInstance.markLayersChanged(true);
        recomposite(
                characterPaintCanvasInstance, 0, 0, characterPaintCanvasInstance.getWidth() - 1,
                characterPaintCanvasInstance.getHeight() - 1);
        characterEditorManager.setStatusMessage(
                CharacterEditorSetting.CHARACTER_PAINT_MESSAGE_LAYER_REMOVED + layerName);
    }

    void moveLayer(CharacterPaintCanvasInstance characterPaintCanvasInstance, int direction) {

        int layerIndex = characterPaintCanvasInstance.getActiveLayer();
        int targetIndex = layerIndex + direction;

        if (layerIndex == 0) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_PAINT_MESSAGE_LAYER_BASE);
            return;
        }

        if (targetIndex < 1 || targetIndex >= characterPaintCanvasInstance.getLayerCount()) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_PAINT_MESSAGE_LAYER_END);
            return;
        }

        characterPaintCanvasInstance.moveLayer(layerIndex, targetIndex);
        characterPaintCanvasInstance.markLayersChanged(true);
        recomposite(
                characterPaintCanvasInstance, 0, 0, characterPaintCanvasInstance.getWidth() - 1,
                characterPaintCanvasInstance.getHeight() - 1);
        characterEditorManager.setStatusMessage(
                CharacterEditorSetting.CHARACTER_PAINT_MESSAGE_LAYER_MOVED
                        + characterPaintCanvasInstance.getLayerName(targetIndex));
    }

    void renameLayer(CharacterPaintCanvasInstance characterPaintCanvasInstance, String layerName) {

        if (characterPaintCanvasInstance.getActiveLayer() == 0 || layerName.isBlank())
            return;

        characterPaintCanvasInstance.setLayerName(characterPaintCanvasInstance.getActiveLayer(), layerName.strip());
        characterPaintCanvasInstance.markLayersChanged(true);
        characterEditorManager.notifyChanged();
    }

    void selectLayer(CharacterPaintCanvasInstance characterPaintCanvasInstance, int layerIndex) {

        if (layerIndex < 0 || layerIndex >= characterPaintCanvasInstance.getLayerCount())
            return;

        characterPaintCanvasInstance.setActiveLayer(layerIndex);
        characterEditorManager.notifyChanged();
    }

    void toggleLayerVisible(CharacterPaintCanvasInstance characterPaintCanvasInstance, int layerIndex) {

        if (layerIndex <= 0 || layerIndex >= characterPaintCanvasInstance.getLayerCount())
            return;

        characterPaintCanvasInstance.setLayerVisible(
                layerIndex, !characterPaintCanvasInstance.isLayerVisible(layerIndex));
        characterPaintCanvasInstance.markLayersChanged(true);
        recomposite(
                characterPaintCanvasInstance, 0, 0, characterPaintCanvasInstance.getWidth() - 1,
                characterPaintCanvasInstance.getHeight() - 1);
        characterEditorManager.notifyChanged();
    }

    void setOpacity(CharacterPaintCanvasInstance characterPaintCanvasInstance, float opacity) {

        if (characterPaintCanvasInstance.getActiveLayer() == 0)
            return;

        characterPaintCanvasInstance.setOpacity(
                characterPaintCanvasInstance.getActiveLayer(), Math.clamp(opacity, 0f, 1f));
        characterPaintCanvasInstance.markLayersChanged(true);
        recomposite(
                characterPaintCanvasInstance, 0, 0, characterPaintCanvasInstance.getWidth() - 1,
                characterPaintCanvasInstance.getHeight() - 1);
        characterEditorManager.notifyChanged();
    }

    private void closeLayer(ImageDocumentInstance layerImageDocumentInstance) {

        forgetLayer(undoSteps, layerImageDocumentInstance);
        forgetLayer(redoSteps, layerImageDocumentInstance);

        imageManager.closeImage(layerImageDocumentInstance.getImageName());
    }

    private void forgetLayer(
            ObjectArrayList<ObjectArrayList<ImageDocumentInstance>> steps,
            ImageDocumentInstance layerImageDocumentInstance) {
        for (int i = steps.size() - 1; i >= 0; i--) {

            ObjectArrayList<ImageDocumentInstance> step = steps.get(i);

            step.remove(layerImageDocumentInstance);

            if (step.isEmpty())
                steps.remove(i);
        }
    }

    // History \\

    boolean undo() {
        return stepHistory(undoSteps, redoSteps, true);
    }

    boolean redo() {
        return stepHistory(redoSteps, undoSteps, false);
    }

    private boolean stepHistory(
            ObjectArrayList<ObjectArrayList<ImageDocumentInstance>> from,
            ObjectArrayList<ObjectArrayList<ImageDocumentInstance>> to,
            boolean back) {

        while (!from.isEmpty()) {

            ObjectArrayList<ImageDocumentInstance> step = from.pop();
            boolean stepped = false;

            for (int i = 0; i < step.size(); i++)
                stepped |= back ? imageManager.undo(step.get(i)) : imageManager.redo(step.get(i));

            if (stepped) {
                to.push(step);
                return true;
            }
        }

        return false;
    }

    // Files \\

    boolean isDirty() {

        for (CharacterPaintCanvasInstance[] canvases : textureName2Canvases.values())
            for (CharacterPaintCanvasInstance characterPaintCanvasInstance : canvases)
                if (characterPaintCanvasInstance != null && characterPaintCanvasInstance.isDirty())
                    return true;

        return false;
    }

    boolean save() {

        boolean saved = true;
        ObjectLinkedOpenHashSet<String> savedTextures = new ObjectLinkedOpenHashSet<>();

        for (CharacterPaintCanvasInstance[] canvases : textureName2Canvases.values())
            for (CharacterPaintCanvasInstance characterPaintCanvasInstance : canvases) {

                if (characterPaintCanvasInstance == null || !characterPaintCanvasInstance.isDirty())
                    continue;

                if (!imageManager.writeImage(
                        characterPaintCanvasInstance.getFile(), characterPaintCanvasInstance.getComposite())) {
                    saved = false;
                    continue;
                }

                for (int l = 0; l < characterPaintCanvasInstance.getLayerCount(); l++)
                    characterPaintCanvasInstance.getLayer(l).markSaved();

                characterPaintCanvasInstance.markLayersChanged(false);
                savedTextures.add(characterPaintCanvasInstance.getTextureName());
            }

        sourceFile2SourceImage.clear();

        for (String textureName : savedTextures)
            bakeTexture(textureName, true);

        return saved;
    }

    void revert() {

        for (CharacterPaintCanvasInstance[] canvases : textureName2Canvases.values())
            for (int m = 0; m < canvases.length; m++) {

                CharacterPaintCanvasInstance characterPaintCanvasInstance = canvases[m];

                if (characterPaintCanvasInstance == null || !characterPaintCanvasInstance.isDirty())
                    continue;

                Pixmap base = loadBase(characterPaintCanvasInstance);

                PixmapUtility.copyPixels(base, characterPaintCanvasInstance.getComposite());
                base.dispose();
                upload(characterPaintCanvasInstance);

                for (int l = characterPaintCanvasInstance.getLayerCount() - 1; l >= 0; l--)
                    closeLayer(characterPaintCanvasInstance.getLayer(l));

                canvases[m] = null;
            }

        flushPreviews(true);
        characterEditorManager.notifyChanged();
    }

    // Status \\

    void appendStatus(StringBuilder statusStringBuilder, CharacterPaintCanvasInstance characterPaintCanvasInstance) {

        statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR)
                .append(CharacterEditorSetting.CHARACTER_PAINT_MAP_LABELS[mapIndex]);

        if (characterPaintCanvasInstance != null && characterPaintCanvasInstance.isDirty())
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_DIRTY_MARKER);
    }

    // Values \\

    void setMapIndex(int mapIndex) {

        this.mapIndex = Math.clamp(mapIndex, 0, CharacterEditorSetting.CHARACTER_PAINT_MAP_LABELS.length - 1);
        characterEditorManager.notifyChanged();
    }

    void setColor(int channel, float value) {

        color[channel] = Math.clamp(value, 0f, 1f);
        characterEditorManager.notifyChanged();
    }

    void setColor(float red, float green, float blue, float hue) {

        color[EngineSetting.RGBA_RED_OFFSET] = Math.clamp(red, 0f, 1f);
        color[EngineSetting.RGBA_GREEN_OFFSET] = Math.clamp(green, 0f, 1f);
        color[EngineSetting.RGBA_BLUE_OFFSET] = Math.clamp(blue, 0f, 1f);
        this.hue = hue - (float) Math.floor(hue);
        characterEditorManager.notifyChanged();
    }

    int getMapIndex() {
        return mapIndex;
    }

    float getHue() {
        return hue;
    }

    float getColor(int channel) {
        return color[channel];
    }

    boolean isStroking() {
        return stroking;
    }
}

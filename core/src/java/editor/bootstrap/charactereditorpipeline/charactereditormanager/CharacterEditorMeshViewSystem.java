package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.brushpipeline.brush.BrushHandle;
import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.brushpipeline.util.BrushUtility;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterRegionStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterPoseUtility;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.bytes.ByteArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CharacterEditorMeshViewSystem extends SystemPackage {

    /*
     * Places the character's mesh parts where this tab's viewport shows them
     * while a mesh mode is open: every vertex of every worn part skinned on the
     * CPU by the pose the preview strikes, exactly as the shader skins it, a
     * part on a rig of its own by that rig's follower. From
     * those positions it projects vertices onto the window, finds the active
     * part's vertex nearest the pointer, the ones inside a box or under the
     * brush preset's tip at the strength it has there, and — unless X-Ray is on
     * — leaves out any a worn face hides from the camera. Only the vertices of
     * the tab's region are picked, and a brush reaches each by the share it
     * belongs to the region; a hidden vertex is never reached and its faces
     * hide nothing; a tab whose region's part is not worn edits nothing.
     * Positions are
     * refreshed each frame and again on demand after an edit; their storage
     * only ever grows. Occlusion is answered from the frame's own snapshot:
     * the first test of a frame bins every worn face into the window cells
     * its projection covers, so a vertex is tested only against the faces
     * over its own cell, and each vertex's answer is kept for the rest of
     * the frame, however many brush stamps ask again.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private BrushManager brushManager;
    private CharacterViewPoseSystem characterViewPoseSystem;
    private CharacterEditorModeSystem characterEditorModeSystem;

    // Parts
    private ObjectArrayList<CharacterMeshDocumentInstance> wornDocuments;
    private ObjectArrayList<FloatArrayList> wornPositions;
    private CharacterMeshDocumentInstance characterMeshDocumentInstance;
    private FloatArrayList activePositions;

    // Occlusion
    private boolean occlusionBuilt;
    private ObjectArrayList<FloatArrayList> wornScreens;
    private int cellColumns;
    private int cellRows;
    private IntArrayList cellStarts;
    private IntArrayList cellFill;
    private IntArrayList cellDocuments;
    private IntArrayList cellFaces;
    private IntArrayList unbinnedDocuments;
    private IntArrayList unbinnedFaces;
    private ByteArrayList visibility;
    private int faceMinColumn;
    private int faceMaxColumn;
    private int faceMinRow;
    private int faceMaxRow;

    // Hit
    private float hitDistance;
    private float hitU;
    private float hitV;
    private int castCornerB;
    private int castCornerC;
    private int pickedCorner;

    // Scratch
    private Vector2 screenScratch;
    private Vector2 occlusionScratch;
    private Vector2 edgeScratch;
    private Vector3 rayOrigin;
    private Vector3 rayDirection;

    // Internal \\

    @Override
    protected void create() {

        // Parts
        this.wornDocuments = new ObjectArrayList<>();
        this.wornPositions = new ObjectArrayList<>();

        // Occlusion
        this.wornScreens = new ObjectArrayList<>();
        this.cellStarts = new IntArrayList();
        this.cellFill = new IntArrayList();
        this.cellDocuments = new IntArrayList();
        this.cellFaces = new IntArrayList();
        this.unbinnedDocuments = new IntArrayList();
        this.unbinnedFaces = new IntArrayList();
        this.visibility = new ByteArrayList();

        // Scratch
        this.screenScratch = new Vector2();
        this.occlusionScratch = new Vector2();
        this.edgeScratch = new Vector2();
        this.rayOrigin = new Vector3();
        this.rayDirection = new Vector3();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.brushManager = get(BrushManager.class);
        this.characterViewPoseSystem = get(CharacterViewPoseSystem.class);
        this.characterEditorModeSystem = get(CharacterEditorModeSystem.class);
    }

    // Update \\

    @Override
    protected void update() {
        refresh();
    }

    public void refresh() {

        this.characterMeshDocumentInstance = null;
        this.activePositions = null;
        this.occlusionBuilt = false;
        wornDocuments.clear();
        visibility.clear();

        if (!characterEditorManager.getMode().isMeshMode() || !characterViewPoseSystem.hasSubject())
            return;

        characterEditorManager.collectWornMeshDocuments(wornDocuments);

        boolean regionOpen = characterEditorManager.isRegionOpen(characterEditorModeSystem.getRegion());
        CharacterMeshDocumentInstance activeCharacterMeshDocumentInstance =
                regionOpen ? characterEditorManager.getActiveMeshDocument() : null;

        while (wornPositions.size() < wornDocuments.size())
            wornPositions.add(new FloatArrayList());

        for (int i = 0; i < wornDocuments.size(); i++) {

            skin(wornDocuments.get(i).getMesh(), wornPositions.get(i));

            if (wornDocuments.get(i) == activeCharacterMeshDocumentInstance) {
                this.characterMeshDocumentInstance = activeCharacterMeshDocumentInstance;
                this.activePositions = wornPositions.get(i);
            }
        }

        if (activePositions != null)
            visibility.size(getVertexCount());
    }

    private void skin(RiggedMeshStruct riggedMeshStruct, FloatArrayList positions) {

        Matrix4[] skinningMatrices = characterViewPoseSystem.getSkinningMatrices(riggedMeshStruct.getRigHandle());
        int vertexCount = riggedMeshStruct.getVertexCount();

        positions.clear();
        positions.ensureCapacity(vertexCount * GeometrySetting.RIGGED_MESH_POSITION_FLOATS);

        for (int v = 0; v < vertexCount; v++) {

            float x = riggedMeshStruct.getX(v);
            float y = riggedMeshStruct.getY(v);
            float z = riggedMeshStruct.getZ(v);
            int influenceCount = riggedMeshStruct.getInfluenceCount(v);

            if (influenceCount == 0) {
                positions.add(x);
                positions.add(y);
                positions.add(z);
                continue;
            }

            float sx = 0f;
            float sy = 0f;
            float sz = 0f;

            for (int i = 0; i < influenceCount; i++) {

                Matrix4 matrix4 = skinningMatrices[riggedMeshStruct.getInfluenceBone(v, i)];
                float w = riggedMeshStruct.getInfluenceWeight(v, i);

                sx += (matrix4.getM00() * x + matrix4.getM01() * y + matrix4.getM02() * z + matrix4.getM03()) * w;
                sy += (matrix4.getM10() * x + matrix4.getM11() * y + matrix4.getM12() * z + matrix4.getM13()) * w;
                sz += (matrix4.getM20() * x + matrix4.getM21() * y + matrix4.getM22() * z + matrix4.getM23()) * w;
            }

            positions.add(sx);
            positions.add(sy);
            positions.add(sz);
        }
    }

    public Matrix4[] getSkinningMatrices() {
        return characterViewPoseSystem.getSkinningMatrices(
                characterMeshDocumentInstance != null ? characterMeshDocumentInstance.getMesh().getRigHandle() : null);
    }

    // Screen \\

    public boolean project(float x, float y, float z, Vector2 out) {
        return CharacterPoseUtility.project(context.getWindow(), x, y, z, out);
    }

    public void resolveRay(float pixelX, float pixelY, Vector3 origin, Vector3 direction) {
        CharacterPoseUtility.resolveRay(context.getWindow(), pixelX, pixelY, origin, direction);
    }

    // Picking \\

    public int pickVertex(float pixelX, float pixelY, float radius) {

        if (characterMeshDocumentInstance == null)
            return EngineSetting.INDEX_NOT_FOUND;

        float nearest = radius * radius;
        int found = EngineSetting.INDEX_NOT_FOUND;

        for (int v = 0; v < getVertexCount(); v++) {

            if (!project(getX(v), getY(v), getZ(v), screenScratch))
                continue;

            float dx = screenScratch.x - pixelX;
            float dy = screenScratch.y - pixelY;
            float distance = dx * dx + dy * dy;

            if (distance <= nearest && isInRegion(v) && isVisible(v)) {
                nearest = distance;
                found = v;
            }
        }

        return found;
    }

    public void collectBox(float x0, float y0, float x1, float y1, IntArrayList vertices) {

        vertices.clear();

        if (characterMeshDocumentInstance == null)
            return;

        float minX = Math.min(x0, x1);
        float maxX = Math.max(x0, x1);
        float minY = Math.min(y0, y1);
        float maxY = Math.max(y0, y1);

        for (int v = 0; v < getVertexCount(); v++) {

            if (!project(getX(v), getY(v), getZ(v), screenScratch))
                continue;

            if (screenScratch.x >= minX && screenScratch.x <= maxX && screenScratch.y >= minY
                    && screenScratch.y <= maxY && isInRegion(v) && isVisible(v))
                vertices.add(v);
        }
    }

    public void collectBrush(
            float pixelX,
            float pixelY,
            float radius,
            float strength,
            boolean rounded,
            IntArrayList vertices,
            FloatArrayList strengths) {

        vertices.clear();
        strengths.clear();

        if (characterMeshDocumentInstance == null)
            return;

        BrushHandle brushHandle = brushManager.getActiveBrush();

        for (int v = 0; v < getVertexCount(); v++) {

            if (!project(getX(v), getY(v), getZ(v), screenScratch))
                continue;

            float dx = screenScratch.x - pixelX;
            float dy = screenScratch.y - pixelY;
            float falloff = (rounded
                    ? BrushUtility.resolveRoundedCoverage(brushHandle, dx, dy, radius)
                    : BrushUtility.resolveCoverage(brushHandle, dx, dy, radius)) * resolveRegionShare(v);

            if (falloff > 0f && isReachable(v) && isVisible(v)) {
                vertices.add(v);
                strengths.add(falloff * strength);
            }
        }
    }

    public void collectBall(Vector3 center, float radius, IntArrayList vertices, FloatArrayList strengths) {

        vertices.clear();
        strengths.clear();

        for (int v = 0; v < getVertexCount(); v++) {

            float dx = getX(v) - center.x;
            float dy = getY(v) - center.y;
            float dz = getZ(v) - center.z;
            float reach = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) / radius;

            if (reach >= 1f || characterMeshDocumentInstance.isHidden(v))
                continue;

            float falloff = CurveUtility.smoothstep(1f - reach) * resolveRegionShare(v);

            if (falloff > 0f) {
                vertices.add(v);
                strengths.add(falloff);
            }
        }
    }

    private float resolveRegionShare(int vertexIndex) {
        return characterEditorManager.getRegionShare(
                characterMeshDocumentInstance, characterEditorModeSystem.getRegion(), vertexIndex);
    }

    public int pickFace(float pixelX, float pixelY, Vector2 uvOut) {

        int picked = castFace(pixelX, pixelY);

        if (picked != EngineSetting.INDEX_NOT_FOUND)
            uvOut.set(
                    resolveHitUV(characterMeshDocumentInstance.getMesh(), picked, castCornerB, castCornerC, true),
                    resolveHitUV(characterMeshDocumentInstance.getMesh(), picked, castCornerB, castCornerC, false));

        return picked;
    }

    public int pickSurface(float pixelX, float pixelY, Vector3 pointOut, Vector3 normalOut) {

        int picked = castFace(pixelX, pixelY);

        if (picked == EngineSetting.INDEX_NOT_FOUND)
            return picked;

        pointOut.set(rayDirection).multiply(hitDistance).add(rayOrigin);
        resolveFaceNormal(characterMeshDocumentInstance.getMesh(), picked, normalOut);

        return picked;
    }

    public void toBindSurface(int faceIndex, Vector3 pointOut, Vector3 normalOut) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int a = riggedMeshStruct.getFaceVertex(faceIndex, 0);
        int b = riggedMeshStruct.getFaceVertex(faceIndex, castCornerB);
        int c = riggedMeshStruct.getFaceVertex(faceIndex, castCornerC);

        pointOut.set(
                riggedMeshStruct.getX(a) + (riggedMeshStruct.getX(b) - riggedMeshStruct.getX(a)) * hitU
                + (riggedMeshStruct.getX(c) - riggedMeshStruct.getX(a)) * hitV,
                riggedMeshStruct.getY(a) + (riggedMeshStruct.getY(b) - riggedMeshStruct.getY(a)) * hitU
                + (riggedMeshStruct.getY(c) - riggedMeshStruct.getY(a)) * hitV,
                riggedMeshStruct.getZ(a) + (riggedMeshStruct.getZ(b) - riggedMeshStruct.getZ(a)) * hitU
                + (riggedMeshStruct.getZ(c) - riggedMeshStruct.getZ(a)) * hitV);
        CharacterMeshUtility.resolveFaceNormal(riggedMeshStruct, faceIndex, normalOut);
    }

    public int pickEdge(float pixelX, float pixelY) {

        int picked = castFace(pixelX, pixelY);

        if (picked == EngineSetting.INDEX_NOT_FOUND)
            return picked;

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        float nearest = Float.POSITIVE_INFINITY;

        this.pickedCorner = EngineSetting.INDEX_NOT_FOUND;

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(picked); c++) {

            int a = riggedMeshStruct.getFaceVertex(picked, c);
            int b = riggedMeshStruct.getFaceVertex(picked, riggedMeshStruct.getNextCorner(picked, c));

            if (a == b || !project(getX(a), getY(a), getZ(a), screenScratch)
                    || !project(getX(b), getY(b), getZ(b), edgeScratch))
                continue;

            float distance = resolveSegmentDistance(pixelX, pixelY);

            if (distance < nearest) {
                nearest = distance;
                this.pickedCorner = c;
            }
        }

        return pickedCorner != EngineSetting.INDEX_NOT_FOUND ? picked : EngineSetting.INDEX_NOT_FOUND;
    }

    public void collectEdge(float pixelX, float pixelY, IntArrayList vertices) {

        vertices.clear();

        int face = pickEdge(pixelX, pixelY);

        if (face == EngineSetting.INDEX_NOT_FOUND)
            return;

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        vertices.add(riggedMeshStruct.getFaceVertex(face, pickedCorner));
        vertices.add(riggedMeshStruct.getFaceVertex(face, riggedMeshStruct.getNextCorner(face, pickedCorner)));
    }

    public void collectFace(float pixelX, float pixelY, IntArrayList vertices) {

        vertices.clear();

        int face = castFace(pixelX, pixelY);

        if (face == EngineSetting.INDEX_NOT_FOUND)
            return;

        for (int c = 0; c < characterMeshDocumentInstance.getMesh().getFaceCornerCount(face); c++)
            vertices.add(characterMeshDocumentInstance.getMesh().getFaceVertex(face, c));
    }

    private float resolveSegmentDistance(float pixelX, float pixelY) {

        float dx = edgeScratch.x - screenScratch.x;
        float dy = edgeScratch.y - screenScratch.y;
        float lengthSquared = dx * dx + dy * dy;
        float t = lengthSquared > 0f
                ? Math.max(0f, Math.min(1f, ((pixelX - screenScratch.x) * dx + (pixelY - screenScratch.y) * dy)
                        / lengthSquared))
                : 0f;
        float ox = screenScratch.x + dx * t - pixelX;
        float oy = screenScratch.y + dy * t - pixelY;

        return ox * ox + oy * oy;
    }

    public int getPickedCorner() {
        return pickedCorner;
    }

    private int castFace(float pixelX, float pixelY) {

        if (characterMeshDocumentInstance == null)
            return EngineSetting.INDEX_NOT_FOUND;

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int picked = EngineSetting.INDEX_NOT_FOUND;
        float nearest = Float.POSITIVE_INFINITY;
        float nearestU = 0f;
        float nearestV = 0f;

        resolveRay(pixelX, pixelY, rayOrigin, rayDirection);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            if (!isInRegion(riggedMeshStruct.getFaceVertex(f, GeometrySetting.QUAD_CORNER_FIRST)))
                continue;

            for (int t = 0; t < GeometrySetting.QUAD_TRIANGLE_COUNT; t++) {

                int b = t == 0 ? GeometrySetting.QUAD_CORNER_SECOND : GeometrySetting.QUAD_CORNER_THIRD;
                int c = t == 0 ? GeometrySetting.QUAD_CORNER_THIRD : GeometrySetting.QUAD_CORNER_FOURTH;

                if (!hitsTriangle(
                        activePositions,
                        riggedMeshStruct.getFaceVertex(f, GeometrySetting.QUAD_CORNER_FIRST),
                        riggedMeshStruct.getFaceVertex(f, b),
                        riggedMeshStruct.getFaceVertex(f, c),
                        nearest))
                    continue;

                nearest = hitDistance;
                nearestU = hitU;
                nearestV = hitV;
                picked = f;
                this.castCornerB = b;
                this.castCornerC = c;
            }
        }

        this.hitDistance = nearest;
        this.hitU = nearestU;
        this.hitV = nearestV;

        return picked;
    }

    private void resolveFaceNormal(RiggedMeshStruct riggedMeshStruct, int faceIndex, Vector3 out) {

        float[] p = activePositions.elements();

        out.set(0f, 0f, 0f);

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int a = riggedMeshStruct.getFaceVertex(faceIndex, c) * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;
            int b = riggedMeshStruct.getFaceVertex(faceIndex, riggedMeshStruct.getNextCorner(faceIndex, c))
                    * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;

            out.add(
                    (p[a + EngineSetting.AXIS_Y] - p[b + EngineSetting.AXIS_Y])
                            * (p[a + EngineSetting.AXIS_Z] + p[b + EngineSetting.AXIS_Z]),
                    (p[a + EngineSetting.AXIS_Z] - p[b + EngineSetting.AXIS_Z])
                            * (p[a + EngineSetting.AXIS_X] + p[b + EngineSetting.AXIS_X]),
                    (p[a + EngineSetting.AXIS_X] - p[b + EngineSetting.AXIS_X])
                            * (p[a + EngineSetting.AXIS_Y] + p[b + EngineSetting.AXIS_Y]));
        }

        if (out.length() > CharacterEditorSetting.CHARACTER_VIEW_RAY_EPSILON)
            out.normalize();
    }

    private float resolveHitUV(RiggedMeshStruct riggedMeshStruct, int faceIndex, int b, int c, boolean u) {

        float a0 = u ? riggedMeshStruct.getFaceU(faceIndex, 0) : riggedMeshStruct.getFaceV(faceIndex, 0);
        float b0 = u ? riggedMeshStruct.getFaceU(faceIndex, b) : riggedMeshStruct.getFaceV(faceIndex, b);
        float c0 = u ? riggedMeshStruct.getFaceU(faceIndex, c) : riggedMeshStruct.getFaceV(faceIndex, c);

        return a0 + (b0 - a0) * hitU + (c0 - a0) * hitV;
    }

    public boolean isPointShown(float x, float y, float z) {
        return characterEditorManager.isXray() || !isOccluded(x, y, z);
    }

    // Region \\

    public boolean isInRegion(int vertexIndex) {
        return characterEditorManager.isInRegion(
                characterMeshDocumentInstance, characterEditorModeSystem.getRegion(), vertexIndex)
                && isReachable(vertexIndex);
    }

    private boolean isReachable(int vertexIndex) {
        return !characterMeshDocumentInstance.isHidden(vertexIndex)
                && characterEditorManager.isOnRegionSide(characterMeshDocumentInstance, vertexIndex);
    }

    private boolean isFaceShown(int documentIndex, int faceIndex) {

        CharacterRegionStruct characterRegionStruct = characterEditorModeSystem.getRegion();
        CharacterMeshDocumentInstance documentCharacterMeshDocumentInstance = wornDocuments.get(documentIndex);

        if (documentCharacterMeshDocumentInstance.isFaceHidden(faceIndex))
            return false;

        if (characterRegionStruct.isWhole())
            return true;

        if (documentCharacterMeshDocumentInstance != characterMeshDocumentInstance)
            return characterRegionStruct.holdsFeature();

        RiggedMeshStruct riggedMeshStruct = documentCharacterMeshDocumentInstance.getMesh();

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            if (isInRegion(riggedMeshStruct.getFaceVertex(faceIndex, c)))
                return true;

        return false;
    }

    // Occlusion \\

    private boolean isVisible(int vertexIndex) {

        if (characterEditorManager.isXray())
            return true;

        byte state = visibility.getByte(vertexIndex);

        if (state != CharacterEditorSetting.VISIBILITY_UNKNOWN)
            return state == CharacterEditorSetting.VISIBILITY_SHOWN;

        boolean shown = !isOccluded(getX(vertexIndex), getY(vertexIndex), getZ(vertexIndex));

        visibility.set(vertexIndex, shown
                ? CharacterEditorSetting.VISIBILITY_SHOWN
                : CharacterEditorSetting.VISIBILITY_HIDDEN);

        return shown;
    }

    private boolean isOccluded(float x, float y, float z) {

        context.getWindow().getActiveCamera().getEye(x, y, z, rayOrigin);

        float dx = x - rayOrigin.x;
        float dy = y - rayOrigin.y;
        float dz = z - rayOrigin.z;
        float distance = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (distance <= 0f)
            return false;

        rayDirection.set(dx / distance, dy / distance, dz / distance);

        buildOcclusion();

        float reach = distance - CharacterEditorSetting.OCCLUSION_BIAS;
        int cell = project(x, y, z, occlusionScratch)
                ? toCell(occlusionScratch.x, occlusionScratch.y)
                : EngineSetting.INDEX_NOT_FOUND;

        if (cell == EngineSetting.INDEX_NOT_FOUND)
            return hitsAnyMesh(reach);

        for (int i = cellStarts.getInt(cell); i < cellStarts.getInt(cell + 1); i++)
            if (hitsFace(cellDocuments.getInt(i), cellFaces.getInt(i), reach))
                return true;

        for (int i = 0; i < unbinnedFaces.size(); i++)
            if (hitsFace(unbinnedDocuments.getInt(i), unbinnedFaces.getInt(i), reach))
                return true;

        return false;
    }

    private boolean hitsAnyMesh(float reach) {

        for (int d = 0; d < wornDocuments.size(); d++)
            for (int f = 0; f < wornDocuments.get(d).getMesh().getFaceCount(); f++)
                if (hitsFace(d, f, reach))
                    return true;

        return false;
    }

    private boolean hitsFace(int documentIndex, int faceIndex, float reach) {

        RiggedMeshStruct riggedMeshStruct = wornDocuments.get(documentIndex).getMesh();
        FloatArrayList positions = wornPositions.get(documentIndex);
        int c0 = riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_FIRST);
        int c1 = riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_SECOND);
        int c2 = riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_THIRD);
        int c3 = riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_FOURTH);

        return hitsTriangle(positions, c0, c1, c2, reach) || hitsTriangle(positions, c2, c3, c0, reach);
    }

    private void buildOcclusion() {

        if (occlusionBuilt)
            return;

        this.occlusionBuilt = true;

        int cellPixels = CharacterEditorSetting.OCCLUSION_CELL_PIXELS;

        this.cellColumns = Math.max(1, (context.getWindow().getWidth() + cellPixels - 1) / cellPixels);
        this.cellRows = Math.max(1, (context.getWindow().getHeight() + cellPixels - 1) / cellPixels);

        int cellCount = cellColumns * cellRows;

        fill(cellStarts, cellCount + 1);
        fill(cellFill, cellCount);
        unbinnedDocuments.clear();
        unbinnedFaces.clear();
        projectWorn();

        for (int d = 0; d < wornDocuments.size(); d++) {

            RiggedMeshStruct riggedMeshStruct = wornDocuments.get(d).getMesh();

            for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

                if (!isFaceShown(d, f))
                    continue;

                if (!resolveFaceCells(riggedMeshStruct, wornScreens.get(d), f)) {
                    unbinnedDocuments.add(d);
                    unbinnedFaces.add(f);
                    continue;
                }

                for (int row = faceMinRow; row <= faceMaxRow; row++)
                    for (int column = faceMinColumn; column <= faceMaxColumn; column++) {

                        int slot = row * cellColumns + column + 1;

                        cellStarts.set(slot, cellStarts.getInt(slot) + 1);
                    }
            }
        }

        for (int i = 1; i < cellStarts.size(); i++)
            cellStarts.set(i, cellStarts.getInt(i) + cellStarts.getInt(i - 1));

        fill(cellDocuments, cellStarts.getInt(cellCount));
        fill(cellFaces, cellStarts.getInt(cellCount));

        for (int d = 0; d < wornDocuments.size(); d++) {

            RiggedMeshStruct riggedMeshStruct = wornDocuments.get(d).getMesh();

            for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

                if (!isFaceShown(d, f) || !resolveFaceCells(riggedMeshStruct, wornScreens.get(d), f))
                    continue;

                for (int row = faceMinRow; row <= faceMaxRow; row++)
                    for (int column = faceMinColumn; column <= faceMaxColumn; column++)
                        placeFace(row * cellColumns + column, d, f);
            }
        }
    }

    private void projectWorn() {

        while (wornScreens.size() < wornDocuments.size())
            wornScreens.add(new FloatArrayList());

        for (int d = 0; d < wornDocuments.size(); d++) {

            FloatArrayList positions = wornPositions.get(d);
            FloatArrayList screens = wornScreens.get(d);
            int vertexCount = positions.size() / GeometrySetting.RIGGED_MESH_POSITION_FLOATS;

            screens.clear();
            screens.ensureCapacity(vertexCount * EngineSetting.VECTOR2_COMPONENT_COUNT);

            for (int v = 0; v < vertexCount; v++) {

                int base = v * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;
                boolean shown = project(
                        positions.getFloat(base + EngineSetting.AXIS_X),
                        positions.getFloat(base + EngineSetting.AXIS_Y),
                        positions.getFloat(base + EngineSetting.AXIS_Z),
                        occlusionScratch);

                screens.add(shown ? occlusionScratch.x : Float.NaN);
                screens.add(shown ? occlusionScratch.y : Float.NaN);
            }
        }
    }

    private boolean resolveFaceCells(RiggedMeshStruct riggedMeshStruct, FloatArrayList screens, int faceIndex) {

        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int vertexIndex = riggedMeshStruct.getFaceVertex(faceIndex, c);
            float x = screens.getFloat(vertexIndex * EngineSetting.VECTOR2_COMPONENT_COUNT);
            float y = screens.getFloat(vertexIndex * EngineSetting.VECTOR2_COMPONENT_COUNT + EngineSetting.AXIS_Y);

            if (Float.isNaN(x))
                return false;

            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
        }

        int cellPixels = CharacterEditorSetting.OCCLUSION_CELL_PIXELS;

        this.faceMinColumn = Math.max(0, (int) Math.floor(minX / cellPixels));
        this.faceMinRow = Math.max(0, (int) Math.floor(minY / cellPixels));
        this.faceMaxColumn = Math.min(cellColumns - 1, (int) Math.floor(maxX / cellPixels));
        this.faceMaxRow = Math.min(cellRows - 1, (int) Math.floor(maxY / cellPixels));

        return true;
    }

    private void placeFace(int cell, int documentIndex, int faceIndex) {

        int slot = cellStarts.getInt(cell) + cellFill.getInt(cell);

        cellDocuments.set(slot, documentIndex);
        cellFaces.set(slot, faceIndex);
        cellFill.set(cell, cellFill.getInt(cell) + 1);
    }

    private int toCell(float pixelX, float pixelY) {

        int column = (int) Math.floor(pixelX / CharacterEditorSetting.OCCLUSION_CELL_PIXELS);
        int row = (int) Math.floor(pixelY / CharacterEditorSetting.OCCLUSION_CELL_PIXELS);

        if (column < 0 || row < 0 || column >= cellColumns || row >= cellRows)
            return EngineSetting.INDEX_NOT_FOUND;

        return row * cellColumns + column;
    }

    private void fill(IntArrayList list, int size) {

        list.clear();
        list.size(size);
    }

    private boolean hitsTriangle(FloatArrayList positions, int a, int b, int c, float reach) {

        float[] p = positions.elements();
        int ia = a * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;
        int ib = b * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;
        int ic = c * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;
        float e1x = p[ib + EngineSetting.AXIS_X] - p[ia + EngineSetting.AXIS_X];
        float e1y = p[ib + EngineSetting.AXIS_Y] - p[ia + EngineSetting.AXIS_Y];
        float e1z = p[ib + EngineSetting.AXIS_Z] - p[ia + EngineSetting.AXIS_Z];
        float e2x = p[ic + EngineSetting.AXIS_X] - p[ia + EngineSetting.AXIS_X];
        float e2y = p[ic + EngineSetting.AXIS_Y] - p[ia + EngineSetting.AXIS_Y];
        float e2z = p[ic + EngineSetting.AXIS_Z] - p[ia + EngineSetting.AXIS_Z];
        float px = rayDirection.y * e2z - rayDirection.z * e2y;
        float py = rayDirection.z * e2x - rayDirection.x * e2z;
        float pz = rayDirection.x * e2y - rayDirection.y * e2x;
        float determinant = e1x * px + e1y * py + e1z * pz;

        if (Math.abs(determinant) < CharacterEditorSetting.OCCLUSION_EPSILON)
            return false;

        float inverse = 1f / determinant;
        float tx = rayOrigin.x - p[ia + EngineSetting.AXIS_X];
        float ty = rayOrigin.y - p[ia + EngineSetting.AXIS_Y];
        float tz = rayOrigin.z - p[ia + EngineSetting.AXIS_Z];
        float u = (tx * px + ty * py + tz * pz) * inverse;

        if (u < 0f || u > 1f)
            return false;

        float qx = ty * e1z - tz * e1y;
        float qy = tz * e1x - tx * e1z;
        float qz = tx * e1y - ty * e1x;
        float v = (rayDirection.x * qx + rayDirection.y * qy + rayDirection.z * qz) * inverse;

        if (v < 0f || u + v > 1f)
            return false;

        float t = (e2x * qx + e2y * qy + e2z * qz) * inverse;

        this.hitDistance = t;
        this.hitU = u;
        this.hitV = v;

        return t > CharacterEditorSetting.OCCLUSION_EPSILON && t < reach;
    }

    // Accessible \\

    public boolean hasActiveDocument() {
        return characterMeshDocumentInstance != null;
    }

    public CharacterMeshDocumentInstance getActiveDocument() {
        return characterMeshDocumentInstance;
    }

    public int getVertexCount() {
        return activePositions.size() / GeometrySetting.RIGGED_MESH_POSITION_FLOATS;
    }

    public float getX(int vertexIndex) {
        return activePositions.getFloat(vertexIndex * GeometrySetting.RIGGED_MESH_POSITION_FLOATS);
    }

    public float getY(int vertexIndex) {
        return activePositions.getFloat(
                vertexIndex * GeometrySetting.RIGGED_MESH_POSITION_FLOATS + EngineSetting.AXIS_Y);
    }

    public float getZ(int vertexIndex) {
        return activePositions.getFloat(
                vertexIndex * GeometrySetting.RIGGED_MESH_POSITION_FLOATS + EngineSetting.AXIS_Z);
    }
}

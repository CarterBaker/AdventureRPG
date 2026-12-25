package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.renderpipeline.RenderSetting;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorShape;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorTransform;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

class CharacterSculptBranch extends BranchPackage {

    /*
     * Performs every change to the geometry of a character mesh. A
     * transform holds the selection's start and moves, turns or scales it
     * from there each time it is updated; held on a posed mesh it works on
     * the skinned cage as the view shows it and writes each vertex back to
     * the bind pose through the inverse of its blended skinning matrix (as
     * Maya and Blender edit a skinned mesh on its cage), each vertex as far as it is
     * selected, so a soft brush's selection fades out at its edge, easing
     * unselected vertices within the proportional radius along by their
     * distance, a radius resized while it is held taking its vertices again
     * at once (as Blender's wheel resizes it mid-grab); with mirror on, a vertex whose mirror moves too follows it
     * from the negative side, an unmoved mirror is placed opposite, and a
     * vertex on the centre plane stays on it. Topology edits — extrude,
     * duplicate, delete, make face, merge, subdivide, symmetrize and new
     * parts — each become one undo step, and with mirror on the first three
     * take the selection's mirror along.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterMeshBranch characterMeshBranch;
    private CharacterHistoryBranch characterHistoryBranch;
    private CharacterSelectionBranch characterSelectionBranch;
    private CharacterWeightBranch characterWeightBranch;
    private CharacterReshapeBranch characterReshapeBranch;
    private CharacterTopologyBranch characterTopologyBranch;

    // Transform
    private CharacterMeshDocumentInstance transformCharacterMeshDocumentInstance;
    private int transformSelectedCount;
    private IntArrayList transformVertices;
    private FloatArrayList transformStarts;
    private FloatArrayList transformFactors;
    private IntArrayList transformMirrors;
    private BooleanArrayList transformFollowers;
    private IntArrayList vertex2Slot;
    private Vector3 transformPivot;
    private FloatArrayList transformInverses;
    private Matrix4[] transformSkinning;

    // Proportional
    private FloatArrayList transformOrigins;
    private FloatArrayList vertex2Distance;

    // Scratch
    private Vector3 pointScratch;
    private Vector3 normalScratch;
    private Vector3 minScratch;
    private Vector3 maxScratch;
    private IntArrayList vertexRemap;
    private IntArrayList vertexList;
    private IntArrayList twinList;
    private BooleanArrayList faceFlags;
    private BooleanArrayList vertexFlags;
    private BooleanArrayList selectionScratch;
    private FloatArrayList selectionWeightScratch;
    private BooleanArrayList hiddenScratch;
    private Long2IntOpenHashMap edge2Value;
    private float[] cornerScratch;
    private Matrix4 blendScratch;

    // Internal \\

    @Override
    protected void create() {

        // Transform
        this.transformVertices = new IntArrayList();
        this.transformStarts = new FloatArrayList();
        this.transformFactors = new FloatArrayList();
        this.transformMirrors = new IntArrayList();
        this.transformFollowers = new BooleanArrayList();
        this.vertex2Slot = new IntArrayList();
        this.transformPivot = new Vector3();
        this.transformInverses = new FloatArrayList();

        // Proportional
        this.transformOrigins = new FloatArrayList();
        this.vertex2Distance = new FloatArrayList();

        // Scratch
        this.pointScratch = new Vector3();
        this.normalScratch = new Vector3();
        this.minScratch = new Vector3();
        this.maxScratch = new Vector3();
        this.vertexRemap = new IntArrayList();
        this.vertexList = new IntArrayList();
        this.twinList = new IntArrayList();
        this.faceFlags = new BooleanArrayList();
        this.vertexFlags = new BooleanArrayList();
        this.selectionScratch = new BooleanArrayList();
        this.selectionWeightScratch = new FloatArrayList();
        this.hiddenScratch = new BooleanArrayList();
        this.edge2Value = new Long2IntOpenHashMap();
        this.edge2Value.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.cornerScratch = new float[RenderSetting.QUAD_VERTEX_COUNT * GeometrySetting.RIGGED_MESH_POSITION_FLOATS];
        this.blendScratch = new Matrix4();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterMeshBranch = get(CharacterMeshBranch.class);
        this.characterHistoryBranch = get(CharacterHistoryBranch.class);
        this.characterSelectionBranch = get(CharacterSelectionBranch.class);
        this.characterWeightBranch = get(CharacterWeightBranch.class);
        this.characterReshapeBranch = get(CharacterReshapeBranch.class);
        this.characterTopologyBranch = get(CharacterTopologyBranch.class);
    }

    // Transform \\

    boolean resolveSelectionCenter(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            Matrix4[] skinningMatrices,
            Vector3 center) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        float total = 0f;

        center.set(0f, 0f, 0f);

        for (int i = 0; i < riggedMeshStruct.getVertexCount(); i++) {

            float weight = characterMeshDocumentInstance.getSelectionWeight(i);

            if (weight <= 0f)
                continue;

            resolvePoint(riggedMeshStruct, i, skinningMatrices, pointScratch);
            center.add(pointScratch.x * weight, pointScratch.y * weight, pointScratch.z * weight);
            total += weight;
        }

        if (total <= 0f)
            return false;

        center.divide(total);

        return true;
    }

    boolean beginTransform(CharacterMeshDocumentInstance characterMeshDocumentInstance, Matrix4[] skinningMatrices) {

        if (transformCharacterMeshDocumentInstance != null
                || !characterSelectionBranch.resolveCenter(characterMeshDocumentInstance, transformPivot))
            return false;

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int vertexCount = riggedMeshStruct.getVertexCount();

        this.transformSkinning = skinningMatrices;
        characterHistoryBranch.begin(characterMeshDocumentInstance);
        transformVertices.clear();
        transformStarts.clear();
        transformFactors.clear();
        transformMirrors.clear();
        transformFollowers.clear();
        transformInverses.clear();
        fill(vertex2Slot, vertexCount, EngineSetting.INDEX_NOT_FOUND);

        for (int i = 0; i < vertexCount; i++)
            if (characterMeshDocumentInstance.isSelected(i))
                holdVertex(riggedMeshStruct, i, characterMeshDocumentInstance.getSelectionWeight(i));

        this.transformSelectedCount = transformVertices.size();

        if (skinningMatrices != null)
            resolvePosedPivot();

        if (characterEditorManager.isProportional()) {
            holdOrigins(riggedMeshStruct);
            resolveProportionalDistances(characterMeshDocumentInstance);
            holdProportional(characterMeshDocumentInstance);
        }

        resolveTransformMirrors(characterMeshDocumentInstance);
        this.transformCharacterMeshDocumentInstance = characterMeshDocumentInstance;

        return true;
    }

    boolean beginReshape(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterEditorTransform transform,
            Matrix4[] skinningMatrices) {
        return !isTransforming()
                && resolveSelectionCenter(characterMeshDocumentInstance, skinningMatrices, transformPivot)
                && characterReshapeBranch.begin(characterMeshDocumentInstance, transform);
    }

    private void holdVertex(RiggedMeshStruct riggedMeshStruct, int vertexIndex, float factor) {

        vertex2Slot.set(vertexIndex, transformVertices.size());
        transformVertices.add(vertexIndex);
        transformFactors.add(factor);

        if (transformSkinning == null) {
            transformStarts.add(riggedMeshStruct.getX(vertexIndex));
            transformStarts.add(riggedMeshStruct.getY(vertexIndex));
            transformStarts.add(riggedMeshStruct.getZ(vertexIndex));
            return;
        }

        CharacterMeshUtility.resolveBlend(riggedMeshStruct, vertexIndex, transformSkinning, blendScratch);
        TransformUtility.transformPoint(
                blendScratch, riggedMeshStruct.getX(vertexIndex), riggedMeshStruct.getY(vertexIndex),
                riggedMeshStruct.getZ(vertexIndex), pointScratch);
        transformStarts.add(pointScratch.x);
        transformStarts.add(pointScratch.y);
        transformStarts.add(pointScratch.z);
        blendScratch.inverse();

        for (int i = 0; i < blendScratch.val.length; i++)
            transformInverses.add(blendScratch.val[i]);
    }

    private void resolvePosedPivot() {

        float total = 0f;

        transformPivot.set(0f, 0f, 0f);

        for (int s = 0; s < transformVertices.size(); s++) {

            int base = s * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;
            float weight = transformFactors.getFloat(s);

            transformPivot.add(
                    transformStarts.getFloat(base) * weight,
                    transformStarts.getFloat(base + EngineSetting.AXIS_Y) * weight,
                    transformStarts.getFloat(base + EngineSetting.AXIS_Z) * weight);
            total += weight;
        }

        if (total > 0f)
            transformPivot.divide(total);
    }

    private void resolveStart(RiggedMeshStruct riggedMeshStruct, int vertexIndex, Vector3 out) {
        resolvePoint(riggedMeshStruct, vertexIndex, transformSkinning, out);
    }

    private void resolvePoint(
            RiggedMeshStruct riggedMeshStruct,
            int vertexIndex,
            Matrix4[] skinningMatrices,
            Vector3 out) {

        if (skinningMatrices == null) {
            out.set(
                    riggedMeshStruct.getX(vertexIndex), riggedMeshStruct.getY(vertexIndex),
                    riggedMeshStruct.getZ(vertexIndex));
            return;
        }

        CharacterMeshUtility.resolveBlend(riggedMeshStruct, vertexIndex, skinningMatrices, blendScratch);
        TransformUtility.transformPoint(
                blendScratch, riggedMeshStruct.getX(vertexIndex), riggedMeshStruct.getY(vertexIndex),
                riggedMeshStruct.getZ(vertexIndex), out);
    }

    private void holdOrigins(RiggedMeshStruct riggedMeshStruct) {

        transformOrigins.clear();

        for (int i = 0; i < riggedMeshStruct.getVertexCount(); i++) {
            transformOrigins.add(riggedMeshStruct.getX(i));
            transformOrigins.add(riggedMeshStruct.getY(i));
            transformOrigins.add(riggedMeshStruct.getZ(i));
        }
    }

    private void resolveProportionalDistances(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        vertex2Distance.size(riggedMeshStruct.getVertexCount());

        for (int i = 0; i < riggedMeshStruct.getVertexCount(); i++) {

            if (characterMeshDocumentInstance.isSelected(i))
                continue;

            float nearest = Float.MAX_VALUE;

            resolveStart(riggedMeshStruct, i, normalScratch);

            for (int s = 0; s < transformSelectedCount; s++) {

                int base = s * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;
                float dx = normalScratch.x - transformStarts.getFloat(base);
                float dy = normalScratch.y - transformStarts.getFloat(base + EngineSetting.AXIS_Y);
                float dz = normalScratch.z - transformStarts.getFloat(base + EngineSetting.AXIS_Z);

                nearest = Math.min(nearest, dx * dx + dy * dy + dz * dz);
            }

            vertex2Distance.set(i, (float) Math.sqrt(nearest));
        }
    }

    private void holdProportional(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        float radius = characterEditorManager.getProportionalRadius();

        for (int i = 0; i < riggedMeshStruct.getVertexCount(); i++) {

            if (characterMeshDocumentInstance.isSelected(i))
                continue;

            float factor = CharacterMeshUtility.falloff(vertex2Distance.getFloat(i), radius)
                    * characterEditorManager.getRegionShare(
                            characterMeshDocumentInstance, characterEditorManager.getRegion(), i);

            if (factor > 0f)
                holdVertex(riggedMeshStruct, i, factor);
        }
    }

    void resizeProportional() {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = transformCharacterMeshDocumentInstance;

        if (characterMeshDocumentInstance == null || !characterEditorManager.isProportional())
            return;

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        for (int s = 0; s < transformVertices.size(); s++) {

            int mirror = transformMirrors.getInt(s);

            restoreOrigin(riggedMeshStruct, transformVertices.getInt(s));

            if (mirror != EngineSetting.INDEX_NOT_FOUND)
                restoreOrigin(riggedMeshStruct, mirror);
        }

        for (int s = transformSelectedCount; s < transformVertices.size(); s++)
            vertex2Slot.set(transformVertices.getInt(s), EngineSetting.INDEX_NOT_FOUND);

        transformVertices.size(transformSelectedCount);
        transformFactors.size(transformSelectedCount);
        transformStarts.size(transformSelectedCount * GeometrySetting.RIGGED_MESH_POSITION_FLOATS);

        if (transformSkinning != null)
            transformInverses.size(transformSelectedCount * blendScratch.val.length);

        transformMirrors.clear();
        transformFollowers.clear();
        holdProportional(characterMeshDocumentInstance);
        resolveTransformMirrors(characterMeshDocumentInstance);
    }

    private void restoreOrigin(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {

        int base = vertexIndex * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;

        riggedMeshStruct.setPosition(
                vertexIndex,
                transformOrigins.getFloat(base),
                transformOrigins.getFloat(base + EngineSetting.AXIS_Y),
                transformOrigins.getFloat(base + EngineSetting.AXIS_Z));
    }

    private void resolveTransformMirrors(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        IntArrayList mirrorVertices = characterEditorManager.isMirror()
                ? characterSelectionBranch.resolveMirror(characterMeshDocumentInstance)
                : null;

        for (int s = 0; s < transformVertices.size(); s++) {

            int vertexIndex = transformVertices.getInt(s);
            int mirror = mirrorVertices != null ? mirrorVertices.getInt(vertexIndex) : EngineSetting.INDEX_NOT_FOUND;

            transformMirrors.add(mirror);
            transformFollowers.add(mirror != EngineSetting.INDEX_NOT_FOUND
                    && mirror != vertexIndex
                    && vertex2Slot.getInt(mirror) != EngineSetting.INDEX_NOT_FOUND
                    && riggedMeshStruct.getX(vertexIndex) < 0f);
        }
    }

    void updateTransform(CharacterEditorTransform transform, Vector3 vector, float amount) {

        if (transformCharacterMeshDocumentInstance == null)
            return;

        RiggedMeshStruct riggedMeshStruct = transformCharacterMeshDocumentInstance.getMesh();

        for (int s = 0; s < transformVertices.size(); s++)
            if (!transformFollowers.getBoolean(s))
                placeHeldVertex(riggedMeshStruct, s, transform, vector, amount);

        for (int s = 0; s < transformVertices.size(); s++)
            placeMirror(riggedMeshStruct, s);

        characterMeshBranch.preview(transformCharacterMeshDocumentInstance);
    }

    private void placeHeldVertex(
            RiggedMeshStruct riggedMeshStruct,
            int slot,
            CharacterEditorTransform transform,
            Vector3 vector,
            float amount) {

        int base = slot * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;
        float x = transformStarts.getFloat(base);
        float y = transformStarts.getFloat(base + EngineSetting.AXIS_Y);
        float z = transformStarts.getFloat(base + EngineSetting.AXIS_Z);

        switch (transform) {
            case GRAB -> pointScratch.set(x + vector.x, y + vector.y, z + vector.z);
            case ROTATE -> CharacterMeshUtility.rotate(x, y, z, transformPivot, vector, amount, pointScratch);
            default -> pointScratch.set(
                    transformPivot.x + (x - transformPivot.x) * vector.x,
                    transformPivot.y + (y - transformPivot.y) * vector.y,
                    transformPivot.z + (z - transformPivot.z) * vector.z);
        }

        float factor = transformFactors.getFloat(slot);

        pointScratch.set(
                x + (pointScratch.x - x) * factor,
                y + (pointScratch.y - y) * factor,
                z + (pointScratch.z - z) * factor);

        if (transformSkinning != null)
            toBindPose(slot, pointScratch);

        CharacterMeshUtility.setRoundedPosition(
                riggedMeshStruct, transformVertices.getInt(slot), pointScratch.x, pointScratch.y, pointScratch.z);
    }

    private void toBindPose(int slot, Vector3 point) {

        int base = slot * blendScratch.val.length;

        for (int i = 0; i < blendScratch.val.length; i++)
            blendScratch.val[i] = transformInverses.getFloat(base + i);

        TransformUtility.transformPoint(blendScratch, point.x, point.y, point.z, point);
    }

    private void placeMirror(RiggedMeshStruct riggedMeshStruct, int slot) {

        int vertexIndex = transformVertices.getInt(slot);
        int mirror = transformMirrors.getInt(slot);

        if (mirror == EngineSetting.INDEX_NOT_FOUND)
            return;

        if (mirror == vertexIndex) {
            riggedMeshStruct.setPosition(
                    vertexIndex, 0f, riggedMeshStruct.getY(vertexIndex), riggedMeshStruct.getZ(vertexIndex));
            return;
        }

        if (transformFollowers.getBoolean(slot))
            riggedMeshStruct.setPosition(
                    vertexIndex, -riggedMeshStruct.getX(mirror), riggedMeshStruct.getY(mirror),
                    riggedMeshStruct.getZ(mirror));
        else if (vertex2Slot.getInt(mirror) == EngineSetting.INDEX_NOT_FOUND)
            riggedMeshStruct.setPosition(
                    mirror, -riggedMeshStruct.getX(vertexIndex), riggedMeshStruct.getY(vertexIndex),
                    riggedMeshStruct.getZ(vertexIndex));
    }

    void confirmTransform() {

        if (characterReshapeBranch.isReshaping()) {
            characterReshapeBranch.confirm();
            return;
        }

        CharacterMeshDocumentInstance characterMeshDocumentInstance = transformCharacterMeshDocumentInstance;

        if (characterMeshDocumentInstance == null)
            return;

        this.transformCharacterMeshDocumentInstance = null;
        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    void cancelTransform() {

        if (characterReshapeBranch.isReshaping()) {
            characterReshapeBranch.cancel();
            return;
        }

        CharacterMeshDocumentInstance characterMeshDocumentInstance = transformCharacterMeshDocumentInstance;

        if (characterMeshDocumentInstance == null)
            return;

        this.transformCharacterMeshDocumentInstance = null;
        characterHistoryBranch.cancel(characterMeshDocumentInstance);
        characterMeshBranch.upload(characterMeshDocumentInstance);
        characterEditorManager.notifyChanged();
    }

    boolean isTransforming() {
        return transformCharacterMeshDocumentInstance != null || characterReshapeBranch.isReshaping();
    }

    Vector3 getTransformPivot() {
        return transformPivot;
    }

    // Numeric \\

    void moveSelection(CharacterMeshDocumentInstance characterMeshDocumentInstance, int axis, float value) {

        if (!characterSelectionBranch.resolveCenter(characterMeshDocumentInstance, pointScratch))
            return;

        float delta = value - getAxis(pointScratch, axis);

        normalScratch.set(
                axis == EngineSetting.AXIS_X ? delta : 0f, axis == EngineSetting.AXIS_Y ? delta : 0f,
                axis == EngineSetting.AXIS_Z ? delta : 0f);
        runTransform(characterMeshDocumentInstance, CharacterEditorTransform.GRAB, normalScratch, 0f);
    }

    void resizeSelection(CharacterMeshDocumentInstance characterMeshDocumentInstance, int axis, float size) {

        if (!characterSelectionBranch.resolveBounds(characterMeshDocumentInstance, minScratch, maxScratch))
            return;

        float span = getAxis(maxScratch, axis) - getAxis(minScratch, axis);

        if (span <= CharacterEditorSetting.CHARACTER_MESH_SPAN_EPSILON || size <= 0f) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_FLAT_SELECTION);
            return;
        }

        float factor = size / span;

        normalScratch.set(
                axis == EngineSetting.AXIS_X ? factor : 1f, axis == EngineSetting.AXIS_Y ? factor : 1f,
                axis == EngineSetting.AXIS_Z ? factor : 1f);
        runTransform(characterMeshDocumentInstance, CharacterEditorTransform.SCALE, normalScratch, 0f);
    }

    void rotateSelection(CharacterMeshDocumentInstance characterMeshDocumentInstance, int axis, float degrees) {

        normalScratch.set(
                axis == EngineSetting.AXIS_X ? 1f : 0f, axis == EngineSetting.AXIS_Y ? 1f : 0f,
                axis == EngineSetting.AXIS_Z ? 1f : 0f);
        runTransform(
                characterMeshDocumentInstance, CharacterEditorTransform.ROTATE, normalScratch,
                (float) Math.toRadians(degrees));
    }

    private void runTransform(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterEditorTransform transform,
            Vector3 vector,
            float amount) {

        if (!beginTransform(characterMeshDocumentInstance, null))
            return;

        updateTransform(transform, vector, amount);
        confirmTransform();
    }

    // Extrude \\

    boolean extrude(CharacterMeshDocumentInstance characterMeshDocumentInstance, Vector3 normal) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        if (characterEditorManager.isMirror())
            characterSelectionBranch.extendMirror(characterMeshDocumentInstance);

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        normal.set(0f, 0f, 0f);
        fill(vertexRemap, riggedMeshStruct.getVertexCount(), EngineSetting.INDEX_NOT_FOUND);

        boolean extruded = flagSelectedFaces(characterMeshDocumentInstance) > 0
                ? extrudeFaces(characterMeshDocumentInstance, normal)
                : extrudeEdges(characterMeshDocumentInstance);

        if (!extruded) {
            characterHistoryBranch.cancel(characterMeshDocumentInstance);
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_NOTHING_TO_EXTRUDE);
            return false;
        }

        selectRemapped(characterMeshDocumentInstance);
        removeOrphans(characterMeshDocumentInstance);

        return characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    private boolean extrudeFaces(CharacterMeshDocumentInstance characterMeshDocumentInstance, Vector3 normal) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int faceCount = riggedMeshStruct.getFaceCount();

        edge2Value.clear();

        for (int f = 0; f < faceCount; f++)
            if (faceFlags.getBoolean(f))
                for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                    int a = riggedMeshStruct.getFaceVertex(f, c);
                    int b = riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c));

                    if (a != b)
                        countEdge(toEdgeKey(a, b));

                    if (vertexRemap.getInt(a) == EngineSetting.INDEX_NOT_FOUND)
                        vertexRemap.set(a, riggedMeshStruct.duplicateVertex(a));
                }

        for (int f = 0; f < faceCount; f++)
            if (faceFlags.getBoolean(f)) {

                addFaceNormal(riggedMeshStruct, f, normal);

                for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                    int a = riggedMeshStruct.getFaceVertex(f, c);
                    int b = riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c));

                    if (a != b && edge2Value.get(toEdgeKey(a, b)) == 1)
                        riggedMeshStruct.copyFaceKind(
                                f,
                                riggedMeshStruct.addFace(
                                        a, b, vertexRemap.getInt(b), vertexRemap.getInt(a),
                                        riggedMeshStruct.getFaceTexture(f)));
                }

                for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                    riggedMeshStruct.setFaceVertex(f, c, vertexRemap.getInt(riggedMeshStruct.getFaceVertex(f, c)));
            }

        if (characterEditorManager.isMirror() && touchesCentre(riggedMeshStruct, faceCount))
            normal.x = 0f;

        float length = normal.length();

        if (length > 0f)
            normal.divide(length);

        return true;
    }

    private boolean extrudeEdges(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int faceCount = riggedMeshStruct.getFaceCount();
        boolean extruded = false;

        edge2Value.clear();

        for (int f = 0; f < faceCount; f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int a = riggedMeshStruct.getFaceVertex(f, c);
                int b = riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c));
                long edgeKey = toEdgeKey(a, b);

                if (a == b || !characterMeshDocumentInstance.isSelected(a)
                        || !characterMeshDocumentInstance.isSelected(b) || edge2Value.containsKey(edgeKey))
                    continue;

                edge2Value.put(edgeKey, f);
                remapDuplicate(riggedMeshStruct, a);
                remapDuplicate(riggedMeshStruct, b);
                riggedMeshStruct.copyFaceKind(
                        f,
                        riggedMeshStruct.addFace(
                                a, b, vertexRemap.getInt(b), vertexRemap.getInt(a),
                                riggedMeshStruct.getFaceTexture(f)));
                extruded = true;
            }

        return extruded;
    }

    private long toEdgeKey(int a, int b) {
        return (long) Math.min(a, b) << Integer.SIZE | Math.max(a, b);
    }

    private void countEdge(long edgeKey) {

        int count = edge2Value.get(edgeKey);

        edge2Value.put(edgeKey, count == EngineSetting.INDEX_NOT_FOUND ? 1 : count + 1);
    }

    private boolean touchesCentre(RiggedMeshStruct riggedMeshStruct, int faceCount) {

        for (int f = 0; f < faceCount; f++)
            if (faceFlags.getBoolean(f))
                for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                    if (Math.abs(
                            riggedMeshStruct.getX(
                                    riggedMeshStruct.getFaceVertex(
                                            f, c))) <= CharacterEditorSetting.CHARACTER_MESH_CENTER_TOLERANCE)
                        return true;

        return false;
    }

    private void addFaceNormal(RiggedMeshStruct riggedMeshStruct, int faceIndex, Vector3 normal) {

        if (characterEditorManager.isMirror() && resolveFaceCenterX(riggedMeshStruct, faceIndex) < 0f)
            return;

        resolveFaceNormal(riggedMeshStruct, faceIndex, pointScratch);
        normal.add(pointScratch);
    }

    // Duplicate \\

    boolean duplicate(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        if (characterEditorManager.isMirror())
            characterSelectionBranch.extendMirror(characterMeshDocumentInstance);

        int faceCount = riggedMeshStruct.getFaceCount();

        if (flagSelectedFaces(characterMeshDocumentInstance) == 0) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_NO_FACES);
            return false;
        }

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        fill(vertexRemap, riggedMeshStruct.getVertexCount(), EngineSetting.INDEX_NOT_FOUND);

        for (int f = 0; f < faceCount; f++) {

            if (!faceFlags.getBoolean(f))
                continue;

            int copy = riggedMeshStruct.duplicateFace(f);

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(copy); c++)
                riggedMeshStruct.setFaceVertex(
                        copy, c, remapDuplicate(riggedMeshStruct, riggedMeshStruct.getFaceVertex(f, c)));
        }

        selectRemapped(characterMeshDocumentInstance);

        return characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    private int remapDuplicate(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {

        if (vertexRemap.getInt(vertexIndex) == EngineSetting.INDEX_NOT_FOUND)
            vertexRemap.set(vertexIndex, riggedMeshStruct.duplicateVertex(vertexIndex));

        return vertexRemap.getInt(vertexIndex);
    }

    // Delete \\

    void deleteVertices(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        if (characterSelectionBranch.getSelectedCount(characterMeshDocumentInstance) == 0)
            return;

        if (characterEditorManager.isMirror())
            characterSelectionBranch.extendMirror(characterMeshDocumentInstance);

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        faceFlags.clear();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            faceFlags.add(touchesSelection(characterMeshDocumentInstance, f));

        riggedMeshStruct.removeFaces(faceFlags);
        removeOrphans(characterMeshDocumentInstance);
        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    void deleteFaces(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        if (characterEditorManager.isMirror())
            characterSelectionBranch.extendMirror(characterMeshDocumentInstance);

        if (flagSelectedFaces(characterMeshDocumentInstance) == 0) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_NO_FACES);
            return;
        }

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        removeSelectedFaces(characterMeshDocumentInstance);
        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    void removeSelectedFaces(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        if (flagSelectedFaces(characterMeshDocumentInstance) == 0)
            return;

        characterMeshDocumentInstance.getMesh().removeFaces(faceFlags);
        removeOrphans(characterMeshDocumentInstance);
    }

    // Make Face \\

    void makeFace(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        collectSelected(characterMeshDocumentInstance, vertexList);

        if (vertexList.size() < RenderSetting.QUAD_VERTEX_COUNT - 1
                || vertexList.size() > RenderSetting.QUAD_VERTEX_COUNT) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_FACE_VERTICES);
            return;
        }

        if (!resolvePolygonNormal(riggedMeshStruct, vertexList, normalScratch)) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_FACE_FLAT);
            return;
        }

        characterSelectionBranch.resolveCenter(characterMeshDocumentInstance, pointScratch);
        orderAround(riggedMeshStruct, vertexList, pointScratch, normalScratch);
        characterHistoryBranch.begin(characterMeshDocumentInstance);

        int last = vertexList.getInt(vertexList.size() - 1);

        addNeighbourFace(
                riggedMeshStruct,
                vertexList.getInt(GeometrySetting.QUAD_CORNER_FIRST),
                vertexList.getInt(GeometrySetting.QUAD_CORNER_SECOND),
                vertexList.getInt(GeometrySetting.QUAD_CORNER_THIRD),
                last);

        if (characterEditorManager.isMirror() && collectTwins(characterMeshDocumentInstance, vertexList) == 0)
            addNeighbourFace(
                    riggedMeshStruct,
                    twinList.getInt(0),
                    twinList.getInt(twinList.size() - 1),
                    twinList.getInt(twinList.size() - CharacterEditorSetting.CHARACTER_FACE_SECOND_FROM_END),
                    twinList.getInt(1));

        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    private int collectTwins(CharacterMeshDocumentInstance characterMeshDocumentInstance, IntArrayList vertices) {

        IntArrayList mirrorVertices = characterSelectionBranch.resolveMirror(characterMeshDocumentInstance);
        int shared = 0;

        twinList.clear();

        for (int i = 0; i < vertices.size(); i++) {

            int twin = mirrorVertices.getInt(vertices.getInt(i));

            if (twin == EngineSetting.INDEX_NOT_FOUND)
                return EngineSetting.INDEX_NOT_FOUND;

            if (vertices.contains(twin))
                shared++;

            twinList.add(twin);
        }

        return shared;
    }

    private boolean resolvePolygonNormal(RiggedMeshStruct riggedMeshStruct, IntArrayList vertices, Vector3 normal) {

        int origin = vertices.getInt(0);
        float best = 0f;

        for (int a = 1; a < vertices.size(); a++)
            for (int b = a + 1; b < vertices.size(); b++) {

                int va = vertices.getInt(a);
                int vb = vertices.getInt(b);
                float ax = riggedMeshStruct.getX(va) - riggedMeshStruct.getX(origin);
                float ay = riggedMeshStruct.getY(va) - riggedMeshStruct.getY(origin);
                float az = riggedMeshStruct.getZ(va) - riggedMeshStruct.getZ(origin);
                float bx = riggedMeshStruct.getX(vb) - riggedMeshStruct.getX(origin);
                float by = riggedMeshStruct.getY(vb) - riggedMeshStruct.getY(origin);
                float bz = riggedMeshStruct.getZ(vb) - riggedMeshStruct.getZ(origin);
                float nx = ay * bz - az * by;
                float ny = az * bx - ax * bz;
                float nz = ax * by - ay * bx;
                float length = nx * nx + ny * ny + nz * nz;

                if (length > best) {
                    best = length;
                    normal.set(nx, ny, nz);
                }
            }

        float epsilon = CharacterEditorSetting.CHARACTER_MESH_SPAN_EPSILON;

        if (best <= epsilon * epsilon)
            return false;

        normal.normalize();

        return true;
    }

    private void orderAround(RiggedMeshStruct riggedMeshStruct, IntArrayList vertices, Vector3 center, Vector3 normal) {

        int first = vertices.getInt(0);
        float ux = riggedMeshStruct.getX(first) - center.x;
        float uy = riggedMeshStruct.getY(first) - center.y;
        float uz = riggedMeshStruct.getZ(first) - center.z;
        float wx = normal.y * uz - normal.z * uy;
        float wy = normal.z * ux - normal.x * uz;
        float wz = normal.x * uy - normal.y * ux;

        for (int i = 1; i < vertices.size(); i++)
            for (int j = i; j > 0 && resolveAngle(riggedMeshStruct, vertices.getInt(j), center, ux, uy, uz, wx, wy, wz)
                    < resolveAngle(riggedMeshStruct, vertices.getInt(j - 1), center, ux, uy, uz, wx, wy, wz); j--) {

                int swap = vertices.getInt(j);

                vertices.set(j, vertices.getInt(j - 1));
                vertices.set(j - 1, swap);
            }
    }

    private float resolveAngle(
            RiggedMeshStruct riggedMeshStruct,
            int vertexIndex,
            Vector3 center,
            float ux,
            float uy,
            float uz,
            float wx,
            float wy,
            float wz) {

        float dx = riggedMeshStruct.getX(vertexIndex) - center.x;
        float dy = riggedMeshStruct.getY(vertexIndex) - center.y;
        float dz = riggedMeshStruct.getZ(vertexIndex) - center.z;

        return (float) Math.atan2(dx * wx + dy * wy + dz * wz, dx * ux + dy * uy + dz * uz);
    }

    private void addNeighbourFace(RiggedMeshStruct riggedMeshStruct, int v0, int v1, int v2, int v3) {

        int neighbour = findNeighbourFace(riggedMeshStruct, v0, v1, v2, v3);
        int added = riggedMeshStruct.addFace(
                v0, v1, v2, v3,
                neighbour != EngineSetting.INDEX_NOT_FOUND ? riggedMeshStruct.getFaceTexture(neighbour) : 0);

        if (neighbour != EngineSetting.INDEX_NOT_FOUND)
            riggedMeshStruct.copyFaceKind(neighbour, added);
    }

    private int findNeighbourFace(RiggedMeshStruct riggedMeshStruct, int v0, int v1, int v2, int v3) {

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (riggedMeshStruct.usesVertex(f, v0) || riggedMeshStruct.usesVertex(f, v1)
                    || riggedMeshStruct.usesVertex(f, v2) || riggedMeshStruct.usesVertex(f, v3))
                return f;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Merge \\

    void merge(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        collectSelected(characterMeshDocumentInstance, vertexList);

        if (vertexList.size() < CharacterEditorSetting.CHARACTER_MERGE_MIN_VERTICES) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_MERGE_VERTICES);
            return;
        }

        int target = vertexList.getInt(0);
        int shared = characterEditorManager.isMirror()
                ? collectTwins(characterMeshDocumentInstance, vertexList)
                : EngineSetting.INDEX_NOT_FOUND;
        int[] mirrorBones = characterWeightBranch.resolveMirrorBones(riggedMeshStruct.getRigHandle());

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        characterSelectionBranch.resolveCenter(characterMeshDocumentInstance, pointScratch);
        fill(vertexRemap, riggedMeshStruct.getVertexCount(), EngineSetting.INDEX_NOT_FOUND);

        if (shared > 0) {

            for (int i = 0; i < twinList.size(); i++)
                if (!vertexList.contains(twinList.getInt(i)))
                    vertexList.add(twinList.getInt(i));

            mergeInto(riggedMeshStruct, vertexList, target, 0f, pointScratch.y, pointScratch.z);
            characterWeightBranch.symmetrizeWeights(riggedMeshStruct, target, mirrorBones);
        } else {

            mergeInto(riggedMeshStruct, vertexList, target, pointScratch.x, pointScratch.y, pointScratch.z);

            if (shared == 0) {
                mergeInto(
                        riggedMeshStruct, twinList, twinList.getInt(0), -pointScratch.x, pointScratch.y,
                        pointScratch.z);
                characterWeightBranch.copyMirrored(riggedMeshStruct, target, twinList.getInt(0), mirrorBones);
            }
        }

        faceFlags.clear();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int merged = vertexRemap.getInt(riggedMeshStruct.getFaceVertex(f, c));

                if (merged != EngineSetting.INDEX_NOT_FOUND)
                    riggedMeshStruct.setFaceVertex(f, c, merged);
            }

            faceFlags.add(countDistinctCorners(riggedMeshStruct, f) < RenderSetting.QUAD_VERTEX_COUNT - 1);
        }

        riggedMeshStruct.removeFaces(faceFlags);

        for (int i = 0; i < characterMeshDocumentInstance.getSelection().size(); i++)
            characterMeshDocumentInstance.getSelection().set(i, vertexRemap.getInt(i) == i);

        characterMeshDocumentInstance.getSelectionWeights().set(target, 1f);

        if (shared == 0)
            characterMeshDocumentInstance.getSelectionWeights().set(twinList.getInt(0), 1f);

        characterMeshDocumentInstance.setActiveVertex(target);
        removeOrphans(characterMeshDocumentInstance);
        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    private void mergeInto(
            RiggedMeshStruct riggedMeshStruct,
            IntArrayList vertices,
            int target,
            float x,
            float y,
            float z) {

        characterTopologyBranch.average(riggedMeshStruct, vertices, target);
        CharacterMeshUtility.setRoundedPosition(riggedMeshStruct, target, x, y, z);

        for (int i = 0; i < vertices.size(); i++)
            vertexRemap.set(vertices.getInt(i), target);
    }

    private int countDistinctCorners(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        int distinct = 0;

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            boolean repeated = false;

            for (int p = 0; p < c; p++)
                repeated |= riggedMeshStruct.getFaceVertex(
                        faceIndex, p) == riggedMeshStruct.getFaceVertex(faceIndex, c);

            if (!repeated)
                distinct++;
        }

        return distinct;
    }

    // Subdivide \\

    void subdivide(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        if (characterEditorManager.isMirror())
            characterSelectionBranch.extendMirror(characterMeshDocumentInstance);

        int faceCount = riggedMeshStruct.getFaceCount();

        if (flagSelectedFaces(characterMeshDocumentInstance) == 0) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_NO_FACES);
            return;
        }

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        edge2Value.clear();

        for (int f = 0; f < faceCount; f++)
            if (faceFlags.getBoolean(f))
                subdivideFace(riggedMeshStruct, f);

        characterMeshDocumentInstance.syncSelection();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (f >= faceCount || faceFlags.getBoolean(f))
                for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                    characterMeshDocumentInstance.getSelection().set(riggedMeshStruct.getFaceVertex(f, c), true);

        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    private void subdivideFace(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        int v0 = riggedMeshStruct.getFaceVertex(faceIndex, 0);
        int v1 = riggedMeshStruct.getFaceVertex(faceIndex, 1);
        int v2 = riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_THIRD);
        int v3 = riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_FOURTH);
        int m01 = resolveMidpoint(riggedMeshStruct, v0, v1);
        int m12 = resolveMidpoint(riggedMeshStruct, v1, v2);
        int m23 = resolveMidpoint(riggedMeshStruct, v2, v3);
        int m30 = resolveMidpoint(riggedMeshStruct, v3, v0);
        int center = resolveCenterVertex(riggedMeshStruct, faceIndex);
        int texture = riggedMeshStruct.getFaceTexture(faceIndex);

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {
            cornerScratch[c * EngineSetting.VECTOR2_COMPONENT_COUNT] = riggedMeshStruct.getFaceU(faceIndex, c);
            cornerScratch[c * EngineSetting.VECTOR2_COMPONENT_COUNT + 1] = riggedMeshStruct.getFaceV(faceIndex, c);
        }

        int f1 = riggedMeshStruct.addFace(m01, v1, m12, center, texture);
        int f2 = riggedMeshStruct.addFace(center, m12, v2, m23, texture);
        int f3 = riggedMeshStruct.addFace(m30, center, m23, v3, texture);

        riggedMeshStruct.copyFaceKind(faceIndex, f1);
        riggedMeshStruct.copyFaceKind(faceIndex, f2);
        riggedMeshStruct.copyFaceKind(faceIndex, f3);

        riggedMeshStruct.setFaceVertex(faceIndex, 1, m01);
        riggedMeshStruct.setFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_THIRD, center);
        riggedMeshStruct.setFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_FOURTH, m30);

        writeSubUVs(
                riggedMeshStruct,
                faceIndex,
                0f, 0f,
                EngineSetting.HALF, 0f,
                EngineSetting.HALF, EngineSetting.HALF,
                0f, EngineSetting.HALF);
        writeSubUVs(
                riggedMeshStruct,
                f1,
                EngineSetting.HALF, 0f,
                1f, 0f,
                1f, EngineSetting.HALF,
                EngineSetting.HALF, EngineSetting.HALF);
        writeSubUVs(
                riggedMeshStruct,
                f2,
                EngineSetting.HALF, EngineSetting.HALF,
                1f, EngineSetting.HALF,
                1f, 1f,
                EngineSetting.HALF, 1f);
        writeSubUVs(
                riggedMeshStruct,
                f3,
                0f, EngineSetting.HALF,
                EngineSetting.HALF, EngineSetting.HALF,
                EngineSetting.HALF, 1f,
                0f, 1f);
    }

    private void writeSubUVs(
            RiggedMeshStruct riggedMeshStruct,
            int faceIndex,
            float s0,
            float t0,
            float s1,
            float t1,
            float s2,
            float t2,
            float s3,
            float t3) {

        writeSubUV(riggedMeshStruct, faceIndex, GeometrySetting.QUAD_CORNER_FIRST, s0, t0);
        writeSubUV(riggedMeshStruct, faceIndex, GeometrySetting.QUAD_CORNER_SECOND, s1, t1);
        writeSubUV(riggedMeshStruct, faceIndex, GeometrySetting.QUAD_CORNER_THIRD, s2, t2);
        writeSubUV(riggedMeshStruct, faceIndex, GeometrySetting.QUAD_CORNER_FOURTH, s3, t3);
    }

    private void writeSubUV(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner, float s, float t) {

        int secondUV = GeometrySetting.QUAD_CORNER_SECOND * EngineSetting.VECTOR2_COMPONENT_COUNT;
        int thirdUV = GeometrySetting.QUAD_CORNER_THIRD * EngineSetting.VECTOR2_COMPONENT_COUNT;
        int fourthUV = GeometrySetting.QUAD_CORNER_FOURTH * EngineSetting.VECTOR2_COMPONENT_COUNT;
        float u = (cornerScratch[0] * (1f - s) + cornerScratch[secondUV] * s) * (1f - t)
                + (cornerScratch[fourthUV] * (1f - s) + cornerScratch[thirdUV] * s) * t;
        float v = (cornerScratch[1] * (1f - s) + cornerScratch[secondUV + 1] * s) * (1f - t)
                + (cornerScratch[fourthUV + 1] * (1f - s) + cornerScratch[thirdUV + 1] * s) * t;

        riggedMeshStruct.setFaceUV(faceIndex, corner, CharacterViewUtility.round(u), CharacterViewUtility.round(v));
    }

    private int resolveMidpoint(RiggedMeshStruct riggedMeshStruct, int a, int b) {

        if (a == b)
            return a;

        long edgeKey = toEdgeKey(a, b);
        int midpoint = edge2Value.get(edgeKey);

        if (midpoint != EngineSetting.INDEX_NOT_FOUND)
            return midpoint;

        midpoint = characterTopologyBranch.addBetween(riggedMeshStruct, a, b, EngineSetting.HALF);
        edge2Value.put(edgeKey, midpoint);

        return midpoint;
    }

    private int resolveCenterVertex(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        vertexList.clear();

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            vertexList.add(riggedMeshStruct.getFaceVertex(faceIndex, c));

        return characterTopologyBranch.addAverage(riggedMeshStruct, vertexList);
    }

    // Parts \\

    void addShape(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterEditorShape shape,
            float size,
            int boneIndex,
            String textureName) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        RigHandle rigHandle = riggedMeshStruct.getRigHandle();
        int firstVertex = riggedMeshStruct.getVertexCount();

        characterHistoryBranch.begin(characterMeshDocumentInstance);

        int textureIndex = riggedMeshStruct.resolveTexture(textureName);

        addShapeAtJoint(riggedMeshStruct, shape, size, boneIndex, textureIndex);

        int mirrorBone = characterWeightBranch.resolveMirrorBone(rigHandle, boneIndex);

        if (characterEditorManager.isMirror() && mirrorBone != boneIndex)
            addShapeAtJoint(riggedMeshStruct, shape, size, mirrorBone, textureIndex);

        characterMeshDocumentInstance.syncSelection();

        for (int i = 0; i < characterMeshDocumentInstance.getSelection().size(); i++)
            characterMeshDocumentInstance.getSelection().set(i, i >= firstVertex);

        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    private void addShapeAtJoint(
            RiggedMeshStruct riggedMeshStruct,
            CharacterEditorShape shape,
            float size,
            int boneIndex,
            int textureIndex) {

        Matrix4 joint = riggedMeshStruct.getRigHandle().getBindWorldMatrix(boneIndex);

        pointScratch.set(joint.getM03(), joint.getM13(), joint.getM23());
        CharacterMeshUtility.addShape(riggedMeshStruct, shape, pointScratch, size, boneIndex, textureIndex);
    }

    // Textures \\

    void setFaceTexture(CharacterMeshDocumentInstance characterMeshDocumentInstance, String textureName) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        if (characterEditorManager.isMirror())
            characterSelectionBranch.extendMirror(characterMeshDocumentInstance);

        if (flagSelectedFaces(characterMeshDocumentInstance) == 0) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_NO_FACES);
            return;
        }

        characterHistoryBranch.begin(characterMeshDocumentInstance);

        int textureIndex = riggedMeshStruct.resolveTexture(textureName);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (faceFlags.getBoolean(f))
                riggedMeshStruct.setFaceTexture(f, textureIndex);

        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    String findSelectedFaceTexture(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (CharacterMeshUtility.isFaceSelected(riggedMeshStruct, f, characterMeshDocumentInstance.getSelection()))
                return riggedMeshStruct.getTextureName(riggedMeshStruct.getFaceTexture(f));

        return null;
    }

    // Faces \\

    private int flagSelectedFaces(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int count = 0;

        faceFlags.clear();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            boolean selected = CharacterMeshUtility.isFaceSelected(
                    riggedMeshStruct, f, characterMeshDocumentInstance.getSelection());

            faceFlags.add(selected);

            if (selected)
                count++;
        }

        return count;
    }

    private boolean touchesSelection(CharacterMeshDocumentInstance characterMeshDocumentInstance, int faceIndex) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            if (characterMeshDocumentInstance.isSelected(riggedMeshStruct.getFaceVertex(faceIndex, c)))
                return true;

        return false;
    }

    private void resolveFaceNormal(RiggedMeshStruct riggedMeshStruct, int faceIndex, Vector3 normal) {

        int c0 = riggedMeshStruct.getFaceVertex(faceIndex, 0);
        int c1 = riggedMeshStruct.getFaceVertex(faceIndex, 1);
        int c2 = riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_THIRD);
        int c3 = riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_FOURTH);
        float ax = riggedMeshStruct.getX(c2) - riggedMeshStruct.getX(c0);
        float ay = riggedMeshStruct.getY(c2) - riggedMeshStruct.getY(c0);
        float az = riggedMeshStruct.getZ(c2) - riggedMeshStruct.getZ(c0);
        float bx = riggedMeshStruct.getX(c3) - riggedMeshStruct.getX(c1);
        float by = riggedMeshStruct.getY(c3) - riggedMeshStruct.getY(c1);
        float bz = riggedMeshStruct.getZ(c3) - riggedMeshStruct.getZ(c1);

        normal.set(ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx);
    }

    private float resolveFaceCenterX(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        float x = 0f;

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            x += riggedMeshStruct.getX(riggedMeshStruct.getFaceVertex(faceIndex, c));

        return x;
    }

    // Vertices \\

    private void selectRemapped(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();

        characterMeshDocumentInstance.syncSelection();

        for (int i = 0; i < selection.size(); i++)
            selection.set(i, false);

        for (int i = 0; i < vertexRemap.size(); i++)
            if (vertexRemap.getInt(i) != EngineSetting.INDEX_NOT_FOUND)
                selection.set(vertexRemap.getInt(i), true);
    }

    void removeOrphans(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();
        FloatArrayList weights = characterMeshDocumentInstance.getSelectionWeights();
        BooleanArrayList hidden = characterMeshDocumentInstance.getHidden();
        int vertexCount = riggedMeshStruct.getVertexCount();

        vertexFlags.clear();
        vertexFlags.size(vertexCount);

        for (int i = 0; i < vertexCount; i++)
            vertexFlags.set(i, true);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                vertexFlags.set(riggedMeshStruct.getFaceVertex(f, c), false);

        characterMeshDocumentInstance.syncSelection();
        riggedMeshStruct.removeVertices(vertexFlags, vertexRemap);
        selectionScratch.clear();
        selectionScratch.size(riggedMeshStruct.getVertexCount());
        selectionWeightScratch.clear();
        selectionWeightScratch.size(riggedMeshStruct.getVertexCount());
        hiddenScratch.clear();
        hiddenScratch.size(riggedMeshStruct.getVertexCount());

        for (int i = 0; i < vertexCount; i++)
            if (vertexRemap.getInt(i) != EngineSetting.INDEX_NOT_FOUND) {
                selectionScratch.set(vertexRemap.getInt(i), selection.getBoolean(i));
                selectionWeightScratch.set(vertexRemap.getInt(i), weights.getFloat(i));
                hiddenScratch.set(vertexRemap.getInt(i), hidden.getBoolean(i));
            }

        int activeVertex = characterMeshDocumentInstance.getActiveVertex();

        characterMeshDocumentInstance.setActiveVertex(activeVertex != EngineSetting.INDEX_NOT_FOUND
                ? vertexRemap.getInt(activeVertex)
                : EngineSetting.INDEX_NOT_FOUND);
        selection.clear();
        selection.addAll(selectionScratch);
        weights.clear();
        weights.addAll(selectionWeightScratch);
        hidden.clear();
        hidden.addAll(hiddenScratch);
        characterMeshDocumentInstance.markHiddenRemapped();
    }

    private void collectSelected(CharacterMeshDocumentInstance characterMeshDocumentInstance, IntArrayList vertices) {

        vertices.clear();

        for (int i = 0; i < characterMeshDocumentInstance.getSelection().size(); i++)
            if (characterMeshDocumentInstance.isSelected(i))
                vertices.add(i);
    }

    // Utility \\

    private void fill(IntArrayList list, int size, int value) {

        list.clear();
        list.size(size);

        for (int i = 0; i < size; i++)
            list.set(i, value);
    }

    private float getAxis(Vector3 vector, int axis) {
        return axis == EngineSetting.AXIS_X ? vector.x : axis == EngineSetting.AXIS_Y ? vector.y : vector.z;
    }
}

package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterPartPlacementStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterLoopUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import editor.bootstrap.stamppipeline.stamp.StampFurStruct;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.toolpipeline.util.ToolOption;
import editor.runtime.characterview.util.CharacterPoseUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class CharacterFurBranch extends BranchPackage {

    /*
     * Lays a fur stamp's strand card over the body, as a groom scatters
     * cards over a scalp. Roots are scattered over the surface faces (never
     * over cards already laid) facing the fur
     * within its patch, one for every square of the spacing a face's area
     * holds, at places drawn from a hash of the face and the card, so the
     * same aim lays the same fur. Each card stands on its root along the
     * surface's normal and is combed along the surface toward the comb, down
     * and back on a body facing +z, or the other way when the Comb is
     * flipped, turned about the normal by the tool's Twist (the other way
     * for a mirrored twin) and by its own jitter, and sized by the Scale and
     * its own jitter. The card's two bends are modelled in the stamp's card;
     * the character shader sways it in the wind as it sways hair, by how far
     * along its strand each corner stands. A laid card takes the weights and
     * shape keys of the face it roots on, blended at its root, so it rides
     * the body as it moves and reshapes, and its faces keep the card's
     * texture, zone and UVs. Laying is one edit of the body. On a posed
     * body each card's ghost is carried by the skinning its root blends, so
     * it stands where the pose will carry the card once laid.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterHistoryBranch characterHistoryBranch;
    private CharacterMeshBranch characterMeshBranch;
    private CharacterWeightBranch characterWeightBranch;
    private ToolManager toolManager;

    // Root
    private IntArrayList rootCorners;
    private FloatArrayList rootShares;

    // Scratch
    private Vector3 centreScratch;
    private Vector3 normalScratch;
    private Vector3 rootScratch;
    private Vector3 combScratch;
    private Vector3 sideScratch;
    private Vector3 pointScratch;
    private Matrix4 blendScratch;

    // Internal \\

    @Override
    protected void create() {

        // Root
        this.rootCorners = new IntArrayList();
        this.rootShares = new FloatArrayList();

        // Scratch
        this.centreScratch = new Vector3();
        this.normalScratch = new Vector3();
        this.rootScratch = new Vector3();
        this.combScratch = new Vector3();
        this.sideScratch = new Vector3();
        this.pointScratch = new Vector3();
        this.blendScratch = new Matrix4();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterHistoryBranch = get(CharacterHistoryBranch.class);
        this.characterMeshBranch = get(CharacterMeshBranch.class);
        this.characterWeightBranch = get(CharacterWeightBranch.class);
        this.toolManager = get(ToolManager.class);
    }

    // Cards \\

    void resolveCards(RiggedMeshStruct riggedMeshStruct, CharacterPartPlacementStruct characterPartPlacementStruct) {

        StampFurStruct stampFurStruct = characterPartPlacementStruct.getStampHandle().getFur();
        float scale = characterPartPlacementStruct.getScale();
        float radius = stampFurStruct.getRadius() * scale;
        float spacing = stampFurStruct.getSpacing() * scale;
        Vector3 point = characterPartPlacementStruct.getPoint();

        characterPartPlacementStruct.clearFur();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            if (!CharacterLoopUtility.isSurface(riggedMeshStruct, f))
                continue;

            float area = measureFace(riggedMeshStruct, f);

            if (area <= 0f || normalScratch.dot(characterPartPlacementStruct.getNormal()) <= 0f
                    || CharacterMeshUtility.distanceSquared(centreScratch, point) > radius * radius)
                continue;

            float expected = area / (spacing * spacing);
            int count = (int) expected + (hash(f, EngineSetting.INDEX_NOT_FOUND) < expected - (int) expected ? 1 : 0);

            for (int k = 0; k < count; k++)
                addCard(riggedMeshStruct, f, k, stampFurStruct, characterPartPlacementStruct, radius);
        }
    }

    private void addCard(
            RiggedMeshStruct riggedMeshStruct,
            int faceIndex,
            int card,
            StampFurStruct stampFurStruct,
            CharacterPartPlacementStruct characterPartPlacementStruct,
            float radius) {

        int channel = card * CharacterEditorSetting.CHARACTER_FUR_HASH_CHANNELS;
        float u = hash(faceIndex, channel + CharacterEditorSetting.CHARACTER_FUR_CHANNEL_U);
        float v = hash(faceIndex, channel + CharacterEditorSetting.CHARACTER_FUR_CHANNEL_V);

        resolveRoot(riggedMeshStruct, faceIndex, u, v, rootScratch);

        if (CharacterMeshUtility.distanceSquared(
                rootScratch, characterPartPlacementStruct.getPoint()) > radius * radius)
            return;

        float jitter = stampFurStruct.getJitter();
        float lengthHash = hash(faceIndex, channel + CharacterEditorSetting.CHARACTER_FUR_CHANNEL_LENGTH);
        float size = characterPartPlacementStruct.getScale()
                * (1f + jitter * (lengthHash * EngineSetting.SIGNED_UNIT_SPAN - 1f));
        float turnHash = hash(faceIndex, channel + CharacterEditorSetting.CHARACTER_FUR_CHANNEL_TURN);
        float turn = (float) Math.toRadians(toolManager.getOption(ToolCanvas.CHARACTER_SCULPT, ToolOption.TURN)
                + CharacterEditorSetting.CHARACTER_FUR_TURN_JITTER_DEGREES * jitter
                        * (turnHash * EngineSetting.SIGNED_UNIT_SPAN - 1f));

        writeFrame(
                characterPartPlacementStruct.addFurCard(faceIndex, u, v),
                characterPartPlacementStruct.isMirrored() ? -turn : turn, size);
    }

    private void writeFrame(Matrix4 frame, float turn, float size) {

        float[] comb = CharacterEditorSetting.CHARACTER_FUR_COMB;
        float sign = toolManager.getOption(ToolCanvas.CHARACTER_SCULPT, ToolOption.COMB)
                == CharacterEditorSetting.CHARACTER_FUR_COMB_FLIPPED ? -1f : 1f;

        projectComb(comb, sign);

        if (combScratch.length() <= CharacterEditorSetting.CHARACTER_VIEW_RAY_EPSILON)
            projectComb(CharacterEditorSetting.CHARACTER_FUR_COMB_FALLBACK, sign);

        combScratch.normalize();
        sideScratch.set(
                normalScratch.y * combScratch.z - normalScratch.z * combScratch.y,
                normalScratch.z * combScratch.x - normalScratch.x * combScratch.z,
                normalScratch.x * combScratch.y - normalScratch.y * combScratch.x);

        float cos = (float) Math.cos(turn);
        float sin = (float) Math.sin(turn);

        combScratch.set(
                combScratch.x * cos + sideScratch.x * sin,
                combScratch.y * cos + sideScratch.y * sin,
                combScratch.z * cos + sideScratch.z * sin);
        sideScratch.set(
                normalScratch.y * combScratch.z - normalScratch.z * combScratch.y,
                normalScratch.z * combScratch.x - normalScratch.x * combScratch.z,
                normalScratch.x * combScratch.y - normalScratch.y * combScratch.x);

        frame.set(
                sideScratch.x * size, normalScratch.x * size, combScratch.x * size, rootScratch.x,
                sideScratch.y * size, normalScratch.y * size, combScratch.y * size, rootScratch.y,
                sideScratch.z * size, normalScratch.z * size, combScratch.z * size, rootScratch.z,
                0f, 0f, 0f, 1f);
    }

    private void projectComb(float[] comb, float sign) {

        combScratch.set(
                comb[EngineSetting.AXIS_X] * sign, comb[EngineSetting.AXIS_Y] * sign,
                comb[EngineSetting.AXIS_Z] * sign);

        float along = combScratch.dot(normalScratch);

        combScratch.subtract(normalScratch.x * along, normalScratch.y * along, normalScratch.z * along);
    }

    // Lay \\

    boolean lay(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterPartPlacementStruct characterPartPlacementStruct,
            CharacterPartPlacementStruct twinCharacterPartPlacementStruct) {

        characterHistoryBranch.begin(characterMeshDocumentInstance);

        int laid = appendCards(characterMeshDocumentInstance.getMesh(), characterPartPlacementStruct);

        if (twinCharacterPartPlacementStruct != null)
            laid += appendCards(characterMeshDocumentInstance.getMesh(), twinCharacterPartPlacementStruct);

        if (laid == 0) {
            characterHistoryBranch.cancel(characterMeshDocumentInstance);
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_FUR_MESSAGE_NONE);
            return false;
        }

        if (!characterMeshBranch.finishEdit(characterMeshDocumentInstance))
            return false;

        characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_FUR_MESSAGE_LAID + laid);

        return true;
    }

    private int appendCards(
            RiggedMeshStruct riggedMeshStruct,
            CharacterPartPlacementStruct characterPartPlacementStruct) {

        RiggedMeshStruct cardRiggedMeshStruct = characterPartPlacementStruct.getStampHandle().getMesh();

        for (int c = 0; c < characterPartPlacementStruct.getFurCount(); c++) {

            int vertexBase = riggedMeshStruct.getVertexCount();

            for (int v = 0; v < cardRiggedMeshStruct.getVertexCount(); v++) {

                CharacterPoseUtility.transformPoint(
                        characterPartPlacementStruct.getFurFrame(c), cardRiggedMeshStruct.getX(v),
                        cardRiggedMeshStruct.getY(v), cardRiggedMeshStruct.getZ(v), pointScratch);

                int copy = riggedMeshStruct.addVertex(0f, 0f, 0f);

                CharacterMeshUtility.setRoundedPosition(
                        riggedMeshStruct, copy, pointScratch.x, pointScratch.y, pointScratch.z);
            }

            resolveShares(
                    riggedMeshStruct, characterPartPlacementStruct.getFurFace(c),
                    characterPartPlacementStruct.getFurU(c), characterPartPlacementStruct.getFurV(c));
            characterWeightBranch.blend(riggedMeshStruct, rootCorners, rootShares, vertexBase);

            for (int v = 1; v < cardRiggedMeshStruct.getVertexCount(); v++)
                riggedMeshStruct.copyInfluences(vertexBase, vertexBase + v);

            followMorphs(riggedMeshStruct, vertexBase, cardRiggedMeshStruct.getVertexCount());

            for (int f = 0; f < cardRiggedMeshStruct.getFaceCount(); f++)
                appendFace(riggedMeshStruct, cardRiggedMeshStruct, f, vertexBase);
        }

        return characterPartPlacementStruct.getFurCount();
    }

    private void followMorphs(RiggedMeshStruct riggedMeshStruct, int vertexBase, int vertexCount) {
        for (int m = 0; m < riggedMeshStruct.getMorphCount(); m++) {

            float dx = 0f;
            float dy = 0f;
            float dz = 0f;

            for (int i = 0; i < rootCorners.size(); i++) {

                int entry = riggedMeshStruct.findMorphEntry(m, rootCorners.getInt(i));

                if (entry == EngineSetting.INDEX_NOT_FOUND)
                    continue;

                float share = rootShares.getFloat(i);

                dx += riggedMeshStruct.getMorphDelta(m, entry, 0) * share;
                dy += riggedMeshStruct.getMorphDelta(m, entry, 1) * share;
                dz += riggedMeshStruct.getMorphDelta(m, entry, EngineSetting.AXIS_Z) * share;
            }

            if (Math.abs(dx) <= GeometrySetting.RIGGED_MESH_MORPH_DELTA_EPSILON
                    && Math.abs(dy) <= GeometrySetting.RIGGED_MESH_MORPH_DELTA_EPSILON
                    && Math.abs(dz) <= GeometrySetting.RIGGED_MESH_MORPH_DELTA_EPSILON)
                continue;

            for (int v = 0; v < vertexCount; v++)
                riggedMeshStruct.setMorphDelta(m, vertexBase + v, dx, dy, dz);
        }
    }

    private void appendFace(
            RiggedMeshStruct riggedMeshStruct,
            RiggedMeshStruct cardRiggedMeshStruct,
            int faceIndex,
            int vertexBase) {

        int copy = riggedMeshStruct.addFace(
                vertexBase + cardRiggedMeshStruct.getFaceVertex(faceIndex, 0),
                vertexBase + cardRiggedMeshStruct.getFaceVertex(faceIndex, 1),
                vertexBase + cardRiggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_THIRD),
                vertexBase + cardRiggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_FOURTH),
                riggedMeshStruct.resolveTexture(
                        cardRiggedMeshStruct.getTextureName(cardRiggedMeshStruct.getFaceTexture(faceIndex))));

        riggedMeshStruct.setFaceZone(copy, cardRiggedMeshStruct.getFaceZone(faceIndex));
        riggedMeshStruct.setFacePins(copy, cardRiggedMeshStruct.getFacePins(faceIndex));

        if (!cardRiggedMeshStruct.hasAuthoredUVs(faceIndex))
            return;

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(copy); c++)
            riggedMeshStruct.setFaceUV(
                    copy, c, cardRiggedMeshStruct.getFaceU(faceIndex, c), cardRiggedMeshStruct.getFaceV(faceIndex, c));
    }

    // Root \\

    private void resolveRoot(RiggedMeshStruct riggedMeshStruct, int faceIndex, float u, float v, Vector3 out) {

        resolveShares(riggedMeshStruct, faceIndex, u, v);
        out.set(0f, 0f, 0f);

        for (int i = 0; i < rootCorners.size(); i++) {

            int corner = rootCorners.getInt(i);
            float share = rootShares.getFloat(i);

            out.add(
                    riggedMeshStruct.getX(corner) * share, riggedMeshStruct.getY(corner) * share,
                    riggedMeshStruct.getZ(corner) * share);
        }
    }

    void resolveShownFrame(
            RiggedMeshStruct riggedMeshStruct,
            CharacterPartPlacementStruct characterPartPlacementStruct,
            int card,
            Matrix4[] skinningMatrices,
            Matrix4 out) {

        Matrix4 frame = characterPartPlacementStruct.getFurFrame(card);

        if (skinningMatrices == null) {
            out.set(frame);
            return;
        }

        resolveShares(
                riggedMeshStruct, characterPartPlacementStruct.getFurFace(card),
                characterPartPlacementStruct.getFurU(card), characterPartPlacementStruct.getFurV(card));
        Arrays.fill(out.val, 0f);

        for (int i = 0; i < rootCorners.size(); i++) {

            float share = rootShares.getFloat(i);

            CharacterMeshUtility.resolveBlend(riggedMeshStruct, rootCorners.getInt(i), skinningMatrices, blendScratch);

            for (int k = 0; k < out.val.length; k++)
                out.val[k] += blendScratch.val[k] * share;
        }

        out.multiply(frame);
    }

    private void resolveShares(RiggedMeshStruct riggedMeshStruct, int faceIndex, float u, float v) {

        rootCorners.clear();
        rootShares.clear();

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            float alongU =
                    c == GeometrySetting.QUAD_CORNER_SECOND || c == GeometrySetting.QUAD_CORNER_THIRD ? u : 1f - u;
            float alongV = c >= GeometrySetting.QUAD_CORNER_THIRD ? v : 1f - v;

            rootCorners.add(riggedMeshStruct.getFaceVertex(faceIndex, c));
            rootShares.add(alongU * alongV);
        }
    }

    private float measureFace(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        centreScratch.set(0f, 0f, 0f);
        normalScratch.set(0f, 0f, 0f);

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int a = riggedMeshStruct.getFaceVertex(faceIndex, c);
            int b = riggedMeshStruct.getFaceVertex(faceIndex, riggedMeshStruct.getNextCorner(faceIndex, c));

            centreScratch.add(riggedMeshStruct.getX(a), riggedMeshStruct.getY(a), riggedMeshStruct.getZ(a));
            CharacterMeshUtility.addNewellEdge(riggedMeshStruct, a, b, normalScratch);
        }

        centreScratch.divide(riggedMeshStruct.getFaceCornerCount(faceIndex));

        float length = normalScratch.length();

        if (length <= 0f)
            return 0f;

        normalScratch.divide(length);

        return length * EngineSetting.HALF;
    }

    // Utility \\

    private static float hash(int faceIndex, int channel) {
        return BiomeFieldUtility.hash01(
                BiomeFieldUtility.hashCell(CharacterEditorSetting.CHARACTER_FUR_SALT, faceIndex, channel));
    }
}

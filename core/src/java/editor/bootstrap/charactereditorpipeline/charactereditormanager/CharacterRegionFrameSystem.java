package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterRegionStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.toolpipeline.tool.ViewCameraSubject;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;

public class CharacterRegionFrameSystem extends SystemPackage implements ViewCameraSubject {

    /*
     * What a character tool tab's view camera frames: the region picked for
     * every modelling tab, Paint's among them, so stacked tabs sharing a view
     * frame the same part, and the whole character for the look tabs. That is
     * the whole character for the whole region, otherwise the region's frame
     * bone and every bone below it — the head with its face, ears, eyes and
     * hair, the hand shown with its fingers, the foot shown with its toes,
     * the ear on its side, the eye shown in its socket, the jaw with the
     * mouth. While the region's part is open the frame is the box of every
     * vertex those bones carry at least the pick share of, the bone found by
     * name in the mesh's own rig, worked out again only once the mesh
     * changes, its centre carried each frame where the preview poses the
     * frame bone, so a posed part is framed where it stands; otherwise it is
     * about the bones' joints as the preview stands. The radius reaches past the farthest point by a
     * margin, never less than a set least. What is picked is the vertices
     * selected, where the mesh stands, or else the bone picked.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterViewPoseSystem characterViewPoseSystem;
    private CharacterEditorModeSystem characterEditorModeSystem;
    private CharacterEditorMeshViewSystem characterEditorMeshViewSystem;

    // Frame
    private Vector3 center;
    private float radius;
    private boolean framed;
    private CharacterMeshDocumentInstance characterMeshDocumentInstance;
    private int framedRevision;
    private int framedBone;
    private int framedMeshBone;
    private Vector3 boxCenter;

    // Scratch
    private BooleanArrayList chainBones;
    private Vector3 joint;
    private Vector3 low;
    private Vector3 high;

    // Internal \\

    @Override
    protected void create() {

        // Frame
        this.center = new Vector3();
        this.boxCenter = new Vector3();

        // Scratch
        this.chainBones = new BooleanArrayList();
        this.joint = new Vector3();
        this.low = new Vector3();
        this.high = new Vector3();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterViewPoseSystem = get(CharacterViewPoseSystem.class);
        this.characterEditorModeSystem = get(CharacterEditorModeSystem.class);
        this.characterEditorMeshViewSystem = get(CharacterEditorMeshViewSystem.class);
    }

    // Update \\

    @Override
    protected void update() {

        CharacterRegionStruct characterRegionStruct = characterEditorModeSystem.getFramedRegion();
        int frameBone = !characterViewPoseSystem.hasSubject()
                ? EngineSetting.INDEX_NOT_FOUND
                : characterEditorManager.getRegionFrameBone(
                characterRegionStruct, characterViewPoseSystem.getRaceData().getRigHandle());

        if (frameBone == EngineSetting.INDEX_NOT_FOUND || characterViewPoseSystem.getAnimationStateHandle() == null) {
            this.framed = false;
            this.characterMeshDocumentInstance = null;
            return;
        }

        if (characterEditorManager.isRegionOpen(characterRegionStruct)) {
            frameMesh(characterEditorManager.getActiveMeshDocument(), frameBone);

            if (framed)
                poseBoxCenter();

            return;
        }

        this.characterMeshDocumentInstance = null;
        this.framed = true;
        frameChain(characterViewPoseSystem.getRaceData().getRigHandle(), frameBone);
    }

    private void frameMesh(CharacterMeshDocumentInstance documentCharacterMeshDocumentInstance, int frameBone) {

        if (documentCharacterMeshDocumentInstance == characterMeshDocumentInstance
                && documentCharacterMeshDocumentInstance.getRevision() == framedRevision && frameBone == framedBone)
            return;

        this.characterMeshDocumentInstance = documentCharacterMeshDocumentInstance;
        this.framedRevision = documentCharacterMeshDocumentInstance.getRevision();
        this.framedBone = frameBone;

        RiggedMeshStruct riggedMeshStruct = documentCharacterMeshDocumentInstance.getMesh();
        RigHandle rigHandle = riggedMeshStruct.getRigHandle();
        String frameBoneName = characterViewPoseSystem.getRaceData().getRigHandle().getBone(frameBone).getName();

        if (!rigHandle.hasBone(frameBoneName)) {
            this.framed = false;
            return;
        }

        this.framedMeshBone = rigHandle.getBoneIndex(frameBoneName);
        resolveChain(rigHandle, framedMeshBone);
        low.set(Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE);
        high.set(-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE);

        boolean found = false;

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++) {

            float share = 0f;

            for (int i = 0; i < riggedMeshStruct.getInfluenceCount(v); i++)
                if (chainBones.getBoolean(riggedMeshStruct.getInfluenceBone(v, i)))
                    share += riggedMeshStruct.getInfluenceWeight(v, i);

            if (share < CharacterEditorSetting.CHARACTER_REGION_PICK_SHARE)
                continue;

            low.set(
                    Math.min(low.x, riggedMeshStruct.getX(v)), Math.min(low.y, riggedMeshStruct.getY(v)),
                    Math.min(low.z, riggedMeshStruct.getZ(v)));
            high.set(
                    Math.max(high.x, riggedMeshStruct.getX(v)), Math.max(high.y, riggedMeshStruct.getY(v)),
                    Math.max(high.z, riggedMeshStruct.getZ(v)));
            found = true;
        }

        this.framed = found;

        if (!found)
            return;

        boxCenter.set(low).add(high).multiply(EngineSetting.HALF);
        this.radius = Math.max(
                high.subtract(low).length() * CharacterEditorSetting.CHARACTER_REGION_FRAME_SIZE_SHARE
                        * CharacterEditorSetting.CHARACTER_REGION_FRAME_MARGIN,
                CharacterEditorSetting.CHARACTER_REGION_FRAME_MIN_RADIUS);
    }

    private void poseBoxCenter() {

        Matrix4 skinning = characterViewPoseSystem.getSkinningMatrices(
                characterMeshDocumentInstance.getMesh().getRigHandle())[framedMeshBone];

        TransformUtility.transformPoint(skinning, boxCenter.x, boxCenter.y, boxCenter.z, center);
    }

    private void resolveChain(RigHandle rigHandle, int root) {

        chainBones.clear();

        for (int i = 0; i < rigHandle.getBoneCount(); i++) {

            int parent = rigHandle.getBone(i).getParentIndex();

            chainBones.add(i == root || (parent != EngineSetting.INDEX_NOT_FOUND && chainBones.getBoolean(parent)));
        }
    }

    private void frameChain(RigHandle rigHandle, int root) {

        int count = 0;

        resolveChain(rigHandle, root);
        center.set(0f, 0f, 0f);

        for (int i = 0; i < chainBones.size(); i++)
            if (chainBones.getBoolean(i)) {
                resolveJoint(i);
                center.add(joint);
                count++;
            }

        center.divide(count);

        float farthest = 0f;

        for (int i = 0; i < chainBones.size(); i++)
            if (chainBones.getBoolean(i)) {
                resolveJoint(i);
                farthest = Math.max(farthest, joint.subtract(center).length());
            }

        Vector3 size = rigHandle.getBone(root).getSize();
        float reach = Math.max(farthest, Math.max(size.x, Math.max(size.y, size.z))
                * CharacterEditorSetting.CHARACTER_REGION_FRAME_SIZE_SHARE);

        this.radius = Math.max(reach * CharacterEditorSetting.CHARACTER_REGION_FRAME_MARGIN,
                CharacterEditorSetting.CHARACTER_REGION_FRAME_MIN_RADIUS);
    }

    private void resolveJoint(int boneIndex) {
        TransformUtility.getTranslation(
                characterViewPoseSystem.getAnimationStateHandle().getWorldMatrix(boneIndex),
                joint);
    }

    // Frame \\

    @Override
    public boolean isShown() {
        return characterViewPoseSystem.isShown();
    }

    @Override
    public float getCenter(int axis) {

        if (!framed)
            return characterViewPoseSystem.getCenter(axis);

        return switch (axis) {
            case EngineSetting.AXIS_X -> center.x;
            case EngineSetting.AXIS_Y -> center.y;
            default -> center.z;
        };
    }

    @Override
    public float getBoundingRadius() {
        return framed ? radius : characterViewPoseSystem.getBoundingRadius();
    }

    @Override
    public boolean takesOrthographic() {
        return true;
    }

    @Override
    public float resolvePicked(Vector3 out) {

        float pickedRadius = resolvePickedVertices(out);

        if (pickedRadius > 0f || !characterEditorModeSystem.getMode().drawsBones() || !isShown())
            return pickedRadius;

        RigHandle rigHandle = characterViewPoseSystem.getRaceData().getRigHandle();
        String boneName = characterEditorManager.getSelectedBoneName();

        if (boneName == null || !rigHandle.hasBone(boneName))
            return pickedRadius;

        TransformUtility.getTranslation(
                characterViewPoseSystem.getAnimationStateHandle().getWorldMatrix(rigHandle.getBoneIndex(boneName)),
                out);

        return CharacterEditorSetting.CHARACTER_REGION_FRAME_MIN_RADIUS;
    }

    private float resolvePickedVertices(Vector3 out) {

        CharacterMeshDocumentInstance pickedCharacterMeshDocumentInstance =
                characterEditorMeshViewSystem.getActiveDocument();
        boolean found = false;

        if (pickedCharacterMeshDocumentInstance == null)
            return 0f;

        low.set(Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE);
        high.set(-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE);

        for (int v = 0; v < characterEditorMeshViewSystem.getVertexCount(); v++) {

            if (!pickedCharacterMeshDocumentInstance.isSelected(v))
                continue;

            float x = characterEditorMeshViewSystem.getX(v);
            float y = characterEditorMeshViewSystem.getY(v);
            float z = characterEditorMeshViewSystem.getZ(v);

            low.set(Math.min(low.x, x), Math.min(low.y, y), Math.min(low.z, z));
            high.set(Math.max(high.x, x), Math.max(high.y, y), Math.max(high.z, z));
            found = true;
        }

        if (!found)
            return 0f;

        out.set(low).add(high).multiply(EngineSetting.HALF);

        return Math.max(
                high.subtract(low).length() * EngineSetting.HALF,
                CharacterEditorSetting.CHARACTER_REGION_PICKED_MIN_RADIUS);
    }
}

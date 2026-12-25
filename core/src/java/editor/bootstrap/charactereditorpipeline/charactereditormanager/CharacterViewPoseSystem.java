package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.entitypipeline.animationtree.AnimationFollowerStruct;
import application.bootstrap.entitypipeline.animationtree.AnimationParameter;
import application.bootstrap.entitypipeline.animationtree.AnimationStateHandle;
import application.bootstrap.entitypipeline.animationtree.AnimationTreeHandle;
import application.bootstrap.entitypipeline.appearance.AppearanceHandle;
import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityState;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.entitypipeline.race.RaceGenderStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.toolpipeline.tool.ViewCameraSubject;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CharacterViewPoseSystem extends SystemPackage implements ViewCameraSubject {

    /*
     * Holds the character one character viewport shows: the race it is built
     * from and the gender it is made as, its pose on an animation tree, and
     * its appearance at the race's defaults. bind() puts a race's character
     * on the tree its gender moves by, or on a tree given that keeps it
     * whatever the gender; setGender() takes on another gender's model,
     * moving onto its tree when the tree follows the gender. The tool driving
     * the viewport strikes the pose every frame — at rest, in the exact bind
     * pose a mesh is authored in, from one clip at a time, or played through
     * the tree, travelling forward at the pace it is played at so its spring
     * chains trail, bounce and settle as they would on the move while it
     * stays where the camera frames it. Every feature and worn model on a
     * rig of its own that follows the character's is posed after it by the
     * appearance's follower, as the game poses it, and a part on such a rig
     * the character does not wear by a follower of its own made when first
     * asked for, so every part is skinned and its bones shown by the rig it is
     * on. It is what the viewport's camera
     * frames: a sphere about a share of the model's height, reaching down to
     * its feet.
     */

    // Subject
    private RaceData raceData;
    private RaceGenderStruct raceGenderStruct;
    private AnimationTreeHandle animationTreeHandle;
    private AnimationStateHandle animationStateHandle;
    private AppearanceHandle appearanceHandle;

    // Springs
    private Matrix4 springFrame;

    // Followers
    private ObjectArrayList<AnimationFollowerStruct> detachedFollowers;

    // Internal \\

    @Override
    protected void create() {

        // Springs
        this.springFrame = new Matrix4(1f);

        // Followers
        this.detachedFollowers = new ObjectArrayList<>();
    }

    // Subject \\

    public void bind(RaceData raceData, short genderID) {
        bind(raceData, genderID, null);
    }

    public void bind(RaceData raceData, short genderID, AnimationTreeHandle animationTreeHandle) {

        if (animationTreeHandle != null && animationTreeHandle.getRigHandle() != raceData.getRigHandle())
            throwException("Animation tree \"" + animationTreeHandle.getTreeName()
                    + "\" targets a different rig than the race \"" + raceData.getRaceName() + "\" it would pose.");

        this.raceData = raceData;
        this.raceGenderStruct = raceData.getGender(genderID);
        this.animationTreeHandle = animationTreeHandle;
        this.animationStateHandle = create(AnimationStateHandle.class);
        animationStateHandle.constructor(resolveTree(), EntityState.IDLE);
        this.appearanceHandle = raceData.hasAppearance() ? createAppearance() : null;
        detachedFollowers.clear();
    }

    private AppearanceHandle createAppearance() {

        AppearanceHandle appearanceHandle = create(AppearanceHandle.class);

        appearanceHandle.constructor(
                raceData.getAppearanceData(),
                animationStateHandle,
                CharacterEditorSetting.CHARACTER_VIEW_WEIGHT_RATIO,
                raceData.getEquipmentBoxes().length);
        appearanceHandle.setGender(raceGenderStruct.getGenderID());

        return appearanceHandle;
    }

    public void setGender(short genderID) {

        if (raceData == null || raceGenderStruct.getGenderID() == genderID)
            return;

        AnimationTreeHandle animationTreeHandle = resolveTree();

        this.raceGenderStruct = raceData.getGender(genderID);

        if (resolveTree() != animationTreeHandle)
            animationStateHandle.constructor(resolveTree(), EntityState.IDLE);
    }

    private AnimationTreeHandle resolveTree() {
        return animationTreeHandle != null ? animationTreeHandle : raceGenderStruct.getAnimationTreeHandle();
    }

    public void clear() {

        this.raceData = null;
        this.raceGenderStruct = null;
        this.animationTreeHandle = null;
        this.animationStateHandle = null;
        this.appearanceHandle = null;
        detachedFollowers.clear();
    }

    // Pose \\

    public void poseRest() {

        if (animationStateHandle == null)
            return;

        animationStateHandle.poseRest();
        followStill();
    }

    public void poseBind() {

        if (animationStateHandle == null)
            return;

        for (int i = 0; i < raceData.getRigHandle().getBoneCount(); i++) {
            animationStateHandle.setBoneProportion(i, 1f, 1f, 1f);
            animationStateHandle.clearBoneShape(i);
        }

        animationStateHandle.poseRest();
        followStill();
    }

    public void setPosture(int boneIndex, Vector3 turn) {
        if (animationStateHandle != null)
            animationStateHandle.setBonePosture(boneIndex, turn.x, turn.y, turn.z);
    }

    public void poseClip(AnimationClipHandle animationClipHandle, float time) {

        if (animationStateHandle == null)
            return;

        animationStateHandle.poseClip(animationClipHandle, time);
        followStill();
    }

    public void setParameter(AnimationParameter parameter, float value) {
        if (animationStateHandle != null)
            animationStateHandle.setParameter(parameter, value);
    }

    public void play(
            EntityState movementState,
            EntityAction action,
            float actionPhase,
            int actionSequence,
            float travelSpeed,
            float deltaTime) {

        if (animationStateHandle == null)
            return;

        animationStateHandle.setSpringFrame(springFrame, 0f, 0f, travelSpeed * deltaTime);
        animationStateHandle.update(movementState, action, null, actionPhase, actionSequence, deltaTime);

        if (appearanceHandle != null) {
            appearanceHandle.setSpringFrame(springFrame, 0f, 0f, travelSpeed * deltaTime);
            appearanceHandle.followPose(deltaTime);
        }

        followDetached(deltaTime, false);
    }

    // Followers \\

    private void followStill() {

        if (appearanceHandle != null) {
            appearanceHandle.resetFollowerSprings();
            appearanceHandle.followPose(0f);
        }

        followDetached(0f, true);
    }

    private void followDetached(float deltaTime, boolean still) {
        for (int i = 0; i < detachedFollowers.size(); i++) {

            if (still)
                detachedFollowers.get(i).reset();

            detachedFollowers.get(i).follow(animationStateHandle, deltaTime);
        }
    }

    private AnimationFollowerStruct resolveFollower(RigHandle rigHandle) {

        if (animationStateHandle == null || rigHandle == null
                || rigHandle.getLeaderRig() != animationStateHandle.getRigHandle())
            return null;

        AnimationFollowerStruct wornAnimationFollowerStruct =
                appearanceHandle != null ? appearanceHandle.findFollower(rigHandle) : null;

        if (wornAnimationFollowerStruct != null)
            return wornAnimationFollowerStruct;

        for (int i = 0; i < detachedFollowers.size(); i++) {

            AnimationFollowerStruct detachedAnimationFollowerStruct = detachedFollowers.get(i);

            if (detachedAnimationFollowerStruct.getRigHandle() != rigHandle)
                continue;

            if (detachedAnimationFollowerStruct.isCurrent())
                return detachedAnimationFollowerStruct;

            detachedFollowers.remove(i);
            break;
        }

        AnimationFollowerStruct animationFollowerStruct = new AnimationFollowerStruct(rigHandle);

        animationFollowerStruct.follow(animationStateHandle, 0f);
        detachedFollowers.add(animationFollowerStruct);

        return animationFollowerStruct;
    }

    // Frame \\

    @Override
    public boolean isShown() {
        return raceData != null && raceData.getModelHeight() > 0f;
    }

    @Override
    public float getCenter(int axis) {

        Vector3 boundsMin = raceData.getGenderAt(0).getMeshHandle().getBoundsMin();
        Vector3 boundsMax = raceData.getGenderAt(0).getMeshHandle().getBoundsMax();

        return switch (axis) {
            case EngineSetting.AXIS_X -> (boundsMin.x + boundsMax.x) * EngineSetting.HALF;
            case EngineSetting.AXIS_Y -> (boundsMin.y + boundsMax.y) * EngineSetting.HALF;
            default -> (boundsMin.z + boundsMax.z) * EngineSetting.HALF;
        };
    }

    @Override
    public boolean takesOrthographic() {
        return true;
    }

    @Override
    public float getBoundingRadius() {

        Vector3 boundsMin = raceData.getGenderAt(0).getMeshHandle().getBoundsMin();
        Vector3 boundsMax = raceData.getGenderAt(0).getMeshHandle().getBoundsMax();
        float longest = Math.max(boundsMax.y - boundsMin.y,
                Math.max(boundsMax.x - boundsMin.x, boundsMax.z - boundsMin.z));

        return longest * CharacterEditorSetting.CHARACTER_VIEW_FRAME_SIZE_SHARE;
    }

    // Accessible \\

    public boolean hasSubject() {
        return raceData != null;
    }

    public RaceData getRaceData() {
        return raceData;
    }

    public RaceGenderStruct getRaceGender() {
        return raceGenderStruct;
    }

    public AnimationStateHandle getAnimationStateHandle() {
        return animationStateHandle;
    }

    public Matrix4[] getSkinningMatrices(RigHandle rigHandle) {

        AnimationFollowerStruct animationFollowerStruct = resolveFollower(rigHandle);

        return animationFollowerStruct != null ? animationFollowerStruct.getSkinningMatrices()
                : animationStateHandle.getSkinningMatrices();
    }

    public Matrix4 getWorldMatrix(RigHandle rigHandle, int boneIndex) {

        AnimationFollowerStruct animationFollowerStruct = resolveFollower(rigHandle);

        return animationFollowerStruct != null
                ? animationFollowerStruct.getWorldMatrix(boneIndex)
                : animationStateHandle.getWorldMatrix(boneIndex);
    }

    public AppearanceHandle getAppearanceHandle() {
        return appearanceHandle;
    }

    public boolean hasAppearance() {
        return appearanceHandle != null;
    }
}

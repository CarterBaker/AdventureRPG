package editor.runtime.characterview.pose;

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
import editor.runtime.EditorSetting;
import editor.runtime.viewcamera.ViewCameraSubject;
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
    private RaceGenderStruct raceGender;
    private AnimationTreeHandle fixedTreeHandle;
    private AnimationStateHandle animationStateHandle;
    private AppearanceHandle appearanceHandle;

    // Springs — the preview stands unturned at its own size
    private Matrix4 springFrame;

    // Followers — a follower for each rig of its own a part is on that the character does not wear, made when asked
    private ObjectArrayList<AnimationFollowerStruct> detachedFollowers;

    // Base \\

    @Override
    protected void create() {

        // Springs
        this.springFrame = new Matrix4(1f);

        // Followers
        this.detachedFollowers = new ObjectArrayList<>();
    }

    // Subject \\

    // The race made as a gender, posed on that gender's own tree
    public void bind(RaceData raceData, short genderID) {
        bind(raceData, genderID, null);
    }

    // The race made as a gender, posed on the tree given whatever its gender, or on its gender's own without one
    public void bind(RaceData raceData, short genderID, AnimationTreeHandle fixedTreeHandle) {

        if (fixedTreeHandle != null && fixedTreeHandle.getRigHandle() != raceData.getRigHandle())
            throwException("Animation tree \"" + fixedTreeHandle.getTreeName()
                    + "\" targets a different rig than the race \"" + raceData.getRaceName() + "\" it would pose.");

        this.raceData = raceData;
        this.raceGender = raceData.getGender(genderID);
        this.fixedTreeHandle = fixedTreeHandle;
        this.animationStateHandle = create(AnimationStateHandle.class);
        animationStateHandle.constructor(resolveTree(), EntityState.IDLE);
        this.appearanceHandle = raceData.hasAppearance() ? createAppearance() : null;
        detachedFollowers.clear();
    }

    private AppearanceHandle createAppearance() {

        AppearanceHandle appearance = create(AppearanceHandle.class);
        appearance.constructor(
                raceData.getAppearanceData(),
                animationStateHandle,
                CharacterEditorSetting.CHARACTER_VIEW_WEIGHT_RATIO);
        appearance.setGender(raceGender.getGenderID());

        return appearance;
    }

    // Takes on a gender's model, moving onto its tree when the tree follows the gender; the look is put on after
    public void setGender(short genderID) {

        if (raceData == null || raceGender.getGenderID() == genderID)
            return;

        AnimationTreeHandle previousTree = resolveTree();
        this.raceGender = raceData.getGender(genderID);

        if (resolveTree() != previousTree)
            animationStateHandle.constructor(resolveTree(), EntityState.IDLE);
    }

    private AnimationTreeHandle resolveTree() {
        return fixedTreeHandle != null ? fixedTreeHandle : raceGender.getAnimationTreeHandle();
    }

    public void clear() {
        this.raceData = null;
        this.raceGender = null;
        this.fixedTreeHandle = null;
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

    // The bind pose at unit proportions and unshaped, so every skinned vertex stands exactly where its mesh file puts
    // it; the next appearance change applies the build, the head shape and the sliders' bones again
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

    // A turn in Euler degrees laid over every pose of a bone until it is set again
    public void setPosture(int boneIndex, Vector3 turn) {

        if (animationStateHandle != null)
            animationStateHandle.setBonePosture(boneIndex, turn.x, turn.y, turn.z);
    }

    public void poseClip(AnimationClipHandle clip, float time) {

        if (animationStateHandle == null)
            return;

        animationStateHandle.poseClip(clip, time);
        followStill();
    }

    public void setParameter(AnimationParameter parameter, float value) {

        if (animationStateHandle != null)
            animationStateHandle.setParameter(parameter, value);
    }

    // The tree played in a movement and an action, the body travelling forward at a speed for its springs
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

    // Every follower laid over a pose struck still, its springs started afresh there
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

    // The follower a part on a rig of its own is posed by: the appearance's while the character wears it, else one of
    // the preview's own, made and posed at once the first time it is asked for, or again once its rig has changed;
    // null for the character's own rig or a rig not following it
    private AnimationFollowerStruct resolveFollower(RigHandle rigHandle) {

        if (animationStateHandle == null || rigHandle == null
                || rigHandle.getLeaderRig() != animationStateHandle.getRigHandle())
            return null;

        AnimationFollowerStruct worn = appearanceHandle != null ? appearanceHandle.findFollower(rigHandle) : null;

        if (worn != null)
            return worn;

        for (int i = 0; i < detachedFollowers.size(); i++) {

            AnimationFollowerStruct follower = detachedFollowers.get(i);

            if (follower.getRigHandle() != rigHandle)
                continue;

            if (follower.isCurrent())
                return follower;

            detachedFollowers.remove(i);
            break;
        }

        AnimationFollowerStruct follower = new AnimationFollowerStruct(rigHandle);

        follower.follow(animationStateHandle, 0f);
        detachedFollowers.add(follower);
        return follower;
    }

    // Accessible \\

    public boolean hasSubject() {
        return raceData != null;
    }

    public RaceData getRaceData() {
        return raceData;
    }

    public RaceGenderStruct getRaceGender() {
        return raceGender;
    }

    public AnimationStateHandle getAnimationStateHandle() {
        return animationStateHandle;
    }

    // What a mesh on the rig is skinned by: the follower's pose for a rig of its own following the character's, the
    // character's own pose otherwise
    public Matrix4[] getSkinningMatrices(RigHandle rigHandle) {

        AnimationFollowerStruct follower = resolveFollower(rigHandle);

        return follower != null ? follower.getSkinningMatrices() : animationStateHandle.getSkinningMatrices();
    }

    // Where a bone of the rig stands: posed by the follower for a rig of its own following the character's, by the
    // character's own pose otherwise
    public Matrix4 getWorldMatrix(RigHandle rigHandle, int boneIndex) {

        AnimationFollowerStruct follower = resolveFollower(rigHandle);

        return follower != null
                ? follower.getWorldMatrix(boneIndex)
                : animationStateHandle.getWorldMatrix(boneIndex);
    }

    public AppearanceHandle getAppearanceHandle() {
        return appearanceHandle;
    }

    public boolean hasAppearance() {
        return appearanceHandle != null;
    }

    // Frame \\

    @Override
    public boolean isShown() {
        return raceData != null && raceData.getModelHeight() > 0f;
    }

    // The body framed from where its model's mesh stands, so a body that does not stand on the ground, such as a lone
    // torso a new model starts from, is framed where it is
    @Override
    public float getCenter(int axis) {
        return axis == EngineSetting.AXIS_Y
                ? raceData.getGenderAt(0).getMeshHandle().getBoundsMin().y + getBoundingRadius()
                : 0f;
    }

    @Override
    public float getBoundingRadius() {
        return raceData.getModelHeight() * EditorSetting.CHARACTER_VIEW_FRAME_HEIGHT_SHARE;
    }
}

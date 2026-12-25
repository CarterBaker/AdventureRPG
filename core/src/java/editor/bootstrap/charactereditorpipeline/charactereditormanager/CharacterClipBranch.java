package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.util.function.UnaryOperator;

import application.bootstrap.animationpipeline.AnimationSetting;
import application.bootstrap.animationpipeline.animation.AnimationChannel;
import application.bootstrap.animationpipeline.animationmanager.AnimationManager;
import editor.bootstrap.animationeditorpipeline.AnimationEditorSetting;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterPartPlacementStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.stamppipeline.StampSetting;
import editor.bootstrap.stamppipeline.stamp.StampHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.arpg.ArpgValueStruct;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

class CharacterClipBranch extends BranchPackage {

    /*
     * Joins the motion a body part brings into the clips of the rig it joins,
     * the way a modular kit's parts carry their own animation layers. Each
     * clip the part names that the rig plays gains one part of its own,
     * named after the part's top bone as it joined, holding the part's tracks
     * on its bones as they were renamed: the side's own tracks where the part
     * brings them for the side it joins, otherwise its tracks for either
     * side, mirrored across the body when the part was. The clip plays it as
     * one with the rest and the Animation Editor edits it apart; a clip that
     * already moves the part's bones, as for a part put back in its place,
     * keeps its own motion. A joined
     * clip is built again live at once, and again whenever the rig's bones
     * change, so a part taken back by Undo stops playing; it is written and
     * reverted with the character.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private InfoManager infoManager;
    private AnimationManager animationManager;

    // Joined
    private ObjectOpenHashSet<String> joinedClips;
    private ObjectArrayList<String> clipScratch;

    // Internal \\

    @Override
    protected void create() {

        // Joined
        this.joinedClips = new ObjectOpenHashSet<>();
        this.clipScratch = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.infoManager = get(InfoManager.class);
        this.animationManager = get(AnimationManager.class);
    }

    // Join \\

    int join(
            StampHandle stampHandle,
            CharacterPartPlacementStruct characterPartPlacementStruct,
            UnaryOperator<String> rename) {

        ArpgObjectStruct animationsArpg = stampHandle.getAnimationsArpg();
        String rigName = characterEditorManager.getActiveRigName();

        if (animationsArpg.size() == 0 || rigName == null)
            return 0;

        String partName = rename.apply(readTopBone(stampHandle));
        String sideGroup = resolveSideGroup(CharacterMeshUtility.toSideSuffix(partName));
        int joined = 0;

        for (String clipName : animationsArpg.keySet()) {

            InfoEntryStruct infoEntryStruct =
                    infoManager.findEntry(InfoSetting.INFO_SCHEMA_ANIMATIONS, clipName, clipName);

            if (infoEntryStruct == null
                    || !rigName.equals(
                            ArpgUtility.getString(
                                    infoEntryStruct.getArpg(), AnimationEditorSetting.ANIMATION_EDITOR_FIELD_RIG, "")))
                continue;

            if (movesPart(infoEntryStruct.getArpg(), stampHandle, rename))
                continue;

            ArpgObjectStruct tracksArpg = resolveTracks(
                    animationsArpg.getAsObject(clipName), sideGroup, characterPartPlacementStruct.isMirrored(),
                    rename);

            if (tracksArpg.size() == 0)
                continue;

            ArpgObjectStruct partArpg = new ArpgObjectStruct();

            partArpg.add(AnimationEditorSetting.ANIMATION_EDITOR_FIELD_TRACKS, tracksArpg);
            infoManager.editEntry(
                    InfoSetting.INFO_SCHEMA_ANIMATIONS,
                    clipName,
                    clipName,
                    clip -> CharacterViewUtility
                            .requireObject(clip, AnimationEditorSetting.ANIMATION_EDITOR_FIELD_PARTS)
                            .add(partName, partArpg));

            joinedClips.add(clipName);
            apply(clipName);
            joined++;
        }

        return joined;
    }

    private static boolean movesPart(
            ArpgObjectStruct clipArpg,
            StampHandle stampHandle,
            UnaryOperator<String> rename) {

        ArpgObjectStruct partsArpg =
                CharacterViewUtility.findObject(clipArpg, AnimationEditorSetting.ANIMATION_EDITOR_FIELD_PARTS);

        if (holdsTracks(clipArpg, stampHandle, rename))
            return true;

        if (partsArpg != null)
            for (String partName : partsArpg.keySet())
                if (holdsTracks(partsArpg.getAsObject(partName), stampHandle, rename))
                    return true;

        return false;
    }

    private static boolean holdsTracks(
            ArpgObjectStruct layerArpg,
            StampHandle stampHandle,
            UnaryOperator<String> rename) {

        ArpgObjectStruct tracksArpg =
                CharacterViewUtility.findObject(layerArpg, AnimationEditorSetting.ANIMATION_EDITOR_FIELD_TRACKS);

        for (int i = 0; i < stampHandle.getBonesArpg().size() && tracksArpg != null; i++)
            if (tracksArpg.has(
                    rename.apply(
                            ArpgUtility.getString(
                                    stampHandle.getBonesArpg().get(i).getAsObject(),
                                    CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME, ""))))
                return true;

        return false;
    }

    private static String resolveSideGroup(String side) {

        if (side.equals(CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_LEFT))
            return StampSetting.STAMP_FIELD_LEFT;

        return side.equals(CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_RIGHT)
                ? StampSetting.STAMP_FIELD_RIGHT
                : "";
    }

    private ArpgObjectStruct resolveTracks(
            ArpgObjectStruct animationArpg,
            String sideGroup,
            boolean mirrored,
            UnaryOperator<String> rename) {

        boolean sided = !sideGroup.isEmpty() && ArpgUtility.hasObject(animationArpg, sideGroup);
        ArpgObjectStruct sourceArpg = sided
                ? animationArpg.getAsObject(sideGroup)
                : CharacterViewUtility.findObject(animationArpg, StampSetting.STAMP_FIELD_TRACKS);
        ArpgObjectStruct tracksArpg = new ArpgObjectStruct();

        if (sourceArpg == null)
            return tracksArpg;

        for (String boneName : sourceArpg.keySet()) {

            ArpgObjectStruct track = sourceArpg.getAsObject(boneName).deepCopy();

            if (mirrored && !sided)
                mirrorTrack(track);

            tracksArpg.add(rename.apply(boneName), track);
        }

        return tracksArpg;
    }

    private static void mirrorTrack(ArpgObjectStruct trackArpg) {

        negate(trackArpg, AnimationChannel.ROTATION, EngineSetting.AXIS_Y);
        negate(trackArpg, AnimationChannel.ROTATION, EngineSetting.AXIS_Z);
        negate(trackArpg, AnimationChannel.POSITION, EngineSetting.AXIS_X);
    }

    private static void negate(ArpgObjectStruct trackArpg, AnimationChannel channel, int axis) {

        ArpgObjectStruct channelArpg = CharacterViewUtility.findObject(trackArpg, channel.getField());
        String axisName = AnimationSetting.ANIMATION_AXIS_NAMES[axis];

        if (channelArpg == null || !ArpgUtility.hasArray(channelArpg, axisName))
            return;

        ArpgArrayStruct keysArpg = channelArpg.getAsArray(axisName);

        for (int i = 0; i < keysArpg.size(); i++) {

            ArpgObjectStruct keyArpg = keysArpg.get(i).getAsObject();

            keyArpg.addProperty(AnimationSetting.ANIMATION_FIELD_VALUE,
                    -keyArpg.getAsValue(AnimationSetting.ANIMATION_FIELD_VALUE).getAsDouble());
            negateHandle(keyArpg, AnimationSetting.ANIMATION_FIELD_IN);
            negateHandle(keyArpg, AnimationSetting.ANIMATION_FIELD_OUT);
        }
    }

    private static void negateHandle(ArpgObjectStruct keyArpg, String key) {

        if (!ArpgUtility.hasArray(keyArpg, key))
            return;

        ArpgArrayStruct handleArpg = keyArpg.getAsArray(key);

        handleArpg.set(1, new ArpgValueStruct(-handleArpg.get(1).getAsDouble()));
    }

    private static String readTopBone(StampHandle stampHandle) {
        return ArpgUtility.getString(
                stampHandle.getBonesArpg().get(0).getAsObject(),
                CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME,
                "");
    }

    // Live \\

    void refresh() {
        for (String clipName : joinedClips)
            apply(clipName);
    }

    private void apply(String clipName) {

        InfoEntryStruct infoEntryStruct = infoManager.findEntry(InfoSetting.INFO_SCHEMA_ANIMATIONS, clipName, clipName);

        if (infoEntryStruct == null)
            return;

        try {
            animationManager.updateClip(clipName, infoEntryStruct.getArpg());
        } catch (InternalException e) {
            errorLog(e.getMessage());
        }
    }

    // Files \\

    boolean save() {

        clipScratch.clear();
        clipScratch.addAll(joinedClips);

        for (int i = 0; i < clipScratch.size(); i++) {

            String clipName = clipScratch.get(i);

            if (infoManager.isDocumentDirty(InfoSetting.INFO_SCHEMA_ANIMATIONS, clipName)
                    && !infoManager.saveDocument(InfoSetting.INFO_SCHEMA_ANIMATIONS, clipName))
                return false;

            joinedClips.remove(clipName);
        }

        return true;
    }

    boolean isDirty() {

        for (String clipName : joinedClips)
            if (infoManager.isDocumentDirty(InfoSetting.INFO_SCHEMA_ANIMATIONS, clipName))
                return true;

        return false;
    }

    void revert() {

        for (String clipName : joinedClips) {

            if (infoManager.isDocumentDirty(InfoSetting.INFO_SCHEMA_ANIMATIONS, clipName))
                infoManager.revertDocument(InfoSetting.INFO_SCHEMA_ANIMATIONS, clipName);

            apply(clipName);
        }

        joinedClips.clear();
    }
}

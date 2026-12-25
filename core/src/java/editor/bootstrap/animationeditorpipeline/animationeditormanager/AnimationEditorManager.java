package editor.bootstrap.animationeditorpipeline.animationeditormanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entitymanager.EntityManager;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.rig.RigIkChainStruct;
import editor.bootstrap.animationeditorpipeline.AnimationEditorSetting;
import editor.bootstrap.animationeditorpipeline.animationdocument.AnimationDocumentInstance;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorManager;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.recorderpipeline.recordermanager.RecorderManager;
import editor.bootstrap.recorderpipeline.recording.RecorderState;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import editor.bootstrap.toolpipeline.ToolSetting;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.toolpipeline.util.ToolOption;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class AnimationEditorManager extends ManagerPackage {

    /*
     * Owns the animation editor's shared state — the open clips, the active
     * one, the selected bone, the character it plays on (the player until
     * another is chosen) and the copied pose. Clips are ARPG entries owned by
     * InfoManager: selecting one there, or in the Palette tab, opens it here
     * and on the recorder's timeline, every edit goes back through it, and
     * every change to an open clip, made here, on the Keys tabs or in the
     * Info Panel, rebuilds its preview live. The timeline is the recorder's:
     * its playhead is this editor's, stopped on whole frames, its transport
     * plays the clip, its history undoes every edit of it, and the bone its
     * Keys tab shows is the bone selected here and the other way round.
     * While a clip with a rig plays on a character, the viewport is a tool
     * canvas whose tools pose the selected bone while the Recorder's Record
     * is on, keying it at the playhead as a drag goes, a whole drag one
     * step, as Blender keys a pose while its record button is lit. Edits, previews, panel values
     * and panel rows each live in their own branch.
     */

    // Internal
    private InfoManager infoManager;
    private EntityManager entityManager;
    private ToolManager toolManager;
    private RecorderManager recorderManager;
    private CharacterEditorManager characterEditorManager;
    private AnimationEditBranch animationEditBranch;
    private AnimationPreviewBranch animationPreviewBranch;
    private AnimationPropertyBranch animationPropertyBranch;
    private AnimationRowBranch animationRowBranch;
    private EditorMessageManager editorMessageManager;

    // Palette
    private Object2ObjectOpenHashMap<String, AnimationDocumentInstance> clipName2AnimationDocument;

    // Active
    private AnimationDocumentInstance activeAnimationDocumentInstance;
    private int selectedBoneIndex;
    private String characterName;

    // Clipboard
    private ObjectArrayList<float[]> clipboardPoses;
    private RigHandle clipboardRigHandle;

    // Pose
    private float[] poseStart;
    private float[][] chainPoseStarts;
    private boolean posing;
    private EditorTool requestedEditorTool;
    private String poseAmountText;
    private ObjectArrayList<String> poseBoneNames;
    private ObjectArrayList<float[]> posePoses;

    // Status
    private String statusMessage;
    private int revision;

    // Scratch
    private ObjectArrayList<String> paletteClipNames;
    private StringBuilder statusStringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.animationEditBranch = create(AnimationEditBranch.class);
        this.animationPreviewBranch = create(AnimationPreviewBranch.class);
        this.animationPropertyBranch = create(AnimationPropertyBranch.class);
        this.animationRowBranch = create(AnimationRowBranch.class);

        // Palette
        this.clipName2AnimationDocument = new Object2ObjectOpenHashMap<>();

        // Active
        this.characterName = EntitySetting.DEFAULT_PLAYER_RACE;

        // Clipboard
        this.clipboardPoses = new ObjectArrayList<>();

        // Pose
        this.poseBoneNames = new ObjectArrayList<>();
        this.posePoses = new ObjectArrayList<>();
        this.chainPoseStarts = new float[AnimationEditorSetting.ANIMATION_EDITOR_CHAIN_POSED_LINKS][];

        // Scratch
        this.paletteClipNames = new ObjectArrayList<>();
        this.statusStringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.entityManager = get(EntityManager.class);
        this.toolManager = get(ToolManager.class);
        this.recorderManager = get(RecorderManager.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    @Override
    protected void awake() {

        infoManager.addSelectionListener(InfoSetting.INFO_SCHEMA_ANIMATIONS, this::openEntry);
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_ANIMATIONS, this::refreshEntry);
        infoManager.addDeleteListener(InfoSetting.INFO_SCHEMA_ANIMATIONS, this::closeEntry);
    }

    // Update \\

    @Override
    protected void update() {

        if (activeAnimationDocumentInstance == null || !activeAnimationDocumentInstance.hasRig() || posing
                || !isOnTimeline())
            return;

        String boneName = recorderManager.getSelectedBoneName();
        RigHandle rigHandle = activeAnimationDocumentInstance.getRigHandle();

        if (boneName == null || !rigHandle.hasBone(boneName))
            return;

        int boneIndex = rigHandle.getBoneIndex(boneName);

        if (boneIndex == selectedBoneIndex)
            return;

        this.selectedBoneIndex = boneIndex;
        notifyChanged();
    }

    // Clips \\

    private void openEntry(InfoEntryStruct infoEntryStruct) {

        AnimationDocumentInstance animationDocumentInstance =
                clipName2AnimationDocument.get(infoEntryStruct.getEntryName());

        if (animationDocumentInstance == null) {
            animationDocumentInstance = create(AnimationDocumentInstance.class);
            animationDocumentInstance.constructor(infoEntryStruct.getEntryName());
            clipName2AnimationDocument.put(infoEntryStruct.getEntryName(), animationDocumentInstance);
            animationPreviewBranch.rebuild(animationDocumentInstance, infoEntryStruct.getArpg());
        }

        if (animationDocumentInstance != activeAnimationDocumentInstance)
            activate(animationDocumentInstance);
    }

    private void refreshEntry(InfoEntryStruct infoEntryStruct) {

        AnimationDocumentInstance animationDocumentInstance =
                clipName2AnimationDocument.get(infoEntryStruct.getEntryName());

        if (animationDocumentInstance == null)
            return;

        animationPreviewBranch.rebuild(animationDocumentInstance, infoEntryStruct.getArpg());

        if (animationDocumentInstance == activeAnimationDocumentInstance)
            resolveSelection();

        notifyChanged();
    }

    private void closeEntry(InfoEntryStruct infoEntryStruct) {

        AnimationDocumentInstance animationDocumentInstance =
                clipName2AnimationDocument.remove(infoEntryStruct.getEntryName());

        if (animationDocumentInstance != null && animationDocumentInstance == activeAnimationDocumentInstance)
            activate(null);
    }

    private void activate(AnimationDocumentInstance animationDocumentInstance) {

        this.activeAnimationDocumentInstance = animationDocumentInstance;
        this.selectedBoneIndex = 0;
        this.statusMessage = null;

        if (animationDocumentInstance != null) {
            resolveSelection();
            openCharacterRace();
            claimTimeline();
        }

        notifyChanged();
    }

    public void openClip(String clipName) {
        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_ANIMATIONS, clipName, clipName);
    }

    private boolean claimTimeline() {

        if (activeAnimationDocumentInstance == null)
            return false;

        recorderManager.openAnimation(activeAnimationDocumentInstance.getClipName());

        return isOnTimeline();
    }

    private boolean isRecordingKeys() {

        if (recorderManager.isAutoKeying())
            return true;

        setStatusMessage(AnimationEditorSetting.ANIMATION_EDITOR_STATUS_NOT_RECORDING);

        return false;
    }

    private boolean isOnTimeline() {
        return activeAnimationDocumentInstance != null
                && recorderManager.isAnimationOpen(activeAnimationDocumentInstance.getClipName());
    }

    private void resolveSelection() {

        RigHandle rigHandle = activeAnimationDocumentInstance.getRigHandle();

        if (rigHandle == null || selectedBoneIndex >= rigHandle.getBoneCount())
            this.selectedBoneIndex = 0;

        ObjectArrayList<String> characterNames = getCharacterNames();

        if (characterNames.contains(characterName))
            return;

        if (characterNames.contains(EntitySetting.DEFAULT_PLAYER_RACE))
            setCharacter(EntitySetting.DEFAULT_PLAYER_RACE);
        else
            setCharacter(characterNames.isEmpty() ? null : characterNames.get(0));
    }

    public void createClip(String localName) {

        if (!isClipNameAvailable(localName))
            return;

        RigHandle characterRigHandle = getCharacterRig();
        String rigName =
                activeAnimationDocumentInstance != null
                        ? ArpgUtility.getString(
                                getClipArpg(), AnimationEditorSetting.ANIMATION_EDITOR_FIELD_RIG,
                                AnimationEditorSetting.ANIMATION_EDITOR_DEFAULT_RIG)
                        : characterRigHandle != null
                        ? characterRigHandle.getRigName()
                        : AnimationEditorSetting.ANIMATION_EDITOR_DEFAULT_RIG;

        infoManager.createDocument(InfoSetting.INFO_SCHEMA_ANIMATIONS, toSiblingName(localName), root -> {
            root.addProperty(AnimationEditorSetting.ANIMATION_EDITOR_FIELD_RIG, rigName);
            root.addProperty(AnimationEditorSetting.ANIMATION_EDITOR_FIELD_LOOP, false);
            root.add(AnimationEditorSetting.ANIMATION_EDITOR_FIELD_TRACKS, new ArpgObjectStruct());
        });
        setStatusMessage(AnimationEditorSetting.ANIMATION_EDITOR_MESSAGE_CREATED + localName);
    }

    public void saveActiveClip() {

        if (activeAnimationDocumentInstance == null)
            return;

        setStatusMessage(
                infoManager.saveDocument(
                        InfoSetting.INFO_SCHEMA_ANIMATIONS, activeAnimationDocumentInstance.getClipName())
                        ? AnimationEditorSetting.ANIMATION_EDITOR_MESSAGE_SAVED
                                + activeAnimationDocumentInstance.getClipName()
                        : infoManager.getRefusal());
    }

    public void revertActiveClip() {

        if (activeAnimationDocumentInstance == null)
            return;

        cancelPose();
        infoManager.revertDocument(InfoSetting.INFO_SCHEMA_ANIMATIONS, activeAnimationDocumentInstance.getClipName());
        setStatusMessage(
                AnimationEditorSetting.ANIMATION_EDITOR_MESSAGE_REVERTED
                        + activeAnimationDocumentInstance.getClipName());
    }

    public void deleteActiveClip() {

        if (activeAnimationDocumentInstance == null)
            return;

        String clipName = activeAnimationDocumentInstance.getClipName();

        setStatusMessage(infoManager.deleteDocument(InfoSetting.INFO_SCHEMA_ANIMATIONS, clipName)
                ? AnimationEditorSetting.ANIMATION_EDITOR_MESSAGE_DELETED + clipName
                : infoManager.getRefusal());
    }

    public boolean isClipNameAvailable(String localName) {
        return FileUtility.isValidFileName(localName, EditorSetting.NAME_INPUT_MAX_LENGTH)
                && !infoManager.hasDocument(InfoSetting.INFO_SCHEMA_ANIMATIONS, toSiblingName(localName));
    }

    public boolean isActiveClipName(String localName) {
        return activeAnimationDocumentInstance != null
                && toLocalName(activeAnimationDocumentInstance.getClipName()).equals(localName);
    }

    public String getActiveLocalName() {
        return activeAnimationDocumentInstance != null
                ? toLocalName(activeAnimationDocumentInstance.getClipName())
                : "";
    }

    private String toSiblingName(String localName) {

        if (activeAnimationDocumentInstance == null)
            return localName;

        String clipName = activeAnimationDocumentInstance.getClipName();
        int separator = clipName.lastIndexOf(InfoSetting.INFO_FOLDER_SEPARATOR);

        return separator == EngineSetting.INDEX_NOT_FOUND
                ? localName
                : clipName.substring(0, separator + InfoSetting.INFO_FOLDER_SEPARATOR.length()) + localName;
    }

    private String toLocalName(String clipName) {
        return clipName.substring(clipName.lastIndexOf(InfoSetting.INFO_FOLDER_SEPARATOR) + 1);
    }

    // Playback \\

    public void togglePlayback() {
        if (claimTimeline())
            recorderManager.togglePlayback();
    }

    void pause() {
        if (isPlaying())
            recorderManager.pause();
    }

    public void toStart() {
        setTime(0f);
    }

    public void toEnd() {
        setTime(getTimelineSpan());
    }

    public void stepFrame(int direction) {
        setTime(getTime() + direction / AnimationEditorSetting.ANIMATION_EDITOR_FRAME_RATE);
    }

    void setTime(float time) {

        if (!claimTimeline())
            return;

        float frameRate = AnimationEditorSetting.ANIMATION_EDITOR_FRAME_RATE;
        float snapped = Math.round(CharacterViewUtility.clamp(time, 0f, getTimelineSpan()) * frameRate) / frameRate;

        pause();
        recorderManager.seek(CharacterViewUtility.round(snapped));
        notifyChanged();
    }

    // Character \\

    public ObjectArrayList<String> getCharacterNames() {

        RigHandle rigHandle =
                activeAnimationDocumentInstance != null ? activeAnimationDocumentInstance.getRigHandle() : null;

        return rigHandle != null ? entityManager.getTemplateNamesForRig(rigHandle) : new ObjectArrayList<>();
    }

    public RigHandle getCharacterRig() {
        return characterName != null && entityManager.hasTemplate(characterName)
                ? entityManager.getEntityHandleFromTemplateName(characterName).getEntityData().getRaceData()
                        .getRigHandle()
                : null;
    }

    private void collectCharacterClips(ObjectArrayList<String> clipNames) {

        clipNames.clear();

        RigHandle rigHandle = getCharacterRig();

        if (rigHandle == null)
            return;

        ObjectArrayList<InfoEntryStruct> entries = infoManager.getEntries(InfoSetting.INFO_SCHEMA_ANIMATIONS);

        for (int i = 0; i < entries.size(); i++)
            if (rigHandle.getRigName().equals(ArpgUtility.getString(
                    entries.get(i).getArpg(), AnimationEditorSetting.ANIMATION_EDITOR_FIELD_RIG, "")))
                clipNames.add(entries.get(i).getEntryName());

        clipNames.sort(AnimationEditorManager::compareClipNames);
    }

    private static int compareClipNames(String first, String second) {

        int firstSplit = Math.max(0, first.lastIndexOf(CharacterEditorSetting.CHARACTER_VIEW_RESOURCE_SEPARATOR));
        int secondSplit = Math.max(0, second.lastIndexOf(CharacterEditorSetting.CHARACTER_VIEW_RESOURCE_SEPARATOR));
        int folder = String.CASE_INSENSITIVE_ORDER.compare(
                first.substring(0, firstSplit), second.substring(0, secondSplit));

        return folder != 0 ? folder : String.CASE_INSENSITIVE_ORDER.compare(first, second);
    }

    void cycleCharacter(int direction) {

        ObjectArrayList<String> characterNames = getCharacterNames();

        if (characterNames.isEmpty())
            return;

        int current = Math.max(0, characterNames.indexOf(characterName));

        setCharacter(characterNames.get(Math.floorMod(current + direction, characterNames.size())));
        notifyChanged();
    }

    private void setCharacter(String templateName) {

        this.characterName = templateName;
        openCharacterRace();
    }

    private void openCharacterRace() {
        if (characterName != null && entityManager.hasTemplate(characterName))
            characterEditorManager.openRace(entityManager.getEntityHandleFromTemplateName(characterName)
                    .getEntityData().getRaceData().getRaceName());
    }

    // Panel \\

    public void select(String key) {
        if (CharacterViewUtility.getKeyName(key).equals(AnimationEditorSetting.ANIMATION_EDITOR_KEY_CLIP))
            openClip(paletteClipNames.get(CharacterViewUtility.getKeyIndex(key)));
        else if (activeAnimationDocumentInstance != null)
            animationPropertyBranch.select(activeAnimationDocumentInstance, key);
    }

    public void step(String key, int direction) {
        if (claimTimeline())
            animationPropertyBranch.step(activeAnimationDocumentInstance, key, direction);
    }

    public void cycle(String key, int direction) {
        if (characterEditorManager.isBoneDisplayKey(key))
            characterEditorManager.cycleBoneDisplay(key, direction);
        else if (claimTimeline())
            animationPropertyBranch.cycle(activeAnimationDocumentInstance, key, direction);
    }

    public void act(String key) {
        if (claimTimeline())
            animationPropertyBranch.act(activeAnimationDocumentInstance, key);
    }

    public String getValueText(String key) {

        if (characterEditorManager.isBoneDisplayKey(key))
            return characterEditorManager.getValueText(key);

        return activeAnimationDocumentInstance != null
                ? animationPropertyBranch.getValueText(activeAnimationDocumentInstance, key)
                : "";
    }

    public boolean isValueValid(String key, String text) {
        return activeAnimationDocumentInstance != null
                && animationPropertyBranch.isValueValid(activeAnimationDocumentInstance, key, text);
    }

    public void setValue(String key, String text) {
        if (isValueValid(key, text) && claimTimeline())
            animationPropertyBranch.setValue(activeAnimationDocumentInstance, key, text);
    }

    public void buildClipRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        if (activeAnimationDocumentInstance != null)
            animationRowBranch.buildClipRows(activeAnimationDocumentInstance, rows);
    }

    public void buildPickRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        collectCharacterClips(paletteClipNames);
        animationRowBranch.buildPickRows(
                paletteClipNames,
                activeAnimationDocumentInstance != null ? activeAnimationDocumentInstance.getClipName() : null, rows);
    }

    public void buildPropertyRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        if (activeAnimationDocumentInstance != null)
            animationRowBranch.buildPropertyRows(activeAnimationDocumentInstance, rows);
    }

    public String getBoneName(int boneIndex) {
        return activeAnimationDocumentInstance.getRigHandle().getBone(boneIndex).getName();
    }

    public boolean isKeyedBone(int boneIndex) {
        return !activeAnimationDocumentInstance.getRigHandle().isSpringBone(boneIndex);
    }

    // Selection \\

    public void selectBone(int boneIndex) {

        if (activeAnimationDocumentInstance == null || !activeAnimationDocumentInstance.hasRig() || posing
                || boneIndex == selectedBoneIndex || boneIndex < 0
                || boneIndex >= activeAnimationDocumentInstance.getRigHandle().getBoneCount()
                || !isKeyedBone(boneIndex))
            return;

        this.selectedBoneIndex = boneIndex;

        if (isOnTimeline())
            recorderManager.selectBoneLayer(getBoneName(boneIndex));

        notifyChanged();
    }

    // Pose \\

    void requestPose(EditorTool editorTool) {
        this.requestedEditorTool = editorTool;
    }

    public EditorTool takePoseRequest() {

        EditorTool editorTool = requestedEditorTool;

        this.requestedEditorTool = null;

        return editorTool;
    }

    public void showPoseAmount(EditorTool editorTool, int axis, boolean own, float amount, String unit) {

        String text = editorTool.getLabel()
                + (axis != EngineSetting.INDEX_NOT_FOUND
                        ? CharacterEditorSetting.CHARACTER_VIEW_AMOUNT_GAP
                                + CharacterEditorSetting.CHARACTER_VIEW_AXIS_LABELS[axis]
                        : "")
                + (own ? AnimationEditorSetting.ANIMATION_EDITOR_AXIS_OWN : "")
                + CharacterEditorSetting.CHARACTER_VIEW_AMOUNT_GAP
                + CharacterViewUtility.formatNumber(amount) + unit;

        if (text.equals(poseAmountText))
            return;

        this.poseAmountText = text;
        notifyChanged();
    }

    public boolean beginPose() {

        if (getToolCanvas() == null || posing || !claimTimeline() || !isRecordingKeys())
            return false;

        pause();
        recorderManager.beginGesture();

        this.poseStart = animationPropertyBranch.samplePose(activeAnimationDocumentInstance, selectedBoneIndex);
        this.posing = true;

        return true;
    }

    public boolean beginChainPose(RigIkChainStruct rigIkChainStruct) {

        if (getToolCanvas() == null || posing || !claimTimeline() || !isRecordingKeys())
            return false;

        pause();
        recorderManager.beginGesture();

        chainPoseStarts[0] =
                animationPropertyBranch.samplePose(activeAnimationDocumentInstance, rigIkChainStruct.getRootBone());
        chainPoseStarts[1] =
                animationPropertyBranch.samplePose(activeAnimationDocumentInstance, rigIkChainStruct.getMiddleBone());
        this.posing = true;

        return true;
    }

    public void writeChainPose(RigIkChainStruct rigIkChainStruct, float[] rootPose, float[] middlePose) {

        if (!posing)
            return;

        poseBoneNames.clear();
        poseBoneNames.add(
                activeAnimationDocumentInstance.getRigHandle().getBone(rigIkChainStruct.getRootBone()).getName());
        poseBoneNames.add(
                activeAnimationDocumentInstance.getRigHandle().getBone(rigIkChainStruct.getMiddleBone()).getName());
        posePoses.clear();
        posePoses.add(rootPose);
        posePoses.add(middlePose);
        animationEditBranch.writeKeys(activeAnimationDocumentInstance, poseBoneNames, getTime(), posePoses);
    }

    public float[] getChainPoseStart(int link) {
        return chainPoseStarts[link];
    }

    public void writePose(float[] pose) {

        if (!posing)
            return;

        poseBoneNames.clear();
        poseBoneNames.add(activeAnimationDocumentInstance.getRigHandle().getBone(selectedBoneIndex).getName());
        posePoses.clear();
        posePoses.add(pose);
        animationEditBranch.writeKeys(activeAnimationDocumentInstance, poseBoneNames, getTime(), posePoses);
    }

    public void endPose() {

        if (!posing)
            return;

        this.posing = false;
        this.poseAmountText = null;
        recorderManager.endGesture();
        notifyChanged();
    }

    public void cancelPose() {

        if (!posing)
            return;

        this.posing = false;
        this.poseAmountText = null;
        recorderManager.cancelGesture();
        notifyChanged();
    }

    public float[] getPoseStart() {
        return poseStart;
    }

    // History \\

    public void undo() {
        if (!posing && claimTimeline())
            recorderManager.undo();
    }

    public void redo() {
        if (!posing && claimTimeline())
            recorderManager.redo();
    }

    // Clipboard \\

    void setClipboard(RigHandle rigHandle, ObjectArrayList<float[]> poses) {

        this.clipboardRigHandle = rigHandle;
        clipboardPoses.clear();
        clipboardPoses.addAll(poses);
        notifyChanged();
    }

    boolean hasClipboard(RigHandle rigHandle) {
        return clipboardRigHandle != null && clipboardRigHandle == rigHandle;
    }

    ObjectArrayList<float[]> getClipboardPoses() {
        return clipboardPoses;
    }

    // Status \\

    void notifyChanged() {
        revision++;
    }

    void setStatusMessage(String statusMessage) {

        this.statusMessage = statusMessage;
        editorMessageManager.report(statusMessage);
        notifyChanged();
    }

    // Accessible \\

    public AnimationDocumentInstance getActiveDocument() {
        return activeAnimationDocumentInstance;
    }

    public boolean hasActiveDocument() {
        return activeAnimationDocumentInstance != null;
    }

    ArpgObjectStruct getClipArpg() {

        InfoEntryStruct infoEntryStruct = infoManager.findEntry(
                InfoSetting.INFO_SCHEMA_ANIMATIONS,
                activeAnimationDocumentInstance.getClipName(),
                activeAnimationDocumentInstance.getClipName());

        return infoEntryStruct != null ? infoEntryStruct.getArpg() : null;
    }

    public int getSelectedBoneIndex() {
        return selectedBoneIndex;
    }

    public String getCharacterName() {
        return characterName;
    }

    public float getTime() {
        return isOnTimeline() ? Math.min(recorderManager.getPlayhead(), getTimelineSpan()) : 0f;
    }

    public boolean isPlaying() {
        return isOnTimeline() && recorderManager.getState() == RecorderState.PLAYING;
    }

    public float getTimelineSpan() {

        float duration = activeAnimationDocumentInstance != null ? activeAnimationDocumentInstance.getDuration() : 0f;

        return Math.max(duration, AnimationEditorSetting.ANIMATION_EDITOR_TIMELINE_MIN_SPAN);
    }

    public ToolCanvas getToolCanvas() {
        return activeAnimationDocumentInstance != null && activeAnimationDocumentInstance.hasRig()
                && characterName != null
                ? ToolCanvas.ANIMATION_POSE
                : null;
    }

    public EditorTool getPoseTool() {
        return toolManager.getTool(ToolCanvas.ANIMATION_POSE);
    }

    public boolean isGizmo() {
        return isSwitchOn(ToolOption.GIZMO);
    }

    public boolean isMotionPath() {
        return isSwitchOn(ToolOption.MOTION_PATH);
    }

    public int getGhostCount() {
        return Math.round(toolManager.getOption(ToolCanvas.ANIMATION_POSE, ToolOption.GHOSTS));
    }

    private boolean isSwitchOn(ToolOption toolOption) {
        return Math.round(toolManager.getOption(ToolCanvas.ANIMATION_POSE, toolOption))
                == ToolSetting.TOOL_OPTION_SWITCH_ON;
    }

    public FloatArrayList getSelectedKeyTimes() {
        return animationPropertyBranch.collectKeyTimes(getBoneName(selectedBoneIndex));
    }

    public int getRevision() {
        return revision;
    }

    public int getPaletteRevision() {
        return revision + infoManager.getRevision();
    }

    public String getStatusText() {

        statusStringBuilder.setLength(0);

        if (activeAnimationDocumentInstance == null)
            statusStringBuilder.append(AnimationEditorSetting.ANIMATION_EDITOR_STATUS_NO_CLIP);
        else
            appendDocumentStatus(statusStringBuilder);

        if (statusMessage != null)
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR).append(statusMessage);

        return statusStringBuilder.toString();
    }

    private void appendDocumentStatus(StringBuilder statusStringBuilder) {

        statusStringBuilder.append(activeAnimationDocumentInstance.getClipName());

        if (infoManager.isDocumentDirty(
                InfoSetting.INFO_SCHEMA_ANIMATIONS, activeAnimationDocumentInstance.getClipName()))
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_DIRTY_MARKER);

        statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR)
                .append(CharacterViewUtility.formatNumber(getTime()))
                .append(AnimationEditorSetting.ANIMATION_EDITOR_TIME_SEPARATOR)
                .append(CharacterViewUtility.formatNumber(activeAnimationDocumentInstance.getDuration()))
                .append(AnimationEditorSetting.ANIMATION_EDITOR_TIME_SUFFIX);
        statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR)
                .append(isPlaying()
                        ? AnimationEditorSetting.ANIMATION_EDITOR_STATUS_PLAYING
                        : AnimationEditorSetting.ANIMATION_EDITOR_STATUS_PAUSED);

        if (!activeAnimationDocumentInstance.hasRig())
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR)
                    .append(AnimationEditorSetting.ANIMATION_EDITOR_STATUS_NO_RIG);
        else if (characterName == null)
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR)
                    .append(AnimationEditorSetting.ANIMATION_EDITOR_STATUS_NO_CHARACTER);
        else if (poseAmountText != null)
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR).append(poseAmountText);
        else
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR)
                    .append(recorderManager.isAutoKeying()
                            ? AnimationEditorSetting.ANIMATION_EDITOR_STATUS_POSE_HINT
                            : AnimationEditorSetting.ANIMATION_EDITOR_STATUS_RECORD_HINT);

        if (activeAnimationDocumentInstance.hasPreviewError())
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR)
                    .append(CharacterEditorSetting.CHARACTER_VIEW_MESSAGE_PREVIEW_REFUSED)
                    .append(activeAnimationDocumentInstance.getPreviewError());
    }
}

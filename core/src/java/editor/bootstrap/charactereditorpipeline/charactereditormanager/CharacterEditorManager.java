package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.io.File;
import java.util.Arrays;
import java.util.Objects;

import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.appearance.AppearanceHandle;
import application.bootstrap.entitypipeline.feature.FeatureHandle;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemWornModelStruct;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.characterdocument.CharacterDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterBoneDisplay;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterBoneKind;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorElement;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorMode;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorPose;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorSelection;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorShape;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorSide;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorTransform;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterRegionStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterGroomInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterPaintCanvasInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterPaintStampStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterPartPlacementStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterStampStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterStrandStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.commandpipeline.command.CommandStruct;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.itemeditorpipeline.ItemEditorSetting;
import editor.bootstrap.layerspipeline.layers.LayerEdit;
import editor.bootstrap.stamppipeline.stamp.StampHandle;
import editor.bootstrap.stamppipeline.stampmanager.StampManager;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import editor.bootstrap.toolpipeline.ToolSetting;
import editor.bootstrap.toolpipeline.tool.TypedNumberStruct;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.toolpipeline.util.ToolOption;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

public class CharacterEditorManager extends ManagerPackage {

    /*
     * Owns the character editor's shared state — the open races, the active
     * one, the panel mode and selection, and how the preview stands, is
     * built and is colored, made as one of the race's genders at a time in
     * the model that gender requires. Races are ARPG entries owned by
     * InfoManager: selecting one there opens it here, as does selecting an
     * entity, which opens the race it is made of, or an item pattern, whose
     * parts are listed to be worked one at a time; every edit goes back
     * through it, and every change to an open race, made here or in the
     * Info Panel, rebuilds its preview live. The Mesh, Sculpt and Weights
     * modes edit the rigged mesh of the part picked — the body or a default
     * feature — with the tool options and the transform asked for held
     * here, and the Rig mode the rig the character is built on; each is a
     * tool canvas whose tool and options are ToolManager's: on the mesh and
     * the weights Select sweeps the brush over the vertices it selects,
     * each as much as the tip covers it, and on the mesh Move, Rotate and
     * Scale drag the selection, each vertex as far as it is selected; on
     * the sculpt every tool strokes the surface, on the weights the brush
     * strokes with BrushManager's brush in use, Brush drawing toward the
     * target weight, Erase toward none and Smooth blending between
     * neighbours, and on the rig the tools pick, drag, size, add and remove
     * bones; the Stamp mode joins body parts from the Stamps tab to the
     * body, their bones grafted onto the rig, and lays fur. Save and Revert
     * carry every open mesh's changes and the rig's with the race's. The
     * rig's spring chains — the hair's laid on the locks
     * its cards are found in — are previewed live on the modelling layers while
     * Preview Springs is on, the preview then playing the pose chosen and
     * travelling at its pace. The character worked on last is opened again
     * by the first character tab of the next session. Edits, previews, mesh files, selection,
     * geometry, sculpting, weights, the rig, hair locks, history, panel
     * values and panel rows each live in their own branch.
     */

    // Internal
    private InfoManager infoManager;
    private ToolManager toolManager;
    private MeshManager meshManager;
    private ItemDefinitionManager itemDefinitionManager;
    private CharacterEditBranch characterEditBranch;
    private CharacterPreviewBranch characterPreviewBranch;
    private CharacterLookBranch characterLookBranch;
    private CharacterColliderBranch characterColliderBranch;
    private CharacterPaintBranch characterPaintBranch;
    private CharacterPaintPropertyBranch characterPaintPropertyBranch;
    private CharacterBoneDisplayBranch characterBoneDisplayBranch;
    private CharacterUVBranch characterUVBranch;
    private CharacterControlBranch characterControlBranch;
    private CharacterClipBranch characterClipBranch;
    private CharacterPaintRowBranch characterPaintRowBranch;
    private CharacterPropertyBranch characterPropertyBranch;
    private CharacterRowBranch characterRowBranch;
    private CharacterHistoryBranch characterHistoryBranch;
    private CharacterMeshBranch characterMeshBranch;
    private CharacterSelectionBranch characterSelectionBranch;
    private CharacterWeightBranch characterWeightBranch;
    private CharacterSculptBranch characterSculptBranch;
    private CharacterShapeBranch characterShapeBranch;
    private CharacterMaskBranch characterMaskBranch;
    private CharacterReshapeBranch characterReshapeBranch;
    private CharacterTopologyBranch characterTopologyBranch;
    private CharacterEdgeBranch characterEdgeBranch;
    private CharacterGroomBranch characterGroomBranch;
    private CharacterCommandBranch characterCommandBranch;
    private CharacterRigBranch characterRigBranch;
    private CharacterRegionBranch characterRegionBranch;
    private CharacterPlacementBranch characterPlacementBranch;
    private CharacterGraftBranch characterGraftBranch;
    private CharacterWorkspaceBranch characterWorkspaceBranch;
    private CharacterFurBranch characterFurBranch;
    private CharacterStateBranch characterStateBranch;
    private StampManager stampManager;
    private EditorMessageManager editorMessageManager;

    // Palette
    private Object2ObjectOpenHashMap<String, CharacterDocumentInstance> raceName2CharacterDocument;
    private Object2ObjectOpenHashMap<String, CharacterDocumentInstance> modelName2CharacterDocument;
    private Object2ObjectOpenHashMap<String, CharacterDocumentInstance> itemPatternName2CharacterDocument;

    // Active
    private CharacterDocumentInstance activeCharacterDocumentInstance;
    private CharacterEditorMode mode;
    private int selectedBoneIndex;
    private int selectedAnchorIndex;

    // Gear
    private Object2ObjectOpenHashMap<String, ItemDefinitionHandle> previewGear;

    // Preview
    private CharacterEditorPose pose;
    private int poseClipIndex;
    private boolean springPreview;

    // Edit Pose
    private ObjectArrayList<Vector3> editPoseTurns;
    private boolean editPosed;
    private Vector3 restTurn;
    private int genderIndex;
    private float weightRatio;
    private Vector3 headProportion;
    private Object2IntOpenHashMap<String> colorName2ToneIndex;
    private float[] shapeValues;
    private float blink;

    // Mesh
    private String activePartKey;
    private CharacterRegionStruct characterRegionStruct;

    // Picked Region
    private String pickedRegionKey;
    private CharacterRegionStruct pickedCharacterRegionStruct;
    private int pickedRegionsRevision;
    private int regionPickRevision;
    private Object2ObjectOpenHashMap<String, CharacterEditorSide> regionKey2Side;
    private boolean proportional;
    private float proportionalRadius;
    private float snapStep;

    // Hidden Bones
    private ObjectOpenHashSet<String> hiddenBoneNames;

    // Parts
    private CharacterEditorShape partShape;
    private float partSize;
    private String partTextureName;

    // Transform
    private CharacterEditorTransform requestedTransform;
    private Vector3 requestedAxis;
    private boolean requestedAxisSet;

    // Weights
    private float weightTarget;

    // Strokes
    private boolean strokeMoved;
    private EditorTool strokeTool;

    // Scratch
    private ObjectArrayList<String> partKeys;
    private ObjectArrayList<CharacterMeshDocumentInstance> meshDocuments;

    // Status
    private String statusMessage;
    private String transformText;
    private String placementMessage;
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.characterEditBranch = create(CharacterEditBranch.class);
        this.characterPreviewBranch = create(CharacterPreviewBranch.class);
        this.characterLookBranch = create(CharacterLookBranch.class);
        this.characterPropertyBranch = create(CharacterPropertyBranch.class);
        this.characterRowBranch = create(CharacterRowBranch.class);
        this.characterHistoryBranch = create(CharacterHistoryBranch.class);
        this.characterMeshBranch = create(CharacterMeshBranch.class);
        create(CharacterModelBranch.class);
        this.characterWorkspaceBranch = create(CharacterWorkspaceBranch.class);
        this.characterSelectionBranch = create(CharacterSelectionBranch.class);
        this.characterWeightBranch = create(CharacterWeightBranch.class);
        this.characterSculptBranch = create(CharacterSculptBranch.class);
        this.characterShapeBranch = create(CharacterShapeBranch.class);
        this.characterMaskBranch = create(CharacterMaskBranch.class);
        this.characterReshapeBranch = create(CharacterReshapeBranch.class);
        create(CharacterBridgeBranch.class);
        this.characterTopologyBranch = create(CharacterTopologyBranch.class);
        this.characterEdgeBranch = create(CharacterEdgeBranch.class);
        this.characterGroomBranch = create(CharacterGroomBranch.class);
        create(CharacterSymmetryBranch.class);
        this.characterCommandBranch = create(CharacterCommandBranch.class);
        this.characterRigBranch = create(CharacterRigBranch.class);
        this.characterColliderBranch = create(CharacterColliderBranch.class);
        this.characterPaintBranch = create(CharacterPaintBranch.class);
        this.characterPaintPropertyBranch = create(CharacterPaintPropertyBranch.class);
        this.characterBoneDisplayBranch = create(CharacterBoneDisplayBranch.class);
        this.characterUVBranch = create(CharacterUVBranch.class);
        this.characterControlBranch = create(CharacterControlBranch.class);
        this.characterClipBranch = create(CharacterClipBranch.class);
        create(CharacterSliderBranch.class);
        this.characterPaintRowBranch = create(CharacterPaintRowBranch.class);
        create(CharacterMapBranch.class);
        create(CharacterRigPropertyBranch.class);
        create(CharacterRigRowBranch.class);
        create(CharacterMeshPropertyBranch.class);
        create(CharacterMeshRowBranch.class);
        create(CharacterPosePropertyBranch.class);
        this.characterRegionBranch = create(CharacterRegionBranch.class);
        create(CharacterDigitBranch.class);
        create(CharacterHairBranch.class);
        this.characterPlacementBranch = create(CharacterPlacementBranch.class);
        this.characterGraftBranch = create(CharacterGraftBranch.class);
        create(CharacterStampBranch.class);
        this.characterFurBranch = create(CharacterFurBranch.class);
        this.characterStateBranch = create(CharacterStateBranch.class);

        // Palette
        this.raceName2CharacterDocument = new Object2ObjectOpenHashMap<>();
        this.modelName2CharacterDocument = new Object2ObjectOpenHashMap<>();
        this.itemPatternName2CharacterDocument = new Object2ObjectOpenHashMap<>();

        // Active
        this.mode = CharacterEditorMode.APPEARANCE;
        this.selectedAnchorIndex = EngineSetting.INDEX_NOT_FOUND;

        // Gear
        this.previewGear = new Object2ObjectOpenHashMap<>();

        // Preview
        this.pose = CharacterEditorPose.REST;
        this.poseClipIndex = EngineSetting.INDEX_NOT_FOUND;

        // Edit Pose
        this.editPoseTurns = new ObjectArrayList<>();
        this.restTurn = new Vector3();
        this.weightRatio = CharacterEditorSetting.CHARACTER_VIEW_WEIGHT_RATIO;
        this.headProportion = new Vector3(1f, 1f, 1f);
        this.colorName2ToneIndex = new Object2IntOpenHashMap<>();
        colorName2ToneIndex.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.shapeValues = new float[0];

        // Mesh
        this.activePartKey = CharacterEditorSetting.CHARACTER_EDITOR_PART_BODY;
        this.pickedRegionsRevision = EngineSetting.INDEX_NOT_FOUND;
        this.regionKey2Side = new Object2ObjectOpenHashMap<>();
        this.proportionalRadius = CharacterEditorSetting.CHARACTER_EDITOR_MESH_RADIUS_DEFAULT;
        this.snapStep = CharacterEditorSetting.CHARACTER_EDITOR_MESH_SNAP_DEFAULT;

        // Hidden Bones
        this.hiddenBoneNames = new ObjectOpenHashSet<>();

        // Parts
        this.partShape = CharacterEditorShape.BOX;
        this.partSize = CharacterEditorSetting.CHARACTER_EDITOR_PART_SIZE_DEFAULT;

        // Transform
        this.requestedAxis = new Vector3();

        // Weights
        this.weightTarget = 1f;

        // Scratch
        this.partKeys = new ObjectArrayList<>();
        this.meshDocuments = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.toolManager = get(ToolManager.class);
        this.meshManager = get(MeshManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.stampManager = get(StampManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    @Override
    protected void awake() {

        this.characterRegionStruct = characterRegionBranch.getWholeRegion();
        this.pickedCharacterRegionStruct = characterRegionBranch.getWholeRegion();
        this.pickedRegionKey = pickedCharacterRegionStruct.getKey();
        infoManager.addSelectionListener(InfoSetting.INFO_SCHEMA_RACES, this::openEntry);
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_RACES, this::refreshEntry);
        infoManager.addDeleteListener(InfoSetting.INFO_SCHEMA_RACES, this::closeEntry);
        infoManager.addSelectionListener(InfoSetting.INFO_SCHEMA_ENTITIES, this::openEntityRace);
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_ENTITIES, this::openEntityRace);
        infoManager.addSelectionListener(InfoSetting.INFO_SCHEMA_ITEM_PATTERNS, this::openItemPattern);
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_ITEM_PATTERNS, this::refreshItemPattern);
        infoManager.addDeleteListener(InfoSetting.INFO_SCHEMA_ITEM_PATTERNS, this::closeItemPattern);
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_RIGS, characterRigBranch::refreshEntry);
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_BONE_CONTROLS, characterControlBranch::refreshEntry);
    }

    // Races \\

    void openLastCharacter() {
        if (activeCharacterDocumentInstance == null)
            characterStateBranch.restore();
    }

    private void keepCharacter() {
        if (activeCharacterDocumentInstance != null)
            characterStateBranch.save(activeCharacterDocumentInstance, genderIndex, pickedRegionKey);
    }

    private void openEntityRace(InfoEntryStruct entityInfoEntryStruct) {

        ArpgObjectStruct entityArpg = entityInfoEntryStruct.getArpg();

        if (ArpgUtility.hasString(entityArpg, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_RACE))
            openRace(entityArpg.get(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_RACE).getAsString());
    }

    public void openRace(String raceName) {

        InfoEntryStruct raceInfoEntryStruct = infoManager.findEntry(InfoSetting.INFO_SCHEMA_RACES, raceName, raceName);

        if (raceInfoEntryStruct != null)
            openEntry(raceInfoEntryStruct);
    }

    private void openEntry(InfoEntryStruct infoEntryStruct) {

        CharacterDocumentInstance characterDocumentInstance =
                raceName2CharacterDocument.get(infoEntryStruct.getEntryName());

        if (characterDocumentInstance == null) {
            characterDocumentInstance = create(CharacterDocumentInstance.class);
            characterDocumentInstance.constructor(infoEntryStruct.getEntryName());
            raceName2CharacterDocument.put(infoEntryStruct.getEntryName(), characterDocumentInstance);
            characterPreviewBranch.rebuild(characterDocumentInstance, infoEntryStruct.getArpg());
        }

        if (characterDocumentInstance != activeCharacterDocumentInstance)
            activate(characterDocumentInstance);
    }

    private void refreshEntry(InfoEntryStruct infoEntryStruct) {

        CharacterDocumentInstance characterDocumentInstance =
                raceName2CharacterDocument.get(infoEntryStruct.getEntryName());

        if (characterDocumentInstance == null)
            return;

        characterPreviewBranch.rebuild(characterDocumentInstance, infoEntryStruct.getArpg());

        if (characterDocumentInstance == activeCharacterDocumentInstance)
            resolveSelection();

        notifyChanged();
    }

    void rebuildActivePreview() {

        if (activeCharacterDocumentInstance == null)
            return;

        if (activeCharacterDocumentInstance.isModel()) {
            rebuildModelPreview(activeCharacterDocumentInstance);
            return;
        }

        InfoEntryStruct raceInfoEntryStruct = infoManager.findEntry(
                InfoSetting.INFO_SCHEMA_RACES,
                activeCharacterDocumentInstance.getRaceName(),
                activeCharacterDocumentInstance.getRaceName());

        if (raceInfoEntryStruct != null)
            refreshEntry(raceInfoEntryStruct);
    }

    private void closeEntry(InfoEntryStruct infoEntryStruct) {

        CharacterDocumentInstance characterDocumentInstance =
                raceName2CharacterDocument.remove(infoEntryStruct.getEntryName());

        if (characterDocumentInstance != null && characterDocumentInstance == activeCharacterDocumentInstance)
            activate(null);
    }

    // Item Patterns \\

    public void showItemPattern(String itemPatternName) {

        InfoEntryStruct itemPatternInfoEntryStruct =
                infoManager.findEntry(InfoSetting.INFO_SCHEMA_ITEM_PATTERNS, itemPatternName, itemPatternName);

        if (itemPatternInfoEntryStruct != null)
            openItemPattern(itemPatternInfoEntryStruct);
    }

    private void openItemPattern(InfoEntryStruct itemPatternInfoEntryStruct) {

        String itemPatternName = itemPatternInfoEntryStruct.getEntryName();
        CharacterDocumentInstance characterDocumentInstance = itemPatternName2CharacterDocument.get(itemPatternName);

        if (characterDocumentInstance == null) {

            characterDocumentInstance = characterWorkspaceBranch.openItemPattern(
                    itemPatternName, collectPartMeshNames(itemPatternInfoEntryStruct.getArpg()));

            if (characterDocumentInstance == null)
                return;

            itemPatternName2CharacterDocument.put(itemPatternName, characterDocumentInstance);
            rebuildModelPreview(characterDocumentInstance);
        }

        if (characterDocumentInstance != activeCharacterDocumentInstance)
            activate(characterDocumentInstance);
    }

    private void selectItemPart(String partMeshName) {

        if (!characterWorkspaceBranch.showItemPart(activeCharacterDocumentInstance, partMeshName)) {
            setStatusMessage(characterWorkspaceBranch.getRefusal());
            return;
        }

        rebuildModelPreview(activeCharacterDocumentInstance);
        activate(activeCharacterDocumentInstance);
    }

    private void refreshItemPattern(InfoEntryStruct itemPatternInfoEntryStruct) {

        CharacterDocumentInstance characterDocumentInstance =
                itemPatternName2CharacterDocument.get(itemPatternInfoEntryStruct.getEntryName());

        if (characterDocumentInstance == null)
            return;

        characterDocumentInstance.setPartMeshNames(collectPartMeshNames(itemPatternInfoEntryStruct.getArpg()));
        notifyChanged();
    }

    private void closeItemPattern(InfoEntryStruct itemPatternInfoEntryStruct) {

        CharacterDocumentInstance characterDocumentInstance =
                itemPatternName2CharacterDocument.remove(itemPatternInfoEntryStruct.getEntryName());

        if (characterDocumentInstance != null && characterDocumentInstance == activeCharacterDocumentInstance)
            activate(null);
    }

    private ObjectArrayList<String> collectPartMeshNames(ArpgObjectStruct itemPatternArpg) {

        ObjectArrayList<String> partMeshNames = new ObjectArrayList<>();
        ArpgArrayStruct partArray = itemPatternArpg.getAsArray(ItemSetting.ITEM_PATTERN_KEY_PARTS);

        for (int part = 0; part < partArray.size(); part++) {

            ArpgArrayStruct optionArray =
                    partArray.get(part).getAsObject().getAsArray(ItemSetting.ITEM_PATTERN_KEY_OPTIONS);

            for (int option = 0; option < optionArray.size(); option++) {

                String meshName = ArpgUtility.getString(
                        optionArray.get(option).getAsObject(), ItemSetting.ITEM_PATTERN_KEY_MESH, "");

                if (characterMeshBranch.hasMeshFile(meshName) && !partMeshNames.contains(meshName))
                    partMeshNames.add(meshName);
            }
        }

        return partMeshNames;
    }

    // Models \\

    public void newModel(String modelName, String rigName) {

        if (!isModelNameAvailable(modelName) || !isModelRig(rigName))
            return;

        if (!characterWorkspaceBranch.create(modelName, rigName)) {
            setStatusMessage(CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_NOT_WRITTEN + modelName);
            return;
        }

        openModel(modelName);
        setStatusMessage(CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_CREATED + modelName);
    }

    public boolean isModelNameAvailable(String modelName) {
        return characterWorkspaceBranch.isNameAvailable(modelName);
    }

    public boolean isModelRig(String rigName) {
        return characterWorkspaceBranch.isRig(rigName);
    }

    public void openModelFile(File file) {

        String modelName = characterWorkspaceBranch.toModelName(file);

        if (modelName == null) {
            setStatusMessage(EditorSetting.WORKSPACE_MESSAGE_OUTSIDE + characterWorkspaceBranch.getFolder().getPath());
            return;
        }

        openModel(modelName);
    }

    private void openModel(String modelName) {

        CharacterDocumentInstance characterDocumentInstance = modelName2CharacterDocument.get(modelName);

        if (characterDocumentInstance == null) {

            characterDocumentInstance = characterWorkspaceBranch.open(modelName);

            if (characterDocumentInstance == null) {
                setStatusMessage(characterWorkspaceBranch.getRefusal());
                return;
            }

            modelName2CharacterDocument.put(modelName, characterDocumentInstance);
            rebuildModelPreview(characterDocumentInstance);
        }

        activate(characterDocumentInstance);
        setStatusMessage(characterDocumentInstance.isBlank()
                ? CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_BLANK
                : CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_OPENED + modelName);
    }

    public boolean showWorkspaceModel(String modelName) {

        if (!modelName2CharacterDocument.containsKey(modelName) && !characterWorkspaceBranch.hasModel(modelName))
            return false;

        if (activeCharacterDocumentInstance == null
                || !modelName.equals(activeCharacterDocumentInstance.getModelName()))
            openModel(modelName);

        return true;
    }

    public void openBakedModel(String modelName, RiggedMeshStruct riggedMeshStruct) {

        CharacterDocumentInstance characterDocumentInstance = modelName2CharacterDocument.get(modelName);

        if (characterDocumentInstance == null || characterDocumentInstance.isBlank()) {

            if (!characterWorkspaceBranch.writeModel(modelName, riggedMeshStruct)) {
                setStatusMessage(characterWorkspaceBranch.getRefusal());
                return;
            }

            modelName2CharacterDocument.remove(modelName);
            openModel(modelName);
            return;
        }

        activate(characterDocumentInstance);

        CharacterMeshDocumentInstance characterMeshDocumentInstance = characterMeshBranch.open(
                characterMeshBranch.resolvePartMesh(
                        characterDocumentInstance, CharacterEditorSetting.CHARACTER_EDITOR_PART_BODY));

        if (characterMeshDocumentInstance == null) {
            setStatusMessage(CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_NOT_READ + modelName);
            return;
        }

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        characterMeshDocumentInstance.getMesh().set(riggedMeshStruct);

        if (characterMeshBranch.finishEdit(characterMeshDocumentInstance))
            setStatusMessage(CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_OPENED + modelName);
    }

    private void rebuildModelPreview(CharacterDocumentInstance characterDocumentInstance) {

        if (characterDocumentInstance.isBlank())
            return;

        characterPreviewBranch.rebuild(characterDocumentInstance, characterDocumentInstance.getTemplateArpg());

        if (characterDocumentInstance == activeCharacterDocumentInstance)
            resolveSelection();

        notifyChanged();
    }

    public File getModelFolder() {
        return characterWorkspaceBranch.getFolder();
    }

    public boolean isBlankModel() {
        return activeCharacterDocumentInstance != null && activeCharacterDocumentInstance.isBlank();
    }

    public void startModelBody() {

        StampHandle stampHandle = getActiveStamp();

        if (!isBlankModel() || stampHandle == null || !syncRig())
            return;

        if (stampHandle.hasPlug() || stampHandle.hasFur()) {
            setStatusMessage(CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_ROOT_ONLY);
            return;
        }

        CharacterPartPlacementStruct characterPartPlacementStruct = new CharacterPartPlacementStruct();

        characterPlacementBranch.resolveStart(stampHandle, characterPartPlacementStruct);

        if (characterPartPlacementStruct.getRefusal() != null) {
            setStatusMessage(characterPartPlacementStruct.getRefusal());
            return;
        }

        RiggedMeshStruct riggedMeshStruct = characterGraftBranch.startBody(characterPartPlacementStruct);

        if (riggedMeshStruct == null)
            return;

        disarmStamp();

        if (!characterWorkspaceBranch.writeBody(activeCharacterDocumentInstance, riggedMeshStruct)) {
            setStatusMessage(characterWorkspaceBranch.getRefusal());
            return;
        }

        rebuildModelPreview(activeCharacterDocumentInstance);
        setStatusMessage(CharacterEditorSetting.CHARACTER_STAMP_MESSAGE_PLACED + stampHandle.getDisplayName());
    }

    public boolean canImportModel() {

        if (activeCharacterDocumentInstance != null && activeCharacterDocumentInstance.isModel()
                && !activeCharacterDocumentInstance.isBlank() && !activeCharacterDocumentInstance.isItemPattern())
            return true;

        setStatusMessage(CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_IMPORT_MODEL);

        return false;
    }

    public boolean isImportRace(String raceName) {
        return canImportModel() && characterWorkspaceBranch.isImportRace(activeCharacterDocumentInstance, raceName);
    }

    public boolean isImportGender(String genderName) {
        return characterWorkspaceBranch.isImportGender(genderName);
    }

    public boolean isImportEntity(String entityName) {
        return characterWorkspaceBranch.isImportEntity(entityName);
    }

    public void importModel(String raceName, String genderName, String entityName) {

        if (!isImportRace(raceName) || !isImportGender(genderName) || !isImportEntity(entityName))
            return;

        saveActiveTemplate();

        String refusal =
                characterWorkspaceBranch.importModel(activeCharacterDocumentInstance, raceName, genderName, entityName);

        if (refusal != null) {
            setStatusMessage(refusal);
            return;
        }

        openRace(raceName);
        setStatusMessage(CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_IMPORTED + raceName);
    }

    public boolean isImportWorn(String itemName) {
        return canImportModel() && !isItemModel() && characterWorkspaceBranch.isImportWorn(itemName);
    }

    public boolean isImportWornGender(String genderName) {
        return genderName.isEmpty() || isImportGender(genderName);
    }

    public boolean isImportWornSide(String sideName) {
        return sideName.isEmpty() || characterWorkspaceBranch.isImportWornSide(sideName);
    }

    public void importWornModel(String itemName, String genderName, String sideName) {

        if (!isImportWorn(itemName) || !isImportWornGender(genderName) || !isImportWornSide(sideName))
            return;

        saveActiveTemplate();

        String refusal =
                characterWorkspaceBranch.importWorn(activeCharacterDocumentInstance, itemName, genderName, sideName);

        setStatusMessage(
                refusal != null ? refusal : CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_IMPORTED_WORN + itemName);
    }

    public boolean isItemModel() {
        return activeCharacterDocumentInstance != null && activeCharacterDocumentInstance.isModel()
                && !activeCharacterDocumentInstance.isBlank()
                && activeCharacterDocumentInstance.getModelName().startsWith(ItemEditorSetting.ITEM_BAKE_MODEL_FOLDER);
    }

    public String getImportItemName() {
        return characterWorkspaceBranch.findItemByMesh(ItemEditorSetting.ITEM_EDITOR_MESH_DIRECTORY
                + InfoSetting.INFO_FOLDER_SEPARATOR + getActiveModelStem());
    }

    public boolean isImportItem(String itemName) {
        return isItemModel() && characterWorkspaceBranch.isImportItem(itemName);
    }

    public void importItemModel(String itemName) {

        if (!isImportItem(itemName))
            return;

        saveActiveTemplate();

        String refusal = characterWorkspaceBranch.importItem(activeCharacterDocumentInstance, itemName);

        setStatusMessage(
                refusal != null ? refusal : CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_IMPORTED_ITEM + itemName);
    }

    void giveRigOfItsOwn() {

        if (activeCharacterDocumentInstance != null && activeCharacterDocumentInstance.isModel()) {
            moveModelToNewRig(true);
            return;
        }

        CharacterMeshDocumentInstance partCharacterMeshDocumentInstance = getActiveMeshDocument();
        RigHandle characterRigHandle =
                activeCharacterDocumentInstance != null ? activeCharacterDocumentInstance.getRigHandle() : null;

        if (partCharacterMeshDocumentInstance == null || characterRigHandle == null
                || activePartKey.equals(CharacterEditorSetting.CHARACTER_EDITOR_PART_BODY)
                || partCharacterMeshDocumentInstance.getMesh().getRigHandle() != characterRigHandle) {
            setStatusMessage(CharacterEditorSetting.CHARACTER_RIG_MESSAGE_OWN_RIG_PART);
            return;
        }

        String meshName = partCharacterMeshDocumentInstance.getMeshName();
        int folderEnd = meshName.lastIndexOf(InfoSetting.INFO_FOLDER_SEPARATOR);
        String folder = folderEnd > 0 ? FileUtility.getFileName(meshName.substring(0, folderEnd)) : "";
        String stem = FileUtility.getFileName(meshName);

        if (stem.endsWith(CharacterEditorSetting.CHARACTER_HAIR_MESH_SUFFIX))
            stem = stem.substring(0, stem.length() - CharacterEditorSetting.CHARACTER_HAIR_MESH_SUFFIX.length());

        String rigName = characterWorkspaceBranch.resolveNewRigName(folder.isEmpty()
                ? stem
                : folder + InfoSetting.INFO_FOLDER_SEPARATOR + stem);
        String refusal = characterWorkspaceBranch.writeFollowerRig(rigName, characterRigHandle);

        if (refusal != null) {
            setStatusMessage(refusal);
            return;
        }

        partCharacterMeshDocumentInstance.getSourceArpg().addProperty(
                CharacterEditorSetting.CHARACTER_MODEL_FIELD_RIG, rigName);

        if (!characterMeshBranch.save(partCharacterMeshDocumentInstance)) {
            setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_MESH_NOT_SAVED);
            return;
        }

        setStatusMessage(CharacterEditorSetting.CHARACTER_RIG_MESSAGE_OWN_RIG + rigName);
    }

    public void newModelRig() {
        moveModelToNewRig(false);
    }

    private void moveModelToNewRig(boolean follow) {

        if (activeCharacterDocumentInstance == null || !activeCharacterDocumentInstance.isModel()
                || activeCharacterDocumentInstance.isBlank() || activeCharacterDocumentInstance.isItemPattern()) {
            setStatusMessage(CharacterEditorSetting.CHARACTER_RIG_MESSAGE_NEW_MODEL_ONLY);
            return;
        }

        if (follow && activeCharacterDocumentInstance.getRigHandle().isFollower()) {
            setStatusMessage(
                    CharacterEditorSetting.CHARACTER_RIG_MESSAGE_OWN_RIG_ALREADY
                            + activeCharacterDocumentInstance.getRigHandle().getRigName());
            return;
        }

        saveActiveTemplate();

        String modelName = activeCharacterDocumentInstance.getModelName();
        String refusal = characterWorkspaceBranch.moveToNewRig(activeCharacterDocumentInstance, follow);

        if (refusal != null) {
            setStatusMessage(refusal);
            return;
        }

        modelName2CharacterDocument.remove(modelName);
        activate(null);
        openModel(modelName);

        if (activeCharacterDocumentInstance != null)
            setStatusMessage(
                    CharacterEditorSetting.CHARACTER_RIG_MESSAGE_NEW
                            + activeCharacterDocumentInstance.getRigHandle().getRigName());
    }

    public String getActiveModelStem() {
        return activeCharacterDocumentInstance != null && activeCharacterDocumentInstance.isModel()
                ? FileUtility.getFileName(activeCharacterDocumentInstance.getModelName())
                : "";
    }

    private void activate(CharacterDocumentInstance characterDocumentInstance) {

        characterSculptBranch.cancelTransform();

        this.activeCharacterDocumentInstance = characterDocumentInstance;
        this.selectedBoneIndex = 0;
        clearEditPose();
        this.selectedAnchorIndex = EngineSetting.INDEX_NOT_FOUND;
        this.activePartKey = CharacterEditorSetting.CHARACTER_EDITOR_PART_BODY;
        this.genderIndex = 0;
        this.requestedTransform = null;
        this.statusMessage = null;
        this.blink = 0f;
        colorName2ToneIndex.clear();
        Arrays.fill(shapeValues, Float.NaN);
        keepCharacter();
        notifyChanged();
    }

    private void resolveSelection() {

        if (!activeCharacterDocumentInstance.hasPreview())
            return;

        if (selectedBoneIndex >= getBoneRig().getBoneCount())
            this.selectedBoneIndex = 0;
    }

    public void saveActiveTemplate() {

        if (activeCharacterDocumentInstance == null)
            return;

        if (!saveDirtyMeshes()) {
            setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_MESH_NOT_SAVED);
            return;
        }

        if (!saveRigFile())
            return;

        if (!characterControlBranch.save() || !characterClipBranch.save()) {
            setStatusMessage(infoManager.getRefusal());
            return;
        }

        if (!characterPaintBranch.save()) {
            setStatusMessage(CharacterEditorSetting.CHARACTER_PAINT_MESSAGE_NOT_SAVED);
            return;
        }

        if (activeCharacterDocumentInstance.isModel()) {
            setStatusMessage(
                    CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_SAVED
                            + activeCharacterDocumentInstance.getModelName());
            return;
        }

        setStatusMessage(
                infoManager.saveDocument(InfoSetting.INFO_SCHEMA_RACES, activeCharacterDocumentInstance.getRaceName())
                        ? CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_SAVED
                                + activeCharacterDocumentInstance.getRaceName()
                        : infoManager.getRefusal());
    }

    public void revertActiveTemplate() {

        if (activeCharacterDocumentInstance == null)
            return;

        if (!activeCharacterDocumentInstance.isModel())
            infoManager.revertDocument(InfoSetting.INFO_SCHEMA_RACES, activeCharacterDocumentInstance.getRaceName());

        revertDirtyMeshes();
        revertRigFile();
        characterControlBranch.revert();
        characterClipBranch.revert();
        characterPaintBranch.revert();
        setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_REVERTED + getActiveDocumentName());
    }

    public void copyActiveTemplate(String localName) {

        if (activeCharacterDocumentInstance == null || !isTemplateNameAvailable(localName))
            return;

        if (activeCharacterDocumentInstance.isModel()) {
            setStatusMessage(CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_NOT_RACE);
            return;
        }

        characterEditBranch.copyTemplate(getTemplateArpg(), toSiblingName(localName));
        setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_COPIED + localName);
    }

    public void deleteActiveTemplate() {

        if (activeCharacterDocumentInstance == null)
            return;

        if (activeCharacterDocumentInstance.isModel()) {
            setStatusMessage(CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_NOT_RACE);
            return;
        }

        String raceName = activeCharacterDocumentInstance.getRaceName();

        setStatusMessage(infoManager.deleteDocument(InfoSetting.INFO_SCHEMA_RACES, raceName)
                ? CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_DELETED + raceName
                : infoManager.getRefusal());
    }

    public boolean isTemplateNameAvailable(String localName) {
        return activeCharacterDocumentInstance != null
                && FileUtility.isValidFileName(localName, EditorSetting.NAME_INPUT_MAX_LENGTH)
                && !infoManager.hasDocument(InfoSetting.INFO_SCHEMA_RACES, toSiblingName(localName));
    }

    public boolean isActiveTemplateName(String localName) {
        return activeCharacterDocumentInstance != null
                && toLocalName(activeCharacterDocumentInstance.getRaceName()).equals(localName);
    }

    public String getActiveLocalName() {
        return activeCharacterDocumentInstance != null
                ? toLocalName(activeCharacterDocumentInstance.getRaceName())
                : "";
    }

    private String toSiblingName(String localName) {

        String raceName = activeCharacterDocumentInstance.getRaceName();
        int separator = raceName.lastIndexOf(InfoSetting.INFO_FOLDER_SEPARATOR);

        return separator == EngineSetting.INDEX_NOT_FOUND
                ? localName
                : raceName.substring(0, separator + InfoSetting.INFO_FOLDER_SEPARATOR.length()) + localName;
    }

    private String toLocalName(String raceName) {
        return raceName.substring(raceName.lastIndexOf(InfoSetting.INFO_FOLDER_SEPARATOR) + 1);
    }

    // Modes \\

    public void setMode(CharacterEditorMode mode) {

        characterSculptBranch.cancelTransform();

        if (mode != this.mode)
            characterMeshBranch.endShapeEdits();

        this.mode = mode;
        this.requestedTransform = null;
        notifyChanged();
    }

    // Panel \\

    public void select(String key) {
        if (activeCharacterDocumentInstance != null)
            characterPropertyBranch.select(activeCharacterDocumentInstance, key);
    }

    public void step(String key, int direction) {
        if (isColorKey(key))
            characterPaintPropertyBranch.step(key, direction);
        else if (activeCharacterDocumentInstance != null)
            characterPropertyBranch.step(activeCharacterDocumentInstance, key, direction);
    }

    public void cycle(String key, int direction) {
        if (isBoneDisplayKey(key))
            cycleBoneDisplay(key, direction);
        else if (activeCharacterDocumentInstance != null)
            characterPropertyBranch.cycle(activeCharacterDocumentInstance, key, direction);
    }

    public void act(String key) {
        if (activeCharacterDocumentInstance != null)
            characterPropertyBranch.act(activeCharacterDocumentInstance, key);
    }

    public String getValueText(String key) {

        if (isColorKey(key))
            return characterPaintPropertyBranch.getValueText(key);

        if (isBoneDisplayKey(key))
            return characterBoneDisplayBranch.getValueText(key);

        return activeCharacterDocumentInstance != null
                ? characterPropertyBranch.getValueText(activeCharacterDocumentInstance, key)
                : "";
    }

    public boolean isValueValid(String key, String text) {

        if (isColorKey(key))
            return characterPaintPropertyBranch.isValueValid(key, text);

        return activeCharacterDocumentInstance != null
                && characterPropertyBranch.isValueValid(activeCharacterDocumentInstance, key, text);
    }

    public void setValue(String key, String text) {
        if (isColorKey(key))
            characterPaintPropertyBranch.setValue(key, text);
        else if (isValueValid(key, text))
            characterPropertyBranch.setValue(activeCharacterDocumentInstance, key, text);
    }

    private boolean isColorKey(String key) {

        String keyName = CharacterViewUtility.getKeyName(key);

        return keyName.equals(CharacterEditorSetting.CHARACTER_PAINT_KEY_COLOR)
                || keyName.equals(CharacterEditorSetting.CHARACTER_PAINT_KEY_HSB);
    }

    public void buildSettingRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        if (activeCharacterDocumentInstance != null)
            characterRowBranch.buildSettingRows(activeCharacterDocumentInstance, rows);
    }

    public void buildPickRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        if (activeCharacterDocumentInstance != null)
            characterRowBranch.buildPickRows(activeCharacterDocumentInstance, rows);
    }

    public void buildPropertyRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        if (activeCharacterDocumentInstance != null)
            characterRowBranch.buildPropertyRows(activeCharacterDocumentInstance, rows);
    }

    public void buildColorRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        characterPaintRowBranch.buildColorRows(rows);
    }

    public void buildMapRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        if (activeCharacterDocumentInstance != null)
            characterPaintRowBranch.buildMapRows(rows);
    }

    public float getPaintHSB(int index) {
        return characterPaintPropertyBranch.getHSB(index);
    }

    public void setPaintHSB(float hue, float saturation, float brightness) {
        if (!characterPaintBranch.isStroking())
            characterPaintPropertyBranch.setHSB(hue, saturation, brightness);
    }

    public float getPaintColor(int channel) {
        return characterPaintBranch.getColor(channel);
    }

    // Parts \\

    void selectPart(String partKey) {

        characterSculptBranch.cancelTransform();
        characterMeshBranch.endShapeEdits();

        if (activeCharacterDocumentInstance.isItemPattern()) {
            selectItemPart(partKey);
            return;
        }

        this.activePartKey = partKey;
        this.requestedTransform = null;
        notifyChanged();
    }

    // Regions \\

    public void pickRegion(CharacterRegionStruct pickedCharacterRegionStruct) {

        if (pickedCharacterRegionStruct == getPickedRegion())
            return;

        this.pickedCharacterRegionStruct = pickedCharacterRegionStruct;
        this.pickedRegionKey = pickedCharacterRegionStruct.getKey();
        regionPickRevision++;
        keepCharacter();
        notifyChanged();
    }

    public CharacterRegionStruct getWholeRegion() {
        return characterRegionBranch.getWholeRegion();
    }

    public CharacterRegionStruct getPickedRegion() {

        int regionsRevision = getRegionsRevision();

        if (regionsRevision != pickedRegionsRevision) {
            this.pickedRegionsRevision = regionsRevision;
            this.pickedCharacterRegionStruct = findRegion(pickedRegionKey);
            regionPickRevision++;
        }

        return pickedCharacterRegionStruct;
    }

    public int getRegionPickRevision() {

        getPickedRegion();

        return regionPickRevision;
    }

    public boolean isRegionShown(CharacterRegionStruct characterRegionStruct) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        return characterMeshDocumentInstance == null
                || !characterSelectionBranch.isRegionHidden(characterMeshDocumentInstance, characterRegionStruct);
    }

    public void toggleRegionShown(String regionKey) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();
        CharacterRegionStruct characterRegionStruct = findRegion(regionKey);

        if (characterMeshDocumentInstance == null || characterRegionStruct == null
                || characterSculptBranch.isTransforming())
            return;

        if (!characterSelectionBranch.setRegionHidden(
                characterMeshDocumentInstance, characterRegionStruct,
                !characterSelectionBranch.isRegionHidden(characterMeshDocumentInstance, characterRegionStruct)))
            return;

        characterMeshBranch.upload(characterMeshDocumentInstance);
        notifyRegionsShown();
    }

    void notifyRegionsShown() {

        regionPickRevision++;
        notifyChanged();
    }

    public void setRegion(CharacterRegionStruct characterRegionStruct) {

        if (characterRegionStruct != this.characterRegionStruct) {
            this.characterRegionStruct = characterRegionStruct;
            notifyChanged();
        }

        String partKey = resolveRegionPartKey(characterRegionStruct);

        if (!partKey.equals(activePartKey) && activeCharacterDocumentInstance != null
                && activeCharacterDocumentInstance.hasPreview()
                && characterMeshBranch.resolvePartMesh(activeCharacterDocumentInstance, partKey) != null)
            selectPart(partKey);
    }

    private String resolveRegionPartKey(CharacterRegionStruct characterRegionStruct) {

        if (characterRegionStruct.isWhole() || holdsPartKey(characterRegionStruct, activePartKey))
            return activePartKey;

        return characterRegionStruct.holdsBody()
                ? CharacterEditorSetting.CHARACTER_EDITOR_PART_BODY
                : ArpgUtility.toEnumName(characterRegionStruct.getFeatureSlot());
    }

    boolean holdsPartKey(CharacterRegionStruct characterRegionStruct, String partKey) {

        if (characterRegionStruct.isWhole())
            return true;

        if (partKey.equals(CharacterEditorSetting.CHARACTER_EDITOR_PART_BODY))
            return characterRegionStruct.holdsBody();

        return characterRegionStruct.holdsFeature()
                && partKey.equals(ArpgUtility.toEnumName(characterRegionStruct.getFeatureSlot()));
    }

    boolean isRegionPart(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterRegionStruct characterRegionStruct) {

        if (characterRegionStruct.isWhole())
            return true;

        CharacterMeshDocumentInstance activeCharacterMeshDocumentInstance = getActiveMeshDocument();

        return characterMeshDocumentInstance == activeCharacterMeshDocumentInstance
                && holdsPartKey(characterRegionStruct, activePartKey);
    }

    boolean isRegionFeatureOpen(CharacterRegionStruct characterRegionStruct) {
        return characterRegionStruct.holdsFeature()
                && activePartKey.equals(ArpgUtility.toEnumName(characterRegionStruct.getFeatureSlot()));
    }

    public float getRegionShare(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterRegionStruct characterRegionStruct,
            int vertexIndex) {
        return Math.max(
                characterRegionBranch.getShare(characterMeshDocumentInstance, characterRegionStruct, vertexIndex), 0f);
    }

    public boolean isInRegion(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterRegionStruct characterRegionStruct,
            int vertexIndex) {
        return characterRegionBranch.holds(characterMeshDocumentInstance, characterRegionStruct, vertexIndex);
    }

    public boolean isInRegion(CharacterMeshDocumentInstance characterMeshDocumentInstance, int vertexIndex) {
        return characterRegionBranch.holds(characterMeshDocumentInstance, characterRegionStruct, vertexIndex);
    }

    public boolean isRegionOpen(CharacterRegionStruct characterRegionStruct) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        return characterMeshDocumentInstance != null
                && isRegionPart(characterMeshDocumentInstance, characterRegionStruct);
    }

    public boolean isRigBoneInRegion(CharacterRegionStruct characterRegionStruct, int boneIndex) {
        return syncRig() && characterRegionBranch.holdsRigBone(characterRegionStruct, boneIndex);
    }

    public CharacterRegionStruct getRegion() {
        return characterRegionStruct;
    }

    public ObjectArrayList<CharacterRegionStruct> getRegions() {
        return characterRegionBranch.resolveRegions(resolveRegionRig());
    }

    public CharacterRegionStruct findRegion(String key) {
        return characterRegionBranch.findRegion(resolveRegionRig(), key);
    }

    public int getRegionsRevision() {

        characterRegionBranch.resolveRegions(resolveRegionRig());

        return characterRegionBranch.getRegionsRevision();
    }

    // Sides \\

    public boolean isSided(CharacterRegionStruct characterRegionStruct) {
        return characterRegionStruct.isSided();
    }

    public CharacterEditorSide getSide(CharacterRegionStruct characterRegionStruct) {
        return regionKey2Side.getOrDefault(characterRegionStruct.getKey(), CharacterEditorSide.LEFT);
    }

    void setSide(CharacterRegionStruct characterRegionStruct, CharacterEditorSide side) {

        if (getSide(characterRegionStruct) == side)
            return;

        regionKey2Side.put(characterRegionStruct.getKey(), side);
        notifyChanged();
    }

    public boolean isOnRegionSide(CharacterMeshDocumentInstance characterMeshDocumentInstance, int vertexIndex) {
        return !isSided(characterRegionStruct)
                || getSide(characterRegionStruct).holdsX(characterMeshDocumentInstance.getMesh().getX(vertexIndex));
    }

    public int getRegionFrameBone(CharacterRegionStruct characterRegionStruct, RigHandle rigHandle) {
        return characterRegionBranch.resolveFrameBone(characterRegionStruct, getSide(characterRegionStruct), rigHandle);
    }

    public boolean isBoneShown(CharacterRegionStruct characterRegionStruct, RigHandle rigHandle, int boneIndex) {
        return characterRegionBranch.holdsBone(characterRegionStruct, rigHandle, boneIndex)
                && (!characterRegionStruct.isSided()
                || getSide(characterRegionStruct).namesBone(rigHandle.getBone(boneIndex).getName()))
                && !isBoneHidden(rigHandle, boneIndex);
    }

    boolean isBoneHidden(RigHandle rigHandle, int boneIndex) {

        for (int bone = boneIndex; bone != EngineSetting.INDEX_NOT_FOUND;
                bone = rigHandle.getBone(bone).getParentIndex())
            if (hiddenBoneNames.contains(rigHandle.getBone(bone).getName()))
                return true;

        return false;
    }

    private boolean isRigBoneHidden(int boneIndex) {

        for (int bone = boneIndex; bone != EngineSetting.INDEX_NOT_FOUND; bone = characterRigBranch.getParent(bone))
            if (hiddenBoneNames.contains(characterRigBranch.getBoneName(bone)))
                return true;

        return false;
    }

    private String resolveEyeBoneName(String key, RigHandle rigHandle) {

        String keyName = CharacterViewUtility.getKeyName(key);
        int boneIndex = CharacterViewUtility.getKeyIndex(key);

        if (keyName.equals(CharacterEditorSetting.CHARACTER_RIG_KEY_BONE))
            return characterRigBranch.getBoneName(boneIndex);

        if (keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_BONE) && rigHandle != null)
            return rigHandle.getBone(boneIndex).getName();

        return null;
    }

    public boolean isBoneEyeOpen(String boneName) {
        return !hiddenBoneNames.contains(boneName);
    }

    public void toggleRowEye(String key) {

        RigHandle rigHandle = resolveRegionRig();
        String boneName = resolveEyeBoneName(key, rigHandle);

        if (boneName == null || characterSculptBranch.isTransforming())
            return;

        if (!hiddenBoneNames.remove(boneName))
            hiddenBoneNames.add(boneName);

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance != null && rigHandle != null && rigHandle.hasBone(boneName)
                && characterSelectionBranch.setCarriedHidden(
                        characterMeshDocumentInstance, rigHandle, rigHandle.getBoneIndex(boneName)))
            characterMeshBranch.upload(characterMeshDocumentInstance);

        notifyRegionsShown();
    }

    public boolean isRigBoneShown(CharacterRegionStruct characterRegionStruct, int boneIndex) {

        if (!isRigBoneInRegion(characterRegionStruct, boneIndex) || isRigBoneHidden(boneIndex))
            return false;

        return !isSided(characterRegionStruct)
                || getSide(characterRegionStruct).namesBone(characterRigBranch.getBoneName(boneIndex));
    }

    String getActiveRigName() {

        RigHandle rigHandle = resolveRegionRig();

        return rigHandle != null ? rigHandle.getRigName() : null;
    }

    private RigHandle resolveRegionRig() {
        return activeCharacterDocumentInstance != null ? activeCharacterDocumentInstance.getRigHandle() : null;
    }

    public CharacterMeshDocumentInstance getActiveMeshDocument() {

        if (activeCharacterDocumentInstance == null || !activeCharacterDocumentInstance.hasPreview())
            return null;

        MeshHandle meshHandle = characterMeshBranch.resolvePartMesh(activeCharacterDocumentInstance, activePartKey);

        if (meshHandle == null) {
            this.activePartKey = CharacterEditorSetting.CHARACTER_EDITOR_PART_BODY;
            meshHandle = characterMeshBranch.resolvePartMesh(activeCharacterDocumentInstance, activePartKey);
        }

        return characterMeshBranch.open(meshHandle);
    }

    CharacterMeshDocumentInstance getPartMeshDocument(String partKey) {
        return activeCharacterDocumentInstance != null
                ? characterMeshBranch.open(
                        characterMeshBranch.resolvePartMesh(activeCharacterDocumentInstance, partKey))
                : null;
    }

    public void collectWornMeshDocuments(ObjectArrayList<CharacterMeshDocumentInstance> documents) {

        documents.clear();

        if (activeCharacterDocumentInstance == null)
            return;

        partKeys.clear();
        characterMeshBranch.collectPartKeys(activeCharacterDocumentInstance, partKeys);

        for (int i = 0; i < partKeys.size(); i++) {

            CharacterMeshDocumentInstance characterMeshDocumentInstance = characterMeshBranch.open(
                    characterMeshBranch.resolvePartMesh(activeCharacterDocumentInstance, partKeys.get(i)));

            if (characterMeshDocumentInstance != null)
                documents.add(characterMeshDocumentInstance);
        }
    }

    // Vertices \\

    public void selectVertex(int vertexIndex, CharacterEditorSelection selection) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance != null && !characterSculptBranch.isTransforming())
            characterSelectionBranch.select(characterMeshDocumentInstance, vertexIndex, selection);
    }

    public void selectLoop(int vertexA, int vertexB, CharacterEditorSelection selection) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance != null && !characterSculptBranch.isTransforming())
            characterSelectionBranch.selectLoop(characterMeshDocumentInstance, vertexA, vertexB, selection);
    }

    public void selectRing(int faceIndex, int corner, CharacterEditorSelection selection) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance != null && !characterSculptBranch.isTransforming())
            characterEdgeBranch.selectRing(characterMeshDocumentInstance, faceIndex, corner, selection);
    }

    public void selectVertices(IntArrayList vertices, CharacterEditorSelection selection) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance != null && !characterSculptBranch.isTransforming())
            characterSelectionBranch.select(characterMeshDocumentInstance, vertices, selection);
    }

    // Transform \\

    void requestTransform(CharacterEditorTransform transform, Vector3 axis) {

        this.requestedTransform = transform;
        this.requestedAxisSet = axis != null;

        if (axis != null)
            requestedAxis.set(axis);
    }

    public CharacterEditorTransform takeTransformRequest() {

        CharacterEditorTransform transform = requestedTransform;

        this.requestedTransform = null;

        return transform;
    }

    public boolean hasRequestedAxis() {
        return requestedAxisSet;
    }

    public Vector3 getRequestedAxis() {
        return requestedAxis;
    }

    public boolean beginTransform(Matrix4[] skinningMatrices) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance == null || mode != CharacterEditorMode.MESH
                || !characterSculptBranch.beginTransform(
                        characterMeshDocumentInstance, isPosed() ? skinningMatrices : null))
            return false;

        notifyChanged();

        return true;
    }

    public boolean beginReshape(CharacterEditorTransform transform, Matrix4[] skinningMatrices) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance == null || mode != CharacterEditorMode.MESH
                || !characterSculptBranch.beginReshape(
                        characterMeshDocumentInstance, transform, isPosed() ? skinningMatrices : null))
            return false;

        notifyChanged();

        return true;
    }

    public void updateReshape(float amount) {
        if (characterReshapeBranch.isReshaping())
            characterReshapeBranch.reshape(amount);
    }

    public IntArrayList getSlideVertices() {
        return characterReshapeBranch.getSlideVertices();
    }

    public int getSlideRail(int index, boolean left) {
        return characterReshapeBranch.getRail(index, left);
    }

    public void showTransformAmount(CharacterEditorTransform transform, int axis, float amount, String unit) {

        String text = transform.getLabel()
                + (axis != EngineSetting.INDEX_NOT_FOUND
                ? CharacterEditorSetting.CHARACTER_VIEW_AMOUNT_GAP
                        + CharacterEditorSetting.CHARACTER_VIEW_AXIS_LABELS[axis]
                : "")
                + CharacterEditorSetting.CHARACTER_VIEW_AMOUNT_GAP
                + CharacterViewUtility.formatNumber(amount)
                + unit;

        if (text.equals(transformText))
            return;

        this.transformText = text;
        notifyChanged();
    }

    public void updateTransform(CharacterEditorTransform transform, Vector3 vector, float amount) {
        characterSculptBranch.updateTransform(transform, vector, amount);
    }

    public void confirmTransform() {
        characterSculptBranch.confirmTransform();
    }

    public void cancelTransform() {
        characterSculptBranch.cancelTransform();
    }

    private boolean refusePlayingPose() {

        if (!isPosePlaying())
            return false;

        setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_POSE_PLAYING);

        return true;
    }

    public boolean isTransforming() {
        return characterSculptBranch.isTransforming();
    }

    public boolean resolveGizmoPivot(Matrix4[] skinningMatrices, Vector3 pivot) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        return characterMeshDocumentInstance != null && mode == CharacterEditorMode.MESH
                && characterSculptBranch.resolveSelectionCenter(
                        characterMeshDocumentInstance, isPosed() ? skinningMatrices : null, pivot);
    }

    public Vector3 getTransformPivot() {
        return characterSculptBranch.getTransformPivot();
    }

    // Strokes \\

    public void beginStroke(
            CharacterEditorSelection selection,
            Matrix4[] skinningMatrices,
            boolean smoothing) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();
        EditorTool tool = toolManager.getTool(mode.getToolCanvas());

        this.strokeTool = smoothing ? EditorTool.SMOOTH : tool;

        if (characterMeshDocumentInstance == null)
            return;

        if (isSelectStroke())
            characterSelectionBranch.beginStroke(characterMeshDocumentInstance, selection);
        else if (tool == EditorTool.TOPOLOGY)
            characterTopologyBranch.beginStroke(characterMeshDocumentInstance);
        else if (tool == EditorTool.MASK)
            characterMaskBranch.beginStroke(characterMeshDocumentInstance, smoothing);
        else if (mode == CharacterEditorMode.SCULPT) {
            if (!refusePlayingPose())
                characterShapeBranch.beginStroke(characterMeshDocumentInstance, isPosed() ? skinningMatrices : null);
        }
        else
            characterWeightBranch.beginStroke(characterMeshDocumentInstance);
    }

    public void stroke(IntArrayList vertices, FloatArrayList strengths, CharacterStampStruct characterStampStruct) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance == null)
            return;

        if (characterSelectionBranch.isStroking()) {
            characterSelectionBranch.stroke(characterMeshDocumentInstance, vertices, strengths);
            return;
        }

        if (!characterMeshDocumentInstance.hasOpenStep())
            return;

        if (characterTopologyBranch.isStroking()) {
            characterTopologyBranch.stroke(characterMeshDocumentInstance, vertices, strengths, characterStampStruct);
            return;
        }

        if (characterMaskBranch.isStroking()) {
            characterMaskBranch.stroke(
                    characterMeshDocumentInstance, vertices, strengths, characterStampStruct.isInverted());
            return;
        }

        this.strokeMoved = true;

        if (mode == CharacterEditorMode.SCULPT) {
            characterShapeBranch.stroke(
                    characterMeshDocumentInstance, strokeTool, vertices, strengths, characterStampStruct);
            return;
        }

        if (strokeTool == EditorTool.SMOOTH) {
            characterWeightBranch.blur(characterMeshDocumentInstance, vertices, strengths);
            return;
        }

        characterWeightBranch.paint(
                characterMeshDocumentInstance, selectedBoneIndex, vertices, strengths,
                strokeTool == EditorTool.ERASE ? 0f : weightTarget);
    }

    public void showStroke() {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterTopologyBranch.isStroking() && characterTopologyBranch.apply())
            this.strokeMoved = true;

        if (!strokeMoved || characterMeshDocumentInstance == null)
            return;

        this.strokeMoved = false;
        characterMeshBranch.preview(characterMeshDocumentInstance);
    }

    // Edges \\

    public void applyEdgeTool(int faceIndex, int corner, boolean inverted) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance == null || !isEdgeTool())
            return;

        if (characterMeshDocumentInstance.isEditingShape()) {
            setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_TOPOLOGY_SHAPE);
            return;
        }

        switch (toolManager.getTool(mode.getToolCanvas())) {
            case FLIP_EDGE -> characterEdgeBranch.flip(characterMeshDocumentInstance, faceIndex, corner, inverted);
            default -> characterEdgeBranch.dissolveLoop(characterMeshDocumentInstance, faceIndex, corner);
        }
    }

    public boolean isLoopCutTool() {
        return isEdgeTool() && toolManager.getTool(mode.getToolCanvas()) == EditorTool.LOOP_CUT;
    }

    void leaveEdgeTool() {
        toolManager.selectTool(mode.getToolCanvas(), EditorTool.SELECT);
    }

    public boolean resolveCut(int faceIndex, int corner) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        return characterMeshDocumentInstance != null
                && characterEdgeBranch.resolveCut(characterMeshDocumentInstance, faceIndex, corner);
    }

    public IntArrayList getCutRungs() {
        return characterEdgeBranch.getRingRungs();
    }

    public float resolveCutShare(int cut, int cuts, float share) {
        return characterEdgeBranch.resolveCutShare(cut, cuts, share);
    }

    public void cutLoop(int faceIndex, int corner, float share, int cuts) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance == null)
            return;

        if (characterMeshDocumentInstance.isEditingShape())
            setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_TOPOLOGY_SHAPE);
        else
            characterEdgeBranch.cutLoop(characterMeshDocumentInstance, faceIndex, corner, share, cuts);
    }

    String getTopologyStatsText(CharacterMeshDocumentInstance characterMeshDocumentInstance) {
        return characterEdgeBranch.getStatsText(characterMeshDocumentInstance);
    }

    public void endStroke() {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        this.strokeMoved = false;

        if (characterSelectionBranch.isStroking()) {
            characterSelectionBranch.endStroke();
            return;
        }

        if (characterMeshDocumentInstance == null)
            return;

        if (characterTopologyBranch.isStroking())
            characterTopologyBranch.endStroke(characterMeshDocumentInstance);
        else if (characterMaskBranch.isStroking())
            characterMaskBranch.endStroke(characterMeshDocumentInstance);
        else if (mode == CharacterEditorMode.SCULPT)
            characterShapeBranch.endStroke(characterMeshDocumentInstance);
        else
            characterWeightBranch.endStroke(characterMeshDocumentInstance);
    }

    // Paint \\

    public boolean beginPaint() {

        if (!mode.paintsMaps() || getActiveMeshDocument() == null)
            return false;

        characterPaintBranch.beginStroke();
        return true;
    }

    public void paint(CharacterPaintStampStruct characterPaintStampStruct, EditorTool tool) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance != null)
            characterPaintBranch.stamp(
                    characterMeshDocumentInstance, characterPaintStampStruct, tool, getBrushStrength());
    }

    public void endPaint() {
        characterPaintBranch.endStroke();
    }

    public void fillPaint(int faceIndex) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (mode.paintsMaps() && characterMeshDocumentInstance != null)
            characterPaintBranch.fill(characterMeshDocumentInstance, faceIndex, getBrushStrength());
    }

    public void pickPaint(int faceIndex, float u, float v) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (mode.paintsMaps() && characterMeshDocumentInstance != null)
            characterPaintBranch.pick(characterMeshDocumentInstance, faceIndex, u, v);
    }

    public EditorTool getPaintTool() {
        return toolManager.getTool(ToolCanvas.CHARACTER_PAINT);
    }

    public CharacterPaintCanvasInstance getPaintCanvas() {
        return characterPaintPropertyBranch.getCanvas();
    }

    public void selectPaintLayer(int layerIndex) {
        characterPaintPropertyBranch.selectLayer(layerIndex);
    }

    public void togglePaintLayerVisible(int layerIndex) {
        characterPaintPropertyBranch.toggleLayerVisible(layerIndex);
    }

    public void editPaintLayers(LayerEdit edit) {
        characterPaintPropertyBranch.editLayers(edit);
    }

    public void renamePaintLayer(String layerName) {
        characterPaintPropertyBranch.renameLayer(layerName);
    }

    public String getPaintLayerName() {
        return characterPaintPropertyBranch.getLayerName();
    }

    public boolean canRenamePaintLayer() {
        return characterPaintPropertyBranch.canRenameLayer();
    }

    // UV \\

    public void collectUVFaces(IntArrayList faces) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance != null)
            characterUVBranch.collectShownFaces(characterMeshDocumentInstance, faces);
        else
            faces.clear();
    }

    public void pickUV(int faceIndex, int corner, CharacterEditorSelection mode) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance != null && !characterUVBranch.isTransforming())
            characterUVBranch.pick(characterMeshDocumentInstance, faceIndex, corner, mode);
    }

    public void boxSelectUV(float minU, float minV, float maxU, float maxV, CharacterEditorSelection mode) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance != null && !characterUVBranch.isTransforming())
            characterUVBranch.box(characterMeshDocumentInstance, minU, minV, maxU, maxV, mode);
    }

    public void clearUVSelection() {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance != null && !characterUVBranch.isTransforming())
            characterUVBranch.clearSelection(characterMeshDocumentInstance);
    }

    public boolean resolveUVBounds(Vector4 out) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        return characterMeshDocumentInstance != null
                && characterUVBranch.resolveSelectionBounds(characterMeshDocumentInstance, out);
    }

    public boolean beginUVTransform(CharacterEditorTransform transform, float u, float v) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance == null || characterUVBranch.isTransforming())
            return false;

        if (characterUVBranch.beginTransform(characterMeshDocumentInstance, transform, u, v))
            return true;

        setStatusMessage(CharacterEditorSetting.UV_MESSAGE_NO_CORNERS);

        return false;
    }

    public void updateUVTransform(
            float u,
            float v,
            int axis,
            boolean snap,
            TypedNumberStruct typedNumberStruct) {
        characterUVBranch.updateTransform(u, v, axis, snap, typedNumberStruct);
        setStatusMessage(transformText);
    }

    public void endUVTransform() {
        characterUVBranch.endTransform();
    }

    public void cancelUVTransform() {
        characterUVBranch.cancelTransform();
    }

    public EditorTool getUVTool() {
        return toolManager.getTool(ToolCanvas.UV_EDITOR);
    }

    // History \\

    public void undo() {

        if (mode.paintsMaps()) {
            reportHistory(!characterPaintBranch.isStroking() && characterPaintBranch.undo(), true);
            return;
        }

        if (mode == CharacterEditorMode.RIG) {
            reportHistory(syncRig() && characterRigBranch.undo(), true);
            return;
        }

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance == null || characterSculptBranch.isTransforming())
            return;

        boolean undone = characterHistoryBranch.undo(characterMeshDocumentInstance);

        if (undone)
            characterMeshBranch.upload(characterMeshDocumentInstance);

        reportHistory(undone, true);
    }

    public void redo() {

        if (mode.paintsMaps()) {
            reportHistory(!characterPaintBranch.isStroking() && characterPaintBranch.redo(), false);
            return;
        }

        if (mode == CharacterEditorMode.RIG) {
            reportHistory(syncRig() && characterRigBranch.redo(), false);
            return;
        }

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance == null || characterSculptBranch.isTransforming())
            return;

        boolean redone = characterHistoryBranch.redo(characterMeshDocumentInstance);

        if (redone)
            characterMeshBranch.upload(characterMeshDocumentInstance);

        reportHistory(redone, false);
    }

    private void reportHistory(boolean stepped, boolean back) {

        if (back)
            setStatusMessage(stepped
                    ? CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_UNDONE
                    : CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_NOTHING_TO_UNDO);
        else
            setStatusMessage(stepped
                    ? CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_REDONE
                    : CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_NOTHING_TO_REDO);
    }

    // Rig \\

    boolean syncRig() {

        characterRigBranch.sync(getBoneRig());

        return characterRigBranch.hasRig();
    }

    public RigHandle getBoneRig() {

        if (activeCharacterDocumentInstance == null)
            return null;

        RigHandle characterRigHandle = activeCharacterDocumentInstance.hasPreview()
                ? activeCharacterDocumentInstance.getPreviewData().getRigHandle()
                : activeCharacterDocumentInstance.getRigHandle();
        CharacterMeshDocumentInstance partCharacterMeshDocumentInstance = getActiveMeshDocument();
        RigHandle partRigHandle =
                partCharacterMeshDocumentInstance != null
                        ? partCharacterMeshDocumentInstance.getMesh().getRigHandle()
                        : null;

        return partRigHandle != null && partRigHandle.getLeaderRig() == characterRigHandle
                ? partRigHandle
                : characterRigHandle;
    }

    public void selectRigBone(int boneIndex) {

        if (syncRig() && !characterRigBranch.isGesturing())
            characterRigBranch.selectBone(boneIndex);
    }

    public boolean beginRigGesture() {
        return mode == CharacterEditorMode.RIG && syncRig()
                && (characterRigBranch.isGesturing() || characterRigBranch.beginGesture());
    }

    public void moveRigJoint(Vector3 worldMove) {

        if (characterRigBranch.isGesturing())
            characterRigBranch.moveGesture(worldMove, isMirror());
    }

    public void rotateRigBone(Matrix4 worldTurn) {

        if (characterRigBranch.isGesturing())
            characterRigBranch.rotateGesture(worldTurn, isMirror());
    }

    public void scaleRigBone(float factorX, float factorY, float factorZ) {

        if (characterRigBranch.isGesturing())
            characterRigBranch.scaleGesture(factorX, factorY, factorZ, isMirror());
    }

    public void endRigGesture() {
        characterRigBranch.endGesture();
    }

    public void cancelRigGesture() {
        characterRigBranch.cancelGesture();
    }

    public void addRigBone(Vector3 worldPoint) {

        if (syncRig() && !characterRigBranch.isGesturing() && !characterRigBranch.refuseShared())
            characterRigBranch.addBone(worldPoint);
    }

    public void removeRigBone(int boneIndex) {

        if (syncRig() && !characterRigBranch.isGesturing() && !characterRigBranch.refuseShared())
            characterRigBranch.removeBone(boneIndex);
    }

    void addRigBones(ObjectArrayList<String> names, ObjectArrayList<String> parents, float[] worldPoints) {

        if (syncRig() && !characterRigBranch.isGesturing())
            characterRigBranch.addBones(names, parents, worldPoints);
    }

    // Stamps \\

    public StampHandle getActiveStamp() {
        return stampManager.getActiveStamp();
    }

    public boolean armsStamp() {
        return mode.placesParts() && getActiveStamp() != null;
    }

    public boolean placesStamp() {
        return armsStamp() && activePartKey.equals(CharacterEditorSetting.CHARACTER_EDITOR_PART_BODY)
                && !isPosePlaying();
    }

    public EditorTool getModeTool() {
        return toolManager.getTool(mode.getToolCanvas());
    }

    public void disarmStamp() {
        stampManager.clearActiveStamp();
    }

    public int getAttachPointCount() {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (!placesStamp() || characterMeshDocumentInstance == null || !syncRig())
            return 0;

        characterPlacementBranch.sync(characterMeshDocumentInstance);

        return characterPlacementBranch.getAttachPointCount();
    }

    public void getAttachPoint(int attachPoint, Matrix4[] skinningMatrices, Vector3 out) {
        characterPlacementBranch.getShownAttachPoint(attachPoint, isPosed() ? skinningMatrices : null, out);
    }

    public boolean isLoopAttachPoint(int attachPoint) {
        return characterPlacementBranch.isLoopPoint(attachPoint);
    }

    public void resolvePlacement(
            int attachPoint,
            int faceIndex,
            Vector3 point,
            Vector3 normal,
            Matrix4 tilt,
            Matrix4[] skinningMatrices,
            CharacterPartPlacementStruct outCharacterPartPlacementStruct) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();
        StampHandle stampHandle = getActiveStamp();

        if (!placesStamp() || characterMeshDocumentInstance == null || stampHandle == null || !syncRig()) {
            outCharacterPartPlacementStruct.clear();
            return;
        }

        characterPlacementBranch.resolve(
                characterMeshDocumentInstance,
                stampHandle,
                attachPoint,
                faceIndex,
                point,
                normal,
                tilt,
                isPosed() ? skinningMatrices : null,
                outCharacterPartPlacementStruct);
    }

    public boolean placesTwin(CharacterPartPlacementStruct characterPartPlacementStruct) {
        return isMirror() && characterPartPlacementStruct.isShown() && !characterPartPlacementStruct.isRoot()
                && !characterPartPlacementStruct.getSide().isEmpty();
    }

    public void resolvePlacementTwin(
            CharacterPartPlacementStruct characterPartPlacementStruct,
            Matrix4[] skinningMatrices,
            CharacterPartPlacementStruct outCharacterPartPlacementStruct) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance != null)
            characterPlacementBranch.resolveTwin(
                    characterMeshDocumentInstance, characterPartPlacementStruct, isPosed() ? skinningMatrices : null,
                    outCharacterPartPlacementStruct);
    }

    public void resolveFurFrame(
            CharacterPartPlacementStruct characterPartPlacementStruct,
            int card,
            Matrix4[] skinningMatrices,
            Matrix4 out) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance == null) {
            out.set(characterPartPlacementStruct.getFurFrame(card));
            return;
        }

        characterFurBranch.resolveShownFrame(
                characterMeshDocumentInstance.getMesh(), characterPartPlacementStruct, card,
                isPosed() ? skinningMatrices : null, out);
    }

    public void placeStamp(
            CharacterPartPlacementStruct characterPartPlacementStruct,
            CharacterPartPlacementStruct twinCharacterPartPlacementStruct) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance == null || !characterPartPlacementStruct.isValid()
                || twinCharacterPartPlacementStruct != null && !twinCharacterPartPlacementStruct.isValid() || !syncRig()
                || characterRigBranch.isGesturing())
            return;

        characterSculptBranch.cancelTransform();
        characterMeshBranch.endShapeEdits();

        if (characterPartPlacementStruct.getStampHandle().hasFur())
            characterFurBranch.lay(
                    characterMeshDocumentInstance, characterPartPlacementStruct, twinCharacterPartPlacementStruct);
        else
            characterGraftBranch.place(
                    characterMeshDocumentInstance, characterPartPlacementStruct, twinCharacterPartPlacementStruct);

        disarmStamp();
    }

    public void showPlacementMessage(String message) {

        if (Objects.equals(message, placementMessage))
            return;

        boolean showing = placementMessage != null && placementMessage.equals(statusMessage);

        this.placementMessage = message;

        if (message != null)
            setStatusMessage(message);
        else if (showing)
            setStatusMessage(null);
    }

    // Digits \\

    void rigDigits() {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (!characterRegionStruct.holdsBody() || characterMeshDocumentInstance == null
                || !isRegionPart(characterMeshDocumentInstance, characterRegionStruct)) {
            setStatusMessage(CharacterEditorSetting.CHARACTER_RIG_MESSAGE_NO_REGION);
            return;
        }

        if (syncRig() && !characterRigBranch.isGesturing())
            characterRigBranch.addDigits(characterMeshDocumentInstance.getMesh(), characterRegionStruct);
    }

    void weighDigits(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        if (!characterRegionStruct.holdsBody() || !isRegionPart(characterMeshDocumentInstance, characterRegionStruct)) {
            setStatusMessage(CharacterEditorSetting.CHARACTER_RIG_MESSAGE_NO_REGION);
            return;
        }

        if (!characterWeightBranch.weighDigits(characterMeshDocumentInstance, characterRegionStruct))
            setStatusMessage(CharacterEditorSetting.CHARACTER_RIG_MESSAGE_UNRIGGED);
    }

    // Hair \\

    void rigHairLocks() {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (!characterRegionStruct.isRootPinned() || characterMeshDocumentInstance == null
                || !isRegionPart(characterMeshDocumentInstance, characterRegionStruct)) {
            setStatusMessage(CharacterEditorSetting.CHARACTER_RIG_MESSAGE_HAIR_REGION);
            return;
        }

        if (!characterMeshDocumentInstance.getMesh().getRigHandle().isFollower()) {
            setStatusMessage(CharacterEditorSetting.CHARACTER_RIG_MESSAGE_HAIR_OWN_RIG);
            return;
        }

        if (syncRig() && !characterRigBranch.isGesturing())
            characterRigBranch.addHairLocks(characterMeshDocumentInstance.getMesh());
    }

    void weighHairLocks(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        if (!characterRegionStruct.isRootPinned()
                || !isRegionPart(characterMeshDocumentInstance, characterRegionStruct)) {
            setStatusMessage(CharacterEditorSetting.CHARACTER_RIG_MESSAGE_HAIR_REGION);
            return;
        }

        if (!characterWeightBranch.weighLocks(characterMeshDocumentInstance))
            setStatusMessage(CharacterEditorSetting.CHARACTER_RIG_MESSAGE_HAIR_UNRIGGED);
    }

    // Grooming \\

    public CharacterGroomInstance getGroom() {
        return characterGroomBranch.getGroom();
    }

    public int getGroomRevision() {
        return characterGroomBranch.getRevision();
    }

    public EditorTool getHairTool() {
        return toolManager.getTool(ToolCanvas.CHARACTER_HAIR);
    }

    public void beginHairDraw(Vector3 point, Vector3 normal, int faceIndex) {

        startHair();
        characterGroomBranch.beginDraw(point, normal, resolveRootBone(faceIndex), getHairWidth());
    }

    public void extendHairDraw(Vector3 point, Matrix4[] skinningMatrices) {
        characterGroomBranch.extendDraw(point, isPosed() ? skinningMatrices : null);
    }

    public void endHairDraw() {
        characterGroomBranch.endDraw(isMirror());
    }

    public boolean isDrawingHair() {
        return characterGroomBranch.isDrawing();
    }

    public void placeHairStrand(Vector3 point, Vector3 normal, int faceIndex) {

        startHair();
        characterGroomBranch.place(
                point,
                normal,
                resolveRootBone(faceIndex),
                toolManager.getOption(ToolCanvas.CHARACTER_HAIR, ToolOption.LENGTH)
                        * CharacterEditorSetting.CHARACTER_HAIR_LENGTH_UNIT,
                getHairWidth(),
                isMirror());
    }

    private void startHair() {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterGroomBranch.hasGroom() || characterMeshDocumentInstance == null)
            return;

        characterGroomBranch.start(characterMeshDocumentInstance.getMesh().getRigHandle().getRigName());
        setStatusMessage(CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_MADE + characterGroomBranch.getGroomName());
    }

    public void pickHairMaterial(int strandIndex) {
        characterGroomBranch.pickMaterial(strandIndex);
    }

    public void beginHairStroke(CharacterEditorSelection selection) {

        if (!refuseNoGroom())
            characterGroomBranch.beginStroke(isMirror(), getHairTool() == EditorTool.SELECT ? selection : null);
    }

    public void strokeHair(
            IntArrayList strands,
            IntArrayList points,
            FloatArrayList weights,
            Vector3 drag,
            Matrix4[] skinningMatrices) {
        characterGroomBranch.stroke(getHairTool(), strands, points, weights, drag, isPosed() ? skinningMatrices : null);
    }

    public Matrix4 resolveStrandSkinning(CharacterStrandStruct characterStrandStruct, Matrix4[] skinningMatrices) {
        return characterGroomBranch.resolveSkinning(characterStrandStruct, isPosed() ? skinningMatrices : null);
    }

    public void endHairStroke() {
        characterGroomBranch.endStroke();
    }

    void takeHairFromWorn() {

        String partKey = ArpgUtility.toEnumName(FeatureSlot.HAIR);
        CharacterMeshDocumentInstance characterMeshDocumentInstance =
                activeCharacterDocumentInstance != null
                        ? characterMeshBranch.open(
                                characterMeshBranch.resolvePartMesh(activeCharacterDocumentInstance, partKey))
                        : null;

        if (characterMeshDocumentInstance == null) {
            setStatusMessage(CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_NO_WORN);
            return;
        }

        FeatureHandle featureHandle = activeCharacterDocumentInstance.getPreviewData().getAppearanceData()
                .getStartingFeature(getPreviewGenderID(), FeatureSlot.HAIR);

        characterGroomBranch.takeFromWorn(characterMeshDocumentInstance.getMesh(), featureHandle.getFeatureName());
    }

    private float getHairWidth() {
        return toolManager.getOption(ToolCanvas.CHARACTER_HAIR, ToolOption.WIDTH)
                * CharacterEditorSetting.CHARACTER_HAIR_WIDTH_UNIT;
    }

    private boolean refuseNoGroom() {

        if (characterGroomBranch.hasGroom())
            return false;

        setStatusMessage(CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_NO_GROOM);
        return true;
    }

    private String resolveRootBone(int faceIndex) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance == null || faceIndex == EngineSetting.INDEX_NOT_FOUND)
            return CharacterEditorSetting.CHARACTER_HAIR_DEFAULT_BONE;

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int vertexIndex = riggedMeshStruct.getFaceVertex(faceIndex, 0);
        int heaviest = EngineSetting.INDEX_NOT_FOUND;
        float most = 0f;

        for (int i = 0; i < riggedMeshStruct.getInfluenceCount(vertexIndex); i++)
            if (riggedMeshStruct.getInfluenceWeight(vertexIndex, i) > most) {
                most = riggedMeshStruct.getInfluenceWeight(vertexIndex, i);
                heaviest = riggedMeshStruct.getInfluenceBone(vertexIndex, i);
            }

        return heaviest != EngineSetting.INDEX_NOT_FOUND
                ? riggedMeshStruct.getRigHandle().getBone(heaviest).getName()
                : CharacterEditorSetting.CHARACTER_HAIR_DEFAULT_BONE;
    }

    // Hair Files \\

    public File getHairFolder() {
        return characterGroomBranch.getFolder();
    }

    public File getHairExportFolder() {
        return characterGroomBranch.getExportFolder();
    }

    public boolean isHairNameAvailable(String name) {
        return characterGroomBranch.isNameAvailable(name);
    }

    public void newHair(String name, String rigName) {

        if (characterGroomBranch.create(name, rigName))
            setStatusMessage(CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_MADE + name);
        else
            setStatusMessage(CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_NOT_WRITTEN + name);
    }

    public void openHairFile(File file) {
        setStatusMessage(characterGroomBranch.open(file)
                ? CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_OPENED + characterGroomBranch.getGroomName()
                : characterGroomBranch.getRefusal());
    }

    public void saveHair() {

        if (refuseNoGroom())
            return;

        setStatusMessage(characterGroomBranch.save()
                ? CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_SAVED + characterGroomBranch.getGroomName()
                : characterGroomBranch.getRefusal());
    }

    public void revertHair() {

        if (refuseNoGroom())
            return;

        setStatusMessage(characterGroomBranch.revert()
                ? CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_REVERTED + characterGroomBranch.getGroomName()
                : characterGroomBranch.getRefusal());
    }

    public void undoHair() {
        setStatusMessage(characterGroomBranch.undo()
                ? CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_UNDONE
                : CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_NOTHING_TO_UNDO);
    }

    public void redoHair() {
        setStatusMessage(characterGroomBranch.redo()
                ? CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_REDONE
                : CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_NOTHING_TO_REDO);
    }

    public void exportHair() {

        if (!characterGroomBranch.export())
            setStatusMessage(characterGroomBranch.getRefusal());
    }

    public boolean isHairFeatureName(String featureName) {
        return characterGroomBranch.isFeatureName(featureName);
    }

    public String getHairFeatureDefault() {
        return characterGroomBranch.getDefaultFeatureName();
    }

    public void importHair(File file, String featureName, boolean springs) {

        String meshName = characterGroomBranch.importExport(file, featureName);

        if (meshName == null) {
            setStatusMessage(characterGroomBranch.getRefusal());
            return;
        }

        boolean loaded = meshManager.hasMesh(meshName);
        MeshHandle meshHandle = meshManager.getMeshHandleFromMeshName(meshName);
        CharacterMeshDocumentInstance characterMeshDocumentInstance = characterMeshBranch.open(meshHandle);

        if (loaded && characterMeshDocumentInstance != null)
            characterMeshBranch.revert(characterMeshDocumentInstance);

        if (springs && characterMeshDocumentInstance != null) {

            if (!meshHandle.getRigHandle().isFollower()) {
                setStatusMessage(CharacterEditorSetting.CHARACTER_RIG_MESSAGE_HAIR_OWN_RIG);
                return;
            }

            characterRigBranch.sync(meshHandle.getRigHandle());
            characterGroomBranch.laySprings(characterMeshDocumentInstance);
            saveRigFile();
        }

        setStatusMessage(CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_IMPORTED + featureName);
    }

    void toggleSpringPreview() {

        this.springPreview = !springPreview;
        setStatusMessage(springPreview
                ? CharacterEditorSetting.CHARACTER_RIG_MESSAGE_PREVIEW_ON
                : CharacterEditorSetting.CHARACTER_RIG_MESSAGE_PREVIEW_OFF);
    }

    void saveRig() {

        if (saveRigFile())
            setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_SAVED + characterRigBranch.getRigName());
    }

    void revertRig() {

        revertRigFile();
        setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_REVERTED + characterRigBranch.getRigName());
    }

    private boolean saveRigFile() {

        characterRigBranch.endGesture();

        return !syncRig() || characterRigBranch.save();
    }

    private void revertRigFile() {

        characterRigBranch.cancelGesture();

        if (syncRig())
            characterRigBranch.revert();
    }

    // Mesh Files \\

    void saveMesh(CharacterMeshDocumentInstance characterMeshDocumentInstance) {
        setStatusMessage(characterMeshBranch.save(characterMeshDocumentInstance)
                ? CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_SAVED + characterMeshDocumentInstance.getMeshName()
                : CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_MESH_NOT_SAVED);
    }

    void revertMesh(CharacterMeshDocumentInstance characterMeshDocumentInstance) {
        setStatusMessage(characterMeshBranch.revert(characterMeshDocumentInstance)
                ? CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_REVERTED + characterMeshDocumentInstance.getMeshName()
                : CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_MESH_NOT_REVERTED);
    }

    private boolean saveDirtyMeshes() {

        boolean saved = true;

        characterSculptBranch.confirmTransform();
        meshDocuments.clear();
        characterMeshBranch.collectDirtyDocuments(meshDocuments);

        for (int i = 0; i < meshDocuments.size(); i++)
            saved &= characterMeshBranch.save(meshDocuments.get(i));

        return saved;
    }

    private void revertDirtyMeshes() {

        characterSculptBranch.cancelTransform();
        meshDocuments.clear();
        characterMeshBranch.collectDirtyDocuments(meshDocuments);

        for (int i = 0; i < meshDocuments.size(); i++)
            characterMeshBranch.revert(meshDocuments.get(i));
    }

    // Options \\

    void setProportional(boolean proportional) {

        this.proportional = proportional;
        notifyChanged();
    }

    void setProportionalRadius(float proportionalRadius) {

        this.proportionalRadius = proportionalRadius;
        notifyChanged();
    }

    public void resizeProportional(float steps) {

        float wheelFactor = (float) Math.pow(CharacterEditorSetting.CHARACTER_EDITOR_MESH_RADIUS_WHEEL_FACTOR, steps);

        setProportionalRadius(
                CharacterViewUtility.clamp(
                        proportionalRadius * wheelFactor,
                        CharacterEditorSetting.CHARACTER_EDITOR_MESH_RADIUS_MIN,
                        CharacterEditorSetting.CHARACTER_EDITOR_MESH_RADIUS_MAX));
        characterSculptBranch.resizeProportional();
    }

    void setSnapStep(float snapStep) {

        this.snapStep = snapStep;
        notifyChanged();
    }

    void setPartShape(CharacterEditorShape partShape) {

        this.partShape = partShape;
        notifyChanged();
    }

    void setPartSize(float partSize) {

        this.partSize = partSize;
        notifyChanged();
    }

    void setPartTextureName(String partTextureName) {

        this.partTextureName = partTextureName;
        notifyChanged();
    }

    void setWeightTarget(float weightTarget) {

        this.weightTarget = weightTarget;
        notifyChanged();
    }

    // Selection \\

    void selectBone(int boneIndex) {

        this.selectedBoneIndex = boneIndex;
        characterRigBranch.followBone(getSelectedBoneName());
        notifyChanged();
    }

    void followRigBone(String boneName) {

        RigHandle rigHandle = getBoneRig();

        if (rigHandle != null && rigHandle.hasBone(boneName))
            this.selectedBoneIndex = rigHandle.getBoneIndex(boneName);
    }

    void selectAnchor(int anchorIndex) {

        this.selectedAnchorIndex = anchorIndex;
        notifyChanged();
    }

    // Gear \\

    void stepGear(String boxName, int direction) {

        RigHandle rigHandle = activeCharacterDocumentInstance != null && activeCharacterDocumentInstance.hasPreview()
                ? activeCharacterDocumentInstance.getPreviewData().getRigHandle()
                : null;
        EquipmentBoxStruct equipmentBoxStruct = findPreviewBox(boxName);

        if (rigHandle == null || equipmentBoxStruct == null)
            return;

        ObjectArrayList<ItemDefinitionHandle> items = itemDefinitionManager.getItemHandles();
        ItemDefinitionHandle currentItemDefinitionHandle = previewGear.get(boxName);
        int start = currentItemDefinitionHandle != null ? items.indexOf(currentItemDefinitionHandle) : items.size();
        short genderID = getPreviewGenderID();

        for (int step = 1; step <= items.size(); step++) {

            int index = Math.floorMod(start + step * direction, items.size() + 1);
            ItemDefinitionHandle itemDefinitionHandle = index < items.size() ? items.get(index) : null;

            if (itemDefinitionHandle == null
                    || fitsBox(itemDefinitionHandle, equipmentBoxStruct)
                            && itemDefinitionHandle.getWornModel(
                                    rigHandle, genderID, equipmentBoxStruct.getEquipmentSide()) != null) {
                previewGear.put(boxName, itemDefinitionHandle);
                notifyChanged();
                return;
            }
        }
    }

    private boolean fitsBox(ItemDefinitionHandle itemDefinitionHandle, EquipmentBoxStruct equipmentBoxStruct) {
        return itemDefinitionHandle.hasFit()
                && itemDefinitionHandle.getFitHandle().findOption(equipmentBoxStruct.getSlotMask()) != null;
    }

    private EquipmentBoxStruct findPreviewBox(String boxName) {

        EquipmentBoxStruct[] equipmentBoxes = getPreviewBoxes();

        for (int i = 0; i < equipmentBoxes.length; i++)
            if (equipmentBoxes[i].getBoxName().equals(boxName))
                return equipmentBoxes[i];

        return null;
    }

    EquipmentBoxStruct[] getPreviewBoxes() {
        return activeCharacterDocumentInstance != null && activeCharacterDocumentInstance.hasPreview()
                ? activeCharacterDocumentInstance.getPreviewData().getEquipmentBoxes()
                : new EquipmentBoxStruct[0];
    }

    public ItemDefinitionHandle getPreviewGear(String boxName) {
        return previewGear.get(boxName);
    }

    ItemWornModelStruct resolvePreviewWornModel(
            EquipmentBoxStruct equipmentBoxStruct,
            RigHandle rigHandle,
            short genderID) {

        ItemDefinitionHandle itemDefinitionHandle = previewGear.get(equipmentBoxStruct.getBoxName());

        return itemDefinitionHandle != null
                ? itemDefinitionHandle.getWornModel(rigHandle, genderID, equipmentBoxStruct.getEquipmentSide())
                : null;
    }

    // Preview \\

    void stepPose(int direction) {

        RigHandle rigHandle = resolveRegionRig();
        int clipCount = rigHandle != null ? rigHandle.getPoseCount() : 0;
        int slot = Math.floorMod(getPoseSlot(clipCount) + direction, clipCount + CharacterEditorPose.VALUES.length);

        this.poseClipIndex = slot >= 1 && slot <= clipCount ? slot - 1 : EngineSetting.INDEX_NOT_FOUND;
        this.pose = slot > clipCount ? CharacterEditorPose.VALUES[slot - clipCount] : CharacterEditorPose.REST;
        notifyChanged();
    }

    private int getPoseSlot(int clipCount) {

        if (poseClipIndex != EngineSetting.INDEX_NOT_FOUND && poseClipIndex < clipCount)
            return poseClipIndex + 1;

        return pose == CharacterEditorPose.REST ? 0 : pose.ordinal() + clipCount;
    }

    void setGenderIndex(int genderIndex) {

        characterSculptBranch.cancelTransform();
        characterMeshBranch.endShapeEdits();

        this.genderIndex = genderIndex;
        this.requestedTransform = null;
        Arrays.fill(shapeValues, Float.NaN);
        keepCharacter();
        notifyChanged();
    }

    void setWeightRatio(float weightRatio) {

        this.weightRatio = weightRatio;
        notifyChanged();
    }

    void setHeadProportion(int axis, float proportion) {

        headProportion.set(
                axis == 0 ? proportion : headProportion.x,
                axis == 1 ? proportion : headProportion.y,
                axis == 2 ? proportion : headProportion.z);
        notifyChanged();
    }

    void setToneIndex(String colorName, int toneIndex) {

        colorName2ToneIndex.put(colorName, toneIndex);
        notifyChanged();
    }

    public void setShapeValue(int shapeIndex, float value) {

        if (shapeIndex >= shapeValues.length) {

            int length = shapeValues.length;

            this.shapeValues = Arrays.copyOf(shapeValues, shapeIndex + 1);
            Arrays.fill(shapeValues, length, shapeValues.length, Float.NaN);
        }

        shapeValues[shapeIndex] = value;
        notifyChanged();
    }

    public void applyLook(
            AppearanceHandle appearanceHandle,
            AppearanceData appearanceData,
            boolean neutral,
            boolean stillFace) {
        characterLookBranch.apply(appearanceHandle, appearanceData, neutral, stillFace);
    }

    void setBlink(float blink) {

        this.blink = blink;
        notifyChanged();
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

    String getStatusMessage() {
        return statusMessage;
    }

    // Commands \\

    public void executeCommand(CommandStruct commandStruct) {
        characterCommandBranch.executeCommand(commandStruct);
    }

    // Edit Pose \\

    public Vector3 getEditPoseTurn(int boneIndex) {
        return boneIndex < editPoseTurns.size() ? editPoseTurns.get(boneIndex) : restTurn;
    }

    public void setEditPoseTurn(int boneIndex, Vector3 turn) {

        if (activeCharacterDocumentInstance == null || !activeCharacterDocumentInstance.hasPreview())
            return;

        RigHandle rigHandle = activeCharacterDocumentInstance.getPreviewData().getRigHandle();

        while (editPoseTurns.size() < rigHandle.getBoneCount())
            editPoseTurns.add(new Vector3());

        editPoseTurns.get(boneIndex).set(turn);

        String twinName = CharacterMeshUtility.toMirrorBoneName(rigHandle.getBone(boneIndex).getName());

        if (isMirror() && rigHandle.hasBone(twinName) && rigHandle.getBoneIndex(twinName) != boneIndex)
            editPoseTurns.get(rigHandle.getBoneIndex(twinName)).set(turn.x, -turn.y, -turn.z);

        resolveEditPosed();
        notifyChanged();
    }

    void resetEditPose() {

        if (!editPosed)
            return;

        clearEditPose();
        notifyChanged();
    }

    private void clearEditPose() {

        for (int i = 0; i < editPoseTurns.size(); i++)
            editPoseTurns.get(i).set(0f, 0f, 0f);

        this.editPosed = false;
    }

    private void resolveEditPosed() {

        this.editPosed = false;

        for (int i = 0; i < editPoseTurns.size() && !editPosed; i++) {

            Vector3 turn = editPoseTurns.get(i);

            this.editPosed = turn.x != 0f || turn.y != 0f || turn.z != 0f;
        }
    }

    public void pickBone(int boneIndex) {
        selectBone(boneIndex);
    }

    public boolean isSpringPreview() {
        return springPreview;
    }

    public int getGenderIndex() {
        return genderIndex;
    }

    public short getPreviewGenderID() {

        if (activeCharacterDocumentInstance == null || !activeCharacterDocumentInstance.hasPreview())
            return 0;

        RaceData raceData = activeCharacterDocumentInstance.getPreviewData();
        return raceData.getGenderID(Math.min(genderIndex, raceData.getGenderCount() - 1));
    }

    public float getWeightRatio() {
        return weightRatio;
    }

    public Vector3 getHeadProportion() {
        return headProportion;
    }

    public int getToneIndex(String colorName) {
        return colorName2ToneIndex.getInt(colorName);
    }

    public float getShapeValue(int shapeIndex) {

        if (shapeIndex < shapeValues.length && !Float.isNaN(shapeValues[shapeIndex]))
            return shapeValues[shapeIndex];

        if (activeCharacterDocumentInstance == null || !activeCharacterDocumentInstance.hasPreview()
                || !activeCharacterDocumentInstance.getPreviewData().hasAppearance())
            return 0f;

        AppearanceData appearanceData = activeCharacterDocumentInstance.getPreviewData().getAppearanceData();

        return shapeIndex < appearanceData.getShapeCount()
                ? appearanceData.getStartingShapeValue(getPreviewGenderID(), shapeIndex)
                : 0f;
    }

    public float getBlink() {
        return blink;
    }

    public String getSelectedBoneName() {

        RigHandle rigHandle = getBoneRig();

        return rigHandle != null && selectedBoneIndex < rigHandle.getBoneCount()
                ? rigHandle.getBone(selectedBoneIndex).getName()
                : "";
    }

    public String getActivePartKey() {
        return activePartKey;
    }

    public boolean isMirror() {
        return isCanvasSwitchOn(ToolOption.MIRROR) || isSided(characterRegionStruct);
    }

    public IntArrayList getMirrorVertices() {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        return characterMeshDocumentInstance != null && isMirror()
                ? characterSelectionBranch.resolveMirror(characterMeshDocumentInstance)
                : null;
    }

    public boolean isXray() {
        return isCanvasSwitchOn(ToolOption.XRAY);
    }

    public boolean isWireframe() {
        return isCanvasSwitchOn(ToolOption.WIREFRAME);
    }

    public CharacterEditorElement getElement() {

        ToolCanvas canvas = mode.getToolCanvas();

        return canvas != null && canvas.findOption(ToolOption.ELEMENT) != null
                ? CharacterEditorElement.VALUES[Math.round(toolManager.getOption(canvas, ToolOption.ELEMENT))]
                : CharacterEditorElement.VERTEX;
    }

    public void setElement(CharacterEditorElement element) {
        toolManager.setTargetOption(ToolOption.ELEMENT, element.ordinal());
    }

    public boolean isGizmo() {

        ToolCanvas canvas = mode.getToolCanvas();

        return canvas == null || canvas.findOption(ToolOption.GIZMO) == null || isCanvasSwitchOn(ToolOption.GIZMO);
    }

    float getTopologyDetail() {
        return toolManager.getOption(ToolCanvas.CHARACTER_TOPOLOGY, ToolOption.DETAIL)
                * CharacterEditorSetting.CHARACTER_TOPOLOGY_DETAIL_UNIT;
    }

    // Bone Display \\

    public CharacterBoneDisplay getBoneDisplay() {
        return characterBoneDisplayBranch.getDisplay();
    }

    public Vector4[] getBoneColors() {
        return characterBoneDisplayBranch.getColors();
    }

    public int getBoneDisplayRevision() {
        return characterBoneDisplayBranch.getRevision();
    }

    public void buildBoneDisplayRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        characterBoneDisplayBranch.buildRows(rows);
    }

    public boolean isBoneDisplayKey(String key) {
        return characterBoneDisplayBranch.isKey(key);
    }

    public void cycleBoneDisplay(String key, int direction) {
        characterBoneDisplayBranch.cycle(key, direction);
        notifyChanged();
    }

    public boolean isFacialPartBone(String boneName) {

        RigHandle rigHandle = resolveRegionRig();

        return rigHandle != null && CharacterBoneKind.isFacialPartBone(rigHandle, boneName);
    }

    private boolean isCanvasSwitchOn(ToolOption option) {

        ToolCanvas canvas = mode.getToolCanvas();

        return canvas != null && canvas.findOption(option) != null
                && Math.round(toolManager.getOption(canvas, option)) == ToolSetting.TOOL_OPTION_SWITCH_ON;
    }

    public boolean isProportional() {
        return proportional;
    }

    public float getProportionalRadius() {
        return proportionalRadius;
    }

    public float getSnapStep() {
        return snapStep;
    }

    public CharacterEditorShape getPartShape() {
        return partShape;
    }

    public float getPartSize() {
        return partSize;
    }

    public String getPartTextureName() {
        return partTextureName;
    }

    public float getWeightTarget() {
        return weightTarget;
    }

    public float getBrushStrength() {

        ToolCanvas canvas = mode.getToolCanvas();

        return toolManager.getTool(canvas).hasOption(ToolOption.STRENGTH)
                ? toolManager.getOption(canvas, ToolOption.STRENGTH)
                : 1f;
    }

    public ToolCanvas getToolCanvas() {
        return mode.getToolCanvas();
    }

    public boolean isBrushTool() {
        return mode.isMeshMode() && mode.getToolCanvas().strokes(toolManager.getTool(mode.getToolCanvas()));
    }

    public boolean isGrabTool() {
        return mode == CharacterEditorMode.SCULPT
                && toolManager.getTool(mode.getToolCanvas()) == EditorTool.GRAB;
    }

    public boolean isSelectStroke() {
        return isBrushTool() && toolManager.getTool(mode.getToolCanvas()) == EditorTool.SELECT;
    }

    public float getBrushRadius() {
        return toolManager.getOption(mode.getToolCanvas(), ToolOption.SIZE);
    }

    public boolean isBoneTool() {

        if (!mode.editsVertices())
            return false;

        EditorTool tool = toolManager.getTool(mode.getToolCanvas());

        return tool == EditorTool.PICK || tool == EditorTool.POSE;
    }

    public boolean isDrawingBones(CharacterEditorMode mode) {
        return mode.drawsBones() && (!mode.editsVertices() || mode == CharacterEditorMode.WEIGHTS || isBoneTool());
    }

    public boolean isEdgeTool() {

        if (!mode.editsEdges())
            return false;

        EditorTool tool = toolManager.getTool(mode.getToolCanvas());

        return tool == EditorTool.FLIP_EDGE || tool == EditorTool.LOOP_CUT || tool == EditorTool.DISSOLVE_LOOP;
    }

    public boolean isPoseTool() {
        return isBoneTool() && toolManager.getTool(mode.getToolCanvas()) == EditorTool.POSE;
    }

    public CharacterEditorTransform getToolTransform() {
        return mode == CharacterEditorMode.MESH
                ? CharacterEditorTransform.forTool(toolManager.getTool(ToolCanvas.CHARACTER_MESH))
                : null;
    }

    public int getRigBoneCount() {
        return syncRig() ? characterRigBranch.getBoneCount() : 0;
    }

    public int getSelectedRigBoneIndex() {
        return syncRig() ? characterRigBranch.getSelectedBone() : EngineSetting.INDEX_NOT_FOUND;
    }

    public Matrix4 getRigBoneWorldMatrix(int boneIndex) {
        return characterRigBranch.getWorldMatrix(boneIndex);
    }

    public int getRigBoneParent(int boneIndex) {
        return characterRigBranch.getParent(boneIndex);
    }

    public String getRigBoneName(int boneIndex) {
        return characterRigBranch.getBoneName(boneIndex);
    }

    public Vector3 getRigBoneSize(int boneIndex) {
        return characterRigBranch.getSize(boneIndex);
    }

    public int getRigColliderCount() {
        return syncRig() ? characterColliderBranch.getColliderCount() : 0;
    }

    public int getSelectedRigColliderIndex() {
        return syncRig() ? characterColliderBranch.getSelectedCollider() : EngineSetting.INDEX_NOT_FOUND;
    }

    public boolean isRigColliderCapsule(int colliderIndex) {
        return characterColliderBranch.isCapsule(colliderIndex);
    }

    public float getRigColliderRadius(int colliderIndex) {
        return characterColliderBranch.getRadius(colliderIndex);
    }

    public void resolveRigColliderPoint(int colliderIndex, boolean end, Vector3 out) {
        characterColliderBranch.resolvePoint(colliderIndex, end, out);
    }

    public EditorTool getRigTool() {
        return toolManager.getTool(ToolCanvas.CHARACTER_RIG);
    }

    public int getRevision() {
        return revision;
    }

    public String getStatusText() {

        StringBuilder statusStringBuilder = new StringBuilder();

        if (activeCharacterDocumentInstance == null)
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_EDITOR_STATUS_NO_TEMPLATE);
        else if (
                mode.isMeshMode() && !characterRegionStruct.isWhole() && !characterRegionStruct.holdsBody()
                        && !isRegionOpen(characterRegionStruct))
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_REGION_STATUS_NO_PART)
                    .append(ArpgUtility.toEnumName(characterRegionStruct.getFeatureSlot()));
        else
            appendDocumentStatus(statusStringBuilder);

        if (statusMessage != null)
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR).append(statusMessage);

        return statusStringBuilder.toString();
    }

    private boolean hasDirtyWornMesh() {

        collectWornMeshDocuments(meshDocuments);

        for (int i = 0; i < meshDocuments.size(); i++)
            if (meshDocuments.get(i).isDirty())
                return true;

        return false;
    }

    private void appendMeshStatus(StringBuilder statusStringBuilder) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = getActiveMeshDocument();

        if (characterMeshDocumentInstance == null)
            return;

        statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR)
                .append(characterMeshDocumentInstance.getMeshName());

        if (characterMeshDocumentInstance.isDirty())
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_DIRTY_MARKER);

        appendHint(statusStringBuilder);
    }

    private void appendHint(StringBuilder statusStringBuilder) {

        if (characterSculptBranch.isTransforming() || characterRigBranch.isGesturing()) {
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR)
                    .append(transformText)
                    .append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR)
                    .append(CharacterEditorSetting.CHARACTER_EDITOR_STATUS_TRANSFORM_HINT);
            return;
        }

        if (mode.getHint() != null)
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR).append(mode.getHint());
    }

    private String getActiveDocumentName() {
        return activeCharacterDocumentInstance.isModel()
                ? activeCharacterDocumentInstance.getModelName()
                : activeCharacterDocumentInstance.getRaceName();
    }

    private void appendDocumentStatus(StringBuilder statusStringBuilder) {

        statusStringBuilder.append(getActiveDocumentName());

        if (activeCharacterDocumentInstance.isModel() && !mode.isModeling())
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR)
                    .append(CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_RACE_TABS);

        if (!activeCharacterDocumentInstance.isModel()
                && infoManager.isDocumentDirty(
                        InfoSetting.INFO_SCHEMA_RACES, activeCharacterDocumentInstance.getRaceName())
                || hasDirtyWornMesh() || syncRig() && characterRigBranch.isDirty() || characterControlBranch.isDirty()
                || characterClipBranch.isDirty() || characterPaintBranch.isDirty())
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_DIRTY_MARKER);

        statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR).append(mode.getLabel());

        if (mode.picksPose())
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR).append(getPoseLabel());

        if (isSided(characterRegionStruct))
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR)
                    .append(getSide(characterRegionStruct).getLabel());

        if (mode.isMeshMode())
            appendMeshStatus(statusStringBuilder);

        if (mode.paintsMaps())
            characterPaintBranch.appendStatus(
                    statusStringBuilder, characterPaintBranch.resolveActiveCanvas(getActiveMeshDocument()));
        else if (mode == CharacterEditorMode.RIG && syncRig())
            characterRigBranch.appendStatus(statusStringBuilder);

        if (!mode.isMeshMode())
            appendHint(statusStringBuilder);

        if (activeCharacterDocumentInstance.hasPreviewError())
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR)
                    .append(CharacterEditorSetting.CHARACTER_VIEW_MESSAGE_PREVIEW_REFUSED)
                    .append(activeCharacterDocumentInstance.getPreviewError());
    }

    // Accessible \\

    public CharacterDocumentInstance getActiveDocument() {
        return activeCharacterDocumentInstance;
    }

    public boolean hasActiveDocument() {
        return activeCharacterDocumentInstance != null;
    }

    ArpgObjectStruct getTemplateArpg() {

        if (activeCharacterDocumentInstance.isModel())
            return activeCharacterDocumentInstance.getTemplateArpg();

        InfoEntryStruct infoEntryStruct = infoManager.findEntry(
                InfoSetting.INFO_SCHEMA_RACES,
                activeCharacterDocumentInstance.getRaceName(),
                activeCharacterDocumentInstance.getRaceName());

        return infoEntryStruct != null ? infoEntryStruct.getArpg() : null;
    }

    public CharacterEditorMode getMode() {
        return mode;
    }

    public int getSelectedBoneIndex() {
        return selectedBoneIndex;
    }

    public int getSelectedAnchorIndex() {
        return selectedAnchorIndex;
    }

    public CharacterEditorPose getPose() {
        return pose;
    }

    public int getPoseClipIndex() {

        RigHandle rigHandle = resolveRegionRig();

        return rigHandle != null && poseClipIndex < rigHandle.getPoseCount()
                ? poseClipIndex
                : EngineSetting.INDEX_NOT_FOUND;
    }

    public String getPoseLabel() {

        int clipIndex = getPoseClipIndex();

        return clipIndex != EngineSetting.INDEX_NOT_FOUND
                ? CharacterViewUtility.toResourceLabel(resolveRegionRig().getPoseName(clipIndex))
                : pose.getLabel();
    }

    public boolean isPosed() {
        return mode.isMeshMode() && (isSpringPlaying() || mode.picksPose() && isPoseChosen());
    }

    public boolean isPosePlaying() {
        return isPosed() && (pose.isPlayed() || isSpringPlaying());
    }

    private boolean isPoseChosen() {
        return pose != CharacterEditorPose.REST || getPoseClipIndex() != EngineSetting.INDEX_NOT_FOUND || editPosed;
    }

    private boolean isSpringPlaying() {
        return mode.isModeling() && springPreview;
    }
}

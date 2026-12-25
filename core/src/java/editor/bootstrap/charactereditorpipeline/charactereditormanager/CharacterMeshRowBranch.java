package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.characterdocument.CharacterDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.infopipeline.InfoSetting;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterMeshRowBranch extends BranchPackage {

    /*
     * Lists the rows of the Mesh, Topology, Sculpt and Weights panels. The left panel
     * names every part the character wears a mesh for, the active one
     * selected; the right panel holds the active part's options, the
     * selection's numbers, the selected faces' texture, new parts and file in
     * Mesh mode, its count of quads, triangles and poles and file in Topology
     * mode, its shape keys and file in Sculpt mode, and the selected
     * bone's weight target, the active vertex's weights and file in Weights
     * mode; Mirror and X-Ray are the Tools panel's. Every tool and action — transform, geometry,
     * weight and selection — is the Tools panel's, listed by the mode's tool
     * canvas. Every value shown is read through CharacterMeshPropertyBranch,
     * the same path that edits it.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterMeshBranch characterMeshBranch;
    private CharacterSelectionBranch characterSelectionBranch;
    private CharacterSculptBranch characterSculptBranch;
    private CharacterMeshPropertyBranch characterMeshPropertyBranch;

    // Scratch
    private ObjectArrayList<String> partKeys;
    private ObjectArrayList<String> influenceLines;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.partKeys = new ObjectArrayList<>();
        this.influenceLines = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterMeshBranch = get(CharacterMeshBranch.class);
        this.characterSelectionBranch = get(CharacterSelectionBranch.class);
        this.characterSculptBranch = get(CharacterSculptBranch.class);
        this.characterMeshPropertyBranch = get(CharacterMeshPropertyBranch.class);
    }

    // List \\

    void addPartRows(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_PARTS));

        if (characterDocumentInstance.isItemPattern()) {
            addItemPartRows(characterDocumentInstance, rows);
            return;
        }

        partKeys.clear();
        characterMeshBranch.collectPartKeys(characterDocumentInstance, partKeys);

        for (int i = 0; i < partKeys.size(); i++) {

            String partKey = partKeys.get(i);

            if (!characterEditorManager.holdsPartKey(characterEditorManager.getRegion(), partKey))
                continue;

            rows.add(CharacterViewRowStruct.item(
                    CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_PART, partKey),
                    toPartLabel(characterDocumentInstance, partKey),
                    partKey.equals(characterEditorManager.getActivePartKey())));
        }
    }

    private void addItemPartRows(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        ObjectArrayList<String> partMeshNames = characterDocumentInstance.getPartMeshNames();

        for (int i = 0; i < partMeshNames.size(); i++) {

            String partMeshName = partMeshNames.get(i);
            String label = toLocalName(partMeshName);

            rows.add(CharacterViewRowStruct.item(
                    CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_PART, partMeshName),
                    characterMeshBranch.isDirty(partMeshName)
                            ? label + CharacterEditorSetting.CHARACTER_VIEW_DIRTY_MARKER
                            : label,
                    partMeshName.equals(characterDocumentInstance.getPartMeshName())));
        }
    }

    private String toPartLabel(CharacterDocumentInstance characterDocumentInstance, String partKey) {

        MeshHandle meshHandle = characterMeshBranch.resolvePartMesh(characterDocumentInstance, partKey);
        CharacterMeshDocumentInstance characterMeshDocumentInstance = characterMeshBranch.open(meshHandle);
        String label =
                partKey + CharacterEditorSetting.CHARACTER_VIEW_PAIR_SEPARATOR + toLocalName(meshHandle.getMeshName());

        return characterMeshDocumentInstance != null && characterMeshDocumentInstance.isDirty()
                ? label + CharacterEditorSetting.CHARACTER_VIEW_DIRTY_MARKER
                : label;
    }

    private String toLocalName(String meshName) {
        return meshName.substring(meshName.lastIndexOf(InfoSetting.INFO_FOLDER_SEPARATOR) + 1);
    }

    // Mesh \\

    void buildMeshRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = characterEditorManager.getActiveMeshDocument();

        if (!addDocumentHeader(characterMeshDocumentInstance, rows))
            return;

        boolean selected = characterSelectionBranch.getSelectedCount(characterMeshDocumentInstance) > 0;

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_OPTIONS));
        addChoice(rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_PROPORTIONAL,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_PROPORTIONAL);

        if (characterEditorManager.isProportional())
            addNumber(rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_RADIUS,
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_RADIUS);

        addNumber(
                rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_SNAP,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_SNAP);

        if (selected) {
            rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_SELECTION));
            addAxes(
                    rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_CENTER,
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_CENTER);
            addAxes(
                    rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_SIZE,
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_SIZE);
            addAxes(
                    rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_ROTATE,
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_TURN);
        }

        if (characterSculptBranch.findSelectedFaceTexture(characterMeshDocumentInstance) != null) {
            rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_FACES));
            rows.add(CharacterViewRowStruct.text(
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_NAME,
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_BODY_PART,
                    characterMeshPropertyBranch.getValueText(CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_NAME)));
            addChoice(rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_FACE_TEXTURE,
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_TEXTURE);
        }

        addPartToolRows(rows);
        addFileRows(rows);
    }

    private void addPartToolRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_NEW_PART));
        addChoice(
                rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_SHAPE,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_SHAPE);
        addNumber(
                rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_SIZE,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_SIZE);
        addChoice(
                rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_TEXTURE,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_TEXTURE);
        addAction(rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_ADD_PART,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_ADD_PART + characterEditorManager.getSelectedBoneName());
    }

    // Topology \\

    void buildTopologyRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = characterEditorManager.getActiveMeshDocument();

        if (!addDocumentHeader(characterMeshDocumentInstance, rows))
            return;

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_TOPOLOGY_HEADER_STATS));
        rows.add(
                CharacterViewRowStruct.header(
                        characterEditorManager.getTopologyStatsText(characterMeshDocumentInstance)));

        addFileRows(rows);
    }

    // Sculpt \\

    void buildSculptRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        if (!addDocumentHeader(characterEditorManager.getActiveMeshDocument(), rows))
            return;

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_SHAPE_KEYS));
        addChoice(
                rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_EDIT_SHAPE,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_EDIT_SHAPE);
        addAction(
                rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_ADD_SHAPE,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_ADD_SHAPE);

        addFileRows(rows);
    }

    // Weights \\

    void buildWeightRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = characterEditorManager.getActiveMeshDocument();

        if (!addDocumentHeader(characterMeshDocumentInstance, rows))
            return;

        rows.add(CharacterViewRowStruct.header(characterEditorManager.getSelectedBoneName()));
        addNumber(
                rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_TARGET,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_WEIGHT);

        addInfluenceRows(characterMeshDocumentInstance, rows);
        addFileRows(rows);
    }

    private void addInfluenceRows(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        influenceLines.clear();
        characterMeshPropertyBranch.collectActiveInfluences(characterMeshDocumentInstance, influenceLines);

        if (influenceLines.isEmpty())
            return;

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_ACTIVE_VERTEX));

        for (int i = 0; i < influenceLines.size(); i++)
            rows.add(CharacterViewRowStruct.header(influenceLines.get(i)));
    }

    // Shared \\

    private boolean addDocumentHeader(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        if (characterMeshDocumentInstance == null) {
            rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_NO_MESH));
            return false;
        }

        String meshName = toLocalName(characterMeshDocumentInstance.getMeshName());

        rows.add(
                CharacterViewRowStruct.header(
                        characterMeshDocumentInstance.isDirty()
                                ? meshName + CharacterEditorSetting.CHARACTER_VIEW_DIRTY_MARKER
                                : meshName));
        rows.add(
                CharacterViewRowStruct.header(characterMeshPropertyBranch.getStatsText(characterMeshDocumentInstance)));

        return true;
    }

    private void addFileRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_MESH_FILE));
        addAction(
                rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_UNDO,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_UNDO);
        addAction(
                rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_REDO,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_REDO);
        addAction(
                rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_SAVE_MESH,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_SAVE_MESH);
        addAction(rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_REVERT_MESH,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_REVERT_MESH);
    }

    // Utility \\

    private void addAxes(ObjectArrayList<CharacterViewRowStruct> rows, String keyName, String label) {
        for (int axis = 0; axis < CharacterEditorSetting.CHARACTER_VIEW_AXIS_LABELS.length; axis++)
            addNumber(
                    rows, CharacterViewUtility.toKey(keyName, axis),
                    label + CharacterEditorSetting.CHARACTER_VIEW_LABEL_SPACE
                            + CharacterEditorSetting.CHARACTER_VIEW_AXIS_LABELS[axis]);
    }

    private void addNumber(ObjectArrayList<CharacterViewRowStruct> rows, String key, String label) {
        rows.add(CharacterViewRowStruct.number(key, label, characterMeshPropertyBranch.getValueText(key)));
    }

    private void addChoice(ObjectArrayList<CharacterViewRowStruct> rows, String key, String label) {
        rows.add(CharacterViewRowStruct.choice(key, label, characterMeshPropertyBranch.getValueText(key)));
    }

    private void addAction(ObjectArrayList<CharacterViewRowStruct> rows, String key, String label) {
        rows.add(CharacterViewRowStruct.action(key, label));
    }
}

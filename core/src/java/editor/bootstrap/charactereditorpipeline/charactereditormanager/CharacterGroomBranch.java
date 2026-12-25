package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.io.File;
import java.util.function.Consumer;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshZone;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.rigmanager.RigManager;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorSelection;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterGroomInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterHairCardStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterStrandStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterStrandUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.filemenupipeline.util.WorkspaceUtility;
import editor.bootstrap.imageeditorpipeline.ImageEditorSetting;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.materialspipeline.materialsmanager.MaterialsManager;
import editor.bootstrap.toolpipeline.ToolSetting;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.runtime.EditorSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgBufferStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterGroomBranch extends BranchPackage {

    /*
     * The Hair tab's groom, the industry's guide-curve grooming turned into
     * game hair cards as a groom is in Blender, Maya XGen or Unreal's Groom:
     * strands are drawn from the surface, planted, combed, smoothed, grown,
     * shortened, cut and painted with the material chosen in the Materials
     * tab, each a curve of points with its width and taper, and
     * Export lays each one out as a card two quads wide along it
     * (CharacterStrandUtility), its UVs running across in u and from the root
     * at v 1 to the tip at v 0 as the strand image hangs, wholly weighed onto
     * the bone its root grows from, and beside them the scalp cap of the
     * hair it was taken from. A groom is a workspace file in the Hair folder,
     * the way a grooming tool keeps its project apart from the engine:
     * Export writes its cards as a rigged mesh to the workspace's Exports,
     * and Import brings an export into the game as a hair feature and its
     * mesh, the spring chains of its long strands laid and weighed by the
     * Rig and Weights tabs' own Rig Hair Locks and Weigh Onto Locks. Taking
     * strands from the hair worn turns each of its cards back into a strand
     * along the card's middle, as wide as the card. Every edit is one undo
     * step, a whole copy of the groom; with mirror on, a new strand comes
     * with its twin across x and every stroke reaches each strand's twin the
     * mirrored way. On a posed body each strand is shown, drawn and combed
     * where the pose carries it, by the skinning of the bone it grows from
     * as its card is weighed, and every point and drag the pointer gives is
     * carried back through that bone to the bind pose the groom keeps, so a
     * mirrored edit stays mirrored whatever the pose.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterMeshBranch characterMeshBranch;
    private CharacterHairBranch characterHairBranch;
    private CharacterRigBranch characterRigBranch;
    private CharacterWeightBranch characterWeightBranch;
    private CharacterWorkspaceBranch characterWorkspaceBranch;
    private MeshManager meshManager;
    private RigManager rigManager;
    private InfoManager infoManager;
    private MaterialsManager materialsManager;

    // Directory
    private File groomRoot;
    private File exportRoot;

    // Groom
    private CharacterGroomInstance characterGroomInstance;
    private String groomName;
    private boolean dirty;
    private int revision;

    // History
    private ObjectArrayList<CharacterGroomInstance> undoSteps;
    private ObjectArrayList<CharacterGroomInstance> redoSteps;
    private CharacterGroomInstance openStepCharacterGroomInstance;
    private boolean stepChanged;

    // Stroke
    private IntArrayList twins;
    private CharacterEditorSelection strokeSelection;
    private BooleanArrayList touched;
    private BooleanArrayList removed;
    private int drawnStrand;

    // Status
    private String refusal;

    // Scratch
    private FloatArrayList lengths;
    private FloatArrayList cardRows;
    private IntArrayList groupPoints;
    private FloatArrayList groupWeights;
    private ObjectArrayList<CharacterHairCardStruct> cards;
    private Vector3 pointA;
    private Vector3 pointB;
    private Vector3 tangent;
    private Vector3 side;
    private Vector3 mirrored;
    private Vector3 bindDrag;
    private Matrix4 inverseScratch;

    // Internal \\

    @Override
    protected void create() {

        // Directory
        this.groomRoot = WorkspaceUtility.resolveFolder(
                internal.path, CharacterEditorSetting.CHARACTER_HAIR_WORKSPACE_DIRECTORY);
        this.exportRoot = new File(
                WorkspaceUtility.resolveFolder(internal.path, ImageEditorSetting.IMAGE_EXPORT_DIRECTORY),
                CharacterEditorSetting.CHARACTER_HAIR_EXPORT_FOLDER);

        // History
        this.undoSteps = new ObjectArrayList<>();
        this.redoSteps = new ObjectArrayList<>();

        // Stroke
        this.twins = new IntArrayList();
        this.touched = new BooleanArrayList();
        this.removed = new BooleanArrayList();
        this.drawnStrand = EngineSetting.INDEX_NOT_FOUND;

        // Scratch
        this.lengths = new FloatArrayList();
        this.cardRows = new FloatArrayList();
        this.groupPoints = new IntArrayList();
        this.groupWeights = new FloatArrayList();
        this.cards = new ObjectArrayList<>();
        this.pointA = new Vector3();
        this.pointB = new Vector3();
        this.tangent = new Vector3();
        this.side = new Vector3();
        this.mirrored = new Vector3();
        this.bindDrag = new Vector3();
        this.inverseScratch = new Matrix4();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterMeshBranch = get(CharacterMeshBranch.class);
        this.characterHairBranch = get(CharacterHairBranch.class);
        this.characterRigBranch = get(CharacterRigBranch.class);
        this.characterWeightBranch = get(CharacterWeightBranch.class);
        this.characterWorkspaceBranch = get(CharacterWorkspaceBranch.class);
        this.meshManager = get(MeshManager.class);
        this.rigManager = get(RigManager.class);
        this.infoManager = get(InfoManager.class);
        this.materialsManager = get(MaterialsManager.class);
    }

    // Files \\

    File getFolder() {
        return groomRoot;
    }

    File getExportFolder() {
        return exportRoot;
    }

    boolean isNameAvailable(String name) {
        return FileUtility.isValidFileName(name, EditorSetting.NAME_INPUT_MAX_LENGTH) && !resolveFile(name).exists();
    }

    private File resolveFile(String name) {
        return ArpgUtility.resolveFile(groomRoot, name);
    }

    boolean create(String name, String rigName) {

        CharacterGroomInstance createdCharacterGroomInstance = createGroom(rigName, "");

        if (!write(createdCharacterGroomInstance, resolveFile(name)))
            return false;

        adopt(createdCharacterGroomInstance, name);

        return true;
    }

    void start(String rigName) {
        adopt(createGroom(rigName, ""), resolveFreeName(CharacterEditorSetting.CHARACTER_HAIR_NAME_NEW));
    }

    private CharacterGroomInstance createGroom(String rigName, String sourceFeature) {

        CharacterGroomInstance createdCharacterGroomInstance = create(CharacterGroomInstance.class);

        createdCharacterGroomInstance.constructor(rigName, sourceFeature);

        return createdCharacterGroomInstance;
    }

    boolean open(File file) {

        String name = WorkspaceUtility.toName(groomRoot, file);

        if (name == null) {
            this.refusal = CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_OUTSIDE;
            return false;
        }

        CharacterGroomInstance readCharacterGroomInstance = read(file);

        if (readCharacterGroomInstance == null) {
            this.refusal = CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_NOT_READ + name;
            return false;
        }

        adopt(readCharacterGroomInstance, name);

        return true;
    }

    boolean save() {

        if (characterGroomInstance == null || !write(characterGroomInstance, resolveFile(groomName))) {
            this.refusal = CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_NOT_WRITTEN + groomName;
            return false;
        }

        this.dirty = false;
        changed();

        return true;
    }

    boolean revert() {
        return characterGroomInstance != null && open(resolveFile(groomName));
    }

    private void adopt(CharacterGroomInstance openedCharacterGroomInstance, String name) {

        this.characterGroomInstance = openedCharacterGroomInstance;
        this.groomName = name;
        this.dirty = false;
        this.openStepCharacterGroomInstance = null;
        this.drawnStrand = EngineSetting.INDEX_NOT_FOUND;
        undoSteps.clear();
        redoSteps.clear();
        changed();
    }

    // Format \\

    private boolean write(CharacterGroomInstance writtenCharacterGroomInstance, File file) {

        ArpgObjectStruct groomArpg = new ArpgObjectStruct();
        ArpgArrayStruct strandsArpg = new ArpgArrayStruct();

        groomArpg.addProperty(
                CharacterEditorSetting.CHARACTER_HAIR_FIELD_RIG, writtenCharacterGroomInstance.getRigName());
        groomArpg.addProperty(
                CharacterEditorSetting.CHARACTER_HAIR_FIELD_SOURCE, writtenCharacterGroomInstance.getSourceFeature());

        for (int i = 0; i < writtenCharacterGroomInstance.getStrandCount(); i++)
            strandsArpg.add(toStrandArpg(writtenCharacterGroomInstance.getStrand(i)));

        groomArpg.add(CharacterEditorSetting.CHARACTER_HAIR_FIELD_STRANDS, strandsArpg);
        file.getParentFile().mkdirs();

        return ArpgUtility.tryWriteObject(file, groomArpg);
    }

    private static ArpgObjectStruct toStrandArpg(CharacterStrandStruct characterStrandStruct) {

        ArpgObjectStruct strandArpg = new ArpgObjectStruct();
        ArpgArrayStruct normalArpg = new ArpgArrayStruct();

        normalArpg.add(characterStrandStruct.getNormal().x);
        normalArpg.add(characterStrandStruct.getNormal().y);
        normalArpg.add(characterStrandStruct.getNormal().z);
        strandArpg.addProperty(
                CharacterEditorSetting.CHARACTER_HAIR_FIELD_TEXTURE, characterStrandStruct.getTextureName());
        strandArpg.addProperty(CharacterEditorSetting.CHARACTER_HAIR_FIELD_BONE, characterStrandStruct.getBoneName());
        strandArpg.addProperty(CharacterEditorSetting.CHARACTER_HAIR_FIELD_WIDTH, characterStrandStruct.getWidth());
        strandArpg.addProperty(CharacterEditorSetting.CHARACTER_HAIR_FIELD_TAPER, characterStrandStruct.getTaper());
        strandArpg.add(CharacterEditorSetting.CHARACTER_HAIR_FIELD_NORMAL, normalArpg);
        strandArpg.add(CharacterEditorSetting.CHARACTER_HAIR_FIELD_POINTS, ArpgUtility.toBuffer(
                characterStrandStruct.getPoints().elements(), characterStrandStruct.getPoints().size()));

        return strandArpg;
    }

    private CharacterGroomInstance read(File file) {

        ArpgObjectStruct groomArpg = ArpgUtility.tryLoadObject(file);

        if (groomArpg == null || !ArpgUtility.hasString(groomArpg, CharacterEditorSetting.CHARACTER_HAIR_FIELD_RIG))
            return null;

        CharacterGroomInstance readCharacterGroomInstance = createGroom(
                groomArpg.get(CharacterEditorSetting.CHARACTER_HAIR_FIELD_RIG).getAsString(),
                ArpgUtility.getString(groomArpg, CharacterEditorSetting.CHARACTER_HAIR_FIELD_SOURCE, ""));

        if (!ArpgUtility.hasArray(groomArpg, CharacterEditorSetting.CHARACTER_HAIR_FIELD_STRANDS))
            return readCharacterGroomInstance;

        try {
            for (ArpgElementStruct element : groomArpg.getAsArray(CharacterEditorSetting.CHARACTER_HAIR_FIELD_STRANDS))
                readCharacterGroomInstance.getStrands().add(toStrand(element.getAsObject()));
        } catch (InternalException e) {
            return null;
        }

        return readCharacterGroomInstance;
    }

    private static CharacterStrandStruct toStrand(ArpgObjectStruct strandArpg) {

        ArpgArrayStruct normalArpg = strandArpg.getAsArray(CharacterEditorSetting.CHARACTER_HAIR_FIELD_NORMAL);
        ArpgBufferStruct points = strandArpg.get(CharacterEditorSetting.CHARACTER_HAIR_FIELD_POINTS).getAsBuffer();
        CharacterStrandStruct characterStrandStruct = new CharacterStrandStruct(
                new Vector3(
                        normalArpg.get(0).getAsFloat(),
                        normalArpg.get(1).getAsFloat(),
                        normalArpg.get(EngineSetting.AXIS_Z).getAsFloat()),
                ArpgUtility.getString(strandArpg, CharacterEditorSetting.CHARACTER_HAIR_FIELD_BONE,
                        CharacterEditorSetting.CHARACTER_HAIR_DEFAULT_BONE),
                ArpgUtility.getString(strandArpg, CharacterEditorSetting.CHARACTER_HAIR_FIELD_TEXTURE,
                        CharacterEditorSetting.CHARACTER_HAIR_DEFAULT_TEXTURE),
                ArpgUtility.getFloat(strandArpg, CharacterEditorSetting.CHARACTER_HAIR_FIELD_WIDTH,
                        ToolSetting.TOOL_HAIR_WIDTH_DEFAULT * CharacterEditorSetting.CHARACTER_HAIR_WIDTH_UNIT),
                ArpgUtility.getFloat(strandArpg, CharacterEditorSetting.CHARACTER_HAIR_FIELD_TAPER,
                        CharacterEditorSetting.CHARACTER_HAIR_TAPER_DEFAULT));

        for (int i = 0; i + EngineSetting.AXIS_Z < points.size(); i += EngineSetting.AXIS_COUNT)
            characterStrandStruct.addPoint(
                    points.getFloat(i + EngineSetting.AXIS_X), points.getFloat(i + EngineSetting.AXIS_Y),
                    points.getFloat(i + EngineSetting.AXIS_Z));

        return characterStrandStruct;
    }

    // History \\

    void beginStep() {

        if (characterGroomInstance == null)
            return;

        this.openStepCharacterGroomInstance = characterGroomInstance.copy();
        this.stepChanged = false;
    }

    void endStep() {

        if (openStepCharacterGroomInstance != null && stepChanged) {

            undoSteps.add(openStepCharacterGroomInstance);

            if (undoSteps.size() > CharacterEditorSetting.CHARACTER_HAIR_HISTORY_MAX)
                undoSteps.remove(0);

            redoSteps.clear();
        }

        this.openStepCharacterGroomInstance = null;
        this.stepChanged = false;
    }

    boolean undo() {
        return step(undoSteps, redoSteps);
    }

    boolean redo() {
        return step(redoSteps, undoSteps);
    }

    private boolean step(ObjectArrayList<CharacterGroomInstance> from, ObjectArrayList<CharacterGroomInstance> to) {

        if (characterGroomInstance == null || from.isEmpty() || openStepCharacterGroomInstance != null)
            return false;

        to.add(characterGroomInstance.copy());
        this.characterGroomInstance = from.remove(from.size() - 1);
        this.dirty = true;
        changed();

        return true;
    }

    private void edited() {

        this.stepChanged = true;
        this.dirty = true;
        changed();
    }

    private void changed() {

        revision++;
        characterEditorManager.notifyChanged();
    }

    // Material \\

    void pickMaterial(int strandIndex) {

        if (characterGroomInstance == null || strandIndex < 0 || strandIndex >= characterGroomInstance.getStrandCount())
            return;

        materialsManager.selectMaterial(characterGroomInstance.getStrand(strandIndex).getTextureName());
        changed();
    }

    // Draw \\

    void beginDraw(Vector3 root, Vector3 normal, String boneName, float width) {

        if (characterGroomInstance == null)
            return;

        beginStep();
        this.drawnStrand = addStrand(root, normal, boneName, width);
        edited();
    }

    void extendDraw(Vector3 point, Matrix4[] skinningMatrices) {

        if (drawnStrand == EngineSetting.INDEX_NOT_FOUND)
            return;

        CharacterStrandStruct characterStrandStruct = characterGroomInstance.getStrand(drawnStrand);
        Matrix4 skinning = resolveSkinning(characterStrandStruct, skinningMatrices);

        if (skinning != null) {
            inverseScratch.set(skinning).inverse();
            TransformUtility.transformPoint(inverseScratch, point.x, point.y, point.z, point);
        }

        float spacing = CharacterEditorSetting.CHARACTER_HAIR_POINT_SPACING;
        boolean extended = false;

        while (true) {

            int last = characterStrandStruct.getPointCount() - 1;

            characterStrandStruct.getPoint(last, pointA);
            tangent.set(point).subtract(pointA);

            float distance = tangent.length();

            if (distance < spacing)
                break;

            tangent.multiply(spacing / distance);
            characterStrandStruct.addPoint(pointA.x + tangent.x, pointA.y + tangent.y, pointA.z + tangent.z);
            extended = true;
        }

        if (extended)
            edited();
    }

    void endDraw(boolean mirror) {

        if (drawnStrand == EngineSetting.INDEX_NOT_FOUND)
            return;

        CharacterStrandStruct characterStrandStruct = characterGroomInstance.getStrand(drawnStrand);

        if (characterStrandStruct.getPointCount() < CharacterEditorSetting.CHARACTER_HAIR_MIN_POINTS)
            characterGroomInstance.getStrands().remove(drawnStrand);
        else if (mirror)
            addTwin(characterStrandStruct);

        this.drawnStrand = EngineSetting.INDEX_NOT_FOUND;
        edited();
        endStep();
    }

    boolean isDrawing() {
        return drawnStrand != EngineSetting.INDEX_NOT_FOUND;
    }

    // Place \\

    void place(Vector3 root, Vector3 normal, String boneName, float length, float width, boolean mirror) {

        if (characterGroomInstance == null)
            return;

        beginStep();

        CharacterStrandStruct characterStrandStruct =
                characterGroomInstance.getStrand(addStrand(root, normal, boneName, width));
        int segments = Math.max(1, (int) Math.ceil(length / CharacterEditorSetting.CHARACTER_HAIR_POINT_SPACING));

        characterStrandStruct.getPoint(0, pointA);

        for (int i = 1; i <= segments; i++) {

            float reach = length * i / segments;

            characterStrandStruct.addPoint(
                    pointA.x + normal.x * reach, pointA.y + normal.y * reach, pointA.z + normal.z * reach);
        }

        if (mirror)
            addTwin(characterStrandStruct);

        edited();
        endStep();
    }

    private int addStrand(Vector3 root, Vector3 normal, String boneName, float width) {

        CharacterStrandStruct characterStrandStruct = new CharacterStrandStruct(
                normal,
                boneName,
                materialsManager.getSelectedMaterial(),
                width,
                CharacterEditorSetting.CHARACTER_HAIR_TAPER_DEFAULT);
        float lift = CharacterEditorSetting.CHARACTER_HAIR_ROOT_LIFT;

        characterStrandStruct.addPoint(root.x + normal.x * lift, root.y + normal.y * lift, root.z + normal.z * lift);
        characterGroomInstance.getStrands().add(characterStrandStruct);

        return characterGroomInstance.getStrandCount() - 1;
    }

    private void addTwin(CharacterStrandStruct characterStrandStruct) {

        mirrored.set(
                -characterStrandStruct.getNormal().x, characterStrandStruct.getNormal().y,
                characterStrandStruct.getNormal().z);

        CharacterStrandStruct twinCharacterStrandStruct = new CharacterStrandStruct(
                mirrored,
                CharacterMeshUtility.toMirrorBoneName(characterStrandStruct.getBoneName()),
                characterStrandStruct.getTextureName(),
                characterStrandStruct.getWidth(),
                characterStrandStruct.getTaper());

        for (int i = 0; i < characterStrandStruct.getPointCount(); i++)
            twinCharacterStrandStruct.addPoint(
                    -characterStrandStruct.getX(i), characterStrandStruct.getY(i), characterStrandStruct.getZ(i));

        characterGroomInstance.getStrands().add(twinCharacterStrandStruct);
    }

    // Stroke \\

    void beginStroke(boolean mirror, CharacterEditorSelection selection) {

        if (characterGroomInstance == null)
            return;

        beginStep();
        resolveTwins(mirror);
        this.strokeSelection = selection;
    }

    void endStroke() {
        endStep();
    }

    private void resolveTwins(boolean mirror) {

        twins.clear();
        twins.size(characterGroomInstance.getStrandCount());

        for (int i = 0; i < characterGroomInstance.getStrandCount(); i++) {

            twins.set(i, EngineSetting.INDEX_NOT_FOUND);

            if (!mirror)
                continue;

            CharacterStrandStruct characterStrandStruct = characterGroomInstance.getStrand(i);
            float reach =
                    CharacterEditorSetting.CHARACTER_HAIR_TWIN_REACH * CharacterEditorSetting.CHARACTER_HAIR_TWIN_REACH;

            mirrored.set(-characterStrandStruct.getX(0), characterStrandStruct.getY(0), characterStrandStruct.getZ(0));

            for (int j = 0; j < characterGroomInstance.getStrandCount()
                    && twins.getInt(i) == EngineSetting.INDEX_NOT_FOUND; j++) {

                characterGroomInstance.getStrand(j).getPoint(0, pointA);

                if (j != i && CharacterMeshUtility.distanceSquared(pointA, mirrored) <= reach)
                    twins.set(i, j);
            }
        }
    }

    void stroke(
            EditorTool tool,
            IntArrayList strands,
            IntArrayList points,
            FloatArrayList weights,
            Vector3 drag,
            Matrix4[] skinningMatrices) {

        if (characterGroomInstance == null || openStepCharacterGroomInstance == null || strands.isEmpty())
            return;

        touched.clear();
        touched.size(characterGroomInstance.getStrandCount());
        removed.clear();
        removed.size(characterGroomInstance.getStrandCount());

        int start = 0;

        while (start < strands.size()) {

            int strandIndex = strands.getInt(start);
            int end = start;

            groupPoints.clear();
            groupWeights.clear();

            while (end < strands.size() && strands.getInt(end) == strandIndex) {
                groupPoints.add(points.getInt(end));
                groupWeights.add(weights.getFloat(end));
                end++;
            }

            toBindDrag(characterGroomInstance.getStrand(strandIndex), drag, skinningMatrices);
            work(tool, strandIndex, bindDrag, false);

            int twin = strandIndex < twins.size() ? twins.getInt(strandIndex) : EngineSetting.INDEX_NOT_FOUND;

            if (twin != EngineSetting.INDEX_NOT_FOUND)
                work(tool, twin, bindDrag, true);

            start = end;
        }

        removeCut();

        if (tool == EditorTool.SELECT)
            changed();
        else
            edited();
    }

    private void work(EditorTool tool, int strandIndex, Vector3 drag, boolean twin) {

        if (touched.getBoolean(strandIndex))
            return;

        touched.set(strandIndex, true);

        CharacterStrandStruct characterStrandStruct = characterGroomInstance.getStrand(strandIndex);

        switch (tool) {
            case SELECT -> characterStrandStruct.setSelected(strokeSelection != CharacterEditorSelection.SUBTRACT);
            case BRUSH -> characterStrandStruct.setTextureName(materialsManager.getSelectedMaterial());
            case NUDGE -> comb(characterStrandStruct, drag, twin);
            case SMOOTH -> smooth(characterStrandStruct);
            case RAISE -> grow(characterStrandStruct, resolveMostWeight());
            case LOWER -> shorten(characterStrandStruct, resolveMostWeight());
            case ERASE -> cut(strandIndex, characterStrandStruct);
            default -> {
            }
        }
    }

    private void toBindDrag(CharacterStrandStruct characterStrandStruct, Vector3 drag, Matrix4[] skinningMatrices) {

        Matrix4 skinning = resolveSkinning(characterStrandStruct, skinningMatrices);

        bindDrag.set(drag);

        if (skinning == null)
            return;

        inverseScratch.set(skinning).inverse();
        TransformUtility.transformDirection(inverseScratch, drag.x, drag.y, drag.z, bindDrag);
    }

    private float resolveMostWeight() {

        float most = 0f;

        for (int i = 0; i < groupWeights.size(); i++)
            most = Math.max(most, groupWeights.getFloat(i));

        return most;
    }

    private void comb(CharacterStrandStruct characterStrandStruct, Vector3 drag, boolean twin) {

        float dragX = twin ? -drag.x : drag.x;

        holdLengths(characterStrandStruct);

        for (int i = 0; i < groupPoints.size(); i++) {

            int pointIndex = groupPoints.getInt(i);
            float weight = groupWeights.getFloat(i);

            if (pointIndex == 0)
                continue;

            characterStrandStruct.setPoint(
                    pointIndex,
                    characterStrandStruct.getX(pointIndex) + dragX * weight,
                    characterStrandStruct.getY(pointIndex) + drag.y * weight,
                    characterStrandStruct.getZ(pointIndex) + drag.z * weight);
        }

        restoreLengths(characterStrandStruct);
    }

    private void smooth(CharacterStrandStruct characterStrandStruct) {

        holdLengths(characterStrandStruct);

        for (int i = 0; i < groupPoints.size(); i++) {

            int pointIndex = groupPoints.getInt(i);

            if (pointIndex == 0 || pointIndex + 1 >= characterStrandStruct.getPointCount())
                continue;

            float share = groupWeights.getFloat(i) * CharacterEditorSetting.CHARACTER_HAIR_SMOOTH_RATE;
            float middleX = (
                    characterStrandStruct.getX(pointIndex - 1)
                            + characterStrandStruct.getX(pointIndex + 1)) * EngineSetting.HALF;
            float middleY = (
                    characterStrandStruct.getY(pointIndex - 1)
                            + characterStrandStruct.getY(pointIndex + 1)) * EngineSetting.HALF;
            float middleZ = (
                    characterStrandStruct.getZ(pointIndex - 1)
                            + characterStrandStruct.getZ(pointIndex + 1)) * EngineSetting.HALF;

            characterStrandStruct.setPoint(
                    pointIndex,
                    characterStrandStruct.getX(pointIndex) + (middleX - characterStrandStruct.getX(pointIndex)) * share,
                    characterStrandStruct.getY(pointIndex) + (middleY - characterStrandStruct.getY(pointIndex)) * share,
                    characterStrandStruct.getZ(pointIndex)
                            + (middleZ - characterStrandStruct.getZ(pointIndex)) * share);
        }

        restoreLengths(characterStrandStruct);
    }

    private void holdLengths(CharacterStrandStruct characterStrandStruct) {

        lengths.clear();

        for (int i = 0; i + 1 < characterStrandStruct.getPointCount(); i++)
            lengths.add(characterStrandStruct.getSegmentLength(i));
    }

    private void restoreLengths(CharacterStrandStruct characterStrandStruct) {
        for (int i = 1; i < characterStrandStruct.getPointCount(); i++) {

            characterStrandStruct.getPoint(i - 1, pointA);
            characterStrandStruct.getPoint(i, pointB);
            tangent.set(pointB).subtract(pointA);

            float distance = tangent.length();

            if (distance < CharacterEditorSetting.CHARACTER_HAIR_EPSILON)
                continue;

            tangent.multiply(lengths.getFloat(i - 1) / distance);
            characterStrandStruct.setPoint(i, pointA.x + tangent.x, pointA.y + tangent.y, pointA.z + tangent.z);
        }
    }

    private void grow(CharacterStrandStruct characterStrandStruct, float weight) {

        float amount = CharacterEditorSetting.CHARACTER_HAIR_GROW_RATE * weight;
        float spacing = CharacterEditorSetting.CHARACTER_HAIR_POINT_SPACING;

        while (amount > 0f) {

            int last = characterStrandStruct.getPointCount() - 1;
            float segment = characterStrandStruct.getSegmentLength(last - 1);

            characterStrandStruct.getPoint(last - 1, pointA);
            characterStrandStruct.getPoint(last, pointB);
            tangent.set(pointB).subtract(pointA);

            if (segment < CharacterEditorSetting.CHARACTER_HAIR_EPSILON)
                return;

            tangent.multiply(1f / segment);

            float step = segment < spacing ? Math.min(amount, spacing - segment) : Math.min(amount, spacing);

            if (segment < spacing)
                characterStrandStruct.setPoint(last, pointB.x + tangent.x * step, pointB.y + tangent.y * step,
                        pointB.z + tangent.z * step);
            else
                characterStrandStruct.addPoint(
                        pointB.x + tangent.x * step, pointB.y + tangent.y * step, pointB.z + tangent.z * step);

            amount -= step;
        }
    }

    private void shorten(CharacterStrandStruct characterStrandStruct, float weight) {

        float amount = CharacterEditorSetting.CHARACTER_HAIR_GROW_RATE * weight;

        while (amount > 0f) {

            int last = characterStrandStruct.getPointCount() - 1;
            float segment = characterStrandStruct.getSegmentLength(last - 1);
            float kept = segment - amount;

            if (kept > CharacterEditorSetting.CHARACTER_HAIR_SEGMENT_MIN
                    || last < CharacterEditorSetting.CHARACTER_HAIR_MIN_POINTS) {

                kept = Math.max(kept, CharacterEditorSetting.CHARACTER_HAIR_SEGMENT_MIN);
                characterStrandStruct.getPoint(last - 1, pointA);
                characterStrandStruct.getPoint(last, pointB);
                tangent.set(pointB).subtract(pointA)
                        .multiply(kept / Math.max(segment, CharacterEditorSetting.CHARACTER_HAIR_EPSILON));
                characterStrandStruct.setPoint(last, pointA.x + tangent.x, pointA.y + tangent.y, pointA.z + tangent.z);
                return;
            }

            characterStrandStruct.keepPoints(last);
            amount -= segment;
        }
    }

    private void cut(int strandIndex, CharacterStrandStruct characterStrandStruct) {

        int first = characterStrandStruct.getPointCount();

        for (int i = 0; i < groupPoints.size(); i++)
            first = Math.min(first, groupPoints.getInt(i));

        if (first < CharacterEditorSetting.CHARACTER_HAIR_MIN_POINTS)
            removed.set(strandIndex, true);
        else
            characterStrandStruct.keepPoints(first);
    }

    private void removeCut() {

        boolean any = false;

        for (int i = characterGroomInstance.getStrandCount() - 1; i >= 0; i--)
            if (removed.getBoolean(i)) {
                characterGroomInstance.getStrands().remove(i);
                any = true;
            }

        if (any)
            resolveTwins(characterEditorManager.isMirror());
    }

    // Pose \\

    Matrix4 resolveSkinning(CharacterStrandStruct characterStrandStruct, Matrix4[] skinningMatrices) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = characterEditorManager.getActiveMeshDocument();

        if (skinningMatrices == null || characterMeshDocumentInstance == null)
            return null;

        RigHandle rigHandle = characterMeshDocumentInstance.getMesh().getRigHandle();

        return rigHandle.hasBone(characterStrandStruct.getBoneName())
                ? skinningMatrices[rigHandle.getBoneIndex(characterStrandStruct.getBoneName())]
                : null;
    }

    // Selection \\

    void selectAll(boolean selected) {

        if (characterGroomInstance == null)
            return;

        for (int i = 0; i < characterGroomInstance.getStrandCount(); i++)
            characterGroomInstance.getStrand(i).setSelected(selected);

        changed();
    }

    private void invertSelection() {

        if (characterGroomInstance == null)
            return;

        for (int i = 0; i < characterGroomInstance.getStrandCount(); i++)
            characterGroomInstance.getStrand(i).setSelected(!characterGroomInstance.getStrand(i).isSelected());

        changed();
    }

    void deleteSelected() {

        if (characterGroomInstance == null || characterGroomInstance.getSelectedCount() == 0) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_NO_SELECTION);
            return;
        }

        int count = characterGroomInstance.getSelectedCount();

        beginStep();

        for (int i = characterGroomInstance.getStrandCount() - 1; i >= 0; i--)
            if (characterGroomInstance.getStrand(i).isSelected())
                characterGroomInstance.getStrands().remove(i);

        edited();
        endStep();
        characterEditorManager.setStatusMessage(count + CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_DELETED);
    }

    // Selected Values \\

    float getSelectedWidth() {
        return findSelected() != null
                ? findSelected().getWidth() / CharacterEditorSetting.CHARACTER_HAIR_WIDTH_UNIT
                : 0f;
    }

    float getSelectedTaper() {
        return findSelected() != null ? findSelected().getTaper() : 0f;
    }

    void setSelectedWidth(float millimetres) {

        float width = Math.max(ToolSetting.TOOL_HAIR_WIDTH_MIN, Math.min(ToolSetting.TOOL_HAIR_WIDTH_MAX,
                millimetres)) * CharacterEditorSetting.CHARACTER_HAIR_WIDTH_UNIT;

        editSelected(strand -> strand.setWidth(width));
    }

    void setSelectedTaper(float taper) {

        float clamped = Math.max(0f, Math.min(1f, taper));

        editSelected(strand -> strand.setTaper(clamped));
    }

    private void editSelected(Consumer<CharacterStrandStruct> edit) {

        if (characterGroomInstance == null || characterGroomInstance.getSelectedCount() == 0)
            return;

        beginStep();

        for (int i = 0; i < characterGroomInstance.getStrandCount(); i++)
            if (characterGroomInstance.getStrand(i).isSelected())
                edit.accept(characterGroomInstance.getStrand(i));

        edited();
        endStep();
    }

    private CharacterStrandStruct findSelected() {

        if (characterGroomInstance == null)
            return null;

        for (int i = 0; i < characterGroomInstance.getStrandCount(); i++)
            if (characterGroomInstance.getStrand(i).isSelected())
                return characterGroomInstance.getStrand(i);

        return null;
    }

    // From Worn \\

    void takeFromWorn(RiggedMeshStruct riggedMeshStruct, String featureName) {

        characterHairBranch.detectCards(riggedMeshStruct, cards);

        if (cards.isEmpty()) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_NO_WORN);
            return;
        }

        if (characterGroomInstance == null)
            adopt(createGroom(riggedMeshStruct.getRigHandle().getRigName(), featureName),
                    resolveFreeName(FileUtility.getFileName(featureName)));

        beginStep();

        for (int c = 0; c < cards.size(); c++)
            characterGroomInstance.getStrands().add(toStrand(riggedMeshStruct, cards.get(c)));

        if (characterGroomInstance.getSourceFeature().isEmpty())
            characterGroomInstance.setSourceFeature(featureName);

        edited();
        endStep();
        characterEditorManager.setStatusMessage(cards.size() + CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_FROM_WORN);
    }

    private String resolveFreeName(String name) {

        String free = name;

        for (int n = CharacterEditorSetting.CHARACTER_FREE_NAME_FIRST_NUMBER; resolveFile(free).exists(); n++)
            free = name + n;

        return free;
    }

    private CharacterStrandStruct toStrand(
            RiggedMeshStruct riggedMeshStruct,
            CharacterHairCardStruct characterHairCardStruct) {

        int rootVertex = characterHairCardStruct.getVertex(0);
        int face = findFace(riggedMeshStruct, rootVertex);
        float width = 0f;

        for (int i = 0; i < characterHairCardStruct.getVertices().size(); i++) {

            characterHairCardStruct.sampleAt(
                    characterHairCardStruct.reachAt(characterHairCardStruct.getVertexV(i)), pointA);
            pointB.set(
                    riggedMeshStruct.getX(characterHairCardStruct.getVertex(i)),
                    riggedMeshStruct.getY(characterHairCardStruct.getVertex(i)),
                    riggedMeshStruct.getZ(characterHairCardStruct.getVertex(i)));
            width = Math.max(
                    width,
                    (float) Math.sqrt(CharacterMeshUtility.distanceSquared(pointA, pointB))
                            * EngineSetting.RADIUS_SIDES);
        }

        CharacterMeshUtility.resolveFaceNormal(riggedMeshStruct, face, side);

        CharacterStrandStruct characterStrandStruct = new CharacterStrandStruct(
                side,
                resolveHeaviestBone(riggedMeshStruct, rootVertex),
                face != EngineSetting.INDEX_NOT_FOUND
                        ? riggedMeshStruct.getTextureName(riggedMeshStruct.getFaceTexture(face))
                        : materialsManager.getSelectedMaterial(),
                Math.max(width, ToolSetting.TOOL_HAIR_WIDTH_MIN * CharacterEditorSetting.CHARACTER_HAIR_WIDTH_UNIT),
                CharacterEditorSetting.CHARACTER_HAIR_TAPER_DEFAULT);
        int segments = Math.max(
                1,
                (int) Math.ceil(characterHairCardStruct.getLength()
                        / CharacterEditorSetting.CHARACTER_HAIR_POINT_SPACING));

        for (int i = 0; i <= segments; i++) {
            characterHairCardStruct.sampleAt(characterHairCardStruct.getLength() * i / segments, pointA);
            characterStrandStruct.addPoint(pointA.x, pointA.y, pointA.z);
        }

        return characterStrandStruct;
    }

    private static int findFace(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (riggedMeshStruct.usesVertex(f, vertexIndex))
                return f;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private static String resolveHeaviestBone(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {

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

    // Export \\

    boolean export() {

        if (characterGroomInstance == null) {
            this.refusal = CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_NO_GROOM;
            return false;
        }

        RigHandle rigHandle;

        try {
            rigHandle = rigManager.getRigHandleFromRigName(characterGroomInstance.getRigName());
        } catch (InternalException e) {
            this.refusal = e.getMessage();
            return false;
        }

        RiggedMeshStruct riggedMeshStruct = buildCards(rigHandle);

        if (riggedMeshStruct.getFaceCount() == 0) {
            this.refusal = CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_NO_STRANDS;
            return false;
        }

        ArpgObjectStruct sourceArpg = new ArpgObjectStruct();
        ArpgArrayStruct layout = new ArpgArrayStruct();
        File file = ArpgUtility.resolveFile(exportRoot, groomName);

        layout.add(GeometrySetting.RIGGED_MESH_POSITION_FLOATS);
        layout.add(GeometrySetting.RIGGED_MESH_UV_FLOATS);
        sourceArpg.addProperty(CharacterEditorSetting.CHARACTER_MODEL_FIELD_RIG, rigHandle.getRigName());
        sourceArpg.add(CharacterEditorSetting.CHARACTER_MODEL_FIELD_VAO, layout);
        file.getParentFile().mkdirs();

        if (!ArpgUtility.tryWriteObject(file, meshManager.toRiggedMeshArpg(riggedMeshStruct, sourceArpg))) {
            this.refusal = CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_NOT_WRITTEN + file.getName();
            return false;
        }

        characterEditorManager.setStatusMessage(
                CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_EXPORTED + file.getName());

        return true;
    }

    private RiggedMeshStruct buildCards(RigHandle rigHandle) {

        RiggedMeshStruct riggedMeshStruct = loadCap(rigHandle);

        for (int i = 0; i < characterGroomInstance.getStrandCount(); i++)
            if (characterGroomInstance.getStrand(i).getPointCount() >= CharacterEditorSetting.CHARACTER_HAIR_MIN_POINTS)
                layCard(riggedMeshStruct, rigHandle, characterGroomInstance.getStrand(i));

        return riggedMeshStruct;
    }

    private RiggedMeshStruct loadCap(RigHandle rigHandle) {

        RiggedMeshStruct emptyRiggedMeshStruct = new RiggedMeshStruct(rigHandle);
        InfoEntryStruct featureInfoEntryStruct =
                characterGroomInstance.getSourceFeature().isEmpty()
                        ? null
                        : infoManager.findEntry(
                                InfoSetting.INFO_SCHEMA_FEATURES, characterGroomInstance.getSourceFeature(),
                                characterGroomInstance.getSourceFeature());

        if (featureInfoEntryStruct == null)
            return emptyRiggedMeshStruct;

        String meshName = ArpgUtility.getString(
                featureInfoEntryStruct.getArpg(), CharacterEditorSetting.CHARACTER_HAIR_FIELD_MESH, "");
        File meshFile = ArpgUtility.resolveFile(new File(EngineSetting.MESH_PATH), meshName);
        ArpgObjectStruct meshArpg = meshFile.isFile() ? ArpgUtility.tryLoadObject(meshFile) : null;

        if (meshArpg == null || !meshManager.isRiggedMesh(meshArpg))
            return emptyRiggedMeshStruct;

        RiggedMeshStruct riggedMeshStruct;

        try {
            riggedMeshStruct = meshManager.parseRiggedMesh(meshArpg, rigHandle, meshFile.getName());
        } catch (InternalException e) {
            return emptyRiggedMeshStruct;
        }

        BooleanArrayList cardVertices = new BooleanArrayList();
        BooleanArrayList faceFlags = new BooleanArrayList();
        BooleanArrayList unused = new BooleanArrayList();

        characterHairBranch.detectCards(riggedMeshStruct, cards);
        cardVertices.size(riggedMeshStruct.getVertexCount());

        for (int c = 0; c < cards.size(); c++)
            for (int i = 0; i < cards.get(c).getVertices().size(); i++)
                cardVertices.set(cards.get(c).getVertex(i), true);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            boolean card = true;

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                card &= cardVertices.getBoolean(riggedMeshStruct.getFaceVertex(f, c));

            faceFlags.add(card);
        }

        riggedMeshStruct.removeFaces(faceFlags);
        unused.size(riggedMeshStruct.getVertexCount());

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
            unused.set(v, true);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                unused.set(riggedMeshStruct.getFaceVertex(f, c), false);

        riggedMeshStruct.removeVertices(unused, new IntArrayList());

        return riggedMeshStruct;
    }

    private void layCard(
            RiggedMeshStruct riggedMeshStruct,
            RigHandle rigHandle,
            CharacterStrandStruct characterStrandStruct) {

        int columns = CharacterEditorSetting.CHARACTER_HAIR_CARD_U.length;
        int rowFloats = CharacterStrandUtility.getRowFloats();
        int texture = riggedMeshStruct.resolveTexture(characterStrandStruct.getTextureName());
        int bone = rigHandle.getBoneIndex(characterStrandStruct.getBoneName());
        int first = riggedMeshStruct.getVertexCount();

        if (bone == EngineSetting.INDEX_NOT_FOUND)
            bone = Math.max(0, rigHandle.getBoneIndex(CharacterEditorSetting.CHARACTER_HAIR_DEFAULT_BONE));

        CharacterStrandUtility.resolveCardRows(characterStrandStruct, cardRows);

        for (int i = 0; i < characterStrandStruct.getPointCount(); i++) {

            int row = i * rowFloats;

            for (int u = 0; u < columns; u++) {

                int vertex = riggedMeshStruct.addVertex(0f, 0f, 0f);

                CharacterMeshUtility.setRoundedPosition(
                        riggedMeshStruct,
                        vertex,
                        cardRows.getFloat(row + u * EngineSetting.AXIS_COUNT),
                        cardRows.getFloat(row + u * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Y),
                        cardRows.getFloat(row + u * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Z));
                riggedMeshStruct.addInfluence(vertex, bone, 1f);
            }

            if (i == 0)
                continue;

            float vBefore = cardRows.getFloat(row - 1);
            float vAfter = cardRows.getFloat(row + rowFloats - 1);

            for (int u = 0; u + 1 < columns; u++)
                layCardFace(riggedMeshStruct, texture, first, i, u, vBefore, vAfter);
        }
    }

    private void layCardFace(
            RiggedMeshStruct riggedMeshStruct,
            int texture,
            int first,
            int row,
            int column,
            float vBefore,
            float vAfter) {

        int columns = CharacterEditorSetting.CHARACTER_HAIR_CARD_U.length;
        int before = first + (row - 1) * columns + column;
        int after = first + row * columns + column;
        float uLeft = CharacterEditorSetting.CHARACTER_HAIR_CARD_U[column];
        float uRight = CharacterEditorSetting.CHARACTER_HAIR_CARD_U[column + 1];
        int face = riggedMeshStruct.addFace(before, before + 1, after + 1, after, texture);

        riggedMeshStruct.setFaceZone(face, MeshZone.HAIR);
        riggedMeshStruct.setFaceUV(face, 0, uLeft, vBefore);
        riggedMeshStruct.setFaceUV(face, 1, uRight, vBefore);
        riggedMeshStruct.setFaceUV(face, GeometrySetting.QUAD_CORNER_THIRD, uRight, vAfter);
        riggedMeshStruct.setFaceUV(face, GeometrySetting.QUAD_CORNER_FOURTH, uLeft, vAfter);
    }

    // Import \\

    boolean isFeatureName(String featureName) {

        if (featureName.isEmpty())
            return false;

        String[] segments = featureName.split(InfoSetting.INFO_FOLDER_SEPARATOR);

        for (int i = 0; i < segments.length; i++)
            if (!FileUtility.isValidFileName(segments[i], EditorSetting.NAME_INPUT_MAX_LENGTH))
                return false;

        InfoEntryStruct featureInfoEntryStruct =
                infoManager.findEntry(InfoSetting.INFO_SCHEMA_FEATURES, featureName, featureName);

        return featureInfoEntryStruct == null
                || CharacterEditorSetting.CHARACTER_HAIR_SLOT.equals(
                        ArpgUtility.getString(
                                featureInfoEntryStruct.getArpg(), CharacterEditorSetting.CHARACTER_HAIR_FIELD_SLOT,
                                ""));
    }

    String getDefaultFeatureName() {

        if (characterGroomInstance != null && !characterGroomInstance.getSourceFeature().isEmpty())
            return characterGroomInstance.getSourceFeature();

        return CharacterEditorSetting.CHARACTER_HAIR_DEFAULT_FEATURE_FOLDER
                + (characterGroomInstance != null ? groomName : "");
    }

    String importExport(File file, String featureName) {

        if (WorkspaceUtility.toName(exportRoot, file) == null) {
            this.refusal = CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_NOT_EXPORT;
            return null;
        }

        ArpgObjectStruct meshArpg = ArpgUtility.tryLoadObject(file);

        if (meshArpg == null || !meshManager.isRiggedMesh(meshArpg)) {
            this.refusal = CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_NOT_READ + file.getName();
            return null;
        }

        String meshName = CharacterEditorSetting.CHARACTER_MODEL_IMPORT_FOLDER + featureName
                + CharacterEditorSetting.CHARACTER_HAIR_MESH_SUFFIX;
        File meshFile = ArpgUtility.resolveFile(new File(EngineSetting.MESH_PATH), meshName);

        this.refusal = assignHairRig(meshArpg, meshName, featureName);

        if (refusal != null)
            return null;

        meshFile.getParentFile().mkdirs();

        if (!ArpgUtility.tryWriteObject(meshFile, meshArpg)) {
            this.refusal = CharacterEditorSetting.CHARACTER_HAIR_MESSAGE_NOT_WRITTEN + meshName;
            return null;
        }

        meshManager.addMeshFile(meshName, meshFile);

        if (infoManager.hasDocument(InfoSetting.INFO_SCHEMA_FEATURES, featureName))
            infoManager.editEntry(InfoSetting.INFO_SCHEMA_FEATURES, featureName, featureName, feature ->
                    feature.addProperty(CharacterEditorSetting.CHARACTER_HAIR_FIELD_MESH, meshName));
        else
            infoManager.createDocument(InfoSetting.INFO_SCHEMA_FEATURES, featureName, feature ->
                    fillFeature(feature, meshName));

        if (!infoManager.saveDocument(InfoSetting.INFO_SCHEMA_FEATURES, featureName)) {
            this.refusal = infoManager.getRefusal();
            return null;
        }

        return meshName;
    }

    private String assignHairRig(ArpgObjectStruct meshArpg, String meshName, String featureName) {

        if (meshManager.hasMesh(meshName)) {
            meshArpg.addProperty(CharacterEditorSetting.CHARACTER_MODEL_FIELD_RIG,
                    meshManager.getMeshHandleFromMeshName(meshName).getRigHandle().getRigName());
            return null;
        }

        RigHandle exportRigHandle = rigManager.getRigHandleFromRigName(
                ArpgUtility.validateString(meshArpg, CharacterEditorSetting.CHARACTER_MODEL_FIELD_RIG));

        if (exportRigHandle.isFollower())
            return null;

        String rigName = characterWorkspaceBranch.resolveNewRigName(
                CharacterEditorSetting.CHARACTER_HAIR_RIG_FOLDER + FileUtility.getFileName(featureName));
        String rigRefusal = characterWorkspaceBranch.writeFollowerRig(rigName, exportRigHandle);

        if (rigRefusal != null)
            return rigRefusal;

        meshArpg.addProperty(CharacterEditorSetting.CHARACTER_MODEL_FIELD_RIG, rigName);

        return null;
    }

    private static void fillFeature(ArpgObjectStruct feature, String meshName) {

        ObjectArrayList<String> defaultKeys = new ObjectArrayList<>(feature.keySet());

        for (int i = 0; i < defaultKeys.size(); i++)
            feature.remove(defaultKeys.get(i));

        feature.addProperty(
                CharacterEditorSetting.CHARACTER_HAIR_FIELD_SLOT, CharacterEditorSetting.CHARACTER_HAIR_SLOT);
        feature.addProperty(CharacterEditorSetting.CHARACTER_HAIR_FIELD_MESH, meshName);
    }

    void laySprings(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        characterRigBranch.addHairLocks(characterMeshDocumentInstance.getMesh());
        characterWeightBranch.weighLocks(characterMeshDocumentInstance);
        characterMeshBranch.save(characterMeshDocumentInstance);
    }

    // Rows \\

    void buildPropertyRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        if (characterGroomInstance == null) {
            rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_HAIR_HEADER_NO_GROOM));
            return;
        }

        rows.add(CharacterViewRowStruct.header(
                dirty ? groomName + CharacterEditorSetting.CHARACTER_VIEW_DIRTY_MARKER : groomName));
        rows.add(
                CharacterViewRowStruct.header(
                        characterGroomInstance.getStrandCount() + CharacterEditorSetting.CHARACTER_HAIR_LABEL_STRANDS
                                + CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR
                                + characterGroomInstance.getSelectedCount()
                                + CharacterEditorSetting.CHARACTER_HAIR_LABEL_SELECTED));
        rows.add(CharacterViewRowStruct.choice(
                CharacterEditorSetting.CHARACTER_HAIR_KEY_MATERIAL,
                CharacterEditorSetting.CHARACTER_HAIR_LABEL_MATERIAL,
                getValueText(CharacterEditorSetting.CHARACTER_HAIR_KEY_MATERIAL)));

        if (characterGroomInstance.getSelectedCount() == 0)
            return;

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_HAIR_HEADER_SELECTED));
        rows.add(CharacterViewRowStruct.number(
                CharacterEditorSetting.CHARACTER_HAIR_KEY_WIDTH,
                CharacterEditorSetting.CHARACTER_HAIR_LABEL_WIDTH,
                getValueText(CharacterEditorSetting.CHARACTER_HAIR_KEY_WIDTH)));
        rows.add(CharacterViewRowStruct.number(
                CharacterEditorSetting.CHARACTER_HAIR_KEY_TAPER,
                CharacterEditorSetting.CHARACTER_HAIR_LABEL_TAPER,
                getValueText(CharacterEditorSetting.CHARACTER_HAIR_KEY_TAPER)));
    }

    // Keys \\

    boolean handles(String keyName) {
        return keyName.startsWith(CharacterEditorSetting.CHARACTER_HAIR_KEY_PREFIX);
    }

    String getValueText(String key) {
        return switch (CharacterViewUtility.getKeyName(key)) {
            case CharacterEditorSetting.CHARACTER_HAIR_KEY_MATERIAL -> CharacterViewUtility.toResourceLabel(
                    materialsManager.getSelectedMaterial());
            case CharacterEditorSetting.CHARACTER_HAIR_KEY_WIDTH ->
                    CharacterViewUtility.formatNumber(getSelectedWidth());
            case CharacterEditorSetting.CHARACTER_HAIR_KEY_TAPER ->
                    CharacterViewUtility.formatNumber(getSelectedTaper());
            default -> "";
        };
    }

    boolean isValueValid(String key, String text) {

        String keyName = CharacterViewUtility.getKeyName(key);

        return (keyName.equals(CharacterEditorSetting.CHARACTER_HAIR_KEY_WIDTH)
                || keyName.equals(CharacterEditorSetting.CHARACTER_HAIR_KEY_TAPER))
                && findSelected() != null && CharacterViewUtility.isNumber(text);
    }

    void setValue(String key, String text) {

        float value = CharacterViewUtility.parseNumber(text);

        if (CharacterViewUtility.getKeyName(key).equals(CharacterEditorSetting.CHARACTER_HAIR_KEY_WIDTH))
            setSelectedWidth(value);
        else
            setSelectedTaper(value);
    }

    void step(String key, int direction) {

        if (findSelected() == null)
            return;

        if (CharacterViewUtility.getKeyName(key).equals(CharacterEditorSetting.CHARACTER_HAIR_KEY_WIDTH))
            setSelectedWidth(getSelectedWidth() + direction * CharacterEditorSetting.CHARACTER_HAIR_WIDTH_STEP);
        else if (CharacterViewUtility.getKeyName(key).equals(CharacterEditorSetting.CHARACTER_HAIR_KEY_TAPER))
            setSelectedTaper(getSelectedTaper() + direction * CharacterEditorSetting.CHARACTER_HAIR_TAPER_STEP);
    }

    void act(String key) {
        switch (CharacterViewUtility.getKeyName(key)) {
            case CharacterEditorSetting.CHARACTER_HAIR_KEY_FROM_WORN -> characterEditorManager.takeHairFromWorn();
            case CharacterEditorSetting.CHARACTER_HAIR_KEY_SELECT_ALL -> selectAll(true);
            case CharacterEditorSetting.CHARACTER_HAIR_KEY_SELECT_NONE -> selectAll(false);
            case CharacterEditorSetting.CHARACTER_HAIR_KEY_SELECT_INVERT -> invertSelection();
            case CharacterEditorSetting.CHARACTER_HAIR_KEY_DELETE -> deleteSelected();
            default -> {
            }
        }
    }

    void cycle(int direction) {

        materialsManager.cycleMaterial(direction);
        changed();
    }

    // Accessible \\

    boolean hasGroom() {
        return characterGroomInstance != null;
    }

    CharacterGroomInstance getGroom() {
        return characterGroomInstance;
    }

    String getGroomName() {
        return groomName;
    }

    int getRevision() {
        return revision;
    }

    String getRefusal() {
        return refusal;
    }
}

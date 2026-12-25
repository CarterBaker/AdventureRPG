package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.io.File;
import java.util.Locale;

import application.bootstrap.animationpipeline.animation.AnimationChannel;
import application.bootstrap.animationpipeline.animationmanager.AnimationManager;
import application.bootstrap.animationpipeline.util.AnimationCurveArpgUtility;
import application.bootstrap.entitypipeline.animationtreemanager.AnimationTreeManager;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.rigmanager.RigManager;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.fitmanager.FitManager;
import application.bootstrap.itempipeline.itemdefinition.EquipmentSide;
import application.bootstrap.itempipeline.util.ItemRegistryUtility;
import application.bootstrap.progressionpipeline.gendermanager.GenderManager;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.characterdocument.CharacterDocumentInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.filemenupipeline.util.WorkspaceUtility;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.runtime.EditorSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import engine.util.mathematics.curves.CurveKeyMode;
import engine.util.mathematics.curves.CurveStruct;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterWorkspaceBranch extends BranchPackage {

    /*
     * The character models of the workspace, as a modelling tool keeps its
     * skinned meshes apart from the engine that imports them: each a rigged
     * mesh file in the workspace's Characters folder, skinned to one of the
     * game's rigs the way a skeletal mesh is skinned to a shared skeleton. A
     * new model holds only the rig it stands on, blank until its first part
     * is placed. A model with a body is made known to the mesh loader under
     * a workspace name and previewed through a race built in memory alone,
     * its one gender, material and animation tree taken from a race already
     * on that rig and its look and anchors with them, or, on a rig no race
     * stands on (an item's), the game's first gender in the standalone
     * material moving by the rig's own animation tree, so every character
     * tool works on it as on any character; it is never written as a race.
     * Import brings the model into the game: its mesh written among the
     * game's meshes and worn by a gender of a race (one already on the rig,
     * or a new one made with that gender alone, looking like the race it was
     * previewed beside and not yet offered to the player), and an entity of
     * the race made when one is named, or, named an item worn on the body,
     * worn as that item on the model's rig: its mesh written among the
     * game's worn meshes and listed in the item's worn models for the gender
     * named or every gender and the side named or either, in place of any it
     * held for the same rig, gender and side. The model's file stays in the workspace to be worked and
     * imported again. The parts of an item pattern open here too, each the
     * game's own mesh worked where it lies, so an item built from a pattern
     * takes no import.
     */

    // Internal
    private CharacterMeshBranch characterMeshBranch;
    private InfoManager infoManager;
    private FitManager fitManager;
    private MeshManager meshManager;
    private RigManager rigManager;
    private AnimationManager animationManager;
    private AnimationTreeManager animationTreeManager;
    private GenderManager genderManager;

    // Directory
    private File modelRoot;

    // Status
    private String refusal;

    // Scratch
    private ArpgObjectStruct foundRaceArpg;
    private String foundGenderName;

    // Internal \\

    @Override
    protected void create() {
        this.modelRoot =
                WorkspaceUtility.resolveFolder(internal.path, CharacterEditorSetting.CHARACTER_WORKSPACE_DIRECTORY);
    }

    @Override
    protected void get() {

        this.characterMeshBranch = get(CharacterMeshBranch.class);
        this.infoManager = get(InfoManager.class);
        this.fitManager = get(FitManager.class);
        this.meshManager = get(MeshManager.class);
        this.rigManager = get(RigManager.class);
        this.animationManager = get(AnimationManager.class);
        this.animationTreeManager = get(AnimationTreeManager.class);
        this.genderManager = get(GenderManager.class);
    }

    // Files \\

    File getFolder() {
        return modelRoot;
    }

    String toModelName(File file) {
        return WorkspaceUtility.toName(modelRoot, file);
    }

    boolean isNameAvailable(String modelName) {
        return FileUtility.isValidFileName(modelName, EditorSetting.NAME_INPUT_MAX_LENGTH)
                && !resolveFile(modelName).exists();
    }

    boolean isRig(String rigName) {
        return infoManager.hasDocument(InfoSetting.INFO_SCHEMA_RIGS, rigName);
    }

    boolean hasModel(String modelName) {
        return resolveFile(modelName).exists();
    }

    private File resolveFile(String modelName) {
        return ArpgUtility.resolveFile(modelRoot, modelName);
    }

    private static String toWorkspaceMeshName(String modelName, String rigName) {
        return CharacterEditorSetting.CHARACTER_WORKSPACE_PREFIX + modelName + InfoSetting.INFO_FOLDER_SEPARATOR
                + rigName;
    }

    private static String toWorkspaceName(String modelName) {
        return CharacterEditorSetting.CHARACTER_WORKSPACE_PREFIX + modelName;
    }

    // New \\

    boolean create(String modelName, String rigName) {

        ArpgObjectStruct modelArpg = new ArpgObjectStruct();

        modelArpg.addProperty(CharacterEditorSetting.CHARACTER_MODEL_FIELD_RIG, rigName);
        resolveFile(modelName).getParentFile().mkdirs();

        return ArpgUtility.tryWriteObject(resolveFile(modelName), modelArpg);
    }

    // Open \\

    CharacterDocumentInstance open(String modelName) {

        ArpgObjectStruct modelArpg = ArpgUtility.tryLoadObject(resolveFile(modelName));

        if (modelArpg == null || !ArpgUtility.hasString(modelArpg, CharacterEditorSetting.CHARACTER_MODEL_FIELD_RIG)) {
            this.refusal = CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_NOT_READ + modelName;
            return null;
        }

        RigHandle rigHandle;

        try {
            rigHandle = rigManager.getRigHandleFromRigName(
                    modelArpg.get(CharacterEditorSetting.CHARACTER_MODEL_FIELD_RIG).getAsString());
        } catch (InternalException e) {
            this.refusal = e.getMessage();
            return null;
        }

        CharacterDocumentInstance characterDocumentInstance = create(CharacterDocumentInstance.class);

        characterDocumentInstance.constructModel(toWorkspaceName(modelName), modelName, rigHandle);

        if (ArpgUtility.hasObject(modelArpg, CharacterEditorSetting.CHARACTER_MODEL_FIELD_GEOMETRY)
                && !registerBody(characterDocumentInstance))
            return null;

        return characterDocumentInstance;
    }

    // Item Patterns \\

    CharacterDocumentInstance openItemPattern(String itemPatternName, ObjectArrayList<String> partMeshNames) {

        for (int i = 0; i < partMeshNames.size(); i++) {

            MeshHandle meshHandle = meshManager.getMeshHandleFromMeshName(partMeshNames.get(i));

            if (!meshHandle.hasRig())
                continue;

            CharacterDocumentInstance characterDocumentInstance = create(CharacterDocumentInstance.class);

            characterDocumentInstance.constructModel(
                    toWorkspaceName(itemPatternName), itemPatternName, meshHandle.getRigHandle());
            characterDocumentInstance.setPartMeshNames(partMeshNames);
            showItemPart(characterDocumentInstance, meshHandle.getMeshName());
            return characterDocumentInstance;
        }

        return null;
    }

    boolean showItemPart(CharacterDocumentInstance characterDocumentInstance, String partMeshName) {

        MeshHandle meshHandle = meshManager.getMeshHandleFromMeshName(partMeshName);

        if (!meshHandle.hasRig()) {
            this.refusal = CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_NOT_READ + partMeshName;
            return false;
        }

        characterDocumentInstance.showPart(
                partMeshName, buildTemplate(meshHandle.getRigHandle().getRigName(), partMeshName));

        return true;
    }

    // Body \\

    boolean writeBody(CharacterDocumentInstance characterDocumentInstance, RiggedMeshStruct riggedMeshStruct) {
        return writeModel(characterDocumentInstance.getModelName(), riggedMeshStruct)
                && registerBody(characterDocumentInstance);
    }

    boolean writeModel(String modelName, RiggedMeshStruct riggedMeshStruct) {

        ArpgObjectStruct sourceArpg = new ArpgObjectStruct();
        ArpgArrayStruct layout = new ArpgArrayStruct();
        File file = resolveFile(modelName);

        layout.add(GeometrySetting.RIGGED_MESH_POSITION_FLOATS);
        layout.add(GeometrySetting.RIGGED_MESH_UV_FLOATS);
        sourceArpg.addProperty(
                CharacterEditorSetting.CHARACTER_MODEL_FIELD_RIG, riggedMeshStruct.getRigHandle().getRigName());
        sourceArpg.add(CharacterEditorSetting.CHARACTER_MODEL_FIELD_VAO, layout);
        file.getParentFile().mkdirs();

        if (!ArpgUtility.tryWriteObject(file, meshManager.toRiggedMeshArpg(riggedMeshStruct, sourceArpg))) {
            this.refusal = CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_NOT_WRITTEN + modelName;
            return false;
        }

        return true;
    }

    private boolean registerBody(CharacterDocumentInstance characterDocumentInstance) {

        String meshName = toWorkspaceMeshName(
                characterDocumentInstance.getModelName(),
                characterDocumentInstance.getRigHandle().getRigName());
        File file = resolveFile(characterDocumentInstance.getModelName());
        ArpgObjectStruct templateArpg = buildTemplate(characterDocumentInstance.getRigHandle().getRigName(), meshName);

        if (templateArpg == null) {
            this.refusal =
                    CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_NO_RACE
                            + characterDocumentInstance.getRigHandle().getRigName();
            return false;
        }

        meshManager.addMeshFile(meshName, file);
        characterMeshBranch.addMeshFile(meshName, file);
        characterDocumentInstance.setTemplate(templateArpg);

        return true;
    }

    // Template \\

    private ArpgObjectStruct buildTemplate(String rigName, String meshName) {
        return buildRace(rigName, meshName, null);
    }

    private ArpgObjectStruct buildRace(String rigName, String meshName, String genderName) {

        ArpgObjectStruct gender = resolveGender(rigName);

        if (gender == null)
            return null;

        ArpgObjectStruct raceArpg = new ArpgObjectStruct();
        ArpgObjectStruct gendersArpg = new ArpgObjectStruct();

        gendersArpg.add(genderName != null ? genderName : foundGenderName, toGender(gender, meshName));
        raceArpg.addProperty(CharacterEditorSetting.CHARACTER_MODEL_FIELD_SPECIES, foundRaceArpg != null
                ? foundRaceArpg.get(CharacterEditorSetting.CHARACTER_MODEL_FIELD_SPECIES).getAsString()
                : CharacterEditorSetting.CHARACTER_MODEL_STANDALONE_SPECIES);
        raceArpg.add(CharacterEditorSetting.CHARACTER_MODEL_FIELD_GENDERS, gendersArpg);
        copyField(foundRaceArpg, raceArpg, CharacterEditorSetting.CHARACTER_MODEL_FIELD_EQUIPMENT);

        if (foundRaceArpg != null
                && ArpgUtility.hasObject(foundRaceArpg, CharacterEditorSetting.CHARACTER_MODEL_FIELD_APPEARANCE)) {

            ArpgObjectStruct sourceLook =
                    foundRaceArpg.getAsObject(CharacterEditorSetting.CHARACTER_MODEL_FIELD_APPEARANCE);
            ArpgObjectStruct look = new ArpgObjectStruct();

            for (int i = 0; i < CharacterEditorSetting.CHARACTER_MODEL_LOOK_FIELDS.length; i++)
                copyField(sourceLook, look, CharacterEditorSetting.CHARACTER_MODEL_LOOK_FIELDS[i]);

            raceArpg.add(CharacterEditorSetting.CHARACTER_MODEL_FIELD_APPEARANCE, look);
        }

        return raceArpg;
    }

    private static void copyField(ArpgObjectStruct source, ArpgObjectStruct target, String key) {
        if (source != null && source.has(key))
            target.add(key, source.get(key).deepCopy());
    }

    private ArpgObjectStruct findGender(String rigName, String raceName) {

        ObjectArrayList<InfoEntryStruct> races = infoManager.getEntries(InfoSetting.INFO_SCHEMA_RACES);

        for (int r = 0; r < races.size(); r++) {

            InfoEntryStruct raceInfoEntryStruct = races.get(r);

            if (raceName != null && !raceInfoEntryStruct.getEntryName().equals(raceName)
                    || !ArpgUtility.hasObject(
                            raceInfoEntryStruct.getArpg(), CharacterEditorSetting.CHARACTER_MODEL_FIELD_GENDERS))
                continue;

            ArpgObjectStruct gendersArpg =
                    raceInfoEntryStruct.getArpg().getAsObject(CharacterEditorSetting.CHARACTER_MODEL_FIELD_GENDERS);

            for (String genderName : gendersArpg.keySet()) {

                ArpgObjectStruct gender = gendersArpg.getAsObject(genderName);

                if (!rigName.equals(
                        ArpgUtility.getString(gender, CharacterEditorSetting.CHARACTER_MODEL_FIELD_RIG, "")))
                    continue;

                this.foundRaceArpg = raceInfoEntryStruct.getArpg();
                this.foundGenderName = genderName;
                return gender;
            }
        }

        return null;
    }

    private ArpgObjectStruct resolveGender(String rigName) {

        ArpgObjectStruct gender = findGender(rigName, null);

        return gender != null ? gender : buildStandaloneGender(rigName);
    }

    private ArpgObjectStruct buildStandaloneGender(String rigName) {

        String treeName = findAnimationTree(rigName);
        ObjectArrayList<InfoEntryStruct> genders = infoManager.getEntries(InfoSetting.INFO_SCHEMA_GENDERS);

        if (treeName == null || genders.isEmpty())
            return null;

        ArpgObjectStruct gender = new ArpgObjectStruct();

        gender.addProperty(CharacterEditorSetting.CHARACTER_MODEL_FIELD_RIG, rigName);
        gender.addProperty(
                CharacterEditorSetting.CHARACTER_MODEL_FIELD_MATERIAL,
                CharacterEditorSetting.CHARACTER_MODEL_STANDALONE_MATERIAL);
        gender.addProperty(CharacterEditorSetting.CHARACTER_MODEL_FIELD_ANIMATION_TREE, treeName);

        this.foundRaceArpg = null;
        this.foundGenderName = genders.get(0).getEntryName();

        return gender;
    }

    private String findAnimationTree(String rigName) {

        ObjectArrayList<InfoEntryStruct> trees = infoManager.getEntries(InfoSetting.INFO_SCHEMA_ANIMATION_TREES);

        for (int i = 0; i < trees.size(); i++)
            if (rigName.equals(ArpgUtility.getString(
                    trees.get(i).getArpg(), CharacterEditorSetting.CHARACTER_MODEL_FIELD_RIG, "")))
                return trees.get(i).getEntryName();

        return null;
    }

    private static ArpgObjectStruct toGender(ArpgObjectStruct source, String meshName) {

        ArpgObjectStruct gender = new ArpgObjectStruct();

        gender.addProperty(CharacterEditorSetting.CHARACTER_MODEL_FIELD_MESH, meshName);

        for (int i = 0; i < CharacterEditorSetting.CHARACTER_MODEL_GENDER_FIELDS.length; i++) {

            String key = CharacterEditorSetting.CHARACTER_MODEL_GENDER_FIELDS[i];

            gender.addProperty(key, ArpgUtility.getString(source, key, ""));
        }

        return gender;
    }

    // Import \\

    boolean isImportRace(CharacterDocumentInstance characterDocumentInstance, String raceName) {

        if (!FileUtility.isValidFileName(raceName, EditorSetting.NAME_INPUT_MAX_LENGTH))
            return false;

        return !infoManager.hasDocument(InfoSetting.INFO_SCHEMA_RACES, raceName)
                || findGender(characterDocumentInstance.getRigHandle().getRigName(), raceName) != null;
    }

    boolean isImportGender(String genderName) {
        return genderManager.hasGender(genderName);
    }

    boolean isImportEntity(String entityName) {
        return entityName.isEmpty()
                || FileUtility.isValidFileName(entityName, EditorSetting.NAME_INPUT_MAX_LENGTH)
                && !infoManager.hasDocument(InfoSetting.INFO_SCHEMA_ENTITIES, entityName);
    }

    String importModel(
            CharacterDocumentInstance characterDocumentInstance,
            String raceName,
            String genderName,
            String entityName) {

        String meshName = CharacterEditorSetting.CHARACTER_MODEL_IMPORT_FOLDER + raceName.toLowerCase(Locale.ROOT)
                + InfoSetting.INFO_FOLDER_SEPARATOR + FileUtility.getFileName(characterDocumentInstance.getModelName());
        File meshFile = ArpgUtility.resolveFile(new File(EngineSetting.MESH_PATH), meshName);
        ArpgObjectStruct modelArpg = ArpgUtility.tryLoadObject(resolveFile(characterDocumentInstance.getModelName()));

        meshFile.getParentFile().mkdirs();

        if (modelArpg == null || !ArpgUtility.tryWriteObject(meshFile, modelArpg))
            return CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_NOT_WRITTEN + meshName;

        meshManager.addMeshFile(meshName, meshFile);

        ArpgObjectStruct gender =
                toGender(resolveGender(characterDocumentInstance.getRigHandle().getRigName()), meshName);

        if (infoManager.hasDocument(InfoSetting.INFO_SCHEMA_RACES, raceName))
            infoManager.editEntry(InfoSetting.INFO_SCHEMA_RACES, raceName, raceName, race -> wearGender(
                    CharacterViewUtility.requireObject(race, CharacterEditorSetting.CHARACTER_MODEL_FIELD_GENDERS),
                    genderName,
                    gender,
                    meshName));
        else
            infoManager.createDocument(InfoSetting.INFO_SCHEMA_RACES, raceName, race -> fillRace(
                    race,
                    buildRace(characterDocumentInstance.getRigHandle().getRigName(), meshName, genderName)));

        if (!infoManager.saveDocument(InfoSetting.INFO_SCHEMA_RACES, raceName))
            return infoManager.getRefusal();

        if (entityName.isEmpty())
            return null;

        infoManager.createDocument(InfoSetting.INFO_SCHEMA_ENTITIES, entityName, entity -> entity.addProperty(
                CharacterEditorSetting.CHARACTER_EDITOR_FIELD_RACE, raceName));

        return infoManager.saveDocument(InfoSetting.INFO_SCHEMA_ENTITIES, entityName)
                ? null
                : infoManager.getRefusal();
    }

    // Rig \\

    String moveToNewRig(CharacterDocumentInstance characterDocumentInstance, boolean follow) {

        String sourceRig = characterDocumentInstance.getRigHandle().getRigName();
        InfoEntryStruct sourceInfoEntryStruct =
                infoManager.findEntry(InfoSetting.INFO_SCHEMA_RIGS, sourceRig, sourceRig);
        ArpgObjectStruct modelArpg = ArpgUtility.tryLoadObject(resolveFile(characterDocumentInstance.getModelName()));

        if (sourceInfoEntryStruct == null || modelArpg == null)
            return CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_NOT_READ + characterDocumentInstance.getModelName();

        String rigName = resolveNewRigName(FileUtility.getFileName(characterDocumentInstance.getModelName()));
        String folder = rigName.toLowerCase(Locale.ROOT) + InfoSetting.INFO_FOLDER_SEPARATOR;
        String clipName = folder + rigName + CharacterEditorSetting.CHARACTER_RIG_REST_CLIP_SUFFIX;
        String treeName = folder + rigName + CharacterEditorSetting.CHARACTER_RIG_REST_TREE_SUFFIX;
        ArpgObjectStruct rigArpg = follow
                ? buildFollowerRig(sourceRig, sourceInfoEntryStruct.getArpg())
                : sourceInfoEntryStruct.getArpg().deepCopy().getAsObject();
        String rootBone = rigArpg.getAsArray(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES).get(0).getAsObject()
                .get(CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME).getAsString();

        String refusal = writeContent(InfoSetting.INFO_SCHEMA_RIGS, rigName, rigArpg);

        if (refusal == null)
            refusal = writeContent(InfoSetting.INFO_SCHEMA_ANIMATIONS, clipName, buildRestClip(rigName, rootBone));

        if (refusal == null)
            refusal = writeContent(
                    InfoSetting.INFO_SCHEMA_ANIMATION_TREES, treeName, buildRestTree(rigName, clipName));

        if (refusal != null)
            return refusal;

        rigManager.addRigFile(rigName, ArpgUtility.resolveFile(new File(EngineSetting.RIG_PATH), rigName));
        animationManager.addAnimationFile(
                clipName, ArpgUtility.resolveFile(new File(EngineSetting.ANIMATION_PATH), clipName));
        animationTreeManager.addAnimationTreeFile(
                treeName, ArpgUtility.resolveFile(new File(EngineSetting.ANIMATION_TREE_PATH), treeName));

        modelArpg.addProperty(CharacterEditorSetting.CHARACTER_MODEL_FIELD_RIG, rigName);

        return ArpgUtility.tryWriteObject(resolveFile(characterDocumentInstance.getModelName()), modelArpg)
                ? null
                : CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_NOT_WRITTEN + characterDocumentInstance.getModelName();
    }

    String writeFollowerRig(String rigName, RigHandle leaderRigHandle) {

        String leaderName = leaderRigHandle.getRigName();
        InfoEntryStruct leaderInfoEntryStruct =
                infoManager.findEntry(InfoSetting.INFO_SCHEMA_RIGS, leaderName, leaderName);

        if (leaderInfoEntryStruct == null)
            return CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_NOT_READ + leaderName;

        String refusal = writeContent(
                InfoSetting.INFO_SCHEMA_RIGS, rigName, buildFollowerRig(leaderName, leaderInfoEntryStruct.getArpg()));

        if (refusal != null)
            return refusal;

        rigManager.addRigFile(rigName, ArpgUtility.resolveFile(new File(EngineSetting.RIG_PATH), rigName));

        return null;
    }

    private static ArpgObjectStruct buildFollowerRig(String leaderName, ArpgObjectStruct leaderArpg) {

        ArpgObjectStruct rigArpg = new ArpgObjectStruct();
        ArpgArrayStruct bones = new ArpgArrayStruct();
        ArpgArrayStruct leaderBones = leaderArpg.getAsArray(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES);

        for (int i = 0; i < leaderBones.size(); i++) {

            ArpgObjectStruct bone = leaderBones.get(i).getAsObject().deepCopy();

            bone.remove(CharacterEditorSetting.CHARACTER_RIG_FIELD_SLIDERS);
            bones.add(bone);
        }

        rigArpg.addProperty(CharacterEditorSetting.CHARACTER_RIG_FIELD_FOLLOWS, leaderName);
        rigArpg.add(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES, bones);

        return rigArpg;
    }

    String resolveNewRigName(String stem) {

        String rigName = stem + CharacterEditorSetting.CHARACTER_RIG_NEW_SUFFIX;
        int number = CharacterEditorSetting.CHARACTER_FREE_NAME_FIRST_NUMBER;

        while (infoManager.hasDocument(InfoSetting.INFO_SCHEMA_RIGS, rigName))
            rigName = stem + CharacterEditorSetting.CHARACTER_RIG_NEW_SUFFIX + number++;

        return rigName;
    }

    private String writeContent(String schemaName, String definitionName, ArpgObjectStruct contentArpg) {

        infoManager.createDocument(schemaName, definitionName, content -> replaceFields(content, contentArpg));

        return infoManager.saveDocument(schemaName, definitionName) ? null : infoManager.getRefusal();
    }

    private static ArpgObjectStruct buildRestClip(String rigName, String rootBone) {

        ArpgObjectStruct clip = new ArpgObjectStruct();
        ArpgObjectStruct tracks = new ArpgObjectStruct();
        CurveStruct[] curves = new CurveStruct[AnimationChannel.SLOT_COUNT];
        CurveStruct restCurveStruct = new CurveStruct(AnimationCurveArpgUtility.resolveEnds(true));
        float[] times = CharacterEditorSetting.CHARACTER_RIG_REST_KEY_TIMES;

        for (int i = 0; i < times.length; i++)
            restCurveStruct.addKey(times[i], AnimationChannel.ROTATION.getDefaultValue(), CurveKeyMode.AUTO);

        curves[AnimationChannel.ROTATION.toSlot(0)] = restCurveStruct;
        tracks.add(rootBone, AnimationCurveArpgUtility.writeTrack(curves));
        clip.addProperty(CharacterEditorSetting.CHARACTER_MODEL_FIELD_RIG, rigName);
        clip.addProperty(CharacterEditorSetting.CHARACTER_RIG_FIELD_LOOP, true);
        clip.add(CharacterEditorSetting.CHARACTER_RIG_FIELD_TRACKS, tracks);

        return clip;
    }

    private static ArpgObjectStruct buildRestTree(String rigName, String clipName) {

        ArpgObjectStruct tree = new ArpgObjectStruct();
        ArpgArrayStruct layers = new ArpgArrayStruct();
        ArpgObjectStruct layer = new ArpgObjectStruct();
        ArpgObjectStruct nodes = new ArpgObjectStruct();
        ArpgObjectStruct node = new ArpgObjectStruct();

        node.addProperty(CharacterEditorSetting.CHARACTER_RIG_FIELD_CLIP, clipName);
        nodes.add(CharacterEditorSetting.CHARACTER_RIG_REST_NODE, node);
        layer.addProperty(
                CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME, CharacterEditorSetting.CHARACTER_RIG_REST_LAYER);
        layer.add(CharacterEditorSetting.CHARACTER_RIG_FIELD_NODES, nodes);
        layer.addProperty(
                CharacterEditorSetting.CHARACTER_RIG_FIELD_DEFAULT, CharacterEditorSetting.CHARACTER_RIG_REST_NODE);
        layers.add(layer);
        tree.addProperty(CharacterEditorSetting.CHARACTER_MODEL_FIELD_RIG, rigName);
        tree.add(CharacterEditorSetting.CHARACTER_RIG_FIELD_LAYERS, layers);

        return tree;
    }

    // Item Import \\

    String findItemByMesh(String meshName) {

        ObjectArrayList<InfoEntryStruct> items = infoManager.getEntries(InfoSetting.INFO_SCHEMA_ITEMS);

        for (int i = 0; i < items.size(); i++)
            if (meshName.equals(ArpgUtility.getString(
                    items.get(i).getArpg(), InfoSetting.INFO_ITEM_MESH_FIELD, "")))
                return ItemRegistryUtility.toItemName(items.get(i).getDefinitionName(), items.get(i).getEntryName());

        return "";
    }

    boolean isImportItem(String itemName) {

        InfoEntryStruct itemInfoEntryStruct = findItem(itemName);

        return itemInfoEntryStruct != null
                && !ArpgUtility.hasString(itemInfoEntryStruct.getArpg(), ItemSetting.ITEM_DEFINITION_KEY_PATTERN);
    }

    String importItem(CharacterDocumentInstance characterDocumentInstance, String itemName) {

        InfoEntryStruct itemInfoEntryStruct = findItem(itemName);
        String meshName =
                CharacterEditorSetting.CHARACTER_ITEM_IMPORT_FOLDER
                        + FileUtility.getFileName(characterDocumentInstance.getModelName());
        File meshFile = ArpgUtility.resolveFile(new File(EngineSetting.MESH_PATH), meshName);
        ArpgObjectStruct modelArpg = ArpgUtility.tryLoadObject(resolveFile(characterDocumentInstance.getModelName()));

        meshFile.getParentFile().mkdirs();

        if (itemInfoEntryStruct == null || modelArpg == null || !ArpgUtility.tryWriteObject(meshFile, modelArpg))
            return CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_NOT_WRITTEN + meshName;

        meshManager.addMeshFile(meshName, meshFile);
        infoManager.notifyResourcesChanged();
        infoManager.editEntry(
                InfoSetting.INFO_SCHEMA_ITEMS,
                itemInfoEntryStruct.getDefinitionName(),
                itemInfoEntryStruct.getEntryName(),
                itemArpg -> itemArpg.addProperty(ItemSetting.ITEM_PAINTED_FIELD, meshName));

        return infoManager.saveDocument(InfoSetting.INFO_SCHEMA_ITEMS, itemInfoEntryStruct.getDefinitionName())
                ? null
                : infoManager.getRefusal();
    }

    // Worn Import \\

    boolean isImportWorn(String itemName) {

        InfoEntryStruct itemInfoEntryStruct = findItem(itemName);

        if (itemInfoEntryStruct == null)
            return false;

        String fitName = ArpgUtility.getString(itemInfoEntryStruct.getArpg(), InfoSetting.INFO_ITEM_FIT_FIELD, "");

        return !fitName.isEmpty() && fitManager.getFitHandleFromFitName(fitName).isWorn();
    }

    boolean isImportWornSide(String sideName) {

        for (EquipmentSide equipmentSide : EquipmentSide.VALUES)
            if (equipmentSide != EquipmentSide.NONE && ArpgUtility.toEnumName(equipmentSide).equals(sideName))
                return true;

        return false;
    }

    String importWorn(
            CharacterDocumentInstance characterDocumentInstance,
            String itemName,
            String genderName,
            String sideName) {

        InfoEntryStruct itemInfoEntryStruct = findItem(itemName);
        String meshName =
                CharacterEditorSetting.CHARACTER_WORN_IMPORT_FOLDER
                        + FileUtility.getFileName(characterDocumentInstance.getModelName());
        File meshFile = ArpgUtility.resolveFile(new File(EngineSetting.MESH_PATH), meshName);
        ArpgObjectStruct modelArpg = ArpgUtility.tryLoadObject(resolveFile(characterDocumentInstance.getModelName()));

        meshFile.getParentFile().mkdirs();

        if (itemInfoEntryStruct == null || modelArpg == null || !ArpgUtility.tryWriteObject(meshFile, modelArpg))
            return CharacterEditorSetting.CHARACTER_MODEL_MESSAGE_NOT_WRITTEN + meshName;

        meshManager.addMeshFile(meshName, meshFile);
        infoManager.notifyResourcesChanged();
        infoManager.editEntry(
                InfoSetting.INFO_SCHEMA_ITEMS,
                itemInfoEntryStruct.getDefinitionName(),
                itemInfoEntryStruct.getEntryName(),
                itemArpg -> wearModel(itemArpg, meshName, genderName, sideName,
                        resolveWearerRig(characterDocumentInstance.getRigHandle()).getRigName()));

        return infoManager.saveDocument(InfoSetting.INFO_SCHEMA_ITEMS, itemInfoEntryStruct.getDefinitionName())
                ? null
                : infoManager.getRefusal();
    }

    private void wearModel(
            ArpgObjectStruct itemArpg,
            String meshName,
            String genderName,
            String sideName,
            String rigName) {

        ArpgArrayStruct worn = ArpgUtility.hasArray(itemArpg, ItemSetting.ITEM_WORN_FIELD)
                ? itemArpg.getAsArray(ItemSetting.ITEM_WORN_FIELD)
                : new ArpgArrayStruct();

        for (int i = worn.size() - 1; i >= 0; i--) {

            ArpgObjectStruct wornArpg = worn.get(i).getAsObject();

            if (genderName.equals(ArpgUtility.getString(
                    wornArpg, InfoSetting.INFO_ITEM_WORN_GENDER_FIELD, ItemSetting.ITEM_WORN_GENDER_NONE))
                    && sideName.equals(ArpgUtility.getString(
                            wornArpg, InfoSetting.INFO_ITEM_WORN_SIDE_FIELD, InfoSetting.INFO_ITEM_WORN_SIDE_NONE))
                    && isOnRig(ArpgUtility.getString(wornArpg, InfoSetting.INFO_ITEM_WORN_MESH_FIELD, ""),
                            meshName, rigName))
                worn.remove(i);
        }

        ArpgObjectStruct wornArpg = new ArpgObjectStruct();

        wornArpg.addProperty(InfoSetting.INFO_ITEM_WORN_MESH_FIELD, meshName);

        if (!genderName.isEmpty())
            wornArpg.addProperty(InfoSetting.INFO_ITEM_WORN_GENDER_FIELD, genderName);

        if (!sideName.isEmpty())
            wornArpg.addProperty(InfoSetting.INFO_ITEM_WORN_SIDE_FIELD, sideName);

        worn.add(wornArpg);
        itemArpg.add(ItemSetting.ITEM_WORN_FIELD, worn);
    }

    private boolean isOnRig(String wornMeshName, String meshName, String rigName) {
        return wornMeshName.equals(meshName) || rigName.equals(
                resolveWearerRig(meshManager.getMeshHandleFromMeshName(wornMeshName).getRigHandle()).getRigName());
    }

    private static RigHandle resolveWearerRig(RigHandle rigHandle) {
        return rigHandle.isFollower() ? rigHandle.getLeaderRig() : rigHandle;
    }

    private InfoEntryStruct findItem(String itemName) {

        int separator = itemName.lastIndexOf(InfoSetting.INFO_FOLDER_SEPARATOR);

        return separator > 0
                ? infoManager.findEntry(
                        InfoSetting.INFO_SCHEMA_ITEMS,
                        ItemRegistryUtility.toDefinitionName(itemName),
                        itemName.substring(separator + 1))
                : null;
    }

    private static void fillRace(ArpgObjectStruct race, ArpgObjectStruct raceArpg) {

        replaceFields(race, raceArpg);
        race.addProperty(CharacterEditorSetting.CHARACTER_MODEL_FIELD_PLAYABLE, false);
    }

    private static void replaceFields(ArpgObjectStruct target, ArpgObjectStruct source) {

        ObjectArrayList<String> defaultKeys = new ObjectArrayList<>(target.keySet());

        for (int i = 0; i < defaultKeys.size(); i++)
            target.remove(defaultKeys.get(i));

        for (String key : source.keySet())
            target.add(key, source.get(key));
    }

    private static void wearGender(
            ArpgObjectStruct gendersArpg,
            String genderName,
            ArpgObjectStruct gender,
            String meshName) {
        if (ArpgUtility.hasObject(gendersArpg, genderName))
            gendersArpg.getAsObject(
                    genderName).addProperty(CharacterEditorSetting.CHARACTER_MODEL_FIELD_MESH, meshName);
        else
            gendersArpg.add(genderName, gender);
    }

    // Accessible \\

    String getRefusal() {
        return refusal;
    }
}

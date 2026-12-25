package editor.runtime.dev;

import application.runtime.RuntimeContext;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowSource;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.commandpipeline.command.CommandStruct;
import editor.bootstrap.commandpipeline.commandmanager.DevCommandSystem;
import editor.bootstrap.commandpipeline.commandmanager.DevItemSystem;
import editor.bootstrap.commandpipeline.commandmanager.DevSpeciesSystem;
import editor.bootstrap.commandpipeline.commandmanager.DevTeleportSystem;
import editor.bootstrap.commandpipeline.commandmanager.DevTimeSystem;
import editor.bootstrap.commandpipeline.commandmanager.DevVehicleSystem;
import editor.bootstrap.commandpipeline.commandmanager.FreeCameraSystem;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainermanager.DevDialogueTrainerSystem;
import editor.bootstrap.infopipeline.infomanager.DevInfoSystem;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.layerspipeline.layersmanager.DevPreviewLayerSystem;
import editor.bootstrap.layerspipeline.layersmanager.LayersSourceSystem;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.recorderpipeline.recordermanager.DevRecorderExportSystem;
import editor.bootstrap.recorderpipeline.recordermanager.DevRecorderOverlaySystem;
import editor.bootstrap.recorderpipeline.recordermanager.DevRecorderSoundSystem;
import editor.bootstrap.recorderpipeline.recordermanager.DevRecorderSystem;
import editor.bootstrap.recorderpipeline.recordermanager.DevRecorderTransitionSystem;
import editor.bootstrap.recorderpipeline.recordermanager.RecorderManager;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.bootstrap.sceneassetspipeline.sceneassetsmanager.DevSceneAssetsSystem;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class DevContext extends RuntimeContext
        implements LayersProvider, PropertiesProvider, CharacterViewRowSource {

    /*
     * Dev mode entry point for testing. Runs every system RuntimeContext runs,
     * exactly as the game does, and adds only what the command console
     * drives: a command system that receives what is typed or picked in it,
     * the free camera its fly command switches on, the item giver its give
     * command uses, the vehicle spawner its spawnvehicle and removevehicle
     * commands use, the teleporter its teleport command uses, and the clock
     * mover its time, dawn, noon, dusk and midnight commands use. The
     * recorder's systems carry out a recording session in this window —
     * capturing and playing it back, its interface, sounds and transitions
     * included, and rendering its export — which its record, play, stop and mark commands
     * drive too. The scene assets system tells the Scene Assets tab what the
     * window shows while that tab watches it. The dialogue trainer system holds
     * the Dialogue Trainer's talk on this window's talk board while it is the
     * Dev window worked in last. Its layers in the Layers tab
     * are the recorder's channels, each eye showing or hiding what the
     * channel draws or sounds here, live or played from the timeline
     * (DevPreviewLayerSystem); a shown channel plays from the timeline during
     * a session. While it was worked in last the Properties tab reads out
     * where its player stands and what the world does around it, for testing
     * (DevInfoSystem).
     * The editor opens it as its Preview tab.
     * Dev-only systems live beside it in the editor's runtime, never in the
     * game's.
     */

    // Dev
    private DevCommandSystem devCommandSystem;

    // Recorder
    private DevRecorderSoundSystem devRecorderSoundSystem;
    private DevRecorderOverlaySystem devRecorderOverlaySystem;

    // Layers
    private RecorderManager recorderManager;

    // Properties
    private DevInfoSystem devInfoSystem;

    // Internal \\

    @Override
    protected void create() {

        super.create();

        // Dev
        this.devCommandSystem = create(DevCommandSystem.class);
        create(FreeCameraSystem.class);
        create(DevItemSystem.class);
        create(DevVehicleSystem.class);
        create(DevTeleportSystem.class);
        create(DevSpeciesSystem.class);
        create(DevTimeSystem.class);

        // Recorder
        create(DevRecorderExportSystem.class);
        create(DevRecorderTransitionSystem.class);
        create(DevRecorderSystem.class);
        this.devRecorderSoundSystem = create(DevRecorderSoundSystem.class);
        this.devRecorderOverlaySystem = create(DevRecorderOverlaySystem.class);

        // Scene Assets
        create(DevSceneAssetsSystem.class);

        // Dialogue Trainer
        create(DevDialogueTrainerSystem.class);

        // Layers
        create(LayersSourceSystem.class);
        create(DevPreviewLayerSystem.class);

        // Properties
        this.devInfoSystem = create(DevInfoSystem.class);
        create(PropertiesSourceSystem.class);
    }

    @Override
    protected void get() {
        this.recorderManager = get(RecorderManager.class);
    }

    // Management \\

    public void queueCommand(CommandStruct commandStruct) {
        devCommandSystem.queueCommand(commandStruct);
    }

    public void finishTake() {

        devRecorderOverlaySystem.finishTake();
        devRecorderSoundSystem.finishTake();
    }

    // Layers \\

    @Override
    public int getLayerRevision() {
        return recorderManager.getLayerRevision();
    }

    @Override
    public String getLayerTitle() {
        return DevSetting.RECORDER_LAYERS_TITLE_PREVIEW;
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        recorderManager.buildChannelLayers(roots, true);
    }

    @Override
    public void selectLayer(String layerKey) {
    }

    @Override
    public void toggleLayerVisible(String layerKey) {

        RecorderChannel channel = recorderManager.resolveChannelLayer(layerKey);

        if (channel != null)
            recorderManager.togglePreviewChannel(channel);
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.ROWS;
    }

    @Override
    public int getRowRevision() {
        return devInfoSystem.getRevision();
    }

    @Override
    public String getRowTitle() {
        return DevSetting.DEV_INFO_PROPERTIES_TITLE;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        devInfoSystem.buildRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getRowTemplates() {
        return DevSetting.DEV_INFO_ROW_TEMPLATES;
    }

    @Override
    public void stepRow(String key, int steps) {
    }
}

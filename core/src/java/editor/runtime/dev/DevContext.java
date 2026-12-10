package editor.runtime.dev;

import application.runtime.RuntimeContext;
import editor.bootstrap.commandpipeline.command.CommandStruct;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.recorderpipeline.recordermanager.RecorderManager;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.runtime.EditorSetting;
import editor.runtime.characterview.panel.CharacterViewRowSource;
import editor.runtime.characterview.panel.CharacterViewRowStruct;
import editor.runtime.characterview.panel.CharacterViewTemplateStruct;
import editor.runtime.dev.command.DevCommandSystem;
import editor.runtime.dev.dialoguetrainer.DevDialogueTrainerSystem;
import editor.runtime.dev.freecamera.FreeCameraSystem;
import editor.runtime.dev.info.DevInfoSystem;
import editor.runtime.dev.item.DevItemSystem;
import editor.runtime.dev.recorder.DevRecorderExportSystem;
import editor.runtime.dev.recorder.DevRecorderOverlaySystem;
import editor.runtime.dev.recorder.DevRecorderSoundSystem;
import editor.runtime.dev.recorder.DevRecorderSystem;
import editor.runtime.dev.recorder.DevRecorderTransitionSystem;
import editor.runtime.dev.sceneassets.DevSceneAssetsSystem;
import editor.runtime.dev.teleport.DevTeleportSystem;
import editor.runtime.dev.time.DevTimeSystem;
import editor.runtime.dev.vehicle.DevVehicleSystem;
import editor.runtime.dev.layers.DevPreviewLayerSystem;
import editor.runtime.layerssource.LayersSourceSystem;
import editor.runtime.propertiessource.PropertiesSourceSystem;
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
    private FreeCameraSystem freeCameraSystem;
    private DevItemSystem devItemSystem;
    private DevVehicleSystem devVehicleSystem;
    private DevTeleportSystem devTeleportSystem;
    private DevTimeSystem devTimeSystem;

    // Recorder — the export sets the playhead before the recorder plays it, so it is created first, then the
    // transitions, which pick the side the recorder plays; the interface renders after every other system so it sees
    // every overlay the window pushes
    private DevRecorderExportSystem devRecorderExportSystem;
    private DevRecorderTransitionSystem devRecorderTransitionSystem;
    private DevRecorderSystem devRecorderSystem;
    private DevRecorderSoundSystem devRecorderSoundSystem;
    private DevRecorderOverlaySystem devRecorderOverlaySystem;

    // Scene Assets
    private DevSceneAssetsSystem devSceneAssetsSystem;

    // Dialogue Trainer
    private DevDialogueTrainerSystem devDialogueTrainerSystem;

    // Layers
    private LayersSourceSystem layersSourceSystem;
    private DevPreviewLayerSystem devPreviewLayerSystem;
    private RecorderManager recorderManager;

    // Properties
    private DevInfoSystem devInfoSystem;
    private PropertiesSourceSystem propertiesSourceSystem;

    // Internal \\

    @Override
    protected void create() {

        super.create();

        // Dev
        this.devCommandSystem = create(DevCommandSystem.class);
        this.freeCameraSystem = create(FreeCameraSystem.class);
        this.devItemSystem = create(DevItemSystem.class);
        this.devVehicleSystem = create(DevVehicleSystem.class);
        this.devTeleportSystem = create(DevTeleportSystem.class);
        this.devTimeSystem = create(DevTimeSystem.class);

        // Recorder
        this.devRecorderExportSystem = create(DevRecorderExportSystem.class);
        this.devRecorderTransitionSystem = create(DevRecorderTransitionSystem.class);
        this.devRecorderSystem = create(DevRecorderSystem.class);
        this.devRecorderSoundSystem = create(DevRecorderSoundSystem.class);
        this.devRecorderOverlaySystem = create(DevRecorderOverlaySystem.class);

        // Scene Assets
        this.devSceneAssetsSystem = create(DevSceneAssetsSystem.class);

        // Dialogue Trainer
        this.devDialogueTrainerSystem = create(DevDialogueTrainerSystem.class);

        // Layers
        this.layersSourceSystem = create(LayersSourceSystem.class);
        this.devPreviewLayerSystem = create(DevPreviewLayerSystem.class);

        // Properties
        this.devInfoSystem = create(DevInfoSystem.class);
        this.propertiesSourceSystem = create(PropertiesSourceSystem.class);
    }

    @Override
    protected void get() {
        this.recorderManager = get(RecorderManager.class);
    }

    // Management \\

    public void queueCommand(CommandStruct command) {
        devCommandSystem.queueCommand(command);
    }

    // Hands the recorder everything a take still holds here before it is saved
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
        return EditorSetting.RECORDER_LAYERS_TITLE_PREVIEW;
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        recorderManager.buildChannelLayers(roots, true);
    }

    // A channel is shown or hidden by its eye alone; there is no channel to pick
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

    // The Properties tab reads out where this window's player stands and what the world does around it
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
        return EditorSetting.DEV_INFO_PROPERTIES_TITLE;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        devInfoSystem.buildRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getRowTemplates() {
        return EditorSetting.DEV_INFO_ROW_TEMPLATES;
    }

    // Every row is read-only, so nothing steps
    @Override
    public void stepRow(String key, int steps) {
    }
}

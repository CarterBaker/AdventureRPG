package application.runtime;

import application.runtime.input.InputSystem;
import application.runtime.inventory.InventoryRenderSystem;
import application.runtime.menu.MainMenuSystem;
import application.runtime.menu.MenuSystem;
import application.runtime.menueventsmanager.MenuEventsManager;
import application.runtime.music.InstrumentSystem;
import application.runtime.npc.NpcSystem;
import application.runtime.npc.SpeechBubbleSystem;
import application.runtime.photo.ScreenshotSystem;
import application.runtime.placement.PlacementPreviewSystem;
import application.runtime.player.PlayerDiscoverySystem;
import application.runtime.player.PlayerRenderSystem;
import application.runtime.player.PlayerSystem;
import application.runtime.postprocessing.PostProcessingManager;
import application.runtime.projectile.ProjectileSystem;
import application.runtime.shipdesign.ShipDesignDialogSystem;
import application.runtime.shipdesign.ShipDesignRenderSystem;
import application.runtime.shipdesign.ShipDesignSystem;
import application.runtime.shipwright.ShipwrightCatalogueSystem;
import application.runtime.shipwright.ShipwrightDialogSystem;
import application.runtime.shipwright.ShipwrightRenderSystem;
import application.runtime.shipwright.ShipwrightSystem;
import application.runtime.sky.SkySystem;
import application.runtime.sky.SquintSystem;
import application.runtime.sound.AmbienceSoundSystem;
import application.runtime.sound.MusicSoundSystem;
import application.runtime.sound.SoundListenerSystem;
import application.runtime.structurebench.StructureBenchRenderSystem;
import application.runtime.structurebench.StructureBenchSystem;
import application.runtime.structuretable.StructureTableDialogSystem;
import application.runtime.structuretable.StructureTableRenderSystem;
import application.runtime.structuretable.StructureTableSystem;
import application.runtime.tree.TreeSystem;
import application.runtime.vehicle.VehicleSystem;
import application.runtime.vitality.VitalitySystem;
import application.runtime.water.BubbleSystem;
import application.runtime.water.WaterSystem;
import application.runtime.water.WaterfallSpraySystem;
import application.runtime.weather.FallingLeafSystem;
import application.runtime.weather.PrecipitationSystem;
import application.runtime.weather.WeatherSystem;
import application.runtime.weather.WindLineSystem;
import application.runtime.world.WorldSystem;
import engine.root.ContextPackage;

public class RuntimeContext extends ContextPackage {

    /*
     * Game runtime entry point. Creates and owns all runtime systems.
     * Paired with a WindowInstance by EnginePackage.createContext() before
     * any lifecycle phase runs — systems call context.getWindow() to reach
     * their render target without knowing which window they are targeting.
     * The editor reuses RuntimeContext unchanged by pairing it with a
     * different window at creation time.
     */

    // Runtime
    private SkySystem skySystem;
    private PlayerSystem playerSystem;
    private MenuSystem menuSystem;
    private MainMenuSystem mainMenuSystem;
    private MenuEventsManager menuEventsManager;
    private WorldSystem worldSystem;
    private InputSystem playerInputSystem;
    private PostProcessingManager postProcessingManager;
    private PlayerRenderSystem playerRenderSystem;
    private WeatherSystem weatherSystem;
    private WaterSystem waterSystem;
    private PrecipitationSystem precipitationSystem;
    private WindLineSystem windLineSystem;
    private FallingLeafSystem fallingLeafSystem;
    private BubbleSystem bubbleSystem;
    private WaterfallSpraySystem waterfallSpraySystem;
    private SquintSystem squintSystem;
    private VitalitySystem vitalitySystem;
    private ScreenshotSystem screenshotSystem;
    private InventoryRenderSystem inventoryRenderSystem;
    private ProjectileSystem projectileSystem;
    private VehicleSystem vehicleSystem;
    private NpcSystem npcSystem;
    private SpeechBubbleSystem speechBubbleSystem;
    private TreeSystem treeSystem;
    private PlacementPreviewSystem placementPreviewSystem;
    private PlayerDiscoverySystem playerDiscoverySystem;
    private ShipwrightSystem shipwrightSystem;
    private ShipwrightCatalogueSystem shipwrightCatalogueSystem;
    private ShipwrightDialogSystem shipwrightDialogSystem;
    private ShipwrightRenderSystem shipwrightRenderSystem;
    private StructureTableSystem structureTableSystem;
    private StructureTableDialogSystem structureTableDialogSystem;
    private StructureTableRenderSystem structureTableRenderSystem;
    private StructureBenchSystem structureBenchSystem;
    private StructureBenchRenderSystem structureBenchRenderSystem;
    private ShipDesignSystem shipDesignSystem;
    private ShipDesignDialogSystem shipDesignDialogSystem;
    private ShipDesignRenderSystem shipDesignRenderSystem;
    private SoundListenerSystem soundListenerSystem;
    private AmbienceSoundSystem ambienceSoundSystem;
    private MusicSoundSystem musicSoundSystem;
    private InstrumentSystem instrumentSystem;

    // Internal \\

    @Override
    protected void create() {

        // Runtime
        this.skySystem = create(SkySystem.class);
        this.playerSystem = create(PlayerSystem.class);
        this.menuSystem = create(MenuSystem.class);
        this.mainMenuSystem = create(MainMenuSystem.class);
        this.menuEventsManager = create(MenuEventsManager.class);
        this.worldSystem = create(WorldSystem.class);
        this.playerInputSystem = create(InputSystem.class);
        this.postProcessingManager = create(PostProcessingManager.class);
        this.playerRenderSystem = create(PlayerRenderSystem.class);
        this.weatherSystem = create(WeatherSystem.class);
        this.waterSystem = create(WaterSystem.class);
        this.precipitationSystem = create(PrecipitationSystem.class);
        this.windLineSystem = create(WindLineSystem.class);
        this.fallingLeafSystem = create(FallingLeafSystem.class);
        this.bubbleSystem = create(BubbleSystem.class);
        this.waterfallSpraySystem = create(WaterfallSpraySystem.class);
        this.squintSystem = create(SquintSystem.class);
        this.vitalitySystem = create(VitalitySystem.class);
        this.screenshotSystem = create(ScreenshotSystem.class);
        this.inventoryRenderSystem = create(InventoryRenderSystem.class);
        this.projectileSystem = create(ProjectileSystem.class);
        this.vehicleSystem = create(VehicleSystem.class);
        this.npcSystem = create(NpcSystem.class);
        this.speechBubbleSystem = create(SpeechBubbleSystem.class);
        this.treeSystem = create(TreeSystem.class);
        this.placementPreviewSystem = create(PlacementPreviewSystem.class);
        this.playerDiscoverySystem = create(PlayerDiscoverySystem.class);
        this.shipwrightSystem = create(ShipwrightSystem.class);
        this.shipwrightCatalogueSystem = create(ShipwrightCatalogueSystem.class);
        this.shipwrightDialogSystem = create(ShipwrightDialogSystem.class);
        this.shipwrightRenderSystem = create(ShipwrightRenderSystem.class);
        this.structureTableSystem = create(StructureTableSystem.class);
        this.structureTableDialogSystem = create(StructureTableDialogSystem.class);
        this.structureTableRenderSystem = create(StructureTableRenderSystem.class);
        this.structureBenchSystem = create(StructureBenchSystem.class);
        this.structureBenchRenderSystem = create(StructureBenchRenderSystem.class);
        this.shipDesignSystem = create(ShipDesignSystem.class);
        this.shipDesignDialogSystem = create(ShipDesignDialogSystem.class);
        this.shipDesignRenderSystem = create(ShipDesignRenderSystem.class);
        this.soundListenerSystem = create(SoundListenerSystem.class);
        this.ambienceSoundSystem = create(AmbienceSoundSystem.class);
        this.musicSoundSystem = create(MusicSoundSystem.class);
        this.instrumentSystem = create(InstrumentSystem.class);
    }
}
package application.runtime;

import application.bootstrap.combatpipeline.projectilemanager.ProjectileSystem;
import application.bootstrap.craftingpipeline.workshopmanager.StationRenderSystem;
import application.bootstrap.entitypipeline.npcmanager.NpcSystem;
import application.bootstrap.entitypipeline.npcmanager.SpeechBubbleSystem;
import application.bootstrap.entitypipeline.placementmanager.PlacementPreviewSystem;
import application.bootstrap.entitypipeline.playermanager.InputSystem;
import application.bootstrap.entitypipeline.playermanager.PlayerDiscoverySystem;
import application.bootstrap.entitypipeline.playermanager.PlayerRenderSystem;
import application.bootstrap.entitypipeline.playermanager.PlayerSystem;
import application.bootstrap.itempipeline.itemmanager.InventoryRenderSystem;
import application.bootstrap.menupipeline.menueventsmanager.MenuEventsManager;
import application.bootstrap.menupipeline.menumanager.MainMenuSystem;
import application.bootstrap.menupipeline.menumanager.MenuSystem;
import application.bootstrap.musicpipeline.instrumentmanager.InstrumentSystem;
import application.bootstrap.musicpipeline.songmanager.MusicSoundSystem;
import application.bootstrap.progressionpipeline.progressionmanager.ThermalSystem;
import application.bootstrap.progressionpipeline.progressionmanager.VitalitySystem;
import application.bootstrap.renderpipeline.postprocessingmanager.PostProcessingManager;
import application.bootstrap.renderpipeline.rendermanager.ScreenshotSystem;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignDialogSystem;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignRenderSystem;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignSystem;
import application.bootstrap.shipwrightpipeline.shipwrightmanager.ShipwrightCatalogueSystem;
import application.bootstrap.shipwrightpipeline.shipwrightmanager.ShipwrightDialogSystem;
import application.bootstrap.shipwrightpipeline.shipwrightmanager.ShipwrightRenderSystem;
import application.bootstrap.shipwrightpipeline.shipwrightmanager.ShipwrightSystem;
import application.bootstrap.soundpipeline.soundmanager.AmbienceSoundSystem;
import application.bootstrap.soundpipeline.soundmanager.SoundListenerSystem;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleShieldSystem;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleSystem;
import application.bootstrap.weatherpipeline.cloudmanager.WeatherSystem;
import application.bootstrap.weatherpipeline.precipitationmanager.PrecipitationSystem;
import application.bootstrap.weatherpipeline.skymanager.SkySystem;
import application.bootstrap.weatherpipeline.skymanager.SquintSystem;
import application.bootstrap.weatherpipeline.windmanager.FallingLeafSystem;
import application.bootstrap.weatherpipeline.windmanager.WindLineSystem;
import application.bootstrap.worldpipeline.constructdraftmanager.StructureBenchRenderSystem;
import application.bootstrap.worldpipeline.constructdraftmanager.StructureBenchSystem;
import application.bootstrap.worldpipeline.constructdraftmanager.StructureTableDialogSystem;
import application.bootstrap.worldpipeline.constructdraftmanager.StructureTableRenderSystem;
import application.bootstrap.worldpipeline.constructdraftmanager.StructureTableSystem;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import application.bootstrap.worldpipeline.liquidmanager.BubbleSystem;
import application.bootstrap.worldpipeline.liquidmanager.WaterSystem;
import application.bootstrap.worldpipeline.liquidmanager.WaterfallSpraySystem;
import application.bootstrap.worldpipeline.particlemanager.PuffSystem;
import application.bootstrap.worldpipeline.treemanager.TreeSystem;
import engine.root.ContextPackage;

public class RuntimeContext extends ContextPackage {

    /*
     * Runs the game in a window: creates, in order, every per-window system the game runs, each living in its home
     * pipeline (sky, player, menus, world grid, input, post processing, weather, water, particles, cold and heat,
     * vitality, screenshots, inventory, workshop stations, projectiles, vehicles, NPCs, trees, placement, the
     * shipwright, drafting tables and builder's bench, ship designs, sound and music). Paired with its window by
     * EnginePackage.createContext() before any phase runs; the editor's Preview runs the same context in another
     * window.
     */

    // Internal \\

    @Override
    protected void create() {

        create(SkySystem.class);
        create(PlayerSystem.class);
        create(MenuSystem.class);
        create(MainMenuSystem.class);
        create(MenuEventsManager.class);
        create(WorldSystem.class);
        create(InputSystem.class);
        create(PostProcessingManager.class);
        create(PlayerRenderSystem.class);
        create(WeatherSystem.class);
        create(WaterSystem.class);
        create(PrecipitationSystem.class);
        create(WindLineSystem.class);
        create(FallingLeafSystem.class);
        create(BubbleSystem.class);
        create(WaterfallSpraySystem.class);
        create(VehicleShieldSystem.class);
        create(PuffSystem.class);
        create(SquintSystem.class);
        create(ThermalSystem.class);
        create(VitalitySystem.class);
        create(ScreenshotSystem.class);
        create(InventoryRenderSystem.class);
        create(StationRenderSystem.class);
        create(ProjectileSystem.class);
        create(VehicleSystem.class);
        create(NpcSystem.class);
        create(SpeechBubbleSystem.class);
        create(TreeSystem.class);
        create(PlacementPreviewSystem.class);
        create(PlayerDiscoverySystem.class);
        create(ShipwrightSystem.class);
        create(ShipwrightCatalogueSystem.class);
        create(ShipwrightDialogSystem.class);
        create(ShipwrightRenderSystem.class);
        create(StructureTableSystem.class);
        create(StructureTableDialogSystem.class);
        create(StructureTableRenderSystem.class);
        create(StructureBenchSystem.class);
        create(StructureBenchRenderSystem.class);
        create(ShipDesignSystem.class);
        create(ShipDesignDialogSystem.class);
        create(ShipDesignRenderSystem.class);
        create(SoundListenerSystem.class);
        create(AmbienceSoundSystem.class);
        create(MusicSoundSystem.class);
        create(InstrumentSystem.class);
    }
}
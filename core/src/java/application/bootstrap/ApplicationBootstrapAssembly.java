package application.bootstrap;

import application.bootstrap.animationpipeline.AnimationPipeline;
import application.bootstrap.bookpipeline.BookPipeline;
import application.bootstrap.brushpipeline.BrushPipeline;
import application.bootstrap.calendarpipeline.CalendarPipeline;
import application.bootstrap.combatpipeline.CombatPipeline;
import application.bootstrap.contentpipeline.ContentPipeline;
import application.bootstrap.coursepipeline.CoursePipeline;
import application.bootstrap.craftingpipeline.CraftingPipeline;
import application.bootstrap.dialoguepipeline.DialoguePipeline;
import application.bootstrap.encounterpipeline.EncounterPipeline;
import application.bootstrap.entitypipeline.EntityPipeline;
import application.bootstrap.furnishingpipeline.FurnishingPipeline;
import application.bootstrap.geometrypipeline.GeometryPipeline;
import application.bootstrap.historypipeline.HistoryPipeline;
import application.bootstrap.imagepipeline.ImagePipeline;
import application.bootstrap.itempipeline.ItemPipeline;
import application.bootstrap.kingdompipeline.KingdomPipeline;
import application.bootstrap.languagepipeline.LanguagePipeline;
import application.bootstrap.lawpipeline.LawPipeline;
import application.bootstrap.lightingpipeline.LightingPipeline;
import application.bootstrap.lootpipeline.LootPipeline;
import application.bootstrap.lorepipeline.LorePipeline;
import application.bootstrap.mappipeline.MapPipeline;
import application.bootstrap.menupipeline.MenuPipeline;
import application.bootstrap.musicpipeline.MusicPipeline;
import application.bootstrap.namingpipeline.NamingPipeline;
import application.bootstrap.oceanpipeline.OceanPipeline;
import application.bootstrap.physicspipeline.PhysicsPipeline;
import application.bootstrap.progressionpipeline.ProgressionPipeline;
import application.bootstrap.questpipeline.QuestPipeline;
import application.bootstrap.rankpipeline.RankPipeline;
import application.bootstrap.renderpipeline.RenderPipeline;
import application.bootstrap.reputepipeline.ReputePipeline;
import application.bootstrap.savepipeline.SavePipeline;
import application.bootstrap.settingspipeline.SettingsPipeline;
import application.bootstrap.shaderpipeline.ShaderPipeline;
import application.bootstrap.shipwrightpipeline.ShipwrightPipeline;
import application.bootstrap.shoppipeline.ShopPipeline;
import application.bootstrap.soundpipeline.SoundPipeline;
import application.bootstrap.universepipeline.UniversePipeline;
import application.bootstrap.vehiclepipeline.VehiclePipeline;
import application.bootstrap.weatherpipeline.WeatherPipeline;
import application.bootstrap.worldpipeline.WorldPipeline;
import engine.root.AssemblyPackage;

public class ApplicationBootstrapAssembly extends AssemblyPackage {

    /*
     * Creates and owns all bootstrap pipelines in dependency order. Pure creation — no runtime logic, no draw
     * delegation.
     */

    // Internal \\

    @Override
    protected void create() {

        create(GeometryPipeline.class);
        create(AnimationPipeline.class);
        create(ShaderPipeline.class);
        create(RenderPipeline.class);
        create(BrushPipeline.class);
        create(ImagePipeline.class);
        create(SoundPipeline.class);
        create(MusicPipeline.class);
        create(ProgressionPipeline.class);
        create(LanguagePipeline.class);
        create(EncounterPipeline.class);
        create(DialoguePipeline.class);
        create(BookPipeline.class);
        create(ItemPipeline.class);
        create(FurnishingPipeline.class);
        create(LootPipeline.class);
        create(ShopPipeline.class);
        create(LawPipeline.class);
        create(ReputePipeline.class);
        create(QuestPipeline.class);
        create(RankPipeline.class);
        create(CoursePipeline.class);
        create(CraftingPipeline.class);
        create(PhysicsPipeline.class);
        create(VehiclePipeline.class);
        create(ShipwrightPipeline.class);
        create(UniversePipeline.class);
        create(SavePipeline.class);
        create(EntityPipeline.class);
        create(NamingPipeline.class);
        create(WorldPipeline.class);
        create(LorePipeline.class);
        create(KingdomPipeline.class);
        create(ContentPipeline.class);
        create(CombatPipeline.class);
        create(CalendarPipeline.class);
        create(HistoryPipeline.class);
        create(WeatherPipeline.class);
        create(OceanPipeline.class);
        create(MapPipeline.class);
        create(LightingPipeline.class);
        create(MenuPipeline.class);
        create(SettingsPipeline.class);
    }
}

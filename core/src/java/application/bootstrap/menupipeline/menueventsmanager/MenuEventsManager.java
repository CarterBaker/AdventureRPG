package application.bootstrap.menupipeline.menueventsmanager;

import application.bootstrap.menupipeline.menueventsmanager.menus.DefeatBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.GenericButtonBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.HUDBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.LoadMenuBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.MainMenuBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.PauseMenuBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.PhotoModeBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.PlaceTitleBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.ProgressionDisplayBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.book.BookBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.book.BookPageBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.buildyard.BuildYardBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.character.CharacterAttributeBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.character.CharacterBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.character.CharacterProfessionBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.character.CharacterProficiencyBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.charactercreator.CharacterCreatorBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.charactercreator.CreatorAppearanceBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.charactercreator.CreatorBodyBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.charactercreator.CreatorNameBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.charactercreator.CreatorOriginBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.charactercreator.CreatorProgressionBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.dialogue.DialogueBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.inventory.InventoryBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.inventory.InventoryContainerBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.inventory.InventoryDragBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.inventory.InventoryEquipmentBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.inventory.InventoryWorkBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.music.SongbookBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.notebook.NotebookBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.settings.SettingsBindingBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.settings.SettingsMenuBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.settings.SettingsOptionBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.settings.SettingsQuickReplyBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.shipdesign.ShipDesignBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.shipwright.ShipwrightBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.shop.ShopBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.structurebench.StructureBenchBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.structuretable.StructureTableBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.workshop.WorkshopBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.workshop.WorkshopDetailBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.workshop.WorkshopListBranch;
import engine.root.ManagerPackage;

public class MenuEventsManager extends ManagerPackage {

    /*
     * Owns this context's menu callback branches. Branches live in the
     * context's registry, so menu actions from this window always reach this
     * context's own instances.
     */

    // Internal \\

    @Override
    protected void create() {

        create(MainMenuBranch.class);
        create(LoadMenuBranch.class);
        create(CharacterCreatorBranch.class);
        create(CreatorNameBranch.class);
        create(CreatorAppearanceBranch.class);
        create(CreatorBodyBranch.class);
        create(CreatorProgressionBranch.class);
        create(CreatorOriginBranch.class);
        create(SettingsMenuBranch.class);
        create(SettingsOptionBranch.class);
        create(SettingsBindingBranch.class);
        create(SettingsQuickReplyBranch.class);
        create(PauseMenuBranch.class);
        create(PhotoModeBranch.class);
        create(InventoryBranch.class);
        create(InventoryEquipmentBranch.class);
        create(InventoryContainerBranch.class);
        create(InventoryDragBranch.class);
        create(InventoryWorkBranch.class);
        create(WorkshopBranch.class);
        create(WorkshopListBranch.class);
        create(WorkshopDetailBranch.class);
        create(ShipwrightBranch.class);
        create(BuildYardBranch.class);
        create(StructureTableBranch.class);
        create(StructureBenchBranch.class);
        create(ShipDesignBranch.class);
        create(SongbookBranch.class);
        create(CharacterBranch.class);
        create(CharacterAttributeBranch.class);
        create(CharacterProficiencyBranch.class);
        create(CharacterProfessionBranch.class);
        create(DialogueBranch.class);
        create(ShopBranch.class);
        create(NotebookBranch.class);
        create(BookPageBranch.class);
        create(BookBranch.class);
        create(HUDBranch.class);
        create(PlaceTitleBranch.class);
        create(DefeatBranch.class);
        create(GenericButtonBranch.class);
        create(ProgressionDisplayBranch.class);
    }
}

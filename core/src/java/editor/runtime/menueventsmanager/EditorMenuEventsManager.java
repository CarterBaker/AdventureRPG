package editor.runtime.menueventsmanager;

import editor.runtime.menueventsmanager.menus.AnimationEditorBranch;
import editor.runtime.menueventsmanager.menus.AnimationTreeEditorBranch;
import editor.runtime.menueventsmanager.menus.ArchitectureBuilderBranch;
import editor.runtime.menueventsmanager.menus.BiomePlannerBranch;
import editor.runtime.menueventsmanager.menus.BiomeViewerBranch;
import editor.runtime.menueventsmanager.menus.CameraPlannerBranch;
import editor.runtime.menueventsmanager.menus.CharacterEditorBranch;
import editor.runtime.menueventsmanager.menus.ColorWheelBranch;
import editor.runtime.menueventsmanager.menus.CommandConsoleBranch;
import editor.runtime.menueventsmanager.menus.ConsoleBranch;
import editor.runtime.menueventsmanager.menus.EditorBranch;
import editor.runtime.menueventsmanager.menus.EditorFrameBranch;
import editor.runtime.menueventsmanager.menus.ExportDialogBranch;
import editor.runtime.menueventsmanager.menus.FileMenuBranch;
import editor.runtime.menueventsmanager.menus.BiomePaletteBranch;
import editor.runtime.menueventsmanager.menus.ImageEditorBranch;
import editor.runtime.menueventsmanager.menus.InfoDialogBranch;
import editor.runtime.menueventsmanager.menus.InfoPanelBranch;
import editor.runtime.menueventsmanager.menus.ItemEditorBranch;
import editor.runtime.menueventsmanager.menus.LayersBranch;
import editor.runtime.menueventsmanager.menus.MaterialsBranch;
import editor.runtime.menueventsmanager.menus.NameDialogBranch;
import editor.runtime.menueventsmanager.menus.NewImageDialogBranch;
import editor.runtime.menueventsmanager.menus.NoteLibraryBranch;
import editor.runtime.menueventsmanager.menus.ProfilerBranch;
import editor.runtime.menueventsmanager.menus.RecorderBranch;
import editor.runtime.menueventsmanager.menus.SceneAssetsBranch;
import editor.runtime.menueventsmanager.menus.DialogueTrainerBranch;
import editor.runtime.menueventsmanager.menus.ShipwrightPaletteBranch;
import editor.runtime.menueventsmanager.menus.StyleBuilderBranch;
import editor.runtime.menueventsmanager.menus.TabBranch;
import editor.runtime.menueventsmanager.menus.StampBranch;
import editor.runtime.menueventsmanager.menus.ToolBranch;
import editor.runtime.menueventsmanager.menus.TransitionsBranch;
import editor.runtime.menueventsmanager.menus.TreeViewerBranch;
import editor.runtime.menueventsmanager.menus.ShipViewerBranch;
import editor.runtime.menueventsmanager.menus.ConstructEditorBranch;
import editor.runtime.menueventsmanager.menus.LayoutPlannerBranch;
import editor.runtime.menueventsmanager.menus.SettlementPlannerBranch;
import editor.runtime.menueventsmanager.menus.SoundLibraryBranch;
import editor.runtime.menueventsmanager.menus.WorldEditorBranch;
import editor.runtime.menueventsmanager.menus.WorldMapBranch;
import editor.runtime.menueventsmanager.menus.settings.EditorSettingsBranch;
import editor.runtime.menueventsmanager.menus.search.EditorSearchBranch;
import editor.runtime.menueventsmanager.menus.settings.EditorSettingsColorBranch;
import editor.runtime.menueventsmanager.menus.settings.EditorSettingsOptionBranch;
import editor.runtime.menueventsmanager.menus.settings.EditorSettingsShortcutBranch;
import engine.root.ManagerPackage;

public class EditorMenuEventsManager extends ManagerPackage {

    /*
     * Owns the editor's menu callback branches, shared by every editor window.
     * The settings dialog's branches come first, so the dialog reads its keys
     * before the text dialog it opens over itself closes on them.
     */

    @Override
    protected void create() {
        create(EditorSettingsBranch.class);
        create(EditorSettingsOptionBranch.class);
        create(EditorSettingsShortcutBranch.class);
        create(EditorSettingsColorBranch.class);
        create(NameDialogBranch.class);
        create(ExportDialogBranch.class);
        create(NewImageDialogBranch.class);
        create(InfoDialogBranch.class);
        create(BiomePaletteBranch.class);
        create(EditorBranch.class);
        create(EditorSearchBranch.class);
        create(FileMenuBranch.class);
        create(EditorFrameBranch.class);
        create(TabBranch.class);
        create(ItemEditorBranch.class);
        create(InfoPanelBranch.class);
        create(LayersBranch.class);
        create(ColorWheelBranch.class);
        create(ConsoleBranch.class);
        create(CommandConsoleBranch.class);
        create(ProfilerBranch.class);
        create(WorldMapBranch.class);
        create(ToolBranch.class);
        create(StampBranch.class);
        create(WorldEditorBranch.class);
        create(SettlementPlannerBranch.class);
        create(CameraPlannerBranch.class);
        create(BiomePlannerBranch.class);
        create(BiomeViewerBranch.class);
        create(TreeViewerBranch.class);
        create(ShipViewerBranch.class);
        create(ArchitectureBuilderBranch.class);
        create(StyleBuilderBranch.class);
        create(ShipwrightPaletteBranch.class);
        create(ConstructEditorBranch.class);
        create(LayoutPlannerBranch.class);
        create(CharacterEditorBranch.class);
        create(ImageEditorBranch.class);
        create(AnimationEditorBranch.class);
        create(AnimationTreeEditorBranch.class);
        create(RecorderBranch.class);
        create(SoundLibraryBranch.class);
        create(NoteLibraryBranch.class);
        create(SceneAssetsBranch.class);
        create(DialogueTrainerBranch.class);
        create(TransitionsBranch.class);
        create(MaterialsBranch.class);
    }
}

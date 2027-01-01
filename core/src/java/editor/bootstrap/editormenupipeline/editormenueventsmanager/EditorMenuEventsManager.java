package editor.bootstrap.editormenupipeline.editormenueventsmanager;

import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.AnimationEditorBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.AnimationTreeEditorBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ArchitectureBuilderBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.BiomePaletteBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.BiomePlannerBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.BiomeViewerBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.CameraPlannerBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.CharacterEditorBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ColorWheelBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.CommandConsoleBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ConsoleBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ConstructEditorBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.DialogueTrainerBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.EditorBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.EditorFrameBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ExportDialogBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.FileMenuBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ImageEditorBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.InfoDialogBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.InfoPanelBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ItemEditorBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.LanguageTrainerBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.LayersBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.LayoutPlannerBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.LoreEditorBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.MaterialsBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.NameDialogBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.NewImageDialogBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.NoteLibraryBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ProfilerBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.PropertyRowBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.RecorderBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.SceneAssetsBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.SettlementPlannerBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ShipViewerBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ShipwrightPaletteBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.SoundLibraryBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.StampBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.StyleBuilderBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.TabBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ToolBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.TransitionsBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.TreeViewerBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ViewCameraBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.WorldEditorBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.search.EditorSearchBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.settings.EditorSettingsBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.settings.EditorSettingsColorBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.settings.EditorSettingsOptionBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.settings.EditorSettingsShortcutBranch;
import engine.root.ManagerPackage;

public class EditorMenuEventsManager extends ManagerPackage {

    /*
     * Owns the editor's menu callback branches, shared by every editor window.
     * The settings dialog's branches come first, so the dialog reads its keys
     * before the text dialog it opens over itself closes on them.
     */

    // Internal \\

    @Override
    protected void create() {

        create(EditorSettingsBranch.class);
        create(EditorSettingsOptionBranch.class);
        create(EditorSettingsShortcutBranch.class);
        create(EditorSettingsColorBranch.class);
        create(NameDialogBranch.class);
        create(PropertyRowBranch.class);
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
        create(LanguageTrainerBranch.class);
        create(LoreEditorBranch.class);
        create(TransitionsBranch.class);
        create(MaterialsBranch.class);
        create(ViewCameraBranch.class);
    }
}

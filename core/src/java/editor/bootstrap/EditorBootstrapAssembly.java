package editor.bootstrap;

import editor.bootstrap.animationeditorpipeline.AnimationEditorPipeline;
import editor.bootstrap.animationtreeeditorpipeline.AnimationTreeEditorPipeline;
import editor.bootstrap.architecturebuilderpipeline.ArchitectureBuilderPipeline;
import editor.bootstrap.biomeplannerpipeline.BiomePlannerPipeline;
import editor.bootstrap.cameraplannerpipeline.CameraPlannerPipeline;
import editor.bootstrap.charactereditorpipeline.CharacterEditorPipeline;
import editor.bootstrap.commandpipeline.CommandPipeline;
import editor.bootstrap.constructeditorpipeline.ConstructEditorPipeline;
import editor.bootstrap.dialoguetrainerpipeline.DialogueTrainerPipeline;
import editor.bootstrap.editormenupipeline.EditorMenuPipeline;
import editor.bootstrap.filemenupipeline.FileMenuPipeline;
import editor.bootstrap.imageeditorpipeline.ImageEditorPipeline;
import editor.bootstrap.infopipeline.InfoPipeline;
import editor.bootstrap.itemeditorpipeline.ItemEditorPipeline;
import editor.bootstrap.languagetrainerpipeline.LanguageTrainerPipeline;
import editor.bootstrap.layerspipeline.LayersPipeline;
import editor.bootstrap.layoutplannerpipeline.LayoutPlannerPipeline;
import editor.bootstrap.loreeditorpipeline.LoreEditorPipeline;
import editor.bootstrap.materialspipeline.MaterialsPipeline;
import editor.bootstrap.notelibrarypipeline.NoteLibraryPipeline;
import editor.bootstrap.propertiespipeline.PropertiesPipeline;
import editor.bootstrap.recorderpipeline.RecorderPipeline;
import editor.bootstrap.sceneassetspipeline.SceneAssetsPipeline;
import editor.bootstrap.settlementplannerpipeline.SettlementPlannerPipeline;
import editor.bootstrap.shipviewerpipeline.ShipViewerPipeline;
import editor.bootstrap.shortcutpipeline.ShortcutPipeline;
import editor.bootstrap.soundlibrarypipeline.SoundLibraryPipeline;
import editor.bootstrap.stamppipeline.StampPipeline;
import editor.bootstrap.stylebuilderpipeline.StyleBuilderPipeline;
import editor.bootstrap.tabpipeline.TabPipeline;
import editor.bootstrap.toolpipeline.ToolPipeline;
import editor.bootstrap.transitionpipeline.TransitionPipeline;
import editor.bootstrap.treeimpostorpipeline.TreeImpostorPipeline;
import editor.bootstrap.treeviewerpipeline.TreeViewerPipeline;
import editor.bootstrap.worldeditorpipeline.WorldEditorPipeline;
import engine.root.AssemblyPackage;

public class EditorBootstrapAssembly extends AssemblyPackage {

    /*
     * Editor bootstrap root. Creates every editor pipeline before any editor window's context runs, in dependency
     * order: the tab pipeline and its frame, toolbar and hint bar; the info pipeline behind every hierarchy and info
     * panel; stamps; the tool pipeline every editor that takes tools shares, with its input, view camera, node graph
     * and brushes; properties and the palette, layers, materials and the File menu; then each tool's own pipeline, from
     * the item, world, settlement, camera, biome and tree editors through ships, constructs, layouts, characters,
     * images and animation; the command, transition and recorder pipelines behind the Dev windows; the sound and note
     * libraries, scene assets and the dialogue trainer; the shortcut pipeline that runs every tool's keys; and last the
     * editor menu pipeline, whose branches the toolbar, every tab's chrome and every tool route their callbacks to, so
     * each can fetch what it acts on.
     */

    // Internal \\

    @Override
    protected void create() {

        create(TabPipeline.class);
        create(InfoPipeline.class);
        create(StampPipeline.class);
        create(ToolPipeline.class);
        create(PropertiesPipeline.class);
        create(LayersPipeline.class);
        create(MaterialsPipeline.class);
        create(FileMenuPipeline.class);
        create(ItemEditorPipeline.class);
        create(WorldEditorPipeline.class);
        create(SettlementPlannerPipeline.class);
        create(CameraPlannerPipeline.class);
        create(BiomePlannerPipeline.class);
        create(TreeViewerPipeline.class);
        create(TreeImpostorPipeline.class);
        create(ShipViewerPipeline.class);
        create(ArchitectureBuilderPipeline.class);
        create(StyleBuilderPipeline.class);
        create(ConstructEditorPipeline.class);
        create(LayoutPlannerPipeline.class);
        create(CharacterEditorPipeline.class);
        create(ImageEditorPipeline.class);
        create(AnimationEditorPipeline.class);
        create(AnimationTreeEditorPipeline.class);
        create(CommandPipeline.class);
        create(TransitionPipeline.class);
        create(RecorderPipeline.class);
        create(SoundLibraryPipeline.class);
        create(NoteLibraryPipeline.class);
        create(SceneAssetsPipeline.class);
        create(DialogueTrainerPipeline.class);
        create(LanguageTrainerPipeline.class);
        create(LoreEditorPipeline.class);
        create(ShortcutPipeline.class);
        create(EditorMenuPipeline.class);
    }
}

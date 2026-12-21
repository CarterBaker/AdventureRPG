package editor.bootstrap.layerspipeline;

public class LayersSetting {

    /*
     * Every constant the layers pipeline owns: the Layers tab's menu, row templates, entry points, elements and sizes,
     * and the rows each window's layers show.
     */

    // Layers Panel System
    public static final String MENU_LAYERS = "editor/Layers/Layers";
    public static final String TEMPLATE_LAYER_ROW = "editor/Layers/layer_row";
    public static final String TEMPLATE_LAYER_ROW_ACTIVE = "editor/Layers/layer_row_active";
    public static final String TEMPLATE_LAYER_ROW_DRAG = "editor/Layers/layer_row_drag";
    public static final String TEMPLATE_LAYER_ROW_DRAG_ACTIVE = "editor/Layers/layer_row_drag_active";
    public static final String TEMPLATE_VIEW_BUTTON = "editor/Layers/layer_view_button";
    public static final String TEMPLATE_VIEW_BUTTON_ACTIVE = "editor/Layers/layer_view_button_active";
    public static final int ENTRY_ROWS = 0;
    public static final int ENTRY_TITLE = 1;
    public static final int ENTRY_VIEWS = 2;
    public static final String ELEMENT_TOGGLE = "layer_toggle";
    public static final String ELEMENT_TOGGLE_LABEL = "layer_toggle_label";
    public static final String ELEMENT_EYE = "layer_eye";
    public static final String ELEMENT_EYE_ICON = "layer_eye_icon";
    public static final String ELEMENT_LABEL = "layer_label";
    public static final String ELEMENT_VIEW_LABEL = "layer_view_label";
    public static final String[] ELEMENT_EDIT_ICONS = {
            "layers_panel_new_layer_icon",
            "layers_panel_delete_layer_icon",
            "layers_panel_move_layer_up_icon",
            "layers_panel_move_layer_down_icon",
            "layers_panel_rename_layer_icon" };
    public static final float INDENT_PIXELS = 14f;
    public static final float TOGGLE_WIDTH_PIXELS = 16f;
    public static final float EYE_WIDTH_PIXELS = 20f;
    public static final String TITLE_NO_LAYERS = "No window with layers";
}

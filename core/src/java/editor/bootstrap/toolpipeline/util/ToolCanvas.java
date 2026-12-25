package editor.bootstrap.toolpipeline.util;

import editor.bootstrap.animationeditorpipeline.AnimationEditorSetting;
import editor.bootstrap.cameraplannerpipeline.CameraPlannerSetting;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.constructeditorpipeline.ConstructEditorSetting;
import editor.bootstrap.itemeditorpipeline.ItemEditorSetting;
import editor.bootstrap.layoutplannerpipeline.LayoutPlannerSetting;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderClipEdge;
import editor.bootstrap.settlementplannerpipeline.SettlementPlannerSetting;
import editor.bootstrap.toolpipeline.ToolSetting;
import editor.bootstrap.toolpipeline.tool.ToolActionGroupStruct;
import editor.bootstrap.toolpipeline.tool.ToolActionStruct;
import editor.bootstrap.toolpipeline.tool.ToolOptionStruct;
import editor.bootstrap.treeviewerpipeline.TreeViewerSetting;

public enum ToolCanvas {

    /*
     * What a window's tools work on right now, each with the tools it takes,
     * the first being the one it starts with, the actions it lists under them
     * in titled groups — one-off operations such as a mesh's selection and
     * geometry edits, run by its window — whether what it holds can blend
     * between values, and every tool option it honours with its range there:
     * a brush is sized in image pixels on the world's layers, in window
     * pixels on a character and in sub-voxels on an item, whose Brush builds
     * and Erase digs the stamp of its tip, Wall stands a wall, Fill moves a
     * run of one part's cubes into the part laid and Pick takes up the part
     * struck, and whose parts are added and deleted. A tool shows only the
     * options both it and the canvas have, and a canvas without Size takes no
     * brush; on one with it, every tool that carries Size strokes with the
     * brush, so a mesh's Select sweeps the brush over its vertices. Biome
     * colors name biomes, so they never blend; heights, bone weights and a
     * sculpted surface do. The world's heights are their own canvas, raised,
     * lowered, smoothed, flattened and erased back to level with the brush,
     * never painted from a palette. A globe's block cube is picked and turned
     * inside its globe. A character's rig and an animation's pose take the
     * tools that pick and drag its joints. A character's UV tab selects the
     * vertices whose edges it marks as seams and whose faces it unwraps; the
     * UV Editor selects, moves, turns and scales their UVs and packs, evens,
     * stitches and pins their islands. The Image Editor paints an image's
     * layers and maps as the world's images are painted, its brush sized in
     * image pixels, and adds and deletes layers. A character's mesh and
     * weights also take Pick, which picks the bone under the pointer to
     * weigh, and Pose, which turns a bone out of the way while the mesh
     * follows; every modelling canvas of a character mirrors (how the bones
     * are drawn is the Properties tab's Bone Display). A character's Topology
     * tab flips, cuts and dissolves the edges clicked (its mesh tab cuts
     * loops too) and evens the faces
     * under the brush, and cleans what a retopology pass leaves; its Hair tab
     * draws, grows, combs, smooths, lengthens, shortens and cuts strands of
     * hair and paints them with the material chosen. A character's Stamp tab
     * joins body parts to it, each scaled and twisted, and lays fur combed
     * one way or the other, with their twins across the body while mirroring.
     * A character's Paint tab's Brush and Fill lay the material chosen
     * instead of the colour, every map at once, while the Materials tab was
     * worked in after the Color Wheel. The Material Viewer turns its light
     * and shows the material on the shape chosen. The tree tabs only look,
     * and grow their preview from a new seed or to another age. The
     * Connections tab only looks, adds entrances and exits to the piece
     * picked and steps which entrance it joins by. The recorder's Timeline
     * selects and cuts clips, nests the selection or opens a nested clip, and
     * exports the media file, as a video or as music, or as MIDI.
     */

    BIOMES(
            ToolSetting.TOOL_CANVAS_BIOMES,
            new EditorTool[] {
                    EditorTool.HAND, EditorTool.BRUSH, EditorTool.SMOOTH, EditorTool.SWIRL, EditorTool.SCATTER,
                    EditorTool.FILL, EditorTool.PICK },
            false,
            imageSize(),
            strength(ToolSetting.TOOL_STRENGTH_DEFAULT),
            twist()),
    HEIGHTS(
            ToolSetting.TOOL_CANVAS_HEIGHTS,
            new EditorTool[] {
                    EditorTool.HAND, EditorTool.BRUSH, EditorTool.SMOOTH, EditorTool.FLATTEN, EditorTool.SWIRL,
                    EditorTool.SCATTER, EditorTool.ERASE },
            true,
            imageSize(),
            strength(ToolSetting.TOOL_STRENGTH_DEFAULT)),
    CUBE(
            ToolSetting.TOOL_CANVAS_CUBE,
            new EditorTool[] { EditorTool.HAND, EditorTool.SELECT, EditorTool.ROTATE },
            false),
    SETTLEMENTS(
            ToolSetting.TOOL_CANVAS_SETTLEMENTS,
            new EditorTool[] { EditorTool.HAND, EditorTool.SELECT, EditorTool.PLACE, EditorTool.ERASE },
            new ToolActionGroupStruct[] { settlementPlacement() },
            false),
    CAMERAS(
            ToolSetting.TOOL_CANVAS_CAMERAS,
            new EditorTool[] { EditorTool.HAND, EditorTool.SELECT, EditorTool.PLACE, EditorTool.ERASE },
            new ToolActionGroupStruct[] { cameraPlacement() },
            false),
    CHARACTER_MESH(
            ToolSetting.TOOL_CANVAS_CHARACTER_MESH,
            new EditorTool[] {
                    EditorTool.HAND, EditorTool.SELECT, EditorTool.MOVE, EditorTool.ROTATE, EditorTool.SCALE,
                    EditorTool.LOOP_CUT, EditorTool.PICK, EditorTool.POSE },
            new ToolActionGroupStruct[] {
                    meshTransform(), meshGeometry(), meshSelection(), bodyParts(), meshPose() },
            false,
            screenSize(),
            element(),
            mirror(),
            xray(),
            wireframe(ToolSetting.TOOL_OPTION_SWITCH_ON),
            gizmo()),
    CHARACTER_TOPOLOGY(
            ToolSetting.TOOL_CANVAS_CHARACTER_TOPOLOGY,
            new EditorTool[] {
                    EditorTool.HAND, EditorTool.SELECT, EditorTool.FLIP_EDGE, EditorTool.LOOP_CUT,
                    EditorTool.DISSOLVE_LOOP, EditorTool.TOPOLOGY },
            new ToolActionGroupStruct[] { topologyFaces(), topologyCleanUp(), meshSelection() },
            false,
            screenSize(),
            strength(ToolSetting.TOOL_TOPOLOGY_STRENGTH_DEFAULT),
            detail(),
            element(),
            mirror(),
            xray(),
            wireframe(ToolSetting.TOOL_OPTION_SWITCH_ON)),
    CHARACTER_HAIR(
            ToolSetting.TOOL_CANVAS_CHARACTER_HAIR,
            new EditorTool[] {
                    EditorTool.HAND, EditorTool.BRUSH, EditorTool.SELECT, EditorTool.DRAW, EditorTool.PLACE,
                    EditorTool.NUDGE, EditorTool.SMOOTH, EditorTool.RAISE, EditorTool.LOWER, EditorTool.ERASE,
                    EditorTool.PICK },
            new ToolActionGroupStruct[] { hairStrands() },
            true,
            screenSize(),
            strength(ToolSetting.TOOL_HAIR_STRENGTH_DEFAULT),
            length(),
            width(),
            mirror()),
    CHARACTER_SCULPT(
            ToolSetting.TOOL_CANVAS_CHARACTER_SCULPT,
            new EditorTool[] {
                    EditorTool.HAND, EditorTool.BRUSH, EditorTool.CLAY, EditorTool.GRAB, EditorTool.SMOOTH,
                    EditorTool.RELAX, EditorTool.INFLATE, EditorTool.PINCH, EditorTool.CREASE, EditorTool.FLATTEN,
                    EditorTool.NUDGE, EditorTool.MASK },
            new ToolActionGroupStruct[] { sculptMask(), bodyParts() },
            true,
            screenSize(),
            strength(ToolSetting.TOOL_SCULPT_STRENGTH_DEFAULT),
            stampScale(),
            stampTurn(),
            comb(),
            mirror(),
            wireframe(ToolSetting.TOOL_OPTION_SWITCH_OFF)),
    CHARACTER_WEIGHTS(
            ToolSetting.TOOL_CANVAS_CHARACTER_WEIGHTS,
            new EditorTool[] {
                    EditorTool.HAND, EditorTool.BRUSH, EditorTool.SELECT, EditorTool.ERASE, EditorTool.SMOOTH,
                    EditorTool.PICK, EditorTool.POSE },
            new ToolActionGroupStruct[] { meshWeights(), meshSelection(), meshPose() },
            true,
            screenSize(),
            strength(ToolSetting.TOOL_WEIGHT_STRENGTH_DEFAULT),
            mirror(),
            xray(),
            wireframe(ToolSetting.TOOL_OPTION_SWITCH_ON)),
    CHARACTER_PAINT(
            ToolSetting.TOOL_CANVAS_CHARACTER_PAINT,
            new EditorTool[] {
                    EditorTool.HAND, EditorTool.BRUSH, EditorTool.ERASE, EditorTool.SMOOTH, EditorTool.FILL,
                    EditorTool.PICK },
            new ToolActionGroupStruct[] {},
            true,
            screenSize(),
            strength(ToolSetting.TOOL_PAINT_STRENGTH_DEFAULT),
            mirror(),
            wireframe(ToolSetting.TOOL_OPTION_SWITCH_OFF)),
    CHARACTER_RIG(
            ToolSetting.TOOL_CANVAS_CHARACTER_RIG,
            new EditorTool[] {
                    EditorTool.HAND, EditorTool.SELECT, EditorTool.MOVE, EditorTool.ROTATE, EditorTool.SCALE,
                    EditorTool.PLACE, EditorTool.ERASE, EditorTool.COLLIDER },
            new ToolActionGroupStruct[] {
                    rigTransforms(), rigActions(), rigLayers(), colliderActions(), hairActions() },
            false,
            mirror()),
    CHARACTER_UV(
            ToolSetting.TOOL_CANVAS_CHARACTER_UV,
            new EditorTool[] { EditorTool.HAND, EditorTool.SELECT },
            new ToolActionGroupStruct[] { uvSeams(), uvUnwrap(), meshSelection() },
            false,
            screenSize(),
            element(),
            mirror(),
            xray(),
            wireframe(ToolSetting.TOOL_OPTION_SWITCH_ON)),
    UV_EDITOR(
            ToolSetting.TOOL_CANVAS_UV_EDITOR,
            new EditorTool[] {
                    EditorTool.HAND, EditorTool.SELECT, EditorTool.MOVE, EditorTool.ROTATE, EditorTool.SCALE },
            new ToolActionGroupStruct[] { uvTransform(), uvUnwrap(), uvIslands(), uvSelection() },
            false),
    IMAGE_EDITOR(
            ToolSetting.TOOL_CANVAS_IMAGE_EDITOR,
            new EditorTool[] {
                    EditorTool.HAND, EditorTool.BRUSH, EditorTool.ERASE, EditorTool.SMOOTH, EditorTool.SWIRL,
                    EditorTool.SCATTER, EditorTool.FILL, EditorTool.PICK },
            new ToolActionGroupStruct[] {},
            true,
            imageSize(),
            strength(ToolSetting.TOOL_PAINT_STRENGTH_DEFAULT),
            twist(),
            stampScale(),
            stampTurn()),
    MATERIAL_VIEWER(
            ToolSetting.TOOL_CANVAS_MATERIAL_VIEWER,
            new EditorTool[] { EditorTool.HAND, EditorTool.LIGHT },
            false,
            shape()),
    TREE(
            ToolSetting.TOOL_CANVAS_TREE,
            new EditorTool[] { EditorTool.HAND },
            new ToolActionGroupStruct[] { treePreview() },
            false),
    ANIMATION_POSE(
            ToolSetting.TOOL_CANVAS_ANIMATION_POSE,
            new EditorTool[] {
                    EditorTool.HAND, EditorTool.ROTATE, EditorTool.SELECT, EditorTool.MOVE, EditorTool.SCALE,
                    EditorTool.IK },
            new ToolActionGroupStruct[] { poseTransform(), poseKeys(), poseWhole() },
            false,
            gizmo(),
            ghosts(),
            motionPath()),
    ITEM(
            ToolSetting.TOOL_CANVAS_ITEM,
            new EditorTool[] { EditorTool.HAND, EditorTool.BRUSH, EditorTool.WALL, EditorTool.FILL, EditorTool.PICK },
            new ToolActionGroupStruct[] { itemPaint() },
            false,
            itemSize(),
            strength(ToolSetting.TOOL_STRENGTH_DEFAULT),
            itemDepth(),
            itemSpacing()),
    CONSTRUCT(
            ToolSetting.TOOL_CANVAS_CONSTRUCT,
            new EditorTool[] { EditorTool.HAND, EditorTool.BRUSH, EditorTool.PLACE, EditorTool.FILL, EditorTool.PICK },
            new ToolActionGroupStruct[] {},
            false,
            constructSize(),
            strength(ToolSetting.TOOL_STRENGTH_DEFAULT),
            piece()),
    LAYOUT(
            ToolSetting.TOOL_CANVAS_LAYOUT,
            new EditorTool[] { EditorTool.HAND },
            new ToolActionGroupStruct[] { layoutPreview() },
            false),
    CONNECTIONS(
            ToolSetting.TOOL_CANVAS_CONNECTIONS,
            new EditorTool[] { EditorTool.HAND },
            new ToolActionGroupStruct[] { connectors() },
            false),
    RECORDER(
            ToolSetting.TOOL_CANVAS_RECORDER,
            new EditorTool[] { EditorTool.HAND, EditorTool.SELECT, EditorTool.CUT },
            new ToolActionGroupStruct[] {
                    recorderTakes(), recorderClip(), recorderKeys(), recorderSounds(), recorderTransition(),
                    recorderNode(), timelineNesting(), timelineExport() },
            false);

    // Values
    public static final ToolCanvas[] VALUES = values();

    // Internal
    private final String label;
    private final EditorTool[] tools;
    private final ToolActionGroupStruct[] actionGroups;
    private final boolean blending;
    private final ToolOptionStruct[] options;

    // Constructor \\

    ToolCanvas(String label, EditorTool[] tools, boolean blending, ToolOptionStruct... options) {
        this(label, tools, new ToolActionGroupStruct[0], blending, options);
    }

    ToolCanvas(
            String label,
            EditorTool[] tools,
            ToolActionGroupStruct[] actionGroups,
            boolean blending,
            ToolOptionStruct... options) {

        this.label = label;
        this.tools = tools;
        this.actionGroups = actionGroups;
        this.blending = blending;
        this.options = options;
    }

    // Actions \\

    private static ToolActionGroupStruct settlementPlacement() {
        return new ToolActionGroupStruct(
                ToolSetting.SETTLEMENT_PLANNER_HEADER_PLACEMENT,
                action(
                ToolSetting.SETTLEMENT_PLANNER_LABEL_PREVIOUS,
                SettlementPlannerSetting.SETTLEMENT_PLANNER_ACTION_PREVIOUS),
                action(
                ToolSetting.SETTLEMENT_PLANNER_LABEL_NEXT, SettlementPlannerSetting.SETTLEMENT_PLANNER_ACTION_NEXT),
                action(
                ToolSetting.SETTLEMENT_PLANNER_LABEL_RANDOM_LAYOUT,
                SettlementPlannerSetting.SETTLEMENT_PLANNER_ACTION_RANDOM_LAYOUT),
                action(
                ToolSetting.SETTLEMENT_PLANNER_LABEL_TURN, SettlementPlannerSetting.SETTLEMENT_PLANNER_ACTION_TURN),
                action(
                ToolSetting.SETTLEMENT_PLANNER_LABEL_EDIT_TYPE,
                SettlementPlannerSetting.SETTLEMENT_PLANNER_ACTION_EDIT_TYPE),
                action(
                ToolSetting.SETTLEMENT_PLANNER_LABEL_DESELECT,
                SettlementPlannerSetting.SETTLEMENT_PLANNER_ACTION_DESELECT),
                action(
                ToolSetting.SETTLEMENT_PLANNER_LABEL_REMOVE,
                SettlementPlannerSetting.SETTLEMENT_PLANNER_ACTION_REMOVE));
    }

    private static ToolActionGroupStruct cameraPlacement() {
        return new ToolActionGroupStruct(
                ToolSetting.CAMERA_PLANNER_HEADER_CAMERA,
                action(ToolSetting.CAMERA_PLANNER_LABEL_PLACE, CameraPlannerSetting.CAMERA_PLANNER_ACTION_PLACE),
                action(ToolSetting.CAMERA_PLANNER_LABEL_PREVIEW, CameraPlannerSetting.CAMERA_PLANNER_ACTION_PREVIEW),
                action(ToolSetting.CAMERA_PLANNER_LABEL_DESELECT, CameraPlannerSetting.CAMERA_PLANNER_ACTION_DESELECT),
                action(ToolSetting.CAMERA_PLANNER_LABEL_REMOVE, CameraPlannerSetting.CAMERA_PLANNER_ACTION_REMOVE));
    }

    private static ToolActionGroupStruct meshTransform() {
        return new ToolActionGroupStruct(
                ToolSetting.CHARACTER_EDITOR_HEADER_TRANSFORM,
                action(ToolSetting.CHARACTER_EDITOR_LABEL_GRAB, CharacterEditorSetting.CHARACTER_EDITOR_KEY_GRAB),
                action(ToolSetting.CHARACTER_EDITOR_LABEL_ROTATE, CharacterEditorSetting.CHARACTER_EDITOR_KEY_ROTATE),
                action(ToolSetting.CHARACTER_EDITOR_LABEL_SCALE, CharacterEditorSetting.CHARACTER_EDITOR_KEY_SCALE),
                action(ToolSetting.CHARACTER_EDITOR_LABEL_SLIDE, CharacterEditorSetting.CHARACTER_EDITOR_KEY_SLIDE));
    }

    private static ToolActionGroupStruct meshGeometry() {
        return new ToolActionGroupStruct(
                ToolSetting.CHARACTER_EDITOR_HEADER_GEOMETRY,
                action(ToolSetting.CHARACTER_EDITOR_LABEL_EXTRUDE, CharacterEditorSetting.CHARACTER_EDITOR_KEY_EXTRUDE),
                action(ToolSetting.CHARACTER_EDITOR_LABEL_INSET, CharacterEditorSetting.CHARACTER_EDITOR_KEY_INSET),
                action(ToolSetting.CHARACTER_EDITOR_LABEL_BEVEL, CharacterEditorSetting.CHARACTER_EDITOR_KEY_BEVEL),
                action(ToolSetting.CHARACTER_EDITOR_LABEL_BRIDGE, CharacterEditorSetting.CHARACTER_EDITOR_KEY_BRIDGE),
                action(
                ToolSetting.CHARACTER_EDITOR_LABEL_DUPLICATE, CharacterEditorSetting.CHARACTER_EDITOR_KEY_DUPLICATE),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_DELETE_VERTICES,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_DELETE_VERTICES),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_DELETE_FACES,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_DELETE_FACES),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_SYMMETRIZE_POSITIVE,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_SYMMETRIZE_POSITIVE),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_SYMMETRIZE_NEGATIVE,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_SYMMETRIZE_NEGATIVE));
    }

    private static ToolActionGroupStruct topologyFaces() {
        return new ToolActionGroupStruct(
                ToolSetting.CHARACTER_TOPOLOGY_HEADER_FACES,
                action(
                ToolSetting.CHARACTER_EDITOR_LABEL_MAKE_FACE, CharacterEditorSetting.CHARACTER_EDITOR_KEY_MAKE_FACE),
                action(ToolSetting.CHARACTER_EDITOR_LABEL_BRIDGE, CharacterEditorSetting.CHARACTER_EDITOR_KEY_BRIDGE),
                action(ToolSetting.CHARACTER_EDITOR_LABEL_MERGE, CharacterEditorSetting.CHARACTER_EDITOR_KEY_MERGE),
                action(
                        ToolSetting.CHARACTER_TOPOLOGY_LABEL_MERGE_DISTANCE,
                        CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_MERGE_DISTANCE),
                action(
                ToolSetting.CHARACTER_EDITOR_LABEL_SUBDIVIDE, CharacterEditorSetting.CHARACTER_EDITOR_KEY_SUBDIVIDE),
                action(ToolSetting.CHARACTER_TOPOLOGY_LABEL_FLIP_FACES,
                CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_FLIP_FACES),
                action(
                        ToolSetting.CHARACTER_TOPOLOGY_LABEL_TRIANGULATE,
                        CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_TRIANGULATE),
                action(
                        ToolSetting.CHARACTER_TOPOLOGY_LABEL_JOIN_TRIANGLES,
                        CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_JOIN_TRIANGLES),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_DELETE_FACES,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_DELETE_FACES));
    }

    private static ToolActionGroupStruct topologyCleanUp() {
        return new ToolActionGroupStruct(
                ToolSetting.CHARACTER_TOPOLOGY_HEADER_CLEAN_UP,
                action(
                        ToolSetting.CHARACTER_TOPOLOGY_LABEL_DELETE_DEGENERATE,
                        CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_DELETE_DEGENERATE),
                action(
                        ToolSetting.CHARACTER_TOPOLOGY_LABEL_SELECT_POLES,
                        CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_SELECT_POLES),
                action(
                        ToolSetting.CHARACTER_TOPOLOGY_LABEL_SELECT_TRIANGLES,
                        CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_SELECT_TRIANGLES),
                action(
                        ToolSetting.CHARACTER_TOPOLOGY_LABEL_SELECT_NON_MANIFOLD,
                        CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_SELECT_NON_MANIFOLD));
    }

    private static ToolActionGroupStruct hairStrands() {
        return new ToolActionGroupStruct(
                ToolSetting.CHARACTER_HAIR_HEADER_STRANDS,
                action(ToolSetting.CHARACTER_HAIR_LABEL_FROM_WORN, CharacterEditorSetting.CHARACTER_HAIR_KEY_FROM_WORN),
                action(
                ToolSetting.CHARACTER_HAIR_LABEL_SELECT_ALL, CharacterEditorSetting.CHARACTER_HAIR_KEY_SELECT_ALL),
                action(
                ToolSetting.CHARACTER_HAIR_LABEL_SELECT_NONE, CharacterEditorSetting.CHARACTER_HAIR_KEY_SELECT_NONE),
                action(
                        ToolSetting.CHARACTER_HAIR_LABEL_SELECT_INVERT,
                        CharacterEditorSetting.CHARACTER_HAIR_KEY_SELECT_INVERT),
                action(ToolSetting.CHARACTER_HAIR_LABEL_DELETE, CharacterEditorSetting.CHARACTER_HAIR_KEY_DELETE));
    }

    private static ToolActionGroupStruct meshWeights() {
        return new ToolActionGroupStruct(
                ToolSetting.CHARACTER_EDITOR_HEADER_WEIGHTS,
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_WEIGHT_ASSIGN,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_ASSIGN),
                action(
                ToolSetting.CHARACTER_EDITOR_LABEL_WEIGHT_ADD, CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_ADD),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_WEIGHT_SUBTRACT,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_SUBTRACT),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_WEIGHT_REMOVE,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_REMOVE),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_WEIGHT_NORMALIZE,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_NORMALIZE),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_WEIGHT_SMOOTH,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_SMOOTH),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_WEIGHT_MIRROR_POSITIVE,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_MIRROR_POSITIVE),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_WEIGHT_MIRROR_NEGATIVE,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_MIRROR_NEGATIVE),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_WEIGHT_DIGITS,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_DIGITS),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_WEIGHT_LOCKS,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_LOCKS),
                action(
                        ToolSetting.CHARACTER_RIG_LABEL_SPRING_PREVIEW,
                        CharacterEditorSetting.CHARACTER_RIG_KEY_SPRING_PREVIEW));
    }

    private static ToolActionGroupStruct meshSelection() {
        return new ToolActionGroupStruct(
                CharacterEditorSetting.CHARACTER_EDITOR_HEADER_SELECTION,
                action(
                ToolSetting.CHARACTER_EDITOR_LABEL_SELECT_ALL, CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_ALL),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_SELECT_NONE,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_NONE),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_SELECT_INVERT,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_INVERT),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_SELECT_LINKED,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_LINKED),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_SELECT_MORE,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_MORE),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_SELECT_LESS,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_LESS),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_SELECT_MIRROR,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_MIRROR),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_SELECT_BONE,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_BONE),
                action(ToolSetting.CHARACTER_EDITOR_LABEL_HIDE, CharacterEditorSetting.CHARACTER_EDITOR_KEY_HIDE),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_HIDE_UNSELECTED,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_HIDE_UNSELECTED),
                action(ToolSetting.CHARACTER_EDITOR_LABEL_REVEAL, CharacterEditorSetting.CHARACTER_EDITOR_KEY_REVEAL));
    }

    private static ToolActionGroupStruct bodyParts() {
        return new ToolActionGroupStruct(
                ToolSetting.CHARACTER_EDITOR_HEADER_PARTS,
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_SELECT_PART,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_PART),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_SAVE_PARTS,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_SAVE_PARTS),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_UPDATE_PARTS,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_UPDATE_PARTS));
    }

    private static ToolActionGroupStruct sculptMask() {
        return new ToolActionGroupStruct(
                ToolSetting.CHARACTER_EDITOR_HEADER_MASK,
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_MASK_INVERT,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_MASK_INVERT),
                action(
                        ToolSetting.CHARACTER_EDITOR_LABEL_MASK_CLEAR,
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_MASK_CLEAR));
    }

    private static ToolActionGroupStruct meshPose() {
        return new ToolActionGroupStruct(
                ToolSetting.CHARACTER_EDITOR_HEADER_POSE,
                action(
                ToolSetting.CHARACTER_EDITOR_LABEL_POSE_RESET, CharacterEditorSetting.CHARACTER_EDITOR_KEY_POSE_RESET));
    }

    private static ToolActionGroupStruct rigTransforms() {
        return new ToolActionGroupStruct(
                ToolSetting.CHARACTER_EDITOR_HEADER_TRANSFORM,
                action(ToolSetting.CHARACTER_EDITOR_LABEL_GRAB, CharacterEditorSetting.CHARACTER_RIG_KEY_MOVE),
                action(ToolSetting.CHARACTER_EDITOR_LABEL_ROTATE, CharacterEditorSetting.CHARACTER_RIG_KEY_TURN),
                action(ToolSetting.CHARACTER_EDITOR_LABEL_SCALE, CharacterEditorSetting.CHARACTER_RIG_KEY_SCALE));
    }

    private static ToolActionGroupStruct rigActions() {
        return new ToolActionGroupStruct(
                ToolSetting.CHARACTER_RIG_HEADER_ACTIONS,
                action(ToolSetting.CHARACTER_RIG_LABEL_EXTRUDE, CharacterEditorSetting.CHARACTER_RIG_KEY_EXTRUDE),
                action(
                CharacterEditorSetting.CHARACTER_RIG_LABEL_ADD_BONE, CharacterEditorSetting.CHARACTER_RIG_KEY_ADD_BONE),
                action(
                CharacterEditorSetting.CHARACTER_RIG_LABEL_REMOVE_BONE,
                CharacterEditorSetting.CHARACTER_RIG_KEY_REMOVE_BONE),
                action(ToolSetting.CHARACTER_RIG_LABEL_RIG_NEW, CharacterEditorSetting.CHARACTER_RIG_KEY_RIG_NEW),
                action(ToolSetting.CHARACTER_RIG_LABEL_RIG_OWN, CharacterEditorSetting.CHARACTER_RIG_KEY_RIG_OWN),
                action(ToolSetting.CHARACTER_RIG_LABEL_DIGITS, CharacterEditorSetting.CHARACTER_RIG_KEY_DIGITS),
                action(ToolSetting.CHARACTER_RIG_LABEL_IK_ADD, CharacterEditorSetting.CHARACTER_RIG_KEY_IK_ADD),
                action(ToolSetting.CHARACTER_RIG_LABEL_IK_REMOVE, CharacterEditorSetting.CHARACTER_RIG_KEY_IK_REMOVE));
    }

    private static ToolActionGroupStruct rigLayers() {
        return new ToolActionGroupStruct(
                ToolSetting.CHARACTER_RIG_HEADER_LAYERS,
                action(ToolSetting.CHARACTER_RIG_LABEL_PART_ADD, CharacterEditorSetting.CHARACTER_RIG_KEY_PART_ADD),
                action(
                ToolSetting.CHARACTER_RIG_LABEL_PART_REMOVE, CharacterEditorSetting.CHARACTER_RIG_KEY_PART_REMOVE));
    }

    private static ToolActionGroupStruct layoutPreview() {
        return new ToolActionGroupStruct(
                ToolSetting.LAYOUT_PLANNER_HEADER_PREVIEW,
                action(
                ToolSetting.LAYOUT_PLANNER_LABEL_NEXT_LAYOUT, LayoutPlannerSetting.LAYOUT_PLANNER_KEY_NEXT_LAYOUT),
                action(ToolSetting.LAYOUT_PLANNER_LABEL_NEXT_SITE, LayoutPlannerSetting.LAYOUT_PLANNER_KEY_NEXT_SITE));
    }

    private static ToolActionGroupStruct connectors() {
        return new ToolActionGroupStruct(
                ToolSetting.CONNECTIONS_HEADER_CONNECTORS,
                action(ToolSetting.CONNECTIONS_LABEL_ADD_ENTRANCE, ConstructEditorSetting.CONNECTIONS_KEY_ADD_ENTRANCE),
                action(ToolSetting.CONNECTIONS_LABEL_ADD_EXIT, ConstructEditorSetting.CONNECTIONS_KEY_ADD_EXIT),
                action(ToolSetting.CONNECTIONS_LABEL_NEXT_JOIN, ConstructEditorSetting.CONNECTIONS_KEY_NEXT_JOIN));
    }

    private static ToolActionGroupStruct treePreview() {
        return new ToolActionGroupStruct(
                TreeViewerSetting.TREE_VIEWER_HEADER_PREVIEW,
                action(TreeViewerSetting.TREE_VIEWER_LABEL_RESEED, TreeViewerSetting.TREE_VIEWER_KEY_RESEED),
                action(TreeViewerSetting.TREE_VIEWER_LABEL_YOUNGER, TreeViewerSetting.TREE_VIEWER_KEY_YOUNGER),
                action(TreeViewerSetting.TREE_VIEWER_LABEL_OLDER, TreeViewerSetting.TREE_VIEWER_KEY_OLDER));
    }

    private static ToolActionGroupStruct itemPaint() {
        return new ToolActionGroupStruct(
                ToolSetting.ITEM_EDITOR_HEADER_PAINT,
                action(ToolSetting.ITEM_EDITOR_LABEL_PAINT, ItemEditorSetting.ITEM_EDITOR_KEY_PAINT));
    }

    private static ToolActionGroupStruct uvSeams() {
        return new ToolActionGroupStruct(
                ToolSetting.UV_HEADER_SEAMS,
                action(ToolSetting.UV_LABEL_MARK_SEAM, CharacterEditorSetting.UV_KEY_MARK_SEAM),
                action(ToolSetting.UV_LABEL_CLEAR_SEAM, CharacterEditorSetting.UV_KEY_CLEAR_SEAM),
                action(ToolSetting.UV_LABEL_SEAMS_FROM_ISLANDS, CharacterEditorSetting.UV_KEY_SEAMS_FROM_ISLANDS));
    }

    private static ToolActionGroupStruct uvTransform() {
        return new ToolActionGroupStruct(
                ToolSetting.CHARACTER_EDITOR_HEADER_TRANSFORM,
                action(ToolSetting.CHARACTER_EDITOR_LABEL_GRAB, CharacterEditorSetting.UV_KEY_GRAB),
                action(ToolSetting.CHARACTER_EDITOR_LABEL_ROTATE, CharacterEditorSetting.UV_KEY_ROTATE),
                action(ToolSetting.CHARACTER_EDITOR_LABEL_SCALE, CharacterEditorSetting.UV_KEY_SCALE));
    }

    private static ToolActionGroupStruct uvUnwrap() {
        return new ToolActionGroupStruct(
                ToolSetting.UV_HEADER_UNWRAP,
                action(ToolSetting.UV_LABEL_UNWRAP, CharacterEditorSetting.UV_KEY_UNWRAP));
    }

    private static ToolActionGroupStruct uvIslands() {
        return new ToolActionGroupStruct(
                ToolSetting.UV_HEADER_ISLANDS,
                action(ToolSetting.UV_LABEL_PACK, CharacterEditorSetting.UV_KEY_PACK),
                action(ToolSetting.UV_LABEL_AVERAGE_SCALE, CharacterEditorSetting.UV_KEY_AVERAGE_SCALE),
                action(ToolSetting.UV_LABEL_STITCH, CharacterEditorSetting.UV_KEY_STITCH),
                action(ToolSetting.UV_LABEL_PIN, CharacterEditorSetting.UV_KEY_PIN),
                action(ToolSetting.UV_LABEL_UNPIN, CharacterEditorSetting.UV_KEY_UNPIN),
                action(ToolSetting.UV_LABEL_FLIP_U, CharacterEditorSetting.UV_KEY_FLIP_U),
                action(ToolSetting.UV_LABEL_FLIP_V, CharacterEditorSetting.UV_KEY_FLIP_V));
    }

    private static ToolActionGroupStruct uvSelection() {
        return new ToolActionGroupStruct(
                ToolSetting.UV_HEADER_SELECTION,
                action(ToolSetting.UV_LABEL_SELECT_ALL, CharacterEditorSetting.UV_KEY_SELECT_ALL),
                action(ToolSetting.UV_LABEL_DESELECT_ALL, CharacterEditorSetting.UV_KEY_DESELECT_ALL),
                action(ToolSetting.UV_LABEL_INVERT, CharacterEditorSetting.UV_KEY_INVERT),
                action(ToolSetting.UV_LABEL_SELECT_LINKED, CharacterEditorSetting.UV_KEY_SELECT_LINKED));
    }

    private static ToolActionGroupStruct colliderActions() {
        return new ToolActionGroupStruct(
                CharacterEditorSetting.CHARACTER_RIG_HEADER_COLLIDERS,
                action(
                ToolSetting.CHARACTER_RIG_LABEL_COLLIDER_ADD, CharacterEditorSetting.CHARACTER_RIG_KEY_COLLIDER_ADD),
                action(
                        ToolSetting.CHARACTER_RIG_LABEL_COLLIDER_REMOVE,
                        CharacterEditorSetting.CHARACTER_RIG_KEY_COLLIDER_REMOVE));
    }

    private static ToolActionGroupStruct hairActions() {
        return new ToolActionGroupStruct(
                ToolSetting.CHARACTER_RIG_HEADER_HAIR,
                action(ToolSetting.CHARACTER_RIG_LABEL_HAIR, CharacterEditorSetting.CHARACTER_RIG_KEY_HAIR),
                action(ToolSetting.CHARACTER_RIG_LABEL_SPRING_ADD, CharacterEditorSetting.CHARACTER_RIG_KEY_SPRING_ADD),
                action(
                ToolSetting.CHARACTER_RIG_LABEL_SPRING_REMOVE, CharacterEditorSetting.CHARACTER_RIG_KEY_SPRING_REMOVE),
                action(
                        ToolSetting.CHARACTER_RIG_LABEL_SPRING_PREVIEW,
                        CharacterEditorSetting.CHARACTER_RIG_KEY_SPRING_PREVIEW));
    }

    private static ToolActionGroupStruct timelineNesting() {
        return new ToolActionGroupStruct(
                ToolSetting.TOOL_ACTION_HEADER_NESTING,
                action(ToolSetting.TOOL_ACTION_LABEL_NEST_SELECTION, RecorderSetting.RECORDER_KEY_CLIP_NEST),
                action(ToolSetting.TOOL_ACTION_LABEL_OPEN_NESTED, RecorderSetting.RECORDER_KEY_CLIP_OPEN));
    }

    private static ToolActionGroupStruct timelineExport() {
        return new ToolActionGroupStruct(
                ToolSetting.TOOL_ACTION_HEADER_EXPORT,
                action(ToolSetting.TOOL_ACTION_LABEL_EXPORT_MIDI, RecorderSetting.RECORDER_KEY_EXPORT_MIDI));
    }

    private static ToolActionGroupStruct recorderTakes() {
        return new ToolActionGroupStruct(
                ToolSetting.TOOL_ACTION_HEADER_TAKES,
                action(ToolSetting.TOOL_ACTION_LABEL_TAKE_PLACE, RecorderSetting.RECORDER_KEY_TAKE_PLACE),
                action(ToolSetting.TOOL_ACTION_LABEL_TAKE_RENAME, RecorderSetting.RECORDER_KEY_TAKE_RENAME),
                action(ToolSetting.TOOL_ACTION_LABEL_TAKE_DELETE, RecorderSetting.RECORDER_KEY_TAKE_DELETE));
    }

    private static ToolActionGroupStruct recorderClip() {
        return new ToolActionGroupStruct(
                ToolSetting.TOOL_ACTION_HEADER_CLIP,
                action(ToolSetting.TOOL_ACTION_LABEL_TRIM_START, RecorderSetting.RECORDER_KEY_CLIP_TRIM_START),
                action(ToolSetting.TOOL_ACTION_LABEL_TRIM_END, RecorderSetting.RECORDER_KEY_CLIP_TRIM_END),
                action(ToolSetting.TOOL_ACTION_LABEL_SPLIT, RecorderSetting.RECORDER_KEY_CLIP_SPLIT),
                action(ToolSetting.TOOL_ACTION_LABEL_STAMP, RecorderSetting.RECORDER_KEY_CLIP_STAMP),
                action(ToolSetting.TOOL_ACTION_LABEL_TRANSITION_IN,
                        RecorderSetting.RECORDER_KEY_TRANSITION_PREFIX + RecorderClipEdge.START.getKey()),
                action(ToolSetting.TOOL_ACTION_LABEL_TRANSITION_OUT,
                        RecorderSetting.RECORDER_KEY_TRANSITION_PREFIX + RecorderClipEdge.END.getKey()),
                action(ToolSetting.TOOL_ACTION_LABEL_FILTER_APPLY, RecorderSetting.RECORDER_KEY_FILTER_APPLY),
                action(ToolSetting.TOOL_ACTION_LABEL_FILTER_REMOVE, RecorderSetting.RECORDER_KEY_FILTER_REMOVE),
                action(ToolSetting.TOOL_ACTION_LABEL_REMOVE_CLIP, RecorderSetting.RECORDER_KEY_CLIP_REMOVE));
    }

    private static ToolActionGroupStruct recorderKeys() {
        return new ToolActionGroupStruct(
                ToolSetting.TOOL_ACTION_HEADER_KEYS,
                action(ToolSetting.TOOL_ACTION_LABEL_KEY_ADD, RecorderSetting.RECORDER_KEY_KEY_ADD),
                action(ToolSetting.TOOL_ACTION_LABEL_KEY_DELETE, RecorderSetting.RECORDER_KEY_KEY_DELETE),
                action(ToolSetting.TOOL_ACTION_LABEL_KEY_COPY, RecorderSetting.RECORDER_KEY_KEY_COPY),
                action(ToolSetting.TOOL_ACTION_LABEL_KEY_PASTE, RecorderSetting.RECORDER_KEY_KEY_PASTE),
                action(ToolSetting.TOOL_ACTION_LABEL_KEY_MODE, RecorderSetting.RECORDER_KEY_KEY_MODE),
                action(ToolSetting.TOOL_ACTION_LABEL_KEY_VALUE, RecorderSetting.RECORDER_KEY_KEY_VALUE),
                action(ToolSetting.TOOL_ACTION_LABEL_FRAME_KEYS, RecorderSetting.RECORDER_KEY_FRAME_KEYS),
                action(ToolSetting.TOOL_ACTION_LABEL_CURVE_REFIT, RecorderSetting.RECORDER_KEY_CURVE_REFIT),
                action(ToolSetting.TOOL_ACTION_LABEL_TAKE_REFIT, RecorderSetting.RECORDER_KEY_TAKE_REFIT));
    }

    private static ToolActionGroupStruct recorderSounds() {
        return new ToolActionGroupStruct(
                ToolSetting.TOOL_ACTION_HEADER_SOUNDS,
                action(ToolSetting.TOOL_ACTION_LABEL_SOUND_ADD, RecorderSetting.RECORDER_KEY_SOUND_ADD),
                action(ToolSetting.TOOL_ACTION_LABEL_SOUND_VOLUME, RecorderSetting.RECORDER_KEY_SOUND_VOLUME),
                action(ToolSetting.TOOL_ACTION_LABEL_SOUND_PITCH, RecorderSetting.RECORDER_KEY_SOUND_PITCH),
                action(ToolSetting.TOOL_ACTION_LABEL_SOUND_LENGTH, RecorderSetting.RECORDER_KEY_SOUND_LENGTH),
                action(ToolSetting.TOOL_ACTION_LABEL_SOUND_SEEK, RecorderSetting.RECORDER_KEY_SOUND_SEEK),
                action(ToolSetting.TOOL_ACTION_LABEL_SOUND_COPY, RecorderSetting.RECORDER_KEY_SOUND_COPY),
                action(ToolSetting.TOOL_ACTION_LABEL_SOUND_REPLACE, RecorderSetting.RECORDER_KEY_SOUND_REPLACE),
                action(ToolSetting.TOOL_ACTION_LABEL_SOUND_REMOVE, RecorderSetting.RECORDER_KEY_SOUND_REMOVE),
                action(ToolSetting.TOOL_ACTION_LABEL_SOUND_REMOVE_ALL, RecorderSetting.RECORDER_KEY_SOUND_REMOVE_ALL));
    }

    private static ToolActionGroupStruct recorderTransition() {
        return new ToolActionGroupStruct(
                ToolSetting.TOOL_ACTION_HEADER_TRANSITION,
                action(ToolSetting.TOOL_ACTION_LABEL_TRANSITION_LENGTH,
                        RecorderSetting.RECORDER_KEY_TRANSITION_LENGTH),
                action(ToolSetting.TOOL_ACTION_LABEL_TRANSITION_REPLACE,
                        RecorderSetting.RECORDER_KEY_TRANSITION_REPLACE),
                action(ToolSetting.TOOL_ACTION_LABEL_TRANSITION_REMOVE,
                        RecorderSetting.RECORDER_KEY_TRANSITION_REMOVE));
    }

    private static ToolActionGroupStruct poseTransform() {
        return new ToolActionGroupStruct(
                ToolSetting.CHARACTER_EDITOR_HEADER_TRANSFORM,
                action(ToolSetting.CHARACTER_EDITOR_LABEL_GRAB, AnimationEditorSetting.ANIMATION_EDITOR_KEY_GRAB),
                action(ToolSetting.CHARACTER_EDITOR_LABEL_ROTATE, AnimationEditorSetting.ANIMATION_EDITOR_KEY_ROTATE),
                action(ToolSetting.CHARACTER_EDITOR_LABEL_SCALE, AnimationEditorSetting.ANIMATION_EDITOR_KEY_SCALE),
                action(
                        ToolSetting.ANIMATION_POSE_LABEL_CLEAR_ROTATION,
                        AnimationEditorSetting.ANIMATION_EDITOR_KEY_CLEAR_ROTATION),
                action(
                        ToolSetting.ANIMATION_POSE_LABEL_CLEAR_POSITION,
                        AnimationEditorSetting.ANIMATION_EDITOR_KEY_CLEAR_POSITION),
                action(
                        ToolSetting.ANIMATION_POSE_LABEL_CLEAR_SCALE,
                        AnimationEditorSetting.ANIMATION_EDITOR_KEY_CLEAR_SCALE));
    }

    private static ToolActionGroupStruct poseKeys() {
        return new ToolActionGroupStruct(
                ToolSetting.ANIMATION_POSE_HEADER_KEYS,
                action(ToolSetting.ANIMATION_POSE_LABEL_RECORD, AnimationEditorSetting.ANIMATION_EDITOR_KEY_RECORD),
                action(ToolSetting.ANIMATION_POSE_LABEL_ADD_KEY, AnimationEditorSetting.ANIMATION_EDITOR_KEY_ADD_KEY),
                action(
                        ToolSetting.ANIMATION_POSE_LABEL_DELETE_KEY,
                        AnimationEditorSetting.ANIMATION_EDITOR_KEY_DELETE_KEY),
                action(
                        ToolSetting.ANIMATION_POSE_LABEL_PREVIOUS_KEY,
                        AnimationEditorSetting.ANIMATION_EDITOR_KEY_PREVIOUS_KEY),
                action(
                        ToolSetting.ANIMATION_POSE_LABEL_NEXT_KEY,
                        AnimationEditorSetting.ANIMATION_EDITOR_KEY_NEXT_KEY),
                action(
                        ToolSetting.ANIMATION_POSE_LABEL_KEY_EARLIER,
                        AnimationEditorSetting.ANIMATION_EDITOR_KEY_KEY_EARLIER),
                action(
                        ToolSetting.ANIMATION_POSE_LABEL_KEY_LATER,
                        AnimationEditorSetting.ANIMATION_EDITOR_KEY_KEY_LATER));
    }

    private static ToolActionGroupStruct poseWhole() {
        return new ToolActionGroupStruct(
                ToolSetting.ANIMATION_POSE_HEADER_POSE,
                action(
                        ToolSetting.ANIMATION_POSE_LABEL_KEY_POSE,
                        AnimationEditorSetting.ANIMATION_EDITOR_KEY_KEY_POSE),
                action(ToolSetting.ANIMATION_POSE_LABEL_COPY, AnimationEditorSetting.ANIMATION_EDITOR_KEY_COPY_POSE),
                action(ToolSetting.ANIMATION_POSE_LABEL_PASTE, AnimationEditorSetting.ANIMATION_EDITOR_KEY_PASTE_POSE),
                action(
                        ToolSetting.ANIMATION_POSE_LABEL_PASTE_MIRRORED,
                        AnimationEditorSetting.ANIMATION_EDITOR_KEY_PASTE_MIRRORED),
                action(
                        ToolSetting.ANIMATION_POSE_LABEL_MIRROR,
                        AnimationEditorSetting.ANIMATION_EDITOR_KEY_MIRROR_POSE));
    }

    private static ToolActionGroupStruct recorderNode() {
        return new ToolActionGroupStruct(
                ToolSetting.TOOL_ACTION_HEADER_NODE,
                action(ToolSetting.TOOL_ACTION_LABEL_NODE_PREVIOUS, RecorderSetting.RECORDER_KEY_NODE_PREVIOUS),
                action(ToolSetting.TOOL_ACTION_LABEL_NODE_NEXT, RecorderSetting.RECORDER_KEY_NODE_NEXT),
                action(ToolSetting.TOOL_ACTION_LABEL_NODE_REMOVE, RecorderSetting.RECORDER_KEY_NODE_REMOVE));
    }

    private static ToolActionStruct action(String label, String key) {
        return new ToolActionStruct(label, key);
    }

    // Options \\

    private static ToolOptionStruct imageSize() {
        return new ToolOptionStruct(
                ToolOption.SIZE,
                ToolSetting.TOOL_IMAGE_SIZE_MIN,
                ToolSetting.TOOL_IMAGE_SIZE_MAX,
                ToolSetting.TOOL_IMAGE_SIZE_STEP,
                ToolSetting.TOOL_IMAGE_SIZE_DEFAULT);
    }

    private static ToolOptionStruct itemSize() {
        return new ToolOptionStruct(
                ToolOption.SIZE,
                ToolSetting.TOOL_ITEM_SIZE_MIN,
                ToolSetting.TOOL_ITEM_SIZE_MAX,
                ToolSetting.TOOL_ITEM_SIZE_STEP,
                ToolSetting.TOOL_ITEM_SIZE_DEFAULT);
    }

    private static ToolOptionStruct itemDepth() {
        return new ToolOptionStruct(
                ToolOption.DEPTH,
                ToolSetting.TOOL_ITEM_DEPTH_MIN,
                ToolSetting.TOOL_ITEM_DEPTH_MAX,
                ToolSetting.TOOL_ITEM_DEPTH_STEP,
                ToolSetting.TOOL_ITEM_DEPTH_DEFAULT);
    }

    private static ToolOptionStruct itemSpacing() {
        return new ToolOptionStruct(
                ToolOption.SPACING,
                ToolSetting.TOOL_ITEM_SPACING_MIN,
                ToolSetting.TOOL_ITEM_SPACING_MAX,
                ToolSetting.TOOL_ITEM_SPACING_STEP,
                ToolSetting.TOOL_ITEM_SPACING_DEFAULT);
    }

    private static ToolOptionStruct constructSize() {
        return new ToolOptionStruct(
                ToolOption.SIZE,
                ToolSetting.TOOL_CONSTRUCT_SIZE_MIN,
                ToolSetting.TOOL_CONSTRUCT_SIZE_MAX,
                ToolSetting.TOOL_CONSTRUCT_SIZE_STEP,
                ToolSetting.TOOL_CONSTRUCT_SIZE_DEFAULT);
    }

    private static ToolOptionStruct screenSize() {
        return new ToolOptionStruct(
                ToolOption.SIZE,
                ToolSetting.TOOL_SCREEN_SIZE_MIN,
                ToolSetting.TOOL_SCREEN_SIZE_MAX,
                ToolSetting.TOOL_SCREEN_SIZE_STEP,
                ToolSetting.TOOL_SCREEN_SIZE_DEFAULT);
    }

    private static ToolOptionStruct strength(float defaultValue) {
        return new ToolOptionStruct(
                ToolOption.STRENGTH,
                ToolSetting.TOOL_STRENGTH_STEP,
                1f,
                ToolSetting.TOOL_STRENGTH_STEP,
                defaultValue);
    }

    private static ToolOptionStruct toggle(ToolOption option, int defaultIndex) {
        return new ToolOptionStruct(
                option, ToolOptionKind.SWITCH, ToolSetting.TOOL_OPTION_SWITCH_NAMES, defaultIndex);
    }

    private static ToolOptionStruct choice(ToolOption option, String[] names, int defaultIndex) {
        return new ToolOptionStruct(option, ToolOptionKind.CHOICE, names, defaultIndex);
    }

    private static ToolOptionStruct mirror() {
        return toggle(ToolOption.MIRROR, ToolSetting.TOOL_OPTION_SWITCH_ON);
    }

    private static ToolOptionStruct xray() {
        return toggle(ToolOption.XRAY, ToolSetting.TOOL_OPTION_SWITCH_OFF);
    }

    private static ToolOptionStruct wireframe(int defaultIndex) {
        return toggle(ToolOption.WIREFRAME, defaultIndex);
    }

    private static ToolOptionStruct gizmo() {
        return toggle(ToolOption.GIZMO, ToolSetting.TOOL_OPTION_SWITCH_ON);
    }

    private static ToolOptionStruct ghosts() {
        return new ToolOptionStruct(
                ToolOption.GHOSTS, 0f, ToolSetting.TOOL_GHOSTS_MAX, 1f, ToolSetting.TOOL_GHOSTS_DEFAULT);
    }

    private static ToolOptionStruct motionPath() {
        return toggle(ToolOption.MOTION_PATH, ToolSetting.TOOL_OPTION_SWITCH_OFF);
    }

    private static ToolOptionStruct detail() {
        return new ToolOptionStruct(
                ToolOption.DETAIL,
                ToolSetting.TOOL_TOPOLOGY_DETAIL_MIN,
                ToolSetting.TOOL_TOPOLOGY_DETAIL_MAX,
                ToolSetting.TOOL_TOPOLOGY_DETAIL_STEP,
                ToolSetting.TOOL_TOPOLOGY_DETAIL_DEFAULT);
    }

    private static ToolOptionStruct length() {
        return new ToolOptionStruct(
                ToolOption.LENGTH,
                ToolSetting.TOOL_HAIR_LENGTH_MIN,
                ToolSetting.TOOL_HAIR_LENGTH_MAX,
                ToolSetting.TOOL_HAIR_LENGTH_STEP,
                ToolSetting.TOOL_HAIR_LENGTH_DEFAULT);
    }

    private static ToolOptionStruct width() {
        return new ToolOptionStruct(
                ToolOption.WIDTH,
                ToolSetting.TOOL_HAIR_WIDTH_MIN,
                ToolSetting.TOOL_HAIR_WIDTH_MAX,
                ToolSetting.TOOL_HAIR_WIDTH_STEP,
                ToolSetting.TOOL_HAIR_WIDTH_DEFAULT);
    }

    private static ToolOptionStruct shape() {
        return choice(ToolOption.SHAPE, ToolSetting.TOOL_SHAPE_NAMES, ToolSetting.TOOL_SHAPE_DEFAULT);
    }

    private static ToolOptionStruct element() {
        return choice(ToolOption.ELEMENT, ToolSetting.TOOL_ELEMENT_NAMES, ToolSetting.TOOL_ELEMENT_DEFAULT);
    }

    private static ToolOptionStruct piece() {
        return choice(ToolOption.PIECE, ToolSetting.TOOL_PIECE_NAMES, ToolSetting.TOOL_PIECE_FULL);
    }

    private static ToolOptionStruct comb() {
        return choice(ToolOption.COMB, ToolSetting.TOOL_COMB_NAMES, ToolSetting.TOOL_COMB_DEFAULT);
    }

    private static ToolOptionStruct twist() {
        return new ToolOptionStruct(
                ToolOption.TWIST,
                -ToolSetting.TOOL_TWIST_MAX,
                ToolSetting.TOOL_TWIST_MAX,
                ToolSetting.TOOL_TWIST_STEP,
                ToolSetting.TOOL_TWIST_DEFAULT);
    }

    private static ToolOptionStruct stampScale() {
        return new ToolOptionStruct(
                ToolOption.SCALE,
                ToolSetting.TOOL_STAMP_SCALE_MIN,
                ToolSetting.TOOL_STAMP_SCALE_MAX,
                ToolSetting.TOOL_STAMP_SCALE_STEP,
                ToolSetting.TOOL_STAMP_SCALE_DEFAULT);
    }

    private static ToolOptionStruct stampTurn() {
        return new ToolOptionStruct(
                ToolOption.TURN,
                -ToolSetting.TOOL_STAMP_TURN_MAX,
                ToolSetting.TOOL_STAMP_TURN_MAX,
                ToolSetting.TOOL_TWIST_STEP,
                ToolSetting.TOOL_STAMP_TURN_DEFAULT);
    }

    // Support \\

    public boolean supports(EditorTool tool) {

        for (int i = 0; i < tools.length; i++)
            if (tools[i] == tool)
                return true;

        return false;
    }

    public boolean hasAction(String actionKey) {

        for (int i = 0; i < actionGroups.length; i++) {

            ToolActionStruct[] actions = actionGroups[i].getActions();

            for (int j = 0; j < actions.length; j++)
                if (actions[j].getKey().equals(actionKey))
                    return true;
        }

        return false;
    }

    public ToolOptionStruct findOption(ToolOption option) {

        for (int i = 0; i < options.length; i++)
            if (options[i].getOption() == option)
                return options[i];

        return null;
    }

    // Accessible \\

    public String getLabel() {
        return label;
    }

    public EditorTool[] getTools() {
        return tools;
    }

    public ToolActionGroupStruct[] getActionGroups() {
        return actionGroups;
    }

    public EditorTool getDefaultTool() {
        return tools[0];
    }

    public boolean isBlending() {
        return blending;
    }

    public boolean takesBrush() {
        return findOption(ToolOption.SIZE) != null;
    }

    public boolean strokes(EditorTool tool) {
        return takesBrush() && tool.hasOption(ToolOption.SIZE);
    }
}

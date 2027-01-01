# Menu Pipeline (code guide)

Where the menu code lives, who owns each operation, its settings and its traps: fonts, menus and their elements, hit
testing, menu drawing and the hierarchy panels. `.claude/CLAUDE.md` still applies in full.

---

## Layout

- **`MenuPipeline`** (`application/bootstrap/menupipeline/`) creates `FontManager`, then `MenuManager`, then
  `HierarchyManager` (fonts before menus, since menus need fonts at load; panels lay out after the frame's menus have
  drawn and dispatched clicks).
- **`fontmanager/`:** `FontManager` (the font palette), `FontLoader` (every TTF and OTF under the fonts folder),
  `FontBuilder` (rasterize large, pack into an atlas with an empty gutter round every glyph, upload as a one-layer
  texture array with two halved copies for small text, through `TextureManager`),
  `FontRasterizerUtility` and `FontGLSLUtility` (package-private helpers), `FontRenderSystem` (glyph instances into
  the shared composite path, one buffer per window and font).
- **`menumanager/`:** `MenuManager` (the menu palette and every open and close), `MenuLoader` and `MenuBuilder` (menu
  files into `MenuHandle`s and master `ElementHandle`s, with `MenuFileParserUtility` for state blocks, callbacks,
  colours and animations), `ElementSystem` (the master registry and every element instance built), `ElementHitSystem`
  (hover, click, drag and scroll across the hovered windows; callbacks resolved once by reflection; a click an element
  took stays taken for the frame, `isClickTaken`), `MenuRenderSystem` (each visible element tree drawn every frame:
  state, sprite, colour, text fit, pose, masks).
- **`hierarchymanager/`:** `HierarchyManager` (providers become tabs on every panel; `openHierarchy` and
  `closeHierarchy`), `HierarchyLayoutBranch` (tabs and rows injected into the panel's menu), `HierarchyBranch` (click
  handlers).
- **Data folders:** `font/` (`FontHandle`, `FontInstance`, `FontTileData`, `GlyphMetricStruct`), `menu/`
  (`MenuData`, `MenuHandle`, `MenuInstance`, `MenuNodeStruct`), `element/` (`ElementData`, `ElementHandle`,
  `ElementInstance`, the layout, colour, state and animation records, `PositionStepsStruct` (every place an element
  that follows something through a window can take, made once), and the enums `ElementType`, `StackDirection`,
  `TextAlign`, `ThemeColor`, `MenuEase`), `menulist/` (`MenuListHandle`, a window's open menus), `canvas/`
  (`CanvasInstance`), `hierarchy/` (`HierarchyInstance`, `HierarchyNodeStruct`, `HierarchyTabProvider`).
- **`util/`:** `StripLayoutUtility` (every tab bar's widths), `NameInputUtility` (typed names).
- **`textentry/`:** `TextEntryInstance`, one text being typed and its caret (the talk board's line, a quick reply being
  rewritten in the settings).
- **The game's menus:** `menumanager/MenuSystem` (the UI target) and `MainMenuSystem` (opens the main menu) are created
  per window by `RuntimeContext`, with `menueventsmanager/MenuEventsManager`, whose branches answer the game menus'
  callbacks: `menus/` (main, load, pause, photo mode, HUD, the title of a place entered, defeat), `menus/settings/`,
  `menus/charactercreator/`, `menus/character/`, `menus/inventory/` (each with its `*SessionInstance`, one per open
  window), `menus/dialogue/`, `menus/music/`, `menus/shop/` (a keeper's list), `menus/book/` (`BookPipeline.md`),
  `menus/notebook/` (writes the journal), `menus/shipwright/`, `menus/shipdesign/`, `menus/structuretable/`,
  `menus/structurebench/`, with the shared buttons and progression text in `menus/` and the name input in the pipeline's
  `util/`. Menu files name these classes by package (`application.bootstrap.menupipeline.menueventsmanager...`), so a
  move rewrites every menu that names one. Their constants are `MenuSetting`'s, one label per menu or feature, after the
  pipeline's own.

## Settings

`MenuSetting` beside `MenuPipeline`, in the shader token list, one label per class in creation order. Every key of a
menu file is a `MENU_KEY_*` setting (`MenuBuilder` and `MenuFileParserUtility` share one set), and the font, theme,
layout and animation keys likewise. The font size bounds the user settings read (`FONT_MIN_SIZE_*`) and
`MAIN_WINDOW_ID` stay in `EngineSetting`, since `engine/` reads them.

- **Dimensions.** A dimension is a percentage of its parent (`MENU_DIMENSION_PERCENT_SUFFIX`), pixels
  (`MENU_DIMENSION_PIXEL_SUFFIX`) or `calc(...)` of both (`MENU_DIMENSION_CALC_OPEN`, `MENU_DIMENSION_CALC_CLOSE`).
- **Callbacks.** A callback is written class, method, argument (`MENU_CALLBACK_CLASS`, `MENU_CALLBACK_METHOD`,
  `MENU_CALLBACK_ARGUMENT`).
- **Labels of several lines.** A label with `lines` above 1 wraps its text over that many lines sharing its height; its
  `font_size` is a share of one line. The text breaks at spaces by its measured width, is drawn smaller until it fits,
  and is cut with an ellipsis only at the user's smallest text size (`FontInstance.flowText`). Centred text is centred
  both ways, other text starts at the top.
- **Carets.** `ElementInstance.setCaret(place)` gives a label a blinking caret, drawn by the label itself as one more
  glyph (`FONT_CARET*`, `CARET_BLINK_*`): it moves none of the text and starts its blink over whenever it moves. The
  menu only says where it is.
- **Font instances.** One glyph is eight floats (`FONT_GLYPH_X` ... `FONT_GLYPH_V_SPAN`), sent as three attributes
  (`FONT_INSTANCE_ATTRIBUTE_SIZES`).
- **Tab strips.** The halvings that find the width a row's widest tabs shrink to (`StripLayoutUtility`).

## Structs kept

All stay Structs because the chain cannot hold them: the parsed records a menu file is built from
(`LayoutStruct`, `DimensionValueStruct`, `DimensionVector2Struct`, `MenuColorStruct`, `ElementStateStruct`,
`ElementAnimationStruct`, `ElementKeyframeStruct`, `MenuNodeStruct`), `ElementPoseStruct` (one scratch pose
`MenuRenderSystem` reuses for every animated element), `GlyphMetricStruct` (a record in `FontHandle`'s table),
`HierarchyNodeStruct` (a provider's row), and the nested scratch of the systems (`FontCompositeStruct`,
`ResolvedCallbackStruct`).

## Traps

- **All text is drawn after all sprites**, in one batch. A sprite never hides a label: narrow the label's mask
  (`ElementInstance.setMaskInsets`), as the book's turning page does.
- A sprite element may name a `material` of its own, whose shader then draws it (`BookMenu`). A `PageTurnStruct` on an
  element bends every label inside it.
- **Long text is set once, then drawn from its lines.** `TypesetUtility.flow` breaks a marked text (`BookPipeline.md`)
  into the lines and pages of a `TextFlowStruct`; `ElementInstance` shows two of its pages. Set it again only when the
  text or the page's size changes.
- **A font may name an italic file**, rasterized into the same atlas. The atlas holds one channel, so a font's shader
  reads coverage from red.
- **A workshop station opens as a chest too**, with the crafting panel (`menus/workshop/`) where a second list would be;
  `InventoryBranch.moveTo` follows the piece to another station, and `InventoryWorkBranch` turns rubbing into strokes.
- **The inventory opens a body as it opens a chest.** `InventorySessionInstance` holds the `RemainsInstance`; closing or
  walking off lets go of it, and the note under the crosshair (`HUDBranch`) names the keys bound to Interact and Drag.
- **Menu space runs 0 to 1, left to right and bottom to top;** `CanvasInstance` is in OpenGL space.
- **Masters register by key before any menu refers to them.** `MenuLoader.onComplete` resolves every deferred
  reference once all files are read; a reference to a master no file defines fails loudly there. A row injected
  while menus still load (a tab the saved layout reopened) requests its file at once (`MenuManager.createInjected`).
- **Callbacks are resolved once.** `ElementHitSystem` caches each callback's class, method and argument; a method
  renamed in code must be renamed in every menu file.
- **The place title** (`PlaceTitleBranch`, menu `HUD/Place`, `Place.md`) is opened by name when the player has settled
  in a new place and closes itself; its fade is the menu file's own animation, which must end with
  `PLACE_TITLE_SECONDS`.
- **Themed colours are read live** from the user settings on every resolve, so a palette change shows at once; never
  cache a themed colour's RGBA.
- **A released label's buffers live until the next frame.** Text is queued as menus render and drawn after them, so
  `FontRenderSystem` retires the buffers of a label released mid-frame and disposes them in its own `update`; disposing
  at once made a refreshed panel's text blink.
- **Text is laid out only when it changes.** `FontInstance.setText`, `fitWidth` and `flowText` return early on the same
  input; keep any new text path behind the same checks.
- **A pivot says which way an element reaches from its anchor.** Pivot `top` reaches up from the anchor and `bottom`
  hangs below it, so a button inside a board's lower edge is anchor `bottom_left` with pivot `top_left`, and one hung
  under the board is pivot `bottom_left`. Getting it backwards lays buttons over the board's words.
- **All text of a window is drawn over all its sprites,** so the words of a menu underneath show through one on top.
  A menu that opens another hides itself until it closes (`MenuInstance.hide`, `show`).
- **A label's font size** is a share of its height, and cannot be set where a menu places a master label with `use`; set
  the label's height there instead.

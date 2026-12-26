package application.bootstrap.menupipeline.menumanager;

import java.io.File;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.ElementAnimationStruct;
import application.bootstrap.menupipeline.element.ElementData;
import application.bootstrap.menupipeline.element.ElementHandle;
import application.bootstrap.menupipeline.element.ElementStateStruct;
import application.bootstrap.menupipeline.element.ElementType;
import application.bootstrap.menupipeline.element.LayoutStruct;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.StackDirection;
import application.bootstrap.menupipeline.element.TextAlign;
import application.bootstrap.menupipeline.menu.MenuData;
import application.bootstrap.menupipeline.menu.MenuHandle;
import application.bootstrap.menupipeline.menu.MenuNodeStruct;
import application.bootstrap.shaderpipeline.spritemanager.SpriteManager;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

class MenuBuilder extends BuilderPackage {

    /*
     * Parses menu ARPG into MenuHandles and ElementHandles at bootstrap: the four state blocks, click and drag
     * callbacks, animation timelines, and the sound cues a menu plays as it opens, closes and is clicked. Inline
     * masters are registered under the scope they are declared in, so two templates can share a child id.
     */

    // Internal
    private SpriteManager spriteManager;
    private ElementSystem elementSystem;
    private SoundCueManager soundCueManager;
    private File root;
    private ObjectOpenHashSet<String> registeredFiles;
    private ObjectArrayList<Runnable> deferredRefs;

    // Internal \\

    @Override
    protected void get() {

        this.spriteManager = get(SpriteManager.class);
        this.elementSystem = get(ElementSystem.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    // Management \\

    void init(File root) {

        this.root = root;
        this.registeredFiles = new ObjectOpenHashSet<>();
        this.deferredRefs = new ObjectArrayList<>();
    }

    // Build \\

    ObjectArrayList<MenuHandle> processFile(File file, String filePath) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);

        if (!registeredFiles.contains(filePath)) {

            if (elementSystem.isFileLoading(filePath))
                throwException("Circular file dependency at: '" + filePath + "'");

            elementSystem.beginFileLoad(filePath);
            registeredFiles.add(filePath);

            try {
                registerTopLevelMasters(filePath, arpg);
            } finally {
                elementSystem.endFileLoad(filePath);
            }
        }

        ObjectArrayList<MenuHandle> handles = new ObjectArrayList<>();

        if (!arpg.has(MenuSetting.MENU_KEY_MENUS))
            return handles;

        ArpgArrayStruct menusArpg = arpg.getAsArray(MenuSetting.MENU_KEY_MENUS);

        for (int i = 0; i < menusArpg.size(); i++)
            handles.add(buildMenuHandle(filePath, menusArpg.get(i).getAsObject()));

        return handles;
    }

    void resolveAllDeferredRefs() {

        for (int i = 0; i < deferredRefs.size(); i++)
            deferredRefs.get(i).run();

        deferredRefs.clear();
    }

    // Menus \\

    private MenuHandle buildMenuHandle(String filePath, ArpgObjectStruct menuArpg) {

        String id = ArpgUtility.validateString(menuArpg, MenuSetting.MENU_KEY_ID);
        boolean lockInput = ArpgUtility.getBoolean(menuArpg, MenuSetting.MENU_KEY_LOCK_INPUT, false);
        boolean raycastInput = ArpgUtility.getBoolean(menuArpg, MenuSetting.MENU_KEY_RAYCAST_INPUT, false);
        boolean hasCanvasArea = scanForCanvasArea(menuArpg);

        ObjectArrayList<String> entryPoints = new ObjectArrayList<>();

        if (menuArpg.has(MenuSetting.MENU_KEY_ENTRY_POINTS)) {
            ArpgArrayStruct eps = menuArpg.getAsArray(MenuSetting.MENU_KEY_ENTRY_POINTS);

            for (int i = 0; i < eps.size(); i++)
                entryPoints.add(eps.get(i).getAsString());
        }

        ObjectArrayList<MenuNodeStruct> nodes = buildNodes(
                filePath + MenuSetting.MENU_PATH_SEPARATOR + id, menuArpg, null,
                DimensionValueStruct.parse(MenuSetting.FONT_DEFAULT_SIZE_PERCENT), true);

        MenuData menuData = new MenuData(
                filePath + MenuSetting.MENU_PATH_SEPARATOR + id,
                lockInput,
                raycastInput,
                hasCanvasArea,
                entryPoints,
                resolveCue(menuArpg, MenuSetting.MENU_KEY_OPEN_CUE),
                resolveCue(menuArpg, MenuSetting.MENU_KEY_CLOSE_CUE),
                resolveCue(menuArpg, MenuSetting.MENU_KEY_CLICK_CUE));
        MenuHandle menuHandle = create(MenuHandle.class);

        menuHandle.constructor(menuData, nodes);

        return menuHandle;
    }

    private int resolveCue(ArpgObjectStruct menuArpg, String key) {
        return ArpgUtility.hasString(menuArpg, key)
                ? soundCueManager.getCueIDFromCueName(menuArpg.get(key).getAsString())
                : EngineSetting.INDEX_NOT_FOUND;
    }

    private boolean scanForCanvasArea(ArpgObjectStruct arpg) {

        if (!arpg.has(MenuSetting.MENU_KEY_ELEMENTS))
            return false;

        ArpgArrayStruct elementsArpg = arpg.getAsArray(MenuSetting.MENU_KEY_ELEMENTS);

        for (int i = 0; i < elementsArpg.size(); i++) {
            ArpgObjectStruct elementArpg = elementsArpg.get(i).getAsObject();

            if (elementArpg.has(MenuSetting.MENU_KEY_TYPE)
                    && elementArpg.get(MenuSetting.MENU_KEY_TYPE).getAsString()
                    .equalsIgnoreCase(MenuSetting.MENU_KEY_CANVAS_AREA))
                return true;

            if (scanForCanvasArea(elementArpg))
                return true;
        }

        return false;
    }

    // Top-Level Masters \\

    private void registerTopLevelMasters(String filePath, ArpgObjectStruct arpg) {

        if (!arpg.has(MenuSetting.MENU_KEY_ELEMENTS))
            return;

        ArpgArrayStruct elementsArpg = arpg.getAsArray(MenuSetting.MENU_KEY_ELEMENTS);

        for (int i = 0; i < elementsArpg.size(); i++) {

            ArpgObjectStruct elementArpg = elementsArpg.get(i).getAsObject();

            if (elementArpg.has(MenuSetting.MENU_KEY_REF) || elementArpg.has(MenuSetting.MENU_KEY_USE))
                continue;

            String id = ArpgUtility.validateString(elementArpg, MenuSetting.MENU_KEY_ID);
            String key = filePath + MenuSetting.MENU_PATH_SEPARATOR + id;

            if (!elementSystem.hasMaster(key))
                elementSystem.registerMaster(key,
                        buildMasterFromArpg(filePath, id, elementArpg, null,
                                DimensionValueStruct.parse(MenuSetting.FONT_DEFAULT_SIZE_PERCENT), true));
        }
    }

    // Nodes \\

    private ObjectArrayList<MenuNodeStruct> buildNodes(
            String scope,
            ArpgObjectStruct parentArpg,
            String inheritedFontName,
            DimensionValueStruct inheritedFontSizeDimensionValueStruct,
            boolean inheritedExplicitFontSize) {

        if (!parentArpg.has(MenuSetting.MENU_KEY_ELEMENTS))
            return new ObjectArrayList<>();

        ArpgArrayStruct childrenArpg = parentArpg.getAsArray(MenuSetting.MENU_KEY_ELEMENTS);
        ObjectArrayList<MenuNodeStruct> nodes = new ObjectArrayList<>(childrenArpg.size());

        for (int i = 0; i < childrenArpg.size(); i++)
            nodes.add(buildNode(scope, childrenArpg.get(i).getAsObject(),
                    inheritedFontName, inheritedFontSizeDimensionValueStruct, inheritedExplicitFontSize));

        return nodes;
    }

    private MenuNodeStruct buildNode(
            String scope,
            ArpgObjectStruct arpg,
            String inheritedFontName,
            DimensionValueStruct inheritedFontSizeDimensionValueStruct,
            boolean inheritedExplicitFontSize) {

        String id = ArpgUtility.validateString(arpg, MenuSetting.MENU_KEY_ID);

        if (arpg.has(MenuSetting.MENU_KEY_REF))
            return buildRefNode(scope, id, arpg);

        if (arpg.has(MenuSetting.MENU_KEY_USE))
            return buildUseNode(scope, id, arpg, inheritedFontName, inheritedFontSizeDimensionValueStruct,
                    inheritedExplicitFontSize);

        return buildInlineNode(scope, id, arpg, inheritedFontName, inheritedFontSizeDimensionValueStruct,
                inheritedExplicitFontSize);
    }

    private MenuNodeStruct buildInlineNode(
            String scope,
            String id,
            ArpgObjectStruct arpg,
            String inheritedFontName,
            DimensionValueStruct inheritedFontSizeDimensionValueStruct,
            boolean inheritedExplicitFontSize) {

        String key = scope + MenuSetting.MENU_PATH_SEPARATOR + id;
        ElementHandle masterElementHandle = elementSystem.getMaster(key);

        if (masterElementHandle == null) {
            masterElementHandle = buildMasterFromArpg(scope, id, arpg, inheritedFontName,
                    inheritedFontSizeDimensionValueStruct, inheritedExplicitFontSize);
            elementSystem.registerMaster(key, masterElementHandle);
        }

        return new MenuNodeStruct(masterElementHandle, masterElementHandle.getChildren());
    }

    private MenuNodeStruct buildUseNode(
            String scope,
            String id,
            ArpgObjectStruct arpg,
            String inheritedFontName,
            DimensionValueStruct inheritedFontSizeDimensionValueStruct,
            boolean inheritedExplicitFontSize) {

        String usePath = arpg.get(MenuSetting.MENU_KEY_USE).getAsString();
        ElementHandle templateElementHandle = resolveTemplate(usePath, id);

        boolean explicitFontSize =
                arpg.has(MenuSetting.MENU_KEY_FONT_SIZE) || templateElementHandle.hasExplicitFontSize();
        String resolvedFontName =
                ArpgUtility.getString(arpg, MenuSetting.MENU_KEY_FONT, templateElementHandle.getFontName());
        DimensionValueStruct resolvedFontSizeDimensionValueStruct = arpg.has(MenuSetting.MENU_KEY_FONT_SIZE)
                ? DimensionValueStruct.parse(arpg.get(MenuSetting.MENU_KEY_FONT_SIZE).getAsString())
                : templateElementHandle.getFontSize();

        ObjectArrayList<MenuNodeStruct> arpgChildren = buildNodes(
                scope + MenuSetting.MENU_PATH_SEPARATOR + id, arpg, resolvedFontName,
                resolvedFontSizeDimensionValueStruct, explicitFontSize);
        ObjectArrayList<MenuNodeStruct> children = !arpgChildren.isEmpty()
                ? arpgChildren
                : templateElementHandle.getChildren();

        LayoutStruct partialOverrideLayoutStruct = MenuFileParserUtility.parseLayoutOverride(arpg);
        LayoutStruct layoutOverrideLayoutStruct = partialOverrideLayoutStruct != null
                ? LayoutStruct.merge(templateElementHandle.getLayout(), partialOverrideLayoutStruct)
                : null;

        String spritePath = ArpgUtility.getString(arpg, MenuSetting.MENU_KEY_SPRITE, null);
        String spriteNameOverride = spritePath != null ? resolveSpriteName(id, spritePath) : null;
        String textOverride = ArpgUtility.getString(arpg, MenuSetting.MENU_KEY_TEXT, null);
        MenuColorStruct colorOverrideMenuColorStruct = MenuFileParserUtility.parseColor(arpg);
        String[] onClick = MenuFileParserUtility.parseOnClick(arpg);
        String[] onDrag = MenuFileParserUtility.parseOnDrag(arpg);

        boolean hasOverride = layoutOverrideLayoutStruct != null || spriteNameOverride != null
                || textOverride != null || colorOverrideMenuColorStruct != null
                || onClick != null || onDrag != null;

        if (!hasOverride)
            return new MenuNodeStruct(templateElementHandle, children);

        return new MenuNodeStruct(
                templateElementHandle,
                spriteNameOverride,
                textOverride,
                colorOverrideMenuColorStruct,
                onClick != null ? onClick[MenuSetting.MENU_CALLBACK_CLASS] : null,
                onClick != null ? onClick[MenuSetting.MENU_CALLBACK_METHOD] : null,
                onClick != null ? onClick[MenuSetting.MENU_CALLBACK_ARGUMENT] : null,
                onDrag != null ? onDrag[MenuSetting.MENU_CALLBACK_CLASS] : null,
                onDrag != null ? onDrag[MenuSetting.MENU_CALLBACK_METHOD] : null,
                onDrag != null ? onDrag[MenuSetting.MENU_CALLBACK_ARGUMENT] : null,
                layoutOverrideLayoutStruct,
                children);
    }

    private MenuNodeStruct buildRefNode(String scope, String id, ArpgObjectStruct arpg) {

        String refKey = arpg.get(MenuSetting.MENU_KEY_REF).getAsString();
        LayoutStruct partialOverrideLayoutStruct = MenuFileParserUtility.parseLayoutOverride(arpg);
        ElementHandle resolvedElementHandle = resolveRefKey(refKey);

        if (resolvedElementHandle != null) {

            LayoutStruct layoutOverrideLayoutStruct = partialOverrideLayoutStruct != null
                    ? LayoutStruct.merge(resolvedElementHandle.getLayout(), partialOverrideLayoutStruct)
                    : null;

            ObjectArrayList<MenuNodeStruct> children = resolvedElementHandle.getChildren();

            return layoutOverrideLayoutStruct != null
                    ? new MenuNodeStruct(resolvedElementHandle, null, null, null, null, null, null,
                            null, null, null, layoutOverrideLayoutStruct, children)
                    : new MenuNodeStruct(resolvedElementHandle, children);
        }

        ObjectArrayList<MenuNodeStruct> children = new ObjectArrayList<>();
        MenuNodeStruct placeholderMenuNodeStruct = partialOverrideLayoutStruct != null
                ? new MenuNodeStruct(null, null, null, null, null, null, null,
                        null, null, null, partialOverrideLayoutStruct, children)
                : new MenuNodeStruct(null, children);

        deferredRefs.add(() -> {
            ElementHandle targetElementHandle = resolveRefKey(refKey);

            if (targetElementHandle == null)
                throwException("Unresolved ref: '" + refKey + "' (id: '" + id + "')");

            if (partialOverrideLayoutStruct != null)
                placeholderMenuNodeStruct.setLayoutOverride(
                        LayoutStruct.merge(targetElementHandle.getLayout(), partialOverrideLayoutStruct));

            placeholderMenuNodeStruct.setMaster(targetElementHandle);
            children.addAll(targetElementHandle.getChildren());
        });

        return placeholderMenuNodeStruct;
    }

    // Masters \\

    private ElementHandle buildMasterFromArpg(
            String scope,
            String id,
            ArpgObjectStruct arpg,
            String inheritedFontName,
            DimensionValueStruct inheritedFontSizeDimensionValueStruct,
            boolean inheritedExplicitFontSize) {

        ElementType type = MenuFileParserUtility.parseElementType(
                ArpgUtility.validateString(arpg, MenuSetting.MENU_KEY_TYPE), id);
        String spritePath = ArpgUtility.getString(arpg, MenuSetting.MENU_KEY_SPRITE, null);
        String text = ArpgUtility.getString(arpg, MenuSetting.MENU_KEY_TEXT, null);
        String fontName = ArpgUtility.getString(arpg, MenuSetting.MENU_KEY_FONT, inheritedFontName);
        String materialName = ArpgUtility.getString(arpg, MenuSetting.MENU_KEY_MATERIAL, null);
        boolean explicitFontSize = arpg.has(MenuSetting.MENU_KEY_FONT_SIZE) || inheritedExplicitFontSize;
        DimensionValueStruct fontSizeDimensionValueStruct = arpg.has(MenuSetting.MENU_KEY_FONT_SIZE)
                ? DimensionValueStruct.parse(arpg.get(MenuSetting.MENU_KEY_FONT_SIZE).getAsString())
                : inheritedFontSizeDimensionValueStruct;
        MenuColorStruct menuColorStruct = MenuFileParserUtility.parseColor(arpg);
        MenuColorStruct hoverMenuColorStruct = MenuFileParserUtility.parseHoverColor(arpg);
        MenuColorStruct parentHoverMenuColorStruct = MenuFileParserUtility.parseParentHoverColor(arpg);
        LayoutStruct parsedLayoutStruct = MenuFileParserUtility.parseLayout(arpg);
        boolean mask = ArpgUtility.getBoolean(arpg, MenuSetting.MENU_KEY_MASK, false);
        StackDirection stackDirection = arpg.has(MenuSetting.MENU_KEY_STACK)
                ? StackDirection.fromString(arpg.get(MenuSetting.MENU_KEY_STACK).getAsString())
                : StackDirection.NONE;
        DimensionValueStruct spacingDimensionValueStruct = arpg.has(MenuSetting.MENU_KEY_SPACING)
                ? DimensionValueStruct.parse(arpg.get(MenuSetting.MENU_KEY_SPACING).getAsString())
                : null;
        TextAlign textAlign = arpg.has(MenuSetting.MENU_KEY_ALIGN)
                ? TextAlign.fromString(arpg.get(MenuSetting.MENU_KEY_ALIGN).getAsString())
                : TextAlign.CENTER;
        int lineCount = ArpgUtility.getInt(arpg, MenuSetting.MENU_KEY_LINES, 1);
        boolean startExpanded = ArpgUtility.getBoolean(arpg, MenuSetting.MENU_KEY_START_EXPANDED, false);
        ElementAnimationStruct elementAnimationStruct = MenuFileParserUtility.parseAnimation(arpg);
        String spriteName = resolveSpriteName(id, spritePath);

        String[] onClick = MenuFileParserUtility.parseOnClick(arpg);
        String[] onDrag = MenuFileParserUtility.parseOnDrag(arpg);

        ObjectArrayList<MenuNodeStruct> defaultChildren = buildNodes(
                scope + MenuSetting.MENU_PATH_SEPARATOR + id, arpg, fontName, fontSizeDimensionValueStruct,
                explicitFontSize);
        LayoutStruct layoutStruct = resolveFit(id, parsedLayoutStruct, defaultChildren);

        ElementData elementData = new ElementData(
                id, type, spriteName, text, fontName, materialName, fontSizeDimensionValueStruct, explicitFontSize,
                menuColorStruct, hoverMenuColorStruct, parentHoverMenuColorStruct, layoutStruct, mask, stackDirection,
                spacingDimensionValueStruct, textAlign, lineCount, startExpanded,
                elementAnimationStruct,
                onClick != null ? onClick[MenuSetting.MENU_CALLBACK_CLASS] : null,
                onClick != null ? onClick[MenuSetting.MENU_CALLBACK_METHOD] : null,
                onClick != null ? onClick[MenuSetting.MENU_CALLBACK_ARGUMENT] : null,
                onDrag != null ? onDrag[MenuSetting.MENU_CALLBACK_CLASS] : null,
                onDrag != null ? onDrag[MenuSetting.MENU_CALLBACK_METHOD] : null,
                onDrag != null ? onDrag[MenuSetting.MENU_CALLBACK_ARGUMENT] : null);

        ElementStateStruct hoverEnterElementStateStruct = parseStateBlock(
                scope, id, arpg, MenuSetting.MENU_KEY_ON_HOVER_ENTER, fontName, fontSizeDimensionValueStruct,
                explicitFontSize);
        ElementStateStruct hoverElementStateStruct = parseStateBlock(
                scope, id, arpg, MenuSetting.MENU_KEY_ON_HOVER, fontName, fontSizeDimensionValueStruct,
                explicitFontSize);
        ElementStateStruct hoverExitElementStateStruct = parseStateBlock(
                scope, id, arpg, MenuSetting.MENU_KEY_ON_HOVER_EXIT, fontName, fontSizeDimensionValueStruct,
                explicitFontSize);
        ElementStateStruct clickElementStateStruct = parseStateBlock(
                scope, id, arpg, MenuSetting.MENU_KEY_CLICK_STATE, fontName, fontSizeDimensionValueStruct,
                explicitFontSize);

        ElementHandle masterElementHandle = create(ElementHandle.class);

        masterElementHandle
                .constructor(elementData, defaultChildren, hoverEnterElementStateStruct, hoverElementStateStruct,
                hoverExitElementStateStruct, clickElementStateStruct);

        return masterElementHandle;
    }

    // Fit \\

    private LayoutStruct resolveFit(String id, LayoutStruct layoutStruct, ObjectArrayList<MenuNodeStruct> children) {

        if (!layoutStruct.getSize().getY().isFit())
            return layoutStruct;

        float height = resolveFitHeight(children);

        if (height <= 0f)
            throwException("Menu element '" + id + "' fits its height to its rows, but holds no row of fixed height.");

        return layoutStruct.withHeight(DimensionValueStruct.ofAbsolute(height));
    }

    private float resolveFitHeight(ObjectArrayList<MenuNodeStruct> children) {

        float height = 0f;

        for (int i = 0; i < children.size(); i++)
            height = Math.max(height, resolveRequiredHeight(children.get(i)));

        return height;
    }

    private float resolveRequiredHeight(MenuNodeStruct menuNodeStruct) {

        LayoutStruct layoutStruct = menuNodeStruct.getLayoutOverride() != null
                ? menuNodeStruct.getLayoutOverride()
                : menuNodeStruct.getMaster().getLayout();
        DimensionValueStruct heightDimensionValueStruct = layoutStruct.getSize().getY();

        if (!heightDimensionValueStruct.isPercentage())
            return heightDimensionValueStruct.getRawValue() + heightDimensionValueStruct.getOffset();

        float content = resolveContentHeight(menuNodeStruct);

        if (content <= 0f || heightDimensionValueStruct.getRawValue() <= 0f)
            return 0f;

        return (content - heightDimensionValueStruct.getOffset()) * EngineSetting.PERCENT_MAX
                / heightDimensionValueStruct.getRawValue();
    }

    private float resolveContentHeight(MenuNodeStruct menuNodeStruct) {

        ElementHandle masterElementHandle = menuNodeStruct.getMaster();
        ObjectArrayList<MenuNodeStruct> children = menuNodeStruct.getChildren();

        if (masterElementHandle.getStackDirection() != StackDirection.VERTICAL)
            return resolveFitHeight(children);

        float spacing = masterElementHandle.getSpacing() != null ? masterElementHandle.getSpacing().resolve(0f) : 0f;
        float height = Math.max(0, children.size() - 1) * spacing;

        for (int i = 0; i < children.size(); i++)
            height += resolveRequiredHeight(children.get(i));

        return height;
    }

    // State Blocks \\

    private ElementStateStruct parseStateBlock(
            String scope,
            String id,
            ArpgObjectStruct arpg,
            String stateKey,
            String inheritedFontName,
            DimensionValueStruct inheritedFontSizeDimensionValueStruct,
            boolean inheritedExplicitFontSize) {

        if (!arpg.has(stateKey))
            return null;

        ArpgObjectStruct stateArpg = arpg.getAsObject(stateKey);

        ElementHandle baseMasterElementHandle = null;

        if (stateArpg.has(MenuSetting.MENU_KEY_USE)) {
            String usePath = stateArpg.get(MenuSetting.MENU_KEY_USE).getAsString();

            baseMasterElementHandle = resolveTemplate(usePath, id);
        }

        boolean explicitFontSize = stateArpg.has(MenuSetting.MENU_KEY_FONT_SIZE)
                || (baseMasterElementHandle != null
                        ? baseMasterElementHandle.hasExplicitFontSize()
                        : inheritedExplicitFontSize);
        String fontName = ArpgUtility.getString(stateArpg, MenuSetting.MENU_KEY_FONT,
                baseMasterElementHandle != null ? baseMasterElementHandle.getFontName() : inheritedFontName);
        DimensionValueStruct fontSizeDimensionValueStruct = stateArpg.has(MenuSetting.MENU_KEY_FONT_SIZE)
                ? DimensionValueStruct.parse(stateArpg.get(MenuSetting.MENU_KEY_FONT_SIZE).getAsString())
                : (baseMasterElementHandle != null ? baseMasterElementHandle.getFontSize()
                        : inheritedFontSizeDimensionValueStruct);

        ObjectArrayList<MenuNodeStruct> arpgChildren = buildNodes(
                scope + MenuSetting.MENU_PATH_SEPARATOR + id + MenuSetting.MENU_PATH_SEPARATOR + stateKey, stateArpg,
                fontName, fontSizeDimensionValueStruct, explicitFontSize);
        ObjectArrayList<MenuNodeStruct> children = !arpgChildren.isEmpty()
                ? arpgChildren
                : baseMasterElementHandle != null ? baseMasterElementHandle.getChildren() : new ObjectArrayList<>();

        LayoutStruct partialLayoutStruct = MenuFileParserUtility.parseLayoutOverride(stateArpg);
        LayoutStruct layoutOverrideLayoutStruct = null;

        if (partialLayoutStruct != null)
            layoutOverrideLayoutStruct = baseMasterElementHandle != null
                    ? LayoutStruct.merge(baseMasterElementHandle.getLayout(), partialLayoutStruct)
                    : partialLayoutStruct;

        String spritePath = ArpgUtility.getString(stateArpg, MenuSetting.MENU_KEY_SPRITE, null);
        String spriteOverride = spritePath != null ? resolveSpriteName(id, spritePath) : null;
        String textOverride = ArpgUtility.getString(stateArpg, MenuSetting.MENU_KEY_TEXT, null);
        MenuColorStruct colorOverrideMenuColorStruct = MenuFileParserUtility.parseColor(stateArpg);

        String[] callback = MenuFileParserUtility.parseOnClick(stateArpg);
        String actionClass = callback != null ? callback[MenuSetting.MENU_CALLBACK_CLASS] : null;
        String actionMethod = callback != null ? callback[MenuSetting.MENU_CALLBACK_METHOD] : null;
        String actionArg = callback != null ? callback[MenuSetting.MENU_CALLBACK_ARGUMENT] : null;

        return new ElementStateStruct(
                baseMasterElementHandle,
                spriteOverride,
                textOverride,
                colorOverrideMenuColorStruct,
                layoutOverrideLayoutStruct,
                actionClass,
                actionMethod,
                actionArg,
                children);
    }

    // Ref Keys \\

    private ElementHandle resolveRefKey(String refKey) {

        ElementHandle resolvedElementHandle = elementSystem.getMaster(refKey);

        if (resolvedElementHandle != null)
            return resolvedElementHandle;

        String suffix = MenuSetting.MENU_PATH_SEPARATOR + refKey;

        for (String key : elementSystem.getMasterKeys())
            if (key.endsWith(suffix))
                return elementSystem.getMaster(key);

        return null;
    }

    // Templates \\

    private ElementHandle resolveTemplate(String usePath, String localId) {

        String candidateKey = usePath + MenuSetting.MENU_PATH_SEPARATOR + localId;

        if (elementSystem.hasMaster(candidateKey))
            return elementSystem.getMaster(candidateKey);

        File fileByPath = tryResolveFile(usePath);

        if (fileByPath != null) {
            processFile(fileByPath, usePath);

            ElementHandle masterElementHandle = elementSystem.getMaster(candidateKey);

            if (masterElementHandle == null)
                throwException("Element '" + localId + "' not found in file '" + usePath + "'");

            return masterElementHandle;
        }

        if (elementSystem.hasMaster(usePath))
            return elementSystem.getMaster(usePath);

        int lastSlash = usePath.lastIndexOf('/');

        if (lastSlash < 0)
            throwException("Cannot resolve use path '" + usePath
                    + "' — no file found and path has no slash.");

        String filePath = usePath.substring(0, lastSlash);

        processFile(resolveFile(filePath), filePath);

        ElementHandle masterElementHandle = elementSystem.getMaster(usePath);

        if (masterElementHandle == null)
            throwException("Element '" + usePath + "' not found after loading '" + filePath + "'");

        return masterElementHandle;
    }

    private File tryResolveFile(String filePath) {

        for (String ext : EngineSetting.ARPG_FILE_EXTENSIONS) {
            File f =
                    new File(root,
                    filePath
                    + (ext.startsWith(EngineSetting.EXTENSION_SEPARATOR) ? "" : EngineSetting.EXTENSION_SEPARATOR)
                    + ext);

            if (f.exists())
                return f;
        }

        return null;
    }

    private File resolveFile(String filePath) {

        File f = tryResolveFile(filePath);

        if (f == null)
            throwException("File not found: '" + filePath
                    + "' (root: " + root.getAbsolutePath() + ")");

        return f;
    }

    // Sprites \\

    private String resolveSpriteName(String elementId, String spritePath) {

        if (spritePath == null)
            return null;

        if (!spriteManager.hasSprite(spritePath))
            throwException("Sprite not found for element '" + elementId
                    + "': '" + spritePath + "'");

        return spritePath;
    }
}
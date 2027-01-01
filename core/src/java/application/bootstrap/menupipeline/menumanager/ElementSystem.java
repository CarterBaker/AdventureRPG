package application.bootstrap.menupipeline.menumanager;

import java.util.function.Supplier;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementData;
import application.bootstrap.menupipeline.element.ElementHandle;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.ElementStateStruct;
import application.bootstrap.menupipeline.element.ElementType;
import application.bootstrap.menupipeline.font.FontInstance;
import application.bootstrap.menupipeline.fontmanager.FontManager;
import application.bootstrap.menupipeline.fontmanager.FontRenderSystem;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menu.MenuNodeStruct;
import application.bootstrap.shaderpipeline.sprite.SpriteInstance;
import application.bootstrap.shaderpipeline.spritemanager.SpriteManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

public class ElementSystem extends SystemPackage {

    /*
     * Owns the master element registry and builds runtime element instances, cloning sprite instances for each state
     * and building state children and overlay roots. Master IDs are assigned in registration order. Colors are resolved
     * later, each frame, by MenuRenderSystem. releaseInstances() is the one teardown: it gives back every sprite and
     * font an instance cloned, its children and state children included.
     */

    // Internal
    private SpriteManager spriteManager;
    private FontManager fontManager;
    private FontRenderSystem fontRenderSystem;

    // Palette
    private Object2IntOpenHashMap<String> masterKey2MasterID;
    private ObjectArrayList<ElementHandle> masterID2MasterHandle;
    private ObjectOpenHashSet<String> loadingFiles;

    // Internal \\

    @Override
    protected void create() {

        this.masterKey2MasterID = RegistryUtility.createNameIndex();
        this.masterID2MasterHandle = RegistryUtility.createPalette();
        this.loadingFiles = new ObjectOpenHashSet<>();
    }

    @Override
    protected void get() {

        this.spriteManager = get(SpriteManager.class);
        this.fontManager = get(FontManager.class);
        this.fontRenderSystem = get(FontRenderSystem.class);
    }

    // Master Registry \\

    public boolean hasMaster(String key) {
        return getMaster(key) != null;
    }

    public ElementHandle getMaster(String key) {
        return RegistryUtility.getHandle(masterKey2MasterID, masterID2MasterHandle, key);
    }

    public void registerMaster(String key, ElementHandle elementHandle) {
        RegistryUtility.registerHandle(
                masterKey2MasterID, masterID2MasterHandle, key, elementHandle, EngineSetting.REGISTRY_INT_ID_COUNT);
    }

    public Iterable<String> getMasterKeys() {
        return masterKey2MasterID.keySet();
    }

    public boolean isFileLoading(String filePath) {
        return loadingFiles.contains(filePath);
    }

    public void beginFileLoad(String filePath) {
        loadingFiles.add(filePath);
    }

    public void endFileLoad(String filePath) {
        loadingFiles.remove(filePath);
    }

    // Runtime Instantiation \\

    public ObjectArrayList<ElementInstance> createInstances(
            ObjectArrayList<MenuNodeStruct> nodes,
            Supplier<MenuInstance> parentRef) {

        ObjectArrayList<ElementInstance> result = new ObjectArrayList<>(nodes.size());

        for (int i = 0; i < nodes.size(); i++)
            result.add(createInstance(nodes.get(i), parentRef));

        return result;
    }

    private ElementInstance createInstance(MenuNodeStruct menuNodeStruct, Supplier<MenuInstance> parentRef) {

        ElementHandle masterElementHandle = menuNodeStruct.getMaster();
        ElementData elementData = masterElementHandle.getElementData();

        // Default sprite
        String sourceName = menuNodeStruct.getSpriteNameOverride() != null
                ? menuNodeStruct.getSpriteNameOverride()
                : elementData.getSpriteName();
        SpriteInstance spriteInstance = sourceName != null
                ? spriteManager.cloneSprite(sourceName, elementData.hasFont() ? null : elementData.getMaterialName())
                : null;

        // State sprites
        ElementStateStruct hoverEnterElementStateStruct = masterElementHandle.getHoverEnterState();
        ElementStateStruct hoverElementStateStruct = masterElementHandle.getHoverState();
        ElementStateStruct hoverExitElementStateStruct = masterElementHandle.getHoverExitState();
        ElementStateStruct clickElementStateStruct = masterElementHandle.getClickState();

        SpriteInstance hoverEnterSpriteInstance =
                hoverEnterElementStateStruct != null && hoverEnterElementStateStruct.hasSpriteOverride()
                ? spriteManager.cloneSprite(hoverEnterElementStateStruct.getSpriteOverride())
                : null;
        SpriteInstance hoverSpriteInstance =
                hoverElementStateStruct != null && hoverElementStateStruct.hasSpriteOverride()
                ? spriteManager.cloneSprite(hoverElementStateStruct.getSpriteOverride())
                : null;
        SpriteInstance hoverExitSpriteInstance =
                hoverExitElementStateStruct != null && hoverExitElementStateStruct.hasSpriteOverride()
                ? spriteManager.cloneSprite(hoverExitElementStateStruct.getSpriteOverride())
                : null;
        SpriteInstance clickSpriteInstance =
                clickElementStateStruct != null && clickElementStateStruct.hasSpriteOverride()
                ? spriteManager.cloneSprite(clickElementStateStruct.getSpriteOverride())
                : null;

        // Font
        FontInstance fontInstance = buildFontInstance(elementData, menuNodeStruct);

        // Default children
        ObjectArrayList<MenuNodeStruct> childNodes = menuNodeStruct.getChildren();
        ObjectArrayList<ElementInstance> childInstances = new ObjectArrayList<>(childNodes.size());

        for (int i = 0; i < childNodes.size(); i++)
            childInstances.add(createInstance(childNodes.get(i), parentRef));

        // State children
        ObjectArrayList<ElementInstance> hoverEnterChildren =
                buildStateChildren(hoverEnterElementStateStruct, parentRef);
        ObjectArrayList<ElementInstance> hoverChildren = buildStateChildren(hoverElementStateStruct, parentRef);
        ObjectArrayList<ElementInstance> hoverExitChildren = buildStateChildren(hoverExitElementStateStruct, parentRef);
        ObjectArrayList<ElementInstance> clickChildren = buildStateChildren(clickElementStateStruct, parentRef);

        ElementInstance elementInstance = create(ElementInstance.class);

        elementInstance.constructor(
                masterElementHandle,
                spriteInstance,
                hoverEnterSpriteInstance,
                hoverSpriteInstance,
                hoverExitSpriteInstance,
                clickSpriteInstance,
                fontInstance,
                menuNodeStruct.getTextOverride(),
                menuNodeStruct.getColorOverride(),
                menuNodeStruct.getActionClassOverride(),
                menuNodeStruct.getActionMethodOverride(),
                menuNodeStruct.getActionArgOverride(),
                menuNodeStruct.getOnDragClassOverride(),
                menuNodeStruct.getOnDragMethodOverride(),
                menuNodeStruct.getOnDragArgOverride(),
                menuNodeStruct.getLayoutOverride(),
                childInstances,
                hoverEnterChildren,
                hoverChildren,
                hoverExitChildren,
                clickChildren);

        if (hoverEnterElementStateStruct != null && hoverEnterElementStateStruct.hasMaster())
            elementInstance.setHoverEnterStateRoot(
                    buildStateRoot(hoverEnterElementStateStruct.getMaster(), hoverEnterChildren));

        if (hoverElementStateStruct != null && hoverElementStateStruct.hasMaster())
            elementInstance.setHoverStateRoot(
                    buildStateRoot(hoverElementStateStruct.getMaster(), hoverChildren));

        if (hoverExitElementStateStruct != null && hoverExitElementStateStruct.hasMaster())
            elementInstance.setHoverExitStateRoot(
                    buildStateRoot(hoverExitElementStateStruct.getMaster(), hoverExitChildren));

        return elementInstance;
    }

    private ObjectArrayList<ElementInstance> buildStateChildren(
            ElementStateStruct elementStateStruct,
            Supplier<MenuInstance> parentRef) {

        ObjectArrayList<ElementInstance> result = new ObjectArrayList<>();

        if (elementStateStruct != null && elementStateStruct.hasChildren()) {
            ObjectArrayList<MenuNodeStruct> nodes = elementStateStruct.getChildren();

            for (int i = 0; i < nodes.size(); i++)
                result.add(createInstance(nodes.get(i), parentRef));
        }

        return result;
    }

    private ElementInstance buildStateRoot(
            ElementHandle masterElementHandle,
            ObjectArrayList<ElementInstance> stateChildren) {

        ElementData elementData = masterElementHandle.getElementData();

        SpriteInstance spriteInstance = elementData.hasSprite()
                ? spriteManager.cloneSprite(elementData.getSpriteName())
                : null;

        FontInstance fontInstance = buildFontInstanceFromData(elementData);

        ElementInstance rootElementInstance = create(ElementInstance.class);

        rootElementInstance.constructor(
                masterElementHandle,
                spriteInstance,
                null, null, null, null,
                fontInstance,
                null,
                null,
                null, null, null,
                null, null, null,
                null,
                stateChildren,
                new ObjectArrayList<>(),
                new ObjectArrayList<>(),
                new ObjectArrayList<>(),
                new ObjectArrayList<>());

        return rootElementInstance;
    }

    private FontInstance buildFontInstance(ElementData elementData, MenuNodeStruct menuNodeStruct) {

        String resolvedFontName = elementData.hasFont() ? elementData.getFontName()
                : elementData.getType() == ElementType.LABEL ? MenuSetting.FONT_DEFAULT_NAME : null;

        if (resolvedFontName == null)
            return null;

        String materialName = elementData.hasMaterial()
                ? elementData.getMaterialName()
                : MenuSetting.FONT_DEFAULT_MATERIAL;

        FontInstance fontInstance = fontManager.cloneFont(resolvedFontName, materialName);

        String text =
                menuNodeStruct.getTextOverride() != null ? menuNodeStruct.getTextOverride() : elementData.getText();

        if (text != null)
            fontInstance.setText(text);

        return fontInstance;
    }

    private FontInstance buildFontInstanceFromData(ElementData elementData) {

        String resolvedFontName = elementData.hasFont() ? elementData.getFontName()
                : elementData.getType() == ElementType.LABEL ? MenuSetting.FONT_DEFAULT_NAME : null;

        if (resolvedFontName == null)
            return null;

        String materialName = elementData.hasMaterial()
                ? elementData.getMaterialName()
                : MenuSetting.FONT_DEFAULT_MATERIAL;

        FontInstance fontInstance = fontManager.cloneFont(resolvedFontName, materialName);

        if (elementData.getText() != null)
            fontInstance.setText(elementData.getText());

        return fontInstance;
    }

    public ElementInstance createDetachedInstance(MenuNodeStruct menuNodeStruct) {
        return createInstance(menuNodeStruct, () -> null);
    }

    // Release \\

    public void releaseInstances(ObjectArrayList<ElementInstance> instances) {
        for (int i = 0; i < instances.size(); i++)
            releaseInstance(instances.get(i));
    }

    public void releaseInstance(ElementInstance elementInstance) {

        releaseOwned(elementInstance);

        if (elementInstance.hasChildren())
            releaseInstances(elementInstance.getChildren());

        if (elementInstance.hasHoverEnterStateChildren())
            releaseInstances(elementInstance.getHoverEnterStateChildren());

        if (elementInstance.hasHoverStateChildren())
            releaseInstances(elementInstance.getHoverStateChildren());

        if (elementInstance.hasHoverExitStateChildren())
            releaseInstances(elementInstance.getHoverExitStateChildren());

        if (elementInstance.hasClickStateChildren())
            releaseInstances(elementInstance.getClickStateChildren());

        if (elementInstance.hasHoverEnterStateRoot())
            releaseOwned(elementInstance.getHoverEnterStateRoot());

        if (elementInstance.hasHoverStateRoot())
            releaseOwned(elementInstance.getHoverStateRoot());

        if (elementInstance.hasHoverExitStateRoot())
            releaseOwned(elementInstance.getHoverExitStateRoot());
    }

    private void releaseOwned(ElementInstance elementInstance) {

        releaseSprite(elementInstance.getSpriteInstance());
        releaseSprite(elementInstance.getHoverEnterSpriteInstance());
        releaseSprite(elementInstance.getHoverSpriteInstance());
        releaseSprite(elementInstance.getHoverExitSpriteInstance());
        releaseSprite(elementInstance.getClickSpriteInstance());

        if (elementInstance.hasFont())
            fontRenderSystem.release(elementInstance.getFontInstance());
    }

    private void releaseSprite(SpriteInstance spriteInstance) {
        if (spriteInstance != null)
            spriteManager.releaseSprite(spriteInstance);
    }
}
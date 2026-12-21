package application.bootstrap.menupipeline.menueventsmanager.menus;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LoadMenuBranch extends BranchPackage {

    /*
     * Handles the load menu opened from the main menu. Opening hides the menu
     * it was opened from and lists every saved character, most recently
     * played first, or a notice when there are none; Back closes it and shows
     * that menu again. Choosing a character loads it into the window's player
     * through SaveManager and closes both menus, the main menu through
     * MainMenuBranch, so play begins — a character that fails to load leaves
     * the menu open. The hidden menu is tracked per window so every window's
     * load menu returns to its own.
     */

    // Internal
    private MenuManager menuManager;
    private SaveManager saveManager;
    private MainMenuBranch mainMenuBranch;

    // Per-window
    private Int2ObjectOpenHashMap<MenuInstance> windowID2ParentMenu;

    // Internal \\

    @Override
    protected void create() {
        this.windowID2ParentMenu = new Int2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.saveManager = get(SaveManager.class);
        this.mainMenuBranch = get(MainMenuBranch.class);
    }

    // Open / Close \\

    public void openMenu(MenuInstance parentMenuInstance, WindowInstance windowInstance) {

        int windowID = windowInstance.getWindowID();

        if (windowID2ParentMenu.containsKey(windowID))
            return;

        parentMenuInstance.hide();
        windowID2ParentMenu.put(windowID, parentMenuInstance);

        populateCharacterList(menuManager.openMenu(MenuSetting.MENU_LOAD, windowInstance));
    }

    public void closeMenu(MenuInstance loadMenuInstance, WindowInstance windowInstance) {

        menuManager.closeMenu(loadMenuInstance);
        windowID2ParentMenu.remove(windowInstance.getWindowID()).show();
    }

    // Load Game \\

    public void loadCharacter(String characterName, MenuInstance loadMenuInstance, WindowInstance windowInstance) {

        if (!saveManager.loadCharacter(windowInstance, characterName))
            return;

        menuManager.closeMenu(loadMenuInstance);
        mainMenuBranch.closeMenu(windowID2ParentMenu.remove(windowInstance.getWindowID()));
    }

    // Character List \\

    private void populateCharacterList(MenuInstance loadMenuInstance) {

        ObjectArrayList<String> characterNames = saveManager.getCharacterNames();

        if (characterNames.isEmpty()) {
            menuManager.inject(
                    loadMenuInstance, MenuSetting.ENTRY_CHARACTER_LIST, MenuSetting.MENU_LOAD_EMPTY_NOTICE);
            return;
        }

        for (int i = 0; i < characterNames.size(); i++)
            injectCharacterSlot(loadMenuInstance, characterNames.get(i));
    }

    private void injectCharacterSlot(MenuInstance loadMenuInstance, String characterName) {
        menuManager.inject(
                loadMenuInstance, MenuSetting.ENTRY_CHARACTER_LIST, MenuSetting.MENU_LOAD_CHARACTER_SLOT,
                slot -> {
                    slot.setActionArgOverride(characterName);

                    ElementInstance labelElementInstance =
                            slot.findChildById(MenuSetting.ELEMENT_CHARACTER_SLOT_LABEL);

                    if (labelElementInstance != null)
                        labelElementInstance.setFontText(characterName);
                });
    }
}
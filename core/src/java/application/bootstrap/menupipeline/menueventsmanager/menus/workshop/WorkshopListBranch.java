package application.bootstrap.menupipeline.menueventsmanager.menus.workshop;

import application.bootstrap.craftingpipeline.recipe.RecipeHandle;
import application.bootstrap.craftingpipeline.recipe.RecipeMaterialStruct;
import application.bootstrap.craftingpipeline.recipemanager.RecipeManager;
import application.bootstrap.craftingpipeline.workshopmanager.WorkshopManager;
import application.bootstrap.craftingpipeline.worktype.WorkTypeHandle;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorkshopListBranch extends BranchPackage {

    /*
     * The list in the crafting panel. To make things it lists every recipe the station has a hand in, those that can
     * be made right now on top with how many times over, then those something is missing for and what, then those not
     * learned yet and what teaches them. To mend or take apart it lists the player's own things at hand. It is
     * written anew only when what it says has changed.
     */

    // Internal
    private MenuManager menuManager;
    private WorkshopManager workshopManager;
    private RecipeManager recipeManager;
    private ProgressionManager progressionManager;

    // Values
    private MenuColorStruct chosenMenuColorStruct;
    private MenuColorStruct lackingMenuColorStruct;

    // Scratch
    private IntArrayList readyRecipeIDs;
    private IntArrayList readyCounts;
    private IntArrayList lackingRecipeIDs;
    private IntArrayList lockedRecipeIDs;

    // Internal \\

    @Override
    protected void create() {

        // Values
        this.chosenMenuColorStruct = new MenuColorStruct(MenuSetting.WORKSHOP_CHOSEN_COLOR);
        this.lackingMenuColorStruct = new MenuColorStruct(MenuSetting.WORKSHOP_LACKING_ROW_COLOR);

        // Scratch
        this.readyRecipeIDs = new IntArrayList();
        this.readyCounts = new IntArrayList();
        this.lackingRecipeIDs = new IntArrayList();
        this.lockedRecipeIDs = new IntArrayList();
    }

    @Override
    protected void get() {

        // Internal
        this.menuManager = get(MenuManager.class);
        this.workshopManager = get(WorkshopManager.class);
        this.recipeManager = get(RecipeManager.class);
        this.progressionManager = get(ProgressionManager.class);
    }

    // Refresh \\

    void refresh(WorkshopSessionInstance workshopSessionInstance) {

        long signature = workshopSessionInstance.getTab() == WorkshopTab.MAKE
                ? sortRecipes(workshopSessionInstance)
                : collectTendable(workshopSessionInstance);

        if (signature == workshopSessionInstance.getListSignature())
            return;

        workshopSessionInstance.setListSignature(signature);
        workshopSessionInstance.getListIcons().clear();
        menuManager.ejectAll(workshopSessionInstance.getMenu(), MenuSetting.ENTRY_WORKSHOP_LIST);

        if (workshopSessionInstance.getTab() == WorkshopTab.MAKE)
            injectRecipes(workshopSessionInstance);
        else
            injectTendable(workshopSessionInstance);
    }

    // Recipes \\

    private long sortRecipes(WorkshopSessionInstance workshopSessionInstance) {

        IntArrayList recipeIDs = recipeManager.getWorkshopRecipeIDs(
                workshopSessionInstance.getStation().getItemDefinitionHandle().getItemName());

        readyRecipeIDs.clear();
        readyCounts.clear();
        lackingRecipeIDs.clear();
        lockedRecipeIDs.clear();

        for (int i = 0; i < recipeIDs.size(); i++) {

            RecipeHandle recipeHandle = recipeManager.getRecipeHandleFromRecipeID(recipeIDs.getInt(i));

            if (!workshopManager.isKnown(workshopSessionInstance.getPlayer(), recipeHandle)) {
                lockedRecipeIDs.add(recipeHandle.getRecipeID());
                continue;
            }

            int batchCount = workshopManager.countBatches(recipeHandle, recipeHandle.getBatchLimit());

            if (batchCount < 1 || !workshopManager.canDo(recipeHandle, workshopSessionInstance.getStation())) {
                lackingRecipeIDs.add(recipeHandle.getRecipeID());
                continue;
            }

            readyRecipeIDs.add(recipeHandle.getRecipeID());
            readyCounts.add(batchCount);
        }

        long signature = mix(mix(mix(1L, readyRecipeIDs), readyCounts), lackingRecipeIDs);
        RecipeHandle chosenRecipeHandle = workshopSessionInstance.getRecipeHandle();

        return signature * MenuSetting.WORKSHOP_SIGNATURE_PRIME
                + (chosenRecipeHandle == null ? 0 : chosenRecipeHandle.getRecipeID());
    }

    private long mix(long signature, IntArrayList values) {

        long mixed = signature * MenuSetting.WORKSHOP_SIGNATURE_PRIME + values.size();

        for (int i = 0; i < values.size(); i++)
            mixed = mixed * MenuSetting.WORKSHOP_SIGNATURE_PRIME + values.getInt(i);

        return mixed;
    }

    private void injectRecipes(WorkshopSessionInstance workshopSessionInstance) {

        injectHeader(workshopSessionInstance, MenuSetting.WORKSHOP_HEADER_READY, readyRecipeIDs.isEmpty());

        for (int i = 0; i < readyRecipeIDs.size(); i++)
            injectRecipe(workshopSessionInstance, readyRecipeIDs.getInt(i),
                    readyCounts.getInt(i) > 1
                            ? String.format(MenuSetting.WORKSHOP_FORMAT_TIMES, readyCounts.getInt(i))
                            : MenuSetting.WORKSHOP_TEXT_READY,
                    null);

        injectHeader(workshopSessionInstance, MenuSetting.WORKSHOP_HEADER_LACKING, lackingRecipeIDs.isEmpty());

        for (int i = 0; i < lackingRecipeIDs.size(); i++)
            injectRecipe(workshopSessionInstance, lackingRecipeIDs.getInt(i),
                    describeLacking(workshopSessionInstance,
                            recipeManager.getRecipeHandleFromRecipeID(lackingRecipeIDs.getInt(i))),
                    lackingMenuColorStruct);

        injectHeader(workshopSessionInstance, MenuSetting.WORKSHOP_HEADER_LOCKED, lockedRecipeIDs.isEmpty());

        for (int i = 0; i < lockedRecipeIDs.size(); i++)
            injectRecipe(workshopSessionInstance, lockedRecipeIDs.getInt(i),
                    progressionManager.describeRequirements(recipeManager.getRecipeHandleFromRecipeID(
                            lockedRecipeIDs.getInt(i)).getRequirementGroups()),
                    lackingMenuColorStruct);
    }

    private String describeLacking(WorkshopSessionInstance workshopSessionInstance, RecipeHandle recipeHandle) {

        for (RecipeMaterialStruct recipeMaterialStruct : recipeHandle.getMaterials())
            if (!workshopManager.hasMaterial(recipeMaterialStruct, 1))
                return String.format(MenuSetting.WORKSHOP_FORMAT_NEEDS, recipeMaterialStruct.getLabel());

        for (int i = 0; i < recipeHandle.getStepCount(); i++) {

            WorkTypeHandle workTypeHandle = recipeHandle.getStep(i).getWorkTypeHandle();

            if (!workshopManager.hasStation(workTypeHandle, workshopSessionInstance.getStation()))
                return String.format(
                        MenuSetting.WORKSHOP_FORMAT_NEEDS, workshopManager.getStationTitle(workTypeHandle));

            if (!workshopManager.hasTool(workTypeHandle))
                return String.format(MenuSetting.WORKSHOP_FORMAT_NEEDS, workshopManager.getToolName(workTypeHandle));
        }

        return MenuSetting.WORKSHOP_TEXT_READY;
    }

    private void injectRecipe(
            WorkshopSessionInstance workshopSessionInstance,
            int recipeID,
            String state,
            MenuColorStruct menuColorStruct) {

        RecipeHandle recipeHandle = recipeManager.getRecipeHandleFromRecipeID(recipeID);

        injectRow(workshopSessionInstance, MenuSetting.MENU_WORKSHOP_RECIPE_ROW, Integer.toString(recipeID),
                recipeHandle.getDisplayName(), state, recipeHandle.getProduct(), ItemSetting.ITEM_LOOK_DEFAULT,
                recipeHandle == workshopSessionInstance.getRecipeHandle(), menuColorStruct);
    }

    void chooseRecipe(WorkshopSessionInstance workshopSessionInstance, int recipeID) {
        workshopSessionInstance.choose(recipeManager.getRecipeHandleFromRecipeID(recipeID), null);
    }

    // Tendable \\

    private long collectTendable(WorkshopSessionInstance workshopSessionInstance) {

        ObjectArrayList<ItemInstance> tendableItems = workshopSessionInstance.getTendableItems();

        tendableItems.clear();
        workshopManager.collectTendable(workshopSessionInstance.getTab().getWorkKind(), tendableItems);

        long signature = workshopSessionInstance.getTab().ordinal() + 1L;

        for (int i = 0; i < tendableItems.size(); i++)
            signature = signature * MenuSetting.WORKSHOP_SIGNATURE_PRIME
                    + System.identityHashCode(tendableItems.get(i));

        return signature * MenuSetting.WORKSHOP_SIGNATURE_PRIME
                + System.identityHashCode(workshopSessionInstance.getItemInstance());
    }

    private void injectTendable(WorkshopSessionInstance workshopSessionInstance) {

        ObjectArrayList<ItemInstance> tendableItems = workshopSessionInstance.getTendableItems();

        injectHeader(workshopSessionInstance,
                workshopSessionInstance.getTab() == WorkshopTab.MEND
                        ? MenuSetting.WORKSHOP_HEADER_NOTHING_WORN
                        : MenuSetting.WORKSHOP_HEADER_NOTHING_TO_PART,
                !tendableItems.isEmpty());

        for (int i = 0; i < tendableItems.size(); i++) {

            ItemInstance itemInstance = tendableItems.get(i);

            injectRow(workshopSessionInstance, MenuSetting.MENU_WORKSHOP_ITEM_ROW, Integer.toString(i),
                    itemInstance.getItemDefinitionHandle().getDisplayName(),
                    itemInstance.getItemDefinitionHandle().isGear()
                            ? String.format(MenuSetting.WORKSHOP_FORMAT_CONDITION,
                            itemInstance.getCondition() * EngineSetting.PERCENT_MAX)
                            : MenuSetting.WORKSHOP_TEXT_READY,
                    itemInstance.getItemDefinitionHandle(), itemInstance.getLook(),
                    itemInstance == workshopSessionInstance.getItemInstance(), null);
        }
    }

    void chooseItem(WorkshopSessionInstance workshopSessionInstance, int index) {

        if (index >= workshopSessionInstance.getTendableItems().size())
            return;

        ItemInstance itemInstance = workshopSessionInstance.getTendableItems().get(index);

        workshopSessionInstance.choose(workshopManager.findTendRecipe(itemInstance), itemInstance);
    }

    // Rows \\

    private void injectHeader(WorkshopSessionInstance workshopSessionInstance, String text, boolean hidden) {
        if (!hidden)
            menuManager.inject(workshopSessionInstance.getMenu(), MenuSetting.ENTRY_WORKSHOP_LIST,
                    MenuSetting.MENU_INVENTORY_LIST_HEADER, header -> header.setFontText(text));
    }

    private void injectRow(
            WorkshopSessionInstance workshopSessionInstance,
            String masterKey,
            String argument,
            String name,
            String state,
            ItemDefinitionHandle itemDefinitionHandle,
            long look,
            boolean chosen,
            MenuColorStruct menuColorStruct) {

        MenuInstance menuInstance = workshopSessionInstance.getMenu();
        ElementInstance rowElementInstance = menuManager.inject(
                menuInstance, MenuSetting.ENTRY_WORKSHOP_LIST, masterKey, row -> {
                    row.setActionArgOverride(argument);
                    row.findChildById(MenuSetting.ELEMENT_WORKSHOP_ROW_NAME).setFontText(name);
                    row.findChildById(MenuSetting.ELEMENT_WORKSHOP_ROW_STATE).setFontText(state);

                    if (chosen)
                        row.setColorOverride(chosenMenuColorStruct);
                    else if (menuColorStruct != null)
                        row.setColorOverride(menuColorStruct);
                });

        workshopSessionInstance.getListIcons().add(new WorkshopIconStruct(
                itemDefinitionHandle, look, rowElementInstance.findChildById(MenuSetting.ELEMENT_WORKSHOP_ROW_ICON),
                menuInstance.getEntryPoint(MenuSetting.ENTRY_WORKSHOP_LIST)));
    }
}

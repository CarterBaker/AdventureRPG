package application.bootstrap.menupipeline.menueventsmanager.menus.workshop;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.recipe.RecipeHandle;
import application.bootstrap.craftingpipeline.recipe.RecipeMaterialStruct;
import application.bootstrap.craftingpipeline.work.WorkInstance;
import application.bootstrap.craftingpipeline.workshopmanager.WorkshopManager;
import application.bootstrap.craftingpipeline.worktype.WorkTypeHandle;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itempattern.ItemPatternChoiceStruct;
import application.bootstrap.itempipeline.itempattern.ItemPatternHandle;
import application.bootstrap.itempipeline.util.ItemRegistryUtility;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import engine.root.BranchPackage;
import engine.util.io.FileUtility;

public class WorkshopDetailBranch extends BranchPackage {

    /*
     * The details of what is chosen in the crafting panel: its picture as it will look, every material it takes, each
     * pictured with how much of it is at hand, every step with the station and tool it needs, the parts it can be made
     * with, finer ones opened by the maker's trade, and how many to make at once. Whatever is missing is written in
     * red. A thing to be mended shows what that takes, and one to be taken apart what comes back out of it.
     */

    // Internal
    private MenuManager menuManager;
    private WorkshopManager workshopManager;

    // Values
    private MenuColorStruct lackingMenuColorStruct;

    // Internal \\

    @Override
    protected void create() {

        // Values
        this.lackingMenuColorStruct = new MenuColorStruct(MenuSetting.WORKSHOP_LACKING_COLOR);
    }

    @Override
    protected void get() {

        // Internal
        this.menuManager = get(MenuManager.class);
        this.workshopManager = get(WorkshopManager.class);
    }

    // Refresh \\

    boolean refresh(WorkshopSessionInstance workshopSessionInstance) {

        long signature = sign(workshopSessionInstance);

        if (signature == workshopSessionInstance.getDetailSignature())
            return false;

        workshopSessionInstance.setDetailSignature(signature);
        workshopSessionInstance.getDetailIcons().clear();
        menuManager.ejectAll(workshopSessionInstance.getMenu(), MenuSetting.ENTRY_WORKSHOP_DETAILS);

        if (workshopSessionInstance.getRecipeHandle() == null) {
            menuManager.inject(workshopSessionInstance.getMenu(), MenuSetting.ENTRY_WORKSHOP_DETAILS,
                    MenuSetting.MENU_WORKSHOP_NOTICE,
                    notice -> notice.setFontText(MenuSetting.WORKSHOP_TEXT_CHOOSE));
            return true;
        }

        injectTitle(workshopSessionInstance);
        injectMaterials(workshopSessionInstance);
        injectSteps(workshopSessionInstance);

        if (workshopSessionInstance.getTab() == WorkshopTab.MAKE) {
            injectCount(workshopSessionInstance);
            injectLooks(workshopSessionInstance);
        }

        return true;
    }

    private long sign(WorkshopSessionInstance workshopSessionInstance) {

        RecipeHandle recipeHandle = workshopSessionInstance.getRecipeHandle();
        WorkInstance workInstance = workshopManager.findWork(workshopSessionInstance.getStation());
        long signature = (workInstance == null ? 0L : MenuSetting.WORKSHOP_SIGNATURE_PRIME)
                + (workInstance != null && workInstance.isAutomatic() ? 1L : 0L) + 1L;

        if (recipeHandle == null)
            return signature;

        signature = signature * MenuSetting.WORKSHOP_SIGNATURE_PRIME + recipeHandle.getRecipeID();
        signature = signature * MenuSetting.WORKSHOP_SIGNATURE_PRIME + workshopSessionInstance.getLook();
        signature = signature * MenuSetting.WORKSHOP_SIGNATURE_PRIME + workshopSessionInstance.getBatchCount();
        signature = signature * MenuSetting.WORKSHOP_SIGNATURE_PRIME
                + System.identityHashCode(workshopSessionInstance.getItemInstance());

        for (RecipeMaterialStruct recipeMaterialStruct : recipeHandle.getMaterials())
            signature = signature * MenuSetting.WORKSHOP_SIGNATURE_PRIME
                    + Float.floatToIntBits(workshopManager.count(recipeMaterialStruct));

        for (int i = 0; i < countSteps(workshopSessionInstance); i++)
            signature = signature * MenuSetting.WORKSHOP_SIGNATURE_PRIME
                    + (canDo(workshopSessionInstance, getStepWorkType(workshopSessionInstance, i)) ? 1 : 0);

        return signature;
    }

    // Ready \\

    boolean isReady(WorkshopSessionInstance workshopSessionInstance) {

        RecipeHandle recipeHandle = workshopSessionInstance.getRecipeHandle();

        if (recipeHandle == null)
            return false;

        for (int i = 0; i < countSteps(workshopSessionInstance); i++)
            if (!canDo(workshopSessionInstance, getStepWorkType(workshopSessionInstance, i)))
                return false;

        return switch (workshopSessionInstance.getTab()) {
            case MAKE -> workshopManager.isKnown(workshopSessionInstance.getPlayer(), recipeHandle)
                    && workshopManager.countBatches(recipeHandle, 1) > 0;
            case MEND -> workshopManager.canMend(recipeHandle, workshopSessionInstance.getItemInstance());
            case PART -> true;
        };
    }

    private boolean canDo(WorkshopSessionInstance workshopSessionInstance, WorkTypeHandle workTypeHandle) {
        return workshopManager.hasTool(workTypeHandle)
                && workshopManager.hasStation(workTypeHandle, workshopSessionInstance.getStation());
    }

    private int countSteps(WorkshopSessionInstance workshopSessionInstance) {
        return workshopSessionInstance.getTab() == WorkshopTab.MAKE
                ? workshopSessionInstance.getRecipeHandle().getStepCount()
                : 1;
    }

    private WorkTypeHandle getStepWorkType(WorkshopSessionInstance workshopSessionInstance, int index) {
        return workshopSessionInstance.getTab() == WorkshopTab.MAKE
                ? workshopSessionInstance.getRecipeHandle().getStep(index).getWorkTypeHandle()
                : workshopManager.getTendWorkType(workshopSessionInstance.getTab().getWorkKind());
    }

    // Title \\

    private void injectTitle(WorkshopSessionInstance workshopSessionInstance) {

        RecipeHandle recipeHandle = workshopSessionInstance.getRecipeHandle();
        int count = workshopSessionInstance.getTab() == WorkshopTab.MAKE
                ? recipeHandle.getProductCount() * workshopSessionInstance.getBatchCount()
                : 1;

        injectPicture(workshopSessionInstance, MenuSetting.MENU_WORKSHOP_TITLE_ROW, recipeHandle.getProduct(),
                workshopSessionInstance.getLook(), recipeHandle.getDisplayName(),
                count > 1
                        ? String.format(MenuSetting.WORKSHOP_FORMAT_TIMES, count)
                        : MenuSetting.INVENTORY_TEXT_NONE,
                false);
    }

    // Materials \\

    private void injectMaterials(WorkshopSessionInstance workshopSessionInstance) {

        RecipeHandle recipeHandle = workshopSessionInstance.getRecipeHandle();

        for (RecipeMaterialStruct recipeMaterialStruct : recipeHandle.getMaterials()) {

            float amount = resolveAmount(workshopSessionInstance, recipeMaterialStruct);

            if (amount <= 0f)
                continue;

            float held = workshopManager.count(recipeMaterialStruct);
            boolean returned = workshopSessionInstance.getTab() == WorkshopTab.PART;
            String text = returned
                    ? String.format(MenuSetting.WORKSHOP_FORMAT_BACK, Math.round(amount))
                    : recipeMaterialStruct.isWeighed()
                    ? String.format(MenuSetting.WORKSHOP_FORMAT_KILOGRAMS, held, amount)
                    : String.format(MenuSetting.WORKSHOP_FORMAT_COUNT, (int) held, Math.round(amount));

            injectPicture(workshopSessionInstance, MenuSetting.MENU_WORKSHOP_MATERIAL_ROW,
                    recipeMaterialStruct.getShownItem(), ItemSetting.ITEM_LOOK_DEFAULT,
                    recipeMaterialStruct.getLabel(), text,
                    !returned && held + CraftingSetting.MATERIAL_EPSILON < amount);
        }
    }

    private float resolveAmount(
            WorkshopSessionInstance workshopSessionInstance,
            RecipeMaterialStruct recipeMaterialStruct) {

        RecipeHandle recipeHandle = workshopSessionInstance.getRecipeHandle();

        return switch (workshopSessionInstance.getTab()) {
            case MAKE -> recipeMaterialStruct.getAmount() * workshopSessionInstance.getBatchCount();
            case MEND -> workshopManager.resolveMendAmount(
                    recipeHandle, recipeMaterialStruct, workshopSessionInstance.getItemInstance());
            case PART -> workshopManager.resolvePartCount(recipeMaterialStruct);
        };
    }

    private void injectPicture(
            WorkshopSessionInstance workshopSessionInstance,
            String masterKey,
            ItemDefinitionHandle itemDefinitionHandle,
            long look,
            String name,
            String state,
            boolean lacking) {

        MenuInstance menuInstance = workshopSessionInstance.getMenu();
        ElementInstance rowElementInstance = menuManager.inject(
                menuInstance, MenuSetting.ENTRY_WORKSHOP_DETAILS, masterKey, row -> {
                    ElementInstance stateElementInstance =
                            row.findChildById(MenuSetting.ELEMENT_WORKSHOP_ROW_STATE);

                    row.findChildById(MenuSetting.ELEMENT_WORKSHOP_ROW_NAME).setFontText(name);
                    stateElementInstance.setFontText(state);

                    if (lacking)
                        stateElementInstance.setColorOverride(lackingMenuColorStruct);
                });

        workshopSessionInstance.getDetailIcons().add(new WorkshopIconStruct(
                itemDefinitionHandle, look, rowElementInstance.findChildById(MenuSetting.ELEMENT_WORKSHOP_ROW_ICON),
                menuInstance.getEntryPoint(MenuSetting.ENTRY_WORKSHOP_DETAILS)));
    }

    // Steps \\

    private void injectSteps(WorkshopSessionInstance workshopSessionInstance) {
        for (int i = 0; i < countSteps(workshopSessionInstance); i++) {

            WorkTypeHandle workTypeHandle = getStepWorkType(workshopSessionInstance, i);
            String station = workshopManager.getStationTitle(workTypeHandle);
            String text = workTypeHandle.needsTool()
                    ? String.format(MenuSetting.WORKSHOP_FORMAT_TOOL_STEP, i + 1, workTypeHandle.getDisplayName(),
                    station, workshopManager.getToolName(workTypeHandle))
                    : String.format(MenuSetting.WORKSHOP_FORMAT_STEP, i + 1, workTypeHandle.getDisplayName(), station);
            boolean lacking = !canDo(workshopSessionInstance, workTypeHandle);

            menuManager.inject(workshopSessionInstance.getMenu(), MenuSetting.ENTRY_WORKSHOP_DETAILS,
                    MenuSetting.MENU_WORKSHOP_STEP_ROW, row -> {
                        row.setFontText(text);

                        if (lacking)
                            row.setColorOverride(lackingMenuColorStruct);
                    });
        }
    }

    // Count \\

    private void injectCount(WorkshopSessionInstance workshopSessionInstance) {
        if (workshopSessionInstance.getRecipeHandle().getBatchLimit() > 1)
            menuManager.inject(workshopSessionInstance.getMenu(), MenuSetting.ENTRY_WORKSHOP_DETAILS,
                    MenuSetting.MENU_WORKSHOP_COUNT_ROW,
                    row -> row.findChildById(MenuSetting.ELEMENT_WORKSHOP_ROW_STATE).setFontText(
                            Integer.toString(workshopSessionInstance.getBatchCount())));
    }

    void stepCount(WorkshopSessionInstance workshopSessionInstance, int step) {
        if (workshopSessionInstance.getRecipeHandle() != null)
            workshopSessionInstance.setBatchCount(Math.clamp(workshopSessionInstance.getBatchCount() + step, 1,
                    workshopSessionInstance.getRecipeHandle().getBatchLimit()));
    }

    // Looks \\

    private void injectLooks(WorkshopSessionInstance workshopSessionInstance) {

        ItemDefinitionHandle itemDefinitionHandle = workshopSessionInstance.getRecipeHandle().getProduct();

        if (!itemDefinitionHandle.hasItemPattern())
            return;

        ItemPatternHandle itemPatternHandle = itemDefinitionHandle.getItemPatternHandle();

        for (int i = 0; i < itemPatternHandle.getChoiceCount(); i++) {

            String choice = Integer.toString(i);
            String choiceName = ItemRegistryUtility.toDisplayName(itemPatternHandle.getChoice(i).getChoiceName());
            String optionName = ItemRegistryUtility.toDisplayName(FileUtility.getFileName(
                    itemPatternHandle.getOption(workshopSessionInstance.getLook(), i).getResourceName()));

            menuManager.inject(workshopSessionInstance.getMenu(), MenuSetting.ENTRY_WORKSHOP_DETAILS,
                    MenuSetting.MENU_WORKSHOP_LOOK_ROW, row -> {
                        row.findChildById(MenuSetting.ELEMENT_WORKSHOP_ROW_NAME).setFontText(choiceName);
                        row.findChildById(MenuSetting.ELEMENT_WORKSHOP_ROW_STATE).setFontText(optionName);
                        row.findChildById(MenuSetting.ELEMENT_WORKSHOP_ROW_LOWER).setActionArgOverride(
                                MenuSetting.WORKSHOP_LOOK_BACK + choice);
                        row.findChildById(MenuSetting.ELEMENT_WORKSHOP_ROW_RAISE).setActionArgOverride(choice);
                    });
        }
    }

    void stepLook(WorkshopSessionInstance workshopSessionInstance, String argument) {

        if (workshopSessionInstance.getRecipeHandle() == null
                || !workshopSessionInstance.getRecipeHandle().getProduct().hasItemPattern())
            return;

        boolean back = argument.startsWith(MenuSetting.WORKSHOP_LOOK_BACK);
        int choiceIndex = Integer.parseInt(back ? argument.substring(1) : argument);
        ItemPatternHandle itemPatternHandle =
                workshopSessionInstance.getRecipeHandle().getProduct().getItemPatternHandle();
        ItemPatternChoiceStruct itemPatternChoiceStruct = itemPatternHandle.getChoice(choiceIndex);
        int optionCount = itemPatternChoiceStruct.getOptionCount();
        int optionIndex = itemPatternChoiceStruct.findOption(
                itemPatternHandle.getOption(workshopSessionInstance.getLook(), choiceIndex).getResourceName());

        for (int i = 0; i < optionCount; i++) {

            optionIndex = Math.floorMod(optionIndex + (back ? -1 : 1), optionCount);

            if (workshopManager.canFit(workshopSessionInstance.getPlayer(),
                    workshopSessionInstance.getRecipeHandle(), itemPatternChoiceStruct.getOption(optionIndex))) {
                workshopSessionInstance.setLook(itemPatternHandle.withOption(
                        workshopSessionInstance.getLook(), choiceIndex, optionIndex));
                return;
            }
        }
    }
}

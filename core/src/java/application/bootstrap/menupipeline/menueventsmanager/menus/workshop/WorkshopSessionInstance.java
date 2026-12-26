package application.bootstrap.menupipeline.menueventsmanager.menus.workshop;

import application.bootstrap.craftingpipeline.recipe.RecipeHandle;
import application.bootstrap.craftingpipeline.work.WorkInstance;
import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorkshopSessionInstance extends InstancePackage {

    /*
     * One window's open workshop panel: the player, the station it stands beside, the tab on show, the recipe or the
     * thing to mend or take apart chosen in it with the look and count asked for, the things listed, every picture in
     * it, and the work followed from station to station. The signatures say which state of the world the list and the
     * details show, so either is written anew only once something in it changed.
     */

    // Window
    private WindowInstance windowInstance;
    private EntityInstance playerEntityInstance;
    private MenuInstance menuInstance;

    // Station
    private StationStruct stationStruct;
    private WorkInstance followedWorkInstance;

    // Choice
    private WorkshopTab workshopTab;
    private RecipeHandle recipeHandle;
    private ItemInstance itemInstance;
    private long look;
    private int batchCount;

    // Shown
    private ObjectArrayList<ItemInstance> tendableItems;
    private ObjectArrayList<WorkshopIconStruct> listIcons;
    private ObjectArrayList<WorkshopIconStruct> detailIcons;
    private long listSignature;
    private long detailSignature;

    // Constructor \\

    public void constructor(
            WindowInstance windowInstance,
            EntityInstance playerEntityInstance,
            MenuInstance menuInstance) {

        // Window
        this.windowInstance = windowInstance;
        this.playerEntityInstance = playerEntityInstance;
        this.menuInstance = menuInstance;

        // Station
        this.stationStruct = new StationStruct();

        // Choice
        this.workshopTab = WorkshopTab.MAKE;
        this.look = ItemSetting.ITEM_LOOK_DEFAULT;
        this.batchCount = 1;

        // Shown
        this.tendableItems = new ObjectArrayList<>();
        this.listIcons = new ObjectArrayList<>();
        this.detailIcons = new ObjectArrayList<>();
    }

    // Choice \\

    public void showTab(WorkshopTab workshopTab) {

        this.workshopTab = workshopTab;
        choose(null, null);
        this.listSignature = 0L;
    }

    public void choose(RecipeHandle recipeHandle, ItemInstance itemInstance) {

        this.recipeHandle = recipeHandle;
        this.itemInstance = itemInstance;
        this.look = itemInstance == null ? ItemSetting.ITEM_LOOK_DEFAULT : itemInstance.getLook();
        this.batchCount = 1;
        this.detailSignature = 0L;
    }

    public void invalidate() {

        this.listSignature = 0L;
        this.detailSignature = 0L;
    }

    // Accessible \\

    public WindowInstance getWindow() {
        return windowInstance;
    }

    public EntityInstance getPlayer() {
        return playerEntityInstance;
    }

    public MenuInstance getMenu() {
        return menuInstance;
    }

    public StationStruct getStation() {
        return stationStruct;
    }

    public WorkInstance getFollowedWork() {
        return followedWorkInstance;
    }

    public void setFollowedWork(WorkInstance followedWorkInstance) {
        this.followedWorkInstance = followedWorkInstance;
    }

    public WorkshopTab getTab() {
        return workshopTab;
    }

    public RecipeHandle getRecipeHandle() {
        return recipeHandle;
    }

    public ItemInstance getItemInstance() {
        return itemInstance;
    }

    public long getLook() {
        return look;
    }

    public void setLook(long look) {
        this.look = look;
    }

    public int getBatchCount() {
        return batchCount;
    }

    public void setBatchCount(int batchCount) {
        this.batchCount = batchCount;
    }

    public ObjectArrayList<ItemInstance> getTendableItems() {
        return tendableItems;
    }

    public ObjectArrayList<WorkshopIconStruct> getListIcons() {
        return listIcons;
    }

    public ObjectArrayList<WorkshopIconStruct> getDetailIcons() {
        return detailIcons;
    }

    public long getListSignature() {
        return listSignature;
    }

    public void setListSignature(long listSignature) {
        this.listSignature = listSignature;
    }

    public long getDetailSignature() {
        return detailSignature;
    }

    public void setDetailSignature(long detailSignature) {
        this.detailSignature = detailSignature;
    }
}

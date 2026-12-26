package application.bootstrap.shoppipeline.shopmanager;

import java.util.Locale;

import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.dialoguepipeline.wordmanager.WordManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.container.ContainerSlotStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.shoppipeline.ShopSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShopPurseBranch extends BranchPackage {

    /*
     * Money and what a being carries, for ShopManager. Money is the coins themselves, wherever they are carried — in
     * hand, in the pack, or in a pouch inside it — each worth a whole number of silver, the least of them one. count()
     * is what a being has, pay() takes coins from it from the least up and hands back the change, and give() hands it
     * coins from the greatest down, dropping at its feet what it has no room for. collectOwned() finds everything a
     * being carries that belongs to another. appendMoney() puts an amount into words by the coins' own names, and
     * readMoney() finds an amount named in what someone said.
     */

    // Internal
    private ItemDefinitionManager itemDefinitionManager;
    private ItemManager itemManager;
    private ProjectileManager projectileManager;
    private WordManager wordManager;
    private ShopPriceBranch shopPriceBranch;

    // Coins
    private ObjectArrayList<ItemDefinitionHandle> coins;

    // Carried
    private ObjectArrayList<ItemInstance> carriedItems;
    private ObjectArrayList<ContainerInstance> carriedContainers;

    // Internal \\

    @Override
    protected void create() {

        // Coins
        this.coins = new ObjectArrayList<>();

        // Carried
        this.carriedItems = new ObjectArrayList<>();
        this.carriedContainers = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.itemManager = get(ItemManager.class);
        this.projectileManager = get(ProjectileManager.class);
        this.wordManager = get(WordManager.class);
        this.shopPriceBranch = get(ShopPriceBranch.class);
    }

    // Coins \\

    void collectCoins() {

        ObjectArrayList<ItemDefinitionHandle> itemHandles = itemDefinitionManager.getItemHandles();

        for (int i = 0; i < itemHandles.size(); i++)
            if (itemHandles.get(i).isCoin())
                addCoin(itemHandles.get(i));

        if (coins.isEmpty() || coins.get(coins.size() - 1).getValue() != 1f)
            throwException("No item is a \"coin\" worth 1 silver — change could never be given.");
    }

    private void addCoin(ItemDefinitionHandle itemDefinitionHandle) {

        int place = coins.size();

        while (place > 0 && coins.get(place - 1).getValue() < itemDefinitionHandle.getValue())
            place--;

        coins.add(place, itemDefinitionHandle);
    }

    // Purse \\

    int count(EntityInstance entityInstance) {

        int silver = 0;

        collect(entityInstance);

        for (int i = 0; i < carriedItems.size(); i++) {

            ItemInstance itemInstance = carriedItems.get(i);

            if (itemInstance.getItemDefinitionHandle().isCoin() && !itemInstance.isUnpaid())
                silver += (int) itemInstance.getItemDefinitionHandle().getValue() * itemInstance.getStackCount();
        }

        return silver;
    }

    void pay(EntityInstance entityInstance, int silver) {

        int owed = silver;

        collect(entityInstance);

        for (int coin = coins.size() - 1; coin >= 0; coin--)
            for (int i = 0; i < carriedItems.size() && owed > 0; i++)
                if (carriedItems.get(i).getItemDefinitionHandle() == coins.get(coin)
                        && !carriedItems.get(i).isUnpaid())
                    owed -= takeCoins(entityInstance, i, owed);

        entityInstance.getInventoryHandle().markChanged();
        give(entityInstance, -owed);
    }

    private int takeCoins(EntityInstance entityInstance, int carried, int owed) {

        ItemInstance itemInstance = carriedItems.get(carried);
        int value = (int) itemInstance.getItemDefinitionHandle().getValue();
        int taken = Math.min(itemInstance.getStackCount(), Math.ceilDiv(owed, value));

        if (taken == itemInstance.getStackCount())
            remove(entityInstance, carried);
        else
            itemInstance.setStackCount(itemInstance.getStackCount() - taken);

        return taken * value;
    }

    void give(EntityInstance entityInstance, int silver) {

        int left = silver;

        for (int coin = 0; coin < coins.size() && left > 0; coin++) {

            ItemDefinitionHandle itemDefinitionHandle = coins.get(coin);
            int count = left / (int) itemDefinitionHandle.getValue();

            left -= count * (int) itemDefinitionHandle.getValue();

            for (; count > 0; count -= itemDefinitionHandle.getStackSize())
                hand(entityInstance, itemManager.createStack(
                        itemDefinitionHandle, Math.min(count, itemDefinitionHandle.getStackSize())));
        }
    }

    void hand(EntityInstance entityInstance, ItemInstance itemInstance) {
        if (!entityInstance.getInventoryHandle().give(itemInstance))
            projectileManager.dropAround(entityInstance, itemInstance, 0, 1);
    }

    // Carried \\

    private void collect(EntityInstance entityInstance) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();
        EquipmentBoxStruct[] equipmentBoxes = inventoryHandle.getEquipmentBoxes();

        carriedItems.clear();
        carriedContainers.clear();

        for (int i = 0; i < equipmentBoxes.length; i++)
            if (inventoryHandle.hasItem(equipmentBoxes[i]))
                collectItem(inventoryHandle.getItem(equipmentBoxes[i]), null);
    }

    private void collectItem(ItemInstance itemInstance, ContainerInstance containerInstance) {

        carriedItems.add(itemInstance);
        carriedContainers.add(containerInstance);

        if (!itemInstance.hasContainer())
            return;

        ObjectArrayList<ContainerSlotStruct> slots = itemInstance.getContainerInstance().getSlots();

        for (int i = 0; i < slots.size(); i++)
            collectItem(slots.get(i).getItemInstance(), itemInstance.getContainerInstance());
    }

    void collectCarried(EntityInstance entityInstance, ObjectArrayList<ItemInstance> out) {

        out.clear();
        collect(entityInstance);
        out.addAll(carriedItems);
    }

    void take(EntityInstance entityInstance, ItemInstance itemInstance) {

        collect(entityInstance);

        if (itemInstance.getStackCount() > 1)
            itemInstance.setStackCount(itemInstance.getStackCount() - 1);
        else
            remove(entityInstance, carriedItems.indexOf(itemInstance));

        entityInstance.getInventoryHandle().markChanged();
    }

    void collectOwned(EntityInstance entityInstance, long ownerIdentity, ObjectArrayList<ItemInstance> out) {

        out.clear();
        collect(entityInstance);

        for (int i = 0; i < carriedItems.size(); i++)
            if (isOwnedUnpaid(carriedItems.get(i), ownerIdentity))
                out.add(carriedItems.get(i));
    }

    void collectUnpaid(EntityInstance entityInstance, ObjectArrayList<ItemInstance> out) {

        out.clear();
        collect(entityInstance);

        for (int i = 0; i < carriedItems.size(); i++)
            if (carriedItems.get(i).isUnpaid())
                out.add(carriedItems.get(i));
    }

    private static boolean isOwnedUnpaid(ItemInstance itemInstance, long ownerIdentity) {
        return itemInstance.isUnpaid() && itemInstance.getOwnerIdentity() == ownerIdentity;
    }

    float countOwnedWorth(EntityInstance entityInstance, long ownerIdentity) {

        float worth = 0f;

        collect(entityInstance);

        for (int i = 0; i < carriedItems.size(); i++)
            if (carriedItems.get(i).getOwnerIdentity() == ownerIdentity)
                worth += shopPriceBranch.resolveWorth(carriedItems.get(i));

        return worth;
    }

    void takeBack(EntityInstance entityInstance, long ownerIdentity) {

        collect(entityInstance);

        for (int i = carriedItems.size() - 1; i >= 0; i--)
            if (carriedItems.get(i).isOwned() && carriedItems.get(i).getOwnerIdentity() == ownerIdentity)
                remove(entityInstance, i);

        entityInstance.getInventoryHandle().markChanged();
    }

    void settleOwned(EntityInstance entityInstance, long ownerIdentity) {

        collect(entityInstance);

        for (int i = 0; i < carriedItems.size(); i++) {

            ItemInstance itemInstance = carriedItems.get(i);

            if (!isOwnedUnpaid(itemInstance, ownerIdentity))
                continue;

            itemInstance.setOwnerIdentity(ProgressionSetting.IDENTITY_NONE);

            if (!itemInstance.getItemDefinitionHandle().isStackable())
                continue;

            remove(entityInstance, i);
            hand(entityInstance, itemInstance);
        }

        entityInstance.getInventoryHandle().markChanged();
    }

    private void remove(EntityInstance entityInstance, int carried) {

        ItemInstance itemInstance = carriedItems.get(carried);
        ContainerInstance containerInstance = carriedContainers.get(carried);

        if (containerInstance != null)
            containerInstance.remove(containerInstance.findSlot(itemInstance));
        else
            entityInstance.getInventoryHandle().unequip(entityInstance.getInventoryHandle().findBox(itemInstance));
    }

    // Words \\

    void appendMoney(int silver, StringBuilder out) {

        int left = silver;
        int start = out.length();

        for (int coin = 0; coin < coins.size(); coin++) {

            int value = (int) coins.get(coin).getValue();

            if (left < value)
                continue;

            if (out.length() > start)
                out.append(ShopSetting.SHOP_MONEY_SEPARATOR);

            out.append(left / value).append(ShopSetting.SHOP_MONEY_SEPARATOR).append(coins.get(coin).getCoinName());
            left %= value;
        }

        if (out.length() == start)
            out.append(ShopSetting.SHOP_MONEY_NONE);
    }

    int readMoney(CharSequence said) {

        int silver = ShopSetting.SHOP_NUMBER_NONE;
        int bare = ShopSetting.SHOP_NUMBER_NONE;
        int pending = ShopSetting.SHOP_NUMBER_NONE;
        int start = DialogueTextUtility.findWordStart(said, 0);

        while (start < said.length()) {

            int end = DialogueTextUtility.findWordEnd(said, start);
            int number = readNumber(said, start, end);

            if (number != ShopSetting.SHOP_NUMBER_NONE)
                pending = addNumber(pending, number);
            else if (pending != ShopSetting.SHOP_NUMBER_NONE) {

                int coinValue = findCoinValue(said, start, end);

                if (coinValue > 0)
                    silver = Math.max(0, silver) + pending * coinValue;
                else
                    bare = pending;

                pending = ShopSetting.SHOP_NUMBER_NONE;
            }

            start = DialogueTextUtility.findWordStart(said, end);
        }

        if (silver != ShopSetting.SHOP_NUMBER_NONE)
            return silver;

        return pending != ShopSetting.SHOP_NUMBER_NONE ? pending : bare;
    }

    private static int addNumber(int pending, int number) {

        int counted = Math.max(0, pending);

        if (number >= ShopSetting.SHOP_NUMBER_SCALE && counted > 0 && counted < number)
            return Math.min(ShopSetting.SHOP_NUMBER_MAX, counted * number);

        return Math.min(ShopSetting.SHOP_NUMBER_MAX, counted + number);
    }

    private int findCoinValue(CharSequence said, int start, int end) {

        int word = DialogueTextUtility.hashWord(said, start, end);

        for (int coin = 0; coin < coins.size(); coin++) {

            String coinName = coins.get(coin).getCoinName();

            if (DialogueTextUtility.hashWord(coinName, 0, coinName.length()) == word)
                return (int) coins.get(coin).getValue();
        }

        return 0;
    }

    private int readNumber(CharSequence said, int start, int end) {

        int number = 0;

        for (int i = start; i < end; i++) {

            int digit = said.charAt(i) - ShopSetting.SHOP_NUMBER_ZERO;

            if (digit < 0 || digit >= ShopSetting.SHOP_NUMBER_BASE)
                return readNumberWord(said, start, end);

            number = Math.min(ShopSetting.SHOP_NUMBER_MAX, number * ShopSetting.SHOP_NUMBER_BASE + digit);
        }

        return number;
    }

    private int readNumberWord(CharSequence said, int start, int end) {

        int wordID = wordManager.findWordID(said.subSequence(start, end).toString().toLowerCase(Locale.ROOT));

        if (wordID == EngineSetting.REGISTRY_RESERVED_ID)
            return ShopSetting.SHOP_NUMBER_NONE;

        int number = wordManager.getWordHandleFromWordID(wordID).getNumber();

        return number != DialogueSetting.WORD_NUMBER_NONE ? number : ShopSetting.SHOP_NUMBER_NONE;
    }
}

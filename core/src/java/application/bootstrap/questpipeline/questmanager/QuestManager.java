package application.bootstrap.questpipeline.questmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.questpipeline.QuestSetting;
import application.bootstrap.questpipeline.need.NeedHandle;
import application.bootstrap.questpipeline.needmanager.NeedManager;
import application.bootstrap.questpipeline.quest.NotebookInstance;
import application.bootstrap.questpipeline.quest.QuestRecordStruct;
import application.bootstrap.questpipeline.quest.QuestState;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.architecturemanager.ArchitectureManager;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class QuestManager extends ManagerPackage {

    /*
     * Holds the notebook of every player, by its identity, and settles what comes of what it writes in it. What people
     * lack is worked out by the people themselves; note() keeps what one of them asked for in its own words,
     * writeDown() puts whatever was asked within the day into the journal a player carries, findBrought() finds the
     * thing among what a player carries, complete() hands it over for the pay and the thanks promised, or for the
     * thanks alone, and miss() strikes out what somebody else saw to. The save writes a notebook's records out and lays
     * them back through resolveNotebook().
     */

    // Internal
    private ClockManager clockManager;
    private NeedManager needManager;
    private FurnishingManager furnishingManager;
    private ArchitectureManager architectureManager;
    private ShopManager shopManager;
    private DeedManager deedManager;
    private ProgressionManager progressionManager;

    // Notebooks
    private Long2ObjectOpenHashMap<NotebookInstance> identity2Notebook;

    // Scratch
    private ObjectArrayList<ItemInstance> itemScratch;

    // Internal \\

    @Override
    protected void create() {

        // Notebooks
        this.identity2Notebook = new Long2ObjectOpenHashMap<>();

        // Scratch
        this.itemScratch = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.needManager = get(NeedManager.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.architectureManager = get(ArchitectureManager.class);
        this.shopManager = get(ShopManager.class);
        this.deedManager = get(DeedManager.class);
        this.progressionManager = get(ProgressionManager.class);
    }

    // Notebook \\

    public NotebookInstance resolveNotebook(EntityInstance playerEntityInstance) {

        long identity = playerEntityInstance.getConductHandle().getIdentity();
        NotebookInstance notebookInstance = identity2Notebook.get(identity);

        if (notebookInstance == null) {
            notebookInstance = create(NotebookInstance.class);
            identity2Notebook.put(identity, notebookInstance);
        }

        return notebookInstance;
    }

    public void note(EntityInstance playerEntityInstance, QuestRecordStruct questRecordStruct, CharSequence said) {

        NotebookInstance notebookInstance = resolveNotebook(playerEntityInstance);

        questRecordStruct.write(said.toString(), clockManager.getCalendarDay());
        notebookInstance.write(questRecordStruct);
    }

    // Journal \\

    public ItemInstance findJournal(EntityInstance playerEntityInstance) {

        shopManager.collectCarried(playerEntityInstance, itemScratch);

        ItemInstance journalItemInstance = null;

        for (int i = 0; i < itemScratch.size(); i++)
            if (itemScratch.get(i).getItemDefinitionHandle().isJournal() && !itemScratch.get(i).isUnpaid()
                    && (journalItemInstance == null
                            || journalItemInstance.getJournalIdentity() == ItemSetting.ITEM_JOURNAL_NONE))
                journalItemInstance = itemScratch.get(i);

        return journalItemInstance;
    }

    public boolean writeDown(EntityInstance playerEntityInstance, ItemInstance journalItemInstance) {

        ObjectArrayList<QuestRecordStruct> records = resolveNotebook(playerEntityInstance).getRecords();
        double day = clockManager.getCalendarDay();
        boolean written = false;

        for (int i = 0; i < records.size(); i++) {

            QuestRecordStruct questRecordStruct = records.get(i);

            if (questRecordStruct.isWrittenDown() || questRecordStruct.getState().isClosed()
                    || day - questRecordStruct.getSaidDay() > QuestSetting.QUEST_RECALLED_DAYS)
                continue;

            if (journalItemInstance.getJournalIdentity() == ItemSetting.ITEM_JOURNAL_NONE)
                journalItemInstance.setJournalIdentity(IdentityUtility.fromPossession(
                        playerEntityInstance.getConductHandle().getIdentity(),
                        RegistryUtility.toNameSeed(journalItemInstance.getItemDefinitionHandle().getItemName()),
                        Long.hashCode(questRecordStruct.getKey())));

            questRecordStruct.enter(journalItemInstance.getJournalIdentity());
            written = true;
        }

        return written;
    }

    // Tidy \\

    public void tidy(EntityInstance playerEntityInstance) {

        NotebookInstance notebookInstance = resolveNotebook(playerEntityInstance);
        ObjectArrayList<QuestRecordStruct> records = notebookInstance.getRecords();
        double day = clockManager.getCalendarDay();

        for (int i = records.size() - 1; i >= 0; i--)
            if (!records.get(i).getState().isClosed()
                    && day > records.get(i).getDueDay() + QuestSetting.QUEST_FORGOTTEN_DAYS)
                notebookInstance.close(records.get(i), QuestState.LATE);
    }

    // Brought \\

    public ItemInstance findBrought(EntityInstance playerEntityInstance, QuestRecordStruct questRecordStruct) {

        shopManager.collectCarried(playerEntityInstance, itemScratch);

        for (int i = 0; i < itemScratch.size(); i++)
            if (!itemScratch.get(i).isUnpaid()
                    && fits(itemScratch.get(i).getItemDefinitionHandle(), questRecordStruct))
                return itemScratch.get(i);

        return null;
    }

    private boolean fits(ItemDefinitionHandle itemDefinitionHandle, QuestRecordStruct questRecordStruct) {

        if (questRecordStruct.getFurnishingName().isEmpty())
            return itemDefinitionHandle.getItemName().equals(questRecordStruct.getItemName());

        ItemDefinitionHandle[] items = furnishingManager.getFurnishingHandleFromFurnishingName(
                questRecordStruct.getFurnishingName()).getItems();

        for (int i = 0; i < items.length; i++)
            if (items[i] == itemDefinitionHandle)
                return true;

        short furnishingID = furnishingManager.getFurnishingIDFromFurnishingName(
                questRecordStruct.getFurnishingName());
        ObjectArrayList<ArchitectureHandle> architectures = architectureManager.getArchitectureHandles();

        for (int i = 0; i < architectures.size(); i++)
            if (architectures.get(i).getFurnitureItem(furnishingID) == itemDefinitionHandle)
                return true;

        return false;
    }

    // Settle \\

    public void complete(
            EntityInstance playerEntityInstance,
            EntityInstance askerEntityInstance,
            QuestRecordStruct questRecordStruct,
            boolean given) {

        ItemInstance itemInstance = findBrought(playerEntityInstance, questRecordStruct);
        NeedHandle needHandle = needManager.getNeedHandleFromNeedID(
                needManager.getNeedIDFromNeedName(questRecordStruct.getNeedName()));

        if (itemInstance != null)
            shopManager.takeCarried(playerEntityInstance, itemInstance);

        if (given) {
            progressionManager.perform(playerEntityInstance, deedManager.getCharityDeedID(), 1f);
            progressionManager.perform(playerEntityInstance, deedManager.getFavorEarnedDeedID(), 1f);
        }
        else
            shopManager.giveMoney(playerEntityInstance, questRecordStruct.getPay());

        progressionManager.perform(playerEntityInstance, deedManager.getQuestCompleteDeedID(), 1f);
        progressionManager.shiftAffinity(
                askerEntityInstance, playerEntityInstance,
                needHandle.getRegard() * (given ? QuestSetting.QUEST_GIFT_REGARD_SCALE : 1f));
        resolveNotebook(playerEntityInstance).close(questRecordStruct, QuestState.DONE);
    }

    public void meet(QuestRecordStruct questRecordStruct) {
        questRecordStruct.setState(QuestState.MET);
    }

    public void miss(EntityInstance playerEntityInstance, QuestRecordStruct questRecordStruct) {
        resolveNotebook(playerEntityInstance).close(questRecordStruct, QuestState.LATE);
    }
}

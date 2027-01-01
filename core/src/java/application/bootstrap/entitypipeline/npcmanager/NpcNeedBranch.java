package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.dialogue.DialogueAction;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatterStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import application.bootstrap.entitypipeline.npc.NpcHouseholdStruct;
import application.bootstrap.entitypipeline.npc.NpcLackStruct;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.entitypipeline.npc.NpcRoamStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.furnishingpipeline.furnishing.FurnishingHandle;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.lawpipeline.lawmanager.LawManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.questpipeline.need.NeedHandle;
import application.bootstrap.questpipeline.need.NeedSource;
import application.bootstrap.questpipeline.need.NeedThingStruct;
import application.bootstrap.questpipeline.needmanager.NeedManager;
import application.bootstrap.questpipeline.quest.QuestRecordStruct;
import application.bootstrap.questpipeline.quest.QuestState;
import application.bootstrap.questpipeline.questmanager.QuestManager;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcNeedBranch extends BranchPackage {

    /*
     * What people are in need of and ask a player for, for NpcManager, worked out from what is so and never made up: a
     * thing their household lacks by its own ledger, an outlaw who really roams nearby, word for somebody who really
     * lives in another home. Whether one of them speaks of it is a draw by its identity over a stretch of days, so it
     * has the same need all that while and none after. brief() writes into a talk what a resident wants, what it is
     * still waiting for, what the player has brought it, and the way to anybody or any place the player just named, one
     * who never gave the player its name spoken of by its profession; settle() has the player write it down, takes what
     * was brought, or strikes out what somebody else saw to; and hearFall() gives up what a fallen outlaw had taken and
     * tells the notebook of whoever felled it.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private ClockManager clockManager;
    private PlayerManager playerManager;
    private NeedManager needManager;
    private QuestManager questManager;
    private ShopManager shopManager;
    private LawManager lawManager;
    private DialogueManager dialogueManager;
    private FurnishingManager furnishingManager;
    private ItemDefinitionManager itemDefinitionManager;
    private ItemManager itemManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcFrameBranch npcFrameBranch;
    private NpcPlaceBranch npcPlaceBranch;
    private NpcHouseholdBranch npcHouseholdBranch;
    private NpcPossessionBranch npcPossessionBranch;
    private NpcRoamBranch npcRoamBranch;
    private NpcWayBranch npcWayBranch;

    // Scratch
    private NpcLackStruct npcLackStruct;
    private NpcRoamStruct npcRoamStruct;
    private NpcHouseholdStruct npcHouseholdStruct;
    private IntArrayList placeScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.npcLackStruct = new NpcLackStruct();
        this.npcRoamStruct = new NpcRoamStruct();
        this.npcHouseholdStruct = new NpcHouseholdStruct();
        this.placeScratch = new IntArrayList();
    }

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.clockManager = get(ClockManager.class);
        this.playerManager = get(PlayerManager.class);
        this.needManager = get(NeedManager.class);
        this.questManager = get(QuestManager.class);
        this.shopManager = get(ShopManager.class);
        this.lawManager = get(LawManager.class);
        this.dialogueManager = get(DialogueManager.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.itemManager = get(ItemManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.npcFrameBranch = get(NpcFrameBranch.class);
        this.npcPlaceBranch = get(NpcPlaceBranch.class);
        this.npcHouseholdBranch = get(NpcHouseholdBranch.class);
        this.npcPossessionBranch = get(NpcPossessionBranch.class);
        this.npcRoamBranch = get(NpcRoamBranch.class);
        this.npcWayBranch = get(NpcWayBranch.class);
    }

    // Talk \\

    void brief(int resident, EntityInstance entityInstance, DialogueExchangeInstance dialogueExchangeInstance) {

        if (!playerManager.isPlayer(entityInstance)
                || npcTableStruct.getNpcHandle(resident).getTemperament().isLawless())
            return;

        DialogueMatterStruct dialogueMatterStruct = dialogueExchangeInstance.getMatters();

        questManager.tidy(entityInstance);

        if (!npcTableStruct.isYoung(resident)) {

            QuestRecordStruct questRecordStruct = findWritten(resident, entityInstance);

            if (questRecordStruct != null)
                briefWritten(resident, entityInstance, questRecordStruct, dialogueMatterStruct);
            else {
                questRecordStruct = findNeed(resident, entityInstance);

                if (questRecordStruct != null)
                    briefNeed(resident, questRecordStruct, dialogueMatterStruct);
            }
        }

        briefWay(resident, entityInstance, dialogueExchangeInstance.getHeard(), dialogueMatterStruct);
    }

    private QuestRecordStruct findWritten(int resident, EntityInstance entityInstance) {

        ObjectArrayList<QuestRecordStruct> records = questManager.resolveNotebook(entityInstance).getRecords();
        long identity = npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity();
        long home = npcTableStruct.getHomeIdentity(resident);
        String worldName = entityInstance.getWorldHandle().getWorldName();

        for (int i = 0; i < records.size(); i++) {

            QuestRecordStruct questRecordStruct = records.get(i);

            if (!questRecordStruct.getState().isClosed() && questRecordStruct.getWorldName().equals(worldName)
                    && (questRecordStruct.getAskerIdentity() == identity || questRecordStruct.getAskerHome() == home
                            || isAwaiting(questRecordStruct, home)))
                return questRecordStruct;
        }

        return null;
    }

    private static boolean isAwaiting(QuestRecordStruct questRecordStruct, long home) {
        return questRecordStruct.getSubjectHome() != ProgressionSetting.IDENTITY_NONE
                && questRecordStruct.getSubjectHome() == home;
    }

    private void briefWritten(
            int resident,
            EntityInstance entityInstance,
            QuestRecordStruct questRecordStruct,
            DialogueMatterStruct dialogueMatterStruct) {

        briefNeed(resident, questRecordStruct, dialogueMatterStruct);

        if (isAwaiting(questRecordStruct, npcTableStruct.getHomeIdentity(resident))) {
            dialogueMatterStruct.add(DialogueMatter.AWAITED);
            dialogueMatterStruct.beginWords(DialogueValue.WHOM).append(resolveAsker(entityInstance, questRecordStruct));
            return;
        }

        ItemInstance itemInstance = questManager.findBrought(entityInstance, questRecordStruct);

        if (questRecordStruct.getState() == QuestState.MET || itemInstance != null
                && !lawManager.isMissed(itemInstance, npcTableStruct.getEntityInstance(resident)))
            dialogueMatterStruct.add(DialogueMatter.READY);
        else if (itemInstance != null) {
            dialogueMatterStruct.add(DialogueMatter.STOLEN);
            dialogueMatterStruct.beginWords(DialogueValue.WARE).append(
                    itemInstance.getItemDefinitionHandle().getDisplayName());
        }
        else if (clockManager.getCalendarDay() > questRecordStruct.getDueDay())
            dialogueMatterStruct.add(DialogueMatter.SEEN_TO);
        else
            dialogueMatterStruct.add(DialogueMatter.ASKED);
    }

    private void briefNeed(
            int resident,
            QuestRecordStruct questRecordStruct,
            DialogueMatterStruct dialogueMatterStruct) {

        dialogueMatterStruct.add(resolveNeed(questRecordStruct).getSource().getMatter());
        dialogueMatterStruct.beginWords(DialogueValue.WANT).append(questRecordStruct.getCalled());
        dialogueMatterStruct.beginWords(DialogueValue.WHOM).append(questRecordStruct.getSubjectName());
        shopManager.appendMoney(questRecordStruct.getPay(), dialogueMatterStruct.beginWords(DialogueValue.REWARD));

        if (resolveNeed(questRecordStruct).getReachBlocks() > 0.0)
            npcWayBranch.describe(
                    npcTableStruct.getEntityInstance(resident), questRecordStruct.getSubjectX(),
                    questRecordStruct.getSubjectZ(), dialogueMatterStruct.beginWords(DialogueValue.WAY));
    }

    void settle(int resident, EntityInstance entityInstance, DialogueExchangeInstance dialogueExchangeInstance) {

        QuestRecordStruct questRecordStruct = findWritten(resident, entityInstance);
        DialogueAction dialogueAction = dialogueExchangeInstance.getAction();

        if (dialogueAction == DialogueAction.ASK && questRecordStruct == null) {
            questRecordStruct = findNeed(resident, entityInstance);

            if (questRecordStruct != null)
                questManager.note(entityInstance, questRecordStruct, dialogueExchangeInstance.getWritten());

            return;
        }

        if (questRecordStruct == null)
            return;

        if (dialogueAction == DialogueAction.MISS) {
            questManager.miss(entityInstance, questRecordStruct);
            return;
        }

        if (dialogueAction == DialogueAction.ASK)
            return;

        questManager.complete(
                entityInstance, npcTableStruct.getEntityInstance(resident), questRecordStruct,
                dialogueAction == DialogueAction.RECEIVE_GIFT);

        if (resolveNeed(questRecordStruct).getSource() == NeedSource.LACKING)
            npcPossessionBranch.supply(resident, questRecordStruct.getSubjectIdentity(), npcLackStruct);
    }

    // Way \\

    private void briefWay(
            int resident,
            EntityInstance entityInstance,
            CharSequence heard,
            DialogueMatterStruct dialogueMatterStruct) {

        if (heard.isEmpty() || briefPerson(resident, entityInstance, heard, dialogueMatterStruct))
            return;

        if (npcWayBranch.findLandmark(npcTableStruct.getEntityInstance(resident), heard))
            briefPlace(resident, npcWayBranch.getFoundCalled(), npcWayBranch.getFoundX(), npcWayBranch.getFoundZ(),
                    dialogueMatterStruct);
        else
            briefUnnamed(resident, entityInstance, heard, dialogueMatterStruct);
    }

    private boolean briefPerson(
            int resident,
            EntityInstance entityInstance,
            CharSequence heard,
            DialogueMatterStruct dialogueMatterStruct) {

        ObjectArrayList<QuestRecordStruct> records = questManager.resolveNotebook(entityInstance).getRecords();
        String worldName = entityInstance.getWorldHandle().getWorldName();

        for (int i = 0; i < records.size(); i++) {

            QuestRecordStruct questRecordStruct = records.get(i);

            if (questRecordStruct.getState().isClosed() || !questRecordStruct.getWorldName().equals(worldName))
                continue;

            if (names(heard, questRecordStruct.getAskerName())) {
                briefPlace(resident, questRecordStruct.getAskerName(), questRecordStruct.getAskerX(),
                        questRecordStruct.getAskerZ(), dialogueMatterStruct);
                return true;
            }

            if (names(heard, questRecordStruct.getSubjectName()) && follow(entityInstance, questRecordStruct)) {
                briefPlace(resident, questRecordStruct.getSubjectName(), questRecordStruct.getSubjectX(),
                        questRecordStruct.getSubjectZ(), dialogueMatterStruct);
                return true;
            }
        }

        return false;
    }

    private void briefUnnamed(
            int resident,
            EntityInstance entityInstance,
            CharSequence heard,
            DialogueMatterStruct dialogueMatterStruct) {

        ObjectArrayList<QuestRecordStruct> records = questManager.resolveNotebook(entityInstance).getRecords();
        String worldName = entityInstance.getWorldHandle().getWorldName();

        for (int i = 0; i < records.size(); i++) {

            QuestRecordStruct questRecordStruct = records.get(i);

            if (questRecordStruct.getState().isClosed() || !questRecordStruct.getWorldName().equals(worldName)
                    || !names(heard, questRecordStruct.getAskerTitle()))
                continue;

            briefPlace(resident, resolveAsker(entityInstance, questRecordStruct), questRecordStruct.getAskerX(),
                    questRecordStruct.getAskerZ(), dialogueMatterStruct);
            return;
        }
    }

    private static String resolveAsker(EntityInstance entityInstance, QuestRecordStruct questRecordStruct) {
        return entityInstance.getDispositionHandle().knowsName(questRecordStruct.getAskerIdentity())
                ? questRecordStruct.getAskerName()
                : EntitySetting.NPC_NEED_UNNAMED_PREFIX + questRecordStruct.getAskerTitle().toLowerCase();
    }

    private void briefPlace(
            int resident,
            String called,
            double x,
            double z,
            DialogueMatterStruct dialogueMatterStruct) {
        dialogueMatterStruct.add(DialogueMatter.KNOWN_WAY);
        dialogueMatterStruct.beginWords(DialogueValue.PLACE).append(called);
        npcWayBranch.describe(
                npcTableStruct.getEntityInstance(resident), x, z,
                dialogueMatterStruct.beginWords(DialogueValue.ROUTE));
    }

    private static boolean names(CharSequence heard, String name) {

        int start = DialogueTextUtility.findWordStart(heard, 0);

        while (start < heard.length()) {

            int end = DialogueTextUtility.findWordEnd(heard, start);

            if (holdsWord(name, heard, start, end))
                return true;

            start = DialogueTextUtility.findWordStart(heard, end);
        }

        return false;
    }

    private static boolean holdsWord(String name, CharSequence heard, int heardStart, int heardEnd) {

        String article = EntitySetting.NPC_WAY_ARTICLE;
        int hash = DialogueTextUtility.hashWord(heard, heardStart, heardEnd);
        int start = DialogueTextUtility.findWordStart(name, 0);

        if (hash == DialogueTextUtility.hashWord(article, 0, article.length()))
            return false;

        while (start < name.length()) {

            int end = DialogueTextUtility.findWordEnd(name, start);

            if (DialogueTextUtility.hashWord(name, start, end) == hash)
                return true;

            start = DialogueTextUtility.findWordStart(name, end);
        }

        return false;
    }

    private boolean follow(EntityInstance entityInstance, QuestRecordStruct questRecordStruct) {

        NeedHandle needHandle = resolveNeed(questRecordStruct);

        if (!needHandle.getSource().isAboutOutlaw())
            return true;

        npcRoamBranch.collect(
                entityInstance.getWorldHandle(), questRecordStruct.getSubjectX(), questRecordStruct.getSubjectZ(),
                needHandle.getReachBlocks(), clockManager.getCalendarDay(), npcRoamStruct);

        for (int found = 0; found < npcRoamStruct.getCount(); found++)
            if (npcRoamStruct.getIdentity(found) == questRecordStruct.getSubjectIdentity()) {
                questRecordStruct.locate(npcRoamStruct.getPositionX(found), npcRoamStruct.getPositionZ(found));
                return true;
            }

        return false;
    }

    // Need \\

    private QuestRecordStruct findNeed(int resident, EntityInstance entityInstance) {

        if (npcTableStruct.getHomeIdentity(resident) == ProgressionSetting.IDENTITY_NONE
                || npcTableStruct.getRole(resident) == NpcHouseholdRole.VISITOR)
            return null;

        EntityInstance residentEntityInstance = npcTableStruct.getEntityInstance(resident);
        float regard = residentEntityInstance.getConductHandle().getAffinity(
                entityInstance.getConductHandle().getIdentity());

        for (short needID = EngineSetting.REGISTRY_RESERVED_ID + 1; needID < needManager.getNeedIDCount(); needID++) {

            NeedHandle needHandle = needManager.getNeedHandleFromNeedID(needID);

            if (regard < needHandle.getRegardMin())
                continue;

            QuestRecordStruct questRecordStruct = draw(resident, needHandle);

            if (questRecordStruct != null
                    && !questManager.resolveNotebook(entityInstance).holds(questRecordStruct.getKey()))
                return questRecordStruct;
        }

        return null;
    }

    private QuestRecordStruct draw(int resident, NeedHandle needHandle) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        long identity = entityInstance.getConductHandle().getIdentity();
        long seed = identity ^ needHandle.getSeed();
        double day = clockManager.getCalendarDay();
        double phase = npcLifeBranch.draw(seed, EntitySetting.NPC_NEED_PHASE_SALT);
        long window = (long) Math.floor(day / needHandle.getDays() + phase);

        if (npcLifeBranch.drawAt(seed, EntitySetting.NPC_NEED_SALT, window) >= needHandle.getChance())
            return null;

        QuestRecordStruct questRecordStruct = new QuestRecordStruct(
                needHandle.getNeedName(), BiomeFieldUtility.hashCell(seed, (int) window, 0),
                entityInstance.getWorldHandle().getWorldName());
        int home = npcPlaceBranch.getPlaces().find(npcTableStruct.getHomeIdentity(resident));

        questRecordStruct.ask(
                identity, npcTableStruct.getHomeIdentity(resident),
                DialogueTextUtility.toName(entityInstance.getDispositionHandle().getName()),
                dialogueManager.resolveTitle(entityInstance),
                npcPlaceBranch.getPlaces().getAnchorX(home) + WorldSetting.BLOCK_CENTER_OFFSET,
                npcPlaceBranch.getPlaces().getAnchorZ(home) + WorldSetting.BLOCK_CENTER_OFFSET);
        questRecordStruct.promise(needHandle.getPay(), day + needHandle.getDays());

        if (needHandle.getSource().drawsThing())
            drawThing(needHandle, seed, window, questRecordStruct);

        boolean stands = switch (needHandle.getSource()) {
            case ROBBED, MENACED -> findOutlaw(entityInstance.getWorldHandle(), needHandle, questRecordStruct);
            case LACKING -> findLack(resident, needHandle, questRecordStruct);
            case MESSAGE -> findReceiver(entityInstance.getWorldHandle(), needHandle, home, seed, window,
                    questRecordStruct);
            case CRAVING -> true;
        };

        return stands ? questRecordStruct : null;
    }

    private void drawThing(NeedHandle needHandle, long seed, long window, QuestRecordStruct questRecordStruct) {

        NeedThingStruct[] things = needHandle.getThings();
        NeedThingStruct needThingStruct = things[Math.min(things.length - 1, (int) (npcLifeBranch.drawAt(
                seed, EntitySetting.NPC_NEED_THING_SALT, window) * things.length))];
        ItemDefinitionHandle itemDefinitionHandle = needThingStruct.getItemDefinitionHandle();

        if (itemDefinitionHandle == null) {
            questRecordStruct.want(needThingStruct.getCalled(), "", "");
            return;
        }

        questRecordStruct.want(needThingStruct.getCalled(), itemDefinitionHandle.getItemName(), "");
        questRecordStruct.promise(
                resolvePay(needHandle, itemDefinitionHandle), questRecordStruct.getDueDay());
    }

    private static int resolvePay(NeedHandle needHandle, ItemDefinitionHandle itemDefinitionHandle) {
        return needHandle.getPay() + Math.round(itemDefinitionHandle.getValue() * needHandle.getWorthShare());
    }

    private boolean findOutlaw(WorldHandle worldHandle, NeedHandle needHandle, QuestRecordStruct questRecordStruct) {

        double nearest = Double.POSITIVE_INFINITY;

        npcRoamBranch.collect(
                worldHandle, questRecordStruct.getAskerX(), questRecordStruct.getAskerZ(), needHandle.getReachBlocks(),
                clockManager.getCalendarDay(), npcRoamStruct);

        for (int found = 0; found < npcRoamStruct.getCount(); found++) {

            double distance = npcFrameBranch.measureBlocks(
                    worldHandle, questRecordStruct.getAskerX(), questRecordStruct.getAskerZ(),
                    npcRoamStruct.getPositionX(found), npcRoamStruct.getPositionZ(found));

            if (distance >= nearest
                    || !npcRoamBranch.resolveNpc(npcRoamStruct.getLivingID(found)).getTemperament().isLawless())
                continue;

            nearest = distance;
            questRecordStruct.concern(
                    npcRoamStruct.getIdentity(found), ProgressionSetting.IDENTITY_NONE,
                    needHandle.getSubjectCalled());
            questRecordStruct.locate(npcRoamStruct.getPositionX(found), npcRoamStruct.getPositionZ(found));
            questRecordStruct.promise(
                    questRecordStruct.getPay(), Math.min(questRecordStruct.getDueDay(), npcRoamStruct.getEnd(found)));
        }

        return nearest < Double.POSITIVE_INFINITY;
    }

    private boolean findLack(int resident, NeedHandle needHandle, QuestRecordStruct questRecordStruct) {

        if (!npcPossessionBranch.findLack(resident, npcLackStruct))
            return false;

        FurnishingHandle furnishingHandle = furnishingManager.getFurnishingHandleFromFurnishingID(
                npcLackStruct.getPossessionHandle().getFurnishingID());

        questRecordStruct.want(
                npcLackStruct.getPossessionHandle().getCalled(), "", furnishingHandle.getFurnishingName());
        questRecordStruct.concern(npcLackStruct.getIdentity(), ProgressionSetting.IDENTITY_NONE, "");
        questRecordStruct.promise(resolvePay(needHandle, furnishingHandle.getItems()[0]), npcLackStruct.getComeDay());

        return true;
    }

    private boolean findReceiver(
            WorldHandle worldHandle,
            NeedHandle needHandle,
            int home,
            long seed,
            long window,
            QuestRecordStruct questRecordStruct) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        double day = clockManager.getCalendarDay();

        npcPlaceBranch.collect(
                worldHandle, questRecordStruct.getAskerX(), questRecordStruct.getAskerZ(),
                needHandle.getReachBlocks(), placeScratch);

        if (placeScratch.isEmpty())
            return false;

        int first = (int) (npcLifeBranch.drawAt(seed, EntitySetting.NPC_NEED_PLACE_SALT, window) * placeScratch.size());

        for (int tried = 0; tried < Math.min(placeScratch.size(), EntitySetting.NPC_NEED_MESSAGE_TRIES); tried++) {

            int place = placeScratch.getInt((first + tried) % placeScratch.size());
            double x = npcPlaceTableStruct.getAnchorX(place) + WorldSetting.BLOCK_CENTER_OFFSET;
            double z = npcPlaceTableStruct.getAnchorZ(place) + WorldSetting.BLOCK_CENTER_OFFSET;

            if (place == home || npcPlaceTableStruct.getKind(place) != NpcPlaceKind.HOME
                    || npcFrameBranch.measureBlocks(
                            worldHandle, questRecordStruct.getAskerX(), questRecordStruct.getAskerZ(), x, z)
                                    < EntitySetting.NPC_NEED_MESSAGE_BLOCKS_MIN)
                continue;

            npcHouseholdBranch.gatherFamily(place, day, npcHouseholdStruct);

            NpcLineageStruct npcLineageStruct = findGrown(place, day);

            if (npcLineageStruct == null)
                continue;

            questRecordStruct.concern(
                    npcLineageStruct.getIdentity(), npcPlaceTableStruct.getIdentity(place),
                    DialogueTextUtility.toName(dialogueManager.drawName(
                            npcHouseholdBranch.resolveRace(place).getGenderID(npcLineageStruct.getGenderIndex()),
                            npcLineageStruct.getIdentity())));
            questRecordStruct.locate(x, z);

            return true;
        }

        return false;
    }

    private NpcLineageStruct findGrown(int place, double day) {

        RaceData raceData = npcHouseholdBranch.resolveRace(place);

        for (int i = 0; i < npcHouseholdStruct.getCount(); i++)
            if ((day - npcHouseholdStruct.get(i).getBirthDay()) / clockManager.getDaysPerYear()
                    >= raceData.getAdultYears())
                return npcHouseholdStruct.get(i);

        return null;
    }

    private NeedHandle resolveNeed(QuestRecordStruct questRecordStruct) {
        return needManager.getNeedHandleFromNeedID(
                needManager.getNeedIDFromNeedName(questRecordStruct.getNeedName()));
    }

    // Fall \\

    void hearFall(int fallen, ObjectArrayList<ItemInstance> dropped) {

        EntityInstance killerEntityInstance = npcTableStruct.getKiller(fallen);

        if (killerEntityInstance == null || !playerManager.isPlayer(killerEntityInstance))
            return;

        long identity = npcTableStruct.getEntityInstance(fallen).getConductHandle().getIdentity();
        ObjectArrayList<QuestRecordStruct> records =
                questManager.resolveNotebook(killerEntityInstance).getRecords();

        for (int i = 0; i < records.size(); i++) {

            QuestRecordStruct questRecordStruct = records.get(i);

            if (questRecordStruct.getState() != QuestState.OPEN || questRecordStruct.getSubjectIdentity() != identity)
                continue;

            if (questRecordStruct.getItemName().isEmpty())
                questManager.meet(questRecordStruct);
            else
                dropped.add(itemManager.createItem(
                        itemDefinitionManager.getItemHandleFromItemName(questRecordStruct.getItemName())));
        }
    }
}

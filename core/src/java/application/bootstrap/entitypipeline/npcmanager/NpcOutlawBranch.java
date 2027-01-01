package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatterStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.npc.NpcRoamStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.reputepipeline.ReputeSetting;
import application.bootstrap.reputepipeline.repute.PortraitStruct;
import application.bootstrap.reputepipeline.reputemanager.ReputeManager;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class NpcOutlawBranch extends BranchPackage {

    /*
     * Which of the people who live outside the law are wanted for it, for NpcManager: a share of them, drawn by
     * identity, each worth more the stronger it is. find() draws the worst one whose way runs within
     * NPC_OUTLAW_REACH_BLOCKS of a place in a span of NPC_OUTLAW_DAYS, as it would come into the world, so a poster
     * shows somebody who can be met nearby; it is kept until a place farther off is asked about or the span is over. A
     * player who fells one is owed what it was worth. brief() tells a talk who the player passes for, what is offered
     * for it and what it is owed.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private ClockManager clockManager;
    private PlayerManager playerManager;
    private ReputeManager reputeManager;
    private ShopManager shopManager;
    private NpcManager npcManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcRoamBranch npcRoamBranch;

    // Found
    private WorldHandle askedWorldHandle;
    private long askedCellX;
    private long askedCellZ;
    private long askedSpan;
    private int foundIndex;
    private NpcHandle foundNpcHandle;

    // Scratch
    private NpcRoamStruct npcRoamStruct;
    private NpcLineageStruct npcLineageStruct;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.npcRoamStruct = new NpcRoamStruct();
        this.npcLineageStruct = new NpcLineageStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.npcManager = get(NpcManager.class);
        this.npcTableStruct = npcManager.getResidents();
        this.clockManager = get(ClockManager.class);
        this.playerManager = get(PlayerManager.class);
        this.reputeManager = get(ReputeManager.class);
        this.shopManager = get(ShopManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.npcRoamBranch = get(NpcRoamBranch.class);
    }

    // Find \\

    PortraitStruct find(WorldHandle worldHandle, double worldX, double worldZ) {

        long cellX = (long) Math.floor(worldX / EntitySetting.NPC_OUTLAW_CELL_BLOCKS);
        long cellZ = (long) Math.floor(worldZ / EntitySetting.NPC_OUTLAW_CELL_BLOCKS);
        long span = (long) Math.floor(clockManager.getCalendarDay() / EntitySetting.NPC_OUTLAW_DAYS);

        if (worldHandle != askedWorldHandle || cellX != askedCellX || cellZ != askedCellZ || span != askedSpan) {
            this.askedWorldHandle = worldHandle;
            this.askedCellX = cellX;
            this.askedCellZ = cellZ;
            this.askedSpan = span;
            search(worldHandle, worldX, worldZ, span * EntitySetting.NPC_OUTLAW_DAYS);
        }

        return foundIndex != EngineSetting.INDEX_NOT_FOUND ? portray() : null;
    }

    private void search(WorldHandle worldHandle, double worldX, double worldZ, double day) {

        int level = ProgressionSetting.LEVEL_NONE;

        this.foundIndex = EngineSetting.INDEX_NOT_FOUND;
        npcRoamBranch.collect(
                worldHandle, worldX, worldZ, EntitySetting.NPC_OUTLAW_REACH_BLOCKS, day, npcRoamStruct);

        for (int i = 0; i < npcRoamStruct.getCount(); i++) {

            NpcHandle npcHandle = npcRoamBranch.resolveNpc(npcRoamStruct.getLivingID(i));

            if (!isOutlaw(npcHandle, npcRoamStruct.getIdentity(i))
                    || npcManager.drawLevel(npcHandle, npcRoamStruct.getIdentity(i)) <= level)
                continue;

            level = npcManager.drawLevel(npcHandle, npcRoamStruct.getIdentity(i));
            this.foundIndex = i;
            this.foundNpcHandle = npcHandle;
        }

        if (foundIndex == EngineSetting.INDEX_NOT_FOUND)
            return;

        npcLifeBranch.describe(
                npcLineageStruct,
                npcRoamStruct.getIdentity(foundIndex),
                npcRoamStruct.getTenure(foundIndex),
                npcRoamStruct.getBirthDay(foundIndex),
                npcRoamStruct.getDeathDay(foundIndex),
                ProgressionSetting.IDENTITY_NONE,
                ProgressionSetting.IDENTITY_NONE,
                null,
                null,
                foundNpcHandle,
                npcManager.resolveRaceData(foundNpcHandle));
    }

    private PortraitStruct portray() {

        RaceData raceData = npcManager.resolveRaceData(foundNpcHandle);
        AppearanceData appearanceData = raceData.getAppearanceData();
        int hair = appearanceData.findColor(ReputeSetting.POSTER_HAIR_COLOR);

        return reputeManager.portray(
                raceData.getGenderID(npcLineageStruct.getGenderIndex()),
                appearanceData.getPalette(hair)[npcLineageStruct.getColorIndex(hair)],
                resolveReward(npcManager.drawLevel(foundNpcHandle, npcLineageStruct.getIdentity())));
    }

    // Outlaw \\

    boolean isOutlaw(NpcHandle npcHandle, long identity) {
        return npcHandle.getTemperament().isLawless()
                && npcLifeBranch.draw(identity, EntitySetting.NPC_OUTLAW_SALT) < EntitySetting.NPC_OUTLAW_SHARE;
    }

    private static int resolveReward(int level) {
        return EntitySetting.NPC_OUTLAW_SILVER + level * EntitySetting.NPC_OUTLAW_LEVEL_SILVER;
    }

    // Fall \\

    void hearFall(int resident) {

        long identity = npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity();

        if (npcTableStruct.getKiller(resident) == null
                || !isOutlaw(npcTableStruct.getNpcHandle(resident), identity))
            return;

        reputeManager.earnBounty(
                npcTableStruct.getKiller(resident), identity,
                resolveReward(npcTableStruct.getEntityInstance(resident).getLevel()));
        this.askedWorldHandle = null;
    }

    // Talk \\

    void brief(int resident, EntityInstance entityInstance, DialogueMatterStruct dialogueMatterStruct) {

        if (!playerManager.isPlayer(entityInstance))
            return;

        EntityInstance residentEntityInstance = npcTableStruct.getEntityInstance(resident);

        dialogueMatterStruct.beginWords(DialogueValue.GUISE).append(
                reputeManager.resolveAppearance(entityInstance));
        shopManager.appendMoney(
                reputeManager.getBounty(entityInstance, residentEntityInstance),
                dialogueMatterStruct.beginWords(DialogueValue.BOUNTY));
        shopManager.appendMoney(
                reputeManager.getBountyDue(entityInstance), dialogueMatterStruct.beginWords(DialogueValue.DUE));
    }
}

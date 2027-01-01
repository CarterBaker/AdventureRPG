package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatterStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.rankpipeline.rank.RankHandle;
import application.bootstrap.rankpipeline.rankmanager.RankManager;
import engine.root.BranchPackage;

class NpcRankBranch extends BranchPackage {

    /*
     * People of standing and those they raise, for NpcManager. brief() writes into a talk with a player which rank the
     * one replying could raise it to, the one the player named or else the first it is worthy of, and what it still
     * lacks for it, and who rules where the two stand, the way there and the kingdom it all answers to. raise() gives
     * the rank talked of. hearFall() credits a player who killed somebody it takes no being seen to kill, a king, when
     * nobody noticed.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private PlayerManager playerManager;
    private RankManager rankManager;
    private ProgressionManager progressionManager;
    private NpcPerceptionBranch npcPerceptionBranch;
    private NpcSeatBranch npcSeatBranch;
    private NpcWayBranch npcWayBranch;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.playerManager = get(PlayerManager.class);
        this.rankManager = get(RankManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
        this.npcSeatBranch = get(NpcSeatBranch.class);
        this.npcWayBranch = get(NpcWayBranch.class);
    }

    // Talk \\

    void brief(int resident, EntityInstance entityInstance, DialogueExchangeInstance dialogueExchangeInstance) {

        if (!playerManager.isPlayer(entityInstance) || npcTableStruct.isYoung(resident)
                || npcTableStruct.getNpcHandle(resident).getTemperament().isLawless())
            return;

        briefRank(resident, entityInstance, dialogueExchangeInstance.getHeard(), dialogueExchangeInstance.getMatters());
        briefRuler(resident, dialogueExchangeInstance.getMatters());
    }

    private void briefRank(
            int resident,
            EntityInstance entityInstance,
            CharSequence heard,
            DialogueMatterStruct dialogueMatterStruct) {

        RankHandle askedRankHandle = findAsked(heard);
        RankHandle rankHandle = findRank(resident, entityInstance, askedRankHandle);

        if (rankHandle == null) {

            if (askedRankHandle != null)
                dialogueMatterStruct.beginWords(DialogueValue.RANK).append(askedRankHandle.getCalled());

            return;
        }

        dialogueMatterStruct.beginWords(DialogueValue.RANK).append(rankHandle.getCalled());

        if (isRaised(resident, entityInstance, rankHandle)) {
            dialogueMatterStruct.add(DialogueMatter.RAISED);
            return;
        }

        String wanting = findWanting(resident, entityInstance, rankHandle);

        dialogueMatterStruct.add(DialogueMatter.RAISABLE);

        if (wanting == null)
            dialogueMatterStruct.add(DialogueMatter.PROVEN);
        else
            dialogueMatterStruct.beginWords(DialogueValue.WANTING).append(wanting);
    }

    private void briefRuler(int resident, DialogueMatterStruct dialogueMatterStruct) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

        if (npcTableStruct.getNpcHandle(resident).isRuler())
            dialogueMatterStruct.add(DialogueMatter.RULER);

        boolean ruled = npcSeatBranch.find(entityInstance);

        if (npcSeatBranch.hasCrown()) {

            dialogueMatterStruct.add(DialogueMatter.SWORN);
            dialogueMatterStruct.beginWords(DialogueValue.REALM).append(npcSeatBranch.getKingdomName());
            dialogueMatterStruct.beginWords(DialogueValue.CROWN).append(npcSeatBranch.getCrownName());

            if (npcSeatBranch.isInCapital())
                dialogueMatterStruct.add(DialogueMatter.CAPITAL);
        }

        if (!ruled)
            return;

        dialogueMatterStruct.add(DialogueMatter.RULED);
        dialogueMatterStruct.beginWords(DialogueValue.RULER).append(npcSeatBranch.getRulerName());
        npcWayBranch.describe(
                entityInstance, npcSeatBranch.getSeatX(), npcSeatBranch.getSeatZ(),
                dialogueMatterStruct.beginWords(DialogueValue.SEAT));
    }

    // Rank \\

    private RankHandle findAsked(CharSequence heard) {

        int start = DialogueTextUtility.findWordStart(heard, 0);

        while (start < heard.length()) {

            int end = DialogueTextUtility.findWordEnd(heard, start);
            RankHandle rankHandle = rankManager.findAsked(DialogueTextUtility.hashWord(heard, start, end));

            if (rankHandle != null)
                return rankHandle;

            start = DialogueTextUtility.findWordStart(heard, end);
        }

        return null;
    }

    private RankHandle findRank(int resident, EntityInstance entityInstance, RankHandle askedRankHandle) {

        short[] rankIDs = npcTableStruct.getNpcHandle(resident).getRankIDs();
        RankHandle foundRankHandle = null;

        for (int i = 0; i < rankIDs.length; i++) {

            RankHandle rankHandle = rankManager.getRankHandleFromRankID(rankIDs[i]);

            if (askedRankHandle != null) {

                if (rankHandle == askedRankHandle)
                    return rankHandle;

                continue;
            }

            if (isRaised(resident, entityInstance, rankHandle))
                continue;

            if (findWanting(resident, entityInstance, rankHandle) == null)
                return rankHandle;

            if (foundRankHandle == null)
                foundRankHandle = rankHandle;
        }

        return foundRankHandle == null && askedRankHandle == null && rankIDs.length > 0
                ? rankManager.getRankHandleFromRankID(rankIDs[0]) : foundRankHandle;
    }

    private boolean isRaised(int resident, EntityInstance entityInstance, RankHandle rankHandle) {
        return rankManager.isRaised(
                entityInstance, rankHandle,
                npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity());
    }

    private String findWanting(int resident, EntityInstance entityInstance, RankHandle rankHandle) {
        return rankManager.findWanting(
                entityInstance, rankHandle,
                npcTableStruct.getEntityInstance(resident).getConductHandle().getAffinity(
                        entityInstance.getConductHandle().getIdentity()));
    }

    void raise(int resident, EntityInstance entityInstance, CharSequence heard) {

        RankHandle rankHandle = findRank(resident, entityInstance, findAsked(heard));

        if (rankHandle != null && !isRaised(resident, entityInstance, rankHandle)
                && findWanting(resident, entityInstance, rankHandle) == null)
            rankManager.raise(
                    entityInstance, rankHandle,
                    npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity());
    }

    // Fall \\

    void hearFall(int fallen) {

        EntityInstance killerEntityInstance = npcTableStruct.getKiller(fallen);
        NpcHandle npcHandle = npcTableStruct.getNpcHandle(fallen);

        if (npcHandle.hasSlainUnseenDeed() && killerEntityInstance != null
                && playerManager.isPlayer(killerEntityInstance)
                && npcPerceptionBranch.findNoticing(killerEntityInstance) == EntitySetting.NPC_TABLE_SLOT_NONE)
            progressionManager.perform(killerEntityInstance, npcHandle.getSlainUnseenDeedID(), 1f);
    }
}

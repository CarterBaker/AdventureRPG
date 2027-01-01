package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.dialogue.DialogueAction;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatterStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcMind;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.npc.NpcTemperamentStruct;
import application.bootstrap.entitypipeline.npc.NpcWitnessStruct;
import application.bootstrap.lawpipeline.crime.CrimeRecordStruct;
import application.bootstrap.lawpipeline.crimemanager.CrimeManager;
import application.bootstrap.lawpipeline.lawmanager.LawManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;
import application.bootstrap.reputepipeline.reputemanager.ReputeManager;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcWitnessBranch extends BranchPackage {

    /*
     * What people do about a killing they saw, for NpcManager. hearCrime() has everybody who noticed whoever did it
     * take fright of them, as does anybody near enough to look round at the cry of whoever died: one who keeps the
     * peace needs nobody told and charges them there and then, and anybody else becomes a witness, whose word is only
     * worth something once it is told. report() is a witness going to tell: it runs, away from whoever did it, to the
     * nearest who keeps the peace or else to any grown neighbour, and the charge is made as it reaches them, or once it
     * has been out of sight of whoever did it for long enough to have found somebody. A witness caught up with stands
     * cornered for a moment and can be talked to: brief() says whether it would hold its tongue for money or out of
     * fear and settle() carries that out, one paid keeping to it and one frightened perhaps telling anyhow in the days
     * after. A witness that dies before it told takes what it saw with it, leave() has one leaving the world tell what
     * it saw, and keep() has the saves hold what is not told yet as told, since leaving the game stops nobody.
     */

    // Internal
    private NpcManager npcManager;
    private NpcTableStruct npcTableStruct;
    private ClockManager clockManager;
    private LawManager lawManager;
    private CrimeManager crimeManager;
    private ShopManager shopManager;
    private ProgressionManager progressionManager;
    private ReputeManager reputeManager;
    private TradeManager tradeManager;
    private IntentManager intentManager;
    private NpcPerceptionBranch npcPerceptionBranch;
    private NpcSteerBranch npcSteerBranch;
    private NpcCombatBranch npcCombatBranch;
    private NpcSpeechBranch npcSpeechBranch;
    private NpcInquestBranch npcInquestBranch;

    // Witnesses
    private ObjectArrayList<NpcWitnessStruct> witnesses;

    // Settings
    private short coaxingTradeID;
    private short menacingTradeID;

    // Internal \\

    @Override
    protected void create() {

        // Witnesses
        this.witnesses = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.npcManager = get(NpcManager.class);
        this.npcTableStruct = npcManager.getResidents();
        this.clockManager = get(ClockManager.class);
        this.lawManager = get(LawManager.class);
        this.crimeManager = get(CrimeManager.class);
        this.shopManager = get(ShopManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.reputeManager = get(ReputeManager.class);
        this.tradeManager = get(TradeManager.class);
        this.intentManager = get(IntentManager.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
        this.npcSteerBranch = get(NpcSteerBranch.class);
        this.npcCombatBranch = get(NpcCombatBranch.class);
        this.npcSpeechBranch = get(NpcSpeechBranch.class);
        this.npcInquestBranch = get(NpcInquestBranch.class);
    }

    @Override
    protected void awake() {

        // Settings
        this.coaxingTradeID = tradeManager.getTradeIDFromTradeName(EntitySetting.NPC_HUSH_COAXING_TRADE);
        this.menacingTradeID = tradeManager.getTradeIDFromTradeName(EntitySetting.NPC_HUSH_MENACING_TRADE);
    }

    // Crime \\

    void hearCrime(
            EntityInstance offenderEntityInstance,
            long wrongedIdentity,
            short crimeID,
            boolean certain,
            float cryBlocks) {

        if (lawManager.isKnown(offenderEntityInstance, wrongedIdentity, crimeID))
            return;

        float regard = crimeManager.getCrimeHandleFromCrimeID(crimeID).getRegard();
        boolean charged = false;

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int resident = npcTableStruct.get(i);

            if (npcTableStruct.isFallen(resident) || isLawless(resident)
                    || !npcPerceptionBranch.notices(
                            resident, offenderEntityInstance, EntitySetting.NPC_WITNESS_SIGHT_BLOCKS)
                            && !npcPerceptionBranch.looksRound(resident, offenderEntityInstance, cryBlocks))
                continue;

            if (isPeacekeeper(resident)) {
                charged = true;
                continue;
            }

            if (knows(resident, offenderEntityInstance, wrongedIdentity))
                continue;

            if (reputeManager.isPlaced(offenderEntityInstance, npcTableStruct.getEntityInstance(resident)))
                progressionManager.shiftAffinity(
                        npcTableStruct.getEntityInstance(resident), offenderEntityInstance, -regard);

            see(resident, offenderEntityInstance, wrongedIdentity, crimeID, offenderEntityInstance, certain);
            npcSpeechBranch.bark(resident, offenderEntityInstance, intentManager.getWitnessedIntentID());
        }

        if (charged)
            lawManager.report(
                    offenderEntityInstance, wrongedIdentity, crimeID,
                    WorldPositionUtility.resolveWorldX(offenderEntityInstance.getWorldPositionStruct()),
                    WorldPositionUtility.resolveWorldZ(offenderEntityInstance.getWorldPositionStruct()),
                    clockManager.getCalendarDay(), certain, reputeManager.resolveOutfit(offenderEntityInstance));
    }

    void see(
            int resident,
            EntityInstance offenderEntityInstance,
            long wrongedIdentity,
            short crimeID,
            EntityInstance placeEntityInstance,
            boolean certain) {

        witnesses.add(new NpcWitnessStruct(
                npcTableStruct.getEntityInstance(resident), offenderEntityInstance, wrongedIdentity, crimeID,
                WorldPositionUtility.resolveWorldX(placeEntityInstance.getWorldPositionStruct()),
                WorldPositionUtility.resolveWorldZ(placeEntityInstance.getWorldPositionStruct()),
                certain, reputeManager.resolveOutfit(offenderEntityInstance), EntitySetting.NPC_REPORT_START_SECONDS));
        npcTableStruct.getPathStruct(resident).clear();
        npcTableStruct.setErrand(resident, NpcMind.REPORT);
    }

    private boolean knows(int resident, EntityInstance offenderEntityInstance, long wrongedIdentity) {

        for (int i = 0; i < witnesses.size(); i++)
            if (witnesses.get(i).getWitness() == npcTableStruct.getEntityInstance(resident)
                    && witnesses.get(i).getOffender() == offenderEntityInstance
                    && witnesses.get(i).getWrongedIdentity() == wrongedIdentity)
                return true;

        return false;
    }

    boolean isPeacekeeper(int resident) {
        return !npcTableStruct.isYoung(resident) && !isLawless(resident)
                && npcTableStruct.getNpcHandle(resident).getTemperament().isDefends();
    }

    boolean isLawless(int resident) {
        return npcTableStruct.getNpcHandle(resident).getTemperament().isLawless();
    }

    // Report \\

    void report(int resident, float deltaTime) {

        NpcWitnessStruct npcWitnessStruct = findUntold(npcTableStruct.getEntityInstance(resident));

        if (npcWitnessStruct == null) {
            release(resident);
            return;
        }

        if (npcTableStruct.isTalking(resident)) {
            npcSteerBranch.face(npcTableStruct.getEntityInstance(resident), npcTableStruct.getTalker(resident));
            return;
        }

        npcWitnessStruct.advance(deltaTime, isPressed(resident, npcWitnessStruct));

        if (npcWitnessStruct.isCornered()) {
            npcSteerBranch.face(npcTableStruct.getEntityInstance(resident), npcWitnessStruct.getOffender());
            return;
        }

        if (isCaught(resident, npcWitnessStruct)) {
            npcWitnessStruct.corner(EntitySetting.NPC_REPORT_CORNER_SECONDS, EntitySetting.NPC_REPORT_BOLT_SECONDS);
            npcTableStruct.getPathStruct(resident).clear();
            npcSpeechBranch.bark(resident, npcWitnessStruct.getOffender(), intentManager.getCorneredIntentID());
            return;
        }

        if (npcWitnessStruct.isSearchDue())
            npcWitnessStruct.seek(findListener(resident, npcWitnessStruct), EntitySetting.NPC_REPORT_SEARCH_SECONDS);

        if (npcWitnessStruct.getUnseenSeconds() >= EntitySetting.NPC_REPORT_UNSEEN_SECONDS) {
            tell(resident, npcWitnessStruct.getListener());
            return;
        }

        if (npcWitnessStruct.getListener() == null
                || npcTableStruct.find(npcWitnessStruct.getListener()) == EntitySetting.NPC_TABLE_SLOT_NONE)
            runOff(resident, npcWitnessStruct, deltaTime);
        else
            runTo(resident, npcWitnessStruct.getListener(), deltaTime);
    }

    private NpcWitnessStruct findUntold(EntityInstance entityInstance) {

        for (int i = 0; i < witnesses.size(); i++)
            if (witnesses.get(i).getWitness() == entityInstance && !witnesses.get(i).isHushed())
                return witnesses.get(i);

        return null;
    }

    private boolean isPressed(int resident, NpcWitnessStruct npcWitnessStruct) {
        return npcWitnessStruct.hasOffender()
                && npcPerceptionBranch.isStanding(resident, npcWitnessStruct.getOffender())
                && npcPerceptionBranch.resolveDistanceSquared(resident, npcWitnessStruct.getOffender())
                        <= EntitySetting.NPC_REPORT_PRESSED_BLOCKS * EntitySetting.NPC_REPORT_PRESSED_BLOCKS
                && npcPerceptionBranch.isSeen(
                        npcTableStruct.getEntityInstance(resident), npcWitnessStruct.getOffender());
    }

    private boolean isCaught(int resident, NpcWitnessStruct npcWitnessStruct) {
        return npcWitnessStruct.hasOffender() && npcWitnessStruct.isCatchable()
                && npcPerceptionBranch.isStanding(resident, npcWitnessStruct.getOffender())
                && npcPerceptionBranch.resolveDistanceSquared(resident, npcWitnessStruct.getOffender())
                        <= EntitySetting.NPC_REPORT_CAUGHT_BLOCKS * EntitySetting.NPC_REPORT_CAUGHT_BLOCKS;
    }

    private EntityInstance findListener(int resident, NpcWitnessStruct npcWitnessStruct) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        EntityInstance nearestEntityInstance = null;
        float nearest = EntitySetting.NPC_REPORT_REACH_BLOCKS * EntitySetting.NPC_REPORT_REACH_BLOCKS;
        float near = EntitySetting.NPC_REPORT_SHUN_BLOCKS * EntitySetting.NPC_REPORT_SHUN_BLOCKS;

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int other = npcTableStruct.get(i);
            EntityInstance otherEntityInstance = npcTableStruct.getEntityInstance(other);

            if (other == resident || npcTableStruct.isFallen(other) || !npcTableStruct.isPlaced(other)
                    || npcTableStruct.isYoung(other) || isLawless(other)
                    || !isListening(other, npcWitnessStruct)
                    || otherEntityInstance.getWorldHandle() != entityInstance.getWorldHandle())
                continue;

            float distance = npcPerceptionBranch.resolveDistanceSquared(resident, otherEntityInstance)
                    * (isPeacekeeper(other) ? EntitySetting.NPC_REPORT_KEEPER_SHARE : 1f);

            if (distance >= nearest || npcWitnessStruct.hasOffender()
                    && npcPerceptionBranch.resolveDistanceSquared(other, npcWitnessStruct.getOffender()) < near)
                continue;

            nearest = distance;
            nearestEntityInstance = otherEntityInstance;
        }

        return nearestEntityInstance;
    }

    private boolean isListening(int resident, NpcWitnessStruct npcWitnessStruct) {
        return npcInquestBranch.isFree(resident) && !npcPerceptionBranch.isAsleep(resident)
                || npcTableStruct.getMind(resident) == NpcMind.FIGHT && npcWitnessStruct.hasOffender();
    }

    private void runTo(int resident, EntityInstance listenerEntityInstance, float deltaTime) {

        Vector3 position = listenerEntityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = listenerEntityInstance.getSize();

        if (npcSteerBranch.steer(
                resident,
                listenerEntityInstance.getWorldPositionStruct().getChunkCoordinate(),
                position.x + size.x * EngineSetting.HALF,
                position.y,
                position.z + size.z * EngineSetting.HALF,
                EntitySetting.NPC_REPORT_TELL_BLOCKS,
                deltaTime)) {
            npcTableStruct.getEntityInstance(resident).getEntityInputHandle().setSprint(true);
            return;
        }

        npcSteerBranch.face(npcTableStruct.getEntityInstance(resident), listenerEntityInstance);
        tell(resident, listenerEntityInstance);
    }

    private void runOff(int resident, NpcWitnessStruct npcWitnessStruct, float deltaTime) {
        if (npcWitnessStruct.hasOffender())
            npcCombatBranch.flee(resident, npcWitnessStruct.getOffender(), deltaTime);
    }

    // Tell \\

    private void tell(int resident, EntityInstance listenerEntityInstance) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        int listener = listenerEntityInstance != null ? npcTableStruct.find(listenerEntityInstance)
                : EntitySetting.NPC_TABLE_SLOT_NONE;

        for (int i = witnesses.size() - 1; i >= 0; i--) {

            NpcWitnessStruct npcWitnessStruct = witnesses.get(i);

            if (npcWitnessStruct.getWitness() != entityInstance || npcWitnessStruct.isHushed())
                continue;

            witnesses.remove(i);
            charge(npcWitnessStruct, clockManager.getCalendarDay());

            if (!npcWitnessStruct.isCertain())
                npcInquestBranch.hearReport(listener, npcWitnessStruct.getWrongedIdentity());
        }

        if (listener != EntitySetting.NPC_TABLE_SLOT_NONE)
            npcSpeechBranch.bark(resident, listenerEntityInstance, intentManager.getReportedIntentID());

        release(resident);
    }

    private void charge(NpcWitnessStruct npcWitnessStruct, double day) {

        if (!npcWitnessStruct.hasOffender() || lawManager.isKnown(
                npcWitnessStruct.getOffender(), npcWitnessStruct.getWrongedIdentity(), npcWitnessStruct.getCrimeID()))
            return;

        lawManager.report(
                npcWitnessStruct.getOffender(), npcWitnessStruct.getWrongedIdentity(), npcWitnessStruct.getCrimeID(),
                npcWitnessStruct.getWorldX(), npcWitnessStruct.getWorldZ(), day, npcWitnessStruct.isCertain(),
                npcWitnessStruct.getOutfit());
    }

    private void release(int resident) {

        if (npcTableStruct.getErrand(resident) != NpcMind.REPORT)
            return;

        npcTableStruct.getPathStruct(resident).clear();
        npcTableStruct.setErrand(resident, npcInquestBranch.isInspecting(resident) ? NpcMind.INSPECT : null);
        npcTableStruct.setMind(resident, NpcMind.RETURN);
    }

    boolean isCornered(int resident) {

        if (npcTableStruct.getMind(resident) != NpcMind.REPORT)
            return false;

        NpcWitnessStruct npcWitnessStruct = findUntold(npcTableStruct.getEntityInstance(resident));

        return npcWitnessStruct != null && (npcWitnessStruct.isCornered() || npcTableStruct.isTalking(resident));
    }

    // Hush \\

    void brief(int resident, EntityInstance entityInstance, DialogueMatterStruct dialogueMatterStruct) {

        NpcWitnessStruct npcWitnessStruct = findUntold(npcTableStruct.getEntityInstance(resident));

        if (npcWitnessStruct == null || npcWitnessStruct.getOffender() != entityInstance)
            return;

        int price = resolvePrice(resident);

        dialogueMatterStruct.add(DialogueMatter.WITNESS);
        shopManager.appendMoney(price, dialogueMatterStruct.beginWords(DialogueValue.HUSH));

        if (isWilling(resident, entityInstance, EntitySetting.NPC_HUSH_BRIBE_SALT, resolveGreed(
                resident, entityInstance)))
            dialogueMatterStruct.add(DialogueMatter.BRIBABLE);

        if (isWilling(resident, entityInstance, EntitySetting.NPC_HUSH_FEAR_SALT, resolveFear(
                resident, entityInstance)))
            dialogueMatterStruct.add(DialogueMatter.COWED);

        if (shopManager.countMoney(entityInstance) < price)
            dialogueMatterStruct.add(DialogueMatter.PENNILESS);
    }

    boolean isHushedOf(int resident, long wrongedIdentity) {

        for (int i = 0; i < witnesses.size(); i++)
            if (witnesses.get(i).getWitness() == npcTableStruct.getEntityInstance(resident)
                    && witnesses.get(i).getWrongedIdentity() == wrongedIdentity && witnesses.get(i).isHushed())
                return true;

        return false;
    }

    void settle(int resident, EntityInstance entityInstance, DialogueAction dialogueAction) {

        EntityInstance residentEntityInstance = npcTableStruct.getEntityInstance(resident);
        boolean bribed = dialogueAction == DialogueAction.BRIBE;

        if (bribed)
            shopManager.payMoney(entityInstance, resolvePrice(resident));

        for (int i = 0; i < witnesses.size(); i++) {

            NpcWitnessStruct npcWitnessStruct = witnesses.get(i);

            if (npcWitnessStruct.getWitness() != residentEntityInstance || npcWitnessStruct.isHushed()
                    || npcWitnessStruct.getOffender() != entityInstance)
                continue;

            npcWitnessStruct.hush(bribed ? Double.MAX_VALUE : resolveTellDay(resident, entityInstance));
            foretell(npcWitnessStruct);
        }

        if (findUntold(residentEntityInstance) == null)
            release(resident);
    }

    private double resolveTellDay(int resident, EntityInstance entityInstance) {

        float draw = draw(resident, entityInstance, EntitySetting.NPC_HUSH_BREAK_SALT);

        if (draw >= EntitySetting.NPC_HUSH_BREAK_CHANCE)
            return Double.MAX_VALUE;

        return clockManager.getCalendarDay() + EntitySetting.NPC_HUSH_BREAK_DAYS_MIN
                + EntitySetting.NPC_HUSH_BREAK_DAYS_SPAN * draw / EntitySetting.NPC_HUSH_BREAK_CHANCE;
    }

    private void foretell(NpcWitnessStruct npcWitnessStruct) {
        if (npcWitnessStruct.getTellDay() < Double.MAX_VALUE)
            charge(npcWitnessStruct, npcWitnessStruct.getTellDay());
    }

    private int resolvePrice(int resident) {
        return EntitySetting.NPC_HUSH_SILVER_BASE
                + npcTableStruct.getEntityInstance(resident).getLevel() * EntitySetting.NPC_HUSH_SILVER_PER_LEVEL;
    }

    private float resolveGreed(int resident, EntityInstance entityInstance) {
        return EntitySetting.NPC_HUSH_GREED_BASE
                + resolveSkill(entityInstance, coaxingTradeID) * EntitySetting.NPC_HUSH_SKILL_SHARE
                + progressionManager.getOpinion(npcTableStruct.getEntityInstance(resident), entityInstance)
                        / ProgressionSetting.AFFINITY_MAX * EntitySetting.NPC_HUSH_REGARD_SHARE;
    }

    private float resolveFear(int resident, EntityInstance entityInstance) {

        NpcTemperamentStruct npcTemperamentStruct = npcTableStruct.getNpcHandle(resident).getTemperament();
        int above = entityInstance.getLevel() - npcTableStruct.getEntityInstance(resident).getLevel();

        return EntitySetting.NPC_HUSH_FEAR_BASE
                + resolveSkill(entityInstance, menacingTradeID) * EntitySetting.NPC_HUSH_SKILL_SHARE
                + above * EntitySetting.NPC_HUSH_FEAR_PER_LEVEL
                + npcTemperamentStruct.getFleeHealth() * EntitySetting.NPC_HUSH_FEAR_TIMID_SHARE;
    }

    private float resolveSkill(EntityInstance entityInstance, short tradeID) {
        return entityInstance.getProficiencyHandle().getTrade(tradeID).getValue()
                / tradeManager.getTradeHandleFromTradeID(tradeID).getMax();
    }

    private boolean isWilling(int resident, EntityInstance entityInstance, long salt, float chance) {
        return draw(resident, entityInstance, salt) < chance;
    }

    private float draw(int resident, EntityInstance entityInstance, long salt) {
        return BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity()
                        ^ entityInstance.getConductHandle().getIdentity() ^ salt,
                (int) Math.floor(clockManager.getCalendarDay()), 0));
    }

    // Leave \\

    void hearFall(int fallen) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(fallen);

        for (int i = witnesses.size() - 1; i >= 0; i--)
            if (witnesses.get(i).getWitness() == entityInstance)
                silence(witnesses.remove(i));
    }

    private void silence(NpcWitnessStruct silencedNpcWitnessStruct) {

        if (silencedNpcWitnessStruct.getTellDay() == Double.MAX_VALUE)
            return;

        lawManager.silence(
                silencedNpcWitnessStruct.getOffender(), silencedNpcWitnessStruct.getWrongedIdentity(),
                silencedNpcWitnessStruct.getCrimeID());

        for (int i = 0; i < witnesses.size(); i++)
            if (witnesses.get(i).getOffender() == silencedNpcWitnessStruct.getOffender()
                    && witnesses.get(i).getWrongedIdentity() == silencedNpcWitnessStruct.getWrongedIdentity())
                foretell(witnesses.get(i));
    }

    void leave(int resident) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

        for (int i = witnesses.size() - 1; i >= 0; i--) {

            if (witnesses.get(i).getWitness() != entityInstance)
                continue;

            NpcWitnessStruct npcWitnessStruct = witnesses.remove(i);

            if (!npcWitnessStruct.isHushed())
                charge(npcWitnessStruct, clockManager.getCalendarDay());
        }
    }

    void part(EntityInstance offenderEntityInstance) {
        for (int i = witnesses.size() - 1; i >= 0; i--) {

            if (witnesses.get(i).getOffender() != offenderEntityInstance)
                continue;

            NpcWitnessStruct npcWitnessStruct = witnesses.remove(i);

            if (!npcWitnessStruct.isHushed())
                charge(npcWitnessStruct, clockManager.getCalendarDay());
        }
    }

    // Keep \\

    void keep(WorldHandle worldHandle, ObjectArrayList<CrimeRecordStruct> out) {
        for (int i = 0; i < witnesses.size(); i++) {

            NpcWitnessStruct npcWitnessStruct = witnesses.get(i);

            if (npcWitnessStruct.isHushed() || !npcWitnessStruct.hasOffender()
                    || npcWitnessStruct.getWitness().getWorldHandle() != worldHandle)
                continue;

            out.add(new CrimeRecordStruct(
                    npcWitnessStruct.getOffender().getConductHandle().getIdentity(),
                    npcWitnessStruct.getWrongedIdentity(), npcWitnessStruct.getCrimeID(),
                    npcWitnessStruct.getWorldX(), npcWitnessStruct.getWorldZ(), clockManager.getCalendarDay(), 0f,
                    npcWitnessStruct.isCertain(), false, npcWitnessStruct.getOutfit()));
        }
    }
}

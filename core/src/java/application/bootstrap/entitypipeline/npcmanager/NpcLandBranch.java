package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatterStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.kingdompipeline.government.GovernmentHandle;
import application.bootstrap.kingdompipeline.kingdom.ProvinceLifeStruct;
import application.bootstrap.kingdompipeline.kingdommanager.KingdomManager;
import engine.root.BranchPackage;

class NpcLandBranch extends BranchPackage {

    /*
     * What the people of a place know of how life is there, for NpcManager: who decides and how power passes on, what
     * goes in taxes, what most of them live by, whether times are good or hard and whether the land changed hands
     * lately. brief() puts it among the matters of a talk, and findGovernment() says how the ground a being stands on
     * is ruled.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private KingdomManager kingdomManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.kingdomManager = get(KingdomManager.class);
    }

    // Brief \\

    void brief(int resident, DialogueMatterStruct dialogueMatterStruct) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        long provinceID = kingdomManager.locateProvince(entityInstance);
        GovernmentHandle governmentHandle = kingdomManager.findGovernment(entityInstance.getWorldHandle(), provinceID);
        ProvinceLifeStruct provinceLifeStruct = kingdomManager.findLife(entityInstance.getWorldHandle(), provinceID);

        dialogueMatterStruct.beginWords(DialogueValue.RULE).append(governmentHandle.getTold());
        dialogueMatterStruct.beginWords(DialogueValue.SUCCESSION).append(governmentHandle.getSuccession());
        dialogueMatterStruct.beginWords(DialogueValue.LIVING).append(provinceLifeStruct.getEconomy().getTold());
        appendTax(provinceLifeStruct.getTax(), dialogueMatterStruct.beginWords(DialogueValue.TAX));

        if (provinceLifeStruct.isTakenLately())
            dialogueMatterStruct.add(DialogueMatter.TAKEN);

        if (provinceLifeStruct.getProsperity() >= EntitySetting.NPC_LAND_THRIVING_MIN)
            dialogueMatterStruct.add(DialogueMatter.THRIVING);
        else if (provinceLifeStruct.getProsperity() <= EntitySetting.NPC_LAND_STRUGGLING_MAX)
            dialogueMatterStruct.add(DialogueMatter.STRUGGLING);
    }

    private void appendTax(float tax, StringBuilder out) {
        if (tax < EntitySetting.NPC_LAND_TAX_LEAST)
            out.append(EntitySetting.NPC_LAND_TAX_NONE);
        else
            out.append(EntitySetting.NPC_LAND_TAX_SHARE).append(Math.round(1f / tax));
    }

    // Accessible \\

    GovernmentHandle findGovernment(EntityInstance entityInstance) {
        return kingdomManager.findGovernment(
                entityInstance.getWorldHandle(), kingdomManager.locateProvince(entityInstance));
    }
}

package application.bootstrap.reputepipeline.reputemanager;

import application.bootstrap.encounterpipeline.effectmanager.EffectBranch;
import application.bootstrap.encounterpipeline.encounter.EncounterTurnStruct;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.lawpipeline.lawmanager.LawManager;
import application.bootstrap.reputepipeline.ReputeSetting;
import application.bootstrap.reputepipeline.guise.GuiseHandle;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;

class ReputeEffectBranch extends EffectBranch {

    /*
     * Effects on who the player is known as, lent to encounters: word spread of it, the being charging it with the
     * guise it is in, the reward paid for the outlaws it felled, and the mask it wears taken off it.
     */

    // Internal
    private ReputeManager reputeManager;
    private LawManager lawManager;
    private ShopManager shopManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.reputeManager = get(ReputeManager.class);
        this.lawManager = get(LawManager.class);
        this.shopManager = get(ShopManager.class);

        super.get();
    }

    // Declare \\

    @Override
    protected void declare() {

        declare(ReputeSetting.EFFECT_SPREAD_WORD, this::doSpreadWord);
        declare(ReputeSetting.EFFECT_CHARGE_GUISE, this::doChargeGuise);
        declare(ReputeSetting.EFFECT_PAY_BOUNTY, this::doPayBounty);
        declare(ReputeSetting.EFFECT_UNMASK, this::doUnmask);
    }

    // Act \\

    private void doSpreadWord(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        reputeManager.spread(encounterTurnStruct.getPlayer(), amount);
    }

    private void doChargeGuise(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {

        GuiseHandle guiseHandle = reputeManager.findGuise(encounterTurnStruct.getPlayer());

        if (guiseHandle != null && !guiseHandle.isRightful(encounterTurnStruct.getPlayer().getCareerHandle()))
            lawManager.charge(
                    encounterTurnStruct.getPlayer(), encounterTurnStruct.getBeingIdentity(), guiseHandle.getCrimeID(),
                    0f,
                    true);
    }

    private void doPayBounty(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        reputeManager.payBounty(encounterTurnStruct.getPlayer(), amount);
    }

    private void doUnmask(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {

        InventoryHandle inventoryHandle = encounterTurnStruct.getPlayer().getInventoryHandle();

        for (EquipmentBoxStruct equipmentBoxStruct : inventoryHandle.getEquipmentBoxes())
            if (!equipmentBoxStruct.isHand() && inventoryHandle.hasItem(equipmentBoxStruct)
                    && inventoryHandle.getItem(equipmentBoxStruct).getItemDefinitionHandle().getConcealment() > 0f)
                shopManager.hand(encounterTurnStruct.getPlayer(), inventoryHandle.unequip(equipmentBoxStruct));
    }
}

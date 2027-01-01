package application.bootstrap.reputepipeline.guise;

import application.bootstrap.entitypipeline.progression.CareerHandle;
import engine.root.HandlePackage;

public class GuiseHandle extends HandlePackage {

    /*
     * Persistent reference to one loaded guise, owned by GuiseManager. isSpokenForBy() says whether a worn thing says
     * whoever wears it is such a person, isRightful() whether they have a right to, and isTakenBy() whether an NPC of a
     * kind may ever pass itself off as one.
     */

    // Internal
    private GuiseData guiseData;

    // Constructor \\

    public void constructor(GuiseData guiseData) {
        this.guiseData = guiseData;
    }

    // Look \\

    public boolean isSpokenForBy(int itemID) {

        for (int wornItemID : guiseData.getWornItemIDs())
            if (wornItemID == itemID)
                return true;

        return false;
    }

    public boolean isRightful(CareerHandle careerHandle) {

        for (short professionID : guiseData.getRightfulProfessionIDs())
            if (careerHandle.getActiveProfessionID() == professionID || careerHandle.isUnlocked(professionID))
                return true;

        return false;
    }

    public boolean isTakenBy(String npcName) {

        for (String impostorNpcName : guiseData.getImpostorNpcNames())
            if (impostorNpcName.equals(npcName))
                return true;

        return false;
    }

    // Accessible \\

    public String getGuiseName() {
        return guiseData.getGuiseName();
    }

    public short getGuiseID() {
        return guiseData.getGuiseID();
    }

    public short getProfessionID() {
        return guiseData.getProfessionID();
    }

    public short getCrimeID() {
        return guiseData.getCrimeID();
    }

    public float getTrust() {
        return guiseData.getTrust();
    }

    public float getImpostorChance() {
        return guiseData.getImpostorChance();
    }

    public short[] getOutfitTableIDs() {
        return guiseData.getOutfitTableIDs();
    }
}

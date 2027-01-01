package application.bootstrap.entitypipeline.npc;

import application.bootstrap.entitypipeline.EntitySetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class NpcHouseholdStruct extends StructPackage {

    /*
     * The family living in one home on one day, as NpcManager traces it from
     * the identity of the home's line and the calendar: each member's lineage,
     * its life, looks, nature, the parents and mate it has and the place it
     * holds in the family, in the order its tenures come, the eldest first. At
     * most NPC_HOUSEHOLD_MAX live in a home. Beside each member is the trip it
     * makes these days, if any. Its members are made once and refilled on
     * every trace.
     */

    // Members
    private final NpcLineageStruct[] members;
    private final NpcTripStruct[] trips;
    private int count;

    // Constructor \\

    public NpcHouseholdStruct() {

        // Members
        this.members = new NpcLineageStruct[EntitySetting.NPC_HOUSEHOLD_MAX];
        this.trips = new NpcTripStruct[EntitySetting.NPC_HOUSEHOLD_MAX];

        for (int i = 0; i < members.length; i++)
            members[i] = new NpcLineageStruct();
    }

    // Management \\

    public void clear() {
        this.count = 0;
    }

    public void add(NpcLineageStruct npcLineageStruct, NpcHouseholdRole role) {

        if (count == members.length)
            return;

        members[count].copyFrom(npcLineageStruct);
        members[count].setRole(role);
        trips[count] = null;
        count++;
    }

    public void remove(int index) {

        NpcLineageStruct removedNpcLineageStruct = members[index];

        count--;
        System.arraycopy(members, index + 1, members, index, count - index);
        System.arraycopy(trips, index + 1, trips, index, count - index);
        members[count] = removedNpcLineageStruct;
    }

    public void setTrip(int index, NpcTripStruct npcTripStruct) {
        trips[index] = npcTripStruct;
    }

    // Accessible \\

    public int getCount() {
        return count;
    }

    public NpcLineageStruct get(int index) {
        return members[index];
    }

    public NpcTripStruct getTrip(int index) {
        return trips[index];
    }

    public int find(long identity) {

        for (int i = 0; i < count; i++)
            if (members[i].getIdentity() == identity)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }
}

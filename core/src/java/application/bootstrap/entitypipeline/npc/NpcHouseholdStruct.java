package application.bootstrap.entitypipeline.npc;

import engine.root.EngineSetting;
import engine.root.StructPackage;

public class NpcHouseholdStruct extends StructPackage {

    /*
     * The family living in one home on one day, as NpcManager traces it from
     * the home's identity, the world's seed and the calendar: each member's
     * lineage, its life, looks, nature, the parents and mate it has and the
     * place it holds in the family, in the order the generations were walked,
     * the eldest first. At most NPC_HOUSEHOLD_MAX live in a home. Its members
     * are made once and refilled on every trace.
     */

    // Members
    private final NpcLineageStruct[] members;
    private int count;

    // Constructor \\

    public NpcHouseholdStruct() {

        // Members
        this.members = new NpcLineageStruct[EngineSetting.NPC_HOUSEHOLD_MAX];

        for (int i = 0; i < members.length; i++)
            members[i] = new NpcLineageStruct();
    }

    // Management \\

    public void clear() {
        this.count = 0;
    }

    // A member taken in as a lineage stands, in a role; none past the most a home holds
    public void add(NpcLineageStruct lineage, NpcHouseholdRole role) {

        if (count == members.length)
            return;

        members[count].copyFrom(lineage);
        members[count].setRole(role);
        count++;
    }

    // Accessible \\

    public int getCount() {
        return count;
    }

    public NpcLineageStruct get(int index) {
        return members[index];
    }

    // The member of an identity, none when no member has it
    public NpcLineageStruct find(long identity) {

        for (int i = 0; i < count; i++)
            if (members[i].getIdentity() == identity)
                return members[i];

        return null;
    }
}

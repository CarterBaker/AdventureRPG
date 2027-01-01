package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.living.LivingHandle;
import application.bootstrap.entitypipeline.living.LivingPlace;
import application.bootstrap.entitypipeline.livingmanager.LivingManager;
import application.bootstrap.entitypipeline.npc.NpcGuestStruct;
import application.bootstrap.entitypipeline.npc.NpcHouseholdStruct;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.entitypipeline.npc.NpcStayStruct;
import application.bootstrap.entitypipeline.npc.NpcTenureStruct;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.ints.Int2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcGuestBranch extends BranchPackage {

    /*
     * Who lives at each place that left the home they were born in, for NpcHouseholdBranch. A being's stay names the
     * place it is at (NpcStayBranch), so whoever asks a place for its guests would have to ask every home about it;
     * this keeps the answer turned round instead. The homes about every place asked for are surveyed once, a few a
     * frame, each one's guests written down at the places they stay, in the order of the homes' identities; until all
     * of a place's are in, isReady() says it is not to be peopled yet. Each home is surveyed again on the day something
     * in it next changes: a child leaving, a stay ending, a life running out. One squatting in a home that is lived in
     * again is on the road until it stands empty once more. All are let go with the places themselves, and surveyed
     * afresh when the calendar is turned back.
     */

    // Internal
    private LivingManager livingManager;
    private NpcPlaceBranch npcPlaceBranch;
    private NpcHouseholdBranch npcHouseholdBranch;
    private NpcStayBranch npcStayBranch;

    // Homes
    private IntArrayList homes;
    private Int2DoubleOpenHashMap home2DueDay;
    private Int2ObjectOpenHashMap<ObjectArrayList<NpcGuestStruct>> home2Guests;
    private int surveyedCount;

    // Places
    private Int2ObjectOpenHashMap<ObjectArrayList<NpcGuestStruct>> place2Guests;
    private Int2IntOpenHashMap place2HomesAsked;

    // Days
    private double surveyedDay;
    private double nextDueDay;

    // Internal \\

    @Override
    protected void create() {

        // Homes
        this.homes = new IntArrayList();
        this.home2DueDay = new Int2DoubleOpenHashMap();
        this.home2Guests = new Int2ObjectOpenHashMap<>();

        // Places
        this.place2Guests = new Int2ObjectOpenHashMap<>();
        this.place2HomesAsked = new Int2IntOpenHashMap();
        this.place2HomesAsked.defaultReturnValue(EntitySetting.NPC_GUEST_HOMES_UNASKED);

        // Days
        this.nextDueDay = Double.POSITIVE_INFINITY;
    }

    @Override
    protected void get() {

        // Internal
        this.livingManager = get(LivingManager.class);
        this.npcPlaceBranch = get(NpcPlaceBranch.class);
        this.npcHouseholdBranch = get(NpcHouseholdBranch.class);
        this.npcStayBranch = get(NpcStayBranch.class);
    }

    // Management \\

    void forget() {

        homes.clear();
        home2DueDay.clear();
        place2HomesAsked.clear();
        beginAgain();
    }

    private void beginAgain() {

        home2Guests.clear();
        place2Guests.clear();
        surveyedCount = 0;
        nextDueDay = Double.POSITIVE_INFINITY;
    }

    // Survey \\

    void advance(double day) {

        if (day < surveyedDay)
            beginAgain();

        surveyedDay = day;

        if (day >= nextDueDay)
            surveyDue(day);

        for (int i = 0; i < EntitySetting.NPC_GUEST_HOMES_PER_FRAME && surveyedCount < homes.size(); i++)
            survey(homes.getInt(surveyedCount++), day);
    }

    private void surveyDue(double day) {

        nextDueDay = Double.POSITIVE_INFINITY;

        for (int i = 0; i < surveyedCount; i++) {

            double dueDay = home2DueDay.get(homes.getInt(i));

            if (dueDay <= day)
                survey(homes.getInt(i), day);
            else
                nextDueDay = Math.min(nextDueDay, dueDay);
        }
    }

    private void survey(int home, double day) {

        clearGuests(home);

        int index = npcHouseholdBranch.resolveTenureIndex(home, day);
        double dueDay = npcHouseholdBranch.resolveTenure(home, index).getEnd();

        for (int tenureIndex = index - npcHouseholdBranch.resolveLookback(home); tenureIndex <= index; tenureIndex++)
            for (int child = 0; child < npcHouseholdBranch.resolveTenure(home, tenureIndex).getChildCount(); child++)
                dueDay = Math.min(dueDay, surveyChild(home, tenureIndex, child, day));

        home2DueDay.put(home, dueDay);
        nextDueDay = Math.min(nextDueDay, dueDay);
    }

    private double surveyChild(int home, int tenureIndex, int child, double day) {

        NpcTenureStruct npcTenureStruct = npcHouseholdBranch.resolveTenure(home, tenureIndex);

        if (child == npcTenureStruct.getHeir() || day >= npcTenureStruct.getChildDeathDay(child))
            return Double.POSITIVE_INFINITY;

        if (day < npcTenureStruct.getChildLeaveDay(child))
            return npcTenureStruct.getChildLeaveDay(child);

        NpcStayStruct npcStayStruct = npcStayBranch.resolveStay(
                home, npcHouseholdBranch.resolveDescribedTenure(home, tenureIndex).getChild(child), day);

        if (npcStayStruct.getPlace() != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
            addGuest(new NpcGuestStruct(
                    npcStayStruct.getPlace(), npcStayStruct.getLivingID(), home, tenureIndex, child));

        return npcStayStruct.getEnd();
    }

    // Guests \\

    private void addGuest(NpcGuestStruct npcGuestStruct) {

        ObjectArrayList<NpcGuestStruct> guests = place2Guests.computeIfAbsent(
                npcGuestStruct.getPlace(), place -> new ObjectArrayList<>());
        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        long homeIdentity = npcPlaceTableStruct.getIdentity(npcGuestStruct.getHome());
        int at = guests.size();

        while (at > 0 && npcPlaceTableStruct.getIdentity(guests.get(at - 1).getHome()) > homeIdentity)
            at--;

        guests.add(at, npcGuestStruct);
        home2Guests.computeIfAbsent(npcGuestStruct.getHome(), home -> new ObjectArrayList<>()).add(npcGuestStruct);
    }

    private void clearGuests(int home) {

        ObjectArrayList<NpcGuestStruct> guests = home2Guests.get(home);

        if (guests == null)
            return;

        for (int i = 0; i < guests.size(); i++)
            place2Guests.get(guests.get(i).getPlace()).remove(guests.get(i));

        guests.clear();
    }

    void gather(int place, double day, int capacity, NpcHouseholdStruct npcHouseholdStruct) {

        ObjectArrayList<NpcGuestStruct> guests = place2Guests.get(place);

        if (guests == null)
            return;

        for (int i = 0; i < guests.size() && npcHouseholdStruct.getCount() < capacity; i++) {

            NpcGuestStruct npcGuestStruct = guests.get(i);
            LivingHandle livingHandle = livingManager.getLivingHandleFromLivingID(npcGuestStruct.getLivingID());

            if (livingHandle.getPlace() == LivingPlace.SQUAT && !npcHouseholdBranch.isVacant(place, day))
                continue;

            npcHouseholdStruct.add(
                    npcHouseholdBranch.resolveDescribedTenure(
                            npcGuestStruct.getHome(), npcGuestStruct.getTenureIndex())
                            .getChild(npcGuestStruct.getChild()),
                    livingHandle.getPlace().getRole());
        }
    }

    // Accessible \\

    boolean isReady(int place) {

        int homesAsked = place2HomesAsked.get(place);

        if (homesAsked == EntitySetting.NPC_GUEST_HOMES_UNASKED) {
            homesAsked = ask(place);
            place2HomesAsked.put(place, homesAsked);
        }

        return surveyedCount >= homesAsked;
    }

    private int ask(int place) {

        IntArrayList near = npcHouseholdBranch.resolveNear(place);

        for (int i = 0; i < near.size(); i++) {

            int home = near.getInt(i);

            if (npcPlaceBranch.getPlaces().getKind(home) == NpcPlaceKind.HOME && !home2DueDay.containsKey(home)) {
                home2DueDay.put(home, Double.NEGATIVE_INFINITY);
                homes.add(home);
            }
        }

        return homes.size();
    }
}

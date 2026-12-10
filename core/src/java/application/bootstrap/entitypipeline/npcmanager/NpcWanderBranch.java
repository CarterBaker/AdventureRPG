package application.bootstrap.entitypipeline.npcmanager;

import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.entitypipeline.npc.NpcMind;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class NpcWanderBranch extends BranchPackage {

    /*
     * The wandering mind of an NPC for NpcManager. A calm resident stands idle
     * for a while, then walks toward a point drawn within its wander reach of
     * home, in its home chunk's frame, along the way NpcSteerBranch finds it;
     * it stands again once it is near enough, or once the walk has gone on
     * longer than any walk should, as it does when no way leads there.
     * returnHome() walks a resident whose fight is over back to its spot, and
     * calms it there, standing idle before it wanders again; one that cannot
     * find its way home in NPC_RETURN_MAX_SECONDS calms wherever it stands,
     * still wandering about its spot from there. Like every mind,
     * it only writes what the NPC wants into its input.
     */

    // Internal
    private NpcTableStruct residents;
    private NpcSteerBranch npcSteerBranch;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.residents = get(NpcManager.class).getResidents();
        this.npcSteerBranch = get(NpcSteerBranch.class);
    }

    // Wander \\

    void wander(int resident, float deltaTime) {

        if (!residents.isWalking(resident)) {

            residents.advanceIdle(resident, deltaTime);

            if (residents.getIdleSeconds(resident) <= 0f)
                beginWalk(resident);

            return;
        }

        residents.advanceWalk(resident, deltaTime);

        boolean walking = residents.getWalkSeconds(resident) < EngineSetting.NPC_WALK_MAX_SECONDS
                && npcSteerBranch.steer(
                        resident,
                        residents.getHomeChunkCoordinate(resident),
                        residents.getTargetX(resident),
                        residents.getHomeY(resident),
                        residents.getTargetZ(resident),
                        EngineSetting.NPC_ARRIVE_DISTANCE_BLOCKS,
                        deltaTime);

        if (!walking) {
            residents.beginIdle(resident, drawIdleSeconds());
            return;
        }

        residents.getEntityInstance(resident).getEntityInputHandle().setWalk(true);
    }

    // A resident in talk stands where it is, turned to whoever talks with it
    void attend(int resident) {
        npcSteerBranch.face(residents.getEntityInstance(resident), residents.getTalker(resident));
    }

    // A point drawn evenly over the disc of the resident's wander reach about home
    private void beginWalk(int resident) {

        ThreadLocalRandom random = ThreadLocalRandom.current();
        double angle = random.nextDouble() * Math.PI * 2.0;
        float radius = (float) Math.sqrt(random.nextDouble()) * residents.getNpcHandle(resident).getWanderBlocks();

        residents.beginWalk(
                resident,
                residents.getHomeX(resident) + (float) Math.cos(angle) * radius,
                residents.getHomeZ(resident) + (float) Math.sin(angle) * radius);
    }

    private float drawIdleSeconds() {
        return EngineSetting.NPC_IDLE_MIN_SECONDS + ThreadLocalRandom.current().nextFloat()
                * (EngineSetting.NPC_IDLE_MAX_SECONDS - EngineSetting.NPC_IDLE_MIN_SECONDS);
    }

    // Return \\

    // Back to its spot at an even pace, calmed there — or wherever it stands once the way home has taken too long —
    // and left standing for a while
    void returnHome(int resident, float deltaTime) {

        residents.advanceWalk(resident, deltaTime);

        if (residents.getWalkSeconds(resident) < EngineSetting.NPC_RETURN_MAX_SECONDS && npcSteerBranch.steer(
                resident,
                residents.getHomeChunkCoordinate(resident),
                residents.getHomeX(resident),
                residents.getHomeY(resident),
                residents.getHomeZ(resident),
                EngineSetting.NPC_ARRIVE_DISTANCE_BLOCKS,
                deltaTime))
            return;

        residents.setMind(resident, NpcMind.CALM);
        residents.beginIdle(resident, drawIdleSeconds());
    }
}

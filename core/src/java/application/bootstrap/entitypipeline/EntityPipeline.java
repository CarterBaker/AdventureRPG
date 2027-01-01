package application.bootstrap.entitypipeline;

import application.bootstrap.entitypipeline.activitymanager.ActivityManager;
import application.bootstrap.entitypipeline.animationtreemanager.AnimationTreeManager;
import application.bootstrap.entitypipeline.behaviormanager.BehaviorManager;
import application.bootstrap.entitypipeline.bonecontrolmanager.BoneControlManager;
import application.bootstrap.entitypipeline.entitymanager.EntityManager;
import application.bootstrap.entitypipeline.featuremanager.FeatureManager;
import application.bootstrap.entitypipeline.livingmanager.LivingManager;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.pathfindingmanager.PathfindingManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.entitypipeline.possessionmanager.PossessionManager;
import application.bootstrap.entitypipeline.racemanager.RaceManager;
import application.bootstrap.entitypipeline.remainsmanager.RemainsManager;
import application.bootstrap.entitypipeline.schedulemanager.ScheduleManager;
import application.bootstrap.entitypipeline.speciesmanager.SpeciesManager;
import application.bootstrap.entitypipeline.tripmanager.TripManager;
import engine.root.PipelinePackage;

public class EntityPipeline extends PipelinePackage {

    /*
     * Registers all entity pipeline managers in dependency order.
     * BehaviorManager and EntityManager are registered before PlayerManager
     * since player spawn depends on both being available. FeatureManager,
     * AnimationTreeManager BoneControlManager and SpeciesManager are registered
     * before RaceManager, since every race resolves its species, its default
     * appearance features, each of its genders' animation trees and its rig's
     * controls while it loads, and RaceManager is registered before
     * EntityManager for the same reason — every entity template resolves its
     * race while it loads. PathfindingManager is registered before NpcManager,
     * so the search budget it renews each frame is fresh before any resident
     * asks for a way. PossessionManager, ActivityManager and ScheduleManager are
     * registered before NpcManager in that order, since an activity asks for
     * possessions by their tags, a schedule names the activities it draws and
     * an NPC the schedule its residents keep and the possessions its households
     * keep; PossessionManager also comes before WorldPipeline, whose constructs
     * leave its furnishings to households. LivingManager and TripManager follow
     * ScheduleManager, whose schedules they name, so every way one who has left
     * its home may live and every trip one may make is known before any
     * resident comes into the world. RemainsManager is registered just
     * before NpcManager, whose fallen it takes over. NpcManager is registered
     * last, since every NPC resolves its entity template against EntityManager
     * while it loads.
     */

    // Internal \\

    @Override
    protected void create() {

        create(BehaviorManager.class);
        create(FeatureManager.class);
        create(AnimationTreeManager.class);
        create(BoneControlManager.class);
        create(SpeciesManager.class);
        create(RaceManager.class);
        create(EntityManager.class);
        create(PlayerManager.class);
        create(PathfindingManager.class);
        create(PossessionManager.class);
        create(ActivityManager.class);
        create(ScheduleManager.class);
        create(LivingManager.class);
        create(TripManager.class);
        create(RemainsManager.class);
        create(NpcManager.class);
    }
}

package application.bootstrap.physicspipeline.movementmanager;

import application.bootstrap.combatpipeline.combatmanager.CombatManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.entitypipeline.species.SpeciesHandle;
import application.bootstrap.entitypipeline.species.SpeciesTraceStruct;
import application.bootstrap.entitypipeline.statistics.StatisticsHandle;
import application.bootstrap.lightingpipeline.naturallightmanager.SunWarmthSystem;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.progressionpipeline.damagetypemanager.DamageTypeManager;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.universepipeline.planet.PlanetAtmosphereStruct;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleRiderSystem;
import application.bootstrap.weatherpipeline.weatherpatternmanager.WeatherPatternManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;

class ExposureBranch extends BranchPackage {

    /*
     * Lets the planet around an entity act on its body, once a tick: cold and heat beyond what it bears, air pressed
     * too thin or too thick, and any particle of the air that poisons it, each by how far past its limit it lies and
     * each through the one damage path every blow takes. Cold and heat take time to get into a body and leave it sooner
     * than they came: the stress grows from a few degrees short of the limit, faster the further past it, and only a
     * body full of it is hurt. The sun warms whatever it shines on, so shade is cooler. What an entity wears moves its
     * limits; a player starts from bare skin, everyone else is dressed for where it lives. A body in water feels the
     * water, never colder than freezing nor hotter than boiling, whatever it wears, and draws no poison from the air
     * while its eyes are under. Whoever wears a sealed suit does not feel thin air, though it is no help where air
     * presses too hard, and whoever breathes air of their own draws no poison. The air thins with height as the
     * planet's own does. An entity too far from any grid to have weather feels nothing, and nor does one aboard a ship
     * that holds its own air.
     */

    // Internal
    private CombatManager combatManager;
    private DamageTypeManager damageTypeManager;
    private PlayerManager playerManager;
    private StatManager statManager;
    private SunWarmthSystem sunWarmthSystem;
    private VehicleRiderSystem vehicleRiderSystem;
    private WeatherPatternManager weatherPatternManager;
    private WorldStreamManager worldStreamManager;

    // Scratch
    private Vector3 eyePosition;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.eyePosition = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.combatManager = get(CombatManager.class);
        this.damageTypeManager = get(DamageTypeManager.class);
        this.playerManager = get(PlayerManager.class);
        this.statManager = get(StatManager.class);
        this.sunWarmthSystem = get(SunWarmthSystem.class);
        this.vehicleRiderSystem = get(VehicleRiderSystem.class);
        this.weatherPatternManager = get(WeatherPatternManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    // Update \\

    void update(EntityInstance entityInstance, boolean inWater, boolean eyeSubmerged) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        float held = entityStateHandle.getExposureTickTime() + internal.getDeltaTime();

        if (held < PhysicsSetting.EXPOSURE_TICK_SECONDS) {
            entityStateHandle.setExposureTickTime(held);
            return;
        }

        entityStateHandle.setExposureTickTime(0f);
        expose(entityInstance, inWater, eyeSubmerged);
    }

    private void expose(EntityInstance entityInstance, boolean inWater, boolean eyeSubmerged) {

        GridInstance gridInstance = worldStreamManager.getGridForChunk(
                entityInstance.getWorldPositionStruct().getChunkCoordinate());

        if (gridInstance == null || vehicleRiderSystem.isSheltered(entityInstance))
            return;

        SpeciesHandle speciesHandle = entityInstance.getSpeciesHandle();
        PlanetAtmosphereStruct planetAtmosphereStruct = entityInstance.getWorldHandle().getAtmosphere();
        float altitude = resolveAltitude(entityInstance);

        feelTemperature(entityInstance, gridInstance, inWater);
        feelPressure(
                entityInstance, speciesHandle.getPressureRange(), planetAtmosphereStruct.resolvePressure(altitude));

        if (!eyeSubmerged && entityInstance.getStat(statManager.getAirSupplyStatID()) <= 0f)
            feelPoison(entityInstance, speciesHandle.getPoisonSpeciesTraceStructs(), planetAtmosphereStruct, altitude);
    }

    // Feel \\

    private void feelTemperature(EntityInstance entityInstance, GridInstance gridInstance, boolean inWater) {

        SpeciesHandle speciesHandle = entityInstance.getSpeciesHandle();
        Vector2 temperatureRange = playerManager.isPlayer(entityInstance)
                ? speciesHandle.getUndressedRange() : speciesHandle.getTemperatureRange();
        float coldest = temperatureRange.x
                - (inWater ? 0f : entityInstance.getStat(statManager.getWarmthStatID()));
        float hottest = temperatureRange.y
                + (inWater ? 0f : entityInstance.getStat(statManager.getCoolingStatID()));
        float temperature = weatherPatternManager.resolveTemperatureAt(
                gridInstance, entityInstance.getWorldPositionStruct());

        if (inWater)
            temperature = Math.max(PhysicsSetting.WATER_FREEZING_CELSIUS,
                    Math.min(PhysicsSetting.WATER_BOILING_CELSIUS, temperature));
        else
            temperature += resolveSunWarmth(entityInstance, gridInstance, temperature, coldest, hottest);

        float stress = stress(entityInstance.getStatisticsHandle(), temperature, coldest, hottest);

        if (stress <= -1f)
            hurt(entityInstance, (coldest - temperature) / PhysicsSetting.EXPOSURE_WORST_DEGREES,
                    damageTypeManager.getColdDamageTypeID());
        else if (stress >= 1f)
            hurt(entityInstance, (temperature - hottest) / PhysicsSetting.EXPOSURE_WORST_DEGREES,
                    damageTypeManager.getHeatDamageTypeID());
    }

    private float resolveSunWarmth(
            EntityInstance entityInstance,
            GridInstance gridInstance,
            float temperature,
            float coldest,
            float hottest) {

        boolean cold = temperature < coldest + PhysicsSetting.EXPOSURE_WARNING_DEGREES;
        boolean hot = temperature + sunWarmthSystem.resolveOpenWarmth(gridInstance)
                > hottest - PhysicsSetting.EXPOSURE_WARNING_DEGREES;

        return cold || hot
                ? sunWarmthSystem.resolveWarmth(
                gridInstance,
                entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                entityInstance.getEyePosition(eyePosition))
                : 0f;
    }

    private float stress(StatisticsHandle statisticsHandle, float temperature, float coldest, float hottest) {

        float warning = PhysicsSetting.EXPOSURE_WARNING_DEGREES;
        float target = Math.max(0f, (temperature - hottest) / warning + 1f)
                - Math.max(0f, (coldest - temperature) / warning + 1f);
        float held = statisticsHandle.getThermalStress();
        float seconds = Math.abs(target) > Math.abs(held)
                ? PhysicsSetting.EXPOSURE_STRESS_SECONDS : PhysicsSetting.EXPOSURE_RELIEF_SECONDS;
        float stress = held + (target - held)
                * (1f - (float) Math.exp(-PhysicsSetting.EXPOSURE_TICK_SECONDS / seconds));

        stress = Math.max(-PhysicsSetting.EXPOSURE_STRESS_LIMIT,
                Math.min(PhysicsSetting.EXPOSURE_STRESS_LIMIT, stress));
        statisticsHandle.setThermalStress(stress);

        return stress;
    }

    private void feelPressure(EntityInstance entityInstance, Vector2 pressureRange, float pressure) {
        if (pressure < pressureRange.x
                && entityInstance.getStat(statManager.getSealingStatID()) < PhysicsSetting.EXPOSURE_SEALED)
            hurt(entityInstance, 1f - pressure / pressureRange.x, damageTypeManager.getPressureDamageTypeID());
        else if (pressure > pressureRange.y)
            hurt(entityInstance, 1f - pressureRange.y / pressure, damageTypeManager.getPressureDamageTypeID());
    }

    private void feelPoison(
            EntityInstance entityInstance,
            SpeciesTraceStruct[] poisonSpeciesTraceStructs,
            PlanetAtmosphereStruct planetAtmosphereStruct,
            float altitude) {
        for (int i = 0; i < poisonSpeciesTraceStructs.length; i++) {

            float borne = poisonSpeciesTraceStructs[i].getPartialPressure();
            float felt = planetAtmosphereStruct.resolvePartialPressure(
                    poisonSpeciesTraceStructs[i].getParticleID(), altitude);

            if (felt > borne)
                hurt(entityInstance, 1f - borne / felt, damageTypeManager.getPoisonDamageTypeID());
        }
    }

    private void hurt(EntityInstance entityInstance, float severity, short damageTypeID) {
        combatManager.damageShare(
                entityInstance,
                PhysicsSetting.EXPOSURE_LEAST_SHARE_PER_TICK + (PhysicsSetting.EXPOSURE_WORST_SHARE_PER_TICK
                        - PhysicsSetting.EXPOSURE_LEAST_SHARE_PER_TICK) * Math.max(0f, Math.min(1f, severity)),
                damageTypeID);
    }

    // Accessible \\

    static float resolveAltitude(EntityInstance entityInstance) {
        return entityInstance.getWorldPositionStruct().getPosition().y - WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS;
    }
}

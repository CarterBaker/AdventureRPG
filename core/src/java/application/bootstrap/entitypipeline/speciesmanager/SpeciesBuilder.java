package application.bootstrap.entitypipeline.speciesmanager;

import java.io.File;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.species.SpeciesData;
import application.bootstrap.entitypipeline.species.SpeciesHandle;
import application.bootstrap.entitypipeline.species.SpeciesTraceStruct;
import application.bootstrap.universepipeline.particlemanager.ParticleManager;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.vectors.Vector2;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SpeciesBuilder extends BuilderPackage {

    /*
     * Parses species ARPG files and builds SpeciesHandle instances. Each file
     * lists its species under a "species" array, each named by its "name".
     * "breathes" is the particle its lungs need and the least partial pressure
     * of it, in pascals, they can live on, left out for a body without lungs,
     * and "breathes_water" gives it gills; one with neither never needs
     * breath. "poisons" lists the particles that harm it, each above the most
     * partial pressure it bears, and "temperature" and "pressure" the least
     * and most of each it bears, in degrees Celsius and pascals. "undressed"
     * is the temperature it bears wearing nothing, left out where clothes make
     * no difference.
     * Bootstrap-only.
     */

    // Internal
    private ParticleManager particleManager;
    private SpeciesManager speciesManager;

    // Internal \\

    @Override
    protected void get() {

        this.particleManager = get(ParticleManager.class);
        this.speciesManager = get(SpeciesManager.class);
    }

    // Build \\

    ObjectArrayList<SpeciesHandle> build(File arpgFile) {

        ArpgArrayStruct speciesListArpg = ArpgUtility.validateArray(
                ArpgUtility.loadObject(arpgFile), EntitySetting.SPECIES_KEY_SPECIES);
        ObjectArrayList<SpeciesHandle> speciesHandles = new ObjectArrayList<>();

        for (int i = 0; i < speciesListArpg.size(); i++)
            speciesHandles.add(parseSpecies(speciesListArpg.get(i).getAsObject()));

        return speciesHandles;
    }

    // Parse \\

    private SpeciesHandle parseSpecies(ArpgObjectStruct speciesArpg) {

        String speciesName = ArpgUtility.validateString(speciesArpg, EntitySetting.SPECIES_KEY_NAME);
        short speciesID = speciesManager.registerSpeciesName(speciesName);
        boolean lungs = ArpgUtility.hasObject(speciesArpg, EntitySetting.SPECIES_KEY_BREATHES);
        SpeciesTraceStruct breathSpeciesTraceStruct = lungs
                ? parseTrace(speciesArpg.getAsObject(EntitySetting.SPECIES_KEY_BREATHES),
                EntitySetting.SPECIES_KEY_MIN_PRESSURE)
                : null;
        SpeciesHandle speciesHandle = create(SpeciesHandle.class);

        speciesHandle.constructor(new SpeciesData(
                speciesName,
                speciesID,
                breathSpeciesTraceStruct,
                ArpgUtility.getBoolean(speciesArpg, EntitySetting.SPECIES_KEY_BREATHES_WATER, false),
                parsePoisons(speciesArpg),
                parseRange(speciesArpg, EntitySetting.SPECIES_KEY_TEMPERATURE, speciesName),
                parseRange(
                        speciesArpg,
                        ArpgUtility.hasObject(speciesArpg, EntitySetting.SPECIES_KEY_UNDRESSED)
                                ? EntitySetting.SPECIES_KEY_UNDRESSED : EntitySetting.SPECIES_KEY_TEMPERATURE,
                        speciesName),
                parseRange(speciesArpg, EntitySetting.SPECIES_KEY_PRESSURE, speciesName)));

        return speciesHandle;
    }

    private SpeciesTraceStruct[] parsePoisons(ArpgObjectStruct speciesArpg) {

        if (!ArpgUtility.hasArray(speciesArpg, EntitySetting.SPECIES_KEY_POISONS))
            return new SpeciesTraceStruct[0];

        ArpgArrayStruct poisonsArpg = speciesArpg.getAsArray(EntitySetting.SPECIES_KEY_POISONS);
        SpeciesTraceStruct[] poisonSpeciesTraceStructs = new SpeciesTraceStruct[poisonsArpg.size()];

        for (int i = 0; i < poisonSpeciesTraceStructs.length; i++)
            poisonSpeciesTraceStructs[i] = parseTrace(
                    poisonsArpg.get(i).getAsObject(), EntitySetting.SPECIES_KEY_MAX_PRESSURE);

        return poisonSpeciesTraceStructs;
    }

    private SpeciesTraceStruct parseTrace(ArpgObjectStruct traceArpg, String pressureKey) {
        return new SpeciesTraceStruct(
                particleManager.getParticleIDFromParticleName(
                        ArpgUtility.validateString(traceArpg, EntitySetting.SPECIES_KEY_PARTICLE)),
                ArpgUtility.validateFloat(traceArpg, pressureKey));
    }

    private Vector2 parseRange(ArpgObjectStruct speciesArpg, String key, String speciesName) {

        ArpgObjectStruct rangeArpg = ArpgUtility.validateObject(speciesArpg, key);
        Vector2 range = new Vector2(
                ArpgUtility.validateFloat(rangeArpg, EntitySetting.SPECIES_KEY_MIN),
                ArpgUtility.validateFloat(rangeArpg, EntitySetting.SPECIES_KEY_MAX));

        if (range.y < range.x)
            throwException("Species \"" + speciesName + "\" bears a \"" + key + "\" from " + range.x + " to "
                    + range.y + " — the most must be at least the least");

        return range;
    }
}

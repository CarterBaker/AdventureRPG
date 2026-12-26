package application.bootstrap.universepipeline.substancemanager;

import java.io.File;

import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.particlemanager.ParticleManager;
import application.bootstrap.universepipeline.substance.SubstanceData;
import application.bootstrap.universepipeline.substance.SubstanceHandle;
import application.bootstrap.universepipeline.util.MakeupUtility;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SubstanceBuilder extends BuilderPackage {

    /*
     * Parses substance ARPG files and builds SubstanceHandle instances. Each
     * file lists its substances under a "substances" array, each named by its
     * "name" field with the "display_name" it is shown by, its "density" in
     * tonnes to a cubic meter and the "particles" it is mixed from, each with
     * its share of the weight. Bootstrap-only.
     */

    // Internal
    private ParticleManager particleManager;
    private SubstanceManager substanceManager;

    // Internal \\

    @Override
    protected void get() {

        this.particleManager = get(ParticleManager.class);
        this.substanceManager = get(SubstanceManager.class);
    }

    // Build \\

    ObjectArrayList<SubstanceHandle> build(File arpgFile) {

        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(arpgFile);
        ArpgArrayStruct substanceArray = ArpgUtility.validateArray(rootArpg,
                UniverseSetting.SUBSTANCE_KEY_SUBSTANCES);
        ObjectArrayList<SubstanceHandle> substanceHandles = new ObjectArrayList<>();

        for (int i = 0; i < substanceArray.size(); i++)
            substanceHandles.add(parseSubstance(substanceArray.get(i).getAsObject()));

        return substanceHandles;
    }

    // Parse \\

    private SubstanceHandle parseSubstance(ArpgObjectStruct substanceArpg) {

        String substanceName = ArpgUtility.validateString(substanceArpg, UniverseSetting.SUBSTANCE_KEY_NAME);
        short substanceID = substanceManager.registerSubstanceName(substanceName);
        float density = ArpgUtility.validateFloat(substanceArpg, UniverseSetting.SUBSTANCE_KEY_DENSITY);

        if (density <= 0f)
            throwException("Substance \"" + substanceName + "\" density " + density
                    + " is out of range — must be greater than 0.0");

        ValueMapStruct particlesValueMapStruct = MakeupUtility.parseMakeup(
                substanceArpg, UniverseSetting.SUBSTANCE_KEY_PARTICLES,
                particleManager::getParticleIDFromParticleName, "Substance \"" + substanceName + "\" makeup");
        SubstanceHandle substanceHandle = create(SubstanceHandle.class);

        substanceHandle.constructor(new SubstanceData(
                substanceName,
                substanceID,
                ArpgUtility.getString(substanceArpg, UniverseSetting.SUBSTANCE_KEY_DISPLAY_NAME, substanceName),
                density,
                MakeupUtility.mix(particlesValueMapStruct, this::getAtoms),
                resolveFormula(particlesValueMapStruct)));

        return substanceHandle;
    }

    private ValueMapStruct getAtoms(int particleID) {
        return particleManager.getParticleHandleFromParticleID((short) particleID).getAtoms();
    }

    private String resolveFormula(ValueMapStruct particlesValueMapStruct) {
        return particlesValueMapStruct.size() == 1
                ? particleManager.getParticleHandleFromParticleID(particlesValueMapStruct.getID(0)).getFormula()
                : UniverseSetting.SUBSTANCE_FORMULA_NONE;
    }
}

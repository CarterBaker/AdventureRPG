package application.bootstrap.universepipeline.atommanager;

import java.io.File;

import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.atom.AtomData;
import application.bootstrap.universepipeline.atom.AtomHandle;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class AtomBuilder extends BuilderPackage {

    /*
     * Parses atom ARPG files and builds AtomHandle instances. Each file lists
     * its atoms under an "atoms" array, each named by its "name" with the
     * "mass" of it, in grams per mole. Bootstrap-only.
     */

    // Internal
    private AtomManager atomManager;

    // Internal \\

    @Override
    protected void get() {
        this.atomManager = get(AtomManager.class);
    }

    // Build \\

    ObjectArrayList<AtomHandle> build(File arpgFile) {

        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(arpgFile);
        ArpgArrayStruct atomArray = ArpgUtility.validateArray(rootArpg,
                UniverseSetting.ATOM_KEY_ATOMS);
        ObjectArrayList<AtomHandle> atomHandles = new ObjectArrayList<>();

        for (int i = 0; i < atomArray.size(); i++)
            atomHandles.add(parseAtom(atomArray.get(i).getAsObject()));

        return atomHandles;
    }

    // Parse \\

    private AtomHandle parseAtom(ArpgObjectStruct atomArpg) {

        String atomName = ArpgUtility.validateString(atomArpg, UniverseSetting.ATOM_KEY_NAME);
        short atomID = atomManager.registerAtomName(atomName);
        String symbol = ArpgUtility.validateString(atomArpg, UniverseSetting.ATOM_KEY_SYMBOL);
        float mass = ArpgUtility.validateFloat(atomArpg, UniverseSetting.ATOM_KEY_MASS);

        if (mass <= 0f)
            throwException("Atom \"" + atomName + "\" mass " + mass + " is out of range — must be greater than 0.0");

        AtomHandle atomHandle = create(AtomHandle.class);

        atomHandle.constructor(new AtomData(atomName, atomID, symbol, mass));

        return atomHandle;
    }
}

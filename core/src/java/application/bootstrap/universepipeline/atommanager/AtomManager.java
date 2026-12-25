package application.bootstrap.universepipeline.atommanager;

import application.bootstrap.universepipeline.atom.AtomHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class AtomManager extends ManagerPackage {

    /*
     * Owns the atom palette, the elements everything is made of: every
     * particle of the air is built from them. IDs are assigned in registration
     * order, and a name declared twice is rejected.
     */

    // Palette
    private Object2IntOpenHashMap<String> atomName2AtomID;
    private ObjectArrayList<AtomHandle> atomID2AtomHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.atomName2AtomID = RegistryUtility.createNameIndex();
        this.atomID2AtomHandle = RegistryUtility.createPalette();
        create(AtomLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerAtomName(String atomName) {
        return (short) RegistryUtility.registerID(
                atomName2AtomID, atomID2AtomHandle, atomName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addAtomHandle(AtomHandle atomHandle) {

        short atomID = atomHandle.getAtomID();

        if (atomID2AtomHandle.get(atomID) != null)
            throwException("Duplicate atom name: '" + atomHandle.getAtomName()
                    + "' is declared more than once — every atom name must be unique");

        atomID2AtomHandle.set(atomID, atomHandle);
    }

    // Accessible \\

    public boolean hasAtom(String atomName) {
        return RegistryUtility.getHandle(
                atomName2AtomID, atomID2AtomHandle, atomName) != null;
    }

    public short getAtomIDFromAtomName(String atomName) {

        if (!hasAtom(atomName) && internalLoader != null)
            ((AtomLoader) internalLoader).request(atomName);

        if (!hasAtom(atomName))
            throwException("Atom not found after load: \"" + atomName + "\"");

        return (short) atomName2AtomID.getInt(atomName);
    }

    public AtomHandle getAtomHandleFromAtomID(short atomID) {

        AtomHandle atomHandle = RegistryUtility.getHandle(atomID2AtomHandle, atomID);

        if (atomHandle == null)
            throwException("Atom ID not found: " + atomID);

        return atomHandle;
    }
}

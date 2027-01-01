package application.bootstrap.entitypipeline.progression;

import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import engine.root.HandlePackage;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NourishmentHandle extends HandlePackage {

    /*
     * Per-being food and drink still doing it good: every serving it had, by the item it was, and the seconds since.
     * The revision counts every change to what they lend its stats. Only ProgressionManager changes it. Lives on
     * EntityInstance.
     */

    // Servings
    private ObjectArrayList<ItemDefinitionHandle> servings;
    private FloatArrayList ages;

    // Revision
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Servings
        this.servings = new ObjectArrayList<>();
        this.ages = new FloatArrayList();
    }

    // Management \\

    public void reset() {

        servings.clear();
        ages.clear();
        markChanged();
    }

    public void add(ItemDefinitionHandle itemDefinitionHandle, float age) {

        servings.add(itemDefinitionHandle);
        ages.add(age);
        markChanged();
    }

    public void remove(int index) {

        servings.remove(index);
        ages.removeFloat(index);
        markChanged();
    }

    public void setAge(int index, float age) {
        ages.set(index, age);
    }

    public void markChanged() {
        revision++;
    }

    // Accessible \\

    public int getServingCount() {
        return servings.size();
    }

    public ItemDefinitionHandle getServing(int index) {
        return servings.get(index);
    }

    public float getAge(int index) {
        return ages.getFloat(index);
    }

    public int getRevision() {
        return revision;
    }
}

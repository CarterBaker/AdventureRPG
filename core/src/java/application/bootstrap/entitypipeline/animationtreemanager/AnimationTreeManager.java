package application.bootstrap.entitypipeline.animationtreemanager;

import java.io.File;

import application.bootstrap.entitypipeline.animationtree.AnimationTreeHandle;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

public class AnimationTreeManager extends ManagerPackage {

    /*
     * Owns the animation tree palette for the engine lifetime. A tree is the
     * ARPG graph between an entity's movement state and the clips it plays
     * — which node each state enters, how nodes blend, and which bones each
     * layer touches. Runtime playback lives on each entity's
     * AnimationStateHandle, never here. Auto-triggers an on-demand load via
     * AnimationTreeLoader on a name-based cache miss.
     */

    // Palette
    private Object2ObjectOpenHashMap<String, AnimationTreeHandle> treeName2AnimationTreeHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.treeName2AnimationTreeHandle = new Object2ObjectOpenHashMap<>();
        create(AnimationTreeLoader.class);
    }

    // Management \\

    void addAnimationTree(AnimationTreeHandle animationTreeHandle) {
        treeName2AnimationTreeHandle.put(animationTreeHandle.getTreeName(), animationTreeHandle);
    }

    // On-Demand \\

    public void addAnimationTreeFile(String name, File file) {
        ((AnimationTreeLoader) internalLoader).registerFile(name, file);
    }

    // Preview \\

    public AnimationTreeHandle buildPreviewTree(String treeName, ArpgObjectStruct treeArpg) {
        return ((AnimationTreeLoader) internalLoader).buildPreview(treeName, treeArpg);
    }

    // Accessible \\

    public boolean hasAnimationTree(String treeName) {
        return treeName2AnimationTreeHandle.containsKey(treeName);
    }

    public AnimationTreeHandle getAnimationTreeHandleFromTreeName(String treeName) {

        AnimationTreeHandle animationTreeHandle = treeName2AnimationTreeHandle.get(treeName);

        if (animationTreeHandle == null) {
            ((AnimationTreeLoader) internalLoader).request(treeName);
            animationTreeHandle = treeName2AnimationTreeHandle.get(treeName);
        }

        if (animationTreeHandle == null)
            throwException("Animation tree could not be loaded: \"" + treeName + "\"");

        return animationTreeHandle;
    }
}

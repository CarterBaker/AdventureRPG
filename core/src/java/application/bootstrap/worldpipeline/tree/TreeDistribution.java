package application.bootstrap.worldpipeline.tree;

public enum TreeDistribution {

    /*
     * How a biome spreads one kind of tree across its ground, named in lower
     * case by biome data. Every pattern is a pure function of the world seed,
     * the tree and the place, so neighbouring chunks agree on every tree.
     */

    SCATTERED,
    CLUSTERED,
    FIELD
}

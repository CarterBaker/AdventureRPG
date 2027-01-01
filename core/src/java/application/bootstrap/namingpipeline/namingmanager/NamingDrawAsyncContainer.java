package application.bootstrap.namingpipeline.namingmanager;

import application.bootstrap.namingpipeline.NamingSetting;
import engine.root.AsyncContainerPackage;

class NamingDrawAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for one name being drawn: the text so far and the seed the next choice is made with.
     */

    // Scratch
    StringBuilder stringBuilder;
    long seed;

    // Internal \\

    @Override
    protected void create() {
        this.stringBuilder = new StringBuilder(NamingSetting.NAMING_TEXT_CAPACITY);
    }
}

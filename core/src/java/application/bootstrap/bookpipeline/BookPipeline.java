package application.bootstrap.bookpipeline;

import application.bootstrap.bookpipeline.bookmanager.BookManager;
import engine.root.PipelinePackage;

public class BookPipeline extends PipelinePackage {

    /*
     * Registers the book pipeline: the whole texts of the books people can read, and how far each reader has come in
     * them. The pipeline is created before the item pipeline, whose items name the book they are.
     */

    // Internal \\

    @Override
    protected void create() {
        create(BookManager.class);
    }
}

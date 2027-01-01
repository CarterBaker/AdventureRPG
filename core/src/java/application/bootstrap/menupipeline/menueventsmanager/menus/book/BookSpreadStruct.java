package application.bootstrap.menupipeline.menueventsmanager.menus.book;

import application.bootstrap.menupipeline.font.TextFlowStruct;
import engine.root.StructPackage;

class BookSpreadStruct extends StructPackage {

    /*
     * What two facing pages show: the text set in lines they come from and which of its pages the left one is, what
     * stands at their feet, whether the right one lists the contents, the number of the sheet either is on, by which
     * its paper is told from every other, and how much of the book lies before them.
     */

    // Pages
    TextFlowStruct textFlowStruct;
    int page;
    boolean contents;

    // Feet
    String sectionTitle;
    String progress;

    // Paper
    float leftSheet;
    float rightSheet;
    float shareRead;

    // Management \\

    void set(BookSpreadStruct bookSpreadStruct) {

        this.textFlowStruct = bookSpreadStruct.textFlowStruct;
        this.page = bookSpreadStruct.page;
        this.contents = bookSpreadStruct.contents;
        this.sectionTitle = bookSpreadStruct.sectionTitle;
        this.progress = bookSpreadStruct.progress;
        this.leftSheet = bookSpreadStruct.leftSheet;
        this.rightSheet = bookSpreadStruct.rightSheet;
        this.shareRead = bookSpreadStruct.shareRead;
    }
}

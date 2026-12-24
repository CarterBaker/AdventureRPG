package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.layout.LayoutStepStruct;

interface SettlementStep {

    /*
     * One layout part's formula: runs one step of a settlement's plan into
     * the scratch it is being planned in, by the step's own settings.
     */

    void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct);
}

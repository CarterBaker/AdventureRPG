package application.bootstrap.furnishingpipeline.fillingmanager;

import application.bootstrap.furnishingpipeline.FurnishingSetting;
import application.bootstrap.furnishingpipeline.filling.FillingHandle;
import application.bootstrap.furnishingpipeline.filling.FillingLayoutStruct;
import application.bootstrap.furnishingpipeline.filling.FillingLineStruct;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemSurfaceStruct;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.RandomUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class FillingLayoutBranch extends BranchPackage {

    /*
     * Lays a filling out over a piece of furniture, on any thread, for FillingManager. Each surface of the furniture is
     * filled by every line that goes on its kind, in turn, each thing taking a rectangle nothing else on it has, in the
     * furniture's own sub-voxels; what will not fit is left out. Things stand as they are modelled, facing as the
     * furniture does unless their line turns them, save that what has a spine stands on end on a board. Every roll is
     * hashed from the seed given, the surface, the line and the thing, and for a line that is renewed from how many
     * times it has been, each place on a day of its own, so the same place on the same day always holds the same
     * things. Each is then turned and moved to where the furniture stands.
     */

    // Internal
    private FurnishingManager furnishingManager;
    private ItemRotationBufferSystem itemRotationBufferSystem;

    // Internal \\

    @Override
    protected void get() {

        this.furnishingManager = get(FurnishingManager.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
    }

    // Lay Out \\

    void layOut(
            FillingHandle fillingHandle,
            ItemDefinitionHandle hostItemDefinitionHandle,
            ArchitectureHandle architectureHandle,
            int orientation,
            int cornerX,
            int cornerY,
            int cornerZ,
            long seed,
            double day,
            FillingLayoutStruct fillingLayoutStruct) {

        if (!itemRotationBufferSystem.isUpright(orientation))
            return;

        ObjectArrayList<ItemSurfaceStruct> surfaces = hostItemDefinitionHandle.getSurfaces();
        ObjectArrayList<FillingLineStruct> lines = fillingHandle.getLines();
        int[] origin = fillingLayoutStruct.getOrigin();

        origin[EngineSetting.AXIS_X] = cornerX;
        origin[EngineSetting.AXIS_Y] = cornerY;
        origin[EngineSetting.AXIS_Z] = cornerZ;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
            origin[axis] -= itemRotationBufferSystem.rotateCell(orientation, axis, 0, 0, 0);

        for (int surface = 0; surface < surfaces.size(); surface++) {

            fillingLayoutStruct.clearClaims();

            for (int line = 0; line < lines.size(); line++)
                if (lines.get(line).goesOn(surfaces.get(surface).getKind()))
                    layLine(
                            lines.get(line), surfaces.get(surface), architectureHandle, orientation,
                            RandomUtility.mix64(BiomeFieldUtility.hashCell(seed, surface, line)), day,
                            fillingLayoutStruct);
        }
    }

    private void layLine(
            FillingLineStruct fillingLineStruct,
            ItemSurfaceStruct itemSurfaceStruct,
            ArchitectureHandle architectureHandle,
            int hostOrientation,
            long seed,
            double day,
            FillingLayoutStruct fillingLayoutStruct) {

        double renewDay = Double.POSITIVE_INFINITY;
        long lineSeed = seed;

        if (fillingLineStruct.renews()) {

            double period = fillingLineStruct.getRenewsDays();
            double phase = roll(seed, FurnishingSetting.FILLING_ROLL_PHASE, 0) * period;
            double renewals = Math.floor((day + phase) / period);

            renewDay = (renewals + 1.0) * period - phase;
            lineSeed = RandomUtility.mix64(seed ^ (long) renewals);
        }

        if (roll(lineSeed, FurnishingSetting.FILLING_ROLL_CHANCE, 0) >= fillingLineStruct.getChance())
            return;

        int count = fillingLineStruct.getMinCount() + (int) (roll(lineSeed, FurnishingSetting.FILLING_ROLL_COUNT, 0)
                * (fillingLineStruct.getMaxCount() - fillingLineStruct.getMinCount() + 1));

        switch (fillingLineStruct.getArrangement()) {
            case ROW -> layRow(
                    fillingLineStruct, itemSurfaceStruct, architectureHandle, hostOrientation, lineSeed, renewDay,
                    count, fillingLayoutStruct);
            case SPREAD -> laySpread(
                    fillingLineStruct, itemSurfaceStruct, architectureHandle, hostOrientation, lineSeed, renewDay,
                    count, fillingLayoutStruct);
            case SCATTER -> layScatter(
                    fillingLineStruct, itemSurfaceStruct, architectureHandle, hostOrientation, lineSeed, renewDay,
                    count, fillingLayoutStruct);
            case STACK -> layStack(
                    fillingLineStruct, itemSurfaceStruct, architectureHandle, hostOrientation, lineSeed, renewDay,
                    count, fillingLayoutStruct);
        }
    }

    // Arrangements \\

    private void layRow(
            FillingLineStruct fillingLineStruct,
            ItemSurfaceStruct itemSurfaceStruct,
            ArchitectureHandle architectureHandle,
            int hostOrientation,
            long seed,
            double renewDay,
            int count,
            FillingLayoutStruct fillingLayoutStruct) {

        int lengthAxis = itemSurfaceStruct.getLengthAxis();
        int lengthRoom = itemSurfaceStruct.getSize(lengthAxis);
        int depthRoom = itemSurfaceStruct.getSize(itemSurfaceStruct.getDepthAxis());
        boolean mirrored = roll(seed, FurnishingSetting.FILLING_ROLL_SIDE, 0) < EngineSetting.HALF;
        int used = 0;

        for (int thing = 0; thing < count; thing++) {

            ItemDefinitionHandle itemDefinitionHandle = draw(fillingLineStruct, architectureHandle, seed, thing);
            int orientation = resolvePose(
                    itemDefinitionHandle, itemSurfaceStruct, fillingLineStruct, seed, thing,
                    itemSurfaceStruct.isBoard());

            if (orientation == EngineSetting.INDEX_NOT_FOUND)
                continue;

            int lengthSize = getExtent(itemDefinitionHandle, orientation, lengthAxis);
            int depthSize = getExtent(itemDefinitionHandle, orientation, itemSurfaceStruct.getDepthAxis());
            int depth = (depthRoom - depthSize) >> 1;
            int from = used;

            while (from + lengthSize <= lengthRoom && !fillingLayoutStruct.isClear(
                    mirrored ? lengthRoom - from - lengthSize : from, depth, lengthSize, depthSize))
                from++;

            if (from + lengthSize > lengthRoom)
                continue;

            set(
                    itemDefinitionHandle, orientation, itemSurfaceStruct, hostOrientation,
                    mirrored ? lengthRoom - from - lengthSize : from, depth, 0, renewDay, fillingLayoutStruct);
            used = from + lengthSize + fillingLineStruct.getGap();
        }
    }

    private void laySpread(
            FillingLineStruct fillingLineStruct,
            ItemSurfaceStruct itemSurfaceStruct,
            ArchitectureHandle architectureHandle,
            int hostOrientation,
            long seed,
            double renewDay,
            int count,
            FillingLayoutStruct fillingLayoutStruct) {

        int lengthAxis = itemSurfaceStruct.getLengthAxis();
        int depthAxis = itemSurfaceStruct.getDepthAxis();
        int rows = fillingLineStruct.getRows();

        for (int thing = 0; thing < count * rows; thing++) {

            ItemDefinitionHandle itemDefinitionHandle = draw(fillingLineStruct, architectureHandle, seed, thing);
            int orientation = resolvePose(
                    itemDefinitionHandle, itemSurfaceStruct, fillingLineStruct, seed, thing,
                    itemSurfaceStruct.isBoard());

            if (orientation == EngineSetting.INDEX_NOT_FOUND)
                continue;

            int lengthSize = getExtent(itemDefinitionHandle, orientation, lengthAxis);
            int depthSize = getExtent(itemDefinitionHandle, orientation, depthAxis);

            setIfClear(
                    itemDefinitionHandle, orientation, itemSurfaceStruct, hostOrientation,
                    resolveShare(itemSurfaceStruct.getSize(lengthAxis), lengthSize, thing % count, count),
                    resolveShare(itemSurfaceStruct.getSize(depthAxis), depthSize, thing / count, rows), lengthSize,
                    depthSize, renewDay, fillingLayoutStruct);
        }
    }

    private static int resolveShare(int room, int size, int share, int shares) {
        return Math.clamp((EngineSetting.HALVES_PER_WHOLE * share + 1) * room
                / (EngineSetting.HALVES_PER_WHOLE * shares)
                - size / EngineSetting.HALVES_PER_WHOLE, 0, room - size);
    }

    private void layScatter(
            FillingLineStruct fillingLineStruct,
            ItemSurfaceStruct itemSurfaceStruct,
            ArchitectureHandle architectureHandle,
            int hostOrientation,
            long seed,
            double renewDay,
            int count,
            FillingLayoutStruct fillingLayoutStruct) {
        for (int thing = 0; thing < count; thing++) {

            ItemDefinitionHandle itemDefinitionHandle = draw(fillingLineStruct, architectureHandle, seed, thing);
            int orientation = resolvePose(
                    itemDefinitionHandle, itemSurfaceStruct, fillingLineStruct, seed, thing,
                    itemSurfaceStruct.isBoard());

            if (orientation != EngineSetting.INDEX_NOT_FOUND)
                scatter(
                        itemDefinitionHandle, orientation, itemSurfaceStruct, hostOrientation, seed, thing, renewDay,
                        fillingLayoutStruct);
        }
    }

    private boolean scatter(
            ItemDefinitionHandle itemDefinitionHandle,
            int orientation,
            ItemSurfaceStruct itemSurfaceStruct,
            int hostOrientation,
            long seed,
            int thing,
            double renewDay,
            FillingLayoutStruct fillingLayoutStruct) {

        int lengthSize = getExtent(itemDefinitionHandle, orientation, itemSurfaceStruct.getLengthAxis());
        int depthSize = getExtent(itemDefinitionHandle, orientation, itemSurfaceStruct.getDepthAxis());
        int lengthSpots = itemSurfaceStruct.getSize(itemSurfaceStruct.getLengthAxis()) - lengthSize + 1;
        int depthSpots = itemSurfaceStruct.getSize(itemSurfaceStruct.getDepthAxis()) - depthSize + 1;

        for (int tried = 0; tried < FurnishingSetting.FILLING_SCATTER_TRIES; tried++) {

            int spot = thing * FurnishingSetting.FILLING_SCATTER_TRIES + tried;

            if (setIfClear(
                    itemDefinitionHandle, orientation, itemSurfaceStruct, hostOrientation,
                    (int) (roll(seed, FurnishingSetting.FILLING_ROLL_LENGTH, spot) * lengthSpots),
                    (int) (roll(seed, FurnishingSetting.FILLING_ROLL_DEPTH, spot) * depthSpots), lengthSize, depthSize,
                    renewDay, fillingLayoutStruct))
                return true;
        }

        return false;
    }

    private void layStack(
            FillingLineStruct fillingLineStruct,
            ItemSurfaceStruct itemSurfaceStruct,
            ArchitectureHandle architectureHandle,
            int hostOrientation,
            long seed,
            double renewDay,
            int count,
            FillingLayoutStruct fillingLayoutStruct) {

        int lengthAxis = itemSurfaceStruct.getLengthAxis();
        int depthAxis = itemSurfaceStruct.getDepthAxis();
        int height = 0;
        int length = 0;
        int depth = 0;
        int lengthSize = 0;
        int depthSize = 0;

        for (int thing = 0; thing < count; thing++) {

            ItemDefinitionHandle itemDefinitionHandle = draw(fillingLineStruct, architectureHandle, seed, thing);
            int orientation = resolvePose(
                    itemDefinitionHandle, itemSurfaceStruct, fillingLineStruct, seed, thing, false);

            if (orientation == EngineSetting.INDEX_NOT_FOUND)
                continue;

            if (height == 0) {

                if (!scatter(
                        itemDefinitionHandle, orientation, itemSurfaceStruct, hostOrientation, seed, thing, renewDay,
                        fillingLayoutStruct))
                    return;

                length = fillingLayoutStruct.getLastLength();
                depth = fillingLayoutStruct.getLastDepth();
                lengthSize = getExtent(itemDefinitionHandle, orientation, lengthAxis);
                depthSize = getExtent(itemDefinitionHandle, orientation, depthAxis);
                height = getExtent(itemDefinitionHandle, orientation, EngineSetting.AXIS_Y);
                continue;
            }

            int lengthSlack = lengthSize - getExtent(itemDefinitionHandle, orientation, lengthAxis);
            int depthSlack = depthSize - getExtent(itemDefinitionHandle, orientation, depthAxis);
            int top = height + getExtent(itemDefinitionHandle, orientation, EngineSetting.AXIS_Y);

            if (lengthSlack < 0 || depthSlack < 0 || top > itemSurfaceStruct.getSizeY())
                continue;

            set(
                    itemDefinitionHandle, orientation, itemSurfaceStruct, hostOrientation, length + (lengthSlack >> 1),
                    depth + (depthSlack >> 1), height, renewDay, fillingLayoutStruct);
            height = top;
        }
    }

    // Things \\

    private ItemDefinitionHandle draw(
            FillingLineStruct fillingLineStruct,
            ArchitectureHandle architectureHandle,
            long seed,
            int thing) {
        return furnishingManager.drawItem(
                architectureHandle, fillingLineStruct.getFurnishingID(),
                roll(seed, FurnishingSetting.FILLING_ROLL_ITEM, thing));
    }

    private int resolvePose(
            ItemDefinitionHandle itemDefinitionHandle,
            ItemSurfaceStruct itemSurfaceStruct,
            FillingLineStruct fillingLineStruct,
            long seed,
            int thing,
            boolean onEnd) {

        int upright = WorldSetting.DEFAULT_BLOCK_ORIENTATION;

        if (onEnd && itemDefinitionHandle.isSpined()) {

            int standing = itemRotationBufferSystem.getSpineOrientation(upright);

            if (fits(itemDefinitionHandle, standing, itemSurfaceStruct))
                return standing;
        }

        int turn = fillingLineStruct.isTurned()
                ? (int) (roll(seed, FurnishingSetting.FILLING_ROLL_TURN, thing) * EngineSetting.QUARTERS_PER_TURN)
                : 0;

        for (int tried = 0; tried < EngineSetting.HALVES_PER_WHOLE; tried++) {

            int orientation = itemRotationBufferSystem.turnOrientation(upright, turn + tried);

            if (fits(itemDefinitionHandle, orientation, itemSurfaceStruct))
                return orientation;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private boolean fits(
            ItemDefinitionHandle itemDefinitionHandle,
            int orientation,
            ItemSurfaceStruct itemSurfaceStruct) {

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
            if (getExtent(itemDefinitionHandle, orientation, axis) > itemSurfaceStruct.getSize(axis))
                return false;

        return true;
    }

    private int getExtent(ItemDefinitionHandle itemDefinitionHandle, int orientation, int axis) {
        return itemRotationBufferSystem.getShapeExtent(itemDefinitionHandle.getShape(), orientation, axis);
    }

    private boolean setIfClear(
            ItemDefinitionHandle itemDefinitionHandle,
            int orientation,
            ItemSurfaceStruct itemSurfaceStruct,
            int hostOrientation,
            int length,
            int depth,
            int lengthSize,
            int depthSize,
            double renewDay,
            FillingLayoutStruct fillingLayoutStruct) {

        if (!fillingLayoutStruct.isClear(length, depth, lengthSize, depthSize))
            return false;

        set(
                itemDefinitionHandle, orientation, itemSurfaceStruct, hostOrientation, length, depth, 0, renewDay,
                fillingLayoutStruct);

        return true;
    }

    private void set(
            ItemDefinitionHandle itemDefinitionHandle,
            int orientation,
            ItemSurfaceStruct itemSurfaceStruct,
            int hostOrientation,
            int length,
            int depth,
            int height,
            double renewDay,
            FillingLayoutStruct fillingLayoutStruct) {

        ItemShapeStruct itemShapeStruct = itemDefinitionHandle.getShape();
        boolean alongX = itemSurfaceStruct.getLengthAxis() == EngineSetting.AXIS_X;
        int[] origin = fillingLayoutStruct.getOrigin();
        int modelX = itemSurfaceStruct.getMinX() + (alongX ? length : depth)
                - itemRotationBufferSystem.getShapeMin(itemShapeStruct, orientation, EngineSetting.AXIS_X);
        int modelY = itemSurfaceStruct.getMinY() + height
                - itemRotationBufferSystem.getShapeMin(itemShapeStruct, orientation, EngineSetting.AXIS_Y);
        int modelZ = itemSurfaceStruct.getMinZ() + (alongX ? depth : length)
                - itemRotationBufferSystem.getShapeMin(itemShapeStruct, orientation, EngineSetting.AXIS_Z);

        fillingLayoutStruct.claim(
                length, depth, getExtent(itemDefinitionHandle, orientation, itemSurfaceStruct.getLengthAxis()),
                getExtent(itemDefinitionHandle, orientation, itemSurfaceStruct.getDepthAxis()));
        fillingLayoutStruct.add(
                itemDefinitionHandle,
                origin[EngineSetting.AXIS_X] + itemRotationBufferSystem.rotateCell(
                        hostOrientation, EngineSetting.AXIS_X, modelX, modelY, modelZ),
                origin[EngineSetting.AXIS_Y] + itemRotationBufferSystem.rotateCell(
                        hostOrientation, EngineSetting.AXIS_Y, modelX, modelY, modelZ),
                origin[EngineSetting.AXIS_Z] + itemRotationBufferSystem.rotateCell(
                        hostOrientation, EngineSetting.AXIS_Z, modelX, modelY, modelZ),
                itemRotationBufferSystem.turnOrientation(
                        orientation, hostOrientation % EngineSetting.QUARTERS_PER_TURN),
                renewDay);
    }

    // Utility \\

    private static float roll(long seed, int kind, int index) {
        return BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(seed, kind, index));
    }
}

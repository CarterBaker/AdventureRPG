package application.bootstrap.itempipeline.util;

import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.itemdefinition.ContainerSpaceStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.menupipeline.element.ElementInstance;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Int;

public class InventoryViewUtility extends EngineUtility {

    /*
     * The inventory's single set of transforms, shared by picking and
     * rendering. In its panel every container stands on its own floor, seen
     * through the panel's own camera looking down into it and framed to fill
     * the panel; a window point is unprojected through the inverse of both
     * into a container-space ray. A container opened where it lies is also
     * placed in the world, where only a space inside its own model is ever
     * drawn. Equipment icons still use a flat window projection.
     */

    // Projection \\

    public static void composeProjection(float width, float height, Matrix4 out) {
        out.set(
                EngineSetting.CLIP_SPACE_SPAN / Math.max(1f, width), 0, 0, -1,
                0, EngineSetting.CLIP_SPACE_SPAN / Math.max(1f, height), 0, -1,
                0, 0, -1f / ItemSetting.INVENTORY_DEPTH_RANGE, 0,
                0, 0, 0, 1);
    }

    // Container Space \\

    public static void composeContainerMatrix(float yawDegrees, ContainerInstance containerInstance, Matrix4 out) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        double yaw = Math.toRadians(yawDegrees);
        float cosYaw = (float) Math.cos(yaw) * scale;
        float sinYaw = (float) Math.sin(yaw) * scale;

        out.set(
                cosYaw, 0, sinYaw, 0,
                0, scale, 0, 0,
                -sinYaw, 0, cosYaw, 0,
                0, 0, 0, 1)
                .multiply(
                        1, 0, 0, -containerInstance.getSizeX() * EngineSetting.HALF,
                        0, 1, 0, 0,
                        0, 0, 1, -containerInstance.getSizeZ() * EngineSetting.HALF,
                        0, 0, 0, 1);
    }

    public static void composePanelViewProjection(
            ElementInstance areaElementInstance,
            ContainerInstance containerInstance,
            float pitchDegrees,
            float zoom,
            float width,
            float height,
            Matrix4 out) {

        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        float sizeX = containerInstance.getSizeX() / resolution;
        float sizeY = containerInstance.getSizeY() / resolution;
        float sizeZ = containerInstance.getSizeZ() / resolution;
        float radius = (float) Math.sqrt(sizeX * sizeX + sizeY * sizeY + sizeZ * sizeZ) * EngineSetting.HALF;
        float centerY = sizeY * EngineSetting.HALF;

        float windowWidth = Math.max(1f, width);
        float windowHeight = Math.max(1f, height);
        float aspect = windowWidth / windowHeight;
        float tanHalfFov =
                (float) Math.tan(Math.toRadians(ItemSetting.INVENTORY_VIEW_FOV_DEGREES) * EngineSetting.HALF_DOUBLE);
        float areaExtent = Math.min(
                areaElementInstance.getComputedH() / windowHeight,
                areaElementInstance.getComputedW() / windowWidth * aspect);
        float distance = radius / (tanHalfFov * Math.max(areaExtent, Float.MIN_NORMAL)
                * ItemSetting.INVENTORY_VIEW_FILL * zoom);

        float near = Math.max(ItemSetting.INVENTORY_VIEW_NEAR_MIN,
                distance - radius * ItemSetting.INVENTORY_VIEW_DEPTH_MARGIN);
        float far = distance + radius * ItemSetting.INVENTORY_VIEW_DEPTH_MARGIN;
        float focal = 1f / tanHalfFov;

        double pitch = Math.toRadians(pitchDegrees);
        float cosPitch = (float) Math.cos(pitch);
        float sinPitch = (float) Math.sin(pitch);

        float centerX = areaElementInstance.getComputedLeft() + areaElementInstance.getComputedW() * EngineSetting.HALF;
        float shiftX = centerX / windowWidth * EngineSetting.CLIP_SPACE_SPAN - 1f;
        float centerTop = areaElementInstance.getComputedTop()
                + areaElementInstance.getComputedH() * EngineSetting.HALF;
        float shiftY = centerTop / windowHeight * EngineSetting.CLIP_SPACE_SPAN - 1f;

        out.set(
                1, 0, 0, shiftX,
                0, 1, 0, shiftY,
                0, 0, 1, 0,
                0, 0, 0, 1)
                .multiply(
                        focal / aspect, 0, 0, 0,
                        0, focal, 0, 0,
                        0, 0, (far + near) / (near - far), EngineSetting.CLIP_SPACE_SPAN * far * near / (near - far),
                        0, 0, -1, 0)
                .multiply(
                        1, 0, 0, 0,
                        0, cosPitch, -sinPitch, -cosPitch * centerY,
                        0, sinPitch, cosPitch, -sinPitch * centerY - distance,
                        0, 0, 0, 1);
    }

    public static void composeWorldContainerMatrix(
            Matrix4 itemMatrix,
            ItemDefinitionHandle itemDefinitionHandle,
            Matrix4 out) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        Vector3Int offset = itemDefinitionHandle.getContainerSpace().getOffset();

        out.set(itemMatrix).multiply(
                scale, 0, 0, offset.x * scale,
                0, scale, 0, offset.y * scale,
                0, 0, scale, offset.z * scale,
                0, 0, 0, 1);
    }

    public static void composeShellMatrix(
            Matrix4 containerMatrix,
            ItemDefinitionHandle itemDefinitionHandle,
            Matrix4 out) {

        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        ContainerSpaceStruct containerSpaceStruct = itemDefinitionHandle.getContainerSpace();

        out.set(containerMatrix);

        if (!containerSpaceStruct.isPocket())
            out.multiply(
                    1, 0, 0, -containerSpaceStruct.getOffset().x,
                    0, 1, 0, -containerSpaceStruct.getOffset().y,
                    0, 0, 1, -containerSpaceStruct.getOffset().z,
                    0, 0, 0, 1);

        out.multiply(
                resolution, 0, 0, 0,
                0, resolution, 0, 0,
                0, 0, resolution, 0,
                0, 0, 0, 1);
    }

    public static void composeItemMatrix(
            Matrix4 containerMatrix,
            ItemShapeStruct itemShapeStruct,
            int x,
            int y,
            int z,
            int rotation,
            Matrix4 out,
            Matrix4 scratch) {

        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        itemShapeStruct.composeRotation(scratch, rotation).multiply(
                resolution, 0, 0, -itemShapeStruct.getOffsetX(),
                0, resolution, 0, -itemShapeStruct.getOffsetY(),
                0, 0, resolution, -itemShapeStruct.getOffsetZ(),
                0, 0, 0, 1);

        out.set(containerMatrix)
                .multiply(
                        1, 0, 0, x,
                        0, 1, 0, y,
                        0, 0, 1, z,
                        0, 0, 0, 1)
                .multiply(scratch);
    }

    // Icon \\

    public static void composeIconMatrix(
            float centerX,
            float centerY,
            float size,
            ItemShapeStruct itemShapeStruct,
            Matrix4 out) {
        composeIconMatrix(
                centerX,
                centerY,
                size,
                itemShapeStruct.getOffsetX(),
                itemShapeStruct.getOffsetY(),
                itemShapeStruct.getOffsetZ(),
                itemShapeStruct.getSizeX(),
                itemShapeStruct.getSizeY(),
                itemShapeStruct.getSizeZ(),
                out);
    }

    public static void composeIconMatrix(
            float centerX,
            float centerY,
            float size,
            int minX,
            int minY,
            int minZ,
            int sizeX,
            int sizeY,
            int sizeZ,
            Matrix4 out) {

        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        float extent = (float) Math.sqrt(sizeX * sizeX + sizeY * sizeY + sizeZ * sizeZ) / resolution;

        composeTurn(
                out,
                ItemSetting.INVENTORY_ICON_PITCH_DEGREES,
                ItemSetting.INVENTORY_ICON_YAW_DEGREES,
                size * ItemSetting.INVENTORY_ICON_FILL / extent,
                centerX,
                centerY,
                (minX + sizeX * EngineSetting.HALF) / resolution,
                (minY + sizeY * EngineSetting.HALF) / resolution,
                (minZ + sizeZ * EngineSetting.HALF) / resolution);
    }

    // Picking \\

    public static void castRay(
            Matrix4 inversePickMatrix,
            float width,
            float height,
            float x,
            float y,
            Vector3 origin,
            Vector3 direction) {

        float ndcX = x / Math.max(1f, width) * EngineSetting.CLIP_SPACE_SPAN - 1f;
        float ndcY = y / Math.max(1f, height) * EngineSetting.CLIP_SPACE_SPAN - 1f;

        TransformUtility.transformProjected(inversePickMatrix, ndcX, ndcY, -1f, origin);
        TransformUtility.transformProjected(inversePickMatrix, ndcX, ndcY, 1f, direction);

        direction.subtract(origin).normalize();
    }

    public static boolean intersectFloor(Vector3 origin, Vector3 direction, Vector3 out) {

        if (direction.y >= 0f)
            return false;

        float distance = -origin.y / direction.y;

        out.set(
                origin.x + direction.x * distance,
                0f,
                origin.z + direction.z * distance);

        return true;
    }

    public static boolean isInside(ElementInstance elementInstance, float x, float y) {
        return elementInstance != null
                && x >= elementInstance.getComputedLeft()
                && x <= elementInstance.getComputedLeft() + elementInstance.getComputedW()
                && y >= elementInstance.getComputedTop()
                && y <= elementInstance.getComputedTop() + elementInstance.getComputedH();
    }

    // Utility \\

    private static void composeTurn(
            Matrix4 out,
            float pitchDegrees,
            float yawDegrees,
            float scale,
            float centerX,
            float centerY,
            float pivotX,
            float pivotY,
            float pivotZ) {

        double yaw = Math.toRadians(yawDegrees);
        double pitch = Math.toRadians(pitchDegrees);
        float cosYaw = (float) Math.cos(yaw);
        float sinYaw = (float) Math.sin(yaw);
        float cosPitch = (float) Math.cos(pitch);
        float sinPitch = (float) Math.sin(pitch);

        float m00 = scale * cosYaw;
        float m01 = 0f;
        float m02 = scale * sinYaw;
        float m10 = scale * sinPitch * sinYaw;
        float m11 = scale * cosPitch;
        float m12 = -scale * sinPitch * cosYaw;
        float m20 = -scale * cosPitch * sinYaw;
        float m21 = scale * sinPitch;
        float m22 = scale * cosPitch * cosYaw;

        out.set(
                m00, m01, m02, centerX - (m00 * pivotX + m01 * pivotY + m02 * pivotZ),
                m10, m11, m12, centerY - (m10 * pivotX + m11 * pivotY + m12 * pivotZ),
                m20, m21, m22, -(m20 * pivotX + m21 * pivotY + m22 * pivotZ),
                0, 0, 0, 1);
    }
}

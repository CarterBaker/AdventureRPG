package editor.bootstrap.charactereditorpipeline.util;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshZone;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.renderpipeline.RenderSetting;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.gltf.GltfDocumentStruct;
import editor.bootstrap.charactereditorpipeline.gltf.GltfImportStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.root.StructPackage;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class GltfImportUtility extends EngineUtility {

    /*
     * Turns an opened .glb file into a rigged mesh in two steps (see
     * .claude/docs/GLTF.md). inspect reads the first node that carries a
     * mesh: every primitive's vertices joined into one list, its triangles
     * turned back into quads (the fans FB_ngon_encoding marks, otherwise
     * pairs of triangles that share an edge and lie flat) and a triangle left
     * alone kept as a triangle face, its materials,
     * joints and morph names. build then makes the mesh against a rig once
     * the user has confirmed a texture and zone for every material: glTF
     * vertices standing on one position with the same influences become one
     * mesh vertex, joints become the rig's bones by name, and morph targets
     * keep their names. Anything the format cannot hold, a polygon of more
     * than four corners or a joint the rig lacks, is refused
     * with a catchable InternalException saying why; nothing is ever dropped
     * or remapped silently.
     */

    // Inspect \\

    public static GltfImportStruct inspect(GltfDocumentStruct gltfDocumentStruct) {

        GltfImportStruct modelGltfImportStruct = new GltfImportStruct();
        ArpgObjectStruct node = findMeshNode(gltfDocumentStruct);
        ArpgObjectStruct mesh = GltfReadUtility.entry(
                gltfDocumentStruct, CharacterEditorSetting.GLTF_KEY_MESHES,
                node.get(CharacterEditorSetting.GLTF_KEY_MESH).getAsInt());
        ArpgArrayStruct primitives = GltfReadUtility.list(mesh, CharacterEditorSetting.GLTF_KEY_PRIMITIVES);
        GeometryStruct geometryStruct = new GeometryStruct();

        modelGltfImportStruct.meshName = GltfReadUtility.text(
                mesh, CharacterEditorSetting.GLTF_KEY_NAME,
                GltfReadUtility.text(node, CharacterEditorSetting.GLTF_KEY_NAME, ""));
        modelGltfImportStruct.skinned = ArpgUtility.hasNumber(node, CharacterEditorSetting.GLTF_KEY_SKIN);

        if (modelGltfImportStruct.skinned)
            readJoints(
                    gltfDocumentStruct, node.get(CharacterEditorSetting.GLTF_KEY_SKIN).getAsInt(),
                    modelGltfImportStruct);

        readMaterials(gltfDocumentStruct, modelGltfImportStruct);
        readMorphNames(mesh, primitives, modelGltfImportStruct, geometryStruct);

        for (ArpgElementStruct primitive : primitives)
            readPrimitive(gltfDocumentStruct, primitive.getAsObject(), modelGltfImportStruct, geometryStruct);

        if (geometryStruct.quads.isEmpty())
            throw new InternalException("The model has no faces");

        modelGltfImportStruct.positions = geometryStruct.positions.toFloatArray();
        modelGltfImportStruct.uvs = geometryStruct.hasUVs ? geometryStruct.uvs.toFloatArray() : null;
        modelGltfImportStruct.weights = geometryStruct.weights.toFloatArray();
        modelGltfImportStruct.joints = geometryStruct.joints.toIntArray();
        modelGltfImportStruct.masks = geometryStruct.hasMasks ? geometryStruct.masks.toFloatArray() : null;
        modelGltfImportStruct.quads = geometryStruct.quads.toIntArray();
        modelGltfImportStruct.quadCorners = geometryStruct.quadCorners.toIntArray();
        modelGltfImportStruct.quadMaterials = geometryStruct.quadMaterials.toIntArray();
        modelGltfImportStruct.morphDeltas = new float[geometryStruct.morphDeltas.size()][];

        for (int m = 0; m < modelGltfImportStruct.morphDeltas.length; m++)
            modelGltfImportStruct.morphDeltas[m] = geometryStruct.morphDeltas.get(m).toFloatArray();

        return modelGltfImportStruct;
    }

    private static ArpgObjectStruct findMeshNode(GltfDocumentStruct gltfDocumentStruct) {

        ArpgObjectStruct found = null;

        for (ArpgElementStruct element
                : GltfReadUtility.list(gltfDocumentStruct.getJson(), CharacterEditorSetting.GLTF_KEY_NODES)) {

            ArpgObjectStruct node = element.getAsObject();

            if (!ArpgUtility.hasNumber(node, CharacterEditorSetting.GLTF_KEY_MESH))
                continue;

            if (ArpgUtility.hasNumber(node, CharacterEditorSetting.GLTF_KEY_SKIN))
                return node;

            found = found == null ? node : found;
        }

        if (found == null)
            throw new InternalException("The file holds no model");

        return found;
    }

    private static void readJoints(
            GltfDocumentStruct gltfDocumentStruct,
            int skinIndex,
            GltfImportStruct modelGltfImportStruct) {

        ArpgObjectStruct skin =
                GltfReadUtility.entry(gltfDocumentStruct, CharacterEditorSetting.GLTF_KEY_SKINS, skinIndex);
        ArpgArrayStruct joints = GltfReadUtility.list(skin, CharacterEditorSetting.GLTF_KEY_JOINTS);
        ArpgArrayStruct nodes =
                GltfReadUtility.list(gltfDocumentStruct.getJson(), CharacterEditorSetting.GLTF_KEY_NODES);
        int[] parents = new int[nodes.size()];
        Matrix4[] worlds = new Matrix4[nodes.size()];

        Arrays.fill(parents, EngineSetting.INDEX_NOT_FOUND);

        for (int n = 0; n < nodes.size(); n++)
            for (ArpgElementStruct child
                    : GltfReadUtility.list(nodes.get(n).getAsObject(), CharacterEditorSetting.GLTF_KEY_CHILDREN))
                parents[child.getAsInt()] = n;

        modelGltfImportStruct.jointPoints = new float[joints.size() * EngineSetting.AXIS_COUNT];

        for (int j = 0; j < joints.size(); j++) {

            int node = joints.get(j).getAsInt();
            Matrix4 world = resolveWorld(nodes, parents, worlds, node);
            int parent = parents[node];

            modelGltfImportStruct.jointNames.add(
                    GltfReadUtility.text(
                            GltfReadUtility.entry(gltfDocumentStruct, CharacterEditorSetting.GLTF_KEY_NODES, node),
                            CharacterEditorSetting.GLTF_KEY_NAME, ""));
            modelGltfImportStruct.jointParents.add(parent == EngineSetting.INDEX_NOT_FOUND
                    ? ""
                    : GltfReadUtility.text(nodes.get(parent).getAsObject(), CharacterEditorSetting.GLTF_KEY_NAME, ""));
            System.arraycopy(world.val, EngineSetting.MATRIX4_TRANSLATION_OFFSET, modelGltfImportStruct.jointPoints,
                    j * EngineSetting.AXIS_COUNT, EngineSetting.AXIS_COUNT);
        }
    }

    private static Matrix4 resolveWorld(ArpgArrayStruct nodes, int[] parents, Matrix4[] worlds, int node) {

        if (worlds[node] != null)
            return worlds[node];

        Matrix4 local = resolveLocal(nodes.get(node).getAsObject());

        if (parents[node] == EngineSetting.INDEX_NOT_FOUND)
            return worlds[node] = local;

        return worlds[node] = new Matrix4(resolveWorld(nodes, parents, worlds, parents[node])).multiply(local);
    }

    private static Matrix4 resolveLocal(ArpgObjectStruct node) {

        Matrix4 local = new Matrix4();
        ArpgArrayStruct matrix = GltfReadUtility.list(node, CharacterEditorSetting.GLTF_KEY_MATRIX);

        if (matrix.size() == local.val.length) {

            for (int i = 0; i < local.val.length; i++)
                local.val[i] = matrix.get(i).getAsFloat();

            return local;
        }

        ArpgArrayStruct translation = GltfReadUtility.list(node, CharacterEditorSetting.GLTF_KEY_TRANSLATION);
        ArpgArrayStruct rotation = GltfReadUtility.list(node, CharacterEditorSetting.GLTF_KEY_ROTATION);
        ArpgArrayStruct scale = GltfReadUtility.list(node, CharacterEditorSetting.GLTF_KEY_SCALE);

        if (rotation.size() == EngineSetting.VECTOR4_COMPONENT_COUNT)
            new Quaternion(
                    rotation.get(EngineSetting.AXIS_W).getAsFloat(),
                    rotation.get(EngineSetting.AXIS_X).getAsFloat(),
                    rotation.get(EngineSetting.AXIS_Y).getAsFloat(),
                    rotation.get(EngineSetting.AXIS_Z).getAsFloat()).toMatrix(local);

        if (scale.size() == EngineSetting.VECTOR3_COMPONENT_COUNT)
            local.multiply(
                    scale.get(EngineSetting.AXIS_X).getAsFloat(), 0f, 0f, 0f,
                    0f, scale.get(EngineSetting.AXIS_Y).getAsFloat(), 0f, 0f,
                    0f, 0f, scale.get(EngineSetting.AXIS_Z).getAsFloat(), 0f,
                    0f, 0f, 0f, 1f);

        for (int axis = 0; axis < translation.size() && axis < EngineSetting.AXIS_COUNT; axis++)
            local.val[EngineSetting.MATRIX4_TRANSLATION_OFFSET + axis] = translation.get(axis).getAsFloat();

        return local;
    }

    private static void readMaterials(GltfDocumentStruct gltfDocumentStruct, GltfImportStruct modelGltfImportStruct) {

        for (ArpgElementStruct element
                : GltfReadUtility.list(gltfDocumentStruct.getJson(), CharacterEditorSetting.GLTF_KEY_MATERIALS)) {

            ArpgObjectStruct material = element.getAsObject();
            ArpgObjectStruct extras = ArpgUtility.hasObject(material, CharacterEditorSetting.GLTF_KEY_EXTRAS)
                    ? material.getAsObject(CharacterEditorSetting.GLTF_KEY_EXTRAS)
                    : new ArpgObjectStruct();

            modelGltfImportStruct.materialNames.add(
                    GltfReadUtility.text(material, CharacterEditorSetting.GLTF_KEY_NAME, ""));
            modelGltfImportStruct.materialTextures.add(
                    GltfReadUtility.text(extras, CharacterEditorSetting.GLTF_KEY_TEXTURE, null));
            modelGltfImportStruct.materialZones.add(
                    GltfReadUtility.text(extras, CharacterEditorSetting.GLTF_KEY_ZONE, null));
        }

        modelGltfImportStruct.materialNames.add("");
        modelGltfImportStruct.materialTextures.add(null);
        modelGltfImportStruct.materialZones.add(null);
    }

    private static void readMorphNames(
            ArpgObjectStruct mesh,
            ArpgArrayStruct primitives,
            GltfImportStruct modelGltfImportStruct,
            GeometryStruct geometryStruct) {

        ArpgArrayStruct names =
                ArpgUtility.hasObject(mesh, CharacterEditorSetting.GLTF_KEY_EXTRAS)
                        ? GltfReadUtility.list(
                                mesh.getAsObject(CharacterEditorSetting.GLTF_KEY_EXTRAS),
                                CharacterEditorSetting.GLTF_KEY_TARGET_NAMES)
                        : new ArpgArrayStruct();
        int targetCount = primitives.size() > 0
                ? GltfReadUtility.list(primitives.get(0).getAsObject(), CharacterEditorSetting.GLTF_KEY_TARGETS).size()
                : 0;

        for (int t = 0; t < targetCount; t++) {
            modelGltfImportStruct.morphNames.add(
                    t < names.size() ? names.get(t).getAsString() : CharacterEditorSetting.GLTF_MORPH_NAME_PREFIX + t);
            geometryStruct.morphDeltas.add(new FloatArrayList());
        }
    }

    // Primitives \\

    private static void readPrimitive(
            GltfDocumentStruct gltfDocumentStruct,
            ArpgObjectStruct primitive,
            GltfImportStruct modelGltfImportStruct,
            GeometryStruct geometryStruct) {

        if (GltfReadUtility.number(
                primitive, CharacterEditorSetting.GLTF_KEY_MODE,
                CharacterEditorSetting.GLTF_MODE_TRIANGLES) != CharacterEditorSetting.GLTF_MODE_TRIANGLES)
            throw new InternalException("The model is not made of triangles (lines, points and strips are not read)");

        ArpgObjectStruct attributes = ArpgUtility.validateObject(primitive, CharacterEditorSetting.GLTF_KEY_ATTRIBUTES);

        if (!ArpgUtility.hasNumber(attributes, CharacterEditorSetting.GLTF_ATTRIBUTE_POSITION))
            throw new InternalException("A part of the model has no positions");

        float[] positions = GltfReadUtility.readFloats(
                gltfDocumentStruct, attributes.get(CharacterEditorSetting.GLTF_ATTRIBUTE_POSITION).getAsInt());
        int base = geometryStruct.positions.size() / EngineSetting.AXIS_COUNT;
        int vertexCount = positions.length / EngineSetting.AXIS_COUNT;
        ArpgArrayStruct targets = GltfReadUtility.list(primitive, CharacterEditorSetting.GLTF_KEY_TARGETS);

        if (targets.size() != geometryStruct.morphDeltas.size())
            throw new InternalException("The parts of the model do not agree on their morph targets");

        geometryStruct.positions.addElements(geometryStruct.positions.size(), positions);
        geometryStruct.hasUVs |= appendAttribute(
                gltfDocumentStruct, attributes, CharacterEditorSetting.GLTF_ATTRIBUTE_TEXCOORD_0,
                EngineSetting.VECTOR2_COMPONENT_COUNT, vertexCount, geometryStruct.uvs);
        geometryStruct.hasMasks |= appendAttribute(
                gltfDocumentStruct, attributes, CharacterEditorSetting.GLTF_ATTRIBUTE_MASKS,
                GeometrySetting.RIGGED_MESH_MASK_FLOATS, vertexCount, geometryStruct.masks);
        appendAttribute(
                gltfDocumentStruct, attributes, CharacterEditorSetting.GLTF_ATTRIBUTE_WEIGHTS_0,
                GeometrySetting.MAX_BONE_INFLUENCES, vertexCount, geometryStruct.weights);
        appendJoints(gltfDocumentStruct, attributes, vertexCount, geometryStruct.joints);

        if (modelGltfImportStruct.skinned
                && !ArpgUtility.hasNumber(attributes, CharacterEditorSetting.GLTF_ATTRIBUTE_JOINTS_0))
            throw new InternalException("A part of the skinned model carries no bone weights");

        if (ArpgUtility.hasNumber(attributes, CharacterEditorSetting.GLTF_ATTRIBUTE_JOINTS_1))
            throw new InternalException("The model weighs vertices onto more than "
                    + GeometrySetting.MAX_BONE_INFLUENCES + " bones each");

        for (int t = 0; t < targets.size(); t++)
            appendAttribute(
                    gltfDocumentStruct, targets.get(t).getAsObject(), CharacterEditorSetting.GLTF_ATTRIBUTE_POSITION,
                    EngineSetting.VECTOR3_COMPONENT_COUNT, vertexCount, geometryStruct.morphDeltas.get(t));

        int[] indices =
                ArpgUtility.hasNumber(primitive, CharacterEditorSetting.GLTF_KEY_INDICES)
                        ? GltfReadUtility.readInts(
                                gltfDocumentStruct, primitive.get(CharacterEditorSetting.GLTF_KEY_INDICES).getAsInt())
                        : countUp(vertexCount);
        int material = GltfReadUtility.number(
                primitive, CharacterEditorSetting.GLTF_KEY_MATERIAL,
                modelGltfImportStruct.materialNames.size() - 1);
        boolean fans = ArpgUtility.hasObject(primitive, CharacterEditorSetting.GLTF_KEY_EXTENSIONS)
                && primitive.getAsObject(CharacterEditorSetting.GLTF_KEY_EXTENSIONS)
                        .has(CharacterEditorSetting.GLTF_EXTENSION_NGON);

        if (indices.length % RenderSetting.TRIANGLE_VERTEX_COUNT != 0)
            throw new InternalException("A part of the model does not list whole triangles");

        for (int index : indices)
            if (index < 0 || index >= vertexCount)
                throw new InternalException("A triangle names a vertex the model does not hold");

        if (fans)
            joinFans(indices, base, material, geometryStruct);
        else
            joinPairs(indices, positions, base, material, geometryStruct);
    }

    private static boolean appendAttribute(
            GltfDocumentStruct gltfDocumentStruct,
            ArpgObjectStruct attributes,
            String name,
            int components,
            int vertexCount,
            FloatArrayList values) {

        if (!ArpgUtility.hasNumber(attributes, name)) {
            values.size(values.size() + vertexCount * components);
            return false;
        }

        float[] read = GltfReadUtility.readFloats(gltfDocumentStruct, attributes.get(name).getAsInt());

        if (read.length != vertexCount * components)
            throw new InternalException("The model's " + name + " does not match its vertex count");

        values.addElements(values.size(), read);

        return true;
    }

    private static void appendJoints(
            GltfDocumentStruct gltfDocumentStruct,
            ArpgObjectStruct attributes,
            int vertexCount,
            IntArrayList joints) {

        int count = vertexCount * GeometrySetting.MAX_BONE_INFLUENCES;

        if (!ArpgUtility.hasNumber(attributes, CharacterEditorSetting.GLTF_ATTRIBUTE_JOINTS_0)) {
            joints.size(joints.size() + count);
            return;
        }

        int[] read = GltfReadUtility.readInts(
                gltfDocumentStruct, attributes.get(CharacterEditorSetting.GLTF_ATTRIBUTE_JOINTS_0).getAsInt());

        if (read.length != count)
            throw new InternalException("The model's JOINTS_0 does not match its vertex count");

        joints.addElements(joints.size(), read);
    }

    private static int[] countUp(int count) {

        int[] indices = new int[count];

        for (int i = 0; i < count; i++)
            indices[i] = i;

        return indices;
    }

    // Quads \\

    private static void joinFans(int[] indices, int base, int material, GeometryStruct geometryStruct) {

        int triangleCount = indices.length / RenderSetting.TRIANGLE_VERTEX_COUNT;
        int t = 0;

        while (t < triangleCount) {

            int first = indices[t * RenderSetting.TRIANGLE_VERTEX_COUNT];
            int end = t + 1;

            while (end < triangleCount && indices[end * RenderSetting.TRIANGLE_VERTEX_COUNT] == first)
                end++;

            int a = t * RenderSetting.TRIANGLE_VERTEX_COUNT;

            if (end - t == 1) {
                addTriangle(
                        geometryStruct, base, material, first, indices[a + 1],
                        indices[a + CharacterEditorSetting.TRIANGLE_CORNER_THIRD]);
                t = end;
                continue;
            }

            if (end - t != GeometrySetting.QUAD_TRIANGLE_COUNT)
                throw new InternalException(
                        "The model has a face of " + (end - t + CharacterEditorSetting.GLTF_FAN_CORNERS_PAST_TRIANGLES)
                                + " corners; only triangles and quads are read. Split it in the tool it came from");

            if (indices[a + CharacterEditorSetting.TRIANGLE_CORNER_THIRD]
                    != indices[a + CharacterEditorSetting.GLTF_FAN_SECOND_TRIANGLE_SHARED_CORNER])
                throw new InternalException("The model's faces are not fanned the FB_ngon_encoding way");

            addQuad(
                    geometryStruct, base, material, first, indices[a + 1],
                    indices[a + CharacterEditorSetting.TRIANGLE_CORNER_THIRD],
                    indices[a + CharacterEditorSetting.GLTF_FAN_SECOND_TRIANGLE_LAST_CORNER]);
            t = end;
        }
    }

    private static void joinPairs(
            int[] indices,
            float[] positions,
            int base,
            int material,
            GeometryStruct geometryStruct) {

        int triangleCount = indices.length / RenderSetting.TRIANGLE_VERTEX_COUNT;
        boolean[] joined = new boolean[triangleCount];
        Vector3 firstNormal = new Vector3();
        Vector3 secondNormal = new Vector3();

        for (int t = 0; t < triangleCount; t++) {

            if (joined[t])
                continue;

            int partner = EngineSetting.INDEX_NOT_FOUND;
            float flatness = CharacterEditorSetting.GLTF_QUAD_NEIGHBOUR_COSINE;

            for (int other = t + 1; other < triangleCount && partner == EngineSetting.INDEX_NOT_FOUND; other++) {

                if (!joined[other]
                        && joinTriangles(
                                indices, positions, t, other, flatness, base, material, firstNormal, secondNormal,
                                geometryStruct))
                    partner = other;

                flatness = CharacterEditorSetting.GLTF_QUAD_FLAT_COSINE;
            }

            joined[t] = true;

            if (partner == EngineSetting.INDEX_NOT_FOUND) {

                int a = t * RenderSetting.TRIANGLE_VERTEX_COUNT;

                addTriangle(
                        geometryStruct, base, material, indices[a], indices[a + 1],
                        indices[a + CharacterEditorSetting.TRIANGLE_CORNER_THIRD]);
                continue;
            }

            joined[partner] = true;
        }
    }

    private static boolean joinTriangles(
            int[] indices,
            float[] positions,
            int first,
            int second,
            float flatness,
            int base,
            int material,
            Vector3 firstNormal,
            Vector3 secondNormal,
            GeometryStruct geometryStruct) {

        int a = first * RenderSetting.TRIANGLE_VERTEX_COUNT;
        int b = second * RenderSetting.TRIANGLE_VERTEX_COUNT;

        for (int i = 0; i < RenderSetting.TRIANGLE_VERTEX_COUNT; i++)
            for (int j = 0; j < RenderSetting.TRIANGLE_VERTEX_COUNT; j++) {

                int from = indices[a + i];
                int to = indices[a + (i + 1) % RenderSetting.TRIANGLE_VERTEX_COUNT];
                int apex = indices[a + (i + CharacterEditorSetting.TRIANGLE_PREVIOUS_CORNER_STEP)
                        % RenderSetting.TRIANGLE_VERTEX_COUNT];
                int far = indices[b + (j + CharacterEditorSetting.TRIANGLE_PREVIOUS_CORNER_STEP)
                        % RenderSetting.TRIANGLE_VERTEX_COUNT];

                if (!samePosition(positions, from, indices[b + (j + 1) % RenderSetting.TRIANGLE_VERTEX_COUNT])
                        || !samePosition(positions, to, indices[b + j])
                        || !liesFlat(positions, from, to, apex, far, flatness, firstNormal, secondNormal))
                    continue;

                addQuad(geometryStruct, base, material, to, apex, from, far);
                return true;
            }

        return false;
    }

    private static boolean samePosition(float[] positions, int a, int b) {

        int aBase = a * EngineSetting.AXIS_COUNT;
        int bBase = b * EngineSetting.AXIS_COUNT;

        return a == b || (positions[aBase + EngineSetting.AXIS_X] == positions[bBase + EngineSetting.AXIS_X]
                && positions[aBase + EngineSetting.AXIS_Y] == positions[bBase + EngineSetting.AXIS_Y]
                && positions[aBase + EngineSetting.AXIS_Z] == positions[bBase + EngineSetting.AXIS_Z]);
    }

    private static boolean liesFlat(
            float[] positions,
            int from,
            int to,
            int apex,
            int far,
            float flatness,
            Vector3 firstNormal,
            Vector3 secondNormal) {

        cross(positions, from, to, apex, firstNormal);
        cross(positions, to, from, far, secondNormal);

        float lengths = (float) Math.sqrt(firstNormal.lengthSquared() * secondNormal.lengthSquared());

        if (lengths <= 0f)
            return flatness == CharacterEditorSetting.GLTF_QUAD_NEIGHBOUR_COSINE;

        return firstNormal.dot(secondNormal) / lengths >= flatness;
    }

    private static void cross(float[] positions, int a, int b, int c, Vector3 normal) {

        int aBase = a * EngineSetting.AXIS_COUNT;
        int bBase = b * EngineSetting.AXIS_COUNT;
        int cBase = c * EngineSetting.AXIS_COUNT;
        float ux = positions[bBase + EngineSetting.AXIS_X] - positions[aBase + EngineSetting.AXIS_X];
        float uy = positions[bBase + EngineSetting.AXIS_Y] - positions[aBase + EngineSetting.AXIS_Y];
        float uz = positions[bBase + EngineSetting.AXIS_Z] - positions[aBase + EngineSetting.AXIS_Z];
        float vx = positions[cBase + EngineSetting.AXIS_X] - positions[aBase + EngineSetting.AXIS_X];
        float vy = positions[cBase + EngineSetting.AXIS_Y] - positions[aBase + EngineSetting.AXIS_Y];
        float vz = positions[cBase + EngineSetting.AXIS_Z] - positions[aBase + EngineSetting.AXIS_Z];

        normal.set(uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx);
    }

    private static void addQuad(GeometryStruct geometryStruct, int base, int material, int a, int b, int c, int d) {

        geometryStruct.quads.add(base + a);
        geometryStruct.quads.add(base + b);
        geometryStruct.quads.add(base + c);
        geometryStruct.quads.add(base + d);
        geometryStruct.quadCorners.add(RenderSetting.QUAD_VERTEX_COUNT);
        geometryStruct.quadMaterials.add(material);
    }

    private static void addTriangle(GeometryStruct geometryStruct, int base, int material, int a, int b, int c) {

        geometryStruct.quads.add(base + a);
        geometryStruct.quads.add(base + b);
        geometryStruct.quads.add(base + c);
        geometryStruct.quads.add(base + c);
        geometryStruct.quadCorners.add(RenderSetting.TRIANGLE_VERTEX_COUNT);
        geometryStruct.quadMaterials.add(material);
    }

    // Rig Check \\

    public static ObjectArrayList<String> findMissingBones(
            GltfImportStruct modelGltfImportStruct,
            RigHandle rigHandle) {

        ObjectArrayList<String> missing = new ObjectArrayList<>();
        boolean[] used = new boolean[modelGltfImportStruct.jointNames.size()];

        for (int i = 0; i < modelGltfImportStruct.joints.length; i++)
            if (modelGltfImportStruct.skinned && modelGltfImportStruct.weights[i] > 0f
                    && modelGltfImportStruct.joints[i] < used.length)
                used[modelGltfImportStruct.joints[i]] = true;

        for (int j = 0; j < used.length; j++)
            if (used[j] && !rigHandle.hasBone(modelGltfImportStruct.jointNames.get(j)))
                missing.add(modelGltfImportStruct.jointNames.get(j));

        return missing;
    }

    public static RiggedMeshStruct build(
            GltfImportStruct modelGltfImportStruct,
            RigHandle rigHandle,
            String[] textures,
            MeshZone[] zones,
            String unskinnedBone) {

        if (!findMissingBones(modelGltfImportStruct, rigHandle).isEmpty())
            throw new InternalException(
                    "The rig has no bone named " + findMissingBones(modelGltfImportStruct, rigHandle));

        if (!modelGltfImportStruct.skinned && !rigHandle.hasBone(unskinnedBone))
            throw new InternalException("The model has no skin and no bone was chosen for it to hang from");

        RiggedMeshStruct riggedMeshStruct = new RiggedMeshStruct(rigHandle);
        int[] meshVertices = buildVertices(modelGltfImportStruct, rigHandle, unskinnedBone, riggedMeshStruct);

        for (int q = 0; q < modelGltfImportStruct.quadMaterials.length; q++) {

            int material = modelGltfImportStruct.quadMaterials[q];
            int base = q * RenderSetting.QUAD_VERTEX_COUNT;

            if (textures[material] == null || zones[material] == null)
                throw new InternalException("Material \"" + modelGltfImportStruct.materialNames.get(material)
                        + "\" has no texture and zone chosen for it");

            int corners = modelGltfImportStruct.quadCorners[q];
            int[] quads = modelGltfImportStruct.quads;
            int texture = riggedMeshStruct.resolveTexture(textures[material]);
            int face = corners == RenderSetting.TRIANGLE_VERTEX_COUNT
                    ? riggedMeshStruct.addTriangle(
                            meshVertices[quads[base]],
                            meshVertices[quads[base + 1]],
                            meshVertices[quads[base + CharacterEditorSetting.TRIANGLE_CORNER_THIRD]],
                            texture)
                    : riggedMeshStruct.addFace(
                            meshVertices[quads[base]],
                            meshVertices[quads[base + 1]],
                            meshVertices[quads[base + GeometrySetting.QUAD_CORNER_THIRD]],
                            meshVertices[quads[base + GeometrySetting.QUAD_CORNER_FOURTH]],
                            texture);

            riggedMeshStruct.setFaceZone(face, zones[material]);

            for (int c = 0; modelGltfImportStruct.uvs != null && c < corners; c++)
                riggedMeshStruct.setFaceUV(
                        face,
                        c,
                        modelGltfImportStruct.uvs[quads[base + c] * EngineSetting.VECTOR2_COMPONENT_COUNT],
                        1f - modelGltfImportStruct.uvs[quads[base + c] * EngineSetting.VECTOR2_COMPONENT_COUNT + 1]);
        }

        buildMorphs(modelGltfImportStruct, meshVertices, riggedMeshStruct);

        return riggedMeshStruct;
    }

    private static int[] buildVertices(
            GltfImportStruct modelGltfImportStruct,
            RigHandle rigHandle,
            String unskinnedBone,
            RiggedMeshStruct riggedMeshStruct) {

        Object2IntOpenHashMap<String> key2Vertex = new Object2IntOpenHashMap<>();
        StringBuilder keyStringBuilder = new StringBuilder();
        int[] meshVertices = new int[modelGltfImportStruct.positions.length / EngineSetting.AXIS_COUNT];

        key2Vertex.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        Arrays.fill(meshVertices, EngineSetting.INDEX_NOT_FOUND);

        for (int vertex : modelGltfImportStruct.quads) {

            if (meshVertices[vertex] != EngineSetting.INDEX_NOT_FOUND)
                continue;

            int vertexIndex = riggedMeshStruct.addVertex(
                    modelGltfImportStruct.positions[vertex * EngineSetting.AXIS_COUNT],
                    modelGltfImportStruct.positions[vertex * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Y],
                    modelGltfImportStruct.positions[vertex * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Z]);

            if (modelGltfImportStruct.skinned)
                addInfluences(modelGltfImportStruct, rigHandle, vertex, vertexIndex, riggedMeshStruct);
            else
                riggedMeshStruct.addInfluence(vertexIndex, rigHandle.getBoneIndex(unskinnedBone), 1f);

            keyStringBuilder.setLength(0);
            keyStringBuilder.append(Float.floatToIntBits(riggedMeshStruct.getX(vertexIndex) + 0f)).append(',')
                    .append(Float.floatToIntBits(riggedMeshStruct.getY(vertexIndex) + 0f)).append(',')
                    .append(Float.floatToIntBits(riggedMeshStruct.getZ(vertexIndex) + 0f));

            for (int i = 0; i < riggedMeshStruct.getInfluenceCount(vertexIndex); i++)
                keyStringBuilder.append('|').append(riggedMeshStruct.getInfluenceBone(vertexIndex, i)).append(':')
                        .append(Float.floatToIntBits(riggedMeshStruct.getInfluenceWeight(vertexIndex, i)));

            String vertexKey = keyStringBuilder.toString();
            int existing = key2Vertex.getInt(vertexKey);

            if (existing != EngineSetting.INDEX_NOT_FOUND) {
                riggedMeshStruct.removeLastVertex();
                meshVertices[vertex] = existing;
                continue;
            }

            key2Vertex.put(vertexKey, vertexIndex);
            meshVertices[vertex] = vertexIndex;

            for (int m = 0; modelGltfImportStruct.masks != null && m < GeometrySetting.RIGGED_MESH_MASK_FLOATS; m++)
                riggedMeshStruct.setMask(
                        vertexIndex, m,
                        modelGltfImportStruct.masks[vertex * GeometrySetting.RIGGED_MESH_MASK_FLOATS + m]);
        }

        return meshVertices;
    }

    private static void addInfluences(
            GltfImportStruct modelGltfImportStruct,
            RigHandle rigHandle,
            int vertex,
            int vertexIndex,
            RiggedMeshStruct riggedMeshStruct) {

        int base = vertex * GeometrySetting.MAX_BONE_INFLUENCES;
        float sum = 0f;

        for (int i = 0; i < GeometrySetting.MAX_BONE_INFLUENCES; i++)
            sum += Math.max(0f, modelGltfImportStruct.weights[base + i]);

        if (sum <= 0f)
            throw new InternalException("A vertex of the skinned model is weighed onto no bone");

        float scale = Math.abs(sum - 1f) > GeometrySetting.BONE_WEIGHT_SUM_EPSILON ? 1f / sum : 1f;

        for (int i = 0; i < GeometrySetting.MAX_BONE_INFLUENCES; i++)
            if (modelGltfImportStruct.weights[base + i] > 0f)
                riggedMeshStruct.addInfluence(
                        vertexIndex,
                        rigHandle.getBoneIndex(
                                modelGltfImportStruct.jointNames.get(modelGltfImportStruct.joints[base + i])),
                        modelGltfImportStruct.weights[base + i] * scale);
    }

    private static void buildMorphs(
            GltfImportStruct modelGltfImportStruct,
            int[] meshVertices,
            RiggedMeshStruct riggedMeshStruct) {
        for (int m = 0; m < modelGltfImportStruct.morphDeltas.length; m++) {

            float[] deltas = modelGltfImportStruct.morphDeltas[m];
            int morphIndex = riggedMeshStruct.resolveMorph(modelGltfImportStruct.morphNames.get(m));

            for (int vertex = 0; vertex < meshVertices.length; vertex++) {

                int vertexIndex = meshVertices[vertex];
                int deltaBase = vertex * EngineSetting.AXIS_COUNT;
                float epsilon = GeometrySetting.RIGGED_MESH_MORPH_DELTA_EPSILON;
                boolean moves = Math.abs(deltas[deltaBase + EngineSetting.AXIS_X]) > epsilon
                        || Math.abs(deltas[deltaBase + EngineSetting.AXIS_Y]) > epsilon
                        || Math.abs(deltas[deltaBase + EngineSetting.AXIS_Z]) > epsilon;

                if (vertexIndex == EngineSetting.INDEX_NOT_FOUND || !moves
                        || riggedMeshStruct.findMorphEntry(morphIndex, vertexIndex) != EngineSetting.INDEX_NOT_FOUND)
                    continue;

                riggedMeshStruct.setMorphDelta(
                        morphIndex,
                        vertexIndex,
                        deltas[deltaBase + EngineSetting.AXIS_X],
                        deltas[deltaBase + EngineSetting.AXIS_Y],
                        deltas[deltaBase + EngineSetting.AXIS_Z]);
            }
        }
    }

    private static final class GeometryStruct extends StructPackage {

        /*
         * The lists one inspection fills as it walks the primitives: every
         * attribute per glTF vertex, zeros where a primitive lacks one, and
         * the quads rebuilt so far.
         */

        // Vertices
        final FloatArrayList positions = new FloatArrayList();
        final FloatArrayList uvs = new FloatArrayList();
        final FloatArrayList weights = new FloatArrayList();
        final FloatArrayList masks = new FloatArrayList();
        final IntArrayList joints = new IntArrayList();
        final ObjectArrayList<FloatArrayList> morphDeltas = new ObjectArrayList<>();
        boolean hasUVs;
        boolean hasMasks;

        // Faces
        final IntArrayList quads = new IntArrayList();
        final IntArrayList quadCorners = new IntArrayList();
        final IntArrayList quadMaterials = new IntArrayList();
    }
}

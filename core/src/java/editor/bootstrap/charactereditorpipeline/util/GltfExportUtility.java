package editor.bootstrap.charactereditorpipeline.util;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.renderpipeline.RenderSetting;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.root.StructPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.matrices.Matrix4;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class GltfExportUtility extends EngineUtility {

    /*
     * Writes a rigged mesh, its rig and its morphs as one .glb file (see
     * .claude/docs/GLTF.md). Corners that share a mesh vertex, a UV and a
     * normal become one glTF vertex; every texture and zone pair is a
     * material naming both in its extras and a primitive of its own; a quad
     * is two triangles fanned from one corner, the FB_ngon_encoding way, so
     * an importer that knows it gets the quads back, and a triangle is one;
     * the rig is a skin whose
     * joints are its bones in order; morphs are targets named in the mesh's
     * extras; masks ride as the _MASKS attribute. The same mesh always
     * writes the same bytes.
     */

    // Export \\

    public static byte[] export(
            RiggedMeshStruct riggedMeshStruct,
            RigHandle rigHandle,
            String meshName,
            int[] normals) {

        ExportStruct exportStruct = new ExportStruct();

        shareVertices(riggedMeshStruct, normals, exportStruct);
        writeVertexAccessors(riggedMeshStruct, rigHandle, exportStruct);
        writeMorphAccessors(riggedMeshStruct, exportStruct);
        writePrimitives(riggedMeshStruct, exportStruct);

        ArpgObjectStruct json = new ArpgObjectStruct();
        ArpgObjectStruct asset = new ArpgObjectStruct();
        ArpgArrayStruct extensions = new ArpgArrayStruct();
        ArpgArrayStruct buffers = new ArpgArrayStruct();
        ArpgObjectStruct buffer = new ArpgObjectStruct();

        asset.addProperty(CharacterEditorSetting.GLTF_KEY_VERSION, CharacterEditorSetting.GLTF_ASSET_VERSION);
        asset.addProperty(CharacterEditorSetting.GLTF_KEY_GENERATOR, CharacterEditorSetting.GLTF_GENERATOR);
        extensions.add(CharacterEditorSetting.GLTF_EXTENSION_NGON);
        json.add(CharacterEditorSetting.GLTF_KEY_ASSET, asset);
        json.add(CharacterEditorSetting.GLTF_KEY_EXTENSIONS_USED, extensions);
        json.addProperty(CharacterEditorSetting.GLTF_KEY_SCENE, 0L);
        writeNodes(rigHandle, meshName, exportStruct, json);
        writeMesh(riggedMeshStruct, meshName, exportStruct, json);
        json.add(CharacterEditorSetting.GLTF_KEY_ACCESSORS, exportStruct.accessors);
        json.add(CharacterEditorSetting.GLTF_KEY_BUFFER_VIEWS, exportStruct.views);
        buffer.addProperty(CharacterEditorSetting.GLTF_KEY_BYTE_LENGTH, (long) exportStruct.binary.position());
        buffers.add(buffer);
        json.add(CharacterEditorSetting.GLTF_KEY_BUFFERS, buffers);

        return writeFile(json, exportStruct.binary);
    }

    // Vertices \\

    private static void shareVertices(RiggedMeshStruct riggedMeshStruct, int[] normals, ExportStruct exportStruct) {

        Object2IntOpenHashMap<String> key2Vertex = new Object2IntOpenHashMap<>();
        StringBuilder keyStringBuilder = new StringBuilder();
        int faceCount = riggedMeshStruct.getFaceCount();

        key2Vertex.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        exportStruct.quads = new int[faceCount * RenderSetting.QUAD_VERTEX_COUNT];

        for (int f = 0; f < faceCount; f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int corner = f * RenderSetting.QUAD_VERTEX_COUNT + c;
                float u = riggedMeshStruct.getFaceU(f, c);
                float v = riggedMeshStruct.getFaceV(f, c);

                keyStringBuilder.setLength(0);
                keyStringBuilder.append(riggedMeshStruct.getFaceVertex(f, c)).append(',')
                        .append(Float.floatToIntBits(u)).append(',').append(Float.floatToIntBits(v)).append(',')
                        .append(normals[corner]);

                String vertexKey = keyStringBuilder.toString();
                int vertex = key2Vertex.getInt(vertexKey);

                if (vertex == EngineSetting.INDEX_NOT_FOUND) {

                    vertex = key2Vertex.size();
                    key2Vertex.put(vertexKey, vertex);
                    exportStruct.meshVertices.add(riggedMeshStruct.getFaceVertex(f, c));
                    exportStruct.uvs.add(u);
                    exportStruct.uvs.add(1f - v);
                    exportStruct.normals.add(normals[corner]);
                }

                exportStruct.quads[corner] = vertex;
            }
    }

    private static void writeVertexAccessors(
            RiggedMeshStruct riggedMeshStruct,
            RigHandle rigHandle,
            ExportStruct exportStruct) {

        int vertexCount = exportStruct.meshVertices.size();
        float[] positions = new float[vertexCount * EngineSetting.AXIS_COUNT];
        float[] normals = new float[vertexCount * EngineSetting.AXIS_COUNT];
        float[] weights = new float[vertexCount * GeometrySetting.MAX_BONE_INFLUENCES];
        float[] masks = new float[vertexCount * GeometrySetting.RIGGED_MESH_MASK_FLOATS];
        int[] joints = new int[vertexCount * GeometrySetting.MAX_BONE_INFLUENCES];
        float[] inverseBinds = new float[rigHandle.getBoneCount() * CharacterEditorSetting.GLTF_MATRIX_FLOATS];

        for (int i = 0; i < vertexCount; i++) {

            int vertexIndex = exportStruct.meshVertices.getInt(i);

            int base = i * EngineSetting.AXIS_COUNT;

            positions[base + EngineSetting.AXIS_X] = riggedMeshStruct.getX(vertexIndex);
            positions[base + EngineSetting.AXIS_Y] = riggedMeshStruct.getY(vertexIndex);
            positions[base + EngineSetting.AXIS_Z] = riggedMeshStruct.getZ(vertexIndex);
            unpackNormal(exportStruct.normals.getInt(i), normals, base);

            for (int n = 0; n < riggedMeshStruct.getInfluenceCount(vertexIndex); n++) {
                joints[i * GeometrySetting.MAX_BONE_INFLUENCES + n] = riggedMeshStruct.getInfluenceBone(vertexIndex, n);
                weights[i * GeometrySetting.MAX_BONE_INFLUENCES + n] =
                        riggedMeshStruct.getInfluenceWeight(vertexIndex, n);
            }

            for (int m = 0; m < GeometrySetting.RIGGED_MESH_MASK_FLOATS; m++)
                masks[i * GeometrySetting.RIGGED_MESH_MASK_FLOATS + m] = riggedMeshStruct.getMask(vertexIndex, m);
        }

        for (int b = 0; b < rigHandle.getBoneCount(); b++)
            System.arraycopy(
                    rigHandle.getBindWorldInverseMatrix(b).val, 0, inverseBinds,
                    b * CharacterEditorSetting.GLTF_MATRIX_FLOATS, CharacterEditorSetting.GLTF_MATRIX_FLOATS);

        exportStruct.positionAccessor =
                addFloats(exportStruct, positions, CharacterEditorSetting.GLTF_TYPE_VEC3, true, true);
        exportStruct.normalAccessor =
                addFloats(exportStruct, normals, CharacterEditorSetting.GLTF_TYPE_VEC3, true, false);
        exportStruct.uvAccessor = addFloats(
                exportStruct, exportStruct.uvs.toFloatArray(), CharacterEditorSetting.GLTF_TYPE_VEC2, true,
                false);
        exportStruct.jointAccessor = addWholes(
                exportStruct, joints, CharacterEditorSetting.GLTF_TYPE_VEC4,
                CharacterEditorSetting.GLTF_COMPONENT_UNSIGNED_SHORT,
                CharacterEditorSetting.GLTF_TARGET_ARRAY_BUFFER);
        exportStruct.weightAccessor =
                addFloats(exportStruct, weights, CharacterEditorSetting.GLTF_TYPE_VEC4, true, false);
        exportStruct.maskAccessor = addFloats(exportStruct, masks, CharacterEditorSetting.GLTF_TYPE_VEC4, true, false);
        exportStruct.inverseBindAccessor =
                addFloats(exportStruct, inverseBinds, CharacterEditorSetting.GLTF_TYPE_MAT4, false, false);
    }

    private static void unpackNormal(int packed, float[] normals, int base) {

        float length = 0f;

        for (int a = 0; a < EngineSetting.AXIS_COUNT; a++) {

            int bits = packed >> (a * GeometrySetting.RIGGED_MESH_NORMAL_BITS)
                    & GeometrySetting.RIGGED_MESH_NORMAL_MASK;
            int shift = Integer.SIZE - GeometrySetting.RIGGED_MESH_NORMAL_BITS;

            normals[base + a] = (bits << shift >> shift) / (float) GeometrySetting.RIGGED_MESH_NORMAL_SCALE;
            length += normals[base + a] * normals[base + a];
        }

        length = (float) Math.sqrt(length);

        for (int a = 0; a < EngineSetting.AXIS_COUNT; a++)
            normals[base + a] = length > 0f ? normals[base + a] / length : a == EngineSetting.AXIS_Y ? 1f : 0f;
    }

    private static void writeMorphAccessors(RiggedMeshStruct riggedMeshStruct, ExportStruct exportStruct) {

        int vertexCount = exportStruct.meshVertices.size();
        float[] deltas = new float[vertexCount * EngineSetting.AXIS_COUNT];

        exportStruct.morphAccessors = new int[riggedMeshStruct.getMorphCount()];

        for (int m = 0; m < riggedMeshStruct.getMorphCount(); m++) {

            Arrays.fill(deltas, 0f);

            for (int i = 0; i < vertexCount; i++) {

                int entry = riggedMeshStruct.findMorphEntry(m, exportStruct.meshVertices.getInt(i));

                if (entry == EngineSetting.INDEX_NOT_FOUND)
                    continue;

                for (int a = 0; a < EngineSetting.AXIS_COUNT; a++)
                    deltas[i * EngineSetting.AXIS_COUNT + a] = riggedMeshStruct.getMorphDelta(m, entry, a);
            }

            exportStruct.morphAccessors[m] =
                    addFloats(exportStruct, deltas, CharacterEditorSetting.GLTF_TYPE_VEC3, true, true);
        }
    }

    // Primitives \\

    private static void writePrimitives(RiggedMeshStruct riggedMeshStruct, ExportStruct exportStruct) {

        Object2IntOpenHashMap<String> key2Material = new Object2IntOpenHashMap<>();
        ObjectArrayList<IntArrayList> triangles = new ObjectArrayList<>();
        IntArrayList fans = new IntArrayList();

        key2Material.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            String texture = riggedMeshStruct.getTextureName(riggedMeshStruct.getFaceTexture(f));
            String zone = ArpgUtility.toEnumName(riggedMeshStruct.getFaceZone(f));
            String key = texture + '\n' + zone;
            int material = key2Material.getInt(key);

            if (material == EngineSetting.INDEX_NOT_FOUND) {

                ArpgObjectStruct materialArpg = new ArpgObjectStruct();
                ArpgObjectStruct extras = new ArpgObjectStruct();

                material = key2Material.size();
                key2Material.put(key, material);
                triangles.add(new IntArrayList());
                fans.add(EngineSetting.INDEX_NOT_FOUND);
                extras.addProperty(CharacterEditorSetting.GLTF_KEY_TEXTURE, texture);
                extras.addProperty(CharacterEditorSetting.GLTF_KEY_ZONE, zone);
                materialArpg.addProperty(
                        CharacterEditorSetting.GLTF_KEY_NAME,
                        texture + CharacterEditorSetting.GLTF_MATERIAL_ZONE_OPEN + zone
                                + CharacterEditorSetting.GLTF_MATERIAL_ZONE_CLOSE);
                materialArpg.add(CharacterEditorSetting.GLTF_KEY_EXTRAS, extras);
                exportStruct.materials.add(materialArpg);
            }

            int base = f * RenderSetting.QUAD_VERTEX_COUNT;
            int corners = riggedMeshStruct.getFaceCornerCount(f);
            int start =
                    exportStruct.quads[base] == fans.getInt(material)
                            ? corners - CharacterEditorSetting.GLTF_FAN_LEAD_BEFORE_END
                            : 0;
            int indexCount = corners == RenderSetting.TRIANGLE_VERTEX_COUNT
                    ? GeometrySetting.TRIANGLE_INDEX_COUNT
                    : RenderSetting.QUAD_INDEX_COUNT;
            IntArrayList indices = triangles.get(material);

            for (int i = 0; i < indexCount; i++)
                indices.add(
                        exportStruct.quads[base + (start + CharacterEditorSetting.GLTF_QUAD_FAN_CORNERS[i]) % corners]);

            fans.set(material, exportStruct.quads[base + start]);
        }

        exportStruct.indexAccessors = new int[triangles.size()];

        for (int m = 0; m < triangles.size(); m++)
            exportStruct.indexAccessors[m] = addWholes(
                    exportStruct, triangles.get(m).toIntArray(), CharacterEditorSetting.GLTF_TYPE_SCALAR,
                    CharacterEditorSetting.GLTF_COMPONENT_UNSIGNED_INT,
                    CharacterEditorSetting.GLTF_TARGET_ELEMENT_ARRAY_BUFFER);
    }

    // Document \\

    private static void writeNodes(
            RigHandle rigHandle,
            String meshName,
            ExportStruct exportStruct,
            ArpgObjectStruct json) {

        int boneCount = rigHandle.getBoneCount();
        ArpgArrayStruct nodes = new ArpgArrayStruct();
        ArpgArrayStruct roots = new ArpgArrayStruct();
        ArpgArrayStruct joints = new ArpgArrayStruct();
        ArpgArrayStruct scenes = new ArpgArrayStruct();
        ArpgArrayStruct skins = new ArpgArrayStruct();
        ArpgObjectStruct scene = new ArpgObjectStruct();
        ArpgObjectStruct skin = new ArpgObjectStruct();
        ArpgObjectStruct meshNode = new ArpgObjectStruct();
        Matrix4 local = new Matrix4();

        for (int b = 0; b < boneCount; b++) {

            ArpgObjectStruct node = new ArpgObjectStruct();
            ArpgArrayStruct matrix = new ArpgArrayStruct();
            ArpgArrayStruct children = new ArpgArrayStruct();
            int parent = rigHandle.getBone(b).getParentIndex();

            resolveLocal(rigHandle, b, parent, local);

            for (float value : local.val)
                matrix.add(value);

            for (int child = 0; child < boneCount; child++)
                if (rigHandle.getBone(child).getParentIndex() == b)
                    children.add((long) child);

            node.addProperty(CharacterEditorSetting.GLTF_KEY_NAME, rigHandle.getBone(b).getName());
            node.add(CharacterEditorSetting.GLTF_KEY_MATRIX, matrix);

            if (children.size() > 0)
                node.add(CharacterEditorSetting.GLTF_KEY_CHILDREN, children);

            if (parent == EngineSetting.INDEX_NOT_FOUND)
                roots.add((long) b);

            nodes.add(node);
            joints.add((long) b);
        }

        meshNode.addProperty(CharacterEditorSetting.GLTF_KEY_NAME, meshName);
        meshNode.addProperty(CharacterEditorSetting.GLTF_KEY_MESH, 0L);
        meshNode.addProperty(CharacterEditorSetting.GLTF_KEY_SKIN, 0L);
        nodes.add(meshNode);
        roots.add((long) boneCount);
        scene.add(CharacterEditorSetting.GLTF_KEY_NODES, roots);
        scenes.add(scene);
        skin.add(CharacterEditorSetting.GLTF_KEY_JOINTS, joints);
        skin.addProperty(
                CharacterEditorSetting.GLTF_KEY_INVERSE_BIND_MATRICES, (long) exportStruct.inverseBindAccessor);
        skins.add(skin);
        json.add(CharacterEditorSetting.GLTF_KEY_SCENES, scenes);
        json.add(CharacterEditorSetting.GLTF_KEY_NODES, nodes);
        json.add(CharacterEditorSetting.GLTF_KEY_SKINS, skins);
    }

    private static void resolveLocal(RigHandle rigHandle, int bone, int parent, Matrix4 local) {

        if (parent == EngineSetting.INDEX_NOT_FOUND) {
            local.set(rigHandle.getBindWorldMatrix(bone));
            return;
        }

        local.set(rigHandle.getBindWorldInverseMatrix(parent)).multiply(rigHandle.getBindWorldMatrix(bone));
    }

    private static void writeMesh(
            RiggedMeshStruct riggedMeshStruct,
            String meshName,
            ExportStruct exportStruct,
            ArpgObjectStruct json) {

        ArpgArrayStruct meshes = new ArpgArrayStruct();
        ArpgArrayStruct primitives = new ArpgArrayStruct();
        ArpgArrayStruct targetNames = new ArpgArrayStruct();
        ArpgObjectStruct meshArpg = new ArpgObjectStruct();
        ArpgObjectStruct extras = new ArpgObjectStruct();

        for (int m = 0; m < exportStruct.indexAccessors.length; m++) {

            ArpgObjectStruct primitive = new ArpgObjectStruct();
            ArpgObjectStruct attributes = new ArpgObjectStruct();
            ArpgObjectStruct extensions = new ArpgObjectStruct();
            ArpgArrayStruct targets = new ArpgArrayStruct();

            attributes.addProperty(
                    CharacterEditorSetting.GLTF_ATTRIBUTE_POSITION, (long) exportStruct.positionAccessor);
            attributes.addProperty(CharacterEditorSetting.GLTF_ATTRIBUTE_NORMAL, (long) exportStruct.normalAccessor);
            attributes.addProperty(CharacterEditorSetting.GLTF_ATTRIBUTE_TEXCOORD_0, (long) exportStruct.uvAccessor);
            attributes.addProperty(CharacterEditorSetting.GLTF_ATTRIBUTE_JOINTS_0, (long) exportStruct.jointAccessor);
            attributes.addProperty(CharacterEditorSetting.GLTF_ATTRIBUTE_WEIGHTS_0, (long) exportStruct.weightAccessor);
            attributes.addProperty(CharacterEditorSetting.GLTF_ATTRIBUTE_MASKS, (long) exportStruct.maskAccessor);

            for (int accessor : exportStruct.morphAccessors) {
                ArpgObjectStruct target = new ArpgObjectStruct();

                target.addProperty(CharacterEditorSetting.GLTF_ATTRIBUTE_POSITION, (long) accessor);
                targets.add(target);
            }

            extensions.add(CharacterEditorSetting.GLTF_EXTENSION_NGON, new ArpgObjectStruct());
            primitive.add(CharacterEditorSetting.GLTF_KEY_ATTRIBUTES, attributes);
            primitive.addProperty(CharacterEditorSetting.GLTF_KEY_INDICES, (long) exportStruct.indexAccessors[m]);
            primitive.addProperty(CharacterEditorSetting.GLTF_KEY_MATERIAL, (long) m);
            primitive.addProperty(
                    CharacterEditorSetting.GLTF_KEY_MODE, (long) CharacterEditorSetting.GLTF_MODE_TRIANGLES);

            if (targets.size() > 0)
                primitive.add(CharacterEditorSetting.GLTF_KEY_TARGETS, targets);

            primitive.add(CharacterEditorSetting.GLTF_KEY_EXTENSIONS, extensions);
            primitives.add(primitive);
        }

        for (int m = 0; m < riggedMeshStruct.getMorphCount(); m++)
            targetNames.add(riggedMeshStruct.getMorphName(m));

        extras.add(CharacterEditorSetting.GLTF_KEY_TARGET_NAMES, targetNames);
        meshArpg.addProperty(CharacterEditorSetting.GLTF_KEY_NAME, meshName);
        meshArpg.add(CharacterEditorSetting.GLTF_KEY_PRIMITIVES, primitives);
        meshArpg.add(CharacterEditorSetting.GLTF_KEY_EXTRAS, extras);
        meshes.add(meshArpg);
        json.add(CharacterEditorSetting.GLTF_KEY_MESHES, meshes);
        json.add(CharacterEditorSetting.GLTF_KEY_MATERIALS, exportStruct.materials);
    }

    // Binary \\

    private static int addFloats(
            ExportStruct exportStruct,
            float[] values,
            String type,
            boolean vertexData,
            boolean bounds) {

        int components = GltfReadUtility.componentCount(type);
        int offset = exportStruct.reserve(values.length * Float.BYTES);

        for (int i = 0; i < values.length; i++)
            exportStruct.binary.putFloat(offset + i * Float.BYTES, values[i]);

        ArpgObjectStruct accessor = addAccessor(
                exportStruct, offset, values.length * Float.BYTES, values.length / components, type,
                CharacterEditorSetting.GLTF_COMPONENT_FLOAT,
                vertexData ? CharacterEditorSetting.GLTF_TARGET_ARRAY_BUFFER : EngineSetting.INDEX_NOT_FOUND);

        if (bounds)
            addBounds(accessor, values, components);

        return exportStruct.accessors.size() - 1;
    }

    private static int addWholes(ExportStruct exportStruct, int[] values, String type, int componentType, int target) {

        boolean wide = componentType == CharacterEditorSetting.GLTF_COMPONENT_UNSIGNED_INT;
        int size = wide ? Integer.BYTES : Short.BYTES;
        int offset = exportStruct.reserve(values.length * size);

        for (int i = 0; i < values.length; i++)
            if (wide)
                exportStruct.binary.putInt(offset + i * size, values[i]);
            else
                exportStruct.binary.putShort(offset + i * size, (short) values[i]);

        addAccessor(
                exportStruct, offset, values.length * size, values.length / GltfReadUtility.componentCount(type), type,
                componentType, target);

        return exportStruct.accessors.size() - 1;
    }

    private static ArpgObjectStruct addAccessor(
            ExportStruct exportStruct,
            int offset,
            int length,
            int count,
            String type,
            int componentType,
            int target) {

        ArpgObjectStruct view = new ArpgObjectStruct();
        ArpgObjectStruct accessor = new ArpgObjectStruct();

        view.addProperty(CharacterEditorSetting.GLTF_KEY_BUFFER, 0L);
        view.addProperty(CharacterEditorSetting.GLTF_KEY_BYTE_OFFSET, (long) offset);
        view.addProperty(CharacterEditorSetting.GLTF_KEY_BYTE_LENGTH, (long) length);

        if (target != EngineSetting.INDEX_NOT_FOUND)
            view.addProperty(CharacterEditorSetting.GLTF_KEY_TARGET, (long) target);

        accessor.addProperty(CharacterEditorSetting.GLTF_KEY_BUFFER_VIEW, (long) exportStruct.views.size());
        accessor.addProperty(CharacterEditorSetting.GLTF_KEY_COMPONENT_TYPE, (long) componentType);
        accessor.addProperty(CharacterEditorSetting.GLTF_KEY_COUNT, (long) count);
        accessor.addProperty(CharacterEditorSetting.GLTF_KEY_TYPE, type);
        exportStruct.views.add(view);
        exportStruct.accessors.add(accessor);

        return accessor;
    }

    private static void addBounds(ArpgObjectStruct accessor, float[] values, int components) {

        ArpgArrayStruct minimum = new ArpgArrayStruct();
        ArpgArrayStruct maximum = new ArpgArrayStruct();

        for (int c = 0; c < components; c++) {

            float low = values.length > 0 ? Float.MAX_VALUE : 0f;
            float high = values.length > 0 ? -Float.MAX_VALUE : 0f;

            for (int i = c; i < values.length; i += components) {
                low = Math.min(low, values[i]);
                high = Math.max(high, values[i]);
            }

            minimum.add(low);
            maximum.add(high);
        }

        accessor.add(CharacterEditorSetting.GLTF_KEY_MIN, minimum);
        accessor.add(CharacterEditorSetting.GLTF_KEY_MAX, maximum);
    }

    private static byte[] writeFile(ArpgObjectStruct json, ByteBuffer binary) {

        byte[] text = ArpgUtility.formatCompactText(json).getBytes(StandardCharsets.UTF_8);
        int textLength = align(text.length);
        int binaryLength = align(binary.position());
        int total =
                CharacterEditorSetting.GLTF_HEADER_BYTES
                        + CharacterEditorSetting.GLTF_CHUNK_HEADER_BYTES * CharacterEditorSetting.GLTF_CHUNK_COUNT
                        + textLength + binaryLength;
        ByteBuffer file = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);

        file.putInt(CharacterEditorSetting.GLTF_MAGIC).putInt(CharacterEditorSetting.GLTF_VERSION).putInt(total);
        file.putInt(textLength).putInt(CharacterEditorSetting.GLTF_CHUNK_JSON).put(text);

        for (int i = text.length; i < textLength; i++)
            file.put((byte) ' ');

        file.putInt(
                binaryLength).putInt(CharacterEditorSetting.GLTF_CHUNK_BIN).put(binary.array(), 0, binary.position());

        return file.array();
    }

    private static int align(int length) {
        return (length + CharacterEditorSetting.GLTF_ALIGNMENT - 1) / CharacterEditorSetting.GLTF_ALIGNMENT
                * CharacterEditorSetting.GLTF_ALIGNMENT;
    }

    private static final class ExportStruct extends StructPackage {

        /*
         * What one export gathers: the glTF vertices its corners share, the
         * growing binary chunk, and the accessors, views and materials of
         * the document.
         */

        // Vertices
        final IntArrayList meshVertices = new IntArrayList();
        final FloatArrayList uvs = new FloatArrayList();
        final IntArrayList normals = new IntArrayList();
        int[] quads;

        // Document
        final ArpgArrayStruct accessors = new ArpgArrayStruct();
        final ArpgArrayStruct views = new ArpgArrayStruct();
        final ArpgArrayStruct materials = new ArpgArrayStruct();
        ByteBuffer binary = ByteBuffer.allocate(EngineSetting.ARPG_BUFFER_INITIAL_CAPACITY)
                .order(ByteOrder.LITTLE_ENDIAN);

        // Accessors
        int positionAccessor;
        int normalAccessor;
        int uvAccessor;
        int jointAccessor;
        int weightAccessor;
        int maskAccessor;
        int inverseBindAccessor;
        int[] morphAccessors;
        int[] indexAccessors;

        int reserve(int length) {

            int offset = align(binary.position());
            int end = offset + length;

            if (end > binary.capacity()) {

                ByteBuffer grown = ByteBuffer.allocate(
                        Math.max(
                                binary.capacity() * EngineSetting.SCRATCH_BUFFER_GROWTH_FACTOR,
                                end)).order(ByteOrder.LITTLE_ENDIAN);

                grown.put(binary.array(), 0, binary.position());
                this.binary = grown;
            }

            binary.position(end);

            return offset;
        }
    }
}

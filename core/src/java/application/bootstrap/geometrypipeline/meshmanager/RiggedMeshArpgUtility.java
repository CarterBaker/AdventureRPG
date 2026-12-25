package application.bootstrap.geometrypipeline.meshmanager;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshStampStruct;
import application.bootstrap.geometrypipeline.mesh.MeshZone;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.renderpipeline.RenderSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgBufferStruct;
import engine.util.arpg.ArpgBufferType;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RiggedMeshArpgUtility extends EngineUtility {

    /*
     * The single definition of the rigged mesh format: a mesh ARPG file naming its rig whose mesh object holds the
     * model as typed arrays, face by face. positions lists each distinct vertex once; bones names the bones the file
     * weighs onto, resolved against the rig by name at load, with influence_counts per vertex over the runs of
     * influence_bones and influence_weights; quads indexes four vertex slots per face (a triangle's fourth repeating
     * its third) and, only in a mesh holding triangles, face_corners gives each face's corner count; quad_textures and
     * quad_zones index the textures and zones name lists; quad_uv_flags marks the faces that author the eight floats
     * they take in quad_uvs and, in the bits above, the corners pinned for unwrapping; the optional seams lists the
     * edges cut for unwrapping as vertex pairs; masks and morphs are sparse, each channel and target listing the
     * vertices it touches beside their values or three deltas each; and normals stores every corner's smoothed normal,
     * packed as the vertex buffer holds it, so loading does not compute them; authored_normals marks them as set by
     * hand, one a vertex, which the editor then keeps instead of computing its own. stamps lists the body parts the
     * mesh is made of, each the rig record it belongs to, its side and the stamp file it came from, and quad_stamps
     * gives each quad its part, counted from 1, or 0 for none. Writing keeps every other field of the source file in
     * place, so a mesh read and written unchanged comes back byte for byte. MeshBuilder parses through here and the
     * character editor reads and writes through here.
     */

    // Detection \\

    static boolean isRigged(ArpgObjectStruct meshArpg) {
        return meshArpg.has(GeometrySetting.MESH_KEY_RIG) && !meshArpg.get(GeometrySetting.MESH_KEY_RIG).isNull();
    }

    static String getRigName(ArpgObjectStruct meshArpg) {
        return ArpgUtility.validateString(meshArpg, GeometrySetting.MESH_KEY_RIG);
    }

    // Parse \\

    static RiggedMeshStruct parse(ArpgObjectStruct meshArpg, RigHandle rigHandle, String sourceName) {

        if (meshArpg.has(GeometrySetting.MESH_KEY_IBO) && !meshArpg.get(GeometrySetting.MESH_KEY_IBO).isNull())
            throwException("Rigged mesh declares an 'ibo' — its indices come from its quads alone. File: "
                    + sourceName);

        ArpgObjectStruct geometryArpg = ArpgUtility.validateObject(meshArpg, GeometrySetting.MESH_KEY_MESH);
        RiggedMeshStruct riggedMeshStruct = new RiggedMeshStruct(rigHandle);

        parseGeometry(riggedMeshStruct, geometryArpg, sourceName);
        parseInfluences(riggedMeshStruct, geometryArpg, sourceName);
        parseMasks(riggedMeshStruct, geometryArpg, sourceName);
        parseMorphs(riggedMeshStruct, geometryArpg, sourceName);
        parseStamps(riggedMeshStruct, geometryArpg, sourceName);
        parseAuthoredNormals(riggedMeshStruct, geometryArpg, sourceName);

        return riggedMeshStruct;
    }

    static int[] parseNormals(ArpgObjectStruct meshArpg, RiggedMeshStruct riggedMeshStruct) {

        if (!ArpgUtility.hasObject(meshArpg, GeometrySetting.MESH_KEY_MESH)
                || !ArpgUtility.hasBuffer(meshArpg.getAsObject(GeometrySetting.MESH_KEY_MESH),
                GeometrySetting.MESH_KEY_NORMALS))
            return null;

        ArpgBufferStruct normals =
                meshArpg.getAsObject(GeometrySetting.MESH_KEY_MESH).get(GeometrySetting.MESH_KEY_NORMALS).getAsBuffer();
        int cornerCount = riggedMeshStruct.getFaceCount() * RenderSetting.QUAD_VERTEX_COUNT;

        if (normals.getBufferType() != ArpgBufferType.INT32 || normals.size() != cornerCount)
            return null;

        int[] packed = new int[cornerCount];

        for (int i = 0; i < cornerCount; i++)
            packed[i] = normals.getInt(i);

        return packed;
    }

    private static void parseGeometry(
            RiggedMeshStruct riggedMeshStruct,
            ArpgObjectStruct geometryArpg,
            String sourceName) {

        ArpgBufferStruct positions = ArpgUtility.validateBuffer(geometryArpg, GeometrySetting.MESH_KEY_POSITIONS,
                ArpgBufferType.FLOAT32);
        ArpgBufferStruct quads = ArpgUtility.validateBuffer(geometryArpg, GeometrySetting.MESH_KEY_QUADS);
        ArpgBufferStruct quadTextures = ArpgUtility.validateBuffer(geometryArpg,
                GeometrySetting.MESH_KEY_QUAD_TEXTURES);
        ArpgBufferStruct quadZones = ArpgUtility.validateBuffer(geometryArpg, GeometrySetting.MESH_KEY_QUAD_ZONES);
        ArpgBufferStruct uvFlags = ArpgUtility.validateBuffer(geometryArpg, GeometrySetting.MESH_KEY_QUAD_UV_FLAGS);
        ArpgBufferStruct uvs = ArpgUtility.validateBuffer(geometryArpg, GeometrySetting.MESH_KEY_QUAD_UVS,
                ArpgBufferType.FLOAT32);
        ArpgBufferStruct faceCorners = ArpgUtility.getBuffer(geometryArpg, GeometrySetting.MESH_KEY_FACE_CORNERS);
        ArpgArrayStruct texturesArpg = ArpgUtility.validateArray(geometryArpg, GeometrySetting.MESH_KEY_TEXTURES);
        ArpgArrayStruct zonesArpg = ArpgUtility.validateArray(geometryArpg, GeometrySetting.MESH_KEY_ZONES);
        int vertexCount = positions.size() / GeometrySetting.RIGGED_MESH_POSITION_FLOATS;
        int faceCount = quads.size() / RenderSetting.QUAD_VERTEX_COUNT;
        int uvFloats = RenderSetting.QUAD_VERTEX_COUNT * GeometrySetting.RIGGED_MESH_UV_FLOATS;

        if (positions.size() % GeometrySetting.RIGGED_MESH_POSITION_FLOATS != 0
                || quads.size() % RenderSetting.QUAD_VERTEX_COUNT != 0
                || quadTextures.size() != faceCount
                || quadZones.size() != faceCount
                || uvFlags.size() != faceCount
                || faceCorners != null && faceCorners.size() != faceCount)
            throwException("Rigged mesh blocks do not agree on its vertex and quad counts. File: " + sourceName);

        int[] textures = new int[texturesArpg.size()];
        MeshZone[] zones = new MeshZone[zonesArpg.size()];

        for (int t = 0; t < textures.length; t++)
            textures[t] = riggedMeshStruct.resolveTexture(texturesArpg.get(t).getAsString());

        for (int z = 0; z < zones.length; z++)
            zones[z] = ArpgUtility.toEnum(zonesArpg.get(z).getAsString(), MeshZone.class);

        for (int v = 0; v < vertexCount; v++) {

            int base = v * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;

            riggedMeshStruct.addVertex(
                    positions.getFloat(base + EngineSetting.AXIS_X), positions.getFloat(base + EngineSetting.AXIS_Y),
                    positions.getFloat(base + EngineSetting.AXIS_Z));
        }

        int uvBase = 0;

        for (int f = 0; f < faceCount; f++) {

            int base = f * RenderSetting.QUAD_VERTEX_COUNT;
            int texture = quadTextures.getInt(f);
            int zone = quadZones.getInt(f);

            if (texture >= textures.length || zone >= zones.length)
                throwException("Rigged mesh quad " + f + " names a texture or zone the file does not list. File: "
                        + sourceName);

            int corners = faceCorners != null ? faceCorners.getInt(f) : RenderSetting.QUAD_VERTEX_COUNT;

            if (corners != RenderSetting.QUAD_VERTEX_COUNT && corners != RenderSetting.TRIANGLE_VERTEX_COUNT)
                throwException("Rigged mesh face " + f + " has " + corners + " corners; a face takes 3 or 4. File: "
                        + sourceName);

            int faceIndex = corners == RenderSetting.TRIANGLE_VERTEX_COUNT
                    ? riggedMeshStruct.addTriangle(
                            validateVertex(riggedMeshStruct, quads.getInt(base), sourceName),
                            validateVertex(riggedMeshStruct, quads.getInt(base + 1), sourceName),
                            validateVertex(riggedMeshStruct, quads.getInt(base + GeometrySetting.QUAD_CORNER_THIRD),
                            sourceName),
                            textures[texture])
                    : riggedMeshStruct.addFace(
                            validateVertex(riggedMeshStruct, quads.getInt(base), sourceName),
                            validateVertex(riggedMeshStruct, quads.getInt(base + 1), sourceName),
                            validateVertex(riggedMeshStruct, quads.getInt(base + GeometrySetting.QUAD_CORNER_THIRD),
                            sourceName),
                            validateVertex(riggedMeshStruct, quads.getInt(base + GeometrySetting.QUAD_CORNER_FOURTH),
                            sourceName),
                            textures[texture]);

            riggedMeshStruct.setFaceZone(faceIndex, zones[zone]);

            int uvFlag = uvFlags.getInt(f);

            if ((uvFlag & GeometrySetting.RIGGED_MESH_UV_AUTHORED_BIT) == 0)
                continue;

            if (uvBase + uvFloats > uvs.size())
                throwException("Rigged mesh lists fewer UVs than its quads author. File: " + sourceName);

            for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++)
                riggedMeshStruct.setFaceUV(
                        faceIndex,
                        c,
                        uvs.getFloat(uvBase + c * GeometrySetting.RIGGED_MESH_UV_FLOATS),
                        uvs.getFloat(uvBase + c * GeometrySetting.RIGGED_MESH_UV_FLOATS + 1));

            riggedMeshStruct.setFacePins(faceIndex, uvFlag >> GeometrySetting.RIGGED_MESH_UV_PIN_SHIFT);
            uvBase += uvFloats;
        }

        parseSeams(riggedMeshStruct, geometryArpg, sourceName);
    }

    private static void parseSeams(
            RiggedMeshStruct riggedMeshStruct,
            ArpgObjectStruct geometryArpg,
            String sourceName) {

        ArpgBufferStruct seams = ArpgUtility.getBuffer(geometryArpg, GeometrySetting.MESH_KEY_SEAMS);

        if (seams == null)
            return;

        if (seams.size() % GeometrySetting.RIGGED_MESH_SEAM_VERTICES != 0)
            throwException("Rigged mesh seams must come in vertex pairs. File: " + sourceName);

        for (int i = 0; i < seams.size(); i += GeometrySetting.RIGGED_MESH_SEAM_VERTICES)
            riggedMeshStruct.setSeam(
                    validateVertex(riggedMeshStruct, seams.getInt(i), sourceName),
                    validateVertex(riggedMeshStruct, seams.getInt(i + 1), sourceName),
                    true);
    }

    private static void parseInfluences(
            RiggedMeshStruct riggedMeshStruct,
            ArpgObjectStruct geometryArpg,
            String sourceName) {

        ArpgArrayStruct bonesArpg = ArpgUtility.validateArray(geometryArpg, GeometrySetting.MESH_KEY_BONES);
        ArpgBufferStruct counts = ArpgUtility.validateBuffer(geometryArpg, GeometrySetting.MESH_KEY_INFLUENCE_COUNTS);
        ArpgBufferStruct bones = ArpgUtility.validateBuffer(geometryArpg, GeometrySetting.MESH_KEY_INFLUENCE_BONES);
        ArpgBufferStruct weights = ArpgUtility.validateBuffer(
                geometryArpg, GeometrySetting.MESH_KEY_INFLUENCE_WEIGHTS, ArpgBufferType.FLOAT32);
        RigHandle rigHandle = riggedMeshStruct.getRigHandle();
        int[] rigBones = new int[bonesArpg.size()];

        if (counts.size() != riggedMeshStruct.getVertexCount() || bones.size() != weights.size())
            throwException("Rigged mesh influence blocks do not agree on their counts. File: " + sourceName);

        for (int b = 0; b < rigBones.length; b++) {

            String boneName = bonesArpg.get(b).getAsString();

            if (!rigHandle.hasBone(boneName))
                throwException("Rigged mesh references unknown bone \"" + boneName
                        + "\" for rig in file: " + sourceName);

            rigBones[b] = rigHandle.getBoneIndex(boneName);
        }

        int cursor = 0;

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++) {

            int influenceCount = counts.getInt(v);
            float weightSum = 0f;

            if (influenceCount == 0 || influenceCount > GeometrySetting.MAX_BONE_INFLUENCES
                    || cursor + influenceCount > bones.size())
                throwException("Rigged mesh vertex " + v + " must hold between 1 and "
                        + GeometrySetting.MAX_BONE_INFLUENCES + " bone influences, found " + influenceCount
                        + " in file: " + sourceName);

            for (int i = 0; i < influenceCount; i++) {

                int bone = bones.getInt(cursor);
                float weight = weights.getFloat(cursor++);

                if (bone >= rigBones.length || weight < 0f)
                    throwException("Rigged mesh vertex " + v + " holds an unlisted bone or a negative weight in "
                            + "file: " + sourceName);

                riggedMeshStruct.addInfluence(v, rigBones[bone], weight);
                weightSum += weight;
            }

            if (Math.abs(weightSum - 1f) > GeometrySetting.BONE_WEIGHT_SUM_EPSILON)
                throwException("Rigged mesh bone weights must sum to 1.0, got " + weightSum + " on vertex " + v
                        + " in file: " + sourceName);
        }
    }

    private static void parseMasks(
            RiggedMeshStruct riggedMeshStruct,
            ArpgObjectStruct geometryArpg,
            String sourceName) {

        if (!ArpgUtility.hasObject(geometryArpg, GeometrySetting.MESH_KEY_MASKS))
            return;

        ArpgObjectStruct masksArpg = geometryArpg.getAsObject(GeometrySetting.MESH_KEY_MASKS);

        for (String channelName : masksArpg.keySet()) {

            int channel = findMaskChannel(channelName);

            if (channel == EngineSetting.INDEX_NOT_FOUND)
                throwException("Rigged mesh declares unknown mask channel \"" + channelName + "\". File: "
                        + sourceName);

            ArpgObjectStruct channelArpg = masksArpg.getAsObject(channelName);
            ArpgBufferStruct vertices = ArpgUtility.validateBuffer(channelArpg, GeometrySetting.MESH_KEY_VERTICES);
            ArpgBufferStruct values = ArpgUtility.validateBuffer(channelArpg, GeometrySetting.MESH_KEY_VALUES,
                    ArpgBufferType.FLOAT32);

            if (values.size() != vertices.size())
                throwException("Mask channel \"" + channelName + "\" lists " + vertices.size() + " vertices but "
                        + values.size() + " values. File: " + sourceName);

            for (int i = 0; i < vertices.size(); i++)
                riggedMeshStruct.setMask(validateVertex(riggedMeshStruct, vertices.getInt(i), sourceName), channel,
                        values.getFloat(i));
        }
    }

    private static void parseMorphs(
            RiggedMeshStruct riggedMeshStruct,
            ArpgObjectStruct geometryArpg,
            String sourceName) {

        if (!ArpgUtility.hasObject(geometryArpg, GeometrySetting.MESH_KEY_MORPHS))
            return;

        ArpgObjectStruct morphsArpg = geometryArpg.getAsObject(GeometrySetting.MESH_KEY_MORPHS);

        for (String morphName : morphsArpg.keySet()) {

            ArpgObjectStruct morphArpg = morphsArpg.getAsObject(morphName);
            ArpgBufferStruct vertices = ArpgUtility.validateBuffer(morphArpg, GeometrySetting.MESH_KEY_VERTICES);
            ArpgBufferStruct deltas = ArpgUtility.validateBuffer(morphArpg, GeometrySetting.MESH_KEY_DELTAS,
                    ArpgBufferType.FLOAT32);
            int morphIndex = riggedMeshStruct.resolveMorph(morphName);

            if (deltas.size() != vertices.size() * GeometrySetting.RIGGED_MESH_POSITION_FLOATS)
                throwException("Morph \"" + morphName + "\" lists " + vertices.size() + " vertices but "
                        + deltas.size() + " delta floats, expected three per vertex. File: " + sourceName);

            for (int i = 0; i < vertices.size(); i++) {

                int vertexIndex = validateVertex(riggedMeshStruct, vertices.getInt(i), sourceName);
                int base = i * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;

                if (riggedMeshStruct.findMorphEntry(morphIndex, vertexIndex) != EngineSetting.INDEX_NOT_FOUND)
                    throwException("Morph \"" + morphName + "\" lists vertex " + vertexIndex + " twice. File: "
                            + sourceName);

                riggedMeshStruct.setMorphDelta(
                        morphIndex,
                        vertexIndex,
                        deltas.getFloat(base + EngineSetting.AXIS_X),
                        deltas.getFloat(base + EngineSetting.AXIS_Y),
                        deltas.getFloat(base + EngineSetting.AXIS_Z));
            }
        }
    }

    private static void parseStamps(
            RiggedMeshStruct riggedMeshStruct,
            ArpgObjectStruct geometryArpg,
            String sourceName) {

        if (!ArpgUtility.hasArray(geometryArpg, GeometrySetting.MESH_KEY_STAMPS))
            return;

        ArpgArrayStruct stampsArpg = geometryArpg.getAsArray(GeometrySetting.MESH_KEY_STAMPS);
        ArpgBufferStruct quadStamps =
                ArpgUtility.validateBuffer(geometryArpg, GeometrySetting.MESH_KEY_QUAD_STAMPS);

        for (int s = 0; s < stampsArpg.size(); s++) {

            ArpgObjectStruct stampArpg = stampsArpg.get(s).getAsObject();
            int stampIndex = riggedMeshStruct.resolveStamp(
                    new MeshStampStruct(
                            ArpgUtility.validateString(stampArpg, GeometrySetting.MESH_STAMP_KEY_NAME),
                            ArpgUtility.getString(stampArpg, GeometrySetting.MESH_STAMP_KEY_SIDE, ""),
                            ArpgUtility.getString(stampArpg, GeometrySetting.MESH_STAMP_KEY_STAMP, "")));

            if (stampIndex != s)
                throwException("Rigged mesh lists the same body part twice. File: " + sourceName);
        }

        if (quadStamps.size() != riggedMeshStruct.getFaceCount())
            throwException("Rigged mesh lists " + quadStamps.size() + " quad stamps for "
                    + riggedMeshStruct.getFaceCount() + " quads. File: " + sourceName);

        for (int f = 0; f < quadStamps.size(); f++) {

            int stampIndex = quadStamps.getInt(f) - 1;

            if (stampIndex >= riggedMeshStruct.getStampCount())
                throwException("Rigged mesh quad " + f + " names a body part the file does not list. File: "
                        + sourceName);

            riggedMeshStruct.setFaceStamp(f, stampIndex);
        }
    }

    private static void parseAuthoredNormals(
            RiggedMeshStruct riggedMeshStruct,
            ArpgObjectStruct geometryArpg,
            String sourceName) {

        if (!ArpgUtility.getBoolean(geometryArpg, GeometrySetting.MESH_KEY_AUTHORED_NORMALS, false))
            return;

        ArpgBufferStruct normals =
                ArpgUtility.validateBuffer(geometryArpg, GeometrySetting.MESH_KEY_NORMALS, ArpgBufferType.INT32);

        if (normals.size() != riggedMeshStruct.getFaceCount() * RenderSetting.QUAD_VERTEX_COUNT)
            throwException("Rigged mesh authors " + normals.size() + " normals for "
                    + riggedMeshStruct.getFaceCount() + " quads, expected four a quad. File: " + sourceName);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++) {

                int vertexIndex = riggedMeshStruct.getFaceVertex(f, c);
                int normal = normals.getInt(f * RenderSetting.QUAD_VERTEX_COUNT + c);
                int authored = riggedMeshStruct.getNormal(vertexIndex);

                if (authored != 0 && authored != normal)
                    throwException("Rigged mesh authors two normals for vertex " + vertexIndex
                            + ", which takes one. File: " + sourceName);

                riggedMeshStruct.setNormal(vertexIndex, normal);
            }
    }

    private static int findMaskChannel(String channelName) {

        for (int i = 0; i < GeometrySetting.RIGGED_MESH_MASK_CHANNELS.length; i++)
            if (GeometrySetting.RIGGED_MESH_MASK_CHANNELS[i].equals(channelName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private static int validateVertex(RiggedMeshStruct riggedMeshStruct, int vertexIndex, String sourceName) {

        if (vertexIndex < 0 || vertexIndex >= riggedMeshStruct.getVertexCount())
            throwException("Rigged mesh names vertex " + vertexIndex + " but holds " + riggedMeshStruct.getVertexCount()
                    + " vertices. File: " + sourceName);

        return vertexIndex;
    }

    // Write \\

    static ArpgObjectStruct write(RiggedMeshStruct riggedMeshStruct, ArpgObjectStruct sourceArpg) {

        RigHandle rigHandle = riggedMeshStruct.getRigHandle();
        ObjectArrayList<String> boneNames = new ObjectArrayList<>(rigHandle.getBoneCount());

        for (int b = 0; b < rigHandle.getBoneCount(); b++)
            boneNames.add(rigHandle.getBone(b).getName());

        return write(riggedMeshStruct, boneNames, sourceArpg);
    }

    private static ArpgObjectStruct write(
            RiggedMeshStruct riggedMeshStruct,
            ObjectArrayList<String> boneNames,
            ArpgObjectStruct sourceArpg) {

        ArpgObjectStruct meshArpg = new ArpgObjectStruct();
        ArpgObjectStruct geometryArpg = writeGeometry(riggedMeshStruct, boneNames);

        for (String key : sourceArpg.keySet())
            meshArpg.add(key,
                    key.equals(GeometrySetting.MESH_KEY_MESH) ? geometryArpg : sourceArpg.get(key).deepCopy());

        if (!meshArpg.has(GeometrySetting.MESH_KEY_MESH))
            meshArpg.add(GeometrySetting.MESH_KEY_MESH, geometryArpg);

        return meshArpg;
    }

    private static ArpgObjectStruct writeGeometry(
            RiggedMeshStruct riggedMeshStruct,
            ObjectArrayList<String> boneNames) {

        ArpgObjectStruct geometryArpg = new ArpgObjectStruct();
        int[] fileVertices = resolveFileVertices(riggedMeshStruct);
        int[] vertices = resolveFileOrder(fileVertices);

        writeVertices(riggedMeshStruct, vertices, boneNames, geometryArpg);
        writeQuads(riggedMeshStruct, fileVertices, geometryArpg);

        ArpgObjectStruct masksArpg = writeMasks(riggedMeshStruct, fileVertices);
        ArpgObjectStruct morphsArpg = writeMorphs(riggedMeshStruct, fileVertices);

        if (masksArpg.size() > 0)
            geometryArpg.add(GeometrySetting.MESH_KEY_MASKS, masksArpg);

        if (morphsArpg.size() > 0)
            geometryArpg.add(GeometrySetting.MESH_KEY_MORPHS, morphsArpg);

        int[] normals = new int[riggedMeshStruct.getFaceCount() * RenderSetting.QUAD_VERTEX_COUNT];

        RiggedMeshGeometryUtility.packNormals(riggedMeshStruct, new RiggedMeshScratchStruct(), normals);
        geometryArpg.add(GeometrySetting.MESH_KEY_NORMALS,
                ArpgUtility.toBuffer(ArpgBufferType.INT32, normals, normals.length));

        if (riggedMeshStruct.hasNormals())
            geometryArpg.addProperty(GeometrySetting.MESH_KEY_AUTHORED_NORMALS, true);

        if (riggedMeshStruct.getStampCount() > 0)
            writeStamps(riggedMeshStruct, geometryArpg);

        return geometryArpg;
    }

    private static void writeStamps(RiggedMeshStruct riggedMeshStruct, ArpgObjectStruct geometryArpg) {

        int faceCount = riggedMeshStruct.getFaceCount();
        int[] quadStamps = new int[faceCount];
        int[] fileStamps = new int[riggedMeshStruct.getStampCount()];
        ArpgArrayStruct stampsArpg = new ArpgArrayStruct();

        for (int f = 0; f < faceCount; f++) {

            int stampIndex = riggedMeshStruct.getFaceStamp(f);

            if (stampIndex == EngineSetting.INDEX_NOT_FOUND)
                continue;

            if (fileStamps[stampIndex] == 0) {

                MeshStampStruct meshStampStruct = riggedMeshStruct.getStamp(stampIndex);
                ArpgObjectStruct stampArpg = new ArpgObjectStruct();

                stampArpg.addProperty(GeometrySetting.MESH_STAMP_KEY_NAME, meshStampStruct.getRecordName());
                stampArpg.addProperty(GeometrySetting.MESH_STAMP_KEY_SIDE, meshStampStruct.getSide());
                stampArpg.addProperty(GeometrySetting.MESH_STAMP_KEY_STAMP, meshStampStruct.getStampName());
                stampsArpg.add(stampArpg);
                fileStamps[stampIndex] = stampsArpg.size();
            }

            quadStamps[f] = fileStamps[stampIndex];
        }

        if (stampsArpg.size() == 0)
            return;

        geometryArpg.add(GeometrySetting.MESH_KEY_STAMPS, stampsArpg);
        geometryArpg.add(GeometrySetting.MESH_KEY_QUAD_STAMPS, ArpgUtility.toIndexBuffer(quadStamps, faceCount));
    }

    private static int[] resolveFileVertices(RiggedMeshStruct riggedMeshStruct) {

        int[] fileVertices = new int[riggedMeshStruct.getVertexCount()];
        Object2IntOpenHashMap<String> key2File = new Object2IntOpenHashMap<>();
        StringBuilder stringBuilder = new StringBuilder();

        key2File.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        Arrays.fill(fileVertices, EngineSetting.INDEX_NOT_FOUND);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++) {

                int vertexIndex = riggedMeshStruct.getFaceVertex(f, c);

                stringBuilder.setLength(0);
                appendVertexKey(riggedMeshStruct, vertexIndex, stringBuilder);

                String vertexKey = stringBuilder.toString();

                if (key2File.getInt(vertexKey) == EngineSetting.INDEX_NOT_FOUND)
                    key2File.put(vertexKey, key2File.size());

                fileVertices[vertexIndex] = key2File.getInt(vertexKey);
            }

        return fileVertices;
    }

    private static int[] resolveFileOrder(int[] fileVertices) {

        int count = 0;

        for (int fileVertex : fileVertices)
            count = Math.max(count, fileVertex + 1);

        int[] vertices = new int[count];

        for (int v = 0; v < fileVertices.length; v++)
            if (fileVertices[v] != EngineSetting.INDEX_NOT_FOUND)
                vertices[fileVertices[v]] = v;

        return vertices;
    }

    private static void writeVertices(
            RiggedMeshStruct riggedMeshStruct,
            int[] vertices,
            ObjectArrayList<String> boneNames,
            ArpgObjectStruct geometryArpg) {

        float[] positions = new float[vertices.length * GeometrySetting.RIGGED_MESH_POSITION_FLOATS];
        int[] counts = new int[vertices.length];
        int[] fileBones = new int[boneNames.size()];
        ArpgArrayStruct bonesArpg = new ArpgArrayStruct();
        IntArrayList bones = new IntArrayList();
        FloatArrayList weights = new FloatArrayList();

        Arrays.fill(fileBones, EngineSetting.INDEX_NOT_FOUND);

        for (int i = 0; i < vertices.length; i++) {

            int vertexIndex = vertices[i];
            int base = i * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;

            positions[base + EngineSetting.AXIS_X] = riggedMeshStruct.getX(vertexIndex);
            positions[base + EngineSetting.AXIS_Y] = riggedMeshStruct.getY(vertexIndex);
            positions[base + EngineSetting.AXIS_Z] = riggedMeshStruct.getZ(vertexIndex);
            counts[i] = riggedMeshStruct.getInfluenceCount(vertexIndex);

            for (int n = 0; n < counts[i]; n++) {

                int bone = riggedMeshStruct.getInfluenceBone(vertexIndex, n);

                if (fileBones[bone] == EngineSetting.INDEX_NOT_FOUND) {
                    fileBones[bone] = bonesArpg.size();
                    bonesArpg.add(boneNames.get(bone));
                }

                bones.add(fileBones[bone]);
                weights.add(riggedMeshStruct.getInfluenceWeight(vertexIndex, n));
            }
        }

        geometryArpg.add(GeometrySetting.MESH_KEY_POSITIONS, ArpgUtility.toBuffer(positions, positions.length));
        geometryArpg.add(GeometrySetting.MESH_KEY_BONES, bonesArpg);
        geometryArpg.add(GeometrySetting.MESH_KEY_INFLUENCE_COUNTS,
                ArpgUtility.toBuffer(ArpgBufferType.UINT8, counts, counts.length));
        geometryArpg.add(GeometrySetting.MESH_KEY_INFLUENCE_BONES,
                ArpgUtility.toIndexBuffer(bones.elements(), bones.size()));
        geometryArpg.add(GeometrySetting.MESH_KEY_INFLUENCE_WEIGHTS,
                ArpgUtility.toBuffer(weights.elements(), weights.size()));
    }

    private static void writeQuads(
            RiggedMeshStruct riggedMeshStruct,
            int[] fileVertices,
            ArpgObjectStruct geometryArpg) {

        int faceCount = riggedMeshStruct.getFaceCount();
        int[] quads = new int[faceCount * RenderSetting.QUAD_VERTEX_COUNT];
        int[] faceCorners = new int[faceCount];
        boolean triangles = false;
        int[] quadTextures = new int[faceCount];
        int[] quadZones = new int[faceCount];
        int[] uvFlags = new int[faceCount];
        int[] fileTextures = new int[riggedMeshStruct.getTextureCount()];
        int[] fileZones = new int[MeshZone.VALUES.length];
        ArpgArrayStruct texturesArpg = new ArpgArrayStruct();
        ArpgArrayStruct zonesArpg = new ArpgArrayStruct();
        FloatArrayList uvs = new FloatArrayList();

        Arrays.fill(fileTextures, EngineSetting.INDEX_NOT_FOUND);
        Arrays.fill(fileZones, EngineSetting.INDEX_NOT_FOUND);

        for (int f = 0; f < faceCount; f++) {

            int texture = riggedMeshStruct.getFaceTexture(f);
            int zone = riggedMeshStruct.getFaceZone(f).ordinal();

            if (fileTextures[texture] == EngineSetting.INDEX_NOT_FOUND) {
                fileTextures[texture] = texturesArpg.size();
                texturesArpg.add(riggedMeshStruct.getTextureName(texture));
            }

            if (fileZones[zone] == EngineSetting.INDEX_NOT_FOUND) {
                fileZones[zone] = zonesArpg.size();
                zonesArpg.add(ArpgUtility.toEnumName(riggedMeshStruct.getFaceZone(f)));
            }

            faceCorners[f] = riggedMeshStruct.getFaceCornerCount(f);
            triangles |= riggedMeshStruct.isTriangle(f);
            quadTextures[f] = fileTextures[texture];
            quadZones[f] = fileZones[zone];
            uvFlags[f] = riggedMeshStruct.hasAuthoredUVs(f)
                    ? GeometrySetting.RIGGED_MESH_UV_AUTHORED_BIT
                            | riggedMeshStruct.getFacePins(f) << GeometrySetting.RIGGED_MESH_UV_PIN_SHIFT
                    : 0;

            for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++) {

                quads[f * RenderSetting.QUAD_VERTEX_COUNT + c] = fileVertices[riggedMeshStruct.getFaceVertex(f, c)];

                if (riggedMeshStruct.hasAuthoredUVs(f)) {
                    uvs.add(riggedMeshStruct.getFaceU(f, c));
                    uvs.add(riggedMeshStruct.getFaceV(f, c));
                }
            }
        }

        geometryArpg.add(GeometrySetting.MESH_KEY_QUADS, ArpgUtility.toIndexBuffer(quads, quads.length));

        if (triangles)
            geometryArpg.add(GeometrySetting.MESH_KEY_FACE_CORNERS,
                    ArpgUtility.toBuffer(ArpgBufferType.UINT8, faceCorners, faceCount));

        geometryArpg.add(GeometrySetting.MESH_KEY_TEXTURES, texturesArpg);
        geometryArpg.add(GeometrySetting.MESH_KEY_QUAD_TEXTURES, ArpgUtility.toIndexBuffer(quadTextures, faceCount));
        geometryArpg.add(GeometrySetting.MESH_KEY_ZONES, zonesArpg);
        geometryArpg.add(GeometrySetting.MESH_KEY_QUAD_ZONES, ArpgUtility.toIndexBuffer(quadZones, faceCount));
        geometryArpg.add(GeometrySetting.MESH_KEY_QUAD_UV_FLAGS,
                ArpgUtility.toBuffer(ArpgBufferType.UINT8, uvFlags, faceCount));
        geometryArpg.add(GeometrySetting.MESH_KEY_QUAD_UVS, ArpgUtility.toBuffer(uvs.elements(), uvs.size()));
        writeSeams(riggedMeshStruct, fileVertices, geometryArpg);
    }

    private static void writeSeams(
            RiggedMeshStruct riggedMeshStruct,
            int[] fileVertices,
            ArpgObjectStruct geometryArpg) {

        if (riggedMeshStruct.getSeamCount() == 0)
            return;

        IntArrayList seams = new IntArrayList();

        for (long seamKey : riggedMeshStruct.getSortedSeams()) {

            int vertexA = fileVertices[RiggedMeshStruct.getSeamVertex(seamKey, 0)];
            int vertexB = fileVertices[RiggedMeshStruct.getSeamVertex(seamKey, 1)];

            if (vertexA == EngineSetting.INDEX_NOT_FOUND || vertexB == EngineSetting.INDEX_NOT_FOUND
                    || vertexA == vertexB)
                continue;

            seams.add(vertexA);
            seams.add(vertexB);
        }

        if (!seams.isEmpty())
            geometryArpg.add(GeometrySetting.MESH_KEY_SEAMS, ArpgUtility.toIndexBuffer(seams.elements(), seams.size()));
    }

    private static ArpgObjectStruct writeMasks(RiggedMeshStruct riggedMeshStruct, int[] fileVertices) {

        ArpgObjectStruct masksArpg = new ArpgObjectStruct();
        IntArrayList vertices = new IntArrayList();
        FloatArrayList values = new FloatArrayList();

        for (int channel = 0; channel < GeometrySetting.RIGGED_MESH_MASK_CHANNELS.length; channel++) {

            vertices.clear();
            values.clear();

            for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++) {

                float value = riggedMeshStruct.getMask(v, channel);

                if (fileVertices[v] == EngineSetting.INDEX_NOT_FOUND || value <= 0f)
                    continue;

                vertices.add(fileVertices[v]);
                values.add(value);
            }

            if (vertices.isEmpty())
                continue;

            ArpgObjectStruct channelArpg = new ArpgObjectStruct();

            channelArpg.add(GeometrySetting.MESH_KEY_VERTICES,
                    ArpgUtility.toIndexBuffer(vertices.elements(), vertices.size()));
            channelArpg.add(GeometrySetting.MESH_KEY_VALUES, ArpgUtility.toBuffer(values.elements(), values.size()));
            masksArpg.add(GeometrySetting.RIGGED_MESH_MASK_CHANNELS[channel], channelArpg);
        }

        return masksArpg;
    }

    private static ArpgObjectStruct writeMorphs(RiggedMeshStruct riggedMeshStruct, int[] fileVertices) {

        ArpgObjectStruct morphsArpg = new ArpgObjectStruct();
        IntArrayList vertices = new IntArrayList();
        FloatArrayList deltas = new FloatArrayList();

        for (int m = 0; m < riggedMeshStruct.getMorphCount(); m++) {

            vertices.clear();
            deltas.clear();

            for (int e = 0; e < riggedMeshStruct.getMorphEntryCount(m); e++) {

                int fileVertex = fileVertices[riggedMeshStruct.getMorphVertex(m, e)];

                if (fileVertex == EngineSetting.INDEX_NOT_FOUND)
                    continue;

                vertices.add(fileVertex);

                for (int a = 0; a < GeometrySetting.RIGGED_MESH_POSITION_FLOATS; a++)
                    deltas.add(riggedMeshStruct.getMorphDelta(m, e, a));
            }

            ArpgObjectStruct morphArpg = new ArpgObjectStruct();

            morphArpg.add(GeometrySetting.MESH_KEY_VERTICES,
                    ArpgUtility.toIndexBuffer(vertices.elements(), vertices.size()));
            morphArpg.add(GeometrySetting.MESH_KEY_DELTAS, ArpgUtility.toBuffer(deltas.elements(), deltas.size()));
            morphsArpg.add(riggedMeshStruct.getMorphName(m), morphArpg);
        }

        return morphsArpg;
    }

    private static void appendVertexKey(
            RiggedMeshStruct riggedMeshStruct,
            int vertexIndex,
            StringBuilder stringBuilder) {

        stringBuilder.append(Float.floatToIntBits(riggedMeshStruct.getX(vertexIndex) + 0f)).append(',')
                .append(Float.floatToIntBits(riggedMeshStruct.getY(vertexIndex) + 0f)).append(',')
                .append(Float.floatToIntBits(riggedMeshStruct.getZ(vertexIndex) + 0f));

        for (int i = 0; i < riggedMeshStruct.getInfluenceCount(vertexIndex); i++)
            stringBuilder.append('|').append(riggedMeshStruct.getInfluenceBone(vertexIndex, i)).append(':')
                    .append(Float.floatToIntBits(riggedMeshStruct.getInfluenceWeight(vertexIndex, i)));

        if (riggedMeshStruct.hasNormals())
            stringBuilder.append('/').append(riggedMeshStruct.getNormal(vertexIndex));
    }
}

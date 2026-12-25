package editor.bootstrap.charactereditorpipeline.util;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.mesh.MeshZone;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntArrays;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CharacterLoopUtility extends EngineUtility {

    /*
     * Stateless work on a character mesh's open edge loops, the rims of its
     * holes and of the parts joined to it. A loop is walked along the edges
     * a face uses in its own winding that no face uses the other way, so
     * every loop runs the way the faces beside it wind; its centre, its
     * Newell normal (pointing into a hole the surrounding faces open, out of
     * a rim a part's faces end at) and its mean radius are measured from the
     * vertices' positions. Cards (hair-zone faces: hair, fur) are strands
     * over a surface, never the surface itself, so their rims are never
     * loops. Callers hand in the scratch the walk needs.
     */

    // Loops \\

    public static int collectLoops(
            RiggedMeshStruct riggedMeshStruct,
            BooleanArrayList faces,
            LongOpenHashSet directedEdges,
            IntArrayList next,
            ObjectArrayList<IntArrayList> loops) {

        directedEdges.clear();
        next.clear();
        next.size(riggedMeshStruct.getVertexCount());

        for (int v = 0; v < next.size(); v++)
            next.set(v, EngineSetting.INDEX_NOT_FOUND);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (isLooped(riggedMeshStruct, faces, f))
                for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                    int a = riggedMeshStruct.getFaceVertex(f, c);
                    int b = riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c));

                    if (a != b)
                        directedEdges.add(toDirectedKey(a, b));
                }

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (isLooped(riggedMeshStruct, faces, f))
                for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                    int a = riggedMeshStruct.getFaceVertex(f, c);
                    int b = riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c));

                    if (a != b && !directedEdges.contains(toDirectedKey(b, a)))
                        next.set(a, b);
                }

        int count = 0;

        for (int start = 0; start < next.size(); start++) {

            if (next.getInt(start) == EngineSetting.INDEX_NOT_FOUND)
                continue;

            if (loops.size() <= count)
                loops.add(new IntArrayList());

            if (walkLoop(next, start, loops.get(count)))
                count++;
        }

        return count;
    }

    private static boolean isLooped(RiggedMeshStruct riggedMeshStruct, BooleanArrayList faces, int faceIndex) {
        return (faces == null || faces.getBoolean(faceIndex)) && isSurface(riggedMeshStruct, faceIndex);
    }

    public static boolean isSurface(RiggedMeshStruct riggedMeshStruct, int faceIndex) {
        return riggedMeshStruct.getFaceZone(faceIndex) != MeshZone.HAIR;
    }

    private static boolean walkLoop(IntArrayList next, int start, IntArrayList loop) {

        loop.clear();

        int vertex = start;

        while (vertex != EngineSetting.INDEX_NOT_FOUND && next.getInt(vertex) != EngineSetting.INDEX_NOT_FOUND) {

            int following = next.getInt(vertex);

            loop.add(vertex);
            next.set(vertex, EngineSetting.INDEX_NOT_FOUND);
            vertex = following;

            if (vertex == start)
                return loop.size() >= CharacterEditorSetting.CHARACTER_LOOP_MIN_VERTICES;
        }

        return false;
    }

    public static int findNearestLoop(
            RiggedMeshStruct riggedMeshStruct,
            ObjectArrayList<IntArrayList> loops,
            int count,
            Vector3 point,
            Vector3 centreScratch) {

        int nearest = EngineSetting.INDEX_NOT_FOUND;
        float best = Float.POSITIVE_INFINITY;

        for (int i = 0; i < count; i++) {

            resolveCentre(riggedMeshStruct, loops.get(i), centreScratch);

            float distance = CharacterMeshUtility.distanceSquared(centreScratch, point);

            if (distance < best) {
                best = distance;
                nearest = i;
            }
        }

        return nearest;
    }

    public static void reverse(IntArrayList loop) {
        IntArrays.reverse(loop.elements(), 0, loop.size());
    }

    // Measure \\

    public static void resolveCentre(RiggedMeshStruct riggedMeshStruct, IntArrayList loop, Vector3 out) {

        out.set(0f, 0f, 0f);

        for (int i = 0; i < loop.size(); i++)
            out.add(
                    riggedMeshStruct.getX(loop.getInt(i)), riggedMeshStruct.getY(loop.getInt(i)),
                    riggedMeshStruct.getZ(loop.getInt(i)));

        out.divide(Math.max(1, loop.size()));
    }

    public static void resolveNormal(RiggedMeshStruct riggedMeshStruct, IntArrayList loop, Vector3 out) {

        out.set(0f, 0f, 0f);

        for (int i = 0; i < loop.size(); i++) {

            int a = loop.getInt(i);
            int b = loop.getInt((i + 1) % loop.size());

            CharacterMeshUtility.addNewellEdge(riggedMeshStruct, a, b, out);
        }

        float length = out.length();

        if (length > 0f)
            out.divide(length);
    }

    public static float resolveRadius(RiggedMeshStruct riggedMeshStruct, IntArrayList loop, Vector3 centre) {

        float total = 0f;

        for (int i = 0; i < loop.size(); i++) {

            int v = loop.getInt(i);
            float dx = riggedMeshStruct.getX(v) - centre.x;
            float dy = riggedMeshStruct.getY(v) - centre.y;
            float dz = riggedMeshStruct.getZ(v) - centre.z;

            total += (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        }

        return total / Math.max(1, loop.size());
    }

    public static int resolveHeaviestBone(RiggedMeshStruct riggedMeshStruct, IntArrayList loop, float[] boneTotals) {

        Arrays.fill(boneTotals, 0f);

        int heaviest = EngineSetting.INDEX_NOT_FOUND;

        for (int i = 0; i < loop.size(); i++) {

            int v = loop.getInt(i);

            for (int n = 0; n < riggedMeshStruct.getInfluenceCount(v); n++) {

                int bone = riggedMeshStruct.getInfluenceBone(v, n);

                boneTotals[bone] += riggedMeshStruct.getInfluenceWeight(v, n);

                if (heaviest == EngineSetting.INDEX_NOT_FOUND || boneTotals[bone] > boneTotals[heaviest])
                    heaviest = bone;
            }
        }

        return heaviest;
    }

    // Utility \\

    public static long toDirectedKey(int from, int to) {
        return (long) from << Integer.SIZE | to;
    }
}

#version 330 core

/*
 * The World Editor on a globe world, drawn by one ray-cast pass: each pixel's ray strikes the globe, finds the face
 * and texel of the side-by-side cube images it lands on, reads the page of the map that lies there at the detail the
 * pixel needs, or the nearest coarser one ready, and shows the Biomes and Heights layers there, a texel
 * grid once texels grow large on screen, the block cube inside the globe with its edges and corners traced on the
 * surface while the Cube layer shows, and the brush, footprint and selection box outlines on the face they lie on.
 */

#include "includes/GlobeFace.glsl"
#include "editor/includes/GlobeView.glsl"
#include "editor/includes/BrushTip.glsl"

in vec2 vQuadUV;

uniform sampler2D u_pageAtlas;
uniform sampler2D u_pageTable;
uniform float     u_topLevel;
uniform float     u_showBiomes;
uniform float     u_showHeights;
uniform float     u_overlayAlpha;
uniform float     u_faceTexels;

uniform float u_brushFace;
uniform vec2  u_brushCenter;
uniform float u_brushRadius;

uniform float u_footprintFace;
uniform vec2  u_footprintCenter;
uniform float u_footprintRadius;

uniform float u_showBox;
uniform vec4  u_boxRect;

uniform float u_showCube;
uniform vec3  u_cubeAxisX;
uniform vec3  u_cubeAxisY;
uniform vec3  u_cubeAxisZ;

uniform vec4  u_gridColor;
uniform float u_gridTexelPixels;
uniform vec4  u_emptyColor;
uniform vec4  u_cubeColor;
uniform vec4  u_cubeEdgeColor;
uniform float u_cubeSurfaceOpacity;
uniform float u_cubeFadeNear;
uniform float u_cubeFadeFar;
uniform float u_cornerRadius;

out vec4 FragColor;

const float CUBE_HALF            = 0.57735027;
const float CUBE_CORNER_SOFTNESS = 1.2;
const float CUBE_SHADE_FLOOR     = 0.55;
const float GLOBE_SHADE_FLOOR    = 0.7;
const float GLOBE_EPSILON        = 1e-6;
const float CUBE_FACE_EPSILON    = 1e-4;
const float TEXEL_EDGE_INSET     = 1e-3;
const float BYTE_SCALE           = 255.0;
const int   PAGE_TEXELS          = ENGINE_WORLD_MAP_PAGE_TEXELS;

bool onFacePlane(vec3 d, int face, out vec2 texel) {
    float major = dot(d, GLOBE_FACE_NORMAL[face]);
    vec2  plane = vec2(dot(d, GLOBE_FACE_S[face]), dot(d, GLOBE_FACE_T[face]));

    texel = (plane / max(major, GLOBE_EPSILON) + 1.0) * 0.5 * u_faceTexels;

    return major > 0.0;
}

int pagesPerSide(int level) {
    int levelTexels = (int(u_faceTexels) + (1 << level) - 1) >> level;

    return (levelTexels + PAGE_TEXELS - 1) / PAGE_TEXELS;
}

vec4 readMap(vec3 d, int face, vec2 texel) {
    float major = dot(d, GLOBE_FACE_NORMAL[face]);
    float span  = max(length(dFdx(d)), length(dFdy(d))) * 0.5 * u_faceTexels / major;
    int   level = int(clamp(floor(log2(max(span, 1.0)) + 0.5), 0.0, u_topLevel));
    int   row   = 0;

    for (int i = 0; i < level; i++)
        row += pagesPerSide(i);

    ivec2 page  = (ivec2(texel) >> level) / PAGE_TEXELS;
    ivec4 entry = ivec4(texelFetch(
            u_pageTable, ivec2(face * pagesPerSide(level) + page.x, row + page.y), 0) * BYTE_SCALE + 0.5);

    if (entry.a == 0)
        return vec4(u_emptyColor.rgb, 0.5);

    return texelFetch(u_pageAtlas, entry.rg * PAGE_TEXELS + (ivec2(texel) >> entry.b) % PAGE_TEXELS, 0);
}

float brushOutline(vec3 d) {
    vec2 texel;

    if (u_brushFace < 0.0 || !onFacePlane(d, int(u_brushFace), texel))
        return 0.0;

    vec2 offset = (texel - u_brushCenter) / u_brushRadius * vec2(1.0, -1.0);

    return resolveBrushRing(resolveBrushTipDistance(offset));
}

float footprintOutline(vec3 d) {
    vec2 texel;

    if (u_footprintRadius <= 0.0 || !onFacePlane(d, int(u_footprintFace), texel))
        return 0.0;

    return resolveBrushRing(length(texel - u_footprintCenter) / u_footprintRadius);
}

float boxOutline(int face, vec2 texel) {
    if (u_showBox < 0.5 || float(face) != floor(u_boxRect.x / u_faceTexels))
        return 0.0;

    vec2  image  = vec2(float(face) * u_faceTexels + texel.x, texel.y);
    vec2  inside = min(image - u_boxRect.xy, u_boxRect.zw - image);
    float edge   = min(inside.x, inside.y);
    float pixel  = fwidth(edge);

    return edge < 0.0 ? 0.0 : 1.0 - smoothstep(u_ringWidth * pixel, (u_ringWidth + 1.0) * pixel, edge);
}

float texelGrid(vec2 texel) {
    vec2  span  = fwidth(texel);
    float shown = smoothstep(1.0 / u_gridTexelPixels, 0.5 / u_gridTexelPixels, max(span.x, span.y));
    vec2  line  = abs(fract(texel + 0.5) - 0.5) / max(span, vec2(GLOBE_EPSILON));

    return shown * (1.0 - smoothstep(0.0, 1.0, min(line.x, line.y)));
}

vec3 toCube(vec3 d) {
    return vec3(dot(d, u_cubeAxisX), dot(d, u_cubeAxisY), dot(d, u_cubeAxisZ));
}

vec4 cubeTrace(vec3 d) {
    vec3  a      = abs(toCube(d));
    float high   = max(a.x, max(a.y, a.z));
    float low    = min(a.x, min(a.y, a.z));
    float middle = a.x + a.y + a.z - high - low;
    float gap    = high - middle;
    float edge   = 1.0 - smoothstep(u_ringWidth * fwidth(gap), (u_ringWidth + 1.0) * fwidth(gap), gap);
    float corner = 1.0 - smoothstep(u_cornerRadius, u_cornerRadius * CUBE_CORNER_SOFTNESS, high - low);

    return vec4(u_cubeEdgeColor.rgb, max(edge, corner) * u_cubeEdgeColor.a);
}

vec4 innerCube(vec3 origin, vec3 ray) {
    vec3 o     = toCube(origin);
    vec3 r     = toCube(ray);
    vec3 inv   = 1.0 / r;
    vec3 enter = (-CUBE_HALF - o) * inv;
    vec3 leave = (CUBE_HALF - o) * inv;
    vec3 lo    = min(enter, leave);
    vec3 hi    = max(enter, leave);
    float t0   = max(lo.x, max(lo.y, lo.z));
    float t1   = min(hi.x, min(hi.y, hi.z));

    if (t0 > t1 || t1 < 0.0)
        return vec4(0.0);

    vec3  q      = abs(o + r * t0) / CUBE_HALF;
    float high   = max(q.x, max(q.y, q.z));
    float middle = q.x + q.y + q.z - high - min(q.x, min(q.y, q.z));
    float edge   = 1.0 - smoothstep(0.0, u_ringWidth * fwidth(middle) + fwidth(middle), 1.0 - middle);
    vec3  normal = step(vec3(high - CUBE_FACE_EPSILON), q) * sign(o + r * t0);
    float shade  = mix(CUBE_SHADE_FLOOR, 1.0, abs(dot(normal, r)));

    return vec4(mix(u_cubeColor.rgb * shade, u_cubeEdgeColor.rgb, edge), 1.0);
}

void main() {
    vec2  ndc    = vQuadUV * 2.0 - 1.0;
    vec3  ray    = resolveGlobeRay(ndc);
    vec3  point;

    if (!strikeGlobe(ray, point))
        discard;

    int  face  = locateGlobeFace(point);
    vec2 texel;

    onFacePlane(point, face, texel);
    texel = clamp(texel, vec2(0.0), vec2(u_faceTexels - TEXEL_EDGE_INSET));

    vec4 land  = readMap(point, face, texel);
    vec3 color = u_showBiomes > 0.5 ? land.rgb : u_emptyColor.rgb;

    if (u_showHeights > 0.5)
        color = mix(color, vec3(land.a), u_overlayAlpha);

    color *= mix(GLOBE_SHADE_FLOOR, 1.0, max(dot(point, -ray), 0.0));
    color  = mix(color, u_gridColor.rgb, texelGrid(texel) * u_gridColor.a);

    if (u_showCube > 0.5) {
        vec4  inner = innerCube(u_globeCamera, ray);
        vec4  trace = cubeTrace(point);
        float shown = smoothstep(u_cubeFadeNear, u_cubeFadeFar, length(u_globeCamera) - 1.0) * inner.a;

        color = mix(inner.rgb, color, mix(1.0, u_cubeSurfaceOpacity, shown));
        color = mix(color, trace.rgb, trace.a);
    }

    float outline = max(brushOutline(point), max(footprintOutline(point), boxOutline(face, texel)));

    FragColor = vec4(mix(color, u_ringColor.rgb, outline * u_ringColor.a), 1.0);
}

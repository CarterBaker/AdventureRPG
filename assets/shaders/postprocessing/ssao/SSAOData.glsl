/*
 * The ambient occlusion pass's samples, a hemisphere kernel filled once by SSAOSystem, its radius and bias, and the
 * small noise texture that turns the kernel per pixel.
 */

layout(std140) uniform SSAOData {
    vec4  u_samples[ENGINE_SSAO_KERNEL_SIZE];
    float u_radius;
    float u_bias;
};

uniform sampler2D u_texNoise;

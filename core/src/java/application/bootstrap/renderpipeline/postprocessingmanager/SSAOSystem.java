package application.bootstrap.renderpipeline.postprocessingmanager;

import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.pass.PassInstance;
import application.bootstrap.shaderpipeline.passmanager.PassManager;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.shaderpipeline.ubo.UBOHandle;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector4;

public class SSAOSystem extends SystemPackage {

    /*
     * Renders the SSAO occlusion pass into SSAOScene each frame from the
     * world G-buffer's normal and depth. The sample kernel and noise texture
     * are generated once at awake and the noise texture is released with the
     * context. The world target is queued ahead of this pass every frame, so
     * the occlusion always reads the G-buffer drawn with this frame's camera.
     * The result is consumed by LightingSystem, never composited.
     */

    // Internal
    private PassManager passManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private UBOManager uboManager;
    private WorldSystem worldSystem;
    private TextureManager textureManager;

    // Render Target
    private PassInstance ssaoPassInstance;
    private FBOInstance ssaoFBOInstance;
    private int noiseTexture;

    // Internal \\

    @Override
    protected void get() {

        this.passManager = get(PassManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.uboManager = get(UBOManager.class);
        this.worldSystem = get(WorldSystem.class);
        this.textureManager = get(TextureManager.class);
    }

    @Override
    protected void awake() {

        this.ssaoPassInstance = passManager.clonePass(RenderSetting.PASS_SSAO);
        this.ssaoFBOInstance = fboManager.cloneFbo(RenderSetting.FBO_SSAO, context.getWindow());
        this.noiseTexture = textureManager.createFloatTexture2D(
                generateNoise(),
                RenderSetting.SSAO_NOISE_SIZE,
                RenderSetting.SSAO_NOISE_SIZE,
                RenderSetting.SSAO_NOISE_CHANNELS,
                EngineSetting.GL_REPEAT,
                EngineSetting.GL_NEAREST);

        FBOInstance worldFBOInstance = worldSystem.getWorldFbo();
        MaterialInstance materialInstance = ssaoPassInstance.getModelInstance().getMaterial();

        materialInstance.setUniform(
                RenderSetting.UNIFORM_G_NORMAL,
                worldFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_NORMAL));
        materialInstance.setUniform(RenderSetting.UNIFORM_G_DEPTH, worldFBOInstance.getDepthTexture());
        materialInstance.setUniform(RenderSetting.UNIFORM_SSAO_NOISE, noiseTexture);

        UBOHandle ssaoDataUBOHandle = uboManager.getUBOHandleFromUBOName(RenderSetting.SSAO_DATA_UBO);

        ssaoDataUBOHandle.updateUniform(RenderSetting.UNIFORM_SSAO_SAMPLES, generateKernel());
        ssaoDataUBOHandle.updateUniform(RenderSetting.UNIFORM_SSAO_RADIUS, RenderSetting.SSAO_RADIUS);
        ssaoDataUBOHandle.updateUniform(RenderSetting.UNIFORM_SSAO_BIAS, RenderSetting.SSAO_BIAS);
        uboManager.push(ssaoDataUBOHandle);
    }

    @Override
    protected void update() {

        renderManager.ensureFboRendered(worldSystem.getWorldFbo(), context.getWindow());
        renderManager.pushRenderCall(
                ssaoPassInstance.getModelInstance(),
                ssaoFBOInstance,
                RenderSetting.PASS_DRAW_DEPTH,
                context.getWindow());
    }

    @Override
    protected void dispose() {
        textureManager.deleteTexture2D(noiseTexture);
    }

    // Utility \\

    private float[] generateNoise() {

        int sampleCount = RenderSetting.SSAO_NOISE_SIZE * RenderSetting.SSAO_NOISE_SIZE;
        float[] noise = new float[sampleCount * RenderSetting.SSAO_NOISE_CHANNELS];
        int index = 0;

        for (int i = 0; i < sampleCount; i++) {
            noise[index++] = randomSigned();
            noise[index++] = randomSigned();
            noise[index++] = 0f;
        }

        return noise;
    }

    private Vector4[] generateKernel() {

        Vector4[] kernel = new Vector4[RenderSetting.SSAO_KERNEL_SIZE];

        for (int i = 0; i < RenderSetting.SSAO_KERNEL_SIZE; i++) {

            float x = randomSigned();
            float y = randomSigned();
            float z = (float) Math.random();

            float length = (float) Math.sqrt(x * x + y * y + z * z);

            x /= length;
            y /= length;
            z /= length;

            float t = (float) i / RenderSetting.SSAO_KERNEL_SIZE;
            float scale = RenderSetting.SSAO_KERNEL_MIN_SCALE + t * t * (1f - RenderSetting.SSAO_KERNEL_MIN_SCALE);

            kernel[i] = new Vector4(x * scale, y * scale, z * scale, 0f);
        }

        return kernel;
    }

    private float randomSigned() {
        return (float) Math.random() * RenderSetting.SSAO_SIGNED_SPAN - 1f;
    }

    // Accessible \\

    public FBOInstance getSsaoFbo() {
        return ssaoFBOInstance;
    }
}
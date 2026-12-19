package application.bootstrap.renderpipeline.fbomanager;

import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.AttachmentStruct;
import application.bootstrap.renderpipeline.fbo.FBOData;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbo.FBOSizingStrategy;
import engine.graphics.color.Color;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class FBOBuilder extends BuilderPackage {

    /*
     * Turns a framebuffer file's tree into FBOData, one to each entry of its fbos array, and builds the GL-backed
     * FBOInstance for an FBOData the first time it is asked for. Texture allocation, attachment and the completeness
     * check all happen here, so FBOManager makes no GL calls of its own.
     */

    // Build \\

    ObjectArrayList<FBOData> buildData(ArpgObjectStruct arpg) {

        ArpgArrayStruct fbosArpg = ArpgUtility.validateArray(arpg, RenderSetting.FBO_KEY_ENTRIES);
        ObjectArrayList<FBOData> dataList = new ObjectArrayList<>(fbosArpg.size());

        for (int i = 0; i < fbosArpg.size(); i++)
            dataList.add(buildDataEntry(fbosArpg.get(i).getAsObject()));

        return dataList;
    }

    FBOInstance buildInstance(FBOData fboData) {

        int width = fboData.getSizingStrategy() == FBOSizingStrategy.FIXED
                ? fboData.getWidth()
                : fboData.scaleWindowDimension(settings.windowWidth);
        int height = fboData.getSizingStrategy() == FBOSizingStrategy.FIXED
                ? fboData.getHeight()
                : fboData.scaleWindowDimension(settings.windowHeight);

        IntArrayList framebuffers = new IntArrayList();
        IntArrayList textures = new IntArrayList();
        IntArrayList depthTextures = new IntArrayList();

        ObjectArrayList<AttachmentStruct> attachments = fboData.getAttachments();

        for (int i = 0; i < attachments.size(); i++) {
            AttachmentStruct attachmentStruct = attachments.get(i);
            int textureID = FBOGLSLUtility.genTexture();

            FBOGLSLUtility.bindTexture(textureID);

            if (attachmentStruct.isDepth()) {
                FBOGLSLUtility.texImage2DDepth(width, height);
                FBOGLSLUtility.texParameterNearest();
                depthTextures.add(textureID);
            } else {
                FBOGLSLUtility.texImage2DColor(attachmentStruct.getInternalFormat(), width, height);
                FBOGLSLUtility.texParameterLinear();
                textures.add(textureID);
            }

            FBOGLSLUtility.unbindTexture();
        }

        framebuffers.add(buildFramebuffer(fboData, textures, depthTextures));

        FBOInstance fboInstance = create(FBOInstance.class);

        fboInstance.constructor(fboData, framebuffers, textures, depthTextures, width, height);

        return fboInstance;
    }

    int buildFramebuffer(FBOData fboData, IntArrayList textures, IntArrayList depthTextures) {

        int framebufferID = FBOGLSLUtility.genFramebuffer();

        FBOGLSLUtility.bindFramebuffer(framebufferID);

        ObjectArrayList<AttachmentStruct> attachments = fboData.getAttachments();
        int colorIndex = 0;
        int depthIndex = 0;

        for (int i = 0; i < attachments.size(); i++) {

            if (attachments.get(i).isDepth()) {
                FBOGLSLUtility.framebufferTexture2DDepth(depthTextures.getInt(depthIndex));
                depthIndex++;
            } else {
                FBOGLSLUtility.framebufferTexture2DColor(textures.getInt(colorIndex), colorIndex);
                colorIndex++;
            }
        }

        if (colorIndex > 0)
            FBOGLSLUtility.drawBuffers(colorIndex);

        if (FBOGLSLUtility.checkFramebufferStatus() != EngineSetting.GL_FRAMEBUFFER_COMPLETE)
            throwException("Framebuffer is incomplete for: " + fboData.getName());

        FBOGLSLUtility.unbindFramebuffer();

        return framebufferID;
    }

    // Utility \\

    private FBOData buildDataEntry(ArpgObjectStruct arpg) {

        String name = ArpgUtility.validateString(arpg, RenderSetting.FBO_KEY_NAME);
        FBOSizingStrategy fboSizingStrategy = FBOSizingStrategy.valueOf(ArpgUtility.getString(
                arpg, RenderSetting.FBO_KEY_SIZING_STRATEGY, RenderSetting.FBO_DEFAULT_SIZING_STRATEGY));
        int width = ArpgUtility.getInt(arpg, RenderSetting.FBO_KEY_WIDTH, settings.windowWidth);
        int height = ArpgUtility.getInt(arpg, RenderSetting.FBO_KEY_HEIGHT, settings.windowHeight);
        boolean premultipliedBlend = ArpgUtility.getBoolean(arpg, RenderSetting.FBO_KEY_PREMULTIPLIED_BLEND, false);
        boolean premultipliedBlit = ArpgUtility.getBoolean(arpg, RenderSetting.FBO_KEY_PREMULTIPLIED_BLIT, false);
        boolean resolveBlit = ArpgUtility.getBoolean(arpg, RenderSetting.FBO_KEY_RESOLVE_BLIT, false);
        Color clearColor = parseClearColor(arpg);
        float resolutionScale = ArpgUtility.getFloat(
                arpg, RenderSetting.FBO_KEY_RESOLUTION_SCALE, RenderSetting.DEFAULT_FBO_RESOLUTION_SCALE);

        if (resolutionScale <= 0f || resolutionScale > 1f)
            throwException("FBO \"" + name + "\" resolutionScale must be greater than 0.0 and at most 1.0, got: "
                    + resolutionScale);

        ArpgArrayStruct attachmentsArpg = ArpgUtility.validateArray(arpg, RenderSetting.FBO_KEY_ATTACHMENTS);
        ObjectArrayList<AttachmentStruct> attachments = new ObjectArrayList<>(attachmentsArpg.size());

        for (int i = 0; i < attachmentsArpg.size(); i++) {
            ArpgObjectStruct attachmentArpg = attachmentsArpg.get(i).getAsObject();
            boolean isDepth = ArpgUtility.getString(attachmentArpg, RenderSetting.FBO_KEY_ATTACHMENT_TYPE,
                    RenderSetting.FBO_ATTACHMENT_TYPE_COLOR).equals(RenderSetting.FBO_ATTACHMENT_TYPE_DEPTH);
            String formatName = ArpgUtility.getString(attachmentArpg, RenderSetting.FBO_KEY_ATTACHMENT_FORMAT,
                    isDepth ? RenderSetting.FBO_DEFAULT_DEPTH_FORMAT : RenderSetting.FBO_DEFAULT_COLOR_FORMAT);
            String attachmentName = ArpgUtility.getString(attachmentArpg, RenderSetting.FBO_KEY_ATTACHMENT_NAME, "");

            attachments.add(new AttachmentStruct(attachmentName, isDepth, resolveInternalFormat(name, formatName)));
        }

        return new FBOData(name, attachments, fboSizingStrategy, width, height, premultipliedBlend, premultipliedBlit,
                resolveBlit, clearColor, resolutionScale);
    }

    private Color parseClearColor(ArpgObjectStruct arpg) {

        if (!arpg.has(RenderSetting.FBO_KEY_CLEAR_COLOR))
            return new Color(EngineSetting.COLOR_CLEAR);

        ArpgArrayStruct clearColorArpg = ArpgUtility.validateArray(
                arpg, RenderSetting.FBO_KEY_CLEAR_COLOR, EngineSetting.COLOR_CHANNEL_COUNT);

        return new Color(
                clearColorArpg.get(EngineSetting.RGBA_RED_OFFSET).getAsFloat(),
                clearColorArpg.get(EngineSetting.RGBA_GREEN_OFFSET).getAsFloat(),
                clearColorArpg.get(EngineSetting.RGBA_BLUE_OFFSET).getAsFloat(),
                clearColorArpg.get(EngineSetting.RGBA_ALPHA_OFFSET).getAsFloat());
    }

    private int resolveInternalFormat(String fboName, String formatName) {

        for (int i = 0; i < RenderSetting.FBO_FORMAT_NAMES.length; i++)
            if (RenderSetting.FBO_FORMAT_NAMES[i].equals(formatName))
                return RenderSetting.FBO_FORMAT_VALUES[i];

        return throwException("FBO \"" + fboName + "\" names an unknown attachment format: " + formatName);
    }
}

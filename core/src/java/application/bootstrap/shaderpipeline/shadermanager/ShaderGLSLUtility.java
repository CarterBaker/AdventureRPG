package application.bootstrap.shaderpipeline.shadermanager;

import java.nio.IntBuffer;
import java.util.regex.Matcher;

import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.shader.ShaderSourceStruct;
import application.bootstrap.shaderpipeline.uniforms.ShaderSettingUtility;
import engine.root.EngineContext;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.memory.BufferUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

class ShaderGLSLUtility extends EngineUtility {

    /*
     * GL20/GL30 wrapper for shader program construction, source preprocessing,
     * uniform location queries, UBO block binding, and program deletion.
     * Preprocessing flattens includes and defines every ENGINE_ token the stage
     * uses from EngineSetting. Stateless — all methods are package-private statics.
     */

    // Shader Program Construction \\

    static int createShaderProgram(ShaderSourceStruct shaderSourceStruct) {

        String vertSource = preprocessShaderSource(shaderSourceStruct.getVert());
        String fragSource = preprocessShaderSource(shaderSourceStruct.getFrag());

        int vertShader = compileShaderFromSource(
                EngineSetting.GL_VERTEX_SHADER,
                vertSource,
                shaderSourceStruct.getVert().getShaderName());
        int fragShader = compileShaderFromSource(
                EngineSetting.GL_FRAGMENT_SHADER,
                fragSource,
                shaderSourceStruct.getFrag().getShaderName());

        int tcsShader = 0;
        int tesShader = 0;

        if (shaderSourceStruct.getTCS() != null) {
            String tcsSource = preprocessShaderSource(shaderSourceStruct.getTCS());

            tcsShader = compileShaderFromSource(
                    EngineSetting.GL_TESS_CONTROL_SHADER,
                    tcsSource,
                    shaderSourceStruct.getTCS().getShaderName());
        }

        if (shaderSourceStruct.getTES() != null) {
            String tesSource = preprocessShaderSource(shaderSourceStruct.getTES());

            tesShader = compileShaderFromSource(
                    EngineSetting.GL_TESS_EVALUATION_SHADER,
                    tesSource,
                    shaderSourceStruct.getTES().getShaderName());
        }

        int program = EngineContext.gl20.glCreateProgram();

        if (program == 0)
            throwException("Failed to create shader program: " + shaderSourceStruct.getShaderName());

        EngineContext.gl20.glAttachShader(program, vertShader);
        EngineContext.gl20.glAttachShader(program, fragShader);

        if (tcsShader != 0)
            EngineContext.gl20.glAttachShader(program, tcsShader);

        if (tesShader != 0)
            EngineContext.gl20.glAttachShader(program, tesShader);

        EngineContext.gl20.glLinkProgram(program);

        IntBuffer statusBuf = BufferUtility.newIntBuffer(1);

        EngineContext.gl20.glGetProgramiv(program, EngineSetting.GL_LINK_STATUS, statusBuf);
        statusBuf.rewind();

        if (statusBuf.get(0) == 0) {
            String log = EngineContext.gl20.glGetProgramInfoLog(program);

            EngineContext.gl20.glDeleteProgram(program);
            EngineContext.gl20.glDeleteShader(vertShader);
            EngineContext.gl20.glDeleteShader(fragShader);

            if (tcsShader != 0)
                EngineContext.gl20.glDeleteShader(tcsShader);

            if (tesShader != 0)
                EngineContext.gl20.glDeleteShader(tesShader);

            throwException("Failed to link shader " + shaderSourceStruct.getShaderName() + ": " + log);
        }

        EngineContext.gl20.glDetachShader(program, vertShader);
        EngineContext.gl20.glDetachShader(program, fragShader);
        EngineContext.gl20.glDeleteShader(vertShader);
        EngineContext.gl20.glDeleteShader(fragShader);

        if (tcsShader != 0) {
            EngineContext.gl20.glDetachShader(program, tcsShader);
            EngineContext.gl20.glDeleteShader(tcsShader);
        }

        if (tesShader != 0) {
            EngineContext.gl20.glDetachShader(program, tesShader);
            EngineContext.gl20.glDeleteShader(tesShader);
        }

        return program;
    }

    // Shader Compilation \\

    private static int compileShaderFromSource(int type, String source, String shaderName) {

        int shaderID = EngineContext.gl20.glCreateShader(type);

        if (shaderID == 0)
            throwException("Invalid shader ID for: " + shaderName);

        EngineContext.gl20.glShaderSource(shaderID, source);
        EngineContext.gl20.glCompileShader(shaderID);

        IntBuffer compiled = BufferUtility.newIntBuffer(1);

        EngineContext.gl20.glGetShaderiv(shaderID, EngineSetting.GL_COMPILE_STATUS, compiled);
        compiled.rewind();

        if (compiled.get(0) == 0) {
            String log = EngineContext.gl20.glGetShaderInfoLog(shaderID);

            EngineContext.gl20.glDeleteShader(shaderID);
            throwException("Failed to compile shader " + shaderName + ": " + log);
        }

        return shaderID;
    }

    // Source Preprocessing \\

    static String preprocessShaderSource(ShaderSourceStruct rootShaderSourceStruct) {

        StringBuilder bodyStringBuilder = new StringBuilder();
        ObjectArrayList<ShaderSourceStruct> includes = rootShaderSourceStruct.getFlattenedIncludes();

        for (int i = 0; i < includes.size(); i++) {
            ShaderSourceStruct shaderSourceStruct = includes.get(i);
            String includeSource = stripDirectives(
                    ShaderParserUtility.convertFileToRawText(shaderSourceStruct.getShaderFile()));

            bodyStringBuilder.append(includeSource).append(ShaderSetting.SHADER_GLSL_INCLUDE_SEPARATOR);
        }

        bodyStringBuilder.append(
                stripDirectives(ShaderParserUtility.convertFileToRawText(rootShaderSourceStruct.getShaderFile())));

        StringBuilder headerStringBuilder = new StringBuilder();
        String version = rootShaderSourceStruct.getVersion();

        if (version != null && !version.isEmpty())
            headerStringBuilder.append(version).append(ShaderSetting.SHADER_GLSL_INCLUDE_SEPARATOR);

        appendSettingDefines(headerStringBuilder, bodyStringBuilder);

        return headerStringBuilder.append(bodyStringBuilder).toString();
    }

    private static void appendSettingDefines(StringBuilder stringBuilder, CharSequence source) {

        Matcher matcher = ShaderSetting.SHADER_GLSL_SETTING_TOKEN_PATTERN.matcher(source);
        ObjectOpenHashSet<String> settingNames = new ObjectOpenHashSet<>();

        while (matcher.find()) {

            String settingName = matcher.group(1);

            if (!settingNames.add(settingName))
                continue;

            stringBuilder.append(ShaderSetting.SHADER_GLSL_DEFINE_DIRECTIVE)
                    .append(ShaderSetting.SHADER_GLSL_SETTING_PREFIX).append(settingName).append(' ')
                    .append(ShaderSettingUtility.resolveLiteral(settingName))
                    .append(ShaderSetting.SHADER_GLSL_LINE_SEPARATOR);
        }

        if (!settingNames.isEmpty())
            stringBuilder.append(ShaderSetting.SHADER_GLSL_LINE_SEPARATOR);
    }

    private static String stripDirectives(String source) {

        String stripped = ShaderSetting.SHADER_GLSL_DIRECTIVE_LINE_PATTERN.matcher(source).replaceAll("");

        return ShaderSetting.SHADER_GLSL_BLANK_RUN_PATTERN.matcher(stripped)
                .replaceAll(ShaderSetting.SHADER_GLSL_INCLUDE_SEPARATOR).trim();
    }

    // Uniform Location \\

    static int getUniformLocation(int programHandle, String uniformName) {
        return EngineContext.gl20.glGetUniformLocation(programHandle, uniformName);
    }

    // UBO Block Binding \\

    static void bindUniformBlock(int programHandle, String blockName, int bindingPoint) {

        int blockIndex = EngineContext.gl30.glGetUniformBlockIndex(programHandle, blockName);

        if (blockIndex == EngineSetting.GL_INVALID_INDEX)
            throwException("Uniform block not found in shader program: " + blockName);

        EngineContext.gl30.glUniformBlockBinding(programHandle, blockIndex, bindingPoint);
    }

    // Shader Disposal \\

    static void deleteShaderProgram(int programHandle) {
        if (programHandle != 0)
            EngineContext.gl20.glDeleteProgram(programHandle);
    }
}

package application.bootstrap.shaderpipeline.shadermanager;

import java.io.File;

import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.shader.ShaderSourceStruct;
import application.bootstrap.shaderpipeline.shader.ShaderType;
import application.bootstrap.shaderpipeline.uniforms.ShaderSettingUtility;
import application.bootstrap.shaderpipeline.uniforms.UniformData;
import application.bootstrap.shaderpipeline.uniforms.UniformType;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShaderBuilder extends BuilderPackage {

    /*
     * Populates ShaderSourceStructs during scan and assembles program-level
     * ShaderSourceStructs from ARPG descriptors. Everything produced here is
     * bootstrap-only and GCs when ShaderLoader self-destructs.
     */

    // Internal
    private ShaderManager shaderManager;
    private ShaderLoader shaderLoader;
    private File root;

    // Internal \\

    @Override
    protected void get() {

        this.shaderManager = get(ShaderManager.class);
        this.shaderLoader = get(ShaderLoader.class);
        this.root = new File(EngineSetting.SHADER_PATH);
    }

    // Parse \\

    void parseShaderFile(ShaderSourceStruct shaderSourceStruct) {

        String rawText = ShaderParserUtility.convertFileToRawText(shaderSourceStruct.getShaderFile());
        ObjectArrayList<String> lines = ShaderParserUtility.convertRawTextToArray(rawText);

        shaderSourceStruct.setBody(ShaderParserUtility.stripDirectives(rawText));
        shaderSourceStruct.setVersion(parseVersionInfo(lines));

        if (shaderSourceStruct.getShaderType() == ShaderType.TCS) {

            int count = parsePatchVertexCount(lines);

            if (count > 0)
                shaderSourceStruct.setPatchVertexCount(count);
        }

        parseUniforms(shaderSourceStruct, lines);
        parseIncludes(shaderSourceStruct, lines);
    }

    // Version \\

    private String parseVersionInfo(ObjectArrayList<String> lines) {

        for (int i = 0; i < lines.size(); i++)
            if (ShaderParserUtility.lineStartsWith(lines.get(i), ShaderSetting.SHADER_GLSL_VERSION_DIRECTIVE))
                return lines.get(i);

        return null;
    }

    // Uniforms \\

    private void parseUniforms(ShaderSourceStruct shaderSourceStruct, ObjectArrayList<String> lines) {

        boolean insideBlock = false;
        String currentBlockName = null;
        int braceDepth = 0;

        for (int i = 0; i < lines.size(); i++) {

            String line = lines.get(i).trim();

            if (line.isEmpty())
                continue;

            if (isUniformBlockStart(line)) {

                currentBlockName = parseUniformBlockName(line);

                if (currentBlockName != null) {
                    insideBlock = true;
                    braceDepth = ShaderParserUtility.countCharInString(line, ShaderSetting.SHADER_GLSL_BLOCK_OPEN)
                            - ShaderParserUtility.countCharInString(line, ShaderSetting.SHADER_GLSL_BLOCK_CLOSE);
                }

                continue;
            }

            if (insideBlock) {

                braceDepth += ShaderParserUtility.countCharInString(line, ShaderSetting.SHADER_GLSL_BLOCK_OPEN)
                        - ShaderParserUtility.countCharInString(line, ShaderSetting.SHADER_GLSL_BLOCK_CLOSE);

                if (braceDepth <= 0) {
                    if (currentBlockName != null)
                        shaderSourceStruct.addBufferBlockName(currentBlockName);

                    currentBlockName = null;
                    insideBlock = false;
                }

                continue;
            }

            if (line.contains(ShaderSetting.SHADER_GLSL_UNIFORM)) {

                String fullDeclaration = line;

                while (fullDeclaration.charAt(fullDeclaration.length() - 1) != ShaderSetting.SHADER_GLSL_STATEMENT_END
                        && i + 1 < lines.size()) {
                    i++;

                    String next = lines.get(i).trim();

                    if (!next.isEmpty())
                        fullDeclaration += " " + next;
                }

                parseUniformDeclaration(fullDeclaration, shaderSourceStruct);
            }
        }
    }

    private boolean isUniformBlockStart(String line) {
        return line.contains(ShaderSetting.SHADER_GLSL_UNIFORM)
                && line.indexOf(ShaderSetting.SHADER_GLSL_BLOCK_OPEN) != EngineSetting.INDEX_NOT_FOUND
                && line.indexOf(ShaderSetting.SHADER_GLSL_STATEMENT_END) == EngineSetting.INDEX_NOT_FOUND
                && !ShaderSetting.SHADER_GLSL_UNIFORM_SAMPLE_PATTERN.matcher(line).matches();
    }

    private String parseUniformBlockName(String line) {
        try {

            int uniformIdx = line.indexOf(ShaderSetting.SHADER_GLSL_UNIFORM);
            int braceIdx = line.indexOf(ShaderSetting.SHADER_GLSL_BLOCK_OPEN);

            if (uniformIdx == EngineSetting.INDEX_NOT_FOUND || braceIdx == EngineSetting.INDEX_NOT_FOUND)
                return null;

            String blockName = line.substring(uniformIdx + ShaderSetting.SHADER_GLSL_UNIFORM.length(), braceIdx).trim();

            blockName = ShaderSetting.SHADER_GLSL_LAYOUT_QUALIFIER_PATTERN.matcher(blockName).replaceAll("").trim();
            return blockName.isEmpty() ? null : blockName;
        } catch (Exception e) {
            return throwException("Failed to parse uniform block name: " + line, e);
        }
    }

    private void parseUniformDeclaration(String declaration, ShaderSourceStruct shaderSourceStruct) {

        declaration = declaration.replace(String.valueOf(ShaderSetting.SHADER_GLSL_STATEMENT_END), "").trim();

        if (declaration.isEmpty()
                || declaration.equals(String.valueOf(ShaderSetting.SHADER_GLSL_BLOCK_CLOSE))
                || declaration.startsWith(ShaderSetting.SHADER_GLSL_STRUCT))
            return;

        if (!declaration.contains(ShaderSetting.SHADER_GLSL_UNIFORM))
            return;

        declaration = ShaderSetting.SHADER_GLSL_UNIFORM_KEYWORD_PATTERN.matcher(declaration).replaceFirst("").trim();

        int lastDelimiter = ShaderParserUtility.findLastTypeDelimiter(declaration);

        if (lastDelimiter == -1)
            return;

        String typeStr = declaration.substring(0, lastDelimiter).trim();
        String namesStr = declaration.substring(lastDelimiter).trim();

        UniformType uniformType = UniformType.fromString(typeStr);

        if (uniformType == null)
            return;

        parseVariableNames(namesStr, uniformType, shaderSourceStruct);
    }

    private void parseVariableNames(
            String namesStr,
            UniformType uniformType,
            ShaderSourceStruct shaderSourceStruct) {

        String[] names = namesStr.split(String.valueOf(ShaderSetting.SHADER_GLSL_NAME_SEPARATOR));

        for (int i = 0; i < names.length; i++) {

            String name = names[i].trim();

            if (name.isEmpty())
                continue;

            int arrayCount = 1;
            String variableName = name;

            int bracketStart = name.indexOf(ShaderSetting.SHADER_GLSL_ARRAY_OPEN);

            if (bracketStart != EngineSetting.INDEX_NOT_FOUND) {

                int bracketEnd = name.indexOf(ShaderSetting.SHADER_GLSL_ARRAY_CLOSE);

                if (bracketEnd > bracketStart) {

                    String countStr = name.substring(bracketStart + 1, bracketEnd).trim();

                    if (countStr.isEmpty())
                        throwException("Unsized arrays not supported: " + name);

                    arrayCount = resolveArrayCount(countStr);

                    if (arrayCount == 0)
                        throwException("Could not resolve array size for: " + name);

                    variableName = name.substring(0, bracketStart).trim();
                }
            }

            shaderSourceStruct.addUniformDeclaration(new UniformData(uniformType, variableName, arrayCount));
        }
    }

    private int resolveArrayCount(String countStr) {
        return countStr.startsWith(ShaderSetting.SHADER_GLSL_SETTING_PREFIX)
                ? ShaderSettingUtility.resolveInt(
                        shaderManager.getSettingName2SettingValue(),
                        countStr.substring(ShaderSetting.SHADER_GLSL_SETTING_PREFIX.length()))
                : ShaderParserUtility.parseIntOrDefault(countStr, 0);
    }

    // Includes \\

    private void parseIncludes(ShaderSourceStruct parentShaderSourceStruct, ObjectArrayList<String> lines) {
        for (int i = 0; i < lines.size(); i++) {

            String line = lines.get(i);

            if (ShaderParserUtility.lineStartsWith(line, ShaderSetting.SHADER_GLSL_INCLUDE_DIRECTIVE)) {

                String includePath = ShaderParserUtility.extractPayloadAfterDirective(line);

                ShaderSourceStruct shaderSourceStruct = includePath == null || includePath.isEmpty()
                        ? null
                        : shaderLoader.getSourceStruct(includePath);

                if (shaderSourceStruct == null)
                    throwException("Shader include not found in "
                            + parentShaderSourceStruct.getShaderName() + ": " + line.trim());

                parentShaderSourceStruct.addDirectInclude(shaderSourceStruct);
            }
        }
    }

    // Build Assembly \\

    ShaderSourceStruct buildAssembly(File arpgFile) {

        String shaderName = FileUtility.getPathWithFileNameWithoutExtension(root, arpgFile);

        ArpgObjectStruct obj = ArpgUtility.loadObject(arpgFile);
        ShaderSourceStruct vertShaderSourceStruct = shaderLoader.getSourceStruct(
                ArpgUtility.validateString(obj, ShaderSetting.SHADER_KEY_VERT));
        ShaderSourceStruct fragShaderSourceStruct = shaderLoader.getSourceStruct(
                ArpgUtility.validateString(obj, ShaderSetting.SHADER_KEY_FRAG));
        ShaderSourceStruct tcsShaderSourceStruct = null, tesSource = null;

        if (vertShaderSourceStruct == null || fragShaderSourceStruct == null)
            throwException("ARPG error: " + arpgFile.getName() + " — vert or frag file not found.");

        if (vertShaderSourceStruct.getShaderType() != ShaderType.VERT
                || fragShaderSourceStruct.getShaderType() != ShaderType.FRAG)
            throwException("ARPG error: " + arpgFile.getName() + " — vert/frag type mismatch.");

        if (obj.has(ShaderSetting.SHADER_KEY_TCS)) {

            tcsShaderSourceStruct = shaderLoader.getSourceStruct(
                    ArpgUtility.validateString(obj, ShaderSetting.SHADER_KEY_TCS));

            if (tcsShaderSourceStruct == null || tcsShaderSourceStruct.getShaderType() != ShaderType.TCS)
                throwException("ARPG error: " + arpgFile.getName() + " — invalid tcs.");
        }

        if (obj.has(ShaderSetting.SHADER_KEY_TES)) {

            tesSource = shaderLoader.getSourceStruct(ArpgUtility.validateString(obj, ShaderSetting.SHADER_KEY_TES));

            if (tesSource == null || tesSource.getShaderType() != ShaderType.TES)
                throwException("ARPG error: " + arpgFile.getName() + " — invalid tes.");
        }

        ShaderSourceStruct shaderSourceStruct = new ShaderSourceStruct(ShaderType.PROGRAM, shaderName, null);

        shaderSourceStruct.setVert(vertShaderSourceStruct);
        shaderSourceStruct.setFrag(fragShaderSourceStruct);
        shaderSourceStruct.setTCS(tcsShaderSourceStruct);
        shaderSourceStruct.setTES(tesSource);

        if (tcsShaderSourceStruct != null)
            shaderSourceStruct.setPatchVertexCount(tcsShaderSourceStruct.getPatchVertexCount());

        return collectIncludes(shaderSourceStruct);
    }

    private ShaderSourceStruct collectIncludes(ShaderSourceStruct shaderSourceStruct) {

        collectStageIncludes(shaderSourceStruct, shaderSourceStruct.getVert());

        if (shaderSourceStruct.getTCS() != null)
            collectStageIncludes(shaderSourceStruct, shaderSourceStruct.getTCS());

        if (shaderSourceStruct.getTES() != null)
            collectStageIncludes(shaderSourceStruct, shaderSourceStruct.getTES());

        collectStageIncludes(shaderSourceStruct, shaderSourceStruct.getFrag());

        return shaderSourceStruct;
    }

    private void collectStageIncludes(
            ShaderSourceStruct shaderSourceStruct,
            ShaderSourceStruct stageShaderSourceStruct) {

        if (stageShaderSourceStruct.getFlattenedIncludes().isEmpty())
            collectPostOrder(stageShaderSourceStruct, stageShaderSourceStruct, new ObjectArrayList<>());

        ObjectArrayList<ShaderSourceStruct> stageIncludes = stageShaderSourceStruct.getFlattenedIncludes();

        for (int i = 0; i < stageIncludes.size(); i++)
            if (!shaderSourceStruct.getFlattenedIncludes().contains(stageIncludes.get(i)))
                shaderSourceStruct.addFlattenedInclude(stageIncludes.get(i));
    }

    private void collectPostOrder(
            ShaderSourceStruct targetShaderSourceStruct,
            ShaderSourceStruct shaderSourceStruct,
            ObjectArrayList<ShaderSourceStruct> visited) {

        if (visited.contains(shaderSourceStruct))
            return;

        visited.add(shaderSourceStruct);

        ObjectArrayList<ShaderSourceStruct> directIncludes = shaderSourceStruct.getDirectIncludes();

        for (int i = 0; i < directIncludes.size(); i++)
            collectPostOrder(targetShaderSourceStruct, directIncludes.get(i), visited);

        if (shaderSourceStruct.getShaderType() == ShaderType.INCLUDE &&
                !targetShaderSourceStruct.getFlattenedIncludes().contains(shaderSourceStruct))
            targetShaderSourceStruct.addFlattenedInclude(shaderSourceStruct);
    }

    private int parsePatchVertexCount(ObjectArrayList<String> lines) {

        for (int i = 0; i < lines.size(); i++) {

            String line = lines.get(i).trim();

            if (line.contains(ShaderSetting.SHADER_GLSL_LAYOUT)
                    && line.contains(ShaderSetting.SHADER_GLSL_VERTICES)
                    && line.contains(ShaderSetting.SHADER_GLSL_OUT)) {

                int verticesIdx = line.indexOf(ShaderSetting.SHADER_GLSL_VERTICES);
                String after = line.substring(verticesIdx + ShaderSetting.SHADER_GLSL_VERTICES.length()).trim();

                if (!after.isEmpty() && after.charAt(0) == ShaderSetting.SHADER_GLSL_ASSIGN) {

                    String rest = after.substring(1).trim();
                    StringBuilder stringBuilder = new StringBuilder();

                    for (int j = 0; j < rest.length(); j++)
                        if (Character.isDigit(rest.charAt(j)))
                            stringBuilder.append(rest.charAt(j));
                        else
                            break;

                    if (stringBuilder.length() > 0)
                        return Integer.parseInt(stringBuilder.toString());
                }
            }
        }

        return 0;
    }
}

package application.bootstrap.shaderpipeline.shadermanager;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import application.bootstrap.shaderpipeline.ShaderSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShaderParserUtility extends EngineUtility {

    /*
     * Stateless text-parsing helpers for reading and pre-processing GLSL source
     * files. Handles comment stripping, directive stripping, line conversion,
     * and token extraction.
     */

    // File Reading \\

    static String convertFileToRawText(File file) {

        try {
            String rawText = Files.readString(file.toPath());

            rawText = stripBlockComments(rawText);
            rawText = stripLineComments(rawText);
            return rawText;
        } catch (IOException e) {
            throwException("Failed reading file: " + file, e);
        }

        return null;
    }

    static ObjectArrayList<String> convertRawTextToArray(String rawText) {

        ObjectArrayList<String> result = new ObjectArrayList<>();

        for (String line : rawText.split(ShaderSetting.SHADER_GLSL_LINE_SEPARATOR)) {
            line = line.trim();

            if (!line.isEmpty())
                result.add(line);
        }

        return result;
    }

    // Comment Stripping \\

    private static String stripLineComments(String text) {

        ObjectArrayList<String> cleaned = new ObjectArrayList<>();

        for (String line : text.split(ShaderSetting.SHADER_GLSL_LINE_SEPARATOR)) {
            int idx = line.indexOf(ShaderSetting.SHADER_GLSL_LINE_COMMENT);

            cleaned.add(idx >= 0 ? line.substring(0, idx).trim() : line);
        }

        return String.join(ShaderSetting.SHADER_GLSL_LINE_SEPARATOR, cleaned);
    }

    static String stripBlockComments(String text) {

        StringBuilder stringBuilder = new StringBuilder();
        int len = text.length();
        int i = 0;

        while (i < len) {

            if (text.startsWith(ShaderSetting.SHADER_GLSL_BLOCK_COMMENT_OPEN, i)) {

                int close = text.indexOf(ShaderSetting.SHADER_GLSL_BLOCK_COMMENT_CLOSE,
                        i + ShaderSetting.SHADER_GLSL_BLOCK_COMMENT_OPEN.length());

                i = close == EngineSetting.INDEX_NOT_FOUND
                        ? len
                        : close + ShaderSetting.SHADER_GLSL_BLOCK_COMMENT_CLOSE.length();
                continue;
            }

            stringBuilder.append(text.charAt(i));
            i++;
        }

        return stringBuilder.toString();
    }

    static String stripDirectives(String source) {

        String stripped = ShaderSetting.SHADER_GLSL_DIRECTIVE_LINE_PATTERN.matcher(source).replaceAll("");

        return ShaderSetting.SHADER_GLSL_BLANK_RUN_PATTERN.matcher(stripped)
                .replaceAll(ShaderSetting.SHADER_GLSL_INCLUDE_SEPARATOR).trim();
    }

    // Token Parsing \\

    static boolean lineStartsWith(String line, String token) {

        if (line == null)
            return false;

        return line.trim().startsWith(token);
    }

    static int countCharInString(String str, char target) {

        int count = 0;

        for (char c : str.toCharArray())
            if (c == target)
                count++;

        return count;
    }

    static int findLastTypeDelimiter(String declaration) {

        boolean foundNonSpace = false;

        for (int i = declaration.length() - 1; i >= 0; i--) {

            char c = declaration.charAt(i);

            if (c == ShaderSetting.SHADER_GLSL_NAME_SEPARATOR
                    || c == ShaderSetting.SHADER_GLSL_ARRAY_OPEN
                    || c == ShaderSetting.SHADER_GLSL_ARRAY_CLOSE) {
                foundNonSpace = true;
                continue;
            }

            if (Character.isWhitespace(c) && foundNonSpace)
                return i;

            if (!Character.isWhitespace(c))
                foundNonSpace = true;
        }

        return -1;
    }

    static int parseIntOrDefault(String str, int defaultValue) {
        try {
            return Integer.parseInt(str.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    static String extractPayloadAfterDirective(String line) {

        if (line == null)
            return null;

        String result = ShaderSetting.SHADER_GLSL_DIRECTIVE_PREFIX_PATTERN.matcher(line).replaceFirst("").trim();

        if (isWrapped(result, ShaderSetting.SHADER_GLSL_QUOTE, ShaderSetting.SHADER_GLSL_QUOTE)
                || isWrapped(result, ShaderSetting.SHADER_GLSL_ANGLE_OPEN, ShaderSetting.SHADER_GLSL_ANGLE_CLOSE))
            result = result.substring(1, result.length() - 1).trim();

        return result;
    }

    private static boolean isWrapped(String text, String open, String close) {
        return text.length() > 1 && text.startsWith(open) && text.endsWith(close);
    }
}
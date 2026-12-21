package engine.util.arpg;

import java.util.Base64;

import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.root.StructPackage;
import engine.root.UtilityPackage.InternalException;

class ArpgTextUtility extends EngineUtility {

    /*
     * Reads and writes the ARPG text form, which is strict JSON syntax. It
     * exists for authoring and inspection — the converter tool, the editor's
     * raw value field, and diagnostics — while the engine itself only ever
     * reads sealed binary files. Parsing rejects comments, trailing commas,
     * repeated keys and non-finite numbers, and reports the line and column
     * of the first problem. Pretty output indents objects and nested arrays
     * one member per line and keeps arrays of plain values on a single line.
     * A bytes value is written as a string of its base64 behind the reserved
     * marker, and any string opening with that marker reads back as bytes. A
     * typed buffer is written as an object whose first key is the reserved
     * buffer key naming its component type, beside the list of its values,
     * and any object opening with that key reads back as a buffer.
     */

    // Parse \\

    static ArpgElementStruct parse(String text) {

        ParseCursorStruct parseCursorStruct = new ParseCursorStruct(text);

        parseCursorStruct.consume(EngineSetting.ARPG_TEXT_BYTE_ORDER_MARK);
        parseCursorStruct.skipWhitespace();

        ArpgElementStruct root = readElement(parseCursorStruct);

        parseCursorStruct.skipWhitespace();

        if (parseCursorStruct.hasRemaining())
            throw parseCursorStruct.error("Unexpected text after the root element");

        return root;
    }

    private static ArpgElementStruct readElement(ParseCursorStruct parseCursorStruct) {

        if (!parseCursorStruct.hasRemaining())
            throw parseCursorStruct.error("Expected a value but the text ended");

        char current = parseCursorStruct.peek();

        return switch (current) {
            case '{' -> readObjectElement(parseCursorStruct);
            case '[' -> readArray(parseCursorStruct);
            case '"' -> readStringValue(parseCursorStruct);
            case 't' -> readLiteral(parseCursorStruct, Boolean.TRUE.toString(), ArpgValueStruct.TRUE);
            case 'f' -> readLiteral(parseCursorStruct, Boolean.FALSE.toString(), ArpgValueStruct.FALSE);
            case 'n' -> readLiteral(parseCursorStruct, EngineSetting.ARPG_TEXT_NULL_LITERAL, ArpgNullStruct.INSTANCE);
            default -> {

                if (current == '-' || isDigit(current))
                    yield readNumber(parseCursorStruct);

                throw parseCursorStruct.error("Unexpected character '" + current + "'");
            }
        };
    }

    private static ArpgElementStruct readObjectElement(ParseCursorStruct parseCursorStruct) {

        ArpgObjectStruct object = readObject(parseCursorStruct);

        if (object.isEmpty() || !object.keySet().iterator().next().equals(EngineSetting.ARPG_TEXT_BUFFER_KEY))
            return object;

        try {
            return toBuffer(object);
        } catch (InternalException exception) {
            throw parseCursorStruct.error(exception.getMessage());
        }
    }

    private static ArpgBufferStruct toBuffer(ArpgObjectStruct object) {

        ArpgElementStruct name = object.get(EngineSetting.ARPG_TEXT_BUFFER_KEY);
        ArpgElementStruct values = object.get(EngineSetting.ARPG_TEXT_BUFFER_VALUES_KEY);
        boolean named = name.isValue() && name.getAsValue().isString();
        ArpgBufferType bufferType = named ? ArpgBufferType.fromTextName(name.getAsString()) : null;

        if (bufferType == null)
            throw new InternalException("Buffer names an unknown component type");

        if (object.size() != EngineSetting.ARPG_TEXT_BUFFER_KEY_COUNT || values == null || !values.isArray())
            throw new InternalException("Buffer must hold its component type and a '"
                    + EngineSetting.ARPG_TEXT_BUFFER_VALUES_KEY + "' list, nothing else");

        ArpgArrayStruct list = values.getAsArray();
        int count = list.size();

        for (int i = 0; i < count; i++)
            if (!list.get(i).isValue() || !list.get(i).getAsValue().isNumber())
                throw new InternalException("Buffer value " + i + " is not a number");

        if (bufferType.isFloat()) {

            float[] floats = new float[count];

            for (int i = 0; i < count; i++)
                floats[i] = list.get(i).getAsFloat();

            return new ArpgBufferStruct(floats, count);
        }

        int[] wholes = new int[count];

        for (int i = 0; i < count; i++) {

            ArpgValueStruct value = list.get(i).getAsValue();

            if (!value.isInteger() || !bufferType.holds(value.getAsLong()))
                throw new InternalException("Buffer value " + i + " does not fit " + bufferType.getTextName());

            wholes[i] = (int) value.getAsLong();
        }

        return new ArpgBufferStruct(bufferType, wholes, count);
    }

    private static ArpgObjectStruct toBufferObject(ArpgBufferStruct buffer) {

        ArpgObjectStruct object = new ArpgObjectStruct();
        ArpgArrayStruct values = new ArpgArrayStruct(buffer.size());
        boolean floats = buffer.getBufferType().isFloat();

        for (int i = 0; i < buffer.size(); i++)
            values.add(floats ? toFloatValue(buffer.getFloat(i)) : new ArpgValueStruct((long) buffer.getInt(i)));

        object.addProperty(EngineSetting.ARPG_TEXT_BUFFER_KEY, buffer.getBufferType().getTextName());
        object.add(EngineSetting.ARPG_TEXT_BUFFER_VALUES_KEY, values);

        return object;
    }

    private static ArpgValueStruct toFloatValue(float value) {

        if (!Float.isFinite(value))
            throw new InternalException("ARPG text cannot hold the non-finite buffer value " + value);

        double shortest = Double.parseDouble(Float.toString(value));

        return new ArpgValueStruct((float) shortest == value ? shortest : (double) value);
    }

    private static ArpgObjectStruct readObject(ParseCursorStruct parseCursorStruct) {

        ArpgObjectStruct object = new ArpgObjectStruct();

        parseCursorStruct.expect('{');
        parseCursorStruct.skipWhitespace();

        if (parseCursorStruct.consume('}'))
            return object;

        do {

            parseCursorStruct.skipWhitespace();

            if (!parseCursorStruct.hasRemaining() || parseCursorStruct.peek() != '"')
                throw parseCursorStruct.error("Expected a quoted key");

            String key = readString(parseCursorStruct);

            if (object.has(key))
                throw parseCursorStruct.error("Key '" + key + "' appears twice in one object");

            parseCursorStruct.skipWhitespace();
            parseCursorStruct.expect(':');
            parseCursorStruct.skipWhitespace();
            object.add(key, readElement(parseCursorStruct));
            parseCursorStruct.skipWhitespace();
        } while (parseCursorStruct.consume(','));

        parseCursorStruct.expect('}');

        return object;
    }

    private static ArpgArrayStruct readArray(ParseCursorStruct parseCursorStruct) {

        ArpgArrayStruct array = new ArpgArrayStruct();

        parseCursorStruct.expect('[');
        parseCursorStruct.skipWhitespace();

        if (parseCursorStruct.consume(']'))
            return array;

        do {
            parseCursorStruct.skipWhitespace();
            array.add(readElement(parseCursorStruct));
            parseCursorStruct.skipWhitespace();
        } while (parseCursorStruct.consume(','));

        parseCursorStruct.expect(']');

        return array;
    }

    private static ArpgValueStruct readStringValue(ParseCursorStruct parseCursorStruct) {

        String string = readString(parseCursorStruct);

        if (!string.startsWith(EngineSetting.ARPG_TEXT_BYTES_MARKER))
            return new ArpgValueStruct(string);

        try {
            return new ArpgValueStruct(Base64.getDecoder().decode(
                    string.substring(EngineSetting.ARPG_TEXT_BYTES_MARKER.length())));
        } catch (IllegalArgumentException exception) {
            throw parseCursorStruct.error("Bytes value is not valid base64");
        }
    }

    private static String readString(ParseCursorStruct parseCursorStruct) {

        parseCursorStruct.expect('"');

        StringBuilder stringBuilder = new StringBuilder();

        while (true) {

            if (!parseCursorStruct.hasRemaining())
                throw parseCursorStruct.error("String is missing its closing quote");

            char current = parseCursorStruct.next();

            if (current == '"')
                return stringBuilder.toString();

            if (current < EngineSetting.ARPG_TEXT_ESCAPE_LIMIT)
                throw parseCursorStruct.error("Strings cannot hold raw control characters; escape them");

            stringBuilder.append(current == '\\' ? readEscape(parseCursorStruct) : current);
        }
    }

    private static char readEscape(ParseCursorStruct parseCursorStruct) {

        if (!parseCursorStruct.hasRemaining())
            throw parseCursorStruct.error("String ends inside an escape");

        char escape = parseCursorStruct.next();

        return switch (escape) {
            case '"', '\\', '/' -> escape;
            case 'b' -> '\b';
            case 'f' -> '\f';
            case 'n' -> '\n';
            case 'r' -> '\r';
            case 't' -> '\t';
            case 'u' -> readUnicodeEscape(parseCursorStruct);
            default -> throw parseCursorStruct.error("Unknown escape '\\" + escape + "'");
        };
    }

    private static char readUnicodeEscape(ParseCursorStruct parseCursorStruct) {

        int codeUnit = 0;

        for (int i = 0; i < EngineSetting.ARPG_TEXT_UNICODE_DIGITS; i++) {

            if (!parseCursorStruct.hasRemaining())
                throw parseCursorStruct.error("String ends inside a unicode escape");

            int digit = Character.digit(parseCursorStruct.next(), EngineSetting.ARPG_TEXT_HEX_RADIX);

            if (digit < 0)
                throw parseCursorStruct.error("Unicode escapes need four hex digits");

            codeUnit = codeUnit * EngineSetting.ARPG_TEXT_HEX_RADIX + digit;
        }

        return (char) codeUnit;
    }

    private static ArpgElementStruct readLiteral(
            ParseCursorStruct parseCursorStruct,
            String literal,
            ArpgElementStruct value) {

        if (!parseCursorStruct.consume(literal))
            throw parseCursorStruct.error("Expected '" + literal + "'");

        return value;
    }

    private static ArpgValueStruct readNumber(ParseCursorStruct parseCursorStruct) {

        int start = parseCursorStruct.getPosition();
        boolean integral = true;

        parseCursorStruct.consume('-');

        if (!parseCursorStruct.consume('0'))
            readDigits(parseCursorStruct);

        if (parseCursorStruct.consume('.')) {
            integral = false;
            readDigits(parseCursorStruct);
        }

        if (parseCursorStruct.consume('e') || parseCursorStruct.consume('E')) {

            integral = false;

            if (!parseCursorStruct.consume('+'))
                parseCursorStruct.consume('-');

            readDigits(parseCursorStruct);
        }

        String literal = parseCursorStruct.substring(start);

        if (!integral)
            return readDecimal(parseCursorStruct, literal);

        try {
            return new ArpgValueStruct(Long.parseLong(literal));
        } catch (NumberFormatException e) {
            return readDecimal(parseCursorStruct, literal);
        }
    }

    private static ArpgValueStruct readDecimal(ParseCursorStruct parseCursorStruct, String literal) {

        double decimal = Double.parseDouble(literal);

        if (!Double.isFinite(decimal))
            throw parseCursorStruct.error("Number '" + literal + "' is too large to store");

        return new ArpgValueStruct(decimal);
    }

    private static void readDigits(ParseCursorStruct parseCursorStruct) {

        if (!parseCursorStruct.hasRemaining() || !isDigit(parseCursorStruct.peek()))
            throw parseCursorStruct.error("Expected a digit");

        while (parseCursorStruct.hasRemaining() && isDigit(parseCursorStruct.peek()))
            parseCursorStruct.next();
    }

    private static boolean isDigit(char character) {
        return character >= '0' && character <= '9';
    }

    // Format \\

    static String formatPretty(ArpgElementStruct element) {

        StringBuilder stringBuilder = new StringBuilder();

        writePretty(element, 0, stringBuilder);

        return stringBuilder.toString();
    }

    static String formatCompact(ArpgElementStruct element) {

        StringBuilder stringBuilder = new StringBuilder();

        writeCompact(element, stringBuilder);

        return stringBuilder.toString();
    }

    static String formatDecimal(double value) {
        return Double.toString(value);
    }

    static String formatBytes(byte[] bytes) {
        return EngineSetting.ARPG_TEXT_BYTES_MARKER + Base64.getEncoder().encodeToString(bytes);
    }

    private static void writePretty(ArpgElementStruct element, int depth, StringBuilder stringBuilder) {

        if (element.isBuffer()) {
            writePrettyObject(toBufferObject(element.getAsBuffer()), depth, stringBuilder);
            return;
        }

        if (element.isObject()) {
            writePrettyObject(element.getAsObject(), depth, stringBuilder);
            return;
        }

        if (element.isArray()) {
            writePrettyArray(element.getAsArray(), depth, stringBuilder);
            return;
        }

        writeScalar(element, stringBuilder);
    }

    private static void writePrettyObject(ArpgObjectStruct object, int depth, StringBuilder stringBuilder) {

        if (object.isEmpty()) {
            stringBuilder.append(EngineSetting.ARPG_TEXT_EMPTY_OBJECT);
            return;
        }

        stringBuilder.append('{');

        boolean first = true;

        for (String key : object.keySet()) {

            stringBuilder.append(first ? EngineSetting.ARPG_TEXT_FIRST_ITEM_BREAK : EngineSetting.ARPG_TEXT_ITEM_BREAK);
            indent(depth + 1, stringBuilder);
            writeString(key, stringBuilder);
            stringBuilder.append(": ");
            writePretty(object.get(key), depth + 1, stringBuilder);
            first = false;
        }

        stringBuilder.append('\n');
        indent(depth, stringBuilder);
        stringBuilder.append('}');
    }

    private static void writePrettyArray(ArpgArrayStruct array, int depth, StringBuilder stringBuilder) {

        if (array.isEmpty()) {
            stringBuilder.append(EngineSetting.ARPG_TEXT_EMPTY_ARRAY);
            return;
        }

        if (holdsOnlyScalars(array)) {

            stringBuilder.append('[');

            for (int i = 0; i < array.size(); i++) {

                if (i > 0)
                    stringBuilder.append(", ");

                writeScalar(array.get(i), stringBuilder);
            }

            stringBuilder.append(']');
            return;
        }

        stringBuilder.append('[');

        for (int i = 0; i < array.size(); i++) {
            stringBuilder.append(
                    i == 0 ? EngineSetting.ARPG_TEXT_FIRST_ITEM_BREAK : EngineSetting.ARPG_TEXT_ITEM_BREAK);
            indent(depth + 1, stringBuilder);
            writePretty(array.get(i), depth + 1, stringBuilder);
        }

        stringBuilder.append('\n');
        indent(depth, stringBuilder);
        stringBuilder.append(']');
    }

    private static boolean holdsOnlyScalars(ArpgArrayStruct array) {

        for (int i = 0; i < array.size(); i++)
            if (array.get(i).isObject() || array.get(i).isArray() || array.get(i).isBuffer())
                return false;

        return true;
    }

    private static void writeCompact(ArpgElementStruct element, StringBuilder stringBuilder) {

        if (element.isBuffer()) {
            writeCompact(toBufferObject(element.getAsBuffer()), stringBuilder);
            return;
        }

        if (element.isObject()) {

            ArpgObjectStruct object = element.getAsObject();

            stringBuilder.append('{');

            boolean first = true;

            for (String key : object.keySet()) {

                if (!first)
                    stringBuilder.append(',');

                writeString(key, stringBuilder);
                stringBuilder.append(':');
                writeCompact(object.get(key), stringBuilder);
                first = false;
            }

            stringBuilder.append('}');
            return;
        }

        if (element.isArray()) {

            ArpgArrayStruct array = element.getAsArray();

            stringBuilder.append('[');

            for (int i = 0; i < array.size(); i++) {

                if (i > 0)
                    stringBuilder.append(',');

                writeCompact(array.get(i), stringBuilder);
            }

            stringBuilder.append(']');
            return;
        }

        writeScalar(element, stringBuilder);
    }

    private static void writeScalar(ArpgElementStruct element, StringBuilder stringBuilder) {

        if (element.isNull()) {
            stringBuilder.append(EngineSetting.ARPG_TEXT_NULL_LITERAL);
            return;
        }

        ArpgValueStruct value = element.getAsValue();

        if (value.isString() || value.isBytes())
            writeString(value.getAsString(), stringBuilder);
        else
            stringBuilder.append(value.getAsString());
    }

    private static void writeString(String string, StringBuilder stringBuilder) {

        stringBuilder.append('"');

        for (int i = 0; i < string.length(); i++) {

            char character = string.charAt(i);

            switch (character) {
                case '"' -> stringBuilder.append(EngineSetting.ARPG_TEXT_ESCAPE_QUOTE);
                case '\\' -> stringBuilder.append(EngineSetting.ARPG_TEXT_ESCAPE_BACKSLASH);
                case '\b' -> stringBuilder.append(EngineSetting.ARPG_TEXT_ESCAPE_BACKSPACE);
                case '\f' -> stringBuilder.append(EngineSetting.ARPG_TEXT_ESCAPE_FORM_FEED);
                case '\n' -> stringBuilder.append(EngineSetting.ARPG_TEXT_ESCAPE_NEWLINE);
                case '\r' -> stringBuilder.append(EngineSetting.ARPG_TEXT_ESCAPE_RETURN);
                case '\t' -> stringBuilder.append(EngineSetting.ARPG_TEXT_ESCAPE_TAB);
                default -> {

                    if (character < EngineSetting.ARPG_TEXT_ESCAPE_LIMIT)
                        writeUnicodeEscape(character, stringBuilder);
                    else
                        stringBuilder.append(character);
                }
            }
        }

        stringBuilder.append('"');
    }

    private static void writeUnicodeEscape(char character, StringBuilder stringBuilder) {

        String hex = Integer.toHexString(character);

        stringBuilder.append(EngineSetting.ARPG_TEXT_ESCAPE_UNICODE);

        for (int i = hex.length(); i < EngineSetting.ARPG_TEXT_UNICODE_DIGITS; i++)
            stringBuilder.append('0');

        stringBuilder.append(hex);
    }

    private static void indent(int depth, StringBuilder stringBuilder) {
        for (int i = 0; i < depth; i++)
            stringBuilder.append(EngineSetting.ARPG_TEXT_INDENT);
    }

    private static final class ParseCursorStruct extends StructPackage {

        /*
         * Read position over one text being parsed. Tracks where it is so
         * every error names the line and column that caused it.
         */

        // Text
        private final String text;
        private int position;

        // Constructor \\

        ParseCursorStruct(String text) {

            this.text = text;
            this.position = 0;
        }

        // Read \\

        boolean hasRemaining() {
            return position < text.length();
        }

        char peek() {
            return text.charAt(position);
        }

        char next() {
            return text.charAt(position++);
        }

        boolean consume(char expected) {

            if (!hasRemaining() || text.charAt(position) != expected)
                return false;

            position++;

            return true;
        }

        boolean consume(String expected) {

            if (!text.startsWith(expected, position))
                return false;

            position += expected.length();

            return true;
        }

        void expect(char expected) {
            if (!consume(expected))
                throw error("Expected '" + expected + "'");
        }

        void skipWhitespace() {
            while (hasRemaining()) {

                char current = text.charAt(position);

                if (current != ' ' && current != '\t' && current != '\n' && current != '\r')
                    return;

                position++;
            }
        }

        // Accessible \\

        int getPosition() {
            return position;
        }

        String substring(int start) {
            return text.substring(start, position);
        }

        // Error \\

        InternalException error(String message) {

            int line = 1;
            int column = 1;

            for (int i = 0; i < position && i < text.length(); i++) {

                if (text.charAt(i) == '\n') {
                    line++;
                    column = 1;
                } else
                    column++;
            }

            return new InternalException("ARPG text is malformed at line " + line + ", column " + column + ": "
                    + message);
        }
    }
}

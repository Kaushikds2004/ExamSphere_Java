package com.examsphere.web;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.*;

public class JsonUtils {

    public static String escape(String s) {
        if (s == null) {
            return "";
        }

        StringBuilder sb = new StringBuilder();

        for (char c : s.toCharArray()) {
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < ' ') {
                        String hex = Integer.toHexString(c);
                        sb.append("\\u");
                        for (int i = hex.length(); i < 4; i++) {
                            sb.append('0');
                        }
                        sb.append(hex);
                    } else {
                        sb.append(c);
                    }
            }
        }

        return sb.toString();
    }

    public static String toJson(Object obj) {
        if (obj == null) {
            return "null";
        }

        if (obj instanceof String || obj instanceof Character) {
            return "\"" + escape(String.valueOf(obj)) + "\"";
        }

        if (obj instanceof Number || obj instanceof Boolean) {
            return obj.toString();
        }

        if (obj instanceof Map<?, ?>) {
            StringBuilder sb = new StringBuilder("{");
            boolean first = true;

            for (Map.Entry<?, ?> entry : ((Map<?, ?>) obj).entrySet()) {
                if (!first) {
                    sb.append(",");
                }

                sb.append("\"")
                  .append(escape(String.valueOf(entry.getKey())))
                  .append("\":");

                sb.append(toJson(entry.getValue()));
                first = false;
            }

            sb.append("}");
            return sb.toString();
        }

        if (obj instanceof Collection<?>) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;

            for (Object item : (Collection<?>) obj) {
                if (!first) {
                    sb.append(",");
                }

                sb.append(toJson(item));
                first = false;
            }

            sb.append("]");
            return sb.toString();
        }

        if (obj.getClass().isArray()) {
            StringBuilder sb = new StringBuilder("[");
            int length = Array.getLength(obj);

            for (int i = 0; i < length; i++) {
                if (i > 0) {
                    sb.append(",");
                }

                sb.append(toJson(Array.get(obj, i)));
            }

            sb.append("]");
            return sb.toString();
        }

        // Convert Java model objects into JSON objects using their fields.
        Map<String, Object> objectFields = new LinkedHashMap<>();

        Class<?> currentClass = obj.getClass();

        while (currentClass != null && currentClass != Object.class) {
            Field[] fields = currentClass.getDeclaredFields();

            for (Field field : fields) {
                if (Modifier.isStatic(field.getModifiers())
                        || field.isSynthetic()) {
                    continue;
                }

                try {
                    field.setAccessible(true);
                    objectFields.put(field.getName(), field.get(obj));
                } catch (IllegalAccessException | RuntimeException e) {
                    throw new IllegalArgumentException(
                            "Could not serialize field: " + field.getName(), e);
                }
            }

            currentClass = currentClass.getSuperclass();
        }

        return toJson(objectFields);
    }

    /**
     * Minimal JSON parser for simple request bodies.
     */
    public static Map<String, Object> parseJsonObject(String json) {
        Map<String, Object> map = new LinkedHashMap<>();

        if (json == null) {
            return map;
        }

        String trimmed = json.trim();

        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) {
            return map;
        }

        String content = trimmed.substring(1, trimmed.length() - 1).trim();

        if (content.isEmpty()) {
            return map;
        }

        int i = 0;
        int len = content.length();

        while (i < len) {
            while (i < len
                    && (Character.isWhitespace(content.charAt(i))
                    || content.charAt(i) == ',')) {
                i++;
            }

            if (i >= len || content.charAt(i) != '"') {
                break;
            }

            i++;

            StringBuilder keyBuilder = new StringBuilder();

            while (i < len && content.charAt(i) != '"') {
                if (content.charAt(i) == '\\' && i + 1 < len) {
                    i++;
                }

                keyBuilder.append(content.charAt(i));
                i++;
            }

            if (i < len) {
                i++;
            }

            while (i < len
                    && (Character.isWhitespace(content.charAt(i))
                    || content.charAt(i) == ':')) {
                i++;
            }

            if (i >= len) {
                break;
            }

            char valueChar = content.charAt(i);
            Object value;

            if (valueChar == '"') {
                i++;

                StringBuilder valueBuilder = new StringBuilder();

                while (i < len && content.charAt(i) != '"') {
                    if (content.charAt(i) == '\\' && i + 1 < len) {
                        i++;
                    }

                    valueBuilder.append(content.charAt(i));
                    i++;
                }

                if (i < len) {
                    i++;
                }

                value = valueBuilder.toString();

            } else if (valueChar == '{') {
                int depth = 1;
                int start = i;
                boolean inString = false;
                i++;

                while (i < len && depth > 0) {
                    char c = content.charAt(i);

                    if (c == '"' && (i == 0 || content.charAt(i - 1) != '\\')) {
                        inString = !inString;
                    }

                    if (!inString) {
                        if (c == '{') {
                            depth++;
                        } else if (c == '}') {
                            depth--;
                        }
                    }

                    i++;
                }

                value = parseJsonObject(content.substring(start, i));

            } else if (valueChar == '[') {
                int depth = 1;
                int start = i;
                boolean inString = false;
                i++;

                while (i < len && depth > 0) {
                    char c = content.charAt(i);

                    if (c == '"' && (i == 0 || content.charAt(i - 1) != '\\')) {
                        inString = !inString;
                    }

                    if (!inString) {
                        if (c == '[') {
                            depth++;
                        } else if (c == ']') {
                            depth--;
                        }
                    }

                    i++;
                }

                value = parseJsonArray(content.substring(start, i));

            } else {
                int start = i;

                while (i < len && content.charAt(i) != ',') {
                    i++;
                }

                String raw = content.substring(start, i).trim();

                if ("true".equalsIgnoreCase(raw)) {
                    value = Boolean.TRUE;
                } else if ("false".equalsIgnoreCase(raw)) {
                    value = Boolean.FALSE;
                } else if ("null".equalsIgnoreCase(raw)) {
                    value = null;
                } else {
                    try {
                        value = Integer.valueOf(raw);
                    } catch (NumberFormatException e) {
                        try {
                            value = Double.valueOf(raw);
                        } catch (NumberFormatException ex) {
                            value = raw;
                        }
                    }
                }
            }

            map.put(keyBuilder.toString(), value);

            while (i < len
                    && (Character.isWhitespace(content.charAt(i))
                    || content.charAt(i) == ',')) {
                i++;
            }
        }

        return map;
    }

    public static List<String> parseJsonArray(String json) {
        List<String> list = new ArrayList<>();

        if (json == null) {
            return list;
        }

        String trimmed = json.trim();

        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) {
            return list;
        }

        String content = trimmed.substring(1, trimmed.length() - 1).trim();

        if (content.isEmpty()) {
            return list;
        }

        int i = 0;
        int len = content.length();

        while (i < len) {
            while (i < len
                    && (Character.isWhitespace(content.charAt(i))
                    || content.charAt(i) == ',')) {
                i++;
            }

            if (i >= len) {
                break;
            }

            if (content.charAt(i) == '"') {
                i++;

                StringBuilder sb = new StringBuilder();

                while (i < len && content.charAt(i) != '"') {
                    if (content.charAt(i) == '\\' && i + 1 < len) {
                        i++;
                    }

                    sb.append(content.charAt(i));
                    i++;
                }

                if (i < len) {
                    i++;
                }

                list.add(sb.toString());

            } else {
                StringBuilder sb = new StringBuilder();

                while (i < len && content.charAt(i) != ',') {
                    sb.append(content.charAt(i));
                    i++;
                }

                list.add(sb.toString().trim());
            }
        }

        return list;
    }
}
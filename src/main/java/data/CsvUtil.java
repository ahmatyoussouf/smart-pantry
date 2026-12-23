package data;

import java.util.ArrayList;
import java.util.List;

/**
 * Minimal CSV reader/writer (RFC-4180 style): fields containing commas, quotes
 * or new lines are wrapped in double quotes, and quotes inside are doubled.
 */
public final class CsvUtil {

    private CsvUtil() { }

    /** Splits one CSV line into fields, respecting quoted fields. */
    public static List<String> parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {   // escaped quote ""
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields;
    }

    /** Quotes a field only when needed. */
    public static String escape(String field) {
        if (field == null) return "";
        if (field.contains(",") || field.contains("\"") || field.contains("\n")) {
            return "\"" + field.replace("\"", "\"\"") + "\"";
        }
        return field;
    }

    /** Joins fields into one CSV line. */
    public static String toLine(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(escape(fields[i]));
        }
        return sb.toString();
    }

    /** Splits a "a|b|c" list field into a list (empty field -> empty list). */
    public static List<String> splitList(String field) {
        List<String> list = new ArrayList<>();
        if (field == null || field.trim().isEmpty()) return list;
        for (String part : field.split("\\|")) {
            if (!part.trim().isEmpty()) list.add(part.trim());
        }
        return list;
    }
}

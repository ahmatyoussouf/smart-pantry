package model;

/**
 * Small helper for comparing ingredient names in a forgiving way,
 * e.g. "Tomatoes" matches "tomato" and "Basmati Rice" matches "rice".
 */
public final class NameUtil {

    private NameUtil() { }   // utility class - no objects

    /** Lower-case, trim, remove extra spaces and singularise every word. */
    public static String normalize(String name) {
        if (name == null) return "";
        String[] words = name.toLowerCase().trim().replaceAll("[^a-z0-9 ]", " ").split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(singular(w));
        }
        return sb.toString();
    }

    /** Very small English singulariser: tomatoes->tomato, berries->berry, eggs->egg. */
    public static String singular(String word) {
        if (word.length() <= 3) return word;
        if (word.endsWith("ies")) return word.substring(0, word.length() - 3) + "y";
        if (word.endsWith("oes")) return word.substring(0, word.length() - 2);
        if (word.endsWith("ves")) return word.substring(0, word.length() - 3) + "f";
        if (word.endsWith("ss") || word.endsWith("us")) return word;
        if (word.endsWith("s")) return word.substring(0, word.length() - 1);
        return word;
    }

    /**
     * True when the two names refer to the same ingredient after normalising
     * ("Tomatoes" = "tomato", "EGGS" = "egg"). Synonyms such as "basmati rice" = "rice"
     * are handled by IngredientCatalog.canonicalName() in the service layer.
     */
    public static boolean matches(String a, String b) {
        String x = normalize(a);
        return !x.isEmpty() && x.equals(normalize(b));
    }
}

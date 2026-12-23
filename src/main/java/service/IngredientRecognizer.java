package service;

import model.CatalogEntry;
import model.RecognitionResult;
import model.UnitConverter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * "AI-inspired" ingredient recognition from free text - fully local, rule-based (no network).
 *
 * Example: "3 eggs, 2 tomatoes, and 500 g rice"
 *   1. Split the sentence into chunks on commas / "and" / new numbers.
 *   2. In each chunk find the quantity (digits, fractions or words like "two", "half", "a dozen").
 *   3. Find the unit (g, kg, ml, cups...) right after the quantity.
 *   4. Look the remaining words up in the local catalog (exact keyword, then fuzzy for typos).
 *   5. Return a confidence score so the GUI can highlight uncertain results for the user to correct.
 */
public class IngredientRecognizer {

    private static final Map<String, Double> NUMBER_WORDS = new HashMap<>();
    private static final Set<String> FILLER = new HashSet<>(Arrays.asList(
            "i", "have", "has", "we", "got", "some", "of", "the", "my", "about", "around", "approx",
            "approximately", "fresh", "large", "big", "small", "medium", "ripe", "also", "there", "are", "is",
            "in", "pantry", "fridge", "left", "leftover", "bag", "box", "bottle", "jar"));

    static {
        String[] words = {"zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve"};
        for (int i = 0; i < words.length; i++) NUMBER_WORDS.put(words[i], (double) i);
        NUMBER_WORDS.put("a", 1.0);
        NUMBER_WORDS.put("an", 1.0);
        NUMBER_WORDS.put("half", 0.5);
        NUMBER_WORDS.put("couple", 2.0);
        NUMBER_WORDS.put("few", 3.0);
    }

    private final IngredientCatalog catalog;

    public IngredientRecognizer(IngredientCatalog catalog) {
        this.catalog = catalog;
    }

    /** Recognises all ingredients in a sentence. Unknown chunks are returned as NOT_RECOGNIZED so the user can fix them. */
    public List<RecognitionResult> recognize(String text) {
        List<RecognitionResult> results = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) return results;

        String cleaned = text.toLowerCase()
                .replaceAll("(?<!\\d)\\.|\\.(?!\\d)", " ")          // remove full stops but keep 1.5
                .replaceAll("[!?\"()]", " ")
                .replaceAll("\\band\\b|&|\\+|;|\\n|\\bplus\\b|\\bwith\\b", ",")
                .replaceAll("(\\d)([a-z])", "$1 $2")                 // "500g" -> "500 g"
                .replaceAll("(?<=[a-z])\\s+(?=\\d)", ",");           // "3 eggs 2 tomatoes" -> new chunk at each number

        for (String chunk : cleaned.split(",")) {
            RecognitionResult r = parseChunk(chunk.trim());
            if (r != null) results.add(r);
        }
        return results;
    }

    /** Parses one chunk like "500 g rice" or "two onions". Returns null for filler text ("i have"). */
    RecognitionResult parseChunk(String chunk) {
        if (chunk.isEmpty()) return null;
        String[] tokens = chunk.split("\\s+");
        double quantity = -1;
        String unit = null;
        boolean previousWasNumber = false;
        StringBuilder namePart = new StringBuilder();

        for (String token : tokens) {
            Double number = parseNumber(token);
            if (number != null && quantity < 0) {
                quantity = number;
                previousWasNumber = true;
                continue;
            }
            if (number != null && (token.equals("a") || token.equals("an")) && quantity >= 0) {
                continue;                       // "half a kg" -> the "a" is not a new number
            }
            if (unit == null && (previousWasNumber || token.equals("dozen")) && UnitConverter.isKnownUnit(token)
                    && catalog.lookup(token) == null) {
                unit = UnitConverter.normalize(token);
                previousWasNumber = false;
                continue;
            }
            previousWasNumber = false;
            if (FILLER.contains(token)) continue;
            if (namePart.length() > 0) namePart.append(' ');
            namePart.append(token);
        }

        String name = namePart.toString().trim();
        if (name.isEmpty()) return null;

        // "a dozen eggs" -> 12 pcs
        if ("dozen".equals(unit)) {
            quantity = (quantity < 0 ? 1 : quantity) * 12;
            unit = "pcs";
        }

        IngredientCatalog.Match match = catalog.findInText(name);
        if (match == null) {
            return new RecognitionResult(chunk, name, quantity > 0 ? quantity : 1, unit == null ? "pcs" : unit,
                    "Staple", 0.0, RecognitionResult.Status.NOT_RECOGNIZED);
        }

        CatalogEntry e = match.getEntry();
        boolean quantityGiven = quantity > 0;
        if (!quantityGiven) quantity = e.getTypicalQuantity();
        if (unit == null) unit = e.getDefaultUnit();

        double confidence = match.isFuzzy() ? 0.6 : (quantityGiven ? 0.95 : 0.8);
        return new RecognitionResult(chunk, e.getName(), quantity, unit, e.getCategory(), confidence,
                match.isFuzzy() ? RecognitionResult.Status.FUZZY : RecognitionResult.Status.MATCHED);
    }

    /** "3" -> 3, "1.5" -> 1.5, "1/2" -> 0.5, "two" -> 2. Returns null if the token is not a number. */
    static Double parseNumber(String token) {
        try {
            if (token.matches("\\d+(\\.\\d+)?")) return Double.parseDouble(token);
            if (token.matches("\\d+/\\d+")) {
                String[] p = token.split("/");
                double denominator = Double.parseDouble(p[1]);
                return denominator == 0 ? null : Double.parseDouble(p[0]) / denominator;
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return NUMBER_WORDS.get(token);
    }

    /** Estimated use-by days for a recognised ingredient (from the catalog). */
    public int shelfLifeFor(String name) {
        CatalogEntry e = catalog.lookup(name);
        return e == null ? 7 : e.getShelfLifeDays();
    }
}

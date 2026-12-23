package service;

import model.Recipe;
import model.RecipeIngredient;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Rule-based allergen detection: maps each allergen to the ingredient keywords that contain it. */
public final class AllergenDetector {

    private static final Map<String, List<String>> KEYWORDS = new LinkedHashMap<>();
    /** Phrases that look like an allergen keyword but are NOT that allergen (e.g. "peanut butter" is not dairy). */
    private static final List<String> NOT_DAIRY = Arrays.asList("peanut butter", "coconut milk", "oat milk",
            "almond milk", "soy milk", "coconut yogurt", "coconut oil", "seed butter", "nut butter");

    static {
        KEYWORDS.put("nuts", Arrays.asList("peanut", "almond", "walnut", "cashew", "pecan", "hazelnut", "pistachio"));
        KEYWORDS.put("dairy", Arrays.asList("milk", "cheese", "butter", "yogurt", "cream"));
        KEYWORDS.put("gluten", Arrays.asList("bread", "pasta", "flour", "noodle", "couscous", "tortilla", "oat", "soy sauce"));
        KEYWORDS.put("eggs", Arrays.asList("egg"));
        KEYWORDS.put("soy", Arrays.asList("tofu", "soy"));
        KEYWORDS.put("fish", Arrays.asList("salmon", "tuna", "trout", "fish"));
        KEYWORDS.put("shellfish", Arrays.asList("shrimp", "prawn", "crab", "lobster"));
        KEYWORDS.put("sesame", Arrays.asList("tahini", "sesame"));
    }

    private AllergenDetector() { }

    /** Allergens contained in one ingredient name. */
    public static Set<String> detect(String ingredientName) {
        Set<String> found = new LinkedHashSet<>();
        String n = ingredientName.toLowerCase();
        for (Map.Entry<String, List<String>> e : KEYWORDS.entrySet()) {
            if (e.getKey().equals("dairy") && isFalseDairy(n)) continue;
            for (String k : e.getValue()) {
                if (n.contains(k)) { found.add(e.getKey()); break; }
            }
        }
        return found;
    }

    private static boolean isFalseDairy(String n) {
        for (String phrase : NOT_DAIRY) if (n.contains(phrase)) return true;
        return false;
    }

    /** All allergens in a recipe (optional ingredients included - they may still be served). */
    public static Set<String> detect(Recipe recipe) {
        Set<String> found = new LinkedHashSet<>();
        for (RecipeIngredient ri : recipe.getIngredients()) found.addAll(detect(ri.getName()));
        return found;
    }
}

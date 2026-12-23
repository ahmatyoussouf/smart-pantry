package service;

import model.*;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Finds recipe-appropriate ingredient substitutions with advantages, limitations and allergy warnings. */
public class SubstitutionService {

    private final List<SubstitutionSuggestion> suggestions;
    private final IngredientCatalog catalog;

    public SubstitutionService(List<SubstitutionSuggestion> suggestions, IngredientCatalog catalog) {
        this.suggestions = new ArrayList<>(suggestions);
        this.catalog = catalog;
    }

    /** Overload 1 - every known substitute for an ingredient. */
    public List<SubstitutionSuggestion> findSubstitutes(String ingredient) {
        String name = catalog == null ? NameUtil.normalize(ingredient) : catalog.canonicalName(ingredient);
        List<SubstitutionSuggestion> result = new ArrayList<>();
        for (SubstitutionSuggestion s : suggestions) {
            if (NameUtil.matches(s.getOriginal(), name)) result.add(s);
        }
        return result;
    }

    /**
     * Overload 2 - only substitutes that suit the recipe's cooking context
     * (e.g. a flax egg works in pancakes/baking but not in an omelette).
     */
    public List<SubstitutionSuggestion> findSubstitutes(String ingredient, Recipe recipe) {
        List<SubstitutionSuggestion> all = findSubstitutes(ingredient);
        if (recipe == null) return all;
        Set<String> context = contextOf(recipe);
        List<SubstitutionSuggestion> specific = new ArrayList<>();
        List<SubstitutionSuggestion> general = new ArrayList<>();
        for (SubstitutionSuggestion s : all) {
            boolean specificMatch = false;
            for (String c : context) {
                if (s.getSuitableFor().contains(c)) { specificMatch = true; break; }
            }
            if (specificMatch) specific.add(s);
            else if (s.getSuitableFor().contains("any")) general.add(s);
        }
        specific.addAll(general);   // best-fitting first
        return specific;
    }

    /** Overload 3 - as above, but substitutes the user is allergic to are moved to the end. */
    public List<SubstitutionSuggestion> findSubstitutes(String ingredient, Recipe recipe, UserPreferences prefs) {
        List<SubstitutionSuggestion> list = findSubstitutes(ingredient, recipe);
        List<SubstitutionSuggestion> safe = new ArrayList<>();
        List<SubstitutionSuggestion> unsafe = new ArrayList<>();
        for (SubstitutionSuggestion s : list) {
            if (s.conflictsWith(prefs)) unsafe.add(s); else safe.add(s);
        }
        safe.addAll(unsafe);
        return safe;
    }

    /** Cooking context words of a recipe: its tags plus words derived from equipment and steps. */
    public static Set<String> contextOf(Recipe r) {
        Set<String> ctx = new LinkedHashSet<>(r.getTags());
        if (r.requiresEquipment("Oven")) ctx.add("baking");
        if (r.requiresEquipment("Frying Pan")) ctx.add("frying");
        String steps = String.join(" ", r.getSteps()).toLowerCase();
        if (steps.contains("pancake")) ctx.add("pancakes");
        if (steps.contains("fry")) ctx.add("frying");
        if (steps.contains("saut") || steps.contains("simmer") || steps.contains("stir")) ctx.add("cooking");
        return ctx;
    }

    /** All ingredient names that have at least one substitute (for the GUI drop-down). */
    public List<String> getSubstitutableIngredients() {
        TreeSet<String> names = new TreeSet<>();
        for (SubstitutionSuggestion s : suggestions) names.add(s.getOriginal());
        return new ArrayList<>(names);
    }
}

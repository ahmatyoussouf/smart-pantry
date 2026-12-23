package service;

import model.Recipe;
import model.RecipeIngredient;
import model.SkillLevel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** Keyword search and filtering over the recipe collection, ranked by relevance. */
public class RecipeFinder {

    private final List<Recipe> recipes;

    public RecipeFinder(List<Recipe> recipes) {
        this.recipes = recipes;
    }

    /** Overload 1 - keyword only. */
    public List<Recipe> search(String keyword) {
        return search(keyword, null, null, null, 0);
    }

    /** Overload 2 - keyword + tag (e.g. "vegan"). */
    public List<Recipe> search(String keyword, String tag) {
        return search(keyword, null, tag, null, 0);
    }

    /**
     * Overload 3 - full filter. Null / empty / 0 means "any".
     * Every keyword word must appear in the name, cuisine, tags, ingredients or description.
     * Results are ranked: name hit = 3 pts, ingredient/tag hit = 2 pts, other = 1 pt.
     */
    public List<Recipe> search(String keyword, String cuisine, String tag, SkillLevel maxDifficulty, int maxMinutes) {
        Map<Recipe, Integer> scored = new LinkedHashMap<>();
        String[] words = keyword == null || keyword.trim().isEmpty() ? new String[0] : keyword.toLowerCase().trim().split("\\s+");
        for (Recipe r : recipes) {
            if (cuisine != null && !cuisine.trim().isEmpty() && !r.getCuisine().equalsIgnoreCase(cuisine)) continue;
            if (tag != null && !tag.trim().isEmpty() && !r.hasTag(tag)) continue;
            if (maxDifficulty != null && r.getDifficulty().getRank() > maxDifficulty.getRank()) continue;
            if (maxMinutes > 0 && r.getPrepMinutes() > maxMinutes) continue;
            int score = 0;
            boolean all = true;
            for (String w : words) {
                int s = relevance(r, w);
                if (s == 0) { all = false; break; }
                score += s;
            }
            if (all) scored.put(r, score);
        }
        List<Recipe> result = new ArrayList<>(scored.keySet());
        result.sort((a, b) -> scored.get(b) - scored.get(a));   // stable: equal scores keep file order
        return result;
    }

    private int relevance(Recipe r, String word) {
        if (r.getName().toLowerCase().contains(word)) return 3;
        for (RecipeIngredient ri : r.getIngredients()) if (ri.getName().contains(word)) return 2;
        for (String t : r.getTags()) if (t.contains(word)) return 2;
        if (r.getCuisine().toLowerCase().contains(word) || r.getDescription().toLowerCase().contains(word)) return 1;
        return 0;
    }

    public List<String> getCuisines() {
        TreeSet<String> set = new TreeSet<>();
        for (Recipe r : recipes) set.add(r.getCuisine());
        return new ArrayList<>(set);
    }

    public List<String> getTags() {
        TreeSet<String> set = new TreeSet<>();
        for (Recipe r : recipes) set.addAll(r.getTags());
        return new ArrayList<>(set);
    }

    public Recipe findById(String id) {
        for (Recipe r : recipes) if (r.getId().equalsIgnoreCase(id)) return r;
        return null;
    }

    public Recipe findByName(String name) {
        for (Recipe r : recipes) if (r.getName().equalsIgnoreCase(name)) return r;
        return null;
    }

    public int size() { return recipes.size(); }
}

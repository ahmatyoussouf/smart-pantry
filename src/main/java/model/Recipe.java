package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A recipe loaded from data/recipes.csv. */
public class Recipe {

    private final String id;
    private final String name;
    private final String cuisine;
    private final String description;
    private final int servings;
    private final int prepMinutes;
    private final SkillLevel difficulty;
    private final List<String> tags;              // vegetarian, vegan, gluten-free, breakfast, quick...
    private final List<String> equipment;         // Stove, Oven, Frying Pan...
    private final List<RecipeIngredient> ingredients;
    private final List<String> steps;

    public Recipe(String id, String name, String cuisine, String description, int servings, int prepMinutes,
                  SkillLevel difficulty, List<String> tags, List<String> equipment,
                  List<RecipeIngredient> ingredients, List<String> steps) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("Recipe needs a name");
        if (servings <= 0) throw new IllegalArgumentException("Servings must be positive");
        if (prepMinutes <= 0) throw new IllegalArgumentException("Preparation time must be positive");
        this.id = id;
        this.name = name.trim();
        this.cuisine = cuisine;
        this.description = description;
        this.servings = servings;
        this.prepMinutes = prepMinutes;
        this.difficulty = difficulty;
        this.tags = new ArrayList<>();
        for (String t : tags) if (!t.trim().isEmpty()) this.tags.add(t.trim().toLowerCase());
        this.equipment = new ArrayList<>();
        for (String e : equipment) if (!e.trim().isEmpty()) this.equipment.add(e.trim());
        this.ingredients = new ArrayList<>(ingredients);
        this.steps = new ArrayList<>(steps);
    }

    public boolean hasTag(String tag) {
        return tag != null && tags.contains(tag.trim().toLowerCase());
    }

    public boolean requiresEquipment(String item) {
        for (String e : equipment) if (e.equalsIgnoreCase(item)) return true;
        return false;
    }

    /** True if any ingredient of this recipe matches the given name. */
    public boolean containsIngredient(String ingredientName) {
        for (RecipeIngredient ri : ingredients) {
            if (NameUtil.matches(ri.getName(), ingredientName)) return true;
        }
        return false;
    }

    /** Ingredients that are NOT optional. */
    public List<RecipeIngredient> getRequiredIngredients() {
        List<RecipeIngredient> list = new ArrayList<>();
        for (RecipeIngredient ri : ingredients) if (!ri.isOptional()) list.add(ri);
        return list;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getCuisine() { return cuisine; }
    public String getDescription() { return description; }
    public int getServings() { return servings; }
    public int getPrepMinutes() { return prepMinutes; }
    public SkillLevel getDifficulty() { return difficulty; }
    public List<String> getTags() { return Collections.unmodifiableList(tags); }
    public List<String> getEquipment() { return Collections.unmodifiableList(equipment); }
    public List<RecipeIngredient> getIngredients() { return Collections.unmodifiableList(ingredients); }
    public List<String> getSteps() { return Collections.unmodifiableList(steps); }

    @Override
    public String toString() { return name; }
}

package model;

import java.time.LocalDate;

/**
 * Factory that creates the correct Ingredient SUBCLASS from a category name.
 * The caller receives the result as the parent type Ingredient (polymorphism).
 */
public final class IngredientFactory {

    public static final String[] CATEGORIES = {"Vegetable", "Fruit", "Grain", "Dairy", "Protein", "Staple"};

    private IngredientFactory() { }

    public static Ingredient create(String category, String name, double quantity, String unit,
                                    Condition condition, LocalDate useBy) {
        String c = category == null ? "" : category.trim().toLowerCase();
        switch (c) {
            case "vegetable": return new Vegetable(name, quantity, unit, condition, useBy);
            case "fruit":     return new Fruit(name, quantity, unit, condition, useBy);
            case "grain":     return new Grain(name, quantity, unit, condition, useBy);
            case "dairy":     return new Dairy(name, quantity, unit, condition, useBy);
            case "protein":   return new Protein(name, quantity, unit, condition, useBy);
            case "staple":    return new Staple(name, quantity, unit, condition, useBy);
            default: throw new IllegalArgumentException("Unknown category: " + category);
        }
    }
}

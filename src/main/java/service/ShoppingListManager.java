package service;

import model.*;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Manages the shopping list (an ArrayList<ShoppingListItem>). Compatible quantities are combined automatically. */
public class ShoppingListManager {

    private final ArrayList<ShoppingListItem> items = new ArrayList<>();
    private final IngredientCatalog catalog;    // used to find the category of a new item (may be null)

    public ShoppingListManager(IngredientCatalog catalog) {
        this.catalog = catalog;
    }

    public ShoppingListManager(IngredientCatalog catalog, List<ShoppingListItem> initial) {
        this(catalog);
        items.addAll(initial);
    }

    // ================================================================== add (overloaded)
    /** Overload 1 - adds an item; if a compatible one exists, the quantities are combined. */
    public void addItem(ShoppingListItem item) {
        for (ShoppingListItem existing : items) {
            if (existing.canCombineWith(item)) {
                existing.combineWith(item);
                return;
            }
        }
        items.add(item);
    }

    /** Overload 2 - name only (1 piece / typical amount). */
    public void addItem(String name) {
        CatalogEntry e = catalog == null ? null : catalog.lookup(name);
        if (e != null) addItem(e.getName(), e.getTypicalQuantity(), e.getDefaultUnit(), "added manually");
        else addItem(name, 1, "pcs", "added manually");
    }

    /** Overload 3 - name, quantity and unit. */
    public void addItem(String name, double quantity, String unit) {
        addItem(name, quantity, unit, "added manually");
    }

    /** Overload 4 - name, quantity, unit and a note (e.g. the recipe that needs it). */
    public void addItem(String name, double quantity, String unit, String note) {
        String canonical = catalog == null ? name : catalog.canonicalName(name);
        String category = catalog == null ? "Staple" : catalog.categoryOf(canonical);
        addItem(new ShoppingListItem(canonical, quantity, unit, category, note));
    }

    /** Adds every missing ingredient of a recommendation. Returns how many were added. */
    public int addMissingIngredients(MealRecommendation rec) {
        for (RecipeIngredient ri : rec.getMissingIngredients()) {
            addItem(ri.getName(), ri.getQuantity(), ri.getUnit(), rec.getRecipe().getName());
        }
        return rec.getMissingIngredients().size();
    }

    /** Overloaded - compares a recipe (at N servings) with the pantry and adds what is missing. */
    public int addMissingIngredients(Recipe recipe, int servings, List<Ingredient> pantry, MealRecommendationEngine engine) {
        List<RecipeIngredient> missing = engine.findMissingIngredients(recipe, servings, pantry);
        for (RecipeIngredient ri : missing) addItem(ri.getName(), ri.getQuantity(), ri.getUnit(), recipe.getName());
        return missing.size();
    }

    // ================================================================== update / remove
    public void setPurchased(int index, boolean purchased) {
        items.get(index).setPurchased(purchased);
    }

    public ShoppingListItem remove(int index) { return items.remove(index); }

    /** Removes all purchased items and returns them (so they can be moved into the pantry). */
    public List<ShoppingListItem> removePurchased() {
        List<ShoppingListItem> removed = new ArrayList<>();
        Iterator<ShoppingListItem> it = items.iterator();
        while (it.hasNext()) {
            ShoppingListItem s = it.next();
            if (s.isPurchased()) { removed.add(s); it.remove(); }
        }
        return removed;
    }

    public void clear() { items.clear(); }

    public List<ShoppingListItem> getItems() { return new ArrayList<>(items); }
    public ShoppingListItem get(int index) { return items.get(index); }
    public int size() { return items.size(); }

    public int getRemainingCount() {
        int n = 0;
        for (ShoppingListItem s : items) if (!s.isPurchased()) n++;
        return n;
    }
}

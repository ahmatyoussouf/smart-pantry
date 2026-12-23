package service;

import model.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Manages the pantry: an ArrayList<Ingredient> that holds Vegetable, Fruit, Grain, Dairy,
 * Protein and Staple objects together (POLYMORPHISM). Provides add / edit / delete / search.
 */
public class PantryManager {

    private final ArrayList<Ingredient> items = new ArrayList<>();

    public PantryManager() { }

    public PantryManager(List<Ingredient> initialItems) {
        items.addAll(initialItems);
    }

    // ================================================================== add (overloaded)
    /**
     * Overload 1 - adds a ready-made Ingredient object. If the same ingredient with the same
     * use-by date and condition already exists, the quantities are merged instead of duplicated.
     */
    public void addIngredient(Ingredient ingredient) {
        Objects.requireNonNull(ingredient, "ingredient");
        for (Ingredient existing : items) {
            if (NameUtil.matches(existing.getName(), ingredient.getName())
                    && existing.getCategory().equals(ingredient.getCategory())
                    && UnitConverter.areCompatible(existing.getUnit(), ingredient.getUnit())
                    && Objects.equals(existing.getUseByDate(), ingredient.getUseByDate())
                    && existing.getCondition() == ingredient.getCondition()) {
                existing.addQuantity(ingredient.getQuantity(), ingredient.getUnit());
                return;
            }
        }
        items.add(ingredient);
    }

    /** Overload 2 - builds the right subclass from simple values. */
    public Ingredient addIngredient(String name, double quantity, String unit, String category) {
        Ingredient ing = IngredientFactory.create(category, name, quantity, unit, Condition.FRESH, null);
        addIngredient(ing);
        return ing;
    }

    /** Overload 3 - from a (user-corrected) recognition result with an estimated use-by date. */
    public Ingredient addIngredient(RecognitionResult r, int shelfLifeDays) {
        Ingredient ing = IngredientFactory.create(r.getCategory(), r.getName(), r.getQuantity(), r.getUnit(),
                Condition.FRESH, LocalDate.now().plusDays(shelfLifeDays));
        addIngredient(ing);
        return ing;
    }

    // ================================================================== edit / delete
    public void updateIngredient(int index, Ingredient replacement) {
        checkIndex(index);
        items.set(index, Objects.requireNonNull(replacement));
    }

    public Ingredient removeIngredient(int index) {
        checkIndex(index);
        return items.remove(index);
    }

    public boolean removeIngredient(Ingredient ingredient) {
        return items.remove(ingredient);
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= items.size()) throw new IndexOutOfBoundsException("No pantry item at row " + (index + 1));
    }

    // ================================================================== cooking
    /**
     * Takes an amount out of the pantry after cooking, using the item that expires FIRST
     * (first-expired-first-out reduces waste). Items that reach zero are removed.
     * @return the amount that could not be taken (0 if the pantry had enough)
     */
    public double useIngredient(String name, double amount, String unit, IngredientCatalog catalog) {
        double remaining = amount;
        List<Ingredient> candidates = new ArrayList<>(items);
        candidates.sort(Comparator.comparingLong(Ingredient::daysUntilExpiry));
        for (Ingredient i : candidates) {
            if (remaining <= 1e-9) break;
            if (!i.isUsable() || !catalog.sameIngredient(i.getName(), name)
                    || !UnitConverter.areCompatible(i.getUnit(), unit)) continue;
            double available = UnitConverter.convert(i.getQuantity(), i.getUnit(), unit);
            double take = Math.min(available, remaining);
            i.setQuantity(Math.max(0, i.getQuantity() - UnitConverter.convert(take, unit, i.getUnit())));
            remaining -= take;
            if (i.getQuantity() < 1e-6) items.remove(i);
        }
        return Math.max(0, remaining);
    }

    // ================================================================== queries
    public Ingredient get(int index) { checkIndex(index); return items.get(index); }
    public int size() { return items.size(); }
    public int indexOf(Ingredient i) { return items.indexOf(i); }

    /** Copy of all items, so callers cannot modify the internal list directly (encapsulation). */
    public List<Ingredient> getAll() { return new ArrayList<>(items); }

    /** Keyword search on name or category. */
    public List<Ingredient> search(String keyword) {
        List<Ingredient> result = new ArrayList<>();
        String k = keyword == null ? "" : keyword.toLowerCase().trim();
        for (Ingredient i : items) {
            if (k.isEmpty() || i.getName().toLowerCase().contains(k) || i.getCategory().toLowerCase().contains(k)) {
                result.add(i);
            }
        }
        return result;
    }

    public List<Ingredient> filterByCategory(String category) {
        List<Ingredient> result = new ArrayList<>();
        for (Ingredient i : items) if (i.getCategory().equalsIgnoreCase(category)) result.add(i);
        return result;
    }

    /** Usable items that should be eaten within the given number of days, soonest first. */
    public List<Ingredient> getExpiringSoon(int days) {
        List<Ingredient> result = new ArrayList<>();
        for (Ingredient i : items) if (i.isUsable() && i.isExpiringSoon(days)) result.add(i);
        result.sort(Comparator.comparingLong(Ingredient::daysUntilExpiry));
        return result;
    }

    public List<Ingredient> getExpiredOrSpoiled() {
        List<Ingredient> result = new ArrayList<>();
        for (Ingredient i : items) if (!i.isUsable()) result.add(i);
        return result;
    }

    public Map<String, Integer> countByCategory() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String c : IngredientFactory.CATEGORIES) counts.put(c, 0);
        for (Ingredient i : items) counts.merge(i.getCategory(), 1, Integer::sum);
        return counts;
    }

    public void sortByExpiry() { items.sort(Comparator.comparingLong(Ingredient::daysUntilExpiry)); }
    public void sortByName() { items.sort(Comparator.comparing(i -> i.getName().toLowerCase())); }
}

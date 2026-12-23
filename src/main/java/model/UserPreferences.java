package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The user's dietary restrictions, allergies, kitchen equipment, skill and time limits. */
public class UserPreferences {

    public static final String[] DIETS = {"vegetarian", "vegan", "gluten-free", "dairy-free"};
    public static final String[] ALLERGENS = {"nuts", "dairy", "gluten", "eggs", "soy", "fish", "shellfish", "sesame"};
    public static final String[] EQUIPMENT = {"Stove", "Oven", "Microwave", "Frying Pan", "Pot", "Blender", "Grill"};

    private final List<String> dietaryRestrictions = new ArrayList<>();
    private final List<String> allergies = new ArrayList<>();
    private final List<String> equipment = new ArrayList<>();
    private SkillLevel skillLevel = SkillLevel.BEGINNER;
    private int maxPrepMinutes = 45;
    private int servings = 2;

    /** Default preferences: beginner with the common equipment. */
    public UserPreferences() {
        equipment.add("Stove");
        equipment.add("Frying Pan");
        equipment.add("Pot");
    }

    // ---- dietary restrictions
    public void addDietaryRestriction(String diet) {
        String d = diet.trim().toLowerCase();
        if (!d.isEmpty() && !dietaryRestrictions.contains(d)) dietaryRestrictions.add(d);
    }
    public void clearDietaryRestrictions() { dietaryRestrictions.clear(); }
    public boolean hasRestriction(String diet) { return dietaryRestrictions.contains(diet.trim().toLowerCase()); }
    public List<String> getDietaryRestrictions() { return Collections.unmodifiableList(dietaryRestrictions); }

    // ---- allergies
    public void addAllergy(String allergen) {
        String a = allergen.trim().toLowerCase();
        if (!a.isEmpty() && !allergies.contains(a)) allergies.add(a);
    }
    public void clearAllergies() { allergies.clear(); }
    public boolean isAllergicTo(String allergen) { return allergies.contains(allergen.trim().toLowerCase()); }
    public List<String> getAllergies() { return Collections.unmodifiableList(allergies); }

    // ---- equipment
    public void addEquipment(String item) {
        for (String e : equipment) if (e.equalsIgnoreCase(item.trim())) return;
        if (!item.trim().isEmpty()) equipment.add(item.trim());
    }
    public void clearEquipment() { equipment.clear(); }
    public boolean hasEquipment(String item) {
        for (String e : equipment) if (e.equalsIgnoreCase(item.trim())) return true;
        return false;
    }
    public List<String> getEquipment() { return Collections.unmodifiableList(equipment); }

    // ---- skill / time / servings (validated setters)
    public SkillLevel getSkillLevel() { return skillLevel; }
    public void setSkillLevel(SkillLevel skillLevel) { this.skillLevel = skillLevel == null ? SkillLevel.BEGINNER : skillLevel; }

    public int getMaxPrepMinutes() { return maxPrepMinutes; }
    public void setMaxPrepMinutes(int minutes) {
        if (minutes < 5 || minutes > 600) throw new IllegalArgumentException("Max preparation time must be 5-600 minutes.");
        this.maxPrepMinutes = minutes;
    }

    public int getServings() { return servings; }
    public void setServings(int servings) {
        if (servings < 1 || servings > 20) throw new IllegalArgumentException("Servings must be between 1 and 20.");
        this.servings = servings;
    }
}

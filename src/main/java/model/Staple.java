package model;

import java.time.LocalDate;

/**
 * Cupboard staples (oil, salt, spices, sauces, sugar...). Not required by the brief,
 * but needed so every recognised ingredient has a category.
 * Extra attribute: whether it must be refrigerated after opening.
 */
public class Staple extends Ingredient {

    private boolean refrigerateAfterOpening;

    public Staple(String name, double quantity, String unit, Condition condition, LocalDate useBy) {
        this(name, quantity, unit, condition, useBy, guessFridge(name));
    }

    public Staple(String name, double quantity, String unit, Condition condition, LocalDate useBy, boolean refrigerateAfterOpening) {
        super(name, quantity, unit, condition, useBy);
        this.refrigerateAfterOpening = refrigerateAfterOpening;
    }

    private static boolean guessFridge(String name) {
        String n = name == null ? "" : name.toLowerCase();
        return n.contains("sauce") || n.contains("paste") || n.contains("mayo");
    }

    @Override
    public String getCategory() { return "Staple"; }

    @Override
    public String getStorageAdvice() {
        String n = getName().toLowerCase();
        if (n.contains("oil")) return "Keep sealed in a dark cupboard away from the heat of the stove.";
        if (n.contains("salt") || n.contains("sugar") || n.contains("honey")) return "Airtight container in a dry place - keeps almost indefinitely.";
        if (refrigerateAfterOpening) return "Cupboard while sealed; refrigerate after opening and use within 1 month.";
        return "Airtight jar away from heat and light; best used within 6-12 months.";
    }

    @Override
    public String displayDetails() {
        return super.displayDetails()
                + "After open: " + (refrigerateAfterOpening ? "Refrigerate" : "Cupboard is fine") + "\n";
    }

    @Override public String getExtraLabel() { return "Refrigerate after opening"; }
    @Override public String getExtraValue() { return String.valueOf(refrigerateAfterOpening); }
    @Override public void setExtraValue(String value) { if (value != null && !value.trim().isEmpty()) refrigerateAfterOpening = Boolean.parseBoolean(value.trim()); }
}

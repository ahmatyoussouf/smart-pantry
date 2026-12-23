package model;

import java.time.LocalDate;

/** A protein source (meat, fish, eggs, legumes, tofu). Extra attribute: plant-based or animal. */
public class Protein extends Ingredient {

    private boolean plantBased;

    public Protein(String name, double quantity, String unit, Condition condition, LocalDate useBy) {
        this(name, quantity, unit, condition, useBy, guessPlant(name));
    }

    public Protein(String name, double quantity, String unit, Condition condition, LocalDate useBy, boolean plantBased) {
        super(name, quantity, unit, condition, useBy);
        this.plantBased = plantBased;
    }

    private static boolean guessPlant(String name) {
        String n = name == null ? "" : name.toLowerCase();
        return n.contains("lentil") || n.contains("chickpea") || n.contains("bean") || n.contains("tofu")
                || n.contains("peanut") || n.contains("nut");
    }

    @Override
    public String getCategory() { return "Protein"; }

    @Override
    public String getStorageAdvice() {
        String n = getName().toLowerCase();
        if (n.contains("egg")) {
            return "Refrigerate in the original carton on a shelf (not the door), pointed end down.";
        }
        if (n.contains("tofu")) {
            return "Refrigerate. Once opened, cover with fresh water, change it daily and use within 3-5 days.";
        }
        if (plantBased) {
            return "Dry or canned: cool, dry cupboard. Once cooked or opened, refrigerate sealed and use within 3-4 days.";
        }
        return "Refrigerate at 0-4°C on the BOTTOM shelf in a sealed container so juices cannot drip. Cook or freeze within 1-2 days.";
    }

    @Override
    public String displayDetails() {
        return super.displayDetails()
                + "Source    : " + (plantBased ? "Plant-based protein" : "Animal protein") + "\n"
                + "Safety    : " + (plantBased ? "Low risk" : "High risk - keep cold, cook thoroughly") + "\n";
    }

    @Override public String getExtraLabel() { return "Plant-based"; }
    @Override public String getExtraValue() { return String.valueOf(plantBased); }
    @Override public void setExtraValue(String value) { if (value != null && !value.trim().isEmpty()) plantBased = Boolean.parseBoolean(value.trim()); }

    public boolean isPlantBased() { return plantBased; }
}

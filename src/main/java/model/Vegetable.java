package model;

import java.time.LocalDate;

/** A vegetable. Extra attribute: whether it is a leafy green. */
public class Vegetable extends Ingredient {

    private boolean leafy;

    /** Constructor overloading #1: leafy is guessed from the name. */
    public Vegetable(String name, double quantity, String unit, Condition condition, LocalDate useBy) {
        this(name, quantity, unit, condition, useBy, looksLeafy(name));
    }

    /** Constructor overloading #2: leafy given explicitly. */
    public Vegetable(String name, double quantity, String unit, Condition condition, LocalDate useBy, boolean leafy) {
        super(name, quantity, unit, condition, useBy);
        this.leafy = leafy;
    }

    private static boolean looksLeafy(String name) {
        String n = name == null ? "" : name.toLowerCase();
        return n.contains("spinach") || n.contains("lettuce") || n.contains("kale")
                || n.contains("cabbage") || n.contains("herb") || n.contains("parsley") || n.contains("coriander");
    }

    @Override
    public String getCategory() { return "Vegetable"; }

    @Override
    public String getStorageAdvice() {
        String n = getName().toLowerCase();
        if (leafy) {
            return "Wrap in a dry paper towel and keep in the fridge crisper drawer. Use within 3-5 days.";
        }
        if (n.contains("tomato")) {
            return "Keep at room temperature away from sunlight until ripe; refrigerate only once fully ripe.";
        }
        if (n.contains("onion") || n.contains("garlic") || n.contains("potato")) {
            return "Store in a cool, dark, ventilated place (not the fridge). Keep potatoes away from onions.";
        }
        return "Refrigerate in the crisper drawer in a breathable bag; wash just before use.";
    }

    @Override
    public String displayDetails() {
        return super.displayDetails()
                + "Type      : " + (leafy ? "Leafy green (wilts quickly)" : "Non-leafy vegetable") + "\n"
                + "Nutrition : Good source of fibre and vitamins\n";
    }

    @Override public String getExtraLabel() { return "Leafy green"; }
    @Override public String getExtraValue() { return String.valueOf(leafy); }
    @Override public void setExtraValue(String value) { if (value != null && !value.trim().isEmpty()) leafy = Boolean.parseBoolean(value.trim()); }

    public boolean isLeafy() { return leafy; }
    public void setLeafy(boolean leafy) { this.leafy = leafy; }
}

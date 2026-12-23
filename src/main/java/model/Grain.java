package model;

import java.time.LocalDate;

/** A grain or grain product (rice, pasta, bread...). Extra attribute: whole grain or refined. */
public class Grain extends Ingredient {

    private boolean wholeGrain;

    public Grain(String name, double quantity, String unit, Condition condition, LocalDate useBy) {
        this(name, quantity, unit, condition, useBy, guessWhole(name));
    }

    public Grain(String name, double quantity, String unit, Condition condition, LocalDate useBy, boolean wholeGrain) {
        super(name, quantity, unit, condition, useBy);
        this.wholeGrain = wholeGrain;
    }

    private static boolean guessWhole(String name) {
        String n = name == null ? "" : name.toLowerCase();
        return n.contains("brown") || n.contains("whole") || n.contains("oat");
    }

    @Override
    public String getCategory() { return "Grain"; }

    @Override
    public String getStorageAdvice() {
        String n = getName().toLowerCase();
        if (n.contains("bread") || n.contains("tortilla")) {
            return "Keep in a bread bin for 2-3 days or freeze sliced. Avoid the fridge - bread goes stale faster there.";
        }
        if (wholeGrain) {
            return "Airtight container in a cool place. Whole grains contain natural oils - use within 3-6 months.";
        }
        return "Airtight container in a cool, dry cupboard (keeps 1-2 years). Cooked rice: refrigerate within 1 hour, eat within 1 day.";
    }

    @Override
    public String displayDetails() {
        return super.displayDetails()
                + "Grain type: " + (wholeGrain ? "Whole grain (more fibre)" : "Refined grain") + "\n";
    }

    @Override public String getExtraLabel() { return "Whole grain"; }
    @Override public String getExtraValue() { return String.valueOf(wholeGrain); }
    @Override public void setExtraValue(String value) { if (value != null && !value.trim().isEmpty()) wholeGrain = Boolean.parseBoolean(value.trim()); }

    public boolean isWholeGrain() { return wholeGrain; }
}

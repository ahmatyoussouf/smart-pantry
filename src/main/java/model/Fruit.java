package model;

import java.time.LocalDate;

/** A fruit. Extra attribute: whether it keeps ripening after picking (climacteric fruit). */
public class Fruit extends Ingredient {

    private boolean ripensAfterPicking;

    public Fruit(String name, double quantity, String unit, Condition condition, LocalDate useBy) {
        this(name, quantity, unit, condition, useBy, guessRipens(name));
    }

    public Fruit(String name, double quantity, String unit, Condition condition, LocalDate useBy, boolean ripensAfterPicking) {
        super(name, quantity, unit, condition, useBy);
        this.ripensAfterPicking = ripensAfterPicking;
    }

    private static boolean guessRipens(String name) {
        String n = name == null ? "" : name.toLowerCase();
        return n.contains("banana") || n.contains("avocado") || n.contains("apple") || n.contains("mango")
                || n.contains("pear") || n.contains("peach") || n.contains("kiwi");
    }

    @Override
    public String getCategory() { return "Fruit"; }

    @Override
    public String getStorageAdvice() {
        String n = getName().toLowerCase();
        if (n.contains("banana")) {
            return "Keep at room temperature and away from other fruit - bananas release ethylene gas that speeds ripening.";
        }
        if (n.contains("berry") || n.contains("berries")) {
            return "Refrigerate unwashed in a single layer; wash just before eating. Use within 3-5 days.";
        }
        if (ripensAfterPicking) {
            return "Ripen at room temperature, then move to the fridge to slow further ripening.";
        }
        return "Store in the fridge or a cool place; citrus keeps 2-3 weeks.";
    }

    @Override
    public String displayDetails() {
        return super.displayDetails()
                + "Ripening  : " + (ripensAfterPicking ? "Continues to ripen after picking" : "Does not ripen further") + "\n";
    }

    @Override public String getExtraLabel() { return "Ripens after picking"; }
    @Override public String getExtraValue() { return String.valueOf(ripensAfterPicking); }
    @Override public void setExtraValue(String value) { if (value != null && !value.trim().isEmpty()) ripensAfterPicking = Boolean.parseBoolean(value.trim()); }

    public boolean isRipensAfterPicking() { return ripensAfterPicking; }
}

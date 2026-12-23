package model;

import java.time.LocalDate;

/** A dairy product. Extra attribute: whether the package has been opened. */
public class Dairy extends Ingredient {

    private boolean opened;

    public Dairy(String name, double quantity, String unit, Condition condition, LocalDate useBy) {
        this(name, quantity, unit, condition, useBy, false);
    }

    public Dairy(String name, double quantity, String unit, Condition condition, LocalDate useBy, boolean opened) {
        super(name, quantity, unit, condition, useBy);
        this.opened = opened;
    }

    @Override
    public String getCategory() { return "Dairy"; }

    @Override
    public String getStorageAdvice() {
        String n = getName().toLowerCase();
        String base;
        if (n.contains("cheese")) {
            base = "Wrap in baking paper, then loosely in plastic; keep in the fridge at 2-4°C.";
        } else if (n.contains("butter")) {
            base = "Refrigerate in its wrapper; can be frozen for up to 6 months.";
        } else {
            base = "Keep refrigerated at 1-4°C on a middle shelf, not in the door (temperature changes there).";
        }
        return base + (opened ? " Opened: use within 5-7 days." : " Unopened: follow the use-by date.");
    }

    @Override
    public String displayDetails() {
        return super.displayDetails()
                + "Package   : " + (opened ? "Opened" : "Sealed") + "\n"
                + "Allergen  : Contains dairy (milk protein / lactose)\n";
    }

    @Override public String getExtraLabel() { return "Opened"; }
    @Override public String getExtraValue() { return String.valueOf(opened); }
    @Override public void setExtraValue(String value) { if (value != null && !value.trim().isEmpty()) opened = Boolean.parseBoolean(value.trim()); }

    public boolean isOpened() { return opened; }
    public void setOpened(boolean opened) { this.opened = opened; }
}

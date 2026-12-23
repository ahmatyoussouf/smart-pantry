package model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * ABSTRACT base class for every pantry ingredient.
 *
 * OOP concepts shown here:
 *  - Encapsulation: all fields are private and changed only through validating setters.
 *  - Abstraction:   getCategory(), getStorageAdvice() ... are abstract, so every
 *                   subclass (Vegetable, Fruit, Grain, Dairy, Protein, Staple) MUST provide them.
 *  - Polymorphism:  displayDetails() and getStorageAdvice() are overridden in each subclass.
 *                   An ArrayList<Ingredient> can hold any subclass and the correct version
 *                   is chosen at run time (dynamic binding).
 */
public abstract class Ingredient {

    private String name;
    private double quantity;
    private String unit;
    private Condition condition;
    private LocalDate useByDate;     // optional - may be null

    protected Ingredient(String name, double quantity, String unit, Condition condition, LocalDate useByDate) {
        setName(name);
        setQuantity(quantity);
        setUnit(unit);
        setCondition(condition);
        setUseByDate(useByDate);
    }

    // ------------------------------------------------------------------ abstract API
    /** Category name, e.g. "Vegetable". */
    public abstract String getCategory();

    /** Storage advice specific to this kind of ingredient (overridden by every subclass). */
    public abstract String getStorageAdvice();

    /** Label of the subclass-specific attribute, e.g. "Leafy green". */
    public abstract String getExtraLabel();

    /** Value of the subclass-specific attribute as text (saved in the CSV file). */
    public abstract String getExtraValue();

    /** Restores the subclass-specific attribute from text (used when loading the CSV file). */
    public abstract void setExtraValue(String value);

    // ------------------------------------------------------------------ overridable behaviour
    /**
     * Returns a readable description. Subclasses OVERRIDE this method, call
     * super.displayDetails() and then append their own information.
     */
    public String displayDetails() {
        StringBuilder sb = new StringBuilder();
        sb.append(name).append("  [").append(getCategory()).append("]\n");
        sb.append("Quantity  : ").append(formatQuantity(quantity)).append(' ').append(unit).append('\n');
        sb.append("Condition : ").append(condition.getLabel()).append('\n');
        sb.append("Use-by    : ").append(useByDate == null ? "not set" : useByDate.toString())
          .append("  (").append(getStatusLabel()).append(")\n");
        return sb.toString();
    }

    // ------------------------------------------------------------------ expiry helpers
    /** Days left until the use-by date (negative if expired, Long.MAX_VALUE if no date). */
    public long daysUntilExpiry() {
        if (useByDate == null) return Long.MAX_VALUE;
        return ChronoUnit.DAYS.between(LocalDate.now(), useByDate);
    }

    public boolean isExpired() {
        return useByDate != null && daysUntilExpiry() < 0;
    }

    /** True if the item should be used within the given number of days. */
    public boolean isExpiringSoon(int days) {
        if (condition == Condition.USE_SOON) return true;
        long left = daysUntilExpiry();
        return useByDate != null && left >= 0 && left <= days;
    }

    /** An item can be cooked with if it is not spoiled and not past its use-by date. */
    public boolean isUsable() {
        return condition != Condition.SPOILED && !isExpired();
    }

    public String getStatusLabel() {
        if (condition == Condition.SPOILED) return "Spoiled";
        if (isExpired()) return "Expired";
        long left = daysUntilExpiry();
        if (useByDate != null && left == 0) return "Use today";
        if (useByDate != null && left <= 3) return "Use within " + left + (left == 1 ? " day" : " days");
        if (condition == Condition.USE_SOON) return "Use soon";
        return "OK";
    }

    // ------------------------------------------------------------------ overloaded quantity methods
    /** Adds an amount in the SAME unit (method overloading #1). */
    public void addQuantity(double amount) {
        setQuantity(quantity + amount);
    }

    /**
     * Adds an amount given in ANOTHER compatible unit, e.g. 0.5 kg to an item stored in g (overloading #2).
     * @throws IllegalArgumentException if the units cannot be converted (e.g. g and ml)
     */
    public void addQuantity(double amount, String fromUnit) {
        if (!UnitConverter.areCompatible(fromUnit, unit)) {
            throw new IllegalArgumentException("Cannot add " + fromUnit + " to " + unit);
        }
        setQuantity(quantity + UnitConverter.convert(amount, fromUnit, unit));
    }

    // ------------------------------------------------------------------ getters / setters (encapsulation)
    public String getName() { return name; }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Ingredient name cannot be empty.");
        }
        this.name = name.trim();
    }

    public double getQuantity() { return quantity; }

    public void setQuantity(double quantity) {
        if (Double.isNaN(quantity) || Double.isInfinite(quantity) || quantity < 0) {
            throw new IllegalArgumentException("Quantity must be zero or a positive number.");
        }
        this.quantity = quantity;
    }

    public String getUnit() { return unit; }

    public void setUnit(String unit) {
        if (unit == null || unit.trim().isEmpty()) {
            throw new IllegalArgumentException("Unit cannot be empty.");
        }
        this.unit = unit.trim().toLowerCase(Locale.ROOT);
    }

    public Condition getCondition() { return condition; }

    public void setCondition(Condition condition) {
        this.condition = (condition == null) ? Condition.GOOD : condition;
    }

    public LocalDate getUseByDate() { return useByDate; }

    public void setUseByDate(LocalDate useByDate) { this.useByDate = useByDate; }

    /** Formats 3.0 as "3" and 1.25 as "1.25". */
    public static String formatQuantity(double q) {
        if (q == Math.rint(q)) return String.valueOf((long) q);
        return String.format(Locale.ROOT, "%.2f", q).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    @Override
    public String toString() {
        return formatQuantity(quantity) + " " + unit + " " + name;
    }
}

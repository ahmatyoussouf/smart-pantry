package model;

/** One line of a recipe's ingredient list, e.g. "3 pcs egg" (may be optional, e.g. salt). */
public class RecipeIngredient {

    private final String name;
    private final double quantity;
    private final String unit;
    private final boolean optional;

    public RecipeIngredient(String name, double quantity, String unit, boolean optional) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("Recipe ingredient needs a name");
        if (quantity < 0) throw new IllegalArgumentException("Quantity cannot be negative");
        this.name = name.trim().toLowerCase();
        this.quantity = quantity;
        this.unit = UnitConverter.normalize(unit);
        this.optional = optional;
    }

    /** Overloaded constructor: required ingredient. */
    public RecipeIngredient(String name, double quantity, String unit) {
        this(name, quantity, unit, false);
    }

    /** Parses the CSV form "egg:3:pcs" or "salt:1:g:opt". */
    public static RecipeIngredient parse(String text) {
        String[] p = text.trim().split(":");
        if (p.length < 3) throw new IllegalArgumentException("Bad recipe ingredient: " + text);
        boolean opt = p.length > 3 && p[3].trim().equalsIgnoreCase("opt");
        return new RecipeIngredient(p[0], Double.parseDouble(p[1].trim()), p[2], opt);
    }

    /** Returns a NEW ingredient with the quantity multiplied (used when changing servings). */
    public RecipeIngredient scaled(double factor) {
        return new RecipeIngredient(name, quantity * factor, unit, optional);
    }

    public String toCsv() {
        return name + ":" + Ingredient.formatQuantity(quantity) + ":" + unit + (optional ? ":opt" : "");
    }

    public String getName() { return name; }
    public double getQuantity() { return quantity; }
    public String getUnit() { return unit; }
    public boolean isOptional() { return optional; }

    @Override
    public String toString() {
        String amount = unit.equals("pcs")
                ? Ingredient.formatQuantity(Math.round(quantity * 100) / 100.0) + " " + (quantity > 1 ? plural(name) : name)
                : UnitConverter.pretty(quantity, unit) + " " + name;
        return amount + (optional ? " (optional)" : "");
    }

    /** egg -> eggs, tomato -> tomatoes, berry -> berries. */
    static String plural(String word) {
        if (word.endsWith("s")) return word;
        if (word.endsWith("o")) return word + "es";
        if (word.endsWith("y") && word.length() > 2 && "aeiou".indexOf(word.charAt(word.length() - 2)) < 0) {
            return word.substring(0, word.length() - 1) + "ies";
        }
        return word + "s";
    }
}

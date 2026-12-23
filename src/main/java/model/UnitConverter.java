package model;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Converts between compatible units so quantities can be compared and combined.
 * Every unit belongs to a "dimension": mass (base g), volume (base ml) or count (base pcs).
 * Units that are unknown (e.g. "clove", "can") are only compatible with themselves.
 */
public final class UnitConverter {

    private static final Map<String, String> ALIASES = new HashMap<>();
    private static final Map<String, Double> TO_BASE = new HashMap<>();
    private static final Map<String, String> DIMENSION = new HashMap<>();

    static {
        // mass
        unit("g", "mass", 1, "g", "gram", "grams", "gr", "gm");
        unit("kg", "mass", 1000, "kg", "kilo", "kilos", "kilogram", "kilograms", "kgs");
        // volume
        unit("ml", "volume", 1, "ml", "milliliter", "milliliters", "millilitre", "millilitres");
        unit("l", "volume", 1000, "l", "liter", "liters", "litre", "litres", "ltr");
        unit("tsp", "volume", 5, "tsp", "teaspoon", "teaspoons");
        unit("tbsp", "volume", 15, "tbsp", "tablespoon", "tablespoons", "tbs");
        unit("cup", "volume", 240, "cup", "cups");
        // count
        unit("pcs", "count", 1, "pcs", "pc", "piece", "pieces", "pcs.", "x", "whole");
        unit("dozen", "count", 12, "dozen", "dozens");
        // simple named units (only compatible with themselves)
        for (String[] named : new String[][]{
                {"clove", "clove", "cloves"}, {"can", "can", "cans", "tin", "tins"},
                {"slice", "slice", "slices"}, {"pack", "pack", "packs", "packet", "packets"},
                {"bunch", "bunch", "bunches"}, {"pinch", "pinch", "pinches"}}) {
            for (int i = 1; i < named.length; i++) ALIASES.put(named[i], named[0]);
        }
    }

    private static void unit(String canonical, String dimension, double toBase, String... aliases) {
        for (String a : aliases) ALIASES.put(a, canonical);
        TO_BASE.put(canonical, toBase);
        DIMENSION.put(canonical, dimension);
    }

    private UnitConverter() { }

    /** True if the text is a unit we know (used by the ingredient recogniser). */
    public static boolean isKnownUnit(String text) {
        return text != null && ALIASES.containsKey(text.toLowerCase(Locale.ROOT).trim());
    }

    /** "grams" -> "g", "Tablespoons" -> "tbsp". Unknown units are returned lower-cased. */
    public static String normalize(String unit) {
        if (unit == null) return "pcs";
        String u = unit.toLowerCase(Locale.ROOT).trim();
        return ALIASES.getOrDefault(u, u.isEmpty() ? "pcs" : u);
    }

    private static String dimensionOf(String unit) {
        String u = normalize(unit);
        return DIMENSION.getOrDefault(u, "named:" + u);
    }

    public static boolean areCompatible(String unitA, String unitB) {
        return dimensionOf(unitA).equals(dimensionOf(unitB));
    }

    /** Converts a value from one unit to another compatible unit. */
    public static double convert(double value, String from, String to) {
        String f = normalize(from);
        String t = normalize(to);
        if (f.equals(t)) return value;
        if (!areCompatible(f, t)) throw new IllegalArgumentException("Incompatible units: " + from + " and " + to);
        return value * TO_BASE.getOrDefault(f, 1.0) / TO_BASE.getOrDefault(t, 1.0);
    }

    /** Base unit of the unit's dimension: g, ml, pcs, or the named unit itself. */
    public static String baseUnit(String unit) {
        String d = dimensionOf(unit);
        switch (d) {
            case "mass": return "g";
            case "volume": return "ml";
            case "count": return "pcs";
            default: return normalize(unit);
        }
    }

    /** Converts to the base unit (g / ml / pcs). */
    public static double toBase(double value, String unit) {
        return convert(value, unit, baseUnit(unit));
    }

    /** Pretty text: 1500 g -> "1.5 kg", 2000 ml -> "2 l". */
    public static String pretty(double value, String unit) {
        String u = normalize(unit);
        if (u.equals("g") && value >= 1000) return Ingredient.formatQuantity(round(value / 1000)) + " kg";
        if (u.equals("ml") && value >= 1000) return Ingredient.formatQuantity(round(value / 1000)) + " l";
        return Ingredient.formatQuantity(round(value)) + " " + u;
    }

    private static double round(double v) { return Math.round(v * 100.0) / 100.0; }
}

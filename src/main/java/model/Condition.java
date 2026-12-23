package model;

/** Physical condition of a pantry ingredient. */
public enum Condition {
    FRESH("Fresh"),
    GOOD("Good"),
    USE_SOON("Use soon"),
    SPOILED("Spoiled");

    private final String label;

    Condition(String label) { this.label = label; }

    public String getLabel() { return label; }

    /** Converts text such as "fresh" or "Use soon" to a Condition (defaults to GOOD). */
    public static Condition fromString(String text) {
        if (text != null) {
            for (Condition c : values()) {
                if (c.name().equalsIgnoreCase(text.trim()) || c.label.equalsIgnoreCase(text.trim())) {
                    return c;
                }
            }
        }
        return GOOD;
    }

    @Override
    public String toString() { return label; }
}

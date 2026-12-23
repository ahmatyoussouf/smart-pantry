package model;

/**
 * Cooking skill levels. Each level has a numeric rank so levels can be compared
 * (e.g. "is this recipe harder than the user's skill?").
 */
public enum SkillLevel {
    BEGINNER("Beginner", 1),
    INTERMEDIATE("Intermediate", 2),
    ADVANCED("Advanced", 3);

    private final String label;
    private final int rank;

    SkillLevel(String label, int rank) {
        this.label = label;
        this.rank = rank;
    }

    public String getLabel() { return label; }
    public int getRank() { return rank; }

    /** Converts text such as "beginner" or "Advanced" to a SkillLevel (defaults to BEGINNER). */
    public static SkillLevel fromString(String text) {
        if (text != null) {
            for (SkillLevel level : values()) {
                if (level.name().equalsIgnoreCase(text.trim()) || level.label.equalsIgnoreCase(text.trim())) {
                    return level;
                }
            }
        }
        return BEGINNER;
    }

    @Override
    public String toString() { return label; }
}

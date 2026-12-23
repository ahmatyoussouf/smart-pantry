package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A possible replacement for an ingredient, with pros, cons and allergy information. */
public class SubstitutionSuggestion {

    private final String original;
    private final String substitute;
    private final String ratio;
    private final List<String> suitableFor;   // cooking contexts: baking, frying, any...
    private final String advantages;
    private final String limitations;
    private final List<String> allergens;     // allergens the SUBSTITUTE contains

    public SubstitutionSuggestion(String original, String substitute, String ratio, List<String> suitableFor,
                                  String advantages, String limitations, List<String> allergens) {
        this.original = original.toLowerCase().trim();
        this.substitute = substitute.trim();
        this.ratio = ratio;
        this.suitableFor = new ArrayList<>();
        for (String s : suitableFor) if (!s.trim().isEmpty()) this.suitableFor.add(s.trim().toLowerCase());
        this.advantages = advantages;
        this.limitations = limitations;
        this.allergens = new ArrayList<>();
        for (String a : allergens) if (!a.trim().isEmpty()) this.allergens.add(a.trim().toLowerCase());
    }

    /** True if this substitute fits the cooking context (or is marked "any"). */
    public boolean isSuitableFor(String context) {
        return suitableFor.contains("any") || suitableFor.contains(context.toLowerCase());
    }

    /** True if the substitute contains something the user is allergic to. */
    public boolean conflictsWith(UserPreferences prefs) {
        for (String a : allergens) if (prefs.isAllergicTo(a)) return true;
        return false;
    }

    /** Readable allergy warning text. */
    public String getAllergyWarning() {
        if (allergens.isEmpty()) return "No common allergens";
        return "Contains: " + String.join(", ", allergens);
    }

    public String getOriginal() { return original; }
    public String getSubstitute() { return substitute; }
    public String getRatio() { return ratio; }
    public List<String> getSuitableFor() { return Collections.unmodifiableList(suitableFor); }
    public String getAdvantages() { return advantages; }
    public String getLimitations() { return limitations; }
    public List<String> getAllergens() { return Collections.unmodifiableList(allergens); }

    @Override
    public String toString() { return original + " -> " + substitute; }
}

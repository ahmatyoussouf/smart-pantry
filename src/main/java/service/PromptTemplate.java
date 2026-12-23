package service;

import java.util.Map;

/**
 * A tiny local "prompt template" engine. Templates contain {placeholders} that are filled
 * with values computed by the rule-based engine, producing natural-sounding explanations
 * the way an AI assistant would - but 100% offline and deterministic.
 */
public class PromptTemplate {

    /** Explanation shown on every recommendation card. */
    public static final PromptTemplate RECOMMENDATION = new PromptTemplate(
            "{match}% of the ingredients for {recipe} are already in your pantry: {have}. {missing} {bonus}");

    /** Used when the pantry has none of the main ingredients. */
    public static final PromptTemplate NOTHING_IN_PANTRY = new PromptTemplate(
            "You don't have the main ingredients for {recipe} yet - you would need to buy {missing}. {bonus}");

    /** Answer shown by the "Ask the Advisor" box. */
    public static final PromptTemplate ADVISOR_ANSWER = new PromptTemplate(
            "Based on your request{understood}, my top pick is {recipe} ({minutes} min, {difficulty}). {why} "
            + "I also considered {others}.");

    /** Answer when nothing fits. */
    public static final PromptTemplate NO_RESULT = new PromptTemplate(
            "I could not find a recipe that fits{understood}. Try relaxing your filters or adding more ingredients to your pantry.");

    private final String template;

    public PromptTemplate(String template) {
        this.template = template;
    }

    /** Replaces every {key} with its value; unknown placeholders become empty. */
    public String fill(Map<String, String> values) {
        String result = template;
        for (Map.Entry<String, String> e : values.entrySet()) {
            result = result.replace("{" + e.getKey() + "}", e.getValue() == null ? "" : e.getValue());
        }
        return result.replaceAll("\\{[a-zA-Z]+}", "").replaceAll("\\s{2,}", " ").trim();
    }

    public String getTemplate() { return template; }
}

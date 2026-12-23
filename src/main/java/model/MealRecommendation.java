package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Result produced by the recommendation engine for one recipe: score + explanation. */
public class MealRecommendation implements Comparable<MealRecommendation> {

    private final Recipe recipe;
    private double score;                                       // 0 - 100
    private int matchPercent;                                   // % of required ingredients available
    private final List<String> availableIngredients = new ArrayList<>();
    private final List<RecipeIngredient> missingIngredients = new ArrayList<>();
    private final List<String> reasons = new ArrayList<>();     // why it was recommended (+)
    private final List<String> warnings = new ArrayList<>();    // things to watch (-)
    private String summary = "";                                // sentence built from a prompt template

    public MealRecommendation(Recipe recipe) { this.recipe = recipe; }

    public void addReason(String r) { reasons.add(r); }
    public void addWarning(String w) { warnings.add(w); }
    public void addAvailable(String name) { availableIngredients.add(name); }
    public void addMissing(RecipeIngredient ri) { missingIngredients.add(ri); }

    public Recipe getRecipe() { return recipe; }
    public double getScore() { return score; }
    public void setScore(double score) { this.score = Math.max(0, Math.min(100, score)); }
    public int getMatchPercent() { return matchPercent; }
    public void setMatchPercent(int matchPercent) { this.matchPercent = matchPercent; }
    public List<String> getAvailableIngredients() { return Collections.unmodifiableList(availableIngredients); }
    public List<RecipeIngredient> getMissingIngredients() { return Collections.unmodifiableList(missingIngredients); }
    public List<String> getReasons() { return Collections.unmodifiableList(reasons); }
    public List<String> getWarnings() { return Collections.unmodifiableList(warnings); }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    /** Higher score first (used by Collections.sort). */
    @Override
    public int compareTo(MealRecommendation other) {
        return Double.compare(other.score, this.score);
    }
}

package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A step-by-step cooking tutorial generated for a recipe, a number of servings and a skill level.
 * Keeps track of the current step so the GUI can navigate with Previous / Next.
 */
public class CookingTutorial {

    private final Recipe recipe;
    private final int servings;
    private final SkillLevel skillLevel;
    private final List<String> steps;
    private final List<RecipeIngredient> scaledIngredients;
    private final int estimatedMinutes;
    private int currentStep;   // 0-based index

    public CookingTutorial(Recipe recipe, int servings, SkillLevel skillLevel, List<String> steps,
                           List<RecipeIngredient> scaledIngredients, int estimatedMinutes) {
        if (steps == null || steps.isEmpty()) throw new IllegalArgumentException("A tutorial needs at least one step");
        this.recipe = recipe;
        this.servings = servings;
        this.skillLevel = skillLevel;
        this.steps = new ArrayList<>(steps);
        this.scaledIngredients = new ArrayList<>(scaledIngredients);
        this.estimatedMinutes = estimatedMinutes;
        this.currentStep = 0;
    }

    // ---- step navigation
    public String getCurrentStep() { return steps.get(currentStep); }
    public int getCurrentStepNumber() { return currentStep + 1; }
    public int getTotalSteps() { return steps.size(); }
    public boolean hasNext() { return currentStep < steps.size() - 1; }
    public boolean hasPrevious() { return currentStep > 0; }

    /** Moves to the next step; returns false if already on the last step. */
    public boolean nextStep() {
        if (!hasNext()) return false;
        currentStep++;
        return true;
    }

    /** Moves to the previous step; returns false if already on the first step. */
    public boolean previousStep() {
        if (!hasPrevious()) return false;
        currentStep--;
        return true;
    }

    public void goToStep(int stepNumber) {
        if (stepNumber < 1 || stepNumber > steps.size()) throw new IllegalArgumentException("No such step: " + stepNumber);
        currentStep = stepNumber - 1;
    }

    public int getProgressPercent() { return (int) Math.round(100.0 * (currentStep + 1) / steps.size()); }

    public Recipe getRecipe() { return recipe; }
    public int getServings() { return servings; }
    public SkillLevel getSkillLevel() { return skillLevel; }
    public List<String> getSteps() { return Collections.unmodifiableList(steps); }
    public List<RecipeIngredient> getScaledIngredients() { return Collections.unmodifiableList(scaledIngredients); }
    public int getEstimatedMinutes() { return estimatedMinutes; }

    /** One-line description used in the "Recent tutorials" list, e.g. "Shakshuka - 4 servings, Advanced (step 2 of 7)". */
    public String getSummary() {
        return recipe.getName() + " - " + servings + (servings == 1 ? " serving, " : " servings, ")
                + skillLevel.getLabel() + " (step " + getCurrentStepNumber() + " of " + getTotalSteps() + ")";
    }
}

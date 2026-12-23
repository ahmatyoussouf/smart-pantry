package service;

import model.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The "AI" of the application: a transparent, RULE-BASED recommendation engine.
 *
 * For each recipe:
 *   STEP 1 - Hard rules (filters): diet, allergies, equipment, skill far too high  -> excluded with a reason.
 *   STEP 2 - Scoring (0-100):
 *            60 pts  ingredient match (% of required ingredients in the pantry)
 *           +8 each  uses an ingredient that expires soon (max +16)   -> reduces food waste
 *           +10      fits the time limit             (-15 if over the limit)
 *           +10 / +6 matches / is below the skill level (-10 if one level above)
 *           +6       nothing to buy
 *           +6 each  matches a keyword typed in "Ask the Advisor"
 *   STEP 3 - Ranking: sort by score, explain each result with a prompt template.
 *
 * It also generates cooking tutorials (overloaded generateCookingTutorial methods).
 */
public class MealRecommendationEngine {

    public static final int EXPIRY_WINDOW_DAYS = 3;

    private final IngredientCatalog catalog;                 // may be null (simple name matching)
    private final List<String> lastExcluded = new ArrayList<>();

    /** COLLECTION: every tutorial generated in this session, newest first (shown as "Recent tutorials"). */
    public static final int MAX_TUTORIAL_HISTORY = 10;
    private final ArrayList<CookingTutorial> tutorialHistory = new ArrayList<>();

    public MealRecommendationEngine(IngredientCatalog catalog) {
        this.catalog = catalog;
    }

    // ================================================================== recommend (overloaded)
    /** Overload 1 - all recipes ranked for the pantry and preferences. */
    public List<MealRecommendation> recommend(List<Ingredient> pantry, List<Recipe> recipes, UserPreferences prefs) {
        return recommend(pantry, recipes, prefs, "");
    }

    /** Overload 2 - only the best N recommendations. */
    public List<MealRecommendation> recommend(List<Ingredient> pantry, List<Recipe> recipes, UserPreferences prefs, int topN) {
        List<MealRecommendation> all = recommend(pantry, recipes, prefs, "");
        return new ArrayList<>(all.subList(0, Math.min(topN, all.size())));
    }

    /** Overload 3 - with a natural-language request such as "something quick with eggs, vegetarian, under 15 min". */
    public List<MealRecommendation> recommend(List<Ingredient> pantry, List<Recipe> recipes, UserPreferences prefs, String query) {
        lastExcluded.clear();
        QueryIntent intent = parseQuery(query);
        List<MealRecommendation> results = new ArrayList<>();
        for (Recipe r : recipes) {
            String reason = checkHardRules(r, prefs, intent);
            if (reason != null) {
                lastExcluded.add(r.getName() + " - " + reason);
                continue;
            }
            results.add(evaluate(r, pantry, prefs, intent));
        }
        Collections.sort(results);     // uses MealRecommendation.compareTo (highest score first)
        return results;
    }

    /** Recipes removed by the hard rules in the last call, with the reason (shown in the GUI). */
    public List<String> getLastExcluded() { return new ArrayList<>(lastExcluded); }

    // ================================================================== step 1: hard rules
    private String checkHardRules(Recipe r, UserPreferences prefs, QueryIntent intent) {
        for (String diet : prefs.getDietaryRestrictions()) {
            if (!satisfiesDiet(r, diet)) return "not " + diet;
        }
        for (String diet : intent.diets) {
            if (!satisfiesDiet(r, diet)) return "not " + diet + " (from your request)";
        }
        Set<String> allergens = AllergenDetector.detect(r);
        for (String a : allergens) {
            if (prefs.isAllergicTo(a)) return "contains " + a + " (allergy) - see Substitutions";
        }
        for (String eq : r.getEquipment()) {
            if (!prefs.hasEquipment(eq)) return "needs " + article(eq) + " " + eq + ", which is not in your kitchen";
        }
        if (r.getDifficulty().getRank() - prefs.getSkillLevel().getRank() >= 2) {
            return r.getDifficulty().getLabel() + " recipe - too hard for a " + prefs.getSkillLevel().getLabel();
        }
        return null;
    }

    private static String article(String word) {
        return "aeiouAEIOU".indexOf(word.charAt(0)) >= 0 ? "an" : "a";
    }

    private boolean satisfiesDiet(Recipe r, String diet) {
        if (diet.equals("vegetarian")) return r.hasTag("vegetarian") || r.hasTag("vegan");
        return r.hasTag(diet);
    }

    // ================================================================== step 2: scoring
    private MealRecommendation evaluate(Recipe r, List<Ingredient> pantry, UserPreferences prefs, QueryIntent intent) {
        MealRecommendation rec = new MealRecommendation(r);
        double score = 0;

        // --- ingredient match (60 points)
        List<RecipeIngredient> required = r.getRequiredIngredients();
        double points = 0;
        for (RecipeIngredient ri : required) {
            double missing = missingAmount(ri, pantry);
            if (missing <= 0) {
                points += 1;
                rec.addAvailable(ri.getName());
            } else if (missing < ri.getQuantity()) {
                points += 0.5;
                rec.addAvailable(ri.getName() + " (not enough)");
                rec.addMissing(new RecipeIngredient(ri.getName(), missing, ri.getUnit()));
            } else {
                rec.addMissing(ri);
            }
        }
        int match = required.isEmpty() ? 100 : (int) Math.round(100 * points / required.size());
        rec.setMatchPercent(match);
        score += 0.6 * match;

        // --- food-waste rule: uses ingredients that expire soon
        int wasteBonus = 0;
        for (Ingredient p : pantry) {
            if (p.isUsable() && p.isExpiringSoon(EXPIRY_WINDOW_DAYS) && recipeUses(r, p.getName()) && wasteBonus < 16) {
                wasteBonus += 8;
                rec.addReason("Uses your " + p.getName() + " before it goes off (" + p.getStatusLabel().toLowerCase() + ") - less food waste");
            }
        }
        score += wasteBonus;

        // --- time rule
        if (r.getPrepMinutes() <= prefs.getMaxPrepMinutes()) {
            score += 10;
            rec.addReason("Ready in " + r.getPrepMinutes() + " min (your limit is " + prefs.getMaxPrepMinutes() + " min)");
        } else {
            score -= 15;
            rec.addWarning("Takes " + r.getPrepMinutes() + " min - over your " + prefs.getMaxPrepMinutes() + " min limit");
        }

        // --- skill rule
        int gap = r.getDifficulty().getRank() - prefs.getSkillLevel().getRank();
        if (gap == 0) {
            score += 10;
            rec.addReason("Matches your " + prefs.getSkillLevel().getLabel().toLowerCase() + " skill level");
        } else if (gap < 0) {
            score += 6;
            rec.addReason("Easy for your skill level");
        } else {
            score -= 10;
            rec.addWarning("A step above your skill level - good practice, follow the tutorial carefully");
        }

        // --- nothing to buy
        if (rec.getMissingIngredients().isEmpty()) {
            score += 6;
            rec.addReason("You have everything - no shopping needed");
        }

        // --- keywords from "Ask the Advisor"
        score += applyQuery(r, intent, rec);

        rec.setScore(score);
        rec.setSummary(buildSummary(rec, wasteBonus > 0));
        return rec;
    }

    /** How much of a recipe ingredient is still missing from the pantry (0 = we have enough). */
    public double missingAmount(RecipeIngredient ri, List<Ingredient> pantry) {
        double available = 0;
        boolean foundIncompatible = false;
        for (Ingredient p : pantry) {
            if (!p.isUsable() || !same(p.getName(), ri.getName())) continue;
            if (UnitConverter.areCompatible(p.getUnit(), ri.getUnit())) {
                available += UnitConverter.convert(p.getQuantity(), p.getUnit(), ri.getUnit());
            } else {
                foundIncompatible = true;     // e.g. pantry "1 bunch", recipe "100 g" - assume it is enough
            }
        }
        if (available == 0 && foundIncompatible) return 0;
        return Math.max(0, ri.getQuantity() - available);
    }

    /** Missing ingredients for a recipe at a given number of servings (used for the shopping list). */
    public List<RecipeIngredient> findMissingIngredients(Recipe recipe, int servings, List<Ingredient> pantry) {
        double factor = (double) servings / recipe.getServings();
        List<RecipeIngredient> missing = new ArrayList<>();
        for (RecipeIngredient ri : recipe.getRequiredIngredients()) {
            RecipeIngredient scaled = ri.scaled(factor);
            double m = missingAmount(scaled, pantry);
            if (m > 0) missing.add(new RecipeIngredient(ri.getName(), m, ri.getUnit()));
        }
        return missing;
    }

    private boolean same(String a, String b) {
        return catalog != null ? catalog.sameIngredient(a, b) : NameUtil.matches(a, b);
    }

    private boolean recipeUses(Recipe r, String ingredientName) {
        for (RecipeIngredient ri : r.getIngredients()) if (same(ri.getName(), ingredientName)) return true;
        return false;
    }

    // ================================================================== natural-language query
    /** What we understood from the user's request text. */
    public static class QueryIntent {
        final List<String> keywords = new ArrayList<>();
        final List<String> ingredients = new ArrayList<>();
        final List<String> diets = new ArrayList<>();
        int maxMinutes = 0;
        boolean quick = false;

        public String describe() {
            List<String> parts = new ArrayList<>();
            if (!ingredients.isEmpty()) parts.add("with " + String.join(", ", ingredients));
            if (!diets.isEmpty()) parts.add(String.join(", ", diets));
            if (maxMinutes > 0) parts.add("under " + maxMinutes + " min");
            else if (quick) parts.add("quick");
            if (!keywords.isEmpty()) parts.add("\"" + String.join(" ", keywords) + "\"");
            return parts.isEmpty() ? "" : " (" + String.join("; ", parts) + ")";
        }
    }

    private static final Pattern MINUTES = Pattern.compile("(\\d+)\\s*(min|mins|minute|minutes)");
    private static final List<String> STOP = java.util.Arrays.asList("something", "what", "can", "cook", "make", "with", "and", "the",
            "for", "want", "would", "like", "some", "using", "use", "have", "under", "less", "than", "dish", "meal",
            "recipe", "food", "please", "give", "suggest", "today", "tonight", "that", "this", "me", "my", "i", "a");

    public QueryIntent parseQuery(String query) {
        QueryIntent intent = new QueryIntent();
        if (query == null || query.trim().isEmpty()) return intent;
        String q = query.toLowerCase(Locale.ROOT);
        Matcher m = MINUTES.matcher(q);
        if (m.find()) {
            intent.maxMinutes = Integer.parseInt(m.group(1));
            q = q.replace(m.group(), " ");
        }
        for (String d : UserPreferences.DIETS) {
            if (q.contains(d)) { intent.diets.add(d); q = q.replace(d, " "); }
        }
        for (String word : q.replaceAll("[^a-z ]", " ").split("\\s+")) {
            if (word.length() < 3 || STOP.contains(word)) continue;
            if (word.equals("quick") || word.equals("fast") || word.equals("easy")) { intent.quick = true; continue; }
            if (catalog != null && catalog.lookup(word) != null) {
                String canon = catalog.canonicalName(word);
                if (!intent.ingredients.contains(canon)) intent.ingredients.add(canon);
            } else if (!intent.keywords.contains(word)) {
                intent.keywords.add(word);
            }
        }
        return intent;
    }

    private double applyQuery(Recipe r, QueryIntent intent, MealRecommendation rec) {
        double bonus = 0;
        for (String ing : intent.ingredients) {
            if (recipeUses(r, ing)) { bonus += 8; rec.addReason("Uses " + ing + " as you asked"); }
            else bonus -= 4;
        }
        String text = (r.getName() + " " + r.getCuisine() + " " + String.join(" ", r.getTags()) + " " + r.getDescription()).toLowerCase();
        for (String k : intent.keywords) {
            if (text.contains(k)) { bonus += 6; rec.addReason("Matches \"" + k + "\""); }
        }
        if (intent.quick && r.getPrepMinutes() <= 20) { bonus += 6; rec.addReason("Quick, as you asked"); }
        if (intent.maxMinutes > 0) {
            if (r.getPrepMinutes() <= intent.maxMinutes) bonus += 6;
            else { bonus -= 20; rec.addWarning("Longer than the " + intent.maxMinutes + " min you asked for"); }
        }
        return bonus;
    }

    /** Natural-language answer for the "Ask the Advisor" box (uses a prompt template). */
    public String answer(String query, List<MealRecommendation> ranked) {
        QueryIntent intent = parseQuery(query);
        Map<String, String> v = new LinkedHashMap<>();
        v.put("understood", intent.describe());
        if (ranked.isEmpty()) return PromptTemplate.NO_RESULT.fill(v);
        MealRecommendation top = ranked.get(0);
        v.put("recipe", top.getRecipe().getName());
        v.put("minutes", String.valueOf(top.getRecipe().getPrepMinutes()));
        v.put("difficulty", top.getRecipe().getDifficulty().getLabel().toLowerCase());
        v.put("why", top.getReasons().isEmpty() ? "" : top.getReasons().get(0) + ".");
        List<String> others = new ArrayList<>();
        for (int i = 1; i < Math.min(3, ranked.size()); i++) others.add(ranked.get(i).getRecipe().getName());
        v.put("others", others.isEmpty() ? "nothing else" : String.join(" and ", others));
        return PromptTemplate.ADVISOR_ANSWER.fill(v);
    }

    private String buildSummary(MealRecommendation rec, boolean savesWaste) {
        Map<String, String> v = new LinkedHashMap<>();
        v.put("recipe", rec.getRecipe().getName());
        v.put("match", String.valueOf(rec.getMatchPercent()));
        List<String> have = rec.getAvailableIngredients();
        v.put("have", have.isEmpty() ? "none of the main ingredients" : String.join(", ", have.subList(0, Math.min(4, have.size())))
                + (have.size() > 4 ? " and more" : ""));
        List<RecipeIngredient> miss = rec.getMissingIngredients();
        if (miss.isEmpty()) {
            v.put("missing", "Nothing is missing.");
        } else {
            List<String> names = new ArrayList<>();
            for (RecipeIngredient ri : miss) names.add(ri.getName());
            v.put("missing", "You only need to buy " + String.join(", ", names) + ".");
        }
        v.put("bonus", savesWaste ? "Cooking it now saves food that is about to expire." : "");
        if (have.isEmpty()) {
            List<String> names = new ArrayList<>();
            for (RecipeIngredient ri : miss) names.add(ri.getName());
            v.put("missing", String.join(", ", names));
            return PromptTemplate.NOTHING_IN_PANTRY.fill(v);
        }
        return PromptTemplate.RECOMMENDATION.fill(v);
    }

    // ================================================================== cooking tutorials (OVERLOADED)
    /** Overload 1 - recipe only: original servings, recipe's own difficulty. */
    public CookingTutorial generateCookingTutorial(Recipe recipe) {
        return generateCookingTutorial(recipe, recipe.getServings(), recipe.getDifficulty());
    }

    /** Overload 2 - recipe + servings: quantities are scaled. */
    public CookingTutorial generateCookingTutorial(Recipe recipe, int servings) {
        return generateCookingTutorial(recipe, servings, recipe.getDifficulty());
    }

    /** Overload 3 - recipe + skill level: steps are adapted to the cook. */
    public CookingTutorial generateCookingTutorial(Recipe recipe, SkillLevel skillLevel) {
        return generateCookingTutorial(recipe, recipe.getServings(), skillLevel);
    }

    /** Overload 4 - recipe + user preferences (servings and skill taken from the profile). */
    public CookingTutorial generateCookingTutorial(Recipe recipe, UserPreferences prefs) {
        return generateCookingTutorial(recipe, prefs.getServings(), prefs.getSkillLevel());
    }

    /** Overload 5 - the full version: recipe + servings + skill level. All others call this one. */
    public CookingTutorial generateCookingTutorial(Recipe recipe, int servings, SkillLevel skillLevel) {
        if (recipe == null) throw new IllegalArgumentException("Choose a recipe first.");
        if (servings < 1 || servings > 20) throw new IllegalArgumentException("Servings must be between 1 and 20.");
        if (skillLevel == null) skillLevel = SkillLevel.BEGINNER;

        double factor = (double) servings / recipe.getServings();
        List<RecipeIngredient> scaled = new ArrayList<>();
        List<String> shortList = new ArrayList<>();
        for (RecipeIngredient ri : recipe.getIngredients()) {
            RecipeIngredient s = ri.scaled(factor);
            scaled.add(s);
            shortList.add(s.toString());
        }

        List<String> steps = new ArrayList<>();
        String scaleNote = servings != recipe.getServings()
                ? " (quantities scaled from " + recipe.getServings() + " to " + servings + " servings)" : "";
        switch (skillLevel) {
            case BEGINNER:
                steps.add("Get ready: wash your hands, read the whole recipe once, and measure everything out" + scaleNote
                        + ": " + String.join(", ", shortList) + ".");
                for (String step : recipe.getSteps()) {
                    String tip = tipFor(step);
                    steps.add(tip == null ? step : step + "\n\n" + tip);
                }
                steps.add("Taste before serving and adjust the seasoning. Clean as you go - well done!");
                break;
            case INTERMEDIATE:
                steps.add("Prep" + scaleNote + ": " + String.join(", ", shortList) + ".");
                steps.addAll(recipe.getSteps());
                break;
            default: // ADVANCED - original steps plus a challenge
                steps.addAll(recipe.getSteps());
                steps.add("Chef's challenge: " + challengeFor(recipe));
                break;
        }

        double skillFactor = skillLevel == SkillLevel.BEGINNER ? 1.25 : skillLevel == SkillLevel.ADVANCED ? 0.85 : 1.0;
        double batchFactor = 1 + Math.max(0, factor - 1) * 0.15;     // bigger batches take a little longer
        int minutes = (int) Math.round(recipe.getPrepMinutes() * skillFactor * batchFactor);
        return remember(new CookingTutorial(recipe, servings, skillLevel, steps, scaled, minutes));
    }

    /**
     * Stores a new tutorial at the front of the ArrayList. An older tutorial for the same recipe, servings
     * and skill level is replaced, and only the newest MAX_TUTORIAL_HISTORY tutorials are kept.
     */
    private CookingTutorial remember(CookingTutorial t) {
        for (int i = tutorialHistory.size() - 1; i >= 0; i--) {
            CookingTutorial old = tutorialHistory.get(i);
            if (old.getRecipe() == t.getRecipe() && old.getServings() == t.getServings()
                    && old.getSkillLevel() == t.getSkillLevel()) {
                tutorialHistory.remove(i);
            }
        }
        tutorialHistory.add(0, t);
        while (tutorialHistory.size() > MAX_TUTORIAL_HISTORY) tutorialHistory.remove(tutorialHistory.size() - 1);
        return t;
    }

    /** Tutorials generated in this session, newest first (a copy, so callers cannot change the history). */
    public List<CookingTutorial> getTutorialHistory() { return new ArrayList<>(tutorialHistory); }

    private static final String[][] TIPS = {
            {"chicken", "Safety: chicken must be cooked all the way through - no pink inside (75°C)."},
            {"preheat", "Tip: the oven needs about 10 minutes to reach temperature."},
            {"bake", "Tip: check 2 minutes early - every oven is different."},
            {"fry", "Tip: heat the pan first - the oil should shimmer before the food goes in."},
            {"boil", "Tip: wait for a rolling boil and salt the water generously."},
            {"simmer", "Tip: simmer means small gentle bubbles - turn the heat down if it boils hard."},
            {"chop", "Tip: use the 'claw grip' - curl your fingertips under to keep them away from the knife."},
            {"dice", "Tip: use the 'claw grip' - curl your fingertips under to keep them away from the knife."},
            {"slice", "Tip: a sharp knife is safer than a blunt one - it slips less."},
            {"egg", "Tip: crack eggs into a separate bowl first so no shell ends up in the dish."},
            {"season", "Tip: add salt little by little and taste as you go."},
    };

    private static String tipFor(String step) {
        String s = step.toLowerCase();
        for (String[] tip : TIPS) if (s.contains(tip[0])) return tip[1];
        return null;
    }

    private static String challengeFor(Recipe r) {
        if (r.hasTag("spicy")) return "balance the heat with a fresh element - a squeeze of lemon or a spoon of yogurt.";
        if (r.getEquipment().contains("Oven")) return "aim for a golden, crisp top - finish under the grill for 2 minutes.";
        if (r.hasTag("no-cook")) return "focus on knife skills - cut everything to the same size for a professional look.";
        return "plate it like a restaurant - warm the plates, wipe the rims and garnish with something green.";
    }
}

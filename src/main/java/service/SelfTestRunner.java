package service;

import data.DataRepository;
import model.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Built-in test suite. Each test runs the REAL application classes and records
 * the expected and actual result, so the table can be copied into the report.
 * The tests use a temporary data folder, so the user's own pantry is never changed.
 */
public class SelfTestRunner {

    /** One executed test case. */
    public static class TestResult {
        private final String id, area, description, input, expected, actual;
        private final boolean passed;

        public TestResult(String id, String area, String description, String input, String expected, String actual, boolean passed) {
            this.id = id; this.area = area; this.description = description; this.input = input;
            this.expected = expected; this.actual = actual; this.passed = passed;
        }
        public String getId() { return id; }
        public String getArea() { return area; }
        public String getDescription() { return description; }
        public String getInput() { return input; }
        public String getExpected() { return expected; }
        public String getActual() { return actual; }
        public boolean isPassed() { return passed; }
    }

    /** A test body returns {actual, "true"/"false"}. */
    private interface TestBody { String[] run() throws Exception; }

    private final List<TestResult> results = new ArrayList<>();
    private AppState app;

    public List<TestResult> runAll() {
        results.clear();
        try {
            Path tmp = Files.createTempDirectory("smartpantry-test");
            app = new AppState(new DataRepository(tmp));
        } catch (Exception e) {
            results.add(new TestResult("TC00", "Setup", "Create test environment", "-", "OK", "ERROR: " + e, false));
            return results;
        }
        // A separate engine with the same catalog, so running the tests does not fill the user's "Recent tutorials".
        MealRecommendationEngine engine = new MealRecommendationEngine(app.getCatalog());
        IngredientRecognizer rec = app.getRecognizer();

        test("TC01", "Recognition", "Recognise the example sentence from the brief",
                "\"3 eggs, 2 tomatoes, and 500 g rice\"", "egg 3 pcs | tomato 2 pcs | rice 500 g", () -> {
                    String a = describe(rec.recognize("3 eggs, 2 tomatoes, and 500 g rice"));
                    return new String[]{a, String.valueOf(a.equals("egg 3 pcs | tomato 2 pcs | rice 500 g"))};
                });

        test("TC02", "Recognition", "Number words, decimals, attached units and synonyms",
                "\"two onions, 1.5kg chicken breast and a dozen eggs\"", "onion 2 pcs | chicken 1.5 kg | egg 12 pcs", () -> {
                    String a = describe(rec.recognize("two onions, 1.5kg chicken breast and a dozen eggs"));
                    return new String[]{a, String.valueOf(a.equals("onion 2 pcs | chicken 1.5 kg | egg 12 pcs"))};
                });

        test("TC03", "Recognition", "Typo is matched with lower confidence; unknown word flagged for correction",
                "\"300g brocoli, 2 dragonfruit\"", "broccoli FUZZY; dragonfruit NOT_RECOGNIZED", () -> {
                    List<RecognitionResult> r = rec.recognize("300g brocoli, 2 dragonfruit");
                    String a = r.get(0).getName() + " " + r.get(0).getStatus() + "; " + r.get(1).getName() + " " + r.get(1).getStatus();
                    return new String[]{a, String.valueOf(a.equals("broccoli FUZZY; dragonfruit NOT_RECOGNIZED"))};
                });

        test("TC04", "Inheritance / Polymorphism", "ArrayList<Ingredient> calls the overridden getStorageAdvice() of each subclass",
                "Vegetable, Fruit, Grain, Dairy, Protein in one ArrayList", "5 different categories and 5 different advice texts", () -> {
                    List<Ingredient> list = new ArrayList<>();
                    list.add(new Vegetable("spinach", 100, "g", Condition.FRESH, null));
                    list.add(new Fruit("banana", 2, "pcs", Condition.GOOD, null));
                    list.add(new Grain("rice", 500, "g", Condition.GOOD, null));
                    list.add(new Dairy("milk", 1, "l", Condition.GOOD, null, true));
                    list.add(new Protein("chicken", 300, "g", Condition.FRESH, null));
                    Set<String> cats = new java.util.HashSet<>();
                    Set<String> advice = new java.util.HashSet<>();
                    for (Ingredient i : list) { cats.add(i.getCategory()); advice.add(i.getStorageAdvice()); }
                    String a = cats.size() + " different categories and " + advice.size() + " different advice texts";
                    return new String[]{a, String.valueOf(cats.size() == 5 && advice.size() == 5)};
                });

        test("TC05", "Pantry CRUD", "Add, edit and delete a pantry item",
                "add 2 apples -> edit qty to 5 -> delete", "size +1, qty 5, size back to start", () -> {
                    PantryManager p = app.getPantry();
                    int start = p.size();
                    Ingredient apple = p.addIngredient("apple", 2, "pcs", "Fruit");
                    int afterAdd = p.size();
                    apple.setQuantity(5);
                    double q = p.get(p.indexOf(apple)).getQuantity();
                    p.removeIngredient(apple);
                    String a = "size +" + (afterAdd - start) + ", qty " + Ingredient.formatQuantity(q) + ", size " + (p.size() == start ? "back to start" : "WRONG");
                    return new String[]{a, String.valueOf(afterAdd == start + 1 && q == 5 && p.size() == start)};
                });

        test("TC06", "Validation", "Invalid quantity and empty name are rejected",
                "quantity = -3; name = \"\"", "IllegalArgumentException for both", () -> {
                    int errors = 0;
                    try { new Grain("rice", -3, "g", Condition.GOOD, null); } catch (IllegalArgumentException e) { errors++; }
                    try { new Grain("  ", 1, "g", Condition.GOOD, null); } catch (IllegalArgumentException e) { errors++; }
                    String a = errors == 2 ? "IllegalArgumentException for both" : errors + " of 2 rejected";
                    return new String[]{a, String.valueOf(errors == 2)};
                });

        test("TC07", "Recommendation", "Pantry with eggs, tomatoes and rice ranks an egg/tomato/rice dish first",
                "pantry: 6 eggs, 4 tomatoes, 1 kg rice, onion, soy sauce, oil", "Tomato Egg Fried Rice is #1 with 100% match", () -> {
                    List<Ingredient> pantry = new ArrayList<>();
                    pantry.add(new Protein("egg", 6, "pcs", Condition.FRESH, null));
                    pantry.add(new Vegetable("tomato", 4, "pcs", Condition.FRESH, null));
                    pantry.add(new Grain("basmati rice", 1, "kg", Condition.GOOD, null));
                    pantry.add(new Vegetable("onion", 2, "pcs", Condition.GOOD, null));
                    pantry.add(new Staple("soy sauce", 200, "ml", Condition.GOOD, null));
                    pantry.add(new Staple("oil", 500, "ml", Condition.GOOD, null));
                    UserPreferences prefs = new UserPreferences();
                    List<MealRecommendation> list = engine.recommend(pantry, app.getRecipes(), prefs);
                    MealRecommendation top = list.get(0);
                    String a = top.getRecipe().getName() + " is #1 with " + top.getMatchPercent() + "% match";
                    return new String[]{a, String.valueOf(top.getRecipe().getName().equals("Tomato Egg Fried Rice") && top.getMatchPercent() == 100)};
                });

        test("TC08", "Recommendation rules", "Vegetarian + nut allergy remove meat/fish and peanut recipes",
                "diet = vegetarian, allergy = nuts", "no recipe with chicken/beef/salmon/shrimp/tuna/peanut", () -> {
                    UserPreferences prefs = new UserPreferences();
                    prefs.addDietaryRestriction("vegetarian");
                    prefs.addAllergy("nuts");
                    for (String e : UserPreferences.EQUIPMENT) prefs.addEquipment(e);
                    prefs.setSkillLevel(SkillLevel.ADVANCED);
                    List<MealRecommendation> list = engine.recommend(new ArrayList<>(), app.getRecipes(), prefs);
                    String bad = "";
                    for (MealRecommendation m : list) {
                        for (String meat : new String[]{"chicken", "beef", "salmon", "shrimp", "tuna", "peanut butter"}) {
                            if (m.getRecipe().containsIngredient(meat)) bad += m.getRecipe().getName() + " ";
                        }
                    }
                    String a = bad.isEmpty() ? "no recipe with chicken/beef/salmon/shrimp/tuna/peanut (" + list.size() + " allowed)" : "found: " + bad;
                    return new String[]{a, String.valueOf(bad.isEmpty() && !list.isEmpty())};
                });

        test("TC09", "Method overloading", "generateCookingTutorial(recipe) / (recipe, servings) / (recipe, servings, skill)",
                "Shakshuka (2 servings, 4 eggs): default / 4 servings / 4 servings + ADVANCED", "eggs 4 -> 8 -> 8; ADVANCED version ends with a Chef's challenge", () -> {
                    Recipe r = app.getRecipeFinder().findByName("Shakshuka");
                    CookingTutorial t1 = engine.generateCookingTutorial(r);
                    CookingTutorial t2 = engine.generateCookingTutorial(r, 4);
                    CookingTutorial t3 = engine.generateCookingTutorial(r, 4, SkillLevel.ADVANCED);
                    double e1 = eggs(t1), e2 = eggs(t2), e3 = eggs(t3);
                    boolean challenge = t3.getSteps().get(t3.getTotalSteps() - 1).startsWith("Chef's challenge");
                    String a = "eggs " + Ingredient.formatQuantity(e1) + " -> " + Ingredient.formatQuantity(e2) + " -> " + Ingredient.formatQuantity(e3)
                            + "; ADVANCED version " + (challenge ? "ends with a Chef's challenge" : "has no challenge");
                    return new String[]{a, String.valueOf(e1 == 4 && e2 == 8 && e3 == 8 && challenge)};
                });

        test("TC10", "Tutorial navigation", "Next/Previous stop at the first and last step",
                "Previous on step 1; Next past the last step", "Previous=false at start; stops at last step", () -> {
                    CookingTutorial t = engine.generateCookingTutorial(app.getRecipes().get(0));
                    boolean prevAtStart = t.previousStep();
                    int moves = 0;
                    while (t.nextStep()) moves++;
                    boolean nextAtEnd = t.nextStep();
                    String a = "Previous=" + prevAtStart + " at start; " + (t.getCurrentStepNumber() == t.getTotalSteps() && !nextAtEnd ? "stops at last step (" + t.getTotalSteps() + ")" : "did not stop");
                    return new String[]{a, String.valueOf(!prevAtStart && !nextAtEnd && moves == t.getTotalSteps() - 1)};
                });

        test("TC11", "Shopping list", "Compatible quantities are combined (unit conversion)",
                "add 200 g flour, then 0.5 kg flour", "one item: 700 g flour", () -> {
                    ShoppingListManager s = new ShoppingListManager(app.getCatalog());
                    s.addItem("flour", 200, "g");
                    s.addItem("flour", 0.5, "kg");
                    String a = s.size() + " item(s): " + s.get(0).getDisplayQuantity() + " " + s.get(0).getName();
                    return new String[]{a, String.valueOf(s.size() == 1 && Math.abs(s.get(0).getQuantity() - 700) < 0.001)};
                });

        test("TC12", "Shopping list", "Only the missing amount is added; items can be marked purchased",
                "recipe needs 3 eggs, pantry has 1 egg; then mark purchased", "egg 2 pcs added; remaining 0 after purchase", () -> {
                    ShoppingListManager s = new ShoppingListManager(app.getCatalog());
                    List<Ingredient> pantry = new ArrayList<>();
                    pantry.add(new Protein("eggs", 1, "pcs", Condition.FRESH, null));
                    Recipe omelette = app.getRecipeFinder().findByName("Classic Cheese Omelette");
                    s.addMissingIngredients(omelette, 1, pantry, engine);
                    ShoppingListItem egg = null;
                    for (ShoppingListItem i : s.getItems()) if (i.getName().equals("egg")) egg = i;
                    for (int i = 0; i < s.size(); i++) s.setPurchased(i, true);
                    String a = (egg == null ? "egg not added" : "egg " + egg.getDisplayQuantity() + " added") + "; remaining " + s.getRemainingCount() + " after purchase";
                    return new String[]{a, String.valueOf(egg != null && egg.getQuantity() == 2 && s.getRemainingCount() == 0)};
                });

        test("TC13", "Substitutions", "Substitutes respect the recipe and flag the user's allergies",
                "replace milk in Banana Oat Pancakes; user allergic to nuts", "Almond milk listed LAST with nut warning", () -> {
                    UserPreferences prefs = new UserPreferences();
                    prefs.addAllergy("nuts");
                    Recipe pancakes = app.getRecipeFinder().findByName("Banana Oat Pancakes");
                    List<SubstitutionSuggestion> list = app.getSubstitutions().findSubstitutes("milk", pancakes, prefs);
                    SubstitutionSuggestion last = list.get(list.size() - 1);
                    String a = last.getSubstitute() + " listed LAST (" + last.getAllergyWarning() + ", conflict=" + last.conflictsWith(prefs) + ")";
                    return new String[]{a, String.valueOf(last.getSubstitute().equals("Almond milk") && last.conflictsWith(prefs))};
                });

        test("TC14", "Data persistence", "Pantry is saved to CSV and reloaded with the same subclasses",
                "save pantry -> new DataRepository -> load", "same item count and same categories", () -> {
                    app.savePantry();
                    List<Ingredient> reloaded = new DataRepository(app.getRepository().getDataDir()).loadPantry();
                    List<Ingredient> original = app.getPantry().getAll();
                    boolean same = reloaded.size() == original.size();
                    for (int i = 0; same && i < original.size(); i++) {
                        same = reloaded.get(i).getClass() == original.get(i).getClass()
                                && reloaded.get(i).getName().equals(original.get(i).getName());
                    }
                    String a = reloaded.size() + " of " + original.size() + " items reloaded, " + (same ? "same categories" : "MISMATCH");
                    return new String[]{a, String.valueOf(same)};
                });

        test("TC15", "Recipe finder", "At least 12 recipes load; keyword + filter search works",
                "search \"pasta\" with max 30 min", ">= 12 recipes; only pasta recipes <= 30 min", () -> {
                    List<Recipe> found = app.getRecipeFinder().search("pasta", null, null, null, 30);
                    boolean ok = app.getRecipes().size() >= 12 && !found.isEmpty();
                    for (Recipe r : found) ok &= r.getPrepMinutes() <= 30 && r.containsIngredient("pasta");
                    String a = app.getRecipes().size() + " recipes; found " + found.size() + ": " + names(found);
                    return new String[]{a, String.valueOf(ok)};
                });

        test("TC16", "Food-waste rule", "A recipe using an ingredient that expires soon gets a bonus and a reason",
                "spinach expires in 1 day", "Spinach recipe explains \"before it goes off\"", () -> {
                    List<Ingredient> pantry = new ArrayList<>();
                    pantry.add(new Vegetable("spinach", 200, "g", Condition.GOOD, LocalDate.now().plusDays(1)));
                    UserPreferences prefs = new UserPreferences();
                    prefs.addEquipment("Oven");
                    prefs.setSkillLevel(SkillLevel.INTERMEDIATE);
                    List<MealRecommendation> list = engine.recommend(pantry, app.getRecipes(), prefs);
                    String found = "none";
                    for (MealRecommendation m : list) {
                        for (String reason : m.getReasons()) {
                            if (reason.contains("spinach") && reason.contains("before it goes off")) { found = m.getRecipe().getName(); break; }
                        }
                        if (!found.equals("none")) break;
                    }
                    return new String[]{found + " explains \"before it goes off\"", String.valueOf(!found.equals("none"))};
                });

        test("TC17", "Tutorial collection", "Generated tutorials are stored in an ArrayList (newest first, no duplicates)",
                "Shakshuka, Shakshuka x4, Red Lentil Soup, then Shakshuka again", "3 tutorials: Shakshuka, Red Lentil Soup, Shakshuka (4)", () -> {
                    MealRecommendationEngine e = new MealRecommendationEngine(app.getCatalog());
                    Recipe shakshuka = app.getRecipeFinder().findByName("Shakshuka");
                    Recipe soup = app.getRecipeFinder().findByName("Red Lentil Soup");
                    e.generateCookingTutorial(shakshuka);
                    e.generateCookingTutorial(shakshuka, 4);
                    e.generateCookingTutorial(soup);
                    e.generateCookingTutorial(shakshuka);          // same as the first one -> moves to the front
                    List<CookingTutorial> history = e.getTutorialHistory();
                    StringBuilder a = new StringBuilder(history.size() + " tutorials:");
                    for (CookingTutorial t : history) {
                        a.append(' ').append(t.getRecipe().getName());
                        if (t.getServings() != t.getRecipe().getServings()) a.append(" (").append(t.getServings()).append(')');
                        a.append(',');
                    }
                    boolean ok = history.size() == 3 && history.get(0).getRecipe() == shakshuka && history.get(0).getServings() == 2
                            && history.get(1).getRecipe() == soup && history.get(2).getServings() == 4;
                    return new String[]{a.substring(0, a.length() - 1), String.valueOf(ok)};
                });

        return results;
    }

    private void test(String id, String area, String description, String input, String expected, TestBody body) {
        String actual;
        boolean passed;
        try {
            String[] out = body.run();
            actual = out[0];
            passed = Boolean.parseBoolean(out[1]);
        } catch (Exception e) {
            actual = "ERROR: " + e;
            passed = false;
        }
        results.add(new TestResult(id, area, description, input, expected, actual, passed));
    }

    private static String describe(List<RecognitionResult> list) {
        List<String> parts = new ArrayList<>();
        for (RecognitionResult r : list) parts.add(r.getName() + " " + UnitConverter.pretty(r.getQuantity(), r.getUnit()));
        return String.join(" | ", parts);
    }

    private static double eggs(CookingTutorial t) {
        for (RecipeIngredient ri : t.getScaledIngredients()) if (ri.getName().equals("egg")) return ri.getQuantity();
        return -1;
    }

    private static String names(List<Recipe> list) {
        List<String> n = new ArrayList<>();
        for (Recipe r : list) n.add(r.getName());
        return String.join(", ", n);
    }

    /** Console entry point: runs the tests without the GUI. */
    public static void main(String[] args) {
        int passed = 0;
        List<TestResult> list = new SelfTestRunner().runAll();
        for (TestResult r : list) {
            System.out.printf("%s [%s] %s%n   expected: %s%n   actual  : %s%n", r.getId(), r.isPassed() ? "PASS" : "FAIL",
                    r.getDescription(), r.getExpected(), r.getActual());
            if (r.isPassed()) passed++;
        }
        System.out.println(passed + "/" + list.size() + " tests passed");
    }
}

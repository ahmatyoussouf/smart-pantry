package ui;

import model.Recipe;
import service.AppState;

import javax.swing.JFrame;

/**
 * Opens the feature windows (JFrame Forms). Each window is created once and re-used,
 * so clicking a menu button twice does not open two copies.
 */
public final class WindowManager {

    private static AppState app;
    private static MainMenuFrame mainMenu;
    private static PantryFrame pantry;
    private static SmartAddFrame smartAdd;
    private static RecommendationsFrame recommendations;
    private static RecipeFinderFrame recipeFinder;
    private static TutorialFrame tutorial;
    private static ShoppingListFrame shoppingList;
    private static SubstitutionsFrame substitutions;
    private static PreferencesFrame preferences;
    private static SelfTestsFrame selfTests;

    private WindowManager() { }

    public static void start(AppState state) {
        app = state;
        mainMenu = new MainMenuFrame(app);
        mainMenu.setVisible(true);
    }

    private static void show(JFrame f) {
        f.setVisible(true);
        f.setState(JFrame.NORMAL);
        f.toFront();
    }

    public static void showPantry() {
        if (pantry == null) pantry = new PantryFrame(app);
        show(pantry);
    }

    public static void showSmartAdd(String text) {
        if (smartAdd == null) smartAdd = new SmartAddFrame(app);
        if (text != null && !text.trim().isEmpty()) smartAdd.recognizeText(text);
        show(smartAdd);
    }

    public static void showRecommendations() {
        if (recommendations == null) recommendations = new RecommendationsFrame(app);
        show(recommendations);
    }

    public static void showRecipeFinder() {
        if (recipeFinder == null) recipeFinder = new RecipeFinderFrame(app);
        show(recipeFinder);
    }

    public static void showTutorial(Recipe recipe) {
        if (tutorial == null) tutorial = new TutorialFrame(app);
        if (recipe != null) tutorial.selectRecipe(recipe);
        show(tutorial);
    }

    public static void showShoppingList() {
        if (shoppingList == null) shoppingList = new ShoppingListFrame(app);
        show(shoppingList);
    }

    public static void showSubstitutions(String ingredient, Recipe recipe) {
        if (substitutions == null) substitutions = new SubstitutionsFrame(app);
        if (ingredient != null) substitutions.preset(ingredient, recipe);
        show(substitutions);
    }

    public static void showPreferences() {
        if (preferences == null) preferences = new PreferencesFrame(app);
        show(preferences);
    }

    public static void showSelfTests() {
        if (selfTests == null) selfTests = new SelfTestsFrame(app);
        show(selfTests);
    }
}

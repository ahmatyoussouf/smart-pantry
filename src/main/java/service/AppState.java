package service;

import data.DataRepository;
import model.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Holds every service and the loaded data in one place, so all GUI screens share the same objects.
 * Every change is saved straight away through the DataRepository (save and reload records).
 */
public class AppState {

    private final DataRepository repository;
    private final IngredientCatalog catalog;
    private final List<Recipe> recipes;
    private final PantryManager pantry;
    private final ShoppingListManager shoppingList;
    private final SubstitutionService substitutions;
    private final MealRecommendationEngine engine;
    private final IngredientRecognizer recognizer;
    private final ImageRecognitionSimulator imageRecognizer;
    private final RecipeFinder recipeFinder;
    private UserPreferences preferences;
    private final List<Runnable> listeners = new ArrayList<>();

    public AppState(DataRepository repository) {
        this.repository = repository;
        this.catalog = new IngredientCatalog(repository.loadCatalog());
        this.recipes = repository.loadRecipes();
        this.pantry = new PantryManager(repository.loadPantry());
        this.shoppingList = new ShoppingListManager(catalog, repository.loadShoppingList());
        this.substitutions = new SubstitutionService(repository.loadSubstitutions(), catalog);
        this.preferences = repository.loadPreferences();
        this.engine = new MealRecommendationEngine(catalog);
        this.recognizer = new IngredientRecognizer(catalog);
        this.imageRecognizer = new ImageRecognitionSimulator(catalog);
        this.recipeFinder = new RecipeFinder(recipes);
    }

    // ---- saving + change notification (screens refresh when data changes)
    public void savePantry() { repository.savePantry(pantry.getAll()); fireChanged(); }
    public void saveShoppingList() { repository.saveShoppingList(shoppingList.getItems()); fireChanged(); }
    public void savePreferences(UserPreferences p) { this.preferences = p; repository.savePreferences(p); fireChanged(); }

    public void addChangeListener(Runnable r) { listeners.add(r); }
    private void fireChanged() { for (Runnable r : listeners) r.run(); }

    /** Moves purchased shopping items into the pantry with an estimated use-by date. Returns how many. */
    public int movePurchasedToPantry() {
        List<ShoppingListItem> bought = shoppingList.removePurchased();
        for (ShoppingListItem s : bought) {
            CatalogEntry e = catalog.lookup(s.getName());
            int days = e == null ? 7 : e.getShelfLifeDays();
            pantry.addIngredient(IngredientFactory.create(s.getCategory(), s.getName(), s.getQuantity(), s.getUnit(),
                    Condition.FRESH, LocalDate.now().plusDays(days)));
        }
        repository.savePantry(pantry.getAll());
        repository.saveShoppingList(shoppingList.getItems());
        fireChanged();
        return bought.size();
    }

    /** "I cooked it": removes the tutorial's (scaled) ingredients from the pantry. Returns how many were used. */
    public int cook(CookingTutorial tutorial) {
        int used = 0;
        for (RecipeIngredient ri : tutorial.getScaledIngredients()) {
            double notTaken = pantry.useIngredient(ri.getName(), ri.getQuantity(), ri.getUnit(), catalog);
            if (notTaken < ri.getQuantity()) used++;
        }
        savePantry();
        return used;
    }

    /** Current recommendations for the pantry + preferences. */
    public List<MealRecommendation> recommend(String query) {
        return engine.recommend(pantry.getAll(), recipes, preferences, query);
    }

    public DataRepository getRepository() { return repository; }
    public IngredientCatalog getCatalog() { return catalog; }
    public List<Recipe> getRecipes() { return recipes; }
    public PantryManager getPantry() { return pantry; }
    public ShoppingListManager getShoppingList() { return shoppingList; }
    public SubstitutionService getSubstitutions() { return substitutions; }
    public MealRecommendationEngine getEngine() { return engine; }
    public IngredientRecognizer getRecognizer() { return recognizer; }
    public ImageRecognitionSimulator getImageRecognizer() { return imageRecognizer; }
    public RecipeFinder getRecipeFinder() { return recipeFinder; }
    public UserPreferences getPreferences() { return preferences; }
}

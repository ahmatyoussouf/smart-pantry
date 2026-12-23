package data;

import model.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DataRepository - the ONLY class that reads and writes files (data layer).
 *
 * All data is stored locally as CSV files inside the "data" folder (no network calls):
 *   recipes.csv, catalog.csv, substitutions.csv  -> reference data (shipped with the app)
 *   pantry.csv, shopping_list.csv, preferences.csv -> user data (saved and reloaded)
 * If a reference file is missing it is copied from the copy bundled inside the program.
 */
public class DataRepository {

    public static final String RECIPES = "recipes.csv";
    public static final String CATALOG = "catalog.csv";
    public static final String SUBSTITUTIONS = "substitutions.csv";
    public static final String PANTRY = "pantry.csv";
    public static final String SHOPPING = "shopping_list.csv";
    public static final String PREFERENCES = "preferences.csv";

    private final Path dataDir;
    private final List<String> warnings = new ArrayList<>();   // rows that could not be loaded

    /** Uses the "data" folder in the current working directory (the project folder in NetBeans). */
    public DataRepository() {
        this(Paths.get("data"));
    }

    /** Overloaded constructor: any folder (used by the self-tests with a temporary folder). */
    public DataRepository(Path dataDir) {
        this.dataDir = dataDir;
        ensureReferenceFiles();
    }

    private void ensureReferenceFiles() {
        try {
            Files.createDirectories(dataDir);
            for (String name : new String[]{RECIPES, CATALOG, SUBSTITUTIONS}) {
                Path target = dataDir.resolve(name);
                if (!Files.exists(target)) {
                    try (InputStream in = DataRepository.class.getResourceAsStream("/data/" + name)) {
                        if (in != null) Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
        } catch (IOException e) {
            warnings.add("Could not prepare data folder: " + e.getMessage());
        }
    }

    // ================================================================== reading helpers
    /** Reads all data rows of a CSV file (header skipped, blank lines ignored). */
    private List<List<String>> readRows(String fileName) {
        List<List<String>> rows = new ArrayList<>();
        Path file = dataDir.resolve(fileName);
        if (!Files.exists(file)) return rows;
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (int i = 1; i < lines.size(); i++) {           // i = 1 -> skip header
                if (!lines.get(i).trim().isEmpty()) rows.add(CsvUtil.parseLine(lines.get(i)));
            }
        } catch (IOException e) {
            warnings.add("Could not read " + fileName + ": " + e.getMessage());
        }
        return rows;
    }

    private void writeLines(String fileName, List<String> lines) {
        try {
            Files.createDirectories(dataDir);
            Files.write(dataDir.resolve(fileName), lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Could not save " + fileName + ": " + e.getMessage(), e);
        }
    }

    private static String get(List<String> row, int i) {
        return i < row.size() ? row.get(i).trim() : "";
    }

    // ================================================================== recipes
    /** recipes.csv: id,name,cuisine,servings,prepMinutes,difficulty,tags,equipment,ingredients,steps,description */
    public List<Recipe> loadRecipes() {
        List<Recipe> recipes = new ArrayList<>();
        for (List<String> r : readRows(RECIPES)) {
            try {
                List<RecipeIngredient> ingredients = new ArrayList<>();
                for (String part : CsvUtil.splitList(get(r, 8))) ingredients.add(RecipeIngredient.parse(part));
                recipes.add(new Recipe(get(r, 0), get(r, 1), get(r, 2), get(r, 10),
                        Integer.parseInt(get(r, 3)), Integer.parseInt(get(r, 4)),
                        SkillLevel.fromString(get(r, 5)), CsvUtil.splitList(get(r, 6)),
                        CsvUtil.splitList(get(r, 7)), ingredients, CsvUtil.splitList(get(r, 9))));
            } catch (RuntimeException e) {
                warnings.add("Skipped recipe row " + r + ": " + e.getMessage());
            }
        }
        return recipes;
    }

    // ================================================================== catalog
    /** catalog.csv: name,category,defaultUnit,typicalQty,shelfLifeDays,synonyms */
    public List<CatalogEntry> loadCatalog() {
        List<CatalogEntry> list = new ArrayList<>();
        for (List<String> r : readRows(CATALOG)) {
            try {
                list.add(new CatalogEntry(get(r, 0), get(r, 1), get(r, 2), Double.parseDouble(get(r, 3)),
                        Integer.parseInt(get(r, 4)), CsvUtil.splitList(get(r, 5))));
            } catch (RuntimeException e) {
                warnings.add("Skipped catalog row " + r + ": " + e.getMessage());
            }
        }
        return list;
    }

    // ================================================================== substitutions
    /** substitutions.csv: original,substitute,ratio,suitableFor,advantages,limitations,allergens */
    public List<SubstitutionSuggestion> loadSubstitutions() {
        List<SubstitutionSuggestion> list = new ArrayList<>();
        for (List<String> r : readRows(SUBSTITUTIONS)) {
            try {
                list.add(new SubstitutionSuggestion(get(r, 0), get(r, 1), get(r, 2), CsvUtil.splitList(get(r, 3)),
                        get(r, 4), get(r, 5), CsvUtil.splitList(get(r, 6))));
            } catch (RuntimeException e) {
                warnings.add("Skipped substitution row " + r + ": " + e.getMessage());
            }
        }
        return list;
    }

    // ================================================================== pantry
    /** pantry.csv: category,name,quantity,unit,condition,useBy,extra. Creates sample data on first run. */
    public List<Ingredient> loadPantry() {
        if (!Files.exists(dataDir.resolve(PANTRY))) {
            List<Ingredient> sample = createSamplePantry();
            savePantry(sample);
            return sample;
        }
        List<Ingredient> list = new ArrayList<>();
        for (List<String> r : readRows(PANTRY)) {
            try {
                String date = get(r, 5);
                Ingredient ing = IngredientFactory.create(get(r, 0), get(r, 1), Double.parseDouble(get(r, 2)),
                        get(r, 3), Condition.fromString(get(r, 4)), date.isEmpty() ? null : LocalDate.parse(date));
                ing.setExtraValue(get(r, 6));    // polymorphic call - each subclass restores its own field
                list.add(ing);
            } catch (RuntimeException e) {
                warnings.add("Skipped pantry row " + r + ": " + e.getMessage());
            }
        }
        return list;
    }

    public void savePantry(List<Ingredient> items) {
        List<String> lines = new ArrayList<>();
        lines.add("category,name,quantity,unit,condition,useBy,extra");
        for (Ingredient i : items) {
            lines.add(CsvUtil.toLine(i.getCategory(), i.getName(), Ingredient.formatQuantity(i.getQuantity()),
                    i.getUnit(), i.getCondition().name(),
                    i.getUseByDate() == null ? "" : i.getUseByDate().toString(), i.getExtraValue()));
        }
        writeLines(PANTRY, lines);
    }

    /** Sample pantry for the first run. Dates are relative to today so the demo always has items "expiring soon". */
    public static List<Ingredient> createSamplePantry() {
        LocalDate t = LocalDate.now();
        List<Ingredient> list = new ArrayList<>();
        list.add(new Protein("egg", 6, "pcs", Condition.FRESH, t.plusDays(12)));
        list.add(new Vegetable("tomato", 4, "pcs", Condition.GOOD, t.plusDays(3)));
        list.add(new Grain("rice", 1000, "g", Condition.GOOD, t.plusDays(300)));
        list.add(new Vegetable("onion", 3, "pcs", Condition.GOOD, t.plusDays(20)));
        list.add(new Vegetable("garlic", 8, "clove", Condition.GOOD, t.plusDays(40)));
        list.add(new Vegetable("spinach", 150, "g", Condition.USE_SOON, t.plusDays(2)));
        list.add(new Dairy("milk", 500, "ml", Condition.GOOD, t.plusDays(4), true));
        list.add(new Dairy("cheese", 200, "g", Condition.GOOD, t.plusDays(15)));
        list.add(new Protein("chicken", 400, "g", Condition.FRESH, t.plusDays(1)));
        list.add(new Fruit("banana", 3, "pcs", Condition.USE_SOON, t.plusDays(2)));
        list.add(new Grain("pasta", 500, "g", Condition.GOOD, t.plusDays(200)));
        list.add(new Protein("lentils", 500, "g", Condition.GOOD, t.plusDays(250)));
        list.add(new Vegetable("carrot", 3, "pcs", Condition.FRESH, t.plusDays(14)));
        list.add(new Staple("oil", 500, "ml", Condition.GOOD, null));
        list.add(new Staple("salt", 500, "g", Condition.GOOD, null));
        list.add(new Staple("cumin", 50, "g", Condition.GOOD, null));
        return list;
    }

    // ================================================================== shopping list
    /** shopping_list.csv: name,quantity,unit,category,purchased,note */
    public List<ShoppingListItem> loadShoppingList() {
        List<ShoppingListItem> list = new ArrayList<>();
        for (List<String> r : readRows(SHOPPING)) {
            try {
                ShoppingListItem item = new ShoppingListItem(get(r, 0), Double.parseDouble(get(r, 1)),
                        get(r, 2), get(r, 3), get(r, 5));
                item.setPurchased(Boolean.parseBoolean(get(r, 4)));
                list.add(item);
            } catch (RuntimeException e) {
                warnings.add("Skipped shopping row " + r + ": " + e.getMessage());
            }
        }
        return list;
    }

    public void saveShoppingList(List<ShoppingListItem> items) {
        List<String> lines = new ArrayList<>();
        lines.add("name,quantity,unit,category,purchased,note");
        for (ShoppingListItem s : items) {
            lines.add(CsvUtil.toLine(s.getName(), Ingredient.formatQuantity(s.getQuantity()), s.getUnit(),
                    s.getCategory(), String.valueOf(s.isPurchased()), s.getNote()));
        }
        writeLines(SHOPPING, lines);
    }

    // ================================================================== preferences
    /** preferences.csv: key,value  (lists are stored as a|b|c) */
    public UserPreferences loadPreferences() {
        UserPreferences p = new UserPreferences();
        List<List<String>> rows = readRows(PREFERENCES);
        if (rows.isEmpty()) return p;
        p.clearEquipment();
        for (List<String> r : rows) {
            String key = get(r, 0);
            String value = get(r, 1);
            try {
                switch (key) {
                    case "diets":     for (String d : CsvUtil.splitList(value)) p.addDietaryRestriction(d); break;
                    case "allergies": for (String a : CsvUtil.splitList(value)) p.addAllergy(a); break;
                    case "equipment": for (String e : CsvUtil.splitList(value)) p.addEquipment(e); break;
                    case "skill":     p.setSkillLevel(SkillLevel.fromString(value)); break;
                    case "maxPrepMinutes": p.setMaxPrepMinutes(Integer.parseInt(value)); break;
                    case "servings":  p.setServings(Integer.parseInt(value)); break;
                    default: break;
                }
            } catch (RuntimeException e) {
                warnings.add("Bad preference " + key + "=" + value);
            }
        }
        return p;
    }

    public void savePreferences(UserPreferences p) {
        List<String> lines = new ArrayList<>();
        lines.add("key,value");
        lines.add(CsvUtil.toLine("diets", String.join("|", p.getDietaryRestrictions())));
        lines.add(CsvUtil.toLine("allergies", String.join("|", p.getAllergies())));
        lines.add(CsvUtil.toLine("equipment", String.join("|", p.getEquipment())));
        lines.add(CsvUtil.toLine("skill", p.getSkillLevel().name()));
        lines.add(CsvUtil.toLine("maxPrepMinutes", String.valueOf(p.getMaxPrepMinutes())));
        lines.add(CsvUtil.toLine("servings", String.valueOf(p.getServings())));
        writeLines(PREFERENCES, lines);
    }

    public List<String> getWarnings() { return new ArrayList<>(warnings); }
    public Path getDataDir() { return dataDir; }
}

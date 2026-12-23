package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** One entry of the local ingredient catalog (data/catalog.csv) used for text recognition. */
public class CatalogEntry {

    private final String name;            // canonical name, e.g. "tomato"
    private final String category;        // Vegetable, Fruit, ...
    private final String defaultUnit;     // pcs, g, ml ...
    private final double typicalQuantity; // used when the user gives no quantity
    private final int shelfLifeDays;      // used to estimate a use-by date
    private final List<String> synonyms;  // other words for the same ingredient

    public CatalogEntry(String name, String category, String defaultUnit, double typicalQuantity,
                        int shelfLifeDays, List<String> synonyms) {
        this.name = name.toLowerCase().trim();
        this.category = category;
        this.defaultUnit = defaultUnit;
        this.typicalQuantity = typicalQuantity;
        this.shelfLifeDays = shelfLifeDays;
        this.synonyms = new ArrayList<>(synonyms);
    }

    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getDefaultUnit() { return defaultUnit; }
    public double getTypicalQuantity() { return typicalQuantity; }
    public int getShelfLifeDays() { return shelfLifeDays; }
    public List<String> getSynonyms() { return Collections.unmodifiableList(synonyms); }

    /** Canonical name plus all synonyms (lower case). */
    public List<String> getAllNames() {
        List<String> all = new ArrayList<>();
        all.add(name);
        for (String s : synonyms) all.add(s.toLowerCase().trim());
        return all;
    }

    @Override
    public String toString() { return name; }
}

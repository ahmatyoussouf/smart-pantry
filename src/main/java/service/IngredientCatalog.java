package service;

import model.CatalogEntry;
import model.NameUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The local ingredient "knowledge base" (loaded from data/catalog.csv).
 * Used to recognise ingredient words in text and to map synonyms to one canonical name.
 */
public class IngredientCatalog {

    private final List<CatalogEntry> entries;

    /** Result of a catalog lookup. */
    public static class Match {
        private final CatalogEntry entry;
        private final boolean fuzzy;
        private final String matchedWord;

        public Match(CatalogEntry entry, boolean fuzzy, String matchedWord) {
            this.entry = entry;
            this.fuzzy = fuzzy;
            this.matchedWord = matchedWord;
        }
        public CatalogEntry getEntry() { return entry; }
        public boolean isFuzzy() { return fuzzy; }
        public String getMatchedWord() { return matchedWord; }
    }

    public IngredientCatalog(List<CatalogEntry> entries) {
        this.entries = new ArrayList<>(entries);
    }

    public List<CatalogEntry> getEntries() { return Collections.unmodifiableList(entries); }

    /** Finds the entry whose canonical name or synonym equals the given name (null if none). */
    public CatalogEntry lookup(String name) {
        String n = NameUtil.normalize(name);
        if (n.isEmpty()) return null;
        for (CatalogEntry e : entries) {
            for (String alias : e.getAllNames()) {
                if (NameUtil.normalize(alias).equals(n)) return e;
            }
        }
        return null;
    }

    /**
     * Maps any name to its canonical catalog name: "Basmati Rice" -> "rice", "red lentils" -> "lentils",
     * "organic carrots" -> "carrot" (last-word fallback). Unknown names are just normalised.
     */
    public String canonicalName(String name) {
        CatalogEntry e = lookup(name);
        if (e != null) return e.getName();
        String n = NameUtil.normalize(name);
        String[] words = n.split(" ");
        if (words.length > 1) {
            String lastTwo = words[words.length - 2] + " " + words[words.length - 1];
            e = lookup(lastTwo);
            if (e == null) e = lookup(words[words.length - 1]);
            if (e != null) return e.getName();
        }
        return n;
    }

    /** True if the two names mean the same ingredient (synonym-aware). */
    public boolean sameIngredient(String a, String b) {
        return canonicalName(a).equals(canonicalName(b));
    }

    /** Category of an ingredient name, or "Staple" if unknown. */
    public String categoryOf(String name) {
        CatalogEntry e = lookup(canonicalName(name));
        return e == null ? "Staple" : e.getCategory();
    }

    /**
     * Searches a piece of text for a known ingredient.
     * 1) exact keyword match - the LONGEST matching name wins ("tomato sauce" beats "tomato");
     * 2) otherwise a fuzzy match (edit distance) to tolerate typos like "tomatos" or "brocoli".
     */
    public Match findInText(String text) {
        String t = " " + text.toLowerCase().replaceAll("[^a-z ]", " ").replaceAll("\\s+", " ").trim() + " ";
        String tNorm = " " + NameUtil.normalize(text) + " ";

        // ---- 1. exact keyword match (longest name first)
        CatalogEntry best = null;
        String bestName = "";
        for (CatalogEntry e : entries) {
            for (String alias : e.getAllNames()) {
                String a = alias.toLowerCase();
                boolean found = t.contains(" " + a + " ") || tNorm.contains(" " + NameUtil.normalize(a) + " ");
                if (found && a.length() > bestName.length()) {
                    best = e;
                    bestName = a;
                }
            }
        }
        if (best != null) return new Match(best, false, bestName);

        // ---- 2. fuzzy match on individual words
        int bestDistance = Integer.MAX_VALUE;
        for (String word : t.trim().split(" ")) {
            if (word.length() < 4) continue;
            for (CatalogEntry e : entries) {
                for (String alias : e.getAllNames()) {
                    if (alias.contains(" ")) continue;
                    int d = levenshtein(word, alias);
                    int allowed = alias.length() >= 7 ? 2 : 1;
                    if (d <= allowed && d < bestDistance) {
                        bestDistance = d;
                        best = e;
                        bestName = word;
                    }
                }
            }
        }
        return best == null ? null : new Match(best, true, bestName);
    }

    /** Classic Levenshtein edit distance (number of single-letter edits between two words). */
    public static int levenshtein(String a, String b) {
        int[][] dp = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) dp[i][0] = i;
        for (int j = 0; j <= b.length(); j++) dp[0][j] = j;
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                dp[i][j] = Math.min(Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost);
            }
        }
        return dp[a.length()][b.length()];
    }

    /** True if the whole word appears in the text. */
    static boolean containsWord(String text, String word) {
        return Pattern.compile("\\b" + Pattern.quote(word) + "\\b").matcher(text).find();
    }
}

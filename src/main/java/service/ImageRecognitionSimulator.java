package service;

import model.CatalogEntry;
import model.RecognitionResult;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * OPTIONAL FEATURE - Simulated image recognition (no real machine learning, no network).
 *
 * It "looks" at a photo in two simple ways:
 *   1. The file name  - "tomatoes_and_eggs.jpg" is matched against the ingredient catalog.
 *   2. The dominant colour of the picture - e.g. mostly red -> probably tomato.
 * Results always come back with a confidence score so the user can correct them.
 */
public class ImageRecognitionSimulator {

    private final IngredientCatalog catalog;

    public ImageRecognitionSimulator(IngredientCatalog catalog) {
        this.catalog = catalog;
    }

    public List<RecognitionResult> analyze(File imageFile) throws IOException {
        List<RecognitionResult> results = new ArrayList<>();

        // ---- 1. file-name keywords
        String baseName = imageFile.getName().replaceAll("\\.[A-Za-z0-9]+$", "");
        for (String word : baseName.toLowerCase().split("[^a-z]+")) {
            if (word.length() < 3) continue;
            IngredientCatalog.Match m = catalog.findInText(word);
            if (m != null && !alreadyFound(results, m.getEntry().getName())) {
                CatalogEntry e = m.getEntry();
                results.add(new RecognitionResult("image label: " + word, e.getName(), e.getTypicalQuantity(),
                        e.getDefaultUnit(), e.getCategory(), m.isFuzzy() ? 0.6 : 0.9,
                        m.isFuzzy() ? RecognitionResult.Status.FUZZY : RecognitionResult.Status.MATCHED));
            }
        }
        if (!results.isEmpty()) return results;

        // ---- 2. dominant colour
        BufferedImage img = ImageIO.read(imageFile);
        if (img == null) throw new IOException("Not a supported image file");
        String guess = guessFromColour(averageColour(img));
        if (guess != null) {
            CatalogEntry e = catalog.lookup(guess);
            if (e != null) {
                results.add(new RecognitionResult("dominant colour", e.getName(), e.getTypicalQuantity(),
                        e.getDefaultUnit(), e.getCategory(), 0.45, RecognitionResult.Status.FUZZY));
            }
        }
        return results;
    }

    private static boolean alreadyFound(List<RecognitionResult> list, String name) {
        for (RecognitionResult r : list) if (r.getName().equals(name)) return true;
        return false;
    }

    /** Average colour of the picture (samples a grid of pixels for speed). */
    static Color averageColour(BufferedImage img) {
        long r = 0, g = 0, b = 0, n = 0;
        int stepX = Math.max(1, img.getWidth() / 60);
        int stepY = Math.max(1, img.getHeight() / 60);
        for (int y = 0; y < img.getHeight(); y += stepY) {
            for (int x = 0; x < img.getWidth(); x += stepX) {
                Color c = new Color(img.getRGB(x, y));
                r += c.getRed();
                g += c.getGreen();
                b += c.getBlue();
                n++;
            }
        }
        return new Color((int) (r / n), (int) (g / n), (int) (b / n));
    }

    /** Rule-based colour -> ingredient guess. */
    static String guessFromColour(Color c) {
        float[] hsb = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
        float hue = hsb[0] * 360, sat = hsb[1], bright = hsb[2];
        if (sat < 0.15f) return bright > 0.75f ? "egg" : (bright > 0.35f ? "mushroom" : null);
        if (hue < 15 || hue >= 345) return "tomato";
        if (hue < 40) return bright < 0.6f ? "potato" : "carrot";
        if (hue < 65) return "banana";
        if (hue < 170) return "spinach";
        if (hue < 260) return "blueberry";
        return "onion";
    }
}
